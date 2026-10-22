package app.simplifymy.player.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.simplifymy.player.ui.theme.Motion
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Space
import app.simplifymy.player.ui.theme.enterTween

private const val SEEK_SETTLE_MS = 800L
private const val SEEK_EPSILON = 0.02f

/**
 * A 2px track with a draggable accent handle: accent to the left of the handle, textFaint to the
 * right. The handle swells while it is held, so the grab reads without a separate pressed state.
 */
@Composable
fun Scrubber(
    progress: () -> Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = Space.hitTarget,
    thumb: Dp = 6.dp,
    enabled: Boolean = true,
) {
    val colors = Simplify.colors
    var dragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    // Seeking is asynchronous, so for a moment the player still reports the old position. Holding
    // the released value stops the handle snapping back before playback catches up.
    var pending by remember { mutableStateOf<Float?>(null) }

    LaunchedEffect(pending) {
        val target = pending ?: return@LaunchedEffect
        withTimeoutOrNull(SEEK_SETTLE_MS) {
            snapshotFlow { progress() }.first { abs(it - target) < SEEK_EPSILON }
        }
        pending = null
    }
    val radius by animateFloatAsState(
        if (dragging) thumb.value * 1.6f else thumb.value,
        enterTween(Motion.STATE),
        label = "thumb",
    )

    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            // One gesture loop, so a tap and a drag are the same thing: press, follow, release.
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    dragging = true
                    dragProgress = (down.position.x / size.width).coerceIn(0f, 1f)
                    down.consume()
                    drag(down.id) { change ->
                        dragProgress = (change.position.x / size.width).coerceIn(0f, 1f)
                        change.consume()
                    }
                    dragging = false
                    pending = dragProgress
                    onSeek(dragProgress)
                }
            }
            .drawBehind {
                // Reading progress here keeps every tick in the draw phase.
                val shown = when {
                    dragging -> dragProgress
                    else -> (pending ?: progress()).coerceIn(0f, 1f)
                }
                val track = 2.dp.toPx()
                val y = (size.height - track) / 2f
                val handle = radius.dp.toPx()
                // The handle never leaves the track, so it stays grabbable at either end.
                val played = (size.width * shown).coerceIn(handle, size.width - handle)
                drawRoundRect(
                    color = colors.textFaint,
                    topLeft = Offset(0f, y),
                    size = Size(size.width, track),
                    cornerRadius = CornerRadius(track / 2f),
                )
                drawRoundRect(
                    color = colors.accent,
                    topLeft = Offset(0f, y),
                    size = Size(played, track),
                    cornerRadius = CornerRadius(track / 2f),
                )
                drawCircle(colors.accent, radius = handle, center = Offset(played, size.height / 2f))
            }
    )
}
