package app.simplifymy.player.ui.screen.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.simplifymy.player.R
import app.simplifymy.player.container
import app.simplifymy.player.ui.component.Artwork
import app.simplifymy.player.ui.component.IconAction
import app.simplifymy.player.ui.component.Icons
import app.simplifymy.player.ui.component.Menu
import app.simplifymy.player.ui.component.MenuItem
import app.simplifymy.player.ui.component.Scrubber
import app.simplifymy.player.ui.component.TransportButton
import app.simplifymy.player.ui.LocalPosition
import app.simplifymy.player.ui.playback
import app.simplifymy.player.ui.rememberPlayer
import app.simplifymy.player.ui.theme.RoleText
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Sizes
import androidx.compose.animation.core.animate
import app.simplifymy.player.ui.theme.Motion
import app.simplifymy.player.ui.theme.Space
import androidx.compose.animation.core.tween
import app.simplifymy.player.util.Format
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** Past this the drag was meant as a gesture, not a wobble while tapping. */
private const val SWIPE_THRESHOLD_PX = 120f

/** A short pull is enough; a flick is enough on its own however short it was. */
private const val DISMISS_FRACTION = 0.10f
private const val FLING_DISMISS_PX_PER_SECOND = 900f

/** How far the finger travels before the gesture has to declare which way it is going. */
private const val AXIS_LOCK_PX = 24f

@Composable
fun NowPlayingScreen(
    onBack: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val state = playback
    val position = LocalPosition.current
    val player = rememberPlayer()
    val colors = Simplify.colors
    val library = LocalContext.current.container.library
    val scope = rememberCoroutineScope()
    val track = state.track ?: run { onBack(); return }
    var menuOpen by remember { mutableStateOf(false) }

    // One value the whole way. The drag writes it straight, on the same frame as the touch; only
    // the release animates it. Launching a coroutine per pointer event made it stutter.
    var offsetY by remember { mutableFloatStateOf(0f) }
    val gestures = rememberCoroutineScope()

    Column(
        Modifier
            .fillMaxSize()
            .offset { IntOffset(0, offsetY.roundToInt()) }
            .background(colors.background)
            // One detector for all three gestures: the dominant axis decides which one was meant.
            .pointerInput(track.path) {
                var dx = 0f
                var dy = 0f
                // Locked once and kept: without it a sideways swipe also dragged the screen down
                // a little and snapped it back, which read as a jump.
                var sideways: Boolean? = null
                val dismissAt = size.height * DISMISS_FRACTION
                var speed = VelocityTracker()
                detectDragGestures(
                    onDragStart = { dx = 0f; dy = 0f; sideways = null; speed = VelocityTracker() },
                    onDragCancel = { gestures.launch { settleBack(offsetY) { offsetY = it } } },
                    onDragEnd = {
                        val horizontal = sideways == true
                        if (horizontal && abs(dx) > SWIPE_THRESHOLD_PX) {
                            if (dx < 0) player.next() else player.previous()
                        }
                        // Either a short pull or a flick sends it away; the slide-out finishes it.
                        val flung = speed.calculateVelocity().y > FLING_DISMISS_PX_PER_SECOND
                        val leaving = !horizontal && (dy > dismissAt || flung)
                        // The offset stays put: the slide-out adds to it, so the screen carries on
                        // down from where the finger let go instead of snapping back up first.
                        if (leaving) onBack()
                        else gestures.launch { settleBack(offsetY) { offsetY = it } }
                    },
                ) { change, amount ->
                    dx += amount.x
                    dy += amount.y
                    speed.addPosition(change.uptimeMillis, change.position)
                    if (sideways == null && (abs(dx) > AXIS_LOCK_PX || abs(dy) > AXIS_LOCK_PX)) {
                        sideways = abs(dx) > abs(dy)
                    }
                    if (sideways == false) offsetY = dy.coerceAtLeast(0f)
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = Space.screen),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconAction(Icons.ChevronDown, onBack, tint = colors.textMuted)
            Box(Modifier.weight(1f))
            IconAction(Icons.Queue, onOpenQueue, tint = colors.textMuted)
            Box {
                IconAction(Icons.More, { menuOpen = true }, tint = colors.textMuted)
                Menu(
                    expanded = menuOpen,
                    items = buildList {
                        add(MenuItem(stringResource(R.string.menu_lyrics), onClick = onOpenLyrics))
                        if (track.albumId > 0) {
                            add(MenuItem(stringResource(R.string.menu_go_to_album)) { onOpenAlbum(track.albumId) })
                        }
                        if (track.artist.isNotBlank()) {
                            add(MenuItem(stringResource(R.string.menu_go_to_artist)) { onOpenArtist(track.artist) })
                        }
                    },
                    onDismiss = { menuOpen = false },
                )
            }
        }

        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Artwork(
                track.albumId,
                Modifier.fillMaxWidth().aspectRatio(1f).padding(Space.rowGap),
                corner = 6.dp,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(Space.gutter)) {
            RoleText(
                track.title, Simplify.type.headline, maxLines = 2, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            RoleText(
                track.artist.ifBlank { stringResource(R.string.meta_unknown_artist) },
                Simplify.type.body,
                color = colors.textMuted,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Scrubber(
            progress = { position.value.progress },
            onSeek = { player.seekTo((it * state.durationMs).toLong()) },
            modifier = Modifier.padding(top = Space.base),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            // Only this label reads the ticking value, so only this label recomposes.
            RoleText(Format.clock(position.value.positionMs), Simplify.type.value, color = colors.textMuted)
            RoleText(Format.clock(state.durationMs), Simplify.type.value, color = colors.textMuted)
        }

        Row(
            Modifier.fillMaxWidth().padding(vertical = Space.section),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            IconAction(
                Icons.Shuffle,
                { player.setShuffle(!state.shuffle) },
                tint = if (state.shuffle) colors.accent else colors.textMuted,
            )
            IconAction(Icons.Previous, player::previous, size = Sizes.button + 12.dp)
            TransportButton(state.playing, player::toggle, size = Sizes.playerButton + 12.dp)
            IconAction(Icons.Next, player::next, size = Sizes.button + 12.dp)
            IconAction(
                Icons.Heart,
                { scope.launch { library.setFavorite(track.path, !track.favorite) } },
                tint = if (track.favorite) colors.accent else colors.textMuted,
            )
        }
    }

}

/** Eases the player back to rest from wherever the finger left it. */
private suspend fun settleBack(from: Float, onValue: (Float) -> Unit) {
    animate(
        initialValue = from,
        targetValue = 0f,
        animationSpec = tween(Motion.CHROME, easing = Motion.enter),
    ) { value, _ -> onValue(value) }
}
