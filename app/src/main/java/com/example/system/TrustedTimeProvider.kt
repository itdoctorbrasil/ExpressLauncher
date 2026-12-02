package com.example.system

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * Anti-fraud server time provider.
 * Anchors verified server UTC timestamps to Android's monotonic SystemClock.elapsedRealtime()
 * so changing the TV Box local clock backwards cannot bypass plan expiration checks.
 */
object TrustedTimeProvider {

    private val anchorServerUtcMillis = AtomicLong(0L)
    private val anchorElapsedRealtimeMillis = AtomicLong(0L)
    private val highestObservedUtcMillis = AtomicLong(System.currentTimeMillis())

    private val probeClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .followRedirects(false)
            .build()
    }

    fun updateFromServerTime(serverUtcMillis: Long) {
        if (serverUtcMillis <= 0L) return
        val elapsed = SystemClock.elapsedRealtime()
        anchorServerUtcMillis.set(serverUtcMillis)
        anchorElapsedRealtimeMillis.set(elapsed)
        updateHighestObserved(serverUtcMillis)
    }

    /**
     * Returns trusted UTC epoch milliseconds derived from the last verified server time
     * plus monotonic elapsed boot time, protecting against TV Box manual clock tampering.
     */
    fun currentTrustedTimeMillis(): Long {
        val anchoredServer = anchorServerUtcMillis.get()
        val anchoredElapsed = anchorElapsedRealtimeMillis.get()
        if (anchoredServer > 0L) {
            val delta = (SystemClock.elapsedRealtime() - anchoredElapsed).coerceAtLeast(0L)
            val computed = anchoredServer + delta
            updateHighestObserved(computed)
            return computed
        }
        val localNow = System.currentTimeMillis()
        val highWater = highestObservedUtcMillis.get()
        val safeNow = maxOf(localNow, highWater)
        updateHighestObserved(safeNow)
        return safeNow
    }

    fun isSyncedWithServer(): Boolean = anchorServerUtcMillis.get() > 0L

    /**
     * Queries the configured SaaS endpoint (or a reliable HTTPS Date header) to obtain authoritative server time.
     */
    suspend fun syncWithServer(endpointUrl: String? = null): Long = withContext(Dispatchers.IO) {
        val targets = buildList {
            if (!endpointUrl.isNullOrBlank() && (endpointUrl.startsWith("http://") || endpointUrl.startsWith("https://"))) {
                add(endpointUrl)
            }
            add("https://clients3.google.com/generate_204")
        }

        for (url in targets) {
            val serverDate = fetchHttpDateHeader(url)
            if (serverDate != null && serverDate > 0L) {
                updateFromServerTime(serverDate)
                return@withContext serverDate
            }
        }
        currentTrustedTimeMillis()
    }

    private fun fetchHttpDateHeader(url: String): Long? {
        return runCatching {
            val request = Request.Builder().url(url).head().build()
            probeClient.newCall(request).execute().use { response ->
                val dateHeader = response.header("Date") ?: return null
                parseHttpDate(dateHeader)
            }
        }.getOrNull()
    }

    private fun parseHttpDate(dateHeader: String): Long? {
        val format = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("GMT")
        }
        return runCatching { format.parse(dateHeader)?.time }.getOrNull()
    }

    private fun updateHighestObserved(candidate: Long) {
        while (true) {
            val current = highestObservedUtcMillis.get()
            if (candidate <= current) return
            if (highestObservedUtcMillis.compareAndSet(current, candidate)) return
        }
    }
}
