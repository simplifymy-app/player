package app.simplifymy.player.ui.screen.nowplaying

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.simplifymy.player.R
import app.simplifymy.player.ui.component.MenuItem
import app.simplifymy.player.ui.component.TrackRow
import app.simplifymy.player.ui.playback
import app.simplifymy.player.ui.rememberPlayer
import app.simplifymy.player.util.Format

@Composable
fun QueueList(modifier: Modifier = Modifier) {
    val state = playback
    val player = rememberPlayer()
    val moveUp = stringResource(R.string.icon_previous)
    val moveDown = stringResource(R.string.icon_next)
    val remove = stringResource(R.string.menu_remove_from_queue)

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = state.index.coerceAtLeast(0))

    LazyColumn(modifier, state = listState) {
        itemsIndexed(state.queue, key = { index, track -> "$index-${track.path}" }) { index, track ->
            TrackRow(
                title = track.title,
                subline = track.artist.ifBlank { stringResource(R.string.meta_unknown_artist) },
                duration = Format.clock(track.durationMs),
                onClick = { player.jumpTo(index) },
                albumId = track.albumId,
                current = index == state.index,
                playing = state.playing,
                menu = {
                    listOf(
                        MenuItem(moveUp) { player.moveInQueue(index, index - 1) },
                        MenuItem(moveDown) { player.moveInQueue(index, index + 1) },
                        MenuItem(remove, danger = true) { player.removeFromQueue(index) },
                    )
                },
            )
        }
        item(key = "inset") { Box(Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))) }
    }
}
