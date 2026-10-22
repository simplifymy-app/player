package app.simplifymy.player.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import app.simplifymy.player.core.model.Track
import app.simplifymy.player.ui.theme.RoleText
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Sizes
import app.simplifymy.player.ui.theme.Space
import kotlin.math.abs

/** Freezer's bar: art, title, transport, a progress hairline, and swipe to skip. */
@Composable
fun MiniPlayer(
    track: Track,
    playing: Boolean,
    progress: () -> Float,
    onExpand: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Simplify.colors
    Column(modifier.fillMaxWidth().background(colors.background)) {
        Hairline()
        // The handle sits above the row, so it is reachable without covering the transport.
        Scrubber(
            progress = progress,
            onSeek = onSeek,
            height = 20.dp,
            thumb = 5.dp,
            modifier = Modifier.padding(horizontal = Space.toolbarInset),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .pressable(onExpand, shape = RoundedCornerShape(0.dp))
                .pointerInput(track.path) {
                    var travel = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { travel = 0f },
                        onDragEnd = {
                            if (abs(travel) > SWIPE_THRESHOLD_PX) {
                                if (travel < 0) onNext() else onPrevious()
                            }
                        },
                    ) { _, delta -> travel += delta }
                }
                .padding(horizontal = Space.toolbarInset, vertical = Space.base),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.base + Space.gutter),
        ) {
            Artwork(track.albumId, Modifier.size(40.dp), corner = 4.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                RoleText(track.title, Simplify.type.body, maxLines = 1)
                RoleText(track.artist, Simplify.type.meta, color = colors.textMuted, maxLines = 1)
            }
            IconAction(Icons.Previous, onPrevious, tint = colors.textMuted, size = Sizes.button)
            IconAction(
                if (playing) Icons.Pause else Icons.Play,
                onToggle,
                size = Space.hitTarget,
            )
            IconAction(Icons.Next, onNext, tint = colors.textMuted, size = Sizes.button)
        }
    }
}

private const val SWIPE_THRESHOLD_PX = 60f
