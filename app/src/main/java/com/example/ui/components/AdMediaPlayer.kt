package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.AdMediaEntity
import com.example.data.AdMediaType
import kotlinx.coroutines.delay

@Composable
fun AdShowcaseFrame(
    ads: List<AdMediaEntity>,
    modifier: Modifier = Modifier,
    cornerRadiusDp: Int = 24,
    showIndicators: Boolean = true
) {
    var currentIndex by remember(ads.size) { mutableIntStateOf(0) }
    val safeList = remember(ads) {
        if (ads.isEmpty()) {
            listOf(
                AdMediaEntity(
                    id = -1,
                    resellerId = 0,
                    title = "Express Destaque",
                    mediaType = AdMediaType.IMAGE.name,
                    sourceUri = "PRESET_AD_1",
                    durationSeconds = 8
                )
            )
        } else {
            ads
        }
    }

    val currentAd = safeList[currentIndex.coerceIn(0, safeList.lastIndex)]

    LaunchedEffect(safeList, currentIndex) {
        if (safeList.size > 1) {
            val waitSeconds = currentAd.durationSeconds.coerceIn(5, 60)
            delay(waitSeconds * 1000L)
            currentIndex = (currentIndex + 1) % safeList.size
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadiusDp.dp))
            .background(Color(0xFF0E0B1D))
    ) {
        Crossfade(targetState = currentAd, label = "ad_crossfade") { ad ->
            val mediaType = AdMediaType.fromName(ad.mediaType)
            if (mediaType == AdMediaType.VIDEO && ad.sourceUri != "PRESET_AD_1") {
                AdVideoPlayerSurface(
                    sourceUri = ad.sourceUri,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AdImageSurface(
                    sourceUri = ad.sourceUri,
                    title = ad.title,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Subtle bottom vignette for crisp readability of carousel dots
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.55f)
                    )
                )
        )

        if (showIndicators && safeList.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                safeList.forEachIndexed { idx, _ ->
                    Box(
                        modifier = Modifier
                            .size(width = if (idx == currentIndex) 20.dp else 7.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx == currentIndex) Color.White
                                else Color.White.copy(alpha = 0.35f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun AdImageSurface(
    sourceUri: String,
    title: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    if (sourceUri == "PRESET_AD_1") {
        Image(
            painter = painterResource(id = R.drawable.img_ad_banner_1_1795988791204),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(sourceUri)
                .diskCachePolicy(CachePolicy.ENABLED)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .crossfade(true)
                .build(),
            contentDescription = title,
            placeholder = painterResource(id = R.drawable.img_ad_banner_1_1795988791204),
            error = painterResource(id = R.drawable.img_ad_banner_1_1795988791204),
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun AdVideoPlayerSurface(
    sourceUri: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val exoPlayer = remember(sourceUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(sourceUri)))
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f // Muted autoplay on launcher home for pleasant TV UX
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        },
        update = { view ->
            if (view.player != exoPlayer) {
                view.player = exoPlayer
            }
        },
        modifier = modifier
    )
}
