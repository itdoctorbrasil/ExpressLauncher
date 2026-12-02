package com.example.network

import com.example.system.TrustedTimeProvider
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class DeviceActivationCheckRequest(
    val activationCode: String,
    val lanMac: String,
    val wifiMac: String,
    val cpuId: String,
    val serialNumber: String,
    val deviceModel: String,
    val appVersion: String = "1.0"
)

@JsonClass(generateAdapter = true)
data class RemoteAppSlotDto(
    val slotIndex: Int,
    val appName: String,
    val packageName: String,
    val iconUrl: String? = null,
    val apkUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class RemoteAdMediaDto(
    val id: String,
    val title: String,
    val mediaType: String, // "IMAGE" | "VIDEO"
    val mediaUrl: String,
    val durationSeconds: Int = 8
)

@JsonClass(generateAdapter = true)
data class RemoteNotificationDto(
    val id: String,
    val title: String,
    val message: String,
    val category: String = "NOTICE",
    val createdAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class DeviceActivationResponse(
    val activated: Boolean,
    val status: String, // "ACTIVE" | "EXPIRED" | "SUSPENDED" | "UNREGISTERED"
    val serverTimeMillis: Long,
    val expiresAtMillis: Long? = null,
    val isLifetime: Boolean = false,
    val assignedLayoutNumber: Int = 1,
    val isFreeUserSlots: Boolean = false,
    val customLogoUrl: String? = null,
    val backgroundUrl: String? = null,
    val appSlots: List<RemoteAppSlotDto> = emptyList(),
    val adMedia: List<RemoteAdMediaDto> = emptyList(),
    val notifications: List<RemoteNotificationDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TelemetryHeartbeatRequest(
    val activationCode: String,
    val online: Boolean = true,
    val activeTheme: Int = 1
)

interface SaasApiService {

    @POST("api/v1/devices/check-activation")
    suspend fun checkActivation(
        @Body request: DeviceActivationCheckRequest
    ): Response<DeviceActivationResponse>

    @POST("api/v1/devices/heartbeat")
    suspend fun sendHeartbeat(
        @Body request: TelemetryHeartbeatRequest
    ): Response<Unit>

    @GET("api/v1/devices/{activationCode}/sync")
    suspend fun syncDeviceConfig(
        @Path("activationCode") activationCode: String
    ): Response<DeviceActivationResponse>
}

object SaasApiClient {

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    fun create(baseUrl: String): SaasApiService? {
        val trimmed = baseUrl.trim()
        if (trimmed.isBlank() || (!trimmed.startsWith("http://") && !trimmed.startsWith("https://"))) {
            return null
        }
        val normalized = if (trimmed.endsWith("/")) trimmed else "$trimmed/"
        return runCatching {
            Retrofit.Builder()
                .baseUrl(normalized)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(SaasApiService::class.java)
        }.getOrNull()
    }

    suspend fun pollRemoteActivation(
        baseUrl: String,
        request: DeviceActivationCheckRequest
    ): DeviceActivationResponse? {
        val service = create(baseUrl) ?: return null
        return runCatching {
            val response = service.checkActivation(request)
            if (response.isSuccessful) {
                response.body()?.also { body ->
                    if (body.serverTimeMillis > 0L) {
                        TrustedTimeProvider.updateFromServerTime(body.serverTimeMillis)
                    }
                }
            } else {
                null
            }
        }.getOrNull()
    }
}
