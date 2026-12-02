package com.example.ui.panel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.DeviceAccountStatus
import com.example.system.DeviceHardwareInfo
import com.example.system.TrustedTimeProvider
import com.example.ui.components.ExpressLogoImage
import com.example.ui.components.SafeTextToolbarProvider
import com.example.ui.theme.ExpressLimeAccent
import com.example.ui.theme.ExpressVioletBright
import com.example.ui.theme.ExpressVioletPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightCardElevated
import com.example.ui.theme.MidnightCardSurface
import com.example.ui.theme.MidnightNavyBg
import com.example.ui.theme.NeonCyanPrimary
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusExpiredRed
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.TextSecondarySlate
import com.example.viewmodel.ExpressViewModel
import com.example.viewmodel.SaasPanelUiState
import com.example.viewmodel.SaasSection

@Composable
fun SaasPanelScreen(
    panelState: SaasPanelUiState,
    hardwareInfo: DeviceHardwareInfo,
    viewModel: ExpressViewModel
) {
    BackHandler(onBack = { viewModel.returnToLauncher() })

    var showNotifyDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavyBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isWide = maxWidth >= 740.dp

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                SaasSidebar(
                    panelState = panelState,
                    onSelectSection = viewModel::selectSaasSection,
                    onReturnToLauncher = viewModel::returnToLauncher,
                    onLogout = viewModel::logoutReseller
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(20.dp)
                ) {
                    SaasContentRouter(
                        panelState = panelState,
                        hardwareInfo = hardwareInfo,
                        viewModel = viewModel,
                        onOpenNotifyDialog = { showNotifyDialog = true }
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                // Compact Top Bar
                Surface(color = MidnightCardSurface, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ExpressLogoImage(customLogoUri = panelState.activeReseller?.customLogoUri, height = 24.dp)
                                Column {
                                    Text(
                                        text = panelState.activeReseller?.displayName ?: "Painel SaaS",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = panelState.activeReseller?.email.orEmpty(),
                                        color = TextSecondarySlate,
                                        fontSize = 10.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = { viewModel.returnToLauncher() },
                                    modifier = Modifier
                                        .height(38.dp)
                                        .testTag("panel_back_to_launcher_button")
                                ) {
                                    Icon(Icons.Rounded.Tv, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Launcher", fontSize = 12.sp)
                                }
                                IconButton(onClick = { viewModel.logoutReseller() }) {
                                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sair", tint = TextSecondarySlate)
                                }
                            }
                        }

                        // Horizontal Scrollable Nav Pills
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SaasSection.entries.forEach { section ->
                                val selected = panelState.activeSection == section
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) ExpressVioletPrimary else MidnightCardElevated,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { viewModel.selectSaasSection(section) }
                                        .testTag("nav_section_${section.name.lowercase()}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = sectionIcon(section),
                                            contentDescription = null,
                                            tint = if (selected) Color.White else TextSecondarySlate,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = section.title,
                                            color = if (selected) Color.White else TextSecondarySlate,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MidnightBorder)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    SaasContentRouter(
                        panelState = panelState,
                        hardwareInfo = hardwareInfo,
                        viewModel = viewModel,
                        onOpenNotifyDialog = { showNotifyDialog = true }
                    )
                }
            }
        }
    }

    if (showNotifyDialog) {
        SendNotificationDialog(
            clients = panelState.clients,
            currentDeviceCode = hardwareInfo.activationCode,
            onSend = { target, title, msg, cat ->
                viewModel.sendNotificationFromPanel(target, title, msg, cat)
                showNotifyDialog = false
            },
            onDismiss = { showNotifyDialog = false }
        )
    }
}

@Composable
private fun SaasSidebar(
    panelState: SaasPanelUiState,
    onSelectSection: (SaasSection) -> Unit,
    onReturnToLauncher: () -> Unit,
    onLogout: () -> Unit
) {
    Surface(
        color = MidnightCardSurface,
        modifier = Modifier
            .width(232.dp)
            .fillMaxHeight()
            .border(1.dp, MidnightBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).weight(1f)) {
                ExpressLogoImage(customLogoUri = panelState.activeReseller?.customLogoUri, height = 28.dp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = panelState.activeReseller?.displayName ?: "Revenda",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = panelState.activeReseller?.email.orEmpty(),
                    color = TextSecondarySlate,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = MidnightBorder)
                Spacer(modifier = Modifier.height(12.dp))

                SaasSection.entries.forEach { section ->
                    val selected = panelState.activeSection == section
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) ExpressVioletPrimary.copy(alpha = 0.22f) else Color.Transparent)
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) ExpressVioletBright.copy(alpha = 0.5f) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectSection(section) }
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                            .testTag("nav_section_${section.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = sectionIcon(section),
                            contentDescription = null,
                            tint = if (selected) ExpressVioletBright else TextSecondarySlate,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = section.title,
                            color = if (selected) Color.White else TextSecondarySlate,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HorizontalDivider(color = MidnightBorder)
                Button(
                    onClick = onReturnToLauncher,
                    colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("panel_back_to_launcher_button")
                ) {
                    Icon(Icons.Rounded.Tv, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Abrir Launcher TV")
                }
                OutlinedButton(
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sair da Conta")
                }
            }
        }
    }
}

