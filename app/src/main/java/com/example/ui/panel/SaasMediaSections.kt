package com.example.ui.panel

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AdMediaType
import com.example.data.BackgroundItemEntity
import com.example.ui.components.ExpressBackgroundLayer
import com.example.ui.components.ExpressLogoImage
import com.example.ui.theme.ExpressLimeAccent
import com.example.ui.theme.ExpressVioletBright
import com.example.ui.theme.ExpressVioletPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightCardElevated
import com.example.ui.theme.MidnightCardSurface
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusExpiredRed
import com.example.ui.theme.TextSecondarySlate
import com.example.viewmodel.SaasPanelUiState

// -----------------------------------------------------------------------------
// 1. PLANO DE FUNDO
// -----------------------------------------------------------------------------
@Composable
fun SaasBackgroundsSection(
    panelState: SaasPanelUiState,
    onSelectBackground: (Long) -> Unit,
    onAddFromUri: (Uri) -> Unit,
    onAddFromUrl: (String) -> Unit,
    onDeleteBackground: (Long) -> Unit,
    onSaveConfirmed: () -> Unit
) {
    var manualUrl by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let(onAddFromUri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with top "Salvar" button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Plano de Fundo", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    text = "Escolha entre 4 fundos pré-definidos, envie do dispositivo ou informe uma URL.",
                    color = TextSecondarySlate,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = onSaveConfirmed,
                colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_backgrounds_button")
            ) {
                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.panel_action_save))
            }
        }

        // Upload & URL Controls
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MidnightCardSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MidnightBorder, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("upload_background_button")
                ) {
                    Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Upload de Imagem do Dispositivo / Computador")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = manualUrl,
                        onValueChange = { manualUrl = it },
                        placeholder = { Text("https://exemplo.com/fundo-tv.jpg") },
                        label = { Text("Inserir URL da imagem manualmente") },
                        leadingIcon = { Icon(Icons.Rounded.Link, null) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onAddFromUrl(manualUrl)
                            manualUrl = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("add_background_url_button")
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Adicionar")
                    }
                }
            }
        }

        // Background Grid (4 presets + custom uploads/URLs)
        Text("Fundos Disponíveis", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)

        val rows = panelState.backgrounds.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { bg ->
                    BackgroundOptionCard(
                        bg = bg,
                        onSelect = { onSelectBackground(bg.id) },
                        onDelete = if (bg.sourceType != "PRESET") ({ onDeleteBackground(bg.id) }) else null,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BackgroundOptionCard(
    bg: BackgroundItemEntity,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MidnightCardSurface,
        modifier = modifier
            .border(
                width = if (bg.isSelected) 2.dp else 1.dp,
                color = if (bg.isSelected) ExpressLimeAccent else MidnightBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onSelect)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                ExpressBackgroundLayer(themeNumber = 1, backgroundItem = bg)
                if (bg.isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "Selecionado",
                            tint = ExpressLimeAccent,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(18.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(bg.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = when (bg.sourceType) {
                            "PRESET" -> "Pré-definido"
                            "UPLOAD" -> "Upload local"
                            else -> "Link URL"
                        },
                        color = TextSecondarySlate,
                        fontSize = 11.sp
                    )
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Excluir fundo", tint = StatusExpiredRed, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 2. PUBLICIDADE (Imagens, Vídeos e Links + Cache Inteligente)
// -----------------------------------------------------------------------------
@Composable
fun SaasAdsSection(
    panelState: SaasPanelUiState,
    onAddFromUri: (Uri, AdMediaType) -> Unit,
    onAddFromUrl: (title: String, url: String, mediaType: AdMediaType) -> Unit,
    onToggleActive: (Long, Boolean) -> Unit,
    onDeleteAd: (Long) -> Unit,
    onSaveConfirmed: () -> Unit
) {
    var linkTitle by remember { mutableStateOf("") }
    var linkUrl by remember { mutableStateOf("") }
    var linkMediaType by remember { mutableStateOf(AdMediaType.IMAGE) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { onAddFromUri(it, AdMediaType.IMAGE) } }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { onAddFromUri(it, AdMediaType.VIDEO) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with top "Salvar" button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Publicidade", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    text = "O revendedor pode carregar imagens, vídeos ou links exibidos na moldura do launcher com cache inteligente.",
                    color = TextSecondarySlate,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = onSaveConfirmed,
                colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_ads_button")
            ) {
                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.panel_action_save))
            }
        }

        // Upload Controls: Upload Imagem + Carregar Vídeo + Inserir Link
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MidnightCardSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MidnightBorder, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("upload_ad_image_button")
                    ) {
                        Icon(Icons.Rounded.Image, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Upload Imagem", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("upload_ad_video_button")
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Carregar Vídeo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                HorizontalDivider(color = MidnightBorder)

                Text("Inserir Link de Imagem ou Vídeo (MP4)", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = linkMediaType == AdMediaType.IMAGE,
                        onClick = { linkMediaType = AdMediaType.IMAGE },
                        label = { Text("Imagem") }
                    )
                    FilterChip(
                        selected = linkMediaType == AdMediaType.VIDEO,
                        onClick = { linkMediaType = AdMediaType.VIDEO },
                        label = { Text("Vídeo MP4") }
                    )
                }

                OutlinedTextField(
                    value = linkTitle,
                    onValueChange = { linkTitle = it },
                    label = { Text("Título da campanha (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = linkUrl,
                        onValueChange = { linkUrl = it },
                        label = { Text("URL da mídia") },
                        placeholder = { Text("https://cdn.exemplo.com/banner.jpg ou video.mp4") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onAddFromUrl(linkTitle, linkUrl, linkMediaType)
                            linkTitle = ""
                            linkUrl = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Adicionar")
                    }
                }
            }
        }

        // Active Ad Playlist
        Text("Mídias na Moldura (${panelState.ads.size})", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)

        val context = LocalContext.current
        panelState.ads.forEach { ad ->
            val isVideo = AdMediaType.fromName(ad.mediaType) == AdMediaType.VIDEO
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MidnightCardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MidnightBorder, RoundedCornerShape(14.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 88.dp, height = 54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MidnightCardElevated)
                    ) {
                        if (ad.sourceUri == "PRESET_AD_1") {
                            Image(
                                painter = painterResource(id = R.drawable.img_ad_banner_1_1795988791204),
                                contentDescription = ad.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (!isVideo) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(ad.sourceUri).build(),
                                contentDescription = ad.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Rounded.PlayCircle, null, tint = ExpressLimeAccent, modifier = Modifier.size(30.dp))
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(ad.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${if (isVideo) "Vídeo ExoPlayer" else "Banner Imagem"} • ${ad.durationSeconds}s",
                            color = if (isVideo) ExpressLimeAccent else TextSecondarySlate,
                            fontSize = 11.sp
                        )
                    }

                    Switch(
                        checked = ad.isActive,
                        onCheckedChange = { onToggleActive(ad.id, it) }
                    )
                    IconButton(onClick = { onDeleteAd(ad.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remover anúncio", tint = StatusExpiredRed)
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 3. LOGO
// -----------------------------------------------------------------------------
@Composable
fun SaasLogoSection(
    panelState: SaasPanelUiState,
    onUploadLogoUri: (Uri) -> Unit,
    onSaveLogoUrl: (String) -> Unit,
    onResetDefault: () -> Unit
) {
    var logoUrlInput by remember(panelState.activeReseller?.customLogoUri) {
        mutableStateOf(
            panelState.activeReseller?.customLogoUri?.takeIf { it.startsWith("http") }.orEmpty()
        )
    }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(onUploadLogoUri) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Logo do Launcher", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Text(
            text = "Substitua a logo padrão (canto inferior esquerdo do Express Launcher) pela identidade da sua revenda.",
            color = TextSecondarySlate,
            fontSize = 12.sp
        )

        // Live Preview Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MidnightCardSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MidnightBorder, RoundedCornerShape(18.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Text("Pré-visualização Atual no Launcher", color = TextSecondarySlate, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF140933))
                        .border(1.dp, ExpressVioletBright.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                ) {
                    ExpressLogoImage(
                        customLogoUri = panelState.activeReseller?.customLogoUri,
                        height = 54.dp
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("upload_custom_logo_button")
                    ) {
                        Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Fazer Upload da Logo")
                    }

                    OutlinedButton(
                        onClick = onResetDefault,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Padrão")
                    }
                }
            }
        }

        // Optional URL input
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MidnightCardSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MidnightBorder, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ou informar URL da Logo (PNG transparente recomendado)", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = logoUrlInput,
                        onValueChange = { logoUrlInput = it },
                        placeholder = { Text("https://sua-revenda.com/logo.png") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onSaveLogoUrl(logoUrlInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Text("Salvar")
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 4. BAIXAR LAUNCHER
// -----------------------------------------------------------------------------
@Composable
fun SaasDownloadSection(
    panelState: SaasPanelUiState,
    onUpdateDownloadUrl: (String) -> Unit,
    onCopyLink: (String) -> Unit,
    onDownloadInBrowser: (String) -> Unit
) {
    val savedUrl = panelState.activeReseller?.downloadUrl
        ?: "https://cdn.itdoctorbrasil.com/downloads/express-launcher-v1.0.apk"
    var downloadUrl by remember(savedUrl) { mutableStateOf(savedUrl) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Baixar Launcher", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Text(
            text = "Distribua o APK oficial do Express Launcher para suas TV Boxes Android 7.0+ (SDK 24).",
            color = TextSecondarySlate,
            fontSize = 12.sp
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MidnightCardSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MidnightBorder, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ExpressVioletPrimary.copy(alpha = 0.22f))
                    ) {
                        Icon(Icons.Rounded.Download, null, tint = ExpressLimeAccent, modifier = Modifier.size(28.dp))
                    }
                    Column {
                        Text("Express Launcher APK", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(
                            text = "Pacote: com.express.launcher.itdoctorbrasil • Android 7.0+ (API 24)",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = TextSecondarySlate,
                            fontSize = 11.sp
                        )
                    }
                }

                OutlinedTextField(
                    value = downloadUrl,
                    onValueChange = { downloadUrl = it },
                    label = { Text("Link direto de download do APK") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Exact two required actions with typo fixed ("download")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCopyLink(downloadUrl) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("copy_download_link_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.panel_download_copy), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Button(
                        onClick = { onDownloadInBrowser(downloadUrl) },
                        colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("download_via_browser_button")
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.panel_download_browser), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (downloadUrl.trim() != savedUrl) {
                    Button(
                        onClick = { onUpdateDownloadUrl(downloadUrl) },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusActiveGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Salvar Link Personalizado", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
