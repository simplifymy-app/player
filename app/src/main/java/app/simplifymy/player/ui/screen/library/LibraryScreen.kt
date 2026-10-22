package app.simplifymy.player.ui.screen.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.simplifymy.player.R
import app.simplifymy.player.core.model.BarPosition
import app.simplifymy.player.core.model.Folder
import app.simplifymy.player.core.model.LibraryTab
import app.simplifymy.player.core.model.TabStyle
import app.simplifymy.player.core.prefs.Settings
import app.simplifymy.player.core.model.Playlist
import app.simplifymy.player.core.model.SortKey
import app.simplifymy.player.core.model.Track
import app.simplifymy.player.core.model.totalDurationMs
import app.simplifymy.player.ui.component.ArtworkCard
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.platform.LocalContext
import app.simplifymy.player.container
import app.simplifymy.player.ui.component.BottomSheet
import app.simplifymy.player.ui.component.SectionHeader
import app.simplifymy.player.ui.component.ButtonKind
import app.simplifymy.player.ui.component.ConfirmDialog
import app.simplifymy.player.ui.component.SimplifyButton
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.component.EmptyState
import app.simplifymy.player.ui.component.GlyphRow
import app.simplifymy.player.ui.component.IconAction
import app.simplifymy.player.ui.component.Icons
import app.simplifymy.player.ui.component.Menu
import app.simplifymy.player.ui.component.MenuItem
import app.simplifymy.player.ui.component.Segmented
import app.simplifymy.player.ui.component.TextFieldDialog
import app.simplifymy.player.ui.component.BottomActions
import app.simplifymy.player.ui.component.TopLevelBar
import app.simplifymy.player.ui.component.TrackRow
import app.simplifymy.player.ui.component.rememberTrackMenu
import app.simplifymy.player.ui.containerViewModel
import app.simplifymy.player.ui.playback
import app.simplifymy.player.ui.rememberPlayer
import app.simplifymy.player.ui.theme.Space
import app.simplifymy.player.util.Format
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(
    settings: Settings,
    navIcons: @Composable () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: LibraryViewModel = containerViewModel { LibraryViewModel(it) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val current = playback
    val player = rememberPlayer()
    val scope = rememberCoroutineScope()
    val menuFor = rememberTrackMenu(scope, onOpenAlbum, onOpenArtist)
    val pager = rememberPagerState(initialPage = state.tab.ordinal) { LibraryTab.entries.size }
    LaunchedEffect(pager) {
        snapshotFlow { pager.currentPage }.collect { viewModel.selectTab(LibraryTab.entries[it]) }
    }
    var creating by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Playlist?>(null) }
    var deleting by remember { mutableStateOf<Playlist?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // The switcher and the overflow travel together, either in the bar or at the foot.
        val actions: @Composable () -> Unit = {
            navIcons()
            LibraryOverflow(
                sorting = state.sorting,
                onSort = viewModel::setSort,
                onHistory = onOpenHistory,
                onSettings = onOpenSettings,
                onShuffleAll = { player.play(state.tracks.shuffled()) },
                onOpenFolders = onOpenFolders,
                onHistoryOffered = settings.keepHistory,
            )
        }
        TopLevelBar(stringResource(R.string.library_title)) {
            if (settings.navPosition == BarPosition.Top) actions()
        }
        val tabs: @Composable () -> Unit = {
            Segmented(
                options = LibraryTab.entries,
                selected = state.tab,
                onSelect = { tab -> scope.launch { pager.animateScrollToPage(tab.ordinal) } },
                // The strip sits on the same side padding as a track row, edge for edge.
                modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.base),
                icon = if (settings.tabsStyle == TabStyle.Text) null else { tab -> tab.icon() },
                label = if (settings.tabsStyle == TabStyle.Icon) null
                else { tab -> stringResource(tab.labelRes) },
            )
        }
        if (settings.tabsPosition == BarPosition.Top) tabs()

        if (state.empty) {
            EmptyState(
                stringResource(R.string.empty_library_title),
                stringResource(R.string.empty_library_message),
                Modifier.padding(top = Space.section),
            )
            return@Column
        }

        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
            when (LibraryTab.entries[page]) {
                LibraryTab.Tracks -> LazyColumn(Modifier.fillMaxSize()) {
                    items(state.tracks, key = { it.path }) { track ->
                        TrackRow(
                            title = track.title,
                            subline = track.artistLine(),
                            duration = Format.clock(track.durationMs),
                            onClick = { player.play(state.tracks, state.tracks.indexOf(track)) },
                            albumId = track.albumId,
                            current = current.track?.path == track.path,
                            playing = current.playing,
                            favorite = track.favorite,
                            menu = { menuFor(track) },
                        )
                    }
                }

                LibraryTab.Albums -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(Space.rowGap),
                ) {
                    items(state.albums, key = { it.id }) { album ->
                        ArtworkCard(
                            albumId = album.id,
                            name = album.title.ifBlank { stringResource(R.string.meta_unknown_album) },
                            meta = pluralStringResource(R.plurals.count_tracks, album.trackCount, album.trackCount),
                            onClick = { onOpenAlbum(album.id) },
                        )
                    }
                }

                LibraryTab.Artists -> LazyColumn(Modifier.fillMaxSize()) {
                    items(state.artists, key = { it.name }) { artist ->
                        GlyphRow(
                            icon = Icons.Artist,
                            name = artist.name.ifBlank { stringResource(R.string.meta_unknown_artist) },
                            meta = stringResource(
                R.string.meta_pair,
                pluralStringResource(R.plurals.count_albums, artist.albumCount, artist.albumCount),
                pluralStringResource(R.plurals.count_tracks, artist.trackCount, artist.trackCount),
            ),
                            onClick = { onOpenArtist(artist.name) },
                        )
                    }
                }

                LibraryTab.Playlists -> PlaylistList(
                    playlists = state.playlists,
                    favorites = state.favorites,
                    onOpen = onOpenPlaylist,
                    onNew = { creating = true },
                    onRename = { renaming = it },
                    onDelete = { deleting = it },
                    onPlayFavorites = { player.play(state.favorites) },
                )
            }
        }
        if (settings.tabsPosition == BarPosition.Bottom) tabs()
        if (settings.navPosition == BarPosition.Bottom) BottomActions { actions() }
    }

    TextFieldDialog(
        visible = creating,
        title = stringResource(R.string.playlist_new_title),
        hint = stringResource(R.string.playlist_name_hint),
        confirm = stringResource(R.string.action_create),
        onConfirm = viewModel::createPlaylist,
        onDismiss = { creating = false },
    )
    renaming?.let { playlist ->
        TextFieldDialog(
            visible = true,
            title = stringResource(R.string.playlist_rename_title),
            hint = stringResource(R.string.playlist_name_hint),
            confirm = stringResource(R.string.action_rename),
            initial = playlist.name,
            onConfirm = { viewModel.renamePlaylist(playlist.id, it) },
            onDismiss = { renaming = null },
        )
    }
    deleting?.let { playlist ->
        ConfirmDialog(
            visible = true,
            title = stringResource(R.string.playlist_delete_title),
            message = stringResource(R.string.playlist_delete_message),
            confirm = stringResource(R.string.action_delete),
            onConfirm = { viewModel.deletePlaylist(playlist.id) },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun PlaylistList(
    playlists: List<Playlist>,
    favorites: List<Track>,
    onOpen: (Playlist) -> Unit,
    onNew: () -> Unit,
    onRename: (Playlist) -> Unit,
    onDelete: (Playlist) -> Unit,
    onPlayFavorites: () -> Unit,
) {
    val renameLabel = stringResource(R.string.menu_rename_playlist)
    val deleteLabel = stringResource(R.string.menu_delete_playlist)
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            GlyphRow(
                icon = Icons.Heart,
                name = stringResource(R.string.favorites_title),
                meta = stringResource(R.string.meta_pair, pluralStringResource(R.plurals.count_tracks, favorites.size, favorites.size), Format.clock(favorites.totalDurationMs()),
                ),
                onClick = onPlayFavorites,
            )
        }
        item {
            GlyphRow(
                icon = Icons.Plus,
                name = stringResource(R.string.menu_new_playlist),
                meta = "",
                onClick = onNew,
            )
        }
        items(playlists, key = { it.id }) { playlist ->
            GlyphRow(
                icon = Icons.Playlist,
                name = playlist.name,
                meta = stringResource(R.string.meta_pair, pluralStringResource(R.plurals.count_tracks, playlist.trackCount, playlist.trackCount), Format.clock(playlist.durationMs)),
                onClick = { onOpen(playlist) },
                menu = {
                    listOf(
                        MenuItem(renameLabel) { onRename(playlist) },
                        MenuItem(deleteLabel, danger = true) { onDelete(playlist) },
                    )
                },
            )
        }
    }
    if (playlists.isEmpty()) {
        EmptyState(
            stringResource(R.string.empty_playlists_title),
            stringResource(R.string.empty_playlists_message),
            Modifier.padding(top = 120.dp),
        )
    }
}

