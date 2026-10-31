package app.simplifymy.player.ui.screen.nowplaying

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import app.simplifymy.player.R
import app.simplifymy.player.container
import app.simplifymy.player.ui.LocalEditTrack
import app.simplifymy.player.ui.LocalPosition
import app.simplifymy.player.ui.component.Artwork
import app.simplifymy.player.ui.component.IconAction
import app.simplifymy.player.ui.component.Icons
import app.simplifymy.player.ui.component.Menu
import app.simplifymy.player.ui.component.MenuItem
import app.simplifymy.player.ui.component.Scrubber
import app.simplifymy.player.ui.component.TransportButton
import app.simplifymy.player.ui.playback
import app.simplifymy.player.ui.rememberPlayer
import app.simplifymy.player.ui.theme.LocalReduceMotion
import app.simplifymy.player.ui.theme.Motion
import app.simplifymy.player.ui.theme.Radius
import app.simplifymy.player.ui.theme.RoleText
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Space
import app.simplifymy.player.util.Format
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SWIPE_THRESHOLD_PX = 120f

private const val DISMISS_FRACTION = 0.10f
private const val FLING_PX_PER_SECOND = 900f

private const val AXIS_LOCK_PX = 24f

private const val LIFT_SNAP_FRACTION = 0.5f

