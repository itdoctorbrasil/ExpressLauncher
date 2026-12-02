package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class PlanValidityType(val label: String, val durationDays: Int?) {
    MENSAL("Mensal", 30),
    TRIMESTRAL("Trimestral", 90),
    SEMESTRAL("Semestral", 180),
    ANUAL("Anual", 365),
    VITALICIO("Vitalício", null),
    MANUAL("Manual", 30);

    companion object {
        fun fromName(raw: String): PlanValidityType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MENSAL
    }
}

enum class DeviceAccountStatus(val label: String) {
    ACTIVE("Ativo"),
    SUSPENDED("Suspenso"),
    EXPIRED("Expirado"),
    UNREGISTERED("Não Ativado");

    companion object {
        fun fromName(raw: String): DeviceAccountStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class AdMediaType(val label: String) {
    IMAGE("Imagem"),
    VIDEO("Vídeo");

    companion object {
        fun fromName(raw: String): AdMediaType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: IMAGE
    }
}

@Entity(
    tableName = "resellers",
    indices = [Index(value = ["email"], unique = true)]
)
data class ResellerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val email: String,
    val passwordHash: String,
    val displayName: String,
    val customLogoUri: String? = null,
    val downloadUrl: String = "https://cdn.itdoctorbrasil.com/downloads/express-launcher-v1.0.apk",
    val apiBaseUrl: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "client_devices",
    indices = [Index(value = ["resellerId"]), Index(value = ["activationCode"], unique = true)]
)
data class ClientDeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val resellerId: Long,
    val clientName: String,
    val activationCode: String,
    val macAddress: String,
    val planType: String = PlanValidityType.MENSAL.name,
    val expiresAtMillis: Long = 0L,
    val isLifetime: Boolean = false,
    val manualStatus: String = DeviceAccountStatus.ACTIVE.name,
    val assignedLayoutNumber: Int = 1,
    val internalNotes: String = "",
    val lastSeenAtMillis: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun resolveEffectiveStatus(trustedNowMillis: Long): DeviceAccountStatus {
        val manual = DeviceAccountStatus.fromName(manualStatus)
        if (manual == DeviceAccountStatus.SUSPENDED) return DeviceAccountStatus.SUSPENDED
        if (manual == DeviceAccountStatus.EXPIRED) return DeviceAccountStatus.EXPIRED
        if (!isLifetime && expiresAtMillis > 0L && trustedNowMillis > expiresAtMillis) {
            return DeviceAccountStatus.EXPIRED
        }
        return DeviceAccountStatus.ACTIVE
    }

    fun isExpiringSoon(trustedNowMillis: Long, windowDays: Int = 7): Boolean {
        if (isLifetime) return false
        if (resolveEffectiveStatus(trustedNowMillis) != DeviceAccountStatus.ACTIVE) return false
        val remaining = expiresAtMillis - trustedNowMillis
        val windowMillis = windowDays * 24L * 60L * 60L * 1000L
        return remaining in 1L..windowMillis
    }

    fun isOnlineNow(trustedNowMillis: Long): Boolean {
        return lastSeenAtMillis > 0L && (trustedNowMillis - lastSeenAtMillis) <= 90_000L
    }
}

@Entity(
    tableName = "backgrounds",
    indices = [Index(value = ["resellerId"])]
)
data class BackgroundItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val resellerId: Long,
    val title: String,
    val sourceType: String, // "PRESET" | "UPLOAD" | "URL"
    val uriOrPresetKey: String,
    val isSelected: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ad_media",
    indices = [Index(value = ["resellerId"])]
)
data class AdMediaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val resellerId: Long,
    val title: String,
    val mediaType: String, // "IMAGE" | "VIDEO"
    val sourceUri: String, // "PRESET_AD_1" or http(s):// or file://
    val durationSeconds: Int = 8,
    val displayOrder: Int = 0,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "layout_slots",
    indices = [Index(value = ["resellerId", "layoutNumber", "slotIndex"], unique = true)]
)
data class LayoutSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val resellerId: Long,
    val layoutNumber: Int, // 1, 2, 3, 4 (Layout 4 = free user slots 1..3, fixed slot 4)
    val slotIndex: Int, // 1, 2, 3, 4
    val appName: String,
    val packageName: String,
    val iconUri: String? = null,
    val apkUri: String? = null,
    val iconPreset: String = "CUSTOM" // "TV_EXPRESS" | "TV_CINEMA" | "SETTINGS" | "APPS_GRID" | "CUSTOM"
)

@Entity(
    tableName = "launcher_notifications",
    indices = [Index(value = ["resellerId"])]
)
data class LauncherNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val resellerId: Long,
    val targetActivationCode: String, // "*" for broadcast or specific activationCode
    val title: String,
    val message: String,
    val category: String = "NOTICE", // "EXPIRY" | "ACCOUNT" | "NOTICE"
    val isRead: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_apps")
data class FavoriteAppEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_custom_slots")
data class UserCustomSlotEntity(
    @PrimaryKey val slotIndex: Int, // 1, 2, 3
    val appName: String,
    val packageName: String
)