@Composable
private fun LibraryOverflow(
    sorting: app.simplifymy.player.core.model.Sorting,
    onSort: (SortKey) -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onShuffleAll: () -> Unit,
    onOpenFolders: () -> Unit,
    onHistoryOffered: Boolean,
) {
    var open by remember { mutableStateOf(false) }
    var sortOpen by remember { mutableStateOf(false) }
    Box {
        IconAction(Icons.More, { open = true })
        Menu(
            expanded = open,
            items = buildList {
                add(MenuItem(stringResource(R.string.action_shuffle_all), onClick = onShuffleAll))
                add(MenuItem(stringResource(R.string.menu_sort_by)) { sortOpen = true })
                add(MenuItem(stringResource(R.string.menu_folders), onClick = onOpenFolders))
                // With history off there is nothing to show, so the way in goes too.
                if (onHistoryOffered) {
                    add(MenuItem(stringResource(R.string.menu_history), onClick = onHistory))
                }
                add(MenuItem(stringResource(R.string.menu_settings), onClick = onSettings))
            },
            onDismiss = { open = false },
        )
        Menu(
            expanded = sortOpen,
            items = SortKey.entries.map { key ->
                val arrow = if (sorting.descending) " \u2193" else " \u2191"
                val marker = if (key == sorting.key) arrow else ""
                MenuItem(stringResource(key.labelRes) + marker) { onSort(key) }
            },
            onDismiss = { sortOpen = false },
        )
    }
}

@Composable
internal fun Track.artistLine(): String =
    artist.ifBlank { stringResource(R.string.meta_unknown_artist) }

private fun LibraryTab.icon() = when (this) {
    LibraryTab.Tracks -> Icons.Track
    LibraryTab.Albums -> Icons.Album
    LibraryTab.Artists -> Icons.Artist
    LibraryTab.Playlists -> Icons.Playlist
}


