package app.simplifymy.player.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import app.simplifymy.player.ui.Localized
import app.simplifymy.player.ui.theme.Motion
import app.simplifymy.player.ui.theme.Radius
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Space
import app.simplifymy.player.ui.theme.enterTween
import app.simplifymy.player.ui.theme.exitTween

/**
 * A menu is a panel on L2 anchored to what opened it. It fades — no shadow, no slide, no scrim,
 * because nothing behind it is disabled while it is open.
 */
@Composable
fun Menu(expanded: Boolean, items: List<MenuItem>, onDismiss: () -> Unit) {
    if (!expanded) return
    Popup(
        popupPositionProvider = UnderAnchor,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
      Localized {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(enterTween(Motion.CHROME)),
            exit = fadeOut(exitTween(Motion.CHROME)),
        ) {
            Column(
                Modifier
                    .widthIn(min = 180.dp, max = 280.dp)
                    .width(IntrinsicSize.Max)
                    .clip(Radius.card)
                    .background(Simplify.colors.surfaceAlt)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = Space.base),
            ) {
                items.forEach { item ->
                    MenuLine(item) { item.onClick(); onDismiss() }
                }
            }
        }
      }
    }
}

/** Under the trigger and aligned to its far edge, or above it when the screen runs out. */
private object UnderAnchor : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val room = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val x = when (layoutDirection) {
            LayoutDirection.Ltr -> anchorBounds.right - popupContentSize.width
            LayoutDirection.Rtl -> anchorBounds.left
        }.coerceIn(0, room)
        val fitsBelow = anchorBounds.bottom + popupContentSize.height <= windowSize.height
        val y = if (fitsBelow) {
            anchorBounds.bottom
        } else {
            (anchorBounds.top - popupContentSize.height).coerceAtLeast(0)
        }
        return IntOffset(x, y)
    }
}