@Composable
private fun SaasContentRouter(
    panelState: SaasPanelUiState,
    hardwareInfo: DeviceHardwareInfo,
    viewModel: ExpressViewModel,
    onOpenNotifyDialog: () -> Unit
) {
    when (panelState.activeSection) {
        SaasSection.OVERVIEW -> SaasOverviewSection(
            panelState = panelState,
            hardwareInfo = hardwareInfo,
            onSaveApiUrl = viewModel::saveRemoteApiUrl,
            onGoToClients = { viewModel.selectSaasSection(SaasSection.CLIENTS) },
            onOpenNotifyDialog = onOpenNotifyDialog
        )
        SaasSection.CLIENTS -> SaasClientsSection(
            panelState = panelState,
            hardwareInfo = hardwareInfo,
            onSaveClient = viewModel::saveClient,
            onDeleteClient = viewModel::deleteClient,
            onSendNotice = viewModel::sendNotificationFromPanel
        )
        SaasSection.BACKGROUNDS -> SaasBackgroundsSection(
            panelState = panelState,
            onSelectBackground = viewModel::selectBackground,
            onAddFromUri = viewModel::addBackgroundFromUri,
            onAddFromUrl = viewModel::addBackgroundFromUrl,
            onDeleteBackground = viewModel::deleteBackground,
            onSaveConfirmed = { viewModel.postSnackbar("Plano de fundo aplicado ao launcher com sucesso!") }
        )
        SaasSection.ADS -> SaasAdsSection(
            panelState = panelState,
            onAddFromUri = viewModel::addAdFromUri,
            onAddFromUrl = viewModel::addAdFromUrl,
            onToggleActive = viewModel::toggleAdActive,
            onDeleteAd = viewModel::deleteAd,
            onSaveConfirmed = { viewModel.postSnackbar("Publicidade salva e sincronizada com o cache do launcher!") }
        )
        SaasSection.APP_GRID -> SaasAppGridSection(
            panelState = panelState,
            onPersistFile = viewModel::persistUploadedMediaFile,
            onSaveLayoutSlots = viewModel::saveLayoutConfiguration
        )
        SaasSection.LAYOUTS -> SaasLayoutsSection(
            panelState = panelState,
            onPersistFile = viewModel::persistUploadedMediaFile,
            onSaveLayoutSlots = viewModel::saveLayoutConfiguration
        )
        SaasSection.LOGO -> SaasLogoSection(
            panelState = panelState,
            onUploadLogoUri = viewModel::updateResellerLogoFromUri,
            onSaveLogoUrl = viewModel::updateResellerLogoFromUrl,
            onResetDefault = viewModel::resetResellerLogoToDefault
        )
        SaasSection.DOWNLOAD -> SaasDownloadSection(
            panelState = panelState,
            onUpdateDownloadUrl = viewModel::updateDownloadUrl,
            onCopyLink = viewModel::copyDownloadLink,
            onDownloadInBrowser = viewModel::openDownloadInBrowser
        )
    }
}

