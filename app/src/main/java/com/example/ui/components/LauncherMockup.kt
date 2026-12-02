package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.BackgroundItemEntity
import com.example.data.LayoutSlotEntity
import com.example.ui.theme.CyberCardBg
import com.example.ui.theme.CyberDarkBg
import com.example.ui.theme.ExecutiveCardBg
import com.example.ui.theme.ExecutiveCharcoalBg
import com.example.ui.theme.ExecutiveGoldPrimary
import com.example.ui.theme.ExpressLimeAccent
import com.example.ui.theme.ExpressVioletBright
import com.example.ui.theme.ExpressVioletPrimary
import com.example.ui.theme.LauncherObsidianCard
import com.example.ui.theme.NeonCyanPrimary

@Composable
fun ExpressBackgroundLayer(
    themeNumber: Int,
    backgroundItem: BackgroundItemEntity?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val key = backgroundItem?.uriOrPresetKey.orEmpty()
    val sourceType = backgroundItem?.sourceType.orEmpty()

    Box(modifier = modifier.fillMaxSize()) {
        when {
            sourceType == "UPLOAD" || sourceType == "URL" -> {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(key)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Plano de fundo do launcher",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                )
            }
            key == "PRESET_CYBER" || (key.isBlank() && themeNumber == 2) -> {
                Image(
                    painter = painterResource(id = R.drawable.img_bg_cyber_1795988793735),
                    contentDescription = "Fundo Cyber Cyan",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            key == "PRESET_GOLD" || (key.isBlank() && themeNumber == 3) -> {
                Image(
                    painter = painterResource(id = R.drawable.img_bg_gold_1795988793669),
                    contentDescription = "Fundo Obsidian Gold",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            key == "PRESET_NEBULA" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF3B0764),
                                    Color(0xFF140826),
                                    Color(0xFF060410)
                                ),
                                radius = 1400f
                            )
                        )
                )
            }
            else -> {
                // Default Cosmic Violet matching ExpressLauncher_model.jpeg
                Image(
                    painter = painterResource(id = R.drawable.img_bg_violet_1795988792870),
                    contentDescription = "Fundo Violeta Cósmico",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Ambient violet-indigo polish matching the reference glow
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0xCC120733),
                                0.55f to Color(0x441B0B4C),
                                1.0f to Color(0x99380D84)
                            )
                        )
                )
            }
        }
    }
}

@Composable
fun ExpressLogoImage(
    customLogoUri: String?,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp,
    withContrastBackdrop: Boolean = false
) {
    val context = LocalContext.current
    val contentModifier = if (withContrastBackdrop) {
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.24f))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    } else {
        modifier
    }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = contentModifier
    ) {
        if (!customLogoUri.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(customLogoUri)
                    .crossfade(true)
                    .build(),
                contentDescription = "Logo customizada do revendedor",
                contentScale = ContentScale.Fit,
                error = painterResource(id = R.drawable.logo_express_default),
                modifier = Modifier.height(height)
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.logo_express_default),
                contentDescription = "Logo Express Launcher",
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(height)
            )
        }
    }
}

@Composable
fun ExpressAppSlotGlyph(
    slot: LayoutSlotEntity,
    size: Dp = 44.dp,
    accentColor: Color = ExpressVioletBright
) {
    val context = LocalContext.current
    if (!slot.iconUri.isNullOrBlank()) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(slot.iconUri)
                .crossfade(true)
                .build(),
            contentDescription = slot.appName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(14.dp))
        )
        return
    }

    when (slot.iconPreset) {
        "TV_EXPRESS" -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF9333EA), Color(0xFFF59E0B))
                        )
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = slot.appName,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.62f)
                )
            }
        }
        "TV_CINEMA" -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF7C3AED), Color(0xFF3B0764))
                        )
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Movie,
                    contentDescription = slot.appName,
                    tint = Color(0xFFD8B4FE),
                    modifier = Modifier.size(size * 0.6f)
                )
            }
        }
        "SETTINGS" -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.2.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = slot.appName,
                    tint = accentColor,
                    modifier = Modifier.size(size * 0.6f)
                )
            }
        }
        "APPS_GRID" -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFF8B5CF6))
                        )
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = slot.appName,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.62f)
                )
            }
        }
        else -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.18f))
                    .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            ) {
                Text(
                    text = slot.appName.take(2).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.34f).sp
                )
            }
        }
    }
}

