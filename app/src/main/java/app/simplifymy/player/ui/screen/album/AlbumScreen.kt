package app.simplifymy.player.ui.screen.album

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.simplifymy.player.R
import app.simplifymy.player.container
import app.simplifymy.player.core.model.Track
import app.simplifymy.player.core.model.totalDurationMs
import app.simplifymy.player.ui.component.Artwork
import app.simplifymy.player.ui.component.DetailBar
import app.simplifymy.player.ui.component.IconAction
import app.simplifymy.player.ui.component.Icons
import app.simplifymy.player.ui.component.SectionHeader
import app.simplifymy.player.ui.component.TrackRow
import app.simplifymy.player.ui.component.rememberTrackMenu
import app.simplifymy.player.ui.playback
import app.simplifymy.player.ui.rememberPlayer
import app.simplifymy.player.ui.theme.Space
import app.simplifymy.player.util.Format

@Composable
fun AlbumScreen(albumId: Long, onBack: () -> Unit, onOpenArtist: (String) -> Unit) {
    val library = LocalContext.current.container.library
    val tracks by library.albumTracks(albumId).collectAsStateWithLifecycle(emptyList())
    val current = playback
    val player = rememberPlayer()
    val scope = rememberCoroutineScope()
    val menuFor = rememberTrackMenu(scope, onOpenArtist = onOpenArtist)
    val first = tracks.firstOrNull()

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        DetailBar(
            title = first?.album?.ifBlank { null } ?: stringResource(R.string.meta_unknown_album),
            onBack = onBack,
            meta = stringResource(R.string.meta_pair, pluralStringResource(R.plurals.count_tracks, tracks.size, tracks.size), Format.clock(tracks.totalDurationMs()),
            ),
        ) {
            IconAction(Icons.Shuffle, { player.play(tracks.shuffled()) })
            IconAction(Icons.Play, { player.play(tracks) })
        }

        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(
                    Modifier.padding(horizontal = Space.screen, vertical = Space.base),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Artwork(albumId, Modifier.size(180.dp))
                }
            }
            // Freezer groups a multi-disc album by disc; a single-disc one gets no header.
            val discs = tracks.groupBy { it.discNumber }
            discs.forEach { (disc, discTracks) ->
                if (discs.size > 1) {
                    item(key = "disc-$disc") {
                        SectionHeader(stringResource(R.string.meta_disc, disc))
                    }
                }
                items(discTracks, key = { it.path }) { track ->
                    AlbumTrackRow(track, tracks, current.track?.path, current.playing, player::play) { menuFor(track) }
                }
            }
        }
    }
}

@Composable
private fun AlbumTrackRow(
    track: Track,
    all: List<Track>,
    currentPath: String?,
    playing: Boolean,
    onPlay: (List<Track>, Int) -> Unit,
    menu: () -> List<app.simplifymy.player.ui.component.MenuItem>,
) {
    TrackRow(
        title = track.title,
        subline = track.artist.ifBlank { stringResource(R.string.meta_unknown_artist) },
        duration = Format.clock(track.durationMs),
        onClick = { onPlay(all, all.indexOf(track)) },
        number = Format.index(track.trackNumber),
        current = currentPath == track.path,
        playing = playing,
        favorite = track.favorite,
        menu = menu,
    )
}