@Composable
fun NowPlayingScreen(
    onBack: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val state = playback
    val position = LocalPosition.current
    val player = rememberPlayer()
    val colors = Simplify.colors
    val library = LocalContext.current.container.library
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val track = state.track ?: run { onBack(); return }
    val back by rememberUpdatedState(onBack)
    var menuOpen by remember { mutableStateOf(false) }
    val editTrack = LocalEditTrack.current

    var offsetY by remember { mutableFloatStateOf(0f) }
    val gestures = rememberCoroutineScope()

    var lift by remember { mutableFloatStateOf(0f) }
    var page by remember { mutableFloatStateOf(0f) }
    var pageWidth by remember { mutableFloatStateOf(0f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetPath by remember { mutableStateOf<String?>(null) }
    val currentPath by rememberUpdatedState(track.path)
    val coverOffset = { if (offsetPath == currentPath) offsetX else 0f }
    val reduceMotion = LocalReduceMotion.current
    val nextTrack = state.queue.getOrNull(state.nextIndex)
    val previousTrack = state.queue.getOrNull(state.previousIndex)
    val hasNext by rememberUpdatedState(nextTrack != null)
    val hasPrevious by rememberUpdatedState(previousTrack != null)
    val slideCover: (Float, Float) -> Unit = { dx, velocity ->
        val forward = dx < 0
        val go = (abs(dx) > SWIPE_THRESHOLD_PX || abs(velocity) > FLING_PX_PER_SECOND) &&
            (if (forward) hasNext else hasPrevious)
        gestures.launch {
            val target = if (!go) 0f else if (forward) -pageWidth else pageWidth
            animate(offsetX, target, animationSpec = tween(if (reduceMotion) 0 else Motion.CHROME, easing = Motion.enter)) { value, _ ->
                offsetX = value
            }
            if (go) if (forward) player.next() else player.skipBack()
        }
    }
    var titleTop by remember { mutableFloatStateOf(0f) }
    var gripBottom by remember { mutableFloatStateOf(0f) }
    var liftMotion by remember { mutableStateOf<Job?>(null) }
    val maxLift by remember { derivedStateOf { (titleTop - with(density) { Space.base.toPx() }).coerceAtLeast(0f) } }
    val lifted by remember { derivedStateOf { lift > 0f } }
    val moveLift: (Float) -> Float = { delta ->
        liftMotion?.cancel()
        val before = lift
        lift = (lift - delta).coerceIn(0f, maxLift)
        before - lift
    }
    val settleLift: (Float) -> Unit = { velocity ->
        val up = when {
            velocity < -FLING_PX_PER_SECOND -> true
            velocity > FLING_PX_PER_SECOND -> false
            else -> lift > maxLift * LIFT_SNAP_FRACTION
        }
        liftMotion?.cancel()
        liftMotion = gestures.launch {
            animate(lift, if (up) maxLift else 0f, animationSpec = tween(Motion.CHROME, easing = Motion.enter)) { value, _ ->
                lift = value
            }
        }
    }
    BackHandler(enabled = lifted) { settleLift(FLING_PX_PER_SECOND + 1) }

    val queueScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                if (available.y < 0 && lift < maxLift) Offset(0f, moveLift(available.y)) else Offset.Zero

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                if (available.y > 0 && lift > 0f && source == NestedScrollSource.UserInput) {
                    Offset(0f, moveLift(available.y))
                } else Offset.Zero

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (lift <= 0f || lift >= maxLift) return Velocity.Zero
                settleLift(available.y)
                return available
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .offset { IntOffset(0, offsetY.roundToInt()) }
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = Space.toolbarInset, end = Space.screen)
                .padding(top = Space.section, bottom = Space.base),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(Icons.ChevronDown, onBack, tint = colors.textMuted)
            Box(Modifier.weight(1f))
            IconAction(
                Icons.Queue,
                { settleLift(if (lifted) FLING_PX_PER_SECOND + 1 else -FLING_PX_PER_SECOND - 1) },
                tint = if (lifted) colors.accent else colors.textMuted,
            )
            Box {
                IconAction(Icons.More, { menuOpen = true }, tint = colors.textMuted)
                Menu(
                    expanded = menuOpen,
                    items = buildList {
                        add(MenuItem(stringResource(R.string.menu_edit_metadata)) { editTrack(track.path) })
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

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .onSizeChanged { page = it.height.toFloat(); pageWidth = it.width.toFloat() }
                .nestedScroll(queueScroll)
                .pointerInput(track.path) {
                    var dx = 0f
                    var dy = 0f
                    var sideways: Boolean? = null
                    var lifting = false
                    var speed = VelocityTracker()
                    detectDragGestures(
                        onDragStart = { dx = 0f; dy = 0f; sideways = null; lifting = false; speed = VelocityTracker() },
                        onDragCancel = {
                            if (lifting) settleLift(0f)
                            else gestures.launch { settleBack(offsetY) { offsetY = it } }
                        },
                        onDragEnd = {
                            val velocity = speed.calculateVelocity().y
                            when {
                                lifting -> settleLift(velocity)
                                sideways == true -> if (!lifted) slideCover(dx, speed.calculateVelocity().x)
                                dy > page * DISMISS_FRACTION || velocity > FLING_PX_PER_SECOND -> back()
                                else -> gestures.launch { settleBack(offsetY) { offsetY = it } }
                            }
                        },
                    ) { change, amount ->
                        dx += amount.x
                        dy += amount.y
                        speed.addPosition(change.uptimeMillis, change.position)
                        if (sideways == null && (abs(dx) > AXIS_LOCK_PX || abs(dy) > AXIS_LOCK_PX)) {
                            sideways = abs(dx) > abs(dy)
                            lifting = sideways == false && (dy < 0 || lift > 0f)
                            if (lifting) moveLift(dy)
                        } else if (lifting) moveLift(amount.y)
                        else if (sideways == true && !lifted) {
                            val open = if (dx < 0) hasNext else hasPrevious
                            offsetPath = currentPath
                            offsetX = if (open) dx else dx / 4
                        }
                        else if (sideways == false) offsetY = dy.coerceAtLeast(0f)
                    }
                },
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .offset { IntOffset(0, -lift.roundToInt()) }
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    .padding(horizontal = Space.screen),
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .graphicsLayer { alpha = if (maxLift > 0f) 1f - lift / maxLift else 1f },
                    contentAlignment = Alignment.Center,
                ) {
                    listOfNotNull(previousTrack?.let { it to -1 }, track to 0, nextTrack?.let { it to 1 })
                        .forEach { (cover, slot) ->
                            key(cover.path) { Cover(cover.albumId) { coverOffset() + slot * pageWidth } }
                        }
                }

                Column(
                    Modifier.onGloballyPositioned { titleTop = it.positionInParent().y },
                    verticalArrangement = Arrangement.spacedBy(Space.gutter),
                ) {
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
                    RoleText(Format.clock(position.value.positionMs), Simplify.type.value, color = colors.textMuted)
                    RoleText(Format.clock(state.durationMs), Simplify.type.value, color = colors.textMuted)
                }

                Row(
                    Modifier.fillMaxWidth().padding(top = Space.section, bottom = Space.section),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    IconAction(
                        Icons.Shuffle,
                        { player.setShuffle(!state.shuffle) },
                        tint = if (state.shuffle) colors.accent else colors.textMuted,
                        iconSize = 24.dp,
                    )
                    IconAction(Icons.Previous, player::previous, tint = colors.textMuted, size = 60.dp, iconSize = 24.dp)
                    TransportButton(state.playing, player::toggle, size = 76.dp)
                    IconAction(Icons.Next, player::next, tint = colors.textMuted, size = 60.dp, iconSize = 24.dp)
                    IconAction(
                        Icons.Heart,
                        { scope.launch { library.setFavorite(track.path, !track.favorite) } },
                        tint = if (track.favorite) colors.accent else colors.textMuted,
                        iconSize = 24.dp,
                    )
                }

                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = Space.section * 2)
                        .width(36.dp)
                        .height(4.dp)
                        .onGloballyPositioned { gripBottom = it.positionInParent().y + it.size.height }
                        .clip(Radius.pill)
                        .background(colors.hairline)
                )
            }

            if (lifted) QueueList(
                Modifier
                    .fillMaxWidth()
                    .height(with(density) { (page - gripBottom + maxLift).coerceAtLeast(0f).toDp() })
                    .offset { IntOffset(0, (gripBottom - lift).roundToInt()) }
                    .background(colors.background),
            )
        }
    }
}

@Composable
private fun Cover(albumId: Long, translation: () -> Float) {
    Artwork(
        albumId,
        Modifier
            .graphicsLayer { translationX = translation() }
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(Space.rowGap),
        corner = 6.dp,
    )
}

private suspend fun settleBack(from: Float, onValue: (Float) -> Unit) {
    animate(
        initialValue = from,
        targetValue = 0f,
        animationSpec = tween(Motion.CHROME, easing = Motion.enter),
    ) { value, _ -> onValue(value) }
}
