package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdMediaEntity
import com.example.data.AdMediaType
import com.example.data.BackgroundItemEntity
import com.example.data.ClientDeviceEntity
import com.example.data.DeviceAccountStatus
import com.example.data.ExpressDatabase
import com.example.data.ExpressRepository
import com.example.data.FavoriteAppEntity
import com.example.data.LauncherNotificationEntity
import com.example.data.LayoutSlotEntity
import com.example.data.PlanValidityType
import com.example.data.ResellerEntity
import com.example.data.UserCustomSlotEntity
import com.example.system.DeviceHardwareInfo
import com.example.system.DeviceIdentifier
import com.example.system.InstalledAppInfo
import com.example.system.LaunchAppResult
import com.example.system.SystemLauncherHelper
import com.example.system.TrustedTimeProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppMode {
    LAUNCHER,
    SAAS_LOGIN,
    SAAS_PANEL
}

enum class SaasSection(val title: String) {
    OVERVIEW("Visão Geral"),
    CLIENTS("Gerenciar Clientes"),
    BACKGROUNDS("Plano de Fundo"),
    ADS("Publicidade"),
    APP_GRID("Grade de Apps"),
    LAYOUTS("Layout"),
    LOGO("Logo"),
    DOWNLOAD("Baixar Launcher")
}

data class ApkInstallPromptState(
    val appName: String,
    val packageName: String,
    val apkSource: String,
    val isDownloading: Boolean = false,
    val progress: Float = 0f,
    val statusMessage: String? = null
)

data class LauncherUiState(
    val hardwareInfo: DeviceHardwareInfo,
    val deviceRecord: ClientDeviceEntity? = null,
    val activationStatus: DeviceAccountStatus = DeviceAccountStatus.UNREGISTERED,
    val trustedNowMillis: Long = TrustedTimeProvider.currentTrustedTimeMillis(),
    val isServerTimeSynced: Boolean = false,
    val selectedTheme: Int = 1,
    val activeBackground: BackgroundItemEntity? = null,
    val customLogoUri: String? = null,
    val activeAds: List<AdMediaEntity> = emptyList(),
    val resolvedSlots: List<LayoutSlotEntity> = emptyList(),
    val assignedLayoutNumber: Int = 1,
    val isFreeUserLayout: Boolean = false,
    val notifications: List<LauncherNotificationEntity> = emptyList(),
    val unreadNotificationCount: Int = 0,
    val favorites: List<FavoriteAppEntity> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val showActivationModal: Boolean = false,
    val showThemeModal: Boolean = false,
    val showNotificationsModal: Boolean = false,
    val showFavoritesModal: Boolean = false,
    val showAllAppsModal: Boolean = false,
    val editingUserSlotIndex: Int? = null,
    val apkInstallPrompt: ApkInstallPromptState? = null,
    val nextPollCountdownSeconds: Int = 10,
    val isCheckingActivation: Boolean = false,
    val adCacheStats: String = ""
)

