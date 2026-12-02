@file:OptIn(ExperimentalComposeUiApi::class)

package com.example.ui.launcher

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LayoutSlotEntity
import com.example.ui.components.AdShowcaseFrame
import com.example.ui.components.DottedDownArrowGlyph
import com.example.ui.components.ExpressAppSlotGlyph
import com.example.ui.components.ExpressBackgroundLayer
import com.example.ui.components.ExpressLogoImage
import com.example.ui.theme.CyberCardBg
import com.example.ui.theme.ExecutiveCardBg
import com.example.ui.theme.ExecutiveGoldPrimary
import com.example.ui.theme.ExpressLimeAccent
import com.example.ui.theme.ExpressVioletBright
import com.example.ui.theme.LauncherObsidianCard
import com.example.ui.theme.NeonCyanPrimary
import com.example.ui.theme.OutfitFontFamily
import com.example.viewmodel.LauncherUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun Modifier.dpadActivatable(
    onActivate: () -> Unit,
    onMenuKey: (() -> Unit)? = null,
    onExtraDownKey: (() -> Unit)? = null
): Modifier = this.onKeyEvent { event ->
    if (event.type == KeyEventType.KeyUp) {
        when (event.key) {
            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                onActivate()
                true
            }
            Key.Menu -> {
                if (onMenuKey != null) {
                    onMenuKey()
                    true
                } else false
            }
            else -> false
        }
    } else if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown && onExtraDownKey != null) {
        onExtraDownKey()
        true
    } else {
        false
    }
}

