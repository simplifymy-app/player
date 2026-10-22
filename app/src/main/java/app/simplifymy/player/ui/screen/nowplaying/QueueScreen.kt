package app.simplifymy.player.ui.screen.nowplaying

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.simplifymy.player.R
import app.simplifymy.player.core.model.totalDurationMs
import app.simplifymy.player.ui.component.DetailBar
import app.simplifymy.player.ui.component.EmptyState
import app.simplifymy.player.ui.component.IconAction
import app.simplifymy.player.ui.component.Icons
import app.simplifymy.player.ui.component.MenuItem
import app.simplifymy.player.ui.component.TrackRow
import app.simplifymy.player.ui.playback
import app.simplifymy.player.ui.rememberPlayer
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Space
import app.simplifymy.player.util.Format

@Composable
fun QueueScreen(onBack: () -> Unit) {
    val state = playback
    val player = rememberPlayer()
    val moveUp = stringResource(R.string.icon_previous)
    val moveDown = stringResource(R.string.icon_next)
    val remove = stringResource(R.string.menu_remove_from_queue)

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        DetailBar(
            title = stringResource(R.string.queue_title),
            onBack = onBack,
            meta = stringResource(R.string.meta_pair, pluralStringResource(R.plurals.count_tracks, state.queue.size, state.queue.size), Format.clock(state.queue.totalDurationMs()),
            ),
        ) {
            IconAction(
                Icons.Shuffle,
                { player.setShuffle(!state.shuffle) },
                tint = if (state.shuffle) Simplify.colors.accent else Simplify.colors.text,
            )
        }

        if (state.queue.isEmpty()) {
            EmptyState(
                stringResource(R.string.empty_queue_title),
                stringResource(R.string.empty_queue_message),
                Modifier.padding(top = Space.section),
            )
            return@Column
        }

        LazyColumn(Modifier.fillMaxSize()) {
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
        }
    }
}
