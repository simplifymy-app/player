package app.simplifymy.player.ui.screen.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.simplifymy.player.R
import app.simplifymy.player.container
import app.simplifymy.player.core.model.BarPosition
import app.simplifymy.player.ui.component.BottomActions
import app.simplifymy.player.ui.component.EmptyState
import app.simplifymy.player.ui.component.GlyphRow
import app.simplifymy.player.ui.component.IconAction
import app.simplifymy.player.ui.component.Icon
import app.simplifymy.player.ui.component.Icons
import app.simplifymy.player.ui.component.SectionHeader
import app.simplifymy.player.ui.component.TopLevelBar
import app.simplifymy.player.ui.component.TrackRow
import app.simplifymy.player.ui.component.rememberTrackMenu
import app.simplifymy.player.ui.playback
import app.simplifymy.player.ui.rememberPlayer
import app.simplifymy.player.ui.theme.Radius
import app.simplifymy.player.ui.theme.RoleText
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Space
import app.simplifymy.player.util.Format

@Composable
fun SearchScreen(
    navIcons: @Composable () -> Unit,
    position: BarPosition,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val library = LocalContext.current.container.library
    val tracks by library.tracks.collectAsStateWithLifecycle(emptyList())
    val albums by library.albums.collectAsStateWithLifecycle(emptyList())
    val artists by library.artists.collectAsStateWithLifecycle(emptyList())
    val current = playback
    val player = rememberPlayer()
    val scope = rememberCoroutineScope()
    val menuFor = rememberTrackMenu(scope, onOpenAlbum, onOpenArtist)
    var query by remember { mutableStateOf("") }

    val needle = query.trim().lowercase()
    val hits = needle.isNotEmpty()
    val matchedTracks = if (hits) tracks.filter {
        it.title.lowercase().contains(needle) || it.artist.lowercase().contains(needle) ||
            it.album.lowercase().contains(needle)
    } else emptyList()
    val matchedAlbums = if (hits) albums.filter { it.title.lowercase().contains(needle) } else emptyList()
    val matchedArtists = if (hits) artists.filter { it.name.lowercase().contains(needle) } else emptyList()

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        TopLevelBar(stringResource(R.string.search_title)) {
            if (position == BarPosition.Top) navIcons()
        }
        SearchField(query, { query = it }, Modifier.padding(horizontal = Space.screen))

        if (hits && matchedTracks.isEmpty() && matchedAlbums.isEmpty() && matchedArtists.isEmpty()) {
            EmptyState(
                stringResource(R.string.empty_search_title),
                stringResource(R.string.empty_search_message),
                Modifier.weight(1f).padding(top = Space.section),
            )
            if (position == BarPosition.Bottom) BottomActions { navIcons() }
            return@Column
        }

        LazyColumn(Modifier.fillMaxSize()) {
            if (matchedArtists.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.section_artists)) }
                items(matchedArtists, key = { "artist-" + it.name }) { artist ->
                    GlyphRow(
                        icon = Icons.Artist,
                        name = artist.name.ifBlank { stringResource(R.string.meta_unknown_artist) },
                        meta = pluralStringResource(R.plurals.count_tracks, artist.trackCount, artist.trackCount),
                        onClick = { onOpenArtist(artist.name) },
                    )
                }
            }
            if (matchedAlbums.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.section_albums)) }
                items(matchedAlbums, key = { "album-" + it.id }) { album ->
                    GlyphRow(
                        icon = Icons.Album,
                        name = album.title.ifBlank { stringResource(R.string.meta_unknown_album) },
                        meta = pluralStringResource(R.plurals.count_tracks, album.trackCount, album.trackCount),
                        onClick = { onOpenAlbum(album.id) },
                    )
                }
            }
            if (matchedTracks.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.section_tracks)) }
                items(matchedTracks, key = { it.path }) { track ->
                    TrackRow(
                        title = track.title,
                        subline = track.artist.ifBlank { stringResource(R.string.meta_unknown_artist) },
                        duration = Format.clock(track.durationMs),
                        onClick = { player.play(matchedTracks, matchedTracks.indexOf(track)) },
                        albumId = track.albumId,
                        current = current.track?.path == track.path,
                        playing = current.playing,
                        favorite = track.favorite,
                        menu = { menuFor(track) },
                    )
                }
            }
        }
        if (position == BarPosition.Bottom) BottomActions { navIcons() }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = Simplify.colors
    Row(
        modifier
            .fillMaxWidth()
            .height(Space.hitTarget)
            .clip(Radius.control)
            .background(colors.surfaceAlt)
            .padding(horizontal = Space.base + Space.gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Search, tint = colors.textFaint, decorative = true)
        Box(Modifier.weight(1f).padding(horizontal = Space.base)) {
            if (value.isEmpty()) {
                RoleText(
                    stringResource(R.string.search_placeholder),
                    Simplify.type.body,
                    color = colors.textFaint,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = Simplify.type.body.copy(color = colors.text),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            IconAction(Icons.Close, { onChange("") }, tint = colors.textMuted, size = 28.dp)
        }
    }
}
