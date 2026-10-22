package app.simplifymy.player.ui.screen.artist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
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
import app.simplifymy.player.ui.component.GlyphRow
import app.simplifymy.player.ui.component.IconAction
import app.simplifymy.player.ui.component.Icons
import app.simplifymy.player.ui.component.SectionHeader
import app.simplifymy.player.ui.component.TrackRow
import app.simplifymy.player.ui.component.rememberTrackMenu
import app.simplifymy.player.ui.playback
import app.simplifymy.player.ui.rememberPlayer
import app.simplifymy.player.util.Format

@Composable
fun ArtistScreen(name: String, onBack: () -> Unit, onOpenAlbum: (Long) -> Unit) {
    val library = LocalContext.current.container.library
    val tracks by library.artistTracks(name).collectAsStateWithLifecycle(emptyList())
    val current = playback
    val player = rememberPlayer()
    val scope = rememberCoroutineScope()
    val menuFor = rememberTrackMenu(scope, onOpenAlbum = onOpenAlbum)
    val albums = tracks.groupBy { it.albumId }

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        DetailBar(
            title = name.ifBlank { stringResource(R.string.meta_unknown_artist) },
            onBack = onBack,
            meta = stringResource(
                R.string.meta_pair,
                pluralStringResource(R.plurals.count_albums, albums.size, albums.size),
                pluralStringResource(R.plurals.count_tracks, tracks.size, tracks.size),
            ),
        ) {
            IconAction(Icons.Shuffle, { player.play(tracks.shuffled()) })
            IconAction(Icons.Play, { player.play(tracks) })
        }

        LazyColumn(Modifier.fillMaxSize()) {
            item { SectionHeader(stringResource(R.string.section_albums), count = albums.size.toString()) }
            albums.forEach { (albumId, albumTracks) ->
                item(key = "album-$albumId") {
                    GlyphRow(
                        icon = Icons.Album,
                        name = albumTracks.first().album.ifBlank {
                            stringResource(R.string.meta_unknown_album)
                        },
                        meta = stringResource(R.string.meta_pair, pluralStringResource(R.plurals.count_tracks, albumTracks.size, albumTracks.size), Format.clock(albumTracks.totalDurationMs()),
                        ),
                        onClick = { onOpenAlbum(albumId) },
                    )
                }
            }
            item { SectionHeader(stringResource(R.string.section_tracks), count = tracks.size.toString()) }
            items(tracks, key = { it.path }) { track ->
                TrackRow(
                    title = track.title,
                    subline = track.album.ifBlank { stringResource(R.string.meta_unknown_album) },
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
