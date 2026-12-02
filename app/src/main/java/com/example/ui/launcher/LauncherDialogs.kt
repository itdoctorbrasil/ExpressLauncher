package com.example.ui.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.DeviceAccountStatus
import com.example.data.FavoriteAppEntity
import com.example.data.LauncherNotificationEntity
import com.example.system.InstalledAppInfo
import com.example.ui.components.LauncherMiniatureMockup
import com.example.ui.components.SafeTextToolbarProvider
import com.example.ui.theme.ExpressLimeAccent
import com.example.ui.theme.ExpressVioletBright
import com.example.ui.theme.ExpressVioletPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightCardElevated
import com.example.ui.theme.MidnightCardSurface
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusExpiredRed
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.TextSecondarySlate
import com.example.viewmodel.ApkInstallPromptState
import com.example.viewmodel.LauncherUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ActivationLockModal(
    state: LauncherUiState,
    onConfigureWifi: () -> Unit,
    onCheckNow: () -> Unit,
    onCopyId: () -> Unit,
    onDismiss: () -> Unit
) {
    val message = when (state.activationStatus) {
        DeviceAccountStatus.EXPIRED -> stringResource(R.string.launcher_expired_message)
        DeviceAccountStatus.SUSPENDED -> stringResource(R.string.launcher_suspended_message)
        else -> stringResource(R.string.launcher_not_activated_message)
    }

    val primaryFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { primaryFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MidnightCardSurface,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .border(1.5.dp, ExpressVioletPrimary.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                .testTag("activation_lock_modal")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = StatusWarningAmber.copy(alpha = 0.16f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = StatusWarningAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = state.activationStatus.label.uppercase(),
                                color = StatusWarningAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    DpadIconCloseButton(onClick = onDismiss)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = message,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                var idFocused by remember { mutableStateOf(false) }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MidnightCardElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (idFocused) 2.dp else 1.dp,
                            color = if (idFocused) Color.White else ExpressVioletBright.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .onFocusChanged { idFocused = it.isFocused }
                        .focusable()
                        .dpadActivatable(onActivate = onCopyId)
                        .clickable(onClick = onCopyId)
                        .testTag("activation_id_box")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp)
                    ) {
                        Text(
                            text = "ID DE ATIVAÇÃO ÚNICO DO APARELHO",
                            color = TextSecondarySlate,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = state.hardwareInfo.activationCode,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp,
                                color = ExpressLimeAccent
                            )
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copiar ID de ativação",
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "MAC: ${state.hardwareInfo.primaryMacDisplay} • ${state.hardwareInfo.deviceModel}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = TextSecondarySlate,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.isCheckingActivation) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = ExpressVioletBright
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(StatusActiveGreen)
                        )
                    }
                    Text(
                        text = if (state.isCheckingActivation) {
                            "Sincronizando com servidor..."
                        } else {
                            "Verificação automática em ${state.nextPollCountdownSeconds}s (desbloqueio automático)"
                        },
                        color = TextSecondarySlate,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    var wifiFocused by remember { mutableStateOf(false) }
                    OutlinedButton(
                        onClick = onConfigureWifi,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .onFocusChanged { wifiFocused = it.isFocused }
                            .border(
                                width = if (wifiFocused) 2.dp else 0.dp,
                                color = if (wifiFocused) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .dpadActivatable(onActivate = onConfigureWifi)
                            .testTag("modal_configure_wifi_button")
                    ) {
                        Icon(Icons.Rounded.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.launcher_configure_wifi), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    var checkFocused by remember { mutableStateOf(false) }
                    Button(
                        onClick = onCheckNow,
                        colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .focusRequester(primaryFocus)
                            .onFocusChanged { checkFocused = it.isFocused }
                            .border(
                                width = if (checkFocused) 2.dp else 0.dp,
                                color = if (checkFocused) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .dpadActivatable(onActivate = onCheckNow)
                            .testTag("modal_check_activation_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.launcher_check_now), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun ThemePickerModal(
    state: LauncherUiState,
    onSelectTheme: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val requesters = remember { listOf(FocusRequester(), FocusRequester(), FocusRequester()) }
    LaunchedEffect(Unit) {
        delay(80L)
        val idx = (state.selectedTheme - 1).coerceIn(0, 2)
        runCatching { requesters[idx].requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MidnightCardSurface,
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .border(1.dp, MidnightBorder, RoundedCornerShape(24.dp))
                .testTag("theme_picker_modal")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.launcher_theme_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    DpadIconCloseButton(onClick = onDismiss)
                }

                Spacer(modifier = Modifier.height(14.dp))

                val themes = listOf(
                    Triple(1, "Tema 1", "Express Violet • Modelo Base"),
                    Triple(2, "Tema 2", "Cinema Neon • Grade 2x2"),
                    Triple(3, "Tema 3", "Obsidian Gold • Executivo")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    themes.forEachIndexed { idx, (num, title, subtitle) ->
                        val selected = state.selectedTheme == num
                        var focused by remember { mutableStateOf(false) }
                        val scale by animateFloatAsState(
                            targetValue = if (focused) 1.04f else 1f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                            label = "theme_tile_scale"
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .scale(scale)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (focused) ExpressVioletPrimary.copy(alpha = 0.28f)
                                    else if (selected) ExpressVioletPrimary.copy(alpha = 0.16f)
                                    else MidnightCardElevated
                                )
                                .border(
                                    width = if (focused) 2.5.dp else if (selected) 2.dp else 1.dp,
                                    color = if (focused) Color.White else if (selected) ExpressVioletBright else MidnightBorder,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .focusRequester(requesters[idx])
                                .onFocusChanged { focused = it.isFocused }
                                .focusable()
                                .dpadActivatable(onActivate = { onSelectTheme(num) })
                                .clickable { onSelectTheme(num) }
                                .padding(10.dp)
                                .testTag("theme_option_$num")
                        ) {
                            LauncherMiniatureMockup(
                                themeNumber = num,
                                backgroundItem = null,
                                customLogoUri = state.customLogoUri,
                                slots = state.resolvedSlots,
                                isHighlighted = selected || focused,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Selecionado",
                                        tint = ExpressLimeAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = title,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            Text(
                                text = subtitle,
                                color = TextSecondarySlate,
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsModal(
    notifications: List<LauncherNotificationEntity>,
    onMarkRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { closeFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MidnightCardSurface,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .border(1.dp, MidnightBorder, RoundedCornerShape(24.dp))
                .testTag("notifications_modal")
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = ExpressLimeAccent
                        )
                        Text(
                            text = stringResource(R.string.launcher_notifications_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (notifications.any { !it.isRead }) {
                            TextButton(
                                onClick = onMarkAllRead,
                                modifier = Modifier.dpadActivatable(onActivate = onMarkAllRead)
                            ) {
                                Text("Ler todas")
                            }
                        }
                        DpadIconCloseButton(onClick = onDismiss, modifier = Modifier.focusRequester(closeFocus))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (notifications.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        Text(
                            text = "Nenhum aviso do painel no momento.",
                            color = TextSecondarySlate
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.heightIn(max = 260.dp)
                    ) {
                        items(notifications, key = { it.id }) { item ->
                            var focused by remember { mutableStateOf(false) }
                            val badgeColor = when (item.category) {
                                "EXPIRY" -> StatusExpiredRed
                                "ACCOUNT" -> ExpressLimeAccent
                                else -> ExpressVioletBright
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (item.isRead) MidnightCardElevated.copy(alpha = 0.55f) else MidnightCardElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (focused) 2.dp else 1.dp,
                                        color = if (focused) Color.White else if (item.isRead) MidnightBorder else badgeColor.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .onFocusChanged { focused = it.isFocused }
                                    .focusable()
                                    .dpadActivatable(onActivate = { onMarkRead(item.id) })
                                    .clickable { onMarkRead(item.id) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (!item.isRead) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(badgeColor)
                                                )
                                            }
                                            Text(
                                                text = item.title,
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 15.sp
                                            )
                                        }
                                        Text(
                                            text = SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR"))
                                                .format(Date(item.createdAtMillis)),
                                            color = TextSecondarySlate,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = item.message,
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritesModal(
    favorites: List<FavoriteAppEntity>,
    installedApps: List<InstalledAppInfo>,
    onLaunchApp: (String, String) -> Unit,
    onToggleFavorite: (InstalledAppInfo, Boolean) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var showManageMode by remember { mutableStateOf(favorites.isEmpty()) }
    val favSet = remember(favorites) { favorites.map { it.packageName }.toSet() }
    val manageFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { manageFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MidnightCardSurface,
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .border(1.dp, MidnightBorder, RoundedCornerShape(24.dp))
                .testTag("favorites_modal")
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = ExpressLimeAccent)
                        Text(
                            text = stringResource(R.string.launcher_favorites_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        var toggleFocused by remember { mutableStateOf(false) }
                        TextButton(
                            onClick = { showManageMode = !showManageMode },
                            modifier = Modifier
                                .focusRequester(manageFocus)
                                .onFocusChanged { toggleFocused = it.isFocused }
                                .border(
                                    width = if (toggleFocused) 1.5.dp else 0.dp,
                                    color = if (toggleFocused) Color.White else Color.Transparent,
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .dpadActivatable(onActivate = { showManageMode = !showManageMode })
                        ) {
                            Text(if (showManageMode) "Concluir" else "Personalizar")
                        }
                        DpadIconCloseButton(onClick = onDismiss)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (!showManageMode) {
                    if (favorites.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                        ) {
                            Text(
                                text = "Use o botão Personalizar para adicionar ou remover seus aplicativos favoritos.",
                                color = TextSecondarySlate,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 112.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.heightIn(max = 240.dp)
                        ) {
                            items(favorites, key = { it.packageName }) { fav ->
                                val installed = installedApps.firstOrNull { it.packageName == fav.packageName }
                                var focused by remember { mutableStateOf(false) }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (focused) ExpressVioletPrimary.copy(alpha = 0.28f) else MidnightCardElevated,
                                    modifier = Modifier
                                        .border(
                                            width = if (focused) 2.dp else 1.dp,
                                            color = if (focused) Color.White else MidnightBorder,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .onFocusChanged { focused = it.isFocused }
                                        .focusable()
                                        .dpadActivatable(
                                            onActivate = {
                                                onDismiss()
                                                onLaunchApp(fav.appLabel, fav.packageName)
                                            },
                                            onMenuKey = { onRemoveFavorite(fav.packageName) }
                                        )
                                        .clickable {
                                            onDismiss()
                                            onLaunchApp(fav.appLabel, fav.packageName)
                                        }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        InstalledAppIcon(icon = installed?.icon, label = fav.appLabel)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = fav.appLabel,
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        TextButton(
                                            onClick = { onRemoveFavorite(fav.packageName) },
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Text("Remover", fontSize = 11.sp, color = StatusExpiredRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Navegue com o D-pad e pressione OK para adicionar ou remover apps dos Favoritos:",
                        color = TextSecondarySlate,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.heightIn(max = 250.dp)
                    ) {
                        items(installedApps, key = { it.packageName }) { app ->
                            val isFav = app.packageName in favSet
                            var focused by remember { mutableStateOf(false) }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (focused) ExpressVioletPrimary.copy(alpha = 0.28f) else MidnightCardElevated)
                                    .border(
                                        width = if (focused) 2.dp else 1.dp,
                                        color = if (focused) Color.White else MidnightBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .onFocusChanged { focused = it.isFocused }
                                    .focusable()
                                    .dpadActivatable(onActivate = { onToggleFavorite(app, isFav) })
                                    .clickable { onToggleFavorite(app, isFav) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                InstalledAppIcon(icon = app.icon, label = app.appName, sizeDp = 34)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.appName, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text(app.packageName, color = TextSecondarySlate, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = if (isFav) "Remover favorito" else "Adicionar favorito",
                                    tint = if (isFav) ExpressLimeAccent else TextSecondarySlate
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AllAppsGridModal(
    installedApps: List<InstalledAppInfo>,
    editingUserSlotIndex: Int?,
    onAppSelected: (InstalledAppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(installedApps, search) {
        if (search.isBlank()) installedApps
        else installedApps.filter {
            it.appName.contains(search, ignoreCase = true) ||
                it.packageName.contains(search, ignoreCase = true)
        }
    }

    val firstItemFocus = remember { FocusRequester() }
    LaunchedEffect(filtered.isNotEmpty()) {
        if (filtered.isNotEmpty()) {
            delay(80L)
            runCatching { firstItemFocus.requestFocus() }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SafeTextToolbarProvider {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MidnightCardSurface,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .border(1.dp, MidnightBorder, RoundedCornerShape(24.dp))
                .testTag("all_apps_drawer_modal")
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingUserSlotIndex != null) {
                            "Escolher App para Posição $editingUserSlotIndex"
                        } else {
                            stringResource(R.string.launcher_all_apps_title)
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    DpadIconCloseButton(onClick = onDismiss)
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Buscar aplicativo instalado...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (filtered.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                    ) {
                        Text("Nenhum aplicativo encontrado.", color = TextSecondarySlate)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 104.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.heightIn(max = 260.dp)
                    ) {
                        items(filtered.size, key = { filtered[it].packageName }) { index ->
                            val app = filtered[index]
                            var focused by remember { mutableStateOf(false) }
                            val scale by animateFloatAsState(
                                targetValue = if (focused) 1.06f else 1f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                                label = "drawer_app_scale"
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (focused) ExpressVioletPrimary.copy(alpha = 0.30f) else MidnightCardElevated,
                                modifier = Modifier
                                    .scale(scale)
                                    .border(
                                        width = if (focused) 2.dp else 1.dp,
                                        color = if (focused) Color.White else MidnightBorder,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .then(if (index == 0) Modifier.focusRequester(firstItemFocus) else Modifier)
                                    .onFocusChanged { focused = it.isFocused }
                                    .focusable()
                                    .dpadActivatable(onActivate = { onAppSelected(app) })
                                    .clickable { onAppSelected(app) }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    InstalledAppIcon(icon = app.icon, label = app.appName, sizeDp = 42)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = app.appName,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
fun ApkInstallDialog(
    prompt: ApkInstallPromptState,
    onDownloadAndInstall: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onDismiss: () -> Unit
) {
    val downloadFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { downloadFocus.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MidnightCardSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MidnightBorder, RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Instalar ${prompt.appName}",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "O pacote ${prompt.packageName} não está instalado neste aparelho. O Express Launcher fará o download do APK para o cache local e abrirá o instalador padrão do Android (Android 7.0+ requer confirmação do usuário).",
                    color = TextSecondarySlate,
                    fontSize = 13.sp
                )

                if (prompt.isDownloading) {
                    Spacer(modifier = Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { prompt.progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = ExpressVioletBright
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${(prompt.progress * 100).toInt()}% concluído",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }

                prompt.statusMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = msg, color = StatusWarningAmber, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MidnightBorder)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenInBrowser,
                        enabled = !prompt.isDownloading,
                        modifier = Modifier
                            .weight(1f)
                            .dpadActivatable(onActivate = onOpenInBrowser)
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Navegador", fontSize = 12.sp)
                    }
                    Button(
                        onClick = onDownloadAndInstall,
                        enabled = !prompt.isDownloading,
                        colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(downloadFocus)
                            .dpadActivatable(onActivate = onDownloadAndInstall)
                    ) {
                        Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Baixar APK", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DpadIconCloseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    IconButton(
        onClick = onClick,
        modifier = modifier
            .clip(CircleShape)
            .background(if (focused) ExpressVioletPrimary.copy(alpha = 0.35f) else Color.Transparent)
            .border(
                width = if (focused) 1.5.dp else 0.dp,
                color = if (focused) Color.White else Color.Transparent,
                shape = CircleShape
            )
            .onFocusChanged { focused = it.isFocused }
            .dpadActivatable(onActivate = onClick)
    ) {
        Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = if (focused) Color.White else TextSecondarySlate)
    }
}

@Composable
private fun InstalledAppIcon(icon: Drawable?, label: String, sizeDp: Int = 42) {
    val bitmap: ImageBitmap? = remember(icon) {
        icon?.let { drawableToBitmap(it)?.asImageBitmap() }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = label,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ExpressVioletPrimary.copy(alpha = 0.25f))
        ) {
            Icon(
                imageVector = Icons.Rounded.Android,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size((sizeDp * 0.6f).dp)
            )
        }
    }
}

private fun drawableToBitmap(drawable: Drawable): Bitmap? {
    return runCatching {
        val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
        val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bmp
    }.getOrNull()
}