data class SaasPanelUiState(
    val activeReseller: ResellerEntity? = null,
    val activeSection: SaasSection = SaasSection.OVERVIEW,
    val clients: List<ClientDeviceEntity> = emptyList(),
    val backgrounds: List<BackgroundItemEntity> = emptyList(),
    val ads: List<AdMediaEntity> = emptyList(),
    val allLayoutSlots: List<LayoutSlotEntity> = emptyList(),
    val remoteApiUrl: String = "",
    val trustedNowMillis: Long = TrustedTimeProvider.currentTrustedTimeMillis(),
    val totalDevices: Int = 0,
    val activeClients: Int = 0,
    val expiredClients: Int = 0,
    val expiringSoonClients: Int = 0,
    val onlineNowCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class ExpressViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = ExpressDatabase.getInstance(application).expressDao()
    val repository = ExpressRepository(application, dao)

    val hardwareInfo: DeviceHardwareInfo = DeviceIdentifier.collect(application)

    private val _appMode = MutableStateFlow(AppMode.LAUNCHER)
    val appMode: StateFlow<AppMode> = _appMode.asStateFlow()

    private val _activeSaasSection = MutableStateFlow(SaasSection.OVERVIEW)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _trustedClockTick = MutableStateFlow(TrustedTimeProvider.currentTrustedTimeMillis())
    private val _nextPollCountdown = MutableStateFlow(10)
    private val _isCheckingActivation = MutableStateFlow(false)

    // Launcher modals state
    private val _showActivationModal = MutableStateFlow(false)
    private val _showThemeModal = MutableStateFlow(false)
    private val _showNotificationsModal = MutableStateFlow(false)
    private val _showFavoritesModal = MutableStateFlow(false)
    private val _showAllAppsModal = MutableStateFlow(false)
    private val _editingUserSlotIndex = MutableStateFlow<Int?>(null)
    private val _apkInstallPrompt = MutableStateFlow<ApkInstallPromptState?>(null)

    private val currentDeviceFlow = repository.observeDeviceByActivationCode(hardwareInfo.activationCode)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Reseller governing this launcher: either the reseller owning this device, or the primary reseller
    private val launcherResellerFlow: StateFlow<ResellerEntity?> = currentDeviceFlow
        .flatMapLatest { device ->
            if (device != null) {
                repository.observeReseller(device.resellerId)
            } else {
                repository.observePrimaryReseller()
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val loggedInResellerFlow: StateFlow<ResellerEntity?> = repository.loggedInResellerIdFlow
        .flatMapLatest { id ->
            if (id != null) repository.observeReseller(id) else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Launcher combined state
    val launcherState: StateFlow<LauncherUiState> = combine(
        currentDeviceFlow,
        launcherResellerFlow,
        repository.selectedThemeFlow,
        _trustedClockTick,
        _installedApps
    ) { device, reseller, theme, trustedNow, installed ->
        LauncherBaseBundle(device, reseller, theme, trustedNow, installed)
    }.flatMapLatest { base ->
        val resellerId = base.reseller?.id
        val bgFlow = if (resellerId != null) repository.observeSelectedBackground(resellerId) else flowOf(null)
        val adsFlow = if (resellerId != null) repository.observeAdMedia(resellerId) else flowOf(emptyList())
        val slotsFlow = if (resellerId != null) repository.observeAllLayoutSlots(resellerId) else flowOf(emptyList())
        val notesFlow = if (resellerId != null) {
            repository.observeNotificationsForDevice(resellerId, hardwareInfo.activationCode)
        } else {
            flowOf(emptyList())
        }

        combine(
            bgFlow,
            adsFlow,
            slotsFlow,
            notesFlow,
            repository.observeFavorites(),
            repository.observeUserCustomSlots(),
            combine(
                _showActivationModal,
                _showThemeModal,
                _showNotificationsModal,
                _showFavoritesModal,
                _showAllAppsModal
            ) { a, t, n, f, g -> ModalFlags(a, t, n, f, g) },
            combine(
                _editingUserSlotIndex,
                _apkInstallPrompt,
                _nextPollCountdown,
                _isCheckingActivation
            ) { editSlot, apkPrompt, countdown, checking -> AuxFlags(editSlot, apkPrompt, countdown, checking) }
        ) { values ->
            @Suppress("UNCHECKED_CAST")
            val bg = values[0] as BackgroundItemEntity?
            @Suppress("UNCHECKED_CAST")
            val allAds = values[1] as List<AdMediaEntity>
            @Suppress("UNCHECKED_CAST")
            val allSlots = values[2] as List<LayoutSlotEntity>
            @Suppress("UNCHECKED_CAST")
            val notes = values[3] as List<LauncherNotificationEntity>
            @Suppress("UNCHECKED_CAST")
            val favorites = values[4] as List<FavoriteAppEntity>
            @Suppress("UNCHECKED_CAST")
            val userCustomSlots = values[5] as List<UserCustomSlotEntity>
            val modals = values[6] as ModalFlags
            val aux = values[7] as AuxFlags

            val status = base.device?.resolveEffectiveStatus(base.trustedNow)
                ?: DeviceAccountStatus.UNREGISTERED

            val assignedLayout = (base.device?.assignedLayoutNumber ?: 1).coerceIn(1, 4)
            val isFreeLayout = assignedLayout == 4
            val layoutSlots = allSlots.filter { it.layoutNumber == assignedLayout }.sortedBy { it.slotIndex }

            val finalSlots = buildResolvedSlots(
                layoutSlots = layoutSlots,
                isFreeLayout = isFreeLayout,
                userCustomSlots = userCustomSlots
            )

            // Auto-dismiss activation modal the instant device transitions to ACTIVE!
            if (status == DeviceAccountStatus.ACTIVE && modals.showActivation) {
                _showActivationModal.value = false
            }

            LauncherUiState(
                hardwareInfo = hardwareInfo,
                deviceRecord = base.device,
                activationStatus = status,
                trustedNowMillis = base.trustedNow,
                isServerTimeSynced = TrustedTimeProvider.isSyncedWithServer(),
                selectedTheme = base.theme,
                activeBackground = bg,
                customLogoUri = base.reseller?.customLogoUri,
                activeAds = allAds.filter { it.isActive },
                resolvedSlots = finalSlots,
                assignedLayoutNumber = assignedLayout,
                isFreeUserLayout = isFreeLayout,
                notifications = notes,
                unreadNotificationCount = notes.count { !it.isRead },
                favorites = favorites,
                installedApps = base.installed,
                showActivationModal = if (status == DeviceAccountStatus.ACTIVE) false else modals.showActivation,
                showThemeModal = modals.showTheme,
                showNotificationsModal = modals.showNotifications,
                showFavoritesModal = modals.showFavorites,
                showAllAppsModal = modals.showAllApps,
                editingUserSlotIndex = aux.editingUserSlotIndex,
                apkInstallPrompt = aux.apkInstallPrompt,
                nextPollCountdownSeconds = aux.nextPollCountdown,
                isCheckingActivation = aux.isChecking,
                adCacheStats = repository.mediaCacheManager.getCacheStatsSummary()
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LauncherUiState(hardwareInfo = hardwareInfo)
    )

    // SaaS Panel combined state (strictly isolated by loggedInReseller.id)
    val saasPanelState: StateFlow<SaasPanelUiState> = loggedInResellerFlow
        .flatMapLatest { reseller ->
            if (reseller == null) {
                flowOf(SaasPanelUiState())
            } else {
                combine(
                    repository.observeClientsForReseller(reseller.id),
                    repository.observeBackgrounds(reseller.id),
                    repository.observeAdMedia(reseller.id),
                    repository.observeAllLayoutSlots(reseller.id),
                    repository.remoteApiUrlFlow,
                    _activeSaasSection,
                    _trustedClockTick
                ) { values ->
                    @Suppress("UNCHECKED_CAST")
                    val clients = values[0] as List<ClientDeviceEntity>
                    @Suppress("UNCHECKED_CAST")
                    val backgrounds = values[1] as List<BackgroundItemEntity>
                    @Suppress("UNCHECKED_CAST")
                    val ads = values[2] as List<AdMediaEntity>
                    @Suppress("UNCHECKED_CAST")
                    val layoutSlots = values[3] as List<LayoutSlotEntity>
                    val remoteUrl = values[4] as String
                    val section = values[5] as SaasSection
                    val now = values[6] as Long

                    val activeCount = clients.count { it.resolveEffectiveStatus(now) == DeviceAccountStatus.ACTIVE }
                    val expiredCount = clients.count { it.resolveEffectiveStatus(now) == DeviceAccountStatus.EXPIRED }
                    val expiringSoonCount = clients.count { it.isExpiringSoon(now, windowDays = 7) }
                    val onlineCount = clients.count { it.isOnlineNow(now) }

                    SaasPanelUiState(
                        activeReseller = reseller,
                        activeSection = section,
                        clients = clients,
                        backgrounds = backgrounds,
                        ads = ads,
                        allLayoutSlots = layoutSlots,
                        remoteApiUrl = remoteUrl,
                        trustedNowMillis = now,
                        totalDevices = clients.size,
                        activeClients = activeCount,
                        expiredClients = expiredCount,
                        expiringSoonClients = expiringSoonCount,
                        onlineNowCount = onlineCount
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SaasPanelUiState()
        )

    init {
        viewModelScope.launch {
            repository.ensureInitialSeed()
            refreshInstalledApps()
            triggerActivationCheckNow()
        }
        startActivationPollingLoop()
    }

    private fun startActivationPollingLoop() {
        viewModelScope.launch {
            var secondsRemaining = 10
            while (isActive) {
                delay(1000L)
                _trustedClockTick.value = TrustedTimeProvider.currentTrustedTimeMillis()
                secondsRemaining -= 1
                if (secondsRemaining <= 0) {
                    secondsRemaining = 10
                    _nextPollCountdown.value = 10
                    // Perform silent automatic verification every 10s (unlocks automatically without restarting!)
                    val status = repository.checkActivationAndSync(hardwareInfo)
                    _trustedClockTick.value = TrustedTimeProvider.currentTrustedTimeMillis()
                    if (status == DeviceAccountStatus.ACTIVE && _showActivationModal.value) {
                        _showActivationModal.value = false
                        postSnackbar("Dispositivo ativado com sucesso! Acesso liberado automaticamente.")
                    }
                } else {
                    _nextPollCountdown.value = secondsRemaining
                }
            }
        }
    }

    fun triggerActivationCheckNow() {
        viewModelScope.launch {
            _isCheckingActivation.value = true
            val status = repository.checkActivationAndSync(hardwareInfo)
            _trustedClockTick.value = TrustedTimeProvider.currentTrustedTimeMillis()
            _nextPollCountdown.value = 10
            _isCheckingActivation.value = false
            if (status == DeviceAccountStatus.ACTIVE) {
                _showActivationModal.value = false
                postSnackbar("Ativação confirmada pelo servidor!")
            } else {
                postSnackbar("Status atual: ${status.label}. Verificando novamente em 10s.")
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = SystemLauncherHelper.queryInstalledApps(getApplication())
        }
    }

    // --- Mode Navigation ---
    fun openSaasPortal() {
        _loginError.value = null
        val hasSession = loggedInResellerFlow.value != null
        _appMode.value = if (hasSession) AppMode.SAAS_PANEL else AppMode.SAAS_LOGIN
    }

    fun returnToLauncher() {
        _appMode.value = AppMode.LAUNCHER
        viewModelScope.launch {
            repository.checkActivationAndSync(hardwareInfo)
            _trustedClockTick.value = TrustedTimeProvider.currentTrustedTimeMillis()
        }
    }

    fun selectSaasSection(section: SaasSection) {
        _activeSaasSection.value = section
    }

    // --- Launcher Interactions (Enforces Activation Lock Rule!) ---
    private fun requireActivatedOrShowModal(): Boolean {
        val status = launcherState.value.activationStatus
        if (status != DeviceAccountStatus.ACTIVE) {
            _showActivationModal.value = true
            return false
        }
        return true
    }

    fun onThemeIconClicked() {
        if (!requireActivatedOrShowModal()) return
        _showThemeModal.value = true
    }

    fun onWifiIconClicked() {
        // Wi-Fi settings is allowed even from Activation Modal so TV Box can connect to internet!
        val opened = SystemLauncherHelper.openWifiSettings(getApplication())
        if (!opened) {
            postSnackbar("Não foi possível abrir configurações de Wi-Fi neste dispositivo.")
        }
    }

    fun onNotificationsIconClicked() {
        if (!requireActivatedOrShowModal()) return
        _showNotificationsModal.value = true
    }

    fun onFavoritesArrowClicked() {
        if (!requireActivatedOrShowModal()) return
        refreshInstalledApps()
        _showFavoritesModal.value = true
    }

    fun onAppSlotClicked(slot: LayoutSlotEntity) {
        if (!requireActivatedOrShowModal()) return
        if (slot.slotIndex == 4 || slot.packageName == "__APP_GRID__") {
            refreshInstalledApps()
            _editingUserSlotIndex.value = null
            _showAllAppsModal.value = true
            return
        }
        launchAppPackage(slot.appName, slot.packageName, slot.apkUri)
    }

    fun onCustomizeFreeSlotClicked(slotIndex: Int) {
        if (!requireActivatedOrShowModal()) return
        if (!launcherState.value.isFreeUserLayout || slotIndex !in 1..3) return
        refreshInstalledApps()
        _editingUserSlotIndex.value = slotIndex
        _showAllAppsModal.value = true
    }

    fun assignAppToFreeSlot(slotIndex: Int, app: InstalledAppInfo) {
        viewModelScope.launch {
            repository.setUserCustomSlot(slotIndex, app.appName, app.packageName)
            _editingUserSlotIndex.value = null
            _showAllAppsModal.value = false
            postSnackbar("${app.appName} fixado na Posição $slotIndex.")
        }
    }

    fun launchAppPackage(appName: String, packageName: String, apkUri: String? = null) {
        val result = SystemLauncherHelper.launchApp(getApplication(), packageName, apkUri)
        when (result) {
            is LaunchAppResult.Launched -> Unit
            is LaunchAppResult.NotInstalled -> {
                if (!result.apkUrl.isNullOrBlank()) {
                    _apkInstallPrompt.value = ApkInstallPromptState(
                        appName = appName,
                        packageName = packageName,
                        apkSource = result.apkUrl
                    )
                } else {
                    postSnackbar("App $appName ($packageName) não instalado. Cadastre um APK no Painel SaaS para instalar.")
                }
            }
            is LaunchAppResult.Failed -> postSnackbar(result.message)
        }
    }

    fun confirmDownloadAndInstallApk() {
        val prompt = _apkInstallPrompt.value ?: return
        if (prompt.isDownloading) return
        viewModelScope.launch {
            _apkInstallPrompt.update { it?.copy(isDownloading = true, progress = 0f, statusMessage = "Baixando APK...") }
            val result = SystemLauncherHelper.downloadAndTriggerSystemInstaller(
                context = getApplication(),
                apkSource = prompt.apkSource,
                appName = prompt.appName,
                onProgress = { progress ->
                    _apkInstallPrompt.update { it?.copy(progress = progress) }
                }
            )
            result.onSuccess { msg ->
                _apkInstallPrompt.value = null
                postSnackbar(msg)
            }.onFailure { err ->
                _apkInstallPrompt.update {
                    it?.copy(
                        isDownloading = false,
                        statusMessage = "Não foi possível iniciar o instalador: ${err.localizedMessage ?: "erro"}. Você pode abrir no navegador."
                    )
                }
            }
        }
    }

    fun dismissApkInstallPrompt() {
        _apkInstallPrompt.value = null
    }

    fun selectLauncherTheme(themeNumber: Int) {
        viewModelScope.launch {
            repository.setSelectedTheme(themeNumber)
            _showThemeModal.value = false
            postSnackbar("Tema $themeNumber aplicado com sucesso!")
        }
    }

    fun dismissActivationModal() { _showActivationModal.value = false }
    fun dismissThemeModal() { _showThemeModal.value = false }
    fun dismissNotificationsModal() { _showNotificationsModal.value = false }
    fun dismissFavoritesModal() { _showFavoritesModal.value = false }
    fun dismissAllAppsModal() {
        _showAllAppsModal.value = false
        _editingUserSlotIndex.value = null
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        val resellerId = launcherResellerFlow.value?.id ?: return
        viewModelScope.launch {
            repository.markAllNotificationsRead(resellerId, hardwareInfo.activationCode)
        }
    }

    fun toggleFavoriteApp(app: InstalledAppInfo, isCurrentlyFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(app.packageName, app.appName, isCurrentlyFavorite)
        }
    }

    fun removeFavoriteByPackage(packageName: String) {
        viewModelScope.launch {
            repository.toggleFavorite(packageName, "", isCurrentlyFavorite = true)
        }
    }

    // --- SaaS Login & Account ---
    fun loginReseller(email: String, password: String) {
        viewModelScope.launch {
            _loginError.value = null
            val result = repository.authenticateReseller(email, password)
            result.onSuccess {
                _appMode.value = AppMode.SAAS_PANEL
                _activeSaasSection.value = SaasSection.OVERVIEW
            }.onFailure {
                _loginError.value = it.localizedMessage ?: "Falha na autenticação."
            }
        }
    }

    fun registerReseller(displayName: String, email: String, password: String) {
        viewModelScope.launch {
            _loginError.value = null
            val result = repository.registerReseller(displayName, email, password)
            result.onSuccess {
                _appMode.value = AppMode.SAAS_PANEL
                _activeSaasSection.value = SaasSection.OVERVIEW
                postSnackbar("Conta de revenda criada com isolamento de dados!")
            }.onFailure {
                _loginError.value = it.localizedMessage ?: "Não foi possível criar conta."
            }
        }
    }

    fun logoutReseller() {
        viewModelScope.launch {
            repository.logoutReseller()
            _appMode.value = AppMode.SAAS_LOGIN
        }
    }

    fun saveRemoteApiUrl(url: String) {
        viewModelScope.launch {
            repository.setRemoteApiUrl(url)
            postSnackbar(
                if (url.isBlank()) "Modo Painel SaaS Integrado ativo."
                else "Endpoint da API SaaS configurado: $url"
            )
        }
    }

    // --- SaaS Panel CRUD ---
    fun saveClient(
        existingId: Long,
        clientName: String,
        activationCode: String,
        macAddress: String,
        planType: PlanValidityType,
        expiresAtMillis: Long,
        isLifetime: Boolean,
        status: DeviceAccountStatus,
        layoutNumber: Int,
        internalNotes: String
    ) {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        viewModelScope.launch {
            val result = repository.saveClientDevice(
                ClientDeviceEntity(
                    id = existingId,
                    resellerId = resellerId,
                    clientName = clientName.trim(),
                    activationCode = activationCode.trim().uppercase(),
                    macAddress = macAddress.trim().ifBlank { "Auto-detectado" },
                    planType = planType.name,
                    expiresAtMillis = if (isLifetime) 0L else expiresAtMillis,
                    isLifetime = isLifetime,
                    manualStatus = status.name,
                    assignedLayoutNumber = layoutNumber.coerceIn(1, 4),
                    internalNotes = internalNotes.trim(),
                    lastSeenAtMillis = if (activationCode.trim().equals(hardwareInfo.activationCode, ignoreCase = true)) {
                        TrustedTimeProvider.currentTrustedTimeMillis()
                    } else 0L
                )
            )
            result.onSuccess {
                postSnackbar("Cliente salvo com sucesso!")
            }.onFailure {
                postSnackbar(it.localizedMessage ?: "Erro ao salvar cliente.")
            }
        }
    }

    fun deleteClient(deviceId: Long) {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        viewModelScope.launch {
            repository.deleteClientDevice(deviceId, resellerId)
            postSnackbar("Dispositivo removido.")
        }
    }

    fun sendNotificationFromPanel(targetActivationCode: String, title: String, message: String, category: String) {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        if (title.isBlank() || message.isBlank()) {
            postSnackbar("Preencha título e mensagem da notificação.")
            return
        }
        viewModelScope.launch {
            repository.sendNotification(resellerId, targetActivationCode, title, message, category)
            postSnackbar("Aviso enviado para o launcher!")
        }
    }

    fun selectBackground(backgroundId: Long) {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        viewModelScope.launch {
            repository.selectBackground(resellerId, backgroundId)
        }
    }

    fun addBackgroundFromUri(uri: Uri) {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        viewModelScope.launch {
            val savedPath = SystemLauncherHelper.persistUriToInternalMedia(getApplication(), uri, "bg", "jpg")
            if (savedPath != null) {
                repository.addBackground(resellerId, "Upload Local", "UPLOAD", savedPath)
                postSnackbar("Plano de fundo carregado com sucesso!")
            } else {
                postSnackbar("Não foi possível importar a imagem.")
            }
        }
    }

    fun addBackgroundFromUrl(url: String) {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        if (!url.trim().startsWith("http://") && !url.trim().startsWith("https://")) {
            postSnackbar("Informe uma URL válida começando com http:// ou https://")
            return
        }
        viewModelScope.launch {
            repository.addBackground(resellerId, "URL Externa", "URL", url.trim())
            postSnackbar("Plano de fundo adicionado pela URL!")
        }
    }

    fun deleteBackground(id: Long) {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        viewModelScope.launch { repository.deleteCustomBackground(id, resellerId) }
    }

    fun addAdFromUri(uri: Uri, mediaType: AdMediaType) {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        viewModelScope.launch {
            val ext = if (mediaType == AdMediaType.VIDEO) "mp4" else "jpg"
            val saved = SystemLauncherHelper.persistUriToInternalMedia(getApplication(), uri, "ad", ext)
            if (saved != null) {
                repository.addAdMedia(
                    resellerId = resellerId,
                    title = if (mediaType == AdMediaType.VIDEO) "Vídeo Carregado" else "Imagem Carregada",
                    mediaType = mediaType,
                    sourceUri = saved
                )
                postSnackbar("${mediaType.label} adicionado à moldura de publicidade!")
            } else {
                postSnackbar("Falha ao importar mídia.")
            }
        }
    }

    fun addAdFromUrl(title: String, url: String, mediaType: AdMediaType) {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        if (!url.trim().startsWith("http://") && !url.trim().startsWith("https://")) {
            postSnackbar("Informe um link válido (http:// ou https://).")
            return
        }
        viewModelScope.launch {
            repository.addAdMedia(resellerId, title, mediaType, url.trim())
            postSnackbar("Mídia adicionada e armazenada em cache inteligente!")
        }
    }

    fun toggleAdActive(id: Long, active: Boolean) {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        viewModelScope.launch { repository.toggleAdMediaActive(id, resellerId, active) }
    }

    fun deleteAd(id: Long) {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        viewModelScope.launch { repository.deleteAdMedia(id, resellerId) }
    }

    fun persistUploadedMediaFile(uri: Uri, prefix: String, defaultExt: String, onSaved: (String) -> Unit) {
        viewModelScope.launch {
            val saved = SystemLauncherHelper.persistUriToInternalMedia(getApplication(), uri, prefix, defaultExt)
            if (saved != null) {
                onSaved(saved)
            } else {
                postSnackbar("Não foi possível importar o arquivo selecionado.")
            }
        }
    }

    fun saveLayoutConfiguration(layoutNumber: Int, slots: List<LayoutSlotEntity>) {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        viewModelScope.launch {
            val normalized = slots.map { slot ->
                if (slot.slotIndex == 4) {
                    slot.copy(
                        resellerId = resellerId,
                        layoutNumber = layoutNumber,
                        appName = slot.appName.ifBlank { "Apps" },
                        packageName = "__APP_GRID__",
                        iconPreset = "APPS_GRID"
                    )
                } else {
                    slot.copy(resellerId = resellerId, layoutNumber = layoutNumber)
                }
            }
            repository.saveLayoutSlots(normalized)
            postSnackbar("Layout $layoutNumber salvo com sucesso!")
        }
    }

    fun updateResellerLogoFromUri(uri: Uri) {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        viewModelScope.launch {
            val saved = SystemLauncherHelper.persistUriToInternalMedia(getApplication(), uri, "logo", "png")
            if (saved != null) {
                repository.updateResellerLogo(resellerId, saved)
                postSnackbar("Logo customizada aplicada no Launcher!")
            }
        }
    }

    fun updateResellerLogoFromUrl(url: String) {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        viewModelScope.launch {
            repository.updateResellerLogo(resellerId, url.trim().ifBlank { null })
            postSnackbar("Logo atualizada com sucesso!")
        }
    }

    fun resetResellerLogoToDefault() {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        viewModelScope.launch {
            repository.updateResellerLogo(resellerId, null)
            postSnackbar("Logo padrão TV+ Express restaurada!")
        }
    }

    fun updateDownloadUrl(url: String) {
        val resellerId = saasPanelState.value.activeReseller?.id ?: return
        viewModelScope.launch {
            repository.updateResellerDownloadUrl(resellerId, url)
            postSnackbar("Link de download salvo!")
        }
    }

    fun copyDownloadLink(url: String) {
        SystemLauncherHelper.copyToClipboard(getApplication(), "Express Launcher Download", url)
        postSnackbar("Link de download copiado para a área de transferência!")
    }

    fun openDownloadInBrowser(url: String) {
        val ok = SystemLauncherHelper.openUrlInBrowser(getApplication(), url)
        if (!ok) postSnackbar("Não foi possível abrir o navegador para esta URL.")
    }

    fun copyActivationId() {
        SystemLauncherHelper.copyToClipboard(getApplication(), "ID de Ativação", hardwareInfo.activationCode)
        postSnackbar("ID de ativação copiado: ${hardwareInfo.activationCode}")
    }

    fun postSnackbar(message: String) {
        _snackbarMessage.value = message
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    private fun buildResolvedSlots(
        layoutSlots: List<LayoutSlotEntity>,
        isFreeLayout: Boolean,
        userCustomSlots: List<UserCustomSlotEntity>
    ): List<LayoutSlotEntity> {
        val customByIdx = userCustomSlots.associateBy { it.slotIndex }
        val defaults = listOf(
            LayoutSlotEntity(resellerId = 0L, layoutNumber = 1, slotIndex = 1, appName = "tv+ express", packageName = "com.tvexpress", iconPreset = "TV_EXPRESS"),
            LayoutSlotEntity(resellerId = 0L, layoutNumber = 1, slotIndex = 2, appName = "tv+ cinema", packageName = "com.tvexpress.cinema", iconPreset = "TV_CINEMA"),
            LayoutSlotEntity(resellerId = 0L, layoutNumber = 1, slotIndex = 3, appName = "Settings", packageName = "com.android.settings", iconPreset = "SETTINGS"),
            LayoutSlotEntity(resellerId = 0L, layoutNumber = 1, slotIndex = 4, appName = "Apps", packageName = "__APP_GRID__", iconPreset = "APPS_GRID")
        )
        return (1..4).map { idx ->
            val base = layoutSlots.firstOrNull { it.slotIndex == idx } ?: defaults[idx - 1]
            if (isFreeLayout && idx in 1..3) {
                val userChoice = customByIdx[idx]
                if (userChoice != null) {
                    base.copy(
                        appName = userChoice.appName,
                        packageName = userChoice.packageName,
                        iconPreset = "CUSTOM"
                    )
                } else {
                    base
                }
            } else {
                base
            }
        }
    }

    private data class LauncherBaseBundle(
        val device: ClientDeviceEntity?,
        val reseller: ResellerEntity?,
        val theme: Int,
        val trustedNow: Long,
        val installed: List<InstalledAppInfo>
    )

    private data class ModalFlags(
        val showActivation: Boolean,
        val showTheme: Boolean,
        val showNotifications: Boolean,
        val showFavorites: Boolean,
        val showAllApps: Boolean
    )

    private data class AuxFlags(
        val editingUserSlotIndex: Int?,
        val apkInstallPrompt: ApkInstallPromptState?,
        val nextPollCountdown: Int,
        val isChecking: Boolean
    )
}
