package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.network.DeviceActivationCheckRequest
import com.example.network.SaasApiClient
import com.example.network.TelemetryHeartbeatRequest
import com.example.system.AdMediaCacheManager
import com.example.system.DeviceHardwareInfo
import com.example.system.DeviceIdentifier
import com.example.system.TrustedTimeProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.expressPrefs by preferencesDataStore(name = "express_launcher_prefs")

class ExpressRepository(
    private val context: Context,
    private val dao: ExpressDao,
    val mediaCacheManager: AdMediaCacheManager = AdMediaCacheManager(context)
) {
    private object PrefKeys {
        val SELECTED_THEME = intPreferencesKey("selected_theme")
        val LOGGED_IN_RESELLER_ID = longPreferencesKey("logged_in_reseller_id")
        val REMOTE_API_URL = stringPreferencesKey("remote_api_url")
    }

    val selectedThemeFlow: Flow<Int> = context.expressPrefs.data.map { prefs ->
        (prefs[PrefKeys.SELECTED_THEME] ?: 1).coerceIn(1, 3)
    }

    val loggedInResellerIdFlow: Flow<Long?> = context.expressPrefs.data.map { prefs ->
        prefs[PrefKeys.LOGGED_IN_RESELLER_ID]?.takeIf { it > 0L }
    }

    val remoteApiUrlFlow: Flow<String> = context.expressPrefs.data.map { prefs ->
        prefs[PrefKeys.REMOTE_API_URL].orEmpty()
    }

    suspend fun setSelectedTheme(themeNumber: Int) {
        context.expressPrefs.edit { prefs ->
            prefs[PrefKeys.SELECTED_THEME] = themeNumber.coerceIn(1, 3)
        }
    }

    suspend fun setLoggedInResellerId(resellerId: Long?) {
        context.expressPrefs.edit { prefs ->
            if (resellerId == null || resellerId <= 0L) {
                prefs.remove(PrefKeys.LOGGED_IN_RESELLER_ID)
            } else {
                prefs[PrefKeys.LOGGED_IN_RESELLER_ID] = resellerId
            }
        }
    }

    suspend fun setRemoteApiUrl(url: String) {
        context.expressPrefs.edit { prefs ->
            prefs[PrefKeys.REMOTE_API_URL] = url.trim()
        }
    }

    fun hashPassword(email: String, password: String): String {
        val salt = "express_itdoctor_${email.trim().lowercase()}"
        return DeviceIdentifier.sha256Hex("$salt::$password")
    }

    /**
     * Seeds default reseller account, 4 preset backgrounds, 4 layouts, default ad banner,
     * and realistic sample client devices (keeping the current device unregistered on first install).
     */
    suspend fun ensureInitialSeed() = withContext(Dispatchers.IO) {
        val existing = dao.getPrimaryReseller()
        if (existing != null) return@withContext

        val defaultEmail = "admin@itdoctorbrasil.com"
        val resellerId = dao.insertReseller(
            ResellerEntity(
                email = defaultEmail,
                passwordHash = hashPassword(defaultEmail, "express123"),
                displayName = "IT Doctor Brasil (Revenda Master)",
                customLogoUri = null,
                downloadUrl = "https://cdn.itdoctorbrasil.com/downloads/express-launcher-v1.0.apk"
            )
        )

        seedResellerDefaults(resellerId)

        val now = TrustedTimeProvider.currentTrustedTimeMillis()
        val dayMs = 24L * 60L * 60L * 1000L

        // Sample clients for immediate SaaS dashboard analytics (current TV Box starts unregistered!)
        dao.upsertClientDevice(
            ClientDeviceEntity(
                resellerId = resellerId,
                clientName = "Sala VIP — TV Box 4K",
                activationCode = "EXP-7A9C-4E1B-88F2",
                macAddress = "A4:5E:60:C1:88:12",
                planType = PlanValidityType.ANUAL.name,
                expiresAtMillis = now + 240 * dayMs,
                isLifetime = false,
                manualStatus = DeviceAccountStatus.ACTIVE.name,
                assignedLayoutNumber = 1,
                internalNotes = "Pago via PIX dia 05 — renovação automática anual",
                lastSeenAtMillis = now - 15_000L
            )
        )
        dao.upsertClientDevice(
            ClientDeviceEntity(
                resellerId = resellerId,
                clientName = "Carlos Eduardo — Quarto",
                activationCode = "EXP-3F10-B92D-6C41",
                macAddress = "BC:92:6B:44:10:AF",
                planType = PlanValidityType.MENSAL.name,
                expiresAtMillis = now + 3 * dayMs,
                isLifetime = false,
                manualStatus = DeviceAccountStatus.ACTIVE.name,
                assignedLayoutNumber = 2,
                internalNotes = "Cobrar renovação mensal no dia 15",
                lastSeenAtMillis = now - 35_000L
            )
        )
        dao.upsertClientDevice(
            ClientDeviceEntity(
                resellerId = resellerId,
                clientName = "Recepção Hotel Prime",
                activationCode = "EXP-9D44-2A8E-11C0",
                macAddress = "D8:3A:DD:71:09:44",
                planType = PlanValidityType.TRIMESTRAL.name,
                expiresAtMillis = now - 5 * dayMs,
                isLifetime = false,
                manualStatus = DeviceAccountStatus.EXPIRED.name,
                assignedLayoutNumber = 1,
                internalNotes = "Aguardando comprovante de renovação trimestral",
                lastSeenAtMillis = now - 6 * dayMs
            )
        )

        dao.insertNotification(
            LauncherNotificationEntity(
                resellerId = resellerId,
                targetActivationCode = "*",
                title = "Bem-vindo ao Express Launcher",
                message = "Sua conta está sincronizada com o Painel SaaS. Acompanhe aqui avisos de validade e atualizações.",
                category = "ACCOUNT",
                isRead = false,
                createdAtMillis = now - 60_000L
            )
        )
    }

    suspend fun seedResellerDefaults(resellerId: Long) {
        val presets = listOf(
            BackgroundItemEntity(
                resellerId = resellerId,
                title = "Violeta Cósmico (Padrão)",
                sourceType = "PRESET",
                uriOrPresetKey = "PRESET_VIOLET",
                isSelected = true
            ),
            BackgroundItemEntity(
                resellerId = resellerId,
                title = "Aurora Cyber Cyan",
                sourceType = "PRESET",
                uriOrPresetKey = "PRESET_CYBER",
                isSelected = false
            ),
            BackgroundItemEntity(
                resellerId = resellerId,
                title = "Obsidian Gold",
                sourceType = "PRESET",
                uriOrPresetKey = "PRESET_GOLD",
                isSelected = false
            ),
            BackgroundItemEntity(
                resellerId = resellerId,
                title = "Nebula Midnight",
                sourceType = "PRESET",
                uriOrPresetKey = "PRESET_NEBULA",
                isSelected = false
            )
        )
        presets.forEach { dao.insertBackground(it) }

        dao.insertAdMedia(
            AdMediaEntity(
                resellerId = resellerId,
                title = "Destaque Cinema 4K — Express",
                mediaType = AdMediaType.IMAGE.name,
                sourceUri = "PRESET_AD_1",
                durationSeconds = 8,
                displayOrder = 0,
                isActive = true
            )
        )

        val defaultSlots = buildList {
            for (layoutNum in 1..4) {
                add(
                    LayoutSlotEntity(
                        resellerId = resellerId,
                        layoutNumber = layoutNum,
                        slotIndex = 1,
                        appName = if (layoutNum == 4) "Slot Livre 1" else "tv+ express",
                        packageName = "com.tvexpress",
                        iconPreset = "TV_EXPRESS"
                    )
                )
                add(
                    LayoutSlotEntity(
                        resellerId = resellerId,
                        layoutNumber = layoutNum,
                        slotIndex = 2,
                        appName = if (layoutNum == 4) "Slot Livre 2" else "tv+ cinema",
                        packageName = "com.tvexpress.cinema",
                        iconPreset = "TV_CINEMA"
                    )
                )
                add(
                    LayoutSlotEntity(
                        resellerId = resellerId,
                        layoutNumber = layoutNum,
                        slotIndex = 3,
                        appName = if (layoutNum == 4) "Slot Livre 3" else "Settings",
                        packageName = "com.android.settings",
                        iconPreset = "SETTINGS"
                    )
                )
                add(
                    LayoutSlotEntity(
                        resellerId = resellerId,
                        layoutNumber = layoutNum,
                        slotIndex = 4,
                        appName = "Apps",
                        packageName = "__APP_GRID__",
                        iconPreset = "APPS_GRID"
                    )
                )
            }
        }
        dao.upsertLayoutSlots(defaultSlots)
    }

    // --- Authentication (Multi-Reseller) ---
    suspend fun authenticateReseller(email: String, password: String): Result<ResellerEntity> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || password.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Informe e-mail e senha."))
        }
        val reseller = dao.getResellerByEmail(cleanEmail)
            ?: return@withContext Result.failure(IllegalArgumentException("Conta de revenda não encontrada."))
        if (reseller.passwordHash != hashPassword(cleanEmail, password)) {
            return@withContext Result.failure(IllegalArgumentException("Senha incorreta."))
        }
        setLoggedInResellerId(reseller.id)
        Result.success(reseller)
    }

    suspend fun registerReseller(displayName: String, email: String, password: String): Result<ResellerEntity> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        val cleanName = displayName.trim()
        if (cleanName.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("Informe o nome da revenda."))
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return@withContext Result.failure(IllegalArgumentException("Informe um e-mail válido."))
        }
        if (password.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("A senha deve ter pelo menos 6 caracteres."))
        }
        if (dao.getResellerByEmail(cleanEmail) != null) {
            return@withContext Result.failure(IllegalArgumentException("Este e-mail já está cadastrado."))
        }
        val id = dao.insertReseller(
            ResellerEntity(
                email = cleanEmail,
                passwordHash = hashPassword(cleanEmail, password),
                displayName = cleanName
            )
        )
        seedResellerDefaults(id)
        setLoggedInResellerId(id)
        val created = dao.getResellerById(id)!!
        Result.success(created)
    }

    suspend fun logoutReseller() {
        setLoggedInResellerId(null)
    }

    // --- Observers ---
    fun observePrimaryReseller(): Flow<ResellerEntity?> = dao.observePrimaryReseller()
    fun observeReseller(resellerId: Long): Flow<ResellerEntity?> = dao.observeReseller(resellerId)
    fun observeClientsForReseller(resellerId: Long): Flow<List<ClientDeviceEntity>> = dao.observeClientsForReseller(resellerId)
    fun observeDeviceByActivationCode(code: String): Flow<ClientDeviceEntity?> = dao.observeDeviceByActivationCode(code)
    fun observeBackgrounds(resellerId: Long): Flow<List<BackgroundItemEntity>> = dao.observeBackgrounds(resellerId)
    fun observeSelectedBackground(resellerId: Long): Flow<BackgroundItemEntity?> = dao.observeSelectedBackground(resellerId)
    fun observeAdMedia(resellerId: Long): Flow<List<AdMediaEntity>> = dao.observeAdMedia(resellerId)
    fun observeAllLayoutSlots(resellerId: Long): Flow<List<LayoutSlotEntity>> = dao.observeAllLayoutSlots(resellerId)
    fun observeNotificationsForDevice(resellerId: Long, activationCode: String): Flow<List<LauncherNotificationEntity>> =
        dao.observeNotificationsForDevice(resellerId, activationCode)
    fun observeFavorites(): Flow<List<FavoriteAppEntity>> = dao.observeFavorites()
    fun observeUserCustomSlots(): Flow<List<UserCustomSlotEntity>> = dao.observeUserCustomSlots()

    // --- Activation Check & Remote Sync (10s Polling + Server Time Anti-Fraud) ---
    suspend fun checkActivationAndSync(hardware: DeviceHardwareInfo): DeviceAccountStatus = withContext(Dispatchers.IO) {
        val remoteUrl = remoteApiUrlFlow.first()
        // 1. Sync authoritative server UTC time so TV Box clock tampering cannot bypass expiration
        val trustedNow = TrustedTimeProvider.syncWithServer(remoteUrl.ifBlank { null })

        // 2. If reseller configured an external SaaS REST API URL, poll Retrofit endpoint first
        if (remoteUrl.isNotBlank()) {
            val remote = SaasApiClient.pollRemoteActivation(
                baseUrl = remoteUrl,
                request = DeviceActivationCheckRequest(
                    activationCode = hardware.activationCode,
                    lanMac = hardware.lanMac,
                    wifiMac = hardware.wifiMac,
                    cpuId = hardware.cpuId,
                    serialNumber = hardware.serialNumber,
                    deviceModel = hardware.deviceModel
                )
            )
            if (remote != null) {
                val primaryReseller = dao.getPrimaryReseller()
                if (primaryReseller != null && remote.status != "UNREGISTERED") {
                    val existing = dao.getDeviceByActivationCode(hardware.activationCode)
                    dao.upsertClientDevice(
                        ClientDeviceEntity(
                            id = existing?.id ?: 0L,
                            resellerId = existing?.resellerId ?: primaryReseller.id,
                            clientName = existing?.clientName ?: hardware.deviceModel,
                            activationCode = hardware.activationCode,
                            macAddress = hardware.primaryMacDisplay,
                            planType = existing?.planType ?: PlanValidityType.MENSAL.name,
                            expiresAtMillis = remote.expiresAtMillis ?: (existing?.expiresAtMillis ?: 0L),
                            isLifetime = remote.isLifetime,
                            manualStatus = remote.status,
                            assignedLayoutNumber = remote.assignedLayoutNumber.coerceIn(1, 4),
                            internalNotes = existing?.internalNotes ?: "Sincronizado via API Remota",
                            lastSeenAtMillis = trustedNow
                        )
                    )
                    // Send telemetry heartbeat
                    runCatching {
                        SaasApiClient.create(remoteUrl)?.sendHeartbeat(
                            TelemetryHeartbeatRequest(
                                activationCode = hardware.activationCode,
                                online = true,
                                activeTheme = selectedThemeFlow.first()
                            )
                        )
                    }
                }
            }
        }

        // 3. Evaluate activation record against trusted server time
        val device = dao.getDeviceByActivationCode(hardware.activationCode)
            ?: return@withContext DeviceAccountStatus.UNREGISTERED

        dao.updateDeviceHeartbeat(hardware.activationCode, trustedNow)
        val effective = device.resolveEffectiveStatus(trustedNow)

        // Automatically create an expiry notice if expired or expiring within 3 days
        val existingNotes = dao.observeNotificationsForDevice(device.resellerId, hardware.activationCode).first()
        if (effective == DeviceAccountStatus.EXPIRED) {
            val hasExpiredAlert = existingNotes.any { it.category == "EXPIRY" && it.title.contains("expirada", ignoreCase = true) }
            if (!hasExpiredAlert) {
                dao.insertNotification(
                    LauncherNotificationEntity(
                        resellerId = device.resellerId,
                        targetActivationCode = hardware.activationCode,
                        title = "Conta expirada",
                        message = "A validade do seu plano encerrou. Entre em contato com seu revendedor para renovar.",
                        category = "EXPIRY",
                        createdAtMillis = trustedNow
                    )
                )
            }
        } else if (device.isExpiringSoon(trustedNow, windowDays = 3)) {
            val hasSoonAlert = existingNotes.any { it.category == "EXPIRY" && it.title.contains("próximo do vencimento", ignoreCase = true) }
            if (!hasSoonAlert) {
                val daysLeft = ((device.expiresAtMillis - trustedNow) / (24L * 60L * 60L * 1000L)).coerceAtLeast(1L)
                dao.insertNotification(
                    LauncherNotificationEntity(
                        resellerId = device.resellerId,
                        targetActivationCode = hardware.activationCode,
                        title = "Plano próximo do vencimento",
                        message = "Sua assinatura vence em $daysLeft dia(s). Renove com antecedência para manter o acesso ativo.",
                        category = "EXPIRY",
                        createdAtMillis = trustedNow
                    )
                )
            }
        }

        effective
    }

    // --- Panel CRUD ---
    suspend fun saveClientDevice(device: ClientDeviceEntity): Result<Long> = withContext(Dispatchers.IO) {
        try {
            val normalizedCode = device.activationCode.trim().uppercase()
            if (device.clientName.isBlank()) return@withContext Result.failure(IllegalArgumentException("Informe o nome do cliente."))
            if (normalizedCode.length < 4) return@withContext Result.failure(IllegalArgumentException("Informe um ID de ativação válido."))
            val existingByCode = dao.getDeviceByActivationCode(normalizedCode)
            val idToUse = if (device.id > 0L) device.id else (existingByCode?.id ?: 0L)
            val savedId = dao.upsertClientDevice(
                device.copy(
                    id = idToUse,
                    activationCode = normalizedCode,
                    assignedLayoutNumber = device.assignedLayoutNumber.coerceIn(1, 4)
                )
            )
            Result.success(savedId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteClientDevice(deviceId: Long, resellerId: Long) = withContext(Dispatchers.IO) {
        dao.deleteClientDevice(deviceId, resellerId)
    }

    suspend fun selectBackground(resellerId: Long, backgroundId: Long) = withContext(Dispatchers.IO) {
        dao.selectBackground(resellerId, backgroundId)
    }

    suspend fun addBackground(resellerId: Long, title: String, sourceType: String, uri: String) = withContext(Dispatchers.IO) {
        val id = dao.insertBackground(
            BackgroundItemEntity(
                resellerId = resellerId,
                title = title.ifBlank { "Fundo personalizado" },
                sourceType = sourceType,
                uriOrPresetKey = uri.trim(),
                isSelected = true
            )
        )
        dao.selectBackground(resellerId, id)
    }

    suspend fun deleteCustomBackground(id: Long, resellerId: Long) = withContext(Dispatchers.IO) {
        dao.deleteCustomBackground(id, resellerId)
    }

    suspend fun addAdMedia(resellerId: Long, title: String, mediaType: AdMediaType, sourceUri: String, durationSeconds: Int = 8) = withContext(Dispatchers.IO) {
        val resolvedUri = mediaCacheManager.resolveOrCache(sourceUri.trim(), mediaType == AdMediaType.VIDEO)
        dao.insertAdMedia(
            AdMediaEntity(
                resellerId = resellerId,
                title = title.ifBlank { if (mediaType == AdMediaType.VIDEO) "Vídeo Publicitário" else "Banner Promocional" },
                mediaType = mediaType.name,
                sourceUri = resolvedUri,
                durationSeconds = durationSeconds.coerceIn(4, 120),
                isActive = true
            )
        )
    }

    suspend fun toggleAdMediaActive(id: Long, resellerId: Long, active: Boolean) = withContext(Dispatchers.IO) {
        dao.setAdMediaActive(id, resellerId, active)
    }

    suspend fun deleteAdMedia(id: Long, resellerId: Long) = withContext(Dispatchers.IO) {
        dao.deleteAdMedia(id, resellerId)
    }

    suspend fun saveLayoutSlots(slots: List<LayoutSlotEntity>) = withContext(Dispatchers.IO) {
        dao.upsertLayoutSlots(slots)
    }

    suspend fun updateResellerLogo(resellerId: Long, logoUri: String?) = withContext(Dispatchers.IO) {
        val current = dao.getResellerById(resellerId) ?: return@withContext
        dao.updateReseller(current.copy(customLogoUri = logoUri))
    }

    suspend fun updateResellerDownloadUrl(resellerId: Long, downloadUrl: String) = withContext(Dispatchers.IO) {
        val current = dao.getResellerById(resellerId) ?: return@withContext
        dao.updateReseller(current.copy(downloadUrl = downloadUrl.trim()))
    }

    suspend fun sendNotification(
        resellerId: Long,
        targetActivationCode: String,
        title: String,
        message: String,
        category: String = "NOTICE"
    ) = withContext(Dispatchers.IO) {
        dao.insertNotification(
            LauncherNotificationEntity(
                resellerId = resellerId,
                targetActivationCode = targetActivationCode.ifBlank { "*" },
                title = title.trim(),
                message = message.trim(),
                category = category,
                isRead = false,
                createdAtMillis = TrustedTimeProvider.currentTrustedTimeMillis()
            )
        )
    }

    suspend fun markNotificationRead(id: Long) = withContext(Dispatchers.IO) {
        dao.markNotificationRead(id)
    }

    suspend fun markAllNotificationsRead(resellerId: Long, activationCode: String) = withContext(Dispatchers.IO) {
        dao.markAllNotificationsRead(resellerId, activationCode)
    }

    suspend fun toggleFavorite(packageName: String, appLabel: String, isCurrentlyFavorite: Boolean) = withContext(Dispatchers.IO) {
        if (isCurrentlyFavorite) {
            dao.deleteFavorite(packageName)
        } else {
            dao.insertFavorite(FavoriteAppEntity(packageName = packageName, appLabel = appLabel))
        }
    }

    suspend fun setUserCustomSlot(slotIndex: Int, appName: String, packageName: String) = withContext(Dispatchers.IO) {
        if (slotIndex in 1..3) {
            dao.upsertUserCustomSlot(UserCustomSlotEntity(slotIndex = slotIndex, appName = appName, packageName = packageName))
        }
    }
}
