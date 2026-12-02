package com.example.system

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class InstalledAppInfo(
    val appName: String,
    val packageName: String,
    val icon: Drawable? = null
)

sealed interface LaunchAppResult {
    data object Launched : LaunchAppResult
    data class NotInstalled(val packageName: String, val apkUrl: String?) : LaunchAppResult
    data class Failed(val message: String) : LaunchAppResult
}

object SystemLauncherHelper {

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Opens TV Wi-Fi settings via com.android.settings.tv with safe fallback to native com.android.settings.
     */
    fun openWifiSettings(context: Context): Boolean {
        val pm = context.packageManager

        // 1. Try Android TV Settings package (com.android.settings.tv)
        val tvIntent = pm.getLeanbackLaunchIntentForPackage("com.android.settings.tv")
            ?: pm.getLaunchIntentForPackage("com.android.settings.tv")
        if (tvIntent != null) {
            tvIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(tvIntent) }.isSuccess) return true
        }

        // 2. Try native Wi-Fi settings action
        val wifiIntent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(wifiIntent) }.isSuccess) return true

        // 3. Fallback to com.android.settings
        val nativeSettings = pm.getLaunchIntentForPackage("com.android.settings")
            ?: Intent(Settings.ACTION_SETTINGS)
        nativeSettings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(nativeSettings) }.isSuccess
    }

    fun launchApp(context: Context, packageName: String, apkUrl: String? = null): LaunchAppResult {
        if (packageName.isBlank()) {
            return LaunchAppResult.Failed("Pacote do aplicativo não configurado.")
        }

        if (packageName == "com.android.settings" || packageName == "com.android.settings.tv") {
            val opened = openSystemSettings(context, packageName)
            return if (opened) LaunchAppResult.Launched else LaunchAppResult.Failed("Não foi possível abrir Configurações.")
        }

        val pm = context.packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: pm.getLaunchIntentForPackage(packageName)

        if (intent == null) {
            return LaunchAppResult.NotInstalled(packageName, apkUrl)
        }

        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            LaunchAppResult.Launched
        } catch (e: ActivityNotFoundException) {
            LaunchAppResult.NotInstalled(packageName, apkUrl)
        } catch (e: Exception) {
            LaunchAppResult.Failed(e.localizedMessage ?: "Erro ao iniciar $packageName")
        }
    }

    private fun openSystemSettings(context: Context, preferredPkg: String): Boolean {
        val pm = context.packageManager
        val preferred = pm.getLeanbackLaunchIntentForPackage(preferredPkg)
            ?: pm.getLaunchIntentForPackage(preferredPkg)
        if (preferred != null) {
            preferred.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(preferred) }.isSuccess) return true
        }
        val fallback = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(fallback) }.isSuccess
    }

    /**
     * Queries all installed launchable apps (both Leanback TV and standard Android launchers).
     */
    suspend fun queryInstalledApps(context: Context): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val ownPkg = context.packageName
        val seen = LinkedHashMap<String, InstalledAppInfo>()

        val intents = listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        )

        for (queryIntent in intents) {
            val resolved = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(queryIntent, PackageManager.ResolveInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(queryIntent, 0)
                }
            }.getOrDefault(emptyList())

            for (info in resolved) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == ownPkg || seen.containsKey(pkg)) continue
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                val icon = runCatching { info.loadIcon(pm) }.getOrNull()
                seen[pkg] = InstalledAppInfo(appName = label, packageName = pkg, icon = icon)
            }
        }

        seen.values.sortedBy { it.appName.lowercase() }
    }

    /**
     * Copies a picked media or APK URI into app-private filesDir so it survives app restarts without storage permissions.
     */
    suspend fun persistUriToInternalMedia(
        context: Context,
        sourceUri: Uri,
        prefix: String,
        defaultExtension: String
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
            val mimeType = context.contentResolver.getType(sourceUri).orEmpty()
            val ext = when {
                mimeType.contains("png") -> "png"
                mimeType.contains("webp") -> "webp"
                mimeType.contains("jpeg") || mimeType.contains("jpg") -> "jpg"
                mimeType.contains("mp4") -> "mp4"
                mimeType.contains("video") -> "mp4"
                mimeType.contains("android.package-archive") -> "apk"
                else -> defaultExtension
            }
            val targetFile = File(mediaDir, "${prefix}_${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            Uri.fromFile(targetFile).toString()
        }.getOrNull()
    }

    /**
     * Downloads an APK to cacheDir/apks/ or resolves a local file URI, then opens the system installer via FileProvider.
     * Note: On Android 7.0+ (SDK 24+), installation requires user/system confirmation and unknown-sources approval.
     */
    suspend fun downloadAndTriggerSystemInstaller(
        context: Context,
        apkSource: String,
        appName: String,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val apkFile: File = if (apkSource.startsWith("file://")) {
                val local = File(Uri.parse(apkSource).path ?: "")
                if (!local.exists()) return@withContext Result.failure(IllegalStateException("Arquivo APK local não encontrado."))
                onProgress(1f)
                local
            } else if (apkSource.startsWith("http://") || apkSource.startsWith("https://")) {
                val apksDir = File(context.cacheDir, "apks").apply { mkdirs() }
                val safeName = appName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "app" }
                val dest = File(apksDir, "${safeName}.apk")
                val request = Request.Builder().url(apkSource).build()
                downloadClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("Falha HTTP ${response.code} ao baixar APK."))
                    }
                    val body = response.body ?: return@withContext Result.failure(IllegalStateException("Resposta vazia do servidor."))
                    val totalBytes = body.contentLength()
                    body.byteStream().use { input ->
                        FileOutputStream(dest).use { output ->
                            val buffer = ByteArray(8192)
                            var downloaded = 0L
                            var read: Int
                            while (input.read(buffer).also { read = it } != -1) {
                                output.write(buffer, 0, read)
                                downloaded += read
                                if (totalBytes > 0) {
                                    onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                                }
                            }
                        }
                    }
                }
                onProgress(1f)
                dest
            } else {
                return@withContext Result.failure(IllegalArgumentException("Origem do APK inválida."))
            }

            withContext(Dispatchers.Main) {
                val apkUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apkFile
                )
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(installIntent)
            }
            Result.success("Instalador do sistema Android iniciado para $appName.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun openUrlInBrowser(context: Context, url: String): Boolean {
        if (url.isBlank()) return false
        val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }
}
