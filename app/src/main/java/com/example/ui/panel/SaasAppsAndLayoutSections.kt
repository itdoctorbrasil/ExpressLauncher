package com.example.ui.panel

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LayoutSlotEntity
import com.example.ui.components.ExpressAppSlotGlyph
import com.example.ui.components.LauncherMiniatureMockup
import com.example.ui.theme.ExpressLimeAccent
import com.example.ui.theme.ExpressVioletBright
import com.example.ui.theme.ExpressVioletPrimary
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightCardElevated
import com.example.ui.theme.MidnightCardSurface
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.TextSecondarySlate
import com.example.viewmodel.SaasPanelUiState

// -----------------------------------------------------------------------------
// 1. GRADE DE APPS (App 1..4 + Live Launcher Mockup in Real Time!)
// -----------------------------------------------------------------------------
@Composable
fun SaasAppGridSection(
    panelState: SaasPanelUiState,
    onPersistFile: (Uri, String, String, (String) -> Unit) -> Unit,
    onSaveLayoutSlots: (layoutNumber: Int, slots: List<LayoutSlotEntity>) -> Unit
) {
    val resellerId = panelState.activeReseller?.id ?: 0L
    val savedLayout1 = remember(panelState.allLayoutSlots) {
        extractSlotsForLayout(panelState.allLayoutSlots, resellerId, 1)
    }

    var draftSlots by remember(savedLayout1) { mutableStateOf(savedLayout1) }
    var pendingIconSlotIndex by remember { mutableIntStateOf(1) }
    var pendingApkSlotIndex by remember { mutableIntStateOf(1) }

    val iconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPersistFile(uri, "app_icon_s$pendingIconSlotIndex", "png") { savedPath ->
                draftSlots = draftSlots.map {
                    if (it.slotIndex == pendingIconSlotIndex) it.copy(iconUri = savedPath) else it
                }
            }
        }
    }

    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPersistFile(uri, "app_apk_s$pendingApkSlotIndex", "apk") { savedPath ->
                draftSlots = draftSlots.map {
                    if (it.slotIndex == pendingApkSlotIndex) it.copy(apkUri = savedPath) else it
                }
            }
        }
    }

    val selectedBg = panelState.backgrounds.firstOrNull { it.isSelected }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val sideBySide = maxWidth >= 680.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Header + Save button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Grade de Apps", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        text = "Configure os 4 espaços principais e visualize o resultado em tempo real na miniatura.",
                        color = TextSecondarySlate,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                    onClick = { onSaveLayoutSlots(1, draftSlots) },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("save_app_grid_button")
                ) {
                    Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.panel_action_save))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (sideBySide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Left: 4 App Editors
                    Column(
                        modifier = Modifier
                            .weight(1.15f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        draftSlots.forEach { slot ->
                            AppSlotEditorCard(
                                slot = slot,
                                isAppGridFixedSlot = false,
                                onUpdate = { updated ->
                                    draftSlots = draftSlots.map { if (it.slotIndex == updated.slotIndex) updated else it }
                                },
                                onPickIcon = {
                                    pendingIconSlotIndex = slot.slotIndex
                                    iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                onPickApk = {
                                    pendingApkSlotIndex = slot.slotIndex
                                    apkPicker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*"))
                                }
                            )
                        }
                    }

                    // Right: Live Real-Time Launcher Mockup!
                    Column(
                        modifier = Modifier.weight(0.85f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiveLauncherMockupPanel(
                            selectedBg = selectedBg,
                            customLogoUri = panelState.activeReseller?.customLogoUri,
                            slots = draftSlots
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiveLauncherMockupPanel(
                        selectedBg = selectedBg,
                        customLogoUri = panelState.activeReseller?.customLogoUri,
                        slots = draftSlots
                    )
                    draftSlots.forEach { slot ->
                        AppSlotEditorCard(
                            slot = slot,
                            isAppGridFixedSlot = false,
                            onUpdate = { updated ->
                                draftSlots = draftSlots.map { if (it.slotIndex == updated.slotIndex) updated else it }
                            },
                            onPickIcon = {
                                pendingIconSlotIndex = slot.slotIndex
                                iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onPickApk = {
                                pendingApkSlotIndex = slot.slotIndex
                                apkPicker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*"))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveLauncherMockupPanel(
    selectedBg: com.example.data.BackgroundItemEntity?,
    customLogoUri: String?,
    slots: List<LayoutSlotEntity>
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MidnightCardSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ExpressVioletBright.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Pré-visualização em Tempo Real", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Surface(shape = RoundedCornerShape(999.dp), color = StatusActiveGreen.copy(alpha = 0.16f)) {
                    Text(
                        text = "MOCKUP AO VIVO",
                        color = StatusActiveGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            LauncherMiniatureMockup(
                themeNumber = 1,
                backgroundItem = selectedBg,
                customLogoUri = customLogoUri,
                slots = slots,
                isHighlighted = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_launcher_mockup")
            )

            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Info, null, tint = TextSecondarySlate, modifier = Modifier.size(15.dp))
                Text(
                    text = "No Android 7.0+ (SDK 24), APKs enviados são baixados para o cache do aparelho e abertos pelo instalador do sistema Android (mediante confirmação do usuário).",
                    color = TextSecondarySlate,
                    fontSize = 11.sp
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 2. LAYOUTS (Layout 1, Layout 2, Layout 3: 3 Apps Fixos | Layout 4: Apps Liberados)
// -----------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SaasLayoutsSection(
    panelState: SaasPanelUiState,
    onPersistFile: (Uri, String, String, (String) -> Unit) -> Unit,
    onSaveLayoutSlots: (layoutNumber: Int, slots: List<LayoutSlotEntity>) -> Unit
) {
    val resellerId = panelState.activeReseller?.id ?: 0L
    var activeLayoutNum by remember { mutableIntStateOf(1) }

    val savedSlots = remember(panelState.allLayoutSlots, activeLayoutNum) {
        extractSlotsForLayout(panelState.allLayoutSlots, resellerId, activeLayoutNum)
    }
    var draftSlots by remember(savedSlots, activeLayoutNum) { mutableStateOf(savedSlots) }

    var pendingIconSlot by remember { mutableIntStateOf(1) }
    var pendingApkSlot by remember { mutableIntStateOf(1) }

    val iconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPersistFile(uri, "layout${activeLayoutNum}_icon_$pendingIconSlot", "png") { savedPath ->
                draftSlots = draftSlots.map {
                    if (it.slotIndex == pendingIconSlot) it.copy(iconUri = savedPath) else it
                }
            }
        }
    }

    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPersistFile(uri, "layout${activeLayoutNum}_apk_$pendingApkSlot", "apk") { savedPath ->
                draftSlots = draftSlots.map {
                    if (it.slotIndex == pendingApkSlot) it.copy(apkUri = savedPath) else it
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Layout", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    text = "Personalize até 4 layouts distintos e aplique a qualquer cliente na aba Gerenciar Clientes.",
                    color = TextSecondarySlate,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = { onSaveLayoutSlots(activeLayoutNum, draftSlots) },
                colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_layout_button")
            ) {
                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.panel_action_save_layout))
            }
        }

        // Layout 1..4 Tabs
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                1 to "Layout 1: 3 Apps Fixos",
                2 to "Layout 2: 3 Apps Fixos",
                3 to "Layout 3: 3 Apps Fixos",
                4 to "Layout 4: Apps Liberados"
            ).forEach { (num, title) ->
                FilterChip(
                    selected = activeLayoutNum == num,
                    onClick = { activeLayoutNum = num },
                    label = { Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                    modifier = Modifier.testTag("layout_tab_$num")
                )
            }
        }

        if (activeLayoutNum == 4) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ExpressLimeAccent.copy(alpha = 0.1f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ExpressLimeAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(Icons.Rounded.LockOpen, null, tint = ExpressLimeAccent, modifier = Modifier.size(28.dp))
                    Column {
                        Text(
                            text = "Layout 4: Apps Liberados para o Cliente Final",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Os 3 primeiros ícones do launcher ficam liberados para o cliente final escolher qualquer aplicativo instalado, preservando fixo apenas o 4º ícone para acionamento da grade de apps do launcher.",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Slots 1..3 configurable (plus read-only fixed Slot 4 explanation)
        draftSlots.take(3).forEach { slot ->
            AppSlotEditorCard(
                slot = slot,
                isAppGridFixedSlot = false,
                onUpdate = { updated ->
                    draftSlots = draftSlots.map { if (it.slotIndex == updated.slotIndex) updated else it }
                },
                onPickIcon = {
                    pendingIconSlot = slot.slotIndex
                    iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onPickApk = {
                    pendingApkSlot = slot.slotIndex
                    apkPicker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*"))
                }
            )
        }

        // Fixed Slot 4 card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MidnightCardElevated,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MidnightBorder, RoundedCornerShape(14.dp))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                ExpressAppSlotGlyph(slot = draftSlots.last(), size = 40.dp)
                Column {
                    Text("Posição 4 — Grade de Apps (Fixo)", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("Sempre preserva o acionamento da grade completa de aplicativos do launcher.", color = TextSecondarySlate, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun AppSlotEditorCard(
    slot: LayoutSlotEntity,
    isAppGridFixedSlot: Boolean,
    onUpdate: (LayoutSlotEntity) -> Unit,
    onPickIcon: () -> Unit,
    onPickApk: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MidnightCardSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MidnightBorder, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExpressAppSlotGlyph(slot = slot, size = 40.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "App ${slot.slotIndex}" + if (slot.slotIndex == 4) " (Grade de Apps)" else "",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (slot.apkUri.isNullOrBlank()) "Nenhum APK anexado" else "APK configurado ✓",
                        color = if (slot.apkUri.isNullOrBlank()) TextSecondarySlate else ExpressLimeAccent,
                        fontSize = 11.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = slot.appName,
                    onValueChange = { onUpdate(slot.copy(appName = it)) },
                    label = { Text("Nome do App") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = slot.packageName,
                    onValueChange = { onUpdate(slot.copy(packageName = it)) },
                    label = { Text("Nome do pacote") },
                    enabled = !isAppGridFixedSlot && slot.slotIndex != 4,
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPickIcon,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Icon(Icons.Rounded.Image, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Upload Ícone", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = onPickApk,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Upload APK", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            OutlinedTextField(
                value = slot.apkUri.orEmpty(),
                onValueChange = { onUpdate(slot.copy(apkUri = it.ifBlank { null })) },
                label = { Text("Link ou arquivo APK (opcional)") },
                placeholder = { Text("https://cdn.exemplo.com/app.apk") },
                leadingIcon = { Icon(Icons.Rounded.Android, null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun extractSlotsForLayout(
    allSlots: List<LayoutSlotEntity>,
    resellerId: Long,
    layoutNumber: Int
): List<LayoutSlotEntity> {
    val existing = allSlots.filter { it.layoutNumber == layoutNumber }.associateBy { it.slotIndex }
    val defaults = listOf(
        LayoutSlotEntity(resellerId = resellerId, layoutNumber = layoutNumber, slotIndex = 1, appName = "tv+ express", packageName = "com.tvexpress", iconPreset = "TV_EXPRESS"),
        LayoutSlotEntity(resellerId = resellerId, layoutNumber = layoutNumber, slotIndex = 2, appName = "tv+ cinema", packageName = "com.tvexpress.cinema", iconPreset = "TV_CINEMA"),
        LayoutSlotEntity(resellerId = resellerId, layoutNumber = layoutNumber, slotIndex = 3, appName = "Settings", packageName = "com.android.settings", iconPreset = "SETTINGS"),
        LayoutSlotEntity(resellerId = resellerId, layoutNumber = layoutNumber, slotIndex = 4, appName = "Apps", packageName = "__APP_GRID__", iconPreset = "APPS_GRID")
    )
    return (1..4).map { idx -> existing[idx] ?: defaults[idx - 1] }
}