/**
 * Miniature real-time Express Launcher preview used in:
 * 1. The SaaS Panel "Grade de Apps" live mockup
 * 2. The Launcher Theme Switcher popup (Tema 1, Tema 2, Tema 3)
 */
@Composable
fun LauncherMiniatureMockup(
    themeNumber: Int,
    backgroundItem: BackgroundItemEntity?,
    customLogoUri: String?,
    slots: List<LayoutSlotEntity>,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false
) {
    val accent = when (themeNumber) {
        2 -> NeonCyanPrimary
        3 -> ExecutiveGoldPrimary
        else -> ExpressVioletBright
    }
    val cardColor = when (themeNumber) {
        2 -> CyberCardBg
        3 -> ExecutiveCardBg
        else -> LauncherObsidianCard
    }

    Box(
        modifier = modifier
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (isHighlighted) 2.5.dp else 1.dp,
                color = if (isHighlighted) accent else Color.White.copy(alpha = 0.18f),
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        ExpressBackgroundLayer(
            themeNumber = themeNumber,
            backgroundItem = if (backgroundItem != null) backgroundItem else BackgroundItemEntity(
                resellerId = 0L,
                title = "",
                sourceType = "PRESET",
                uriOrPresetKey = when (themeNumber) {
                    2 -> "PRESET_CYBER"
                    3 -> "PRESET_GOLD"
                    else -> "PRESET_VIOLET"
                }
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: clock + 3 icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Qui, 26 Nov 20:22",
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.Palette, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(9.dp))
                    Icon(Icons.Rounded.Wifi, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(9.dp))
                    Icon(Icons.Rounded.Notifications, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(9.dp))
                }
            }

            // Center row: Ad frame + 4 app cards (varying geometry by theme!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Ad frame preview
                Image(
                    painter = painterResource(id = R.drawable.img_ad_banner_1_1795988791204),
                    contentDescription = "Miniatura publicidade",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .border(
                            0.8.dp,
                            accent.copy(alpha = if (themeNumber == 3) 0.7f else 0.25f),
                            RoundedCornerShape(8.dp)
                        )
                )

                // Apps area varies across the 3 themes
                val safeSlots = slots.take(4)
                if (themeNumber == 2) {
                    // Tema 2: Modern 2x2 tiles
                    Column(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            safeSlots.take(2).forEach { s ->
                                MiniTile(s, cardColor, accent, Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            safeSlots.drop(2).take(2).forEach { s ->
                                MiniTile(s, cardColor, accent, Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                    }
                } else {
                    // Tema 1 (vertical pillars) & Tema 3 (framed executive pillars)
                    Row(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        safeSlots.forEach { slot ->
                            MiniTile(
                                slot = slot,
                                cardColor = cardColor,
                                accent = accent,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }

            // Bottom bar: logo + down arrow
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressLogoImage(customLogoUri = customLogoUri, height = 11.dp)
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.size(11.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(24.dp))
            }
        }
    }
}

@Composable
private fun MiniTile(
    slot: LayoutSlotEntity,
    cardColor: Color,
    accent: Color,
    modifier: Modifier,
    focused: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(cardColor.copy(alpha = 0.92f))
            .border(
                width = if (focused) 1.2.dp else 0.5.dp,
                color = if (focused) accent else Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(7.dp)
            )
            .padding(3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        ExpressAppSlotGlyph(slot = slot, size = 16.dp, accentColor = accent)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = slot.appName,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 6.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DottedDownArrowGlyph(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(width = 28.dp, height = 22.dp)) {
        val cx = size.width / 2f
        val r = 2.1.dp.toPx()
        // Vertical dotted stem
        drawCircle(tint.copy(alpha = 0.35f), r * 0.75f, Offset(cx, size.height * 0.15f))
        drawCircle(tint.copy(alpha = 0.6f), r * 0.85f, Offset(cx, size.height * 0.42f))
        drawCircle(tint.copy(alpha = 0.9f), r, Offset(cx, size.height * 0.68f))
        // Arrow head dots
        drawCircle(tint, r * 1.05f, Offset(cx, size.height * 0.9f))
        drawCircle(tint.copy(alpha = 0.9f), r * 0.95f, Offset(cx - 6.dp.toPx(), size.height * 0.68f))
        drawCircle(tint.copy(alpha = 0.9f), r * 0.95f, Offset(cx + 6.dp.toPx(), size.height * 0.68f))
    }
}
