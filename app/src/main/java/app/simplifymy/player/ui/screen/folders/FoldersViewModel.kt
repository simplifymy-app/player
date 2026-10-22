package app.simplifymy.player.ui.screen.folders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.simplifymy.player.AppContainer
import app.simplifymy.player.core.model.Folder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FoldersUiState(
    val folders: List<Folder> = emptyList(),
    val ignored: Set<String> = emptySet(),
    val edited: Set<String>? = null,
) {
    /** What the checkboxes show: the edit in progress, or what is stored if nothing was touched. */
    val checked: Set<String> get() = edited ?: ignored
    val dirty: Boolean get() = edited != null && edited != ignored
}

class FoldersViewModel(private val container: AppContainer) : ViewModel() {

    private val edits = MutableStateFlow<Set<String>?>(null)
    private val library = container.library

    val state: StateFlow<FoldersUiState> =
        combine(library.folders, library.ignoredFolders, edits) { folders, ignored, edited ->
            FoldersUiState(folders, ignored.toSet(), edited)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FoldersUiState())

    fun toggle(path: String) {
        val current = state.value.checked
        edits.value = if (path in current) current - path else current + path
    }

    fun save(onSaved: () -> Unit) = viewModelScope.launch {
        library.setIgnoredFolders(state.value.checked)
        edits.value = null
        onSaved()
    }
}