@Composable
private fun SaasOverviewSection(
    panelState: SaasPanelUiState,
    hardwareInfo: DeviceHardwareInfo,
    onSaveApiUrl: (String) -> Unit,
    onGoToClients: () -> Unit,
    onOpenNotifyDialog: () -> Unit
) {
    var apiUrlInput by remember(panelState.remoteApiUrl) { mutableStateOf(panelState.remoteApiUrl) }
    val onlineDevices = remember(panelState.clients, panelState.trustedNowMillis) {
        panelState.clients.filter { it.isOnlineNow(panelState.trustedNowMillis) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Visão Geral", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    text = "Resumo em tempo real da sua conta de revenda • Validação anti-fraude por hora do servidor",
                    color = TextSecondarySlate,
                    fontSize = 12.sp
                )
            }
            Button(
                onClick = onOpenNotifyDialog,
                colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                modifier = Modifier.testTag("overview_send_notification_button")
            ) {
                Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Enviar Aviso")
            }
        }

        // 4 Main Reseller KPI Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OverviewKpiCard(
                label = "Total de Dispositivos",
                value = panelState.totalDevices.toString(),
                icon = Icons.Rounded.Devices,
                accent = ExpressVioletBright,
                modifier = Modifier.weight(1f)
            )
            OverviewKpiCard(
                label = "Clientes Ativos",
                value = panelState.activeClients.toString(),
                icon = Icons.Rounded.CheckCircle,
                accent = StatusActiveGreen,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OverviewKpiCard(
                label = "Clientes Expirados",
                value = panelState.expiredClients.toString(),
                icon = Icons.Rounded.ErrorOutline,
                accent = StatusExpiredRed,
                modifier = Modifier.weight(1f)
            )
            OverviewKpiCard(
                label = "Clientes por Vencer",
                value = panelState.expiringSoonClients.toString(),
                icon = Icons.Rounded.WarningAmber,
                accent = StatusWarningAmber,
                modifier = Modifier.weight(1f)
            )
        }

        // Real-Time Online Telemetry Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MidnightCardSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MidnightBorder, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(StatusActiveGreen)
                        )
                        Text(
                            text = "Dispositivos Online Agora (${panelState.onlineNowCount})",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (TrustedTimeProvider.isSyncedWithServer()) StatusActiveGreen.copy(alpha = 0.15f)
                        else StatusWarningAmber.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = if (TrustedTimeProvider.isSyncedWithServer()) "Relógio Servidor OK" else "Relógio Monotônico",
                            color = if (TrustedTimeProvider.isSyncedWithServer()) StatusActiveGreen else StatusWarningAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (onlineDevices.isEmpty()) {
                    Text(
                        text = "Nenhum dispositivo conectado no último minuto. Cadastre este aparelho (${hardwareInfo.activationCode}) em Gerenciar Clientes para ver a telemetria ao vivo.",
                        color = TextSecondarySlate,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(onClick = onGoToClients) {
                        Text("Ir para Gerenciar Clientes")
                    }
                } else {
                    onlineDevices.forEach { dev ->
                        val st = dev.resolveEffectiveStatus(panelState.trustedNowMillis)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MidnightCardElevated)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(dev.clientName, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(
                                    text = "${dev.activationCode} • MAC ${dev.macAddress} • Layout ${dev.assignedLayoutNumber}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = TextSecondarySlate,
                                    fontSize = 11.sp
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (st == DeviceAccountStatus.ACTIVE) StatusActiveGreen.copy(alpha = 0.18f)
                                else StatusExpiredRed.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "ONLINE • ${st.label}",
                                    color = if (st == DeviceAccountStatus.ACTIVE) StatusActiveGreen else StatusExpiredRed,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // External SaaS API Integration Card (Retrofit / OkHttp)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MidnightCardSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MidnightBorder, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CloudSync, null, tint = NeonCyanPrimary)
                    Text("Integração API SaaS Externa (Retrofit / OkHttp)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Opcional: informe a URL base da sua API REST SaaS para sincronizar ativação (polling 10s), validade pelo servidor e telemetria. Deixe em branco para usar o painel SaaS integrado neste dispositivo.",
                    color = TextSecondarySlate,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = apiUrlInput,
                        onValueChange = { apiUrlInput = it },
                        placeholder = { Text("https://api.seusistema.com/") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onSaveApiUrl(apiUrlInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("Salvar")
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewKpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MidnightCardSurface,
        modifier = modifier.border(1.dp, MidnightBorder, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, color = TextSecondarySlate, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f))
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SendNotificationDialog(
    clients: List<com.example.data.ClientDeviceEntity>,
    currentDeviceCode: String,
    onSend: (targetCode: String, title: String, message: String, category: String) -> Unit,
    onDismiss: () -> Unit
) {
    var targetCode by remember { mutableStateOf("*") }
    var title by remember { mutableStateOf("Aviso de Vencimento") }
    var message by remember { mutableStateOf("Sua assinatura está próxima do vencimento. Entre em contato com o suporte para renovar.") }
    var category by remember { mutableStateOf("EXPIRY") }

    Dialog(onDismissRequest = onDismiss) {
        SafeTextToolbarProvider {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MidnightCardSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MidnightBorder, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Enviar Notificação ao Launcher", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text("O contador sutil de notificações não lidas aparecerá automaticamente no sino do Express Launcher.", color = TextSecondarySlate, fontSize = 12.sp)

                OutlinedTextField(
                    value = targetCode,
                    onValueChange = { targetCode = it },
                    label = { Text("Destinatário (* = todos ou ID de ativação)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { targetCode = "*" }) { Text("Todos (*)", fontSize = 11.sp) }
                    OutlinedButton(onClick = { targetCode = currentDeviceCode }) { Text("Este Aparelho", fontSize = 11.sp) }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título do aviso") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Mensagem") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("EXPIRY" to "Vencimento", "ACCOUNT" to "Conta", "NOTICE" to "Aviso Geral").forEach { (key, lbl) ->
                        val active = category == key
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) ExpressVioletPrimary else MidnightCardElevated,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { category = key }
                        ) {
                            Text(
                                text = lbl,
                                color = Color.White,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSend(targetCode, title, message, category) },
                        colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary)
                    ) {
                        Icon(Icons.Rounded.Send, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enviar")
                    }
                }
            }
        }
        }
    }
}

private fun sectionIcon(section: SaasSection): ImageVector = when (section) {
    SaasSection.OVERVIEW -> Icons.Rounded.Dashboard
    SaasSection.CLIENTS -> Icons.Rounded.Groups
    SaasSection.BACKGROUNDS -> Icons.Rounded.Image
    SaasSection.ADS -> Icons.Rounded.Campaign
    SaasSection.APP_GRID -> Icons.Rounded.Apps
    SaasSection.LAYOUTS -> Icons.Rounded.ViewQuilt
    SaasSection.LOGO -> Icons.Rounded.BrandingWatermark
    SaasSection.DOWNLOAD -> Icons.Rounded.Download
}
