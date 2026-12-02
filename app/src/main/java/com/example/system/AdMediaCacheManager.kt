package com.example.system

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Smart local disk cache for advertisement banners and videos.
 * Downloads remote HTTP/HTTPS media into cacheDir/ad_media/ so ExoPlayer and Coil
 * render banners & videos instantly even on unstable TV Box connections.
 */
class AdMediaCacheManager(private val context: Context) {

    private val cacheDir: File by lazy {
        File(context.cacheDir, "ad_media").apply { mkdirs() }
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    fun getCachedFileIfPresent(sourceUrl: String, isVideo: Boolean): File? {
        if (!sourceUrl.startsWith("http://") && !sourceUrl.startsWith("https://")) return null
        val target = cacheFileFor(sourceUrl, isVideo)
        return if (target.exists() && target.length() > 0L) target else null
    }

    suspend fun resolveOrCache(sourceUrl: String, isVideo: Boolean): String = withContext(Dispatchers.IO) {
        if (!sourceUrl.startsWith("http://") && !sourceUrl.startsWith("https://")) {
            return@withContext sourceUrl
        }
        val target = cacheFileFor(sourceUrl, isVideo)
        if (target.exists() && target.length() > 0L) {
            return@withContext Uri.fromFile(target).toString()
        }
        val temp = File(cacheDir, "${target.name}.tmp")
        val downloaded = runCatching {
            val request = Request.Builder().url(sourceUrl).build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use false
                val body = response.body ?: return@use false
                body.byteStream().use { input ->
                    FileOutputStream(temp).use { output ->
                        input.copyTo(output)
                    }
                }
                if (temp.length() > 0L) {
                    if (target.exists()) target.delete()
                    temp.renameTo(target)
                } else {
                    temp.delete()
                    false
                }
            }
        }.getOrDefault(false)

        if (downloaded && target.exists()) {
            Uri.fromFile(target).toString()
        } else {
            temp.delete()
            sourceUrl
        }
    }

    fun getCacheStatsSummary(): String {
        val files = cacheDir.listFiles().orEmpty()
        val totalKb = files.sumOf { it.length() } / 1024L
        return if (totalKb >= 1024L) {
            "${files.size} mídia(s) • ${"%.1f".format(totalKb / 1024.0)} MB em cache"
        } else {
            "${files.size} mídia(s) • $totalKb KB em cache"
        }
    }

    fun clearCache() {
        cacheDir.listFiles()?.forEach { it.delete() }
    }

    private fun cacheFileFor(url: String, isVideo: Boolean): File {
        val key = DeviceIdentifier.sha256Hex(url).take(24)
        val ext = when {
            isVideo -> "mp4"
            url.contains(".png", ignoreCase = true) -> "png"
            url.contains(".webp", ignoreCase = true) -> "webp"
            else -> "jpg"
        }
        return File(cacheDir, "ad_${key}.$ext")
    }
}