@Composable
fun LauncherScreen(
    state: LauncherUiState,
    onThemeClicked: () -> Unit,
    onWifiClicked: () -> Unit,
    onNotificationsClicked: () -> Unit,
    onFavoritesClicked: () -> Unit,
    onSlotClicked: (LayoutSlotEntity) -> Unit,
    onCustomizeFreeSlotClicked: (Int) -> Unit
) {
    val themeNumber = state.selectedTheme
    val accentColor = when (themeNumber) {
        2 -> NeonCyanPrimary
        3 -> ExecutiveGoldPrimary
        else -> ExpressVioletBright
    }
    val cardSurfaceColor = when (themeNumber) {
        2 -> CyberCardBg
        3 -> ExecutiveCardBg
        else -> LauncherObsidianCard
    }

    var formattedClock by remember { mutableStateOf(formatPortugueseClock(Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            formattedClock = formatPortugueseClock(Date())
            delay(5000L)
        }
    }

    // Explicit 100% D-Pad Focus Graph across Top Bar, 4 App Cards, and Bottom Favorites Arrow
    val themeFocus = remember { FocusRequester() }
    val wifiFocus = remember { FocusRequester() }
    val notifFocus = remember { FocusRequester() }
    val slotFocus0 = remember { FocusRequester() }
    val slotFocus1 = remember { FocusRequester() }
    val slotFocus2 = remember { FocusRequester() }
    val slotFocus3 = remember { FocusRequester() }
    val favoritesFocus = remember { FocusRequester() }
    val slotRequesters = remember { listOf(slotFocus0, slotFocus1, slotFocus2, slotFocus3) }

    val anyModalOpen = state.showActivationModal ||
        state.showThemeModal ||
        state.showNotificationsModal ||
        state.showFavoritesModal ||
        state.showAllAppsModal ||
        state.apkInstallPrompt != null

    // Automatically focus first app slot on launch and restore focus when any modal closes
    LaunchedEffect(anyModalOpen, state.selectedTheme) {
        if (!anyModalOpen) {
            delay(80L)
            runCatching { slotFocus0.requestFocus() }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ExpressBackgroundLayer(
            themeNumber = themeNumber,
            backgroundItem = state.activeBackground
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp)
        ) {
            val isLandscapeOrWide = maxWidth >= 560.dp || maxWidth > maxHeight
            val isCompactHeight = maxHeight < 460.dp
            val topIconSize = if (isCompactHeight) 42.dp else 48.dp
            val bottomBarHeight = if (isCompactHeight) 48.dp else 56.dp
            val logoHeight = if (isCompactHeight) 30.dp else 38.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // --- TOP BAR: Clean Date/Time (Left, matching ExpressLauncher_model.jpeg) + D-Pad Icons (Right) ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formattedClock,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (isCompactHeight) 22.sp else 26.sp,
                        color = Color.White,
                        modifier = Modifier.testTag("launcher_clock_text")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LauncherTopIconButton(
                            icon = Icons.Rounded.Palette,
                            contentDescription = "Trocar tema do launcher",
                            accentColor = accentColor,
                            sizeDp = topIconSize,
                            testTag = "launcher_theme_button",
                            modifier = Modifier
                                .focusRequester(themeFocus)
                                .focusProperties {
                                    left = FocusRequester.Cancel
                                    right = wifiFocus
                                    up = FocusRequester.Cancel
                                    down = slotFocus0
                                },
                            onClick = onThemeClicked
                        )
                        LauncherTopIconButton(
                            icon = Icons.Rounded.Wifi,
                            contentDescription = "Configurações de Wi-Fi",
                            accentColor = accentColor,
                            sizeDp = topIconSize,
                            testTag = "launcher_wifi_button",
                            modifier = Modifier
                                .focusRequester(wifiFocus)
                                .focusProperties {
                                    left = themeFocus
                                    right = notifFocus
                                    up = FocusRequester.Cancel
                                    down = slotFocus1
                                },
                            onClick = onWifiClicked
                        )
                        LauncherNotificationIconButton(
                            unreadCount = state.unreadNotificationCount,
                            accentColor = accentColor,
                            sizeDp = topIconSize,
                            modifier = Modifier
                                .focusRequester(notifFocus)
                                .focusProperties {
                                    left = wifiFocus
                                    right = FocusRequester.Cancel
                                    up = FocusRequester.Cancel
                                    down = slotFocus2
                                },
                            onClick = onNotificationsClicked
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 12.dp))

                // --- MAIN STAGE (weight 1f guarantees bottom bar & favorites arrow NEVER clip in 16:9!) ---
                if (isLandscapeOrWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactHeight) 14.dp else 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AdShowcaseFrame(
                            ads = state.activeAds,
                            cornerRadiusDp = if (themeNumber == 3) 18 else 22,
                            modifier = Modifier
                                .weight(0.46f)
                                .fillMaxHeight(if (isCompactHeight) 0.96f else 0.90f)
                                .border(
                                    width = if (themeNumber == 3) 1.5.dp else 1.dp,
                                    color = if (themeNumber == 3) ExecutiveGoldPrimary.copy(alpha = 0.55f)
                                    else Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(if (themeNumber == 3) 18.dp else 22.dp)
                                )
                                .testTag("launcher_ad_frame")
                        )

                        Box(
                            modifier = Modifier
                                .weight(0.54f)
                                .fillMaxHeight(if (isCompactHeight) 0.96f else 0.90f)
                        ) {
                            LauncherAppGridStage(
                                themeNumber = themeNumber,
                                slots = state.resolvedSlots,
                                cardColor = cardSurfaceColor,
                                accentColor = accentColor,
                                isFreeUserLayout = state.isFreeUserLayout,
                                isCompactHeight = isCompactHeight,
                                slotRequesters = slotRequesters,
                                topRequesters = listOf(themeFocus, wifiFocus, notifFocus, notifFocus),
                                favoritesRequester = favoritesFocus,
                                onSlotClicked = onSlotClicked,
                                onCustomizeFreeSlotClicked = onCustomizeFreeSlotClicked
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AdShowcaseFrame(
                            ads = state.activeAds,
                            cornerRadiusDp = 20,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                                .testTag("launcher_ad_frame")
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            LauncherAppGridStage(
                                themeNumber = themeNumber,
                                slots = state.resolvedSlots,
                                cardColor = cardSurfaceColor,
                                accentColor = accentColor,
                                isFreeUserLayout = state.isFreeUserLayout,
                                isCompactHeight = isCompactHeight,
                                slotRequesters = slotRequesters,
                                topRequesters = listOf(themeFocus, wifiFocus, notifFocus, notifFocus),
                                favoritesRequester = favoritesFocus,
                                onSlotClicked = onSlotClicked,
                                onCustomizeFreeSlotClicked = onCustomizeFreeSlotClicked,
                                isCompactPortrait = true
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 6.dp else 10.dp))

                // --- BOTTOM BAR: Crisp Larger Logo (Bottom-Left) + D-Pad Favorites Down-Arrow (Bottom-Center) ---
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(bottomBarHeight)
                ) {
                    // Bottom-left Reseller Logo (trimmed & sharpened Logo.png or custom panel logo)
                    ExpressLogoImage(
                        customLogoUri = state.customLogoUri,
                        height = logoHeight,
                        withContrastBackdrop = true,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .testTag("launcher_logo_image")
                    )

                    // Bottom-center Dotted Down Arrow for Favorites Menu — 100% D-Pad focusable & visible
                    FavoritesDownArrowButton(
                        accentColor = accentColor,
                        arrowTint = if (themeNumber == 3) ExecutiveGoldPrimary else Color.White,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .focusRequester(favoritesFocus)
                            .focusProperties {
                                up = slotFocus0
                                down = FocusRequester.Cancel
                                left = FocusRequester.Cancel
                                right = FocusRequester.Cancel
                            },
                        onClick = onFavoritesClicked
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoritesDownArrowButton(
    accentColor: Color,
    arrowTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.2f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "fav_arrow_scale"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "fav_arrow_float_transition")
    val floatOffsetDp by infiniteTransition.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fav_arrow_float_offset"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .scale(scale)
            .height(48.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .dpadActivatable(
                onActivate = onClick,
                onExtraDownKey = onClick
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
            .testTag("launcher_favorites_arrow")
    ) {
        DottedDownArrowGlyph(
            tint = if (focused) accentColor else arrowTint,
            modifier = Modifier.graphicsLayer {
                translationY = floatOffsetDp.dp.toPx()
            }
        )
        if (focused) {
            Text(
                text = "Favoritos",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun LauncherAppGridStage(
    themeNumber: Int,
    slots: List<LayoutSlotEntity>,
    cardColor: Color,
    accentColor: Color,
    isFreeUserLayout: Boolean,
    isCompactHeight: Boolean,
    slotRequesters: List<FocusRequester>,
    topRequesters: List<FocusRequester>,
    favoritesRequester: FocusRequester,
    onSlotClicked: (LayoutSlotEntity) -> Unit,
    onCustomizeFreeSlotClicked: (Int) -> Unit,
    isCompactPortrait: Boolean = false
) {
    val safeSlots = slots.take(4)

    if (themeNumber == 2 || isCompactPortrait) {
        // 2x2 Modern Grid (Theme 2 Cinema Neon OR Portrait compact mode) with full 2D D-Pad wiring
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                safeSlots.take(2).forEachIndexed { idx, slot ->
                    val req = slotRequesters[idx]
                    LauncherAppCard(
                        slot = slot,
                        themeNumber = themeNumber,
                        cardColor = cardColor,
                        accentColor = accentColor,
                        canUserEdit = isFreeUserLayout && slot.slotIndex in 1..3,
                        isHorizontalTile = themeNumber == 2 && !isCompactPortrait,
                        isCompactHeight = isCompactHeight,
                        onClick = { onSlotClicked(slot) },
                        onEditSlot = { onCustomizeFreeSlotClicked(slot.slotIndex) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .focusRequester(req)
                            .focusProperties {
                                left = if (idx == 0) FocusRequester.Cancel else slotRequesters[0]
                                right = if (idx == 0) slotRequesters[1] else FocusRequester.Cancel
                                up = if (idx == 0) topRequesters[0] else topRequesters[2]
                                down = slotRequesters[idx + 2]
                            }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                safeSlots.drop(2).take(2).forEachIndexed { offset, slot ->
                    val idx = offset + 2
                    val req = slotRequesters[idx]
                    LauncherAppCard(
                        slot = slot,
                        themeNumber = themeNumber,
                        cardColor = cardColor,
                        accentColor = accentColor,
                        canUserEdit = isFreeUserLayout && slot.slotIndex in 1..3,
                        isHorizontalTile = themeNumber == 2 && !isCompactPortrait,
                        isCompactHeight = isCompactHeight,
                        onClick = { onSlotClicked(slot) },
                        onEditSlot = { onCustomizeFreeSlotClicked(slot.slotIndex) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .focusRequester(req)
                            .focusProperties {
                                left = if (offset == 0) FocusRequester.Cancel else slotRequesters[2]
                                right = if (offset == 0) slotRequesters[3] else FocusRequester.Cancel
                                up = slotRequesters[offset]
                                down = favoritesRequester
                            }
                    )
                }
            }
        }
    } else {
        // Theme 1 (ExpressLauncher_model.jpeg 4 tall vertical obsidian pillars) & Theme 3 (Executive Gold pillars)
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 12.dp)
        ) {
            safeSlots.forEachIndexed { idx, slot ->
                val req = slotRequesters[idx]
                LauncherAppCard(
                    slot = slot,
                    themeNumber = themeNumber,
                    cardColor = cardColor,
                    accentColor = accentColor,
                    canUserEdit = isFreeUserLayout && slot.slotIndex in 1..3,
                    isHorizontalTile = false,
                    isCompactHeight = isCompactHeight,
                    onClick = { onSlotClicked(slot) },
                    onEditSlot = { onCustomizeFreeSlotClicked(slot.slotIndex) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .focusRequester(req)
                        .focusProperties {
                            left = if (idx > 0) slotRequesters[idx - 1] else FocusRequester.Cancel
                            right = if (idx < safeSlots.lastIndex) slotRequesters[idx + 1] else FocusRequester.Cancel
                            up = topRequesters[idx.coerceIn(0, topRequesters.lastIndex)]
                            down = favoritesRequester
                        }
                )
            }
        }
    }
}

@Composable
private fun LauncherAppCard(
    slot: LayoutSlotEntity,
    themeNumber: Int,
    cardColor: Color,
    accentColor: Color,
    canUserEdit: Boolean,
    isHorizontalTile: Boolean,
    isCompactHeight: Boolean,
    onClick: () -> Unit,
    onEditSlot: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.045f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "card_focus_scale"
    )
    val isAppsCard = slot.slotIndex == 4 || slot.iconPreset == "APPS_GRID"
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            themeNumber == 3 -> ExecutiveGoldPrimary.copy(alpha = 0.35f)
            else -> Color.White.copy(alpha = 0.08f)
        },
        label = "card_border"
    )
    val outerGlowColor by animateColorAsState(
        targetValue = if (isFocused) accentColor.copy(alpha = 0.32f) else Color.Transparent,
        label = "card_outer_glow"
    )

    val cornerShape = RoundedCornerShape(if (themeNumber == 1) 22.dp else 18.dp)

    Box(
        modifier = modifier
            .scale(scale)
            .clip(cornerShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        if (isFocused) cardColor.copy(alpha = 1f) else cardColor.copy(alpha = 0.94f),
                        if (isFocused) accentColor.copy(alpha = 0.24f) else cardColor.copy(alpha = 0.86f)
                    )
                )
            )
            .border(
                width = if (isFocused) 2.5.dp else 1.dp,
                color = borderColor,
                shape = cornerShape
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .dpadActivatable(
                onActivate = onClick,
                onMenuKey = if (canUserEdit) onEditSlot else null
            )
            .clickable(onClick = onClick)
            .testTag("launcher_app_slot_${slot.slotIndex}")
            .padding(if (isCompactHeight) 8.dp else 12.dp)
    ) {
        if (outerGlowColor != Color.Transparent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(outerGlowColor, cornerShape)
            )
        }

        if (isHorizontalTile) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(if (isFocused) Color.White else accentColor.copy(alpha = 0.55f))
                )
                ExpressAppSlotGlyph(
                    slot = slot,
                    size = if (isCompactHeight) 38.dp else 46.dp,
                    accentColor = accentColor
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slot.appName,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (isCompactHeight) 13.sp else 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isAppsCard) "Todos os apps" else slot.packageName.substringAfterLast('.'),
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ExpressAppSlotGlyph(
                    slot = slot,
                    size = if (isCompactHeight) 44.dp else 56.dp,
                    accentColor = accentColor
                )
                Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 14.dp))
                if (slot.iconPreset == "TV_EXPRESS" && slot.appName.contains("express", ignoreCase = true)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("tv", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = if (isCompactHeight) 15.sp else 17.sp)
                        Text("+", color = ExpressLimeAccent, fontWeight = FontWeight.ExtraBold, fontSize = if (isCompactHeight) 16.sp else 18.sp)
                    }
                    Text(
                        text = "express",
                        color = if (isFocused) Color.White else accentColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (isCompactHeight) 12.sp else 14.sp,
                        maxLines = 1
                    )
                } else if (slot.iconPreset == "TV_CINEMA" && slot.appName.contains("cinema", ignoreCase = true)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("tv", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = if (isCompactHeight) 15.sp else 17.sp)
                        Text("+", color = ExpressLimeAccent, fontWeight = FontWeight.ExtraBold, fontSize = if (isCompactHeight) 16.sp else 18.sp)
                    }
                    Text(
                        text = "cinema",
                        color = if (isFocused) Color.White else accentColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (isCompactHeight) 12.sp else 14.sp,
                        maxLines = 1
                    )
                } else {
                    Text(
                        text = slot.appName,
                        color = if (isFocused) Color.White else if (themeNumber == 3) Color(0xFFFDE68A) else Color(0xFFC4B5FD),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (isCompactHeight) 12.sp else 14.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (canUserEdit) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.28f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onEditSlot)
                    .testTag("edit_free_slot_${slot.slotIndex}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Personalizar posição ${slot.slotIndex}",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LauncherTopIconButton(
    icon: ImageVector,
    contentDescription: String,
    accentColor: Color,
    sizeDp: androidx.compose.ui.unit.Dp,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "top_icon_scale"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .size(sizeDp)
            .clip(CircleShape)
            .background(if (focused) accentColor.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.06f))
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = if (focused) Color.White else Color.Transparent,
                shape = CircleShape
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .dpadActivatable(onActivate = onClick)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (focused) Color.White else Color.White.copy(alpha = 0.88f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun LauncherNotificationIconButton(
    unreadCount: Int,
    accentColor: Color,
    sizeDp: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "notif_icon_scale"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .size(sizeDp)
            .clip(CircleShape)
            .background(if (focused) accentColor.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.06f))
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = if (focused) Color.White else Color.Transparent,
                shape = CircleShape
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .dpadActivatable(onActivate = onClick)
            .clickable(onClick = onClick)
            .testTag("launcher_notifications_button")
    ) {
        Icon(
            imageVector = Icons.Outlined.Notifications,
            contentDescription = "Notificações da conta",
            tint = if (focused) Color.White else Color.White.copy(alpha = 0.88f),
            modifier = Modifier.size(22.dp)
        )
        if (unreadCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 4.dp)
                    .size(17.dp)
                    .clip(CircleShape)
                    .background(ExpressLimeAccent)
            ) {
                Text(
                    text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                    color = Color(0xFF0A1400),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

private fun formatPortugueseClock(date: Date): String {
    val locale = Locale("pt", "BR")
    val raw = SimpleDateFormat("EEE, dd MMM HH:mm", locale).format(date)
    return raw.replace(".", "").split(" ").joinToString(" ") { word ->
        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }
}
