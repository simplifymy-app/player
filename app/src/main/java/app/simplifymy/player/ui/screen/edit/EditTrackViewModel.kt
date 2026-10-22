package app.simplifymy.player.ui.screen.edit

import android.content.IntentSender
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.simplifymy.player.AppContainer
import app.simplifymy.player.R
import app.simplifymy.player.core.data.CoverHit
import app.simplifymy.player.core.media.CoverEdit
import app.simplifymy.player.core.media.TrackTags
import app.simplifymy.player.core.media.toCoverJpeg
import app.simplifymy.player.core.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EditTrackUiState(
    val track: Track? = null,
    val original: TrackTags? = null,
    val tags: TrackTags = TrackTags(),
    val cover: ByteArray? = null,
    val coverEdit: CoverEdit = CoverEdit.Keep,
    val saving: Boolean = false,
    val error: Int? = null,
) {
    val dirty: Boolean get() = original != null && (tags != original || coverEdit != CoverEdit.Keep)
}

data class CoverSearchUiState(
    val query: String = "",
    val searching: Boolean = false,
    val searched: Boolean = false,
    val failed: Boolean = false,
    val hits: List<CoverHit> = emptyList(),
    val downloading: CoverHit? = null,
)

class EditTrackViewModel(private val container: AppContainer, private val path: String) : ViewModel() {

    private val _state = MutableStateFlow(EditTrackUiState())
    val state: StateFlow<EditTrackUiState> = _state

    private val _search = MutableStateFlow(CoverSearchUiState())
    val search: StateFlow<CoverSearchUiState> = _search
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            val track = container.library.tracksForPaths(listOf(path)).firstOrNull()
            if (track == null) {
                _state.update { it.copy(error = R.string.edit_read_failed) }
                return@launch
            }
            runCatching { container.tagEditor.read(track) }
                .onSuccess { (tags, cover) ->
                    _state.update { it.copy(track = track, original = tags, tags = tags, cover = cover) }
                    _search.update { it.copy(query = listOf(tags.artist, tags.album.ifBlank { tags.title }).filter(String::isNotBlank).joinToString(" ")) }
                }
                .onFailure { _state.update { it.copy(track = track, error = R.string.edit_read_failed) } }
        }
    }

    fun update(transform: (TrackTags) -> TrackTags) = _state.update { it.copy(tags = transform(it.tags)) }

    fun removeCover() = _state.update { it.copy(cover = null, coverEdit = CoverEdit.Remove) }

    fun pickImage(uri: Uri) = viewModelScope.launch {
        container.tagEditor.readImage(uri)?.let(::useCover)
    }

    fun setQuery(query: String) = _search.update { it.copy(query = query) }

    fun searchCovers() {
        val query = _search.value.query
        if (query.isBlank()) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _search.update { it.copy(searching = true, failed = false, hits = emptyList()) }
            runCatching { container.coverSearch.search(query) }
                .onSuccess { hits -> _search.update { it.copy(searching = false, searched = true, hits = hits) } }
                .onFailure { _search.update { it.copy(searching = false, searched = true, failed = true) } }
        }
    }

    fun chooseHit(hit: CoverHit, onChosen: () -> Unit) = viewModelScope.launch {
        _search.update { it.copy(downloading = hit) }
        val jpeg = runCatching {
            withContext(Dispatchers.Default) { toCoverJpeg(container.coverSearch.download(hit.url)) }
        }.getOrNull()
        _search.update { it.copy(downloading = null) }
        if (jpeg == null) {
            _search.update { it.copy(failed = true) }
            return@launch
        }
        useCover(jpeg)
        onChosen()
    }

    fun writeRequest(): IntentSender? = _state.value.track?.let { container.tagEditor.writeRequest(it) }

    fun save(onSaved: () -> Unit) = viewModelScope.launch {
        val current = _state.value
        val track = current.track ?: return@launch
        _state.update { it.copy(saving = true, error = null) }
        runCatching { container.tagEditor.write(track, current.tags, current.coverEdit) }
            .onSuccess {
                container.library.sync()
                container.library.tracksForPaths(listOf(track.path)).firstOrNull()?.let { updated ->
                    container.player.refresh(listOf(updated.copy(favorite = track.favorite)))
                }
                container.forgetArtwork()
                _state.update { it.copy(saving = false) }
                onSaved()
            }
            .onFailure { _state.update { it.copy(saving = false, error = R.string.edit_save_failed) } }
    }

    private fun useCover(jpeg: ByteArray) = _state.update { it.copy(cover = jpeg, coverEdit = CoverEdit.Replace(jpeg)) }
}
