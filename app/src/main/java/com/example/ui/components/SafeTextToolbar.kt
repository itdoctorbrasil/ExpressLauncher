package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.example.ui.theme.ExpressVioletBright
import com.example.ui.theme.MidnightCardElevated
import kotlin.math.roundToInt

private data class ToolbarActionItem(
    val label: String,
    val onClick: () -> Unit
)

private class ComposeSafeTextToolbar : TextToolbar {
    var visible by mutableStateOf(false)
        private set
    var anchorRect by mutableStateOf(Rect.Zero)
        private set
    var actions by mutableStateOf<List<ToolbarActionItem>>(emptyList())
        private set

    override val status: TextToolbarStatus
        get() = if (visible) TextToolbarStatus.Shown else TextToolbarStatus.Hidden

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) {
        val items = buildList {
            if (onCutRequested != null) add(ToolbarActionItem("Recortar", onCutRequested))
            if (onCopyRequested != null) add(ToolbarActionItem("Copiar", onCopyRequested))
            if (onPasteRequested != null) add(ToolbarActionItem("Colar", onPasteRequested))
            if (onSelectAllRequested != null) add(ToolbarActionItem("Selecionar tudo", onSelectAllRequested))
        }
        if (items.isEmpty()) {
            hide()
            return
        }
        anchorRect = rect
        actions = items
        visible = true
    }

    override fun hide() {
        visible = false
        actions = emptyList()
    }
}

/**
 * Provides a Compose-native [TextToolbar] rendered via a non-focusable [Popup] instead of
 * Android's [android.view.ActionMode.TYPE_FLOATING], avoiding DecorView FloatingActionMode
 * lifecycle race errors on Android 14+ when text fields lose focus, dialogs dismiss, or
 * screens transition.
 */
@Composable
fun SafeTextToolbarProvider(content: @Composable () -> Unit) {
    val toolbar = remember { ComposeSafeTextToolbar() }

    DisposableEffect(toolbar) {
        onDispose { toolbar.hide() }
    }

    CompositionLocalProvider(LocalTextToolbar provides toolbar) {
        content()

        if (toolbar.visible && toolbar.actions.isNotEmpty()) {
            val rect = toolbar.anchorRect
            val positionProvider = remember(rect) {
                object : PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: IntRect,
                        windowSize: IntSize,
                        layoutDirection: LayoutDirection,
                        popupContentSize: IntSize
                    ): IntOffset {
                        val desiredX = (rect.center.x - popupContentSize.width / 2f).roundToInt()
                        val maxX = (windowSize.width - popupContentSize.width - 16).coerceAtLeast(16)
                        val clampedX = desiredX.coerceIn(16, maxX)

                        val aboveY = rect.top.roundToInt() - popupContentSize.height - 16
                        val belowY = rect.bottom.roundToInt() + 16
                        val desiredY = if (aboveY >= 16) aboveY else belowY
                        val maxY = (windowSize.height - popupContentSize.height - 16).coerceAtLeast(16)
                        val clampedY = desiredY.coerceIn(16, maxY)
                        return IntOffset(clampedX, clampedY)
                    }
                }
            }

            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { toolbar.hide() },
                properties = PopupProperties(
                    focusable = false,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true,
                    clippingEnabled = true
                )
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MidnightCardElevated,
                    shadowElevation = 8.dp,
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = ExpressVioletBright.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp)
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        toolbar.actions.forEach { item ->
                            Text(
                                text = item.label,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        item.onClick()
                                        toolbar.hide()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
