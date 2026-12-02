package com.example.system

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import java.io.File
import java.net.NetworkInterface
import java.security.MessageDigest
import java.util.Locale

data class DeviceHardwareInfo(
    val lanMac: String,
    val wifiMac: String,
    val cpuId: String,
    val serialNumber: String,
    val androidId: String,
    val activationCode: String,
    val primaryMacDisplay: String,
    val deviceModel: String
)

object DeviceIdentifier {

    private val INVALID_VALUES = setOf(
        "",
        "unknown",
        "null",
        "02:00:00:00:00:00",
        "00:00:00:00:00:00",
        "ff:ff:ff:ff:ff:ff",
        "0000000000000000"
    )

    @SuppressLint("HardwareIds")
    fun collect(context: Context): DeviceHardwareInfo {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().trim()

        val safeAndroidId = if (isValidField(androidId)) {
            androidId.uppercase(Locale.US)
        } else {
            sha256Hex("${Build.BOARD}|${Build.BRAND}|${Build.DEVICE}|${Build.MODEL}|${Build.FINGERPRINT}").take(16)
        }

        val rawLanMac = readMacAddress("eth0")
        val lanMac = if (isValidField(rawLanMac)) {
            rawLanMac.uppercase(Locale.US)
        } else {
            syntheticMacFromSeed("LAN|$safeAndroidId|${Build.HARDWARE}")
        }

        val rawWifiMac = readMacAddress("wlan0")
        val wifiMac = if (isValidField(rawWifiMac)) {
            rawWifiMac.uppercase(Locale.US)
        } else {
            syntheticMacFromSeed("WLAN|$safeAndroidId|${Build.MODEL}")
        }

        val rawCpuId = readCpuId()
        val cpuId = if (isValidField(rawCpuId)) {
            rawCpuId.uppercase(Locale.US)
        } else {
            "CPU-${sha256Hex("${Build.HARDWARE}|${Build.BOARD}|${Build.SUPPORTED_ABIS.joinToString(",")}|$safeAndroidId").take(12)}"
        }

        val rawSerial = readSerialNumber()
        val serialNumber = if (isValidField(rawSerial)) {
            rawSerial.uppercase(Locale.US)
        } else {
            "SER-$safeAndroidId"
        }

        // Deterministic mathematical combination of the 4 hardware components + safe fallback anchor
        val combinedCanonical = listOf(lanMac, wifiMac, cpuId, serialNumber, safeAndroidId)
            .joinToString(separator = "|")
        val digestHex = sha256Hex(combinedCanonical)

        // Short deterministic alphanumeric activation ID: EXP-XXXX-XXXX-XXXX
        val codeBody = digestHex.take(12).uppercase(Locale.US)
        val activationCode = "EXP-${codeBody.substring(0, 4)}-${codeBody.substring(4, 8)}-${codeBody.substring(8, 12)}"

        val primaryMacDisplay = when {
            isValidField(rawLanMac) -> rawLanMac.uppercase(Locale.US)
            isValidField(rawWifiMac) -> rawWifiMac.uppercase(Locale.US)
            else -> wifiMac
        }

        val modelName = listOf(Build.MANUFACTURER, Build.MODEL)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .replaceFirstChar { it.titlecase(Locale.getDefault()) }

        return DeviceHardwareInfo(
            lanMac = lanMac,
            wifiMac = wifiMac,
            cpuId = cpuId,
            serialNumber = serialNumber,
            androidId = safeAndroidId,
            activationCode = activationCode,
            primaryMacDisplay = primaryMacDisplay,
            deviceModel = modelName.ifBlank { "Android TV Box" }
        )
    }

    private fun isValidField(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        val normalized = value.trim().lowercase(Locale.US)
        return normalized !in INVALID_VALUES
    }

    private fun readMacAddress(interfaceName: String): String {
        // 1. Try NetworkInterface hardwareAddress
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            if (interfaces != null) {
                for (ni in interfaces) {
                    if (ni.name.equals(interfaceName, ignoreCase = true)) {
                        val bytes = ni.hardwareAddress ?: continue
                        val mac = bytes.joinToString(":") { b -> "%02X".format(b) }
                        if (isValidField(mac)) return mac
                    }
                }
            }
        }
        // 2. Fallback: read /sys/class/net/<iface>/address
        runCatching {
            val sysFile = File("/sys/class/net/$interfaceName/address")
            if (sysFile.exists() && sysFile.canRead()) {
                val content = sysFile.readText().trim()
                if (isValidField(content)) return content.uppercase(Locale.US)
            }
        }
        return ""
    }

    private fun readCpuId(): String {
        runCatching {
            val cpuInfoFile = File("/proc/cpuinfo")
            if (cpuInfoFile.exists() && cpuInfoFile.canRead()) {
                val lines = cpuInfoFile.readLines()
                val serialLine = lines.firstOrNull { it.startsWith("Serial", ignoreCase = true) }
                    ?.substringAfter(":")?.trim()
                if (isValidField(serialLine)) return serialLine!!

                val hardwareLine = lines.firstOrNull { it.startsWith("Hardware", ignoreCase = true) }
                    ?.substringAfter(":")?.trim()
                val processorLine = lines.firstOrNull { it.startsWith("Processor", ignoreCase = true) || it.startsWith("model name", ignoreCase = true) }
                    ?.substringAfter(":")?.trim()
                val combined = listOfNotNull(hardwareLine, processorLine).filter { it.isNotBlank() }.joinToString("_")
                if (isValidField(combined)) return combined
            }
        }
        return ""
    }

    @SuppressLint("HardwareIds", "MissingPermission")
    @Suppress("DEPRECATION")
    private fun readSerialNumber(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val serial = Build.getSerial()
                if (isValidField(serial)) return serial
            }
        }
        runCatching {
            val legacySerial = Build.SERIAL
            if (isValidField(legacySerial)) return legacySerial
        }
        return ""
    }

    private fun syntheticMacFromSeed(seed: String): String {
        val hex = sha256Hex(seed).take(12).uppercase(Locale.US)
        // Locally administered unicast MAC prefix (02 -> 0A to avoid 02:00:00:00:00:00)
        return "0A:${hex.substring(2, 4)}:${hex.substring(4, 6)}:${hex.substring(6, 8)}:${hex.substring(8, 10)}:${hex.substring(10, 12)}"
    }

    fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
