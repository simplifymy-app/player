package app.simplifymy.player.ui.screen.playlist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.simplifymy.player.R
import app.simplifymy.player.container
import app.simplifymy.player.core.model.totalDurationMs
import app.simplifymy.player.ui.component.DetailBar
import app.simplifymy.player.ui.component.EmptyState
import app.simplifymy.player.ui.component.IconAction
import app.simplifymy.player.ui.component.Icons
import app.simplifymy.player.ui.component.TrackRow
import app.simplifymy.player.ui.component.rememberTrackMenu
import app.simplifymy.player.ui.playback
import app.simplifymy.player.ui.rememberPlayer
import app.simplifymy.player.ui.theme.Space
import app.simplifymy.player.util.Format
import kotlinx.coroutines.launch

@Composable
fun PlaylistScreen(playlistId: Long, name: String, onBack: () -> Unit) {
    val library = LocalContext.current.container.library
    val tracks by library.playlistTracks(playlistId).collectAsStateWithLifecycle(emptyList())
    val current = playback
    val player = rememberPlayer()
    val scope = rememberCoroutineScope()
    val menuFor = rememberTrackMenu(
        scope = scope,
        onRemove = { track -> scope.launch { library.removeFromPlaylist(playlistId, track.path) } },
        removeLabelRes = R.string.menu_remove_from_playlist,
    )

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        DetailBar(
            title = name,
            onBack = onBack,
            meta = stringResource(R.string.meta_pair, pluralStringResource(R.plurals.count_tracks, tracks.size, tracks.size), Format.clock(tracks.totalDurationMs()),
            ),
        ) {
            IconAction(Icons.Shuffle, { player.play(tracks.shuffled()) })
            IconAction(Icons.Play, { player.play(tracks) })
        }

        if (tracks.isEmpty()) {
            EmptyState(
                stringResource(R.string.empty_queue_title),
                stringResource(R.string.empty_playlists_message),
                Modifier.padding(top = Space.section),
            )
            return@Column
        }

        LazyColumn(Modifier.fillMaxSize()) {
            items(tracks, key = { it.path }) { track ->
                TrackRow(
                    title = track.title,
                    subline = track.artist.ifBlank { stringResource(R.string.meta_unknown_artist) },
                    duration = Format.clock(track.durationMs),
                    onClick = { player.play(tracks, tracks.indexOf(track)) },
                    albumId = track.albumId,
                    current = current.track?.path == track.path,
                    playing = current.playing,
                    favorite = track.favorite,
                    menu = { menuFor(track) },
                )
            }
        }
    }
}
