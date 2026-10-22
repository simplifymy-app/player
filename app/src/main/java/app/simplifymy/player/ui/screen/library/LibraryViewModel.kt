package app.simplifymy.player.ui.screen.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.simplifymy.player.AppContainer
import app.simplifymy.player.core.model.Album
import app.simplifymy.player.core.model.Artist
import app.simplifymy.player.core.model.LibraryTab
import app.simplifymy.player.core.model.Playlist
import app.simplifymy.player.core.model.SortKey
import app.simplifymy.player.core.model.Sorting
import app.simplifymy.player.core.model.Track
import app.simplifymy.player.core.model.sortedBy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryUiState(
    val tab: LibraryTab = LibraryTab.Tracks,
    val tracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val favorites: List<Track> = emptyList(),
    val sorting: Sorting = Sorting(),
) {
    val empty: Boolean get() = tracks.isEmpty()
}

class LibraryViewModel(private val container: AppContainer) : ViewModel() {

    private val tab = MutableStateFlow(LibraryTab.Tracks)
    private val library = container.library

    val state: StateFlow<LibraryUiState> = combine(
        tab,
        container.settings.settings,
        library.tracks,
        library.albums,
        library.artists,
    ) { tab, settings, tracks, albums, artists ->
        LibraryUiState(
            tab = tab,
            tracks = tracks.sortedBy(settings.sorting),
            albums = albums,
            artists = artists,
            sorting = settings.sorting,
        )
    }.combine(library.playlists) { state, playlists ->
        state.copy(playlists = playlists)
    }.combine(library.favorites) { state, favorites ->
        state.copy(favorites = favorites)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    fun selectTab(value: LibraryTab) { tab.value = value }

    fun setSort(key: SortKey) = viewModelScope.launch {
        container.settings.update { settings ->
            val current = settings.sorting
            val next = if (current.key == key) current.copy(descending = !current.descending)
            else Sorting(key, false)
            settings.copy(sorting = next)
        }
    }

    fun createPlaylist(name: String) = viewModelScope.launch { library.createPlaylist(name) }

    fun renamePlaylist(id: Long, name: String) = viewModelScope.launch { library.renamePlaylist(id, name) }

    fun deletePlaylist(id: Long) = viewModelScope.launch { library.deletePlaylist(id) }

}
