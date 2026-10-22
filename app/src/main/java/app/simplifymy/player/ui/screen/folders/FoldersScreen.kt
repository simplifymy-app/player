package app.simplifymy.player.ui.screen.folders

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.simplifymy.player.R
import app.simplifymy.player.ui.component.ButtonKind
import app.simplifymy.player.ui.component.DetailBar
import app.simplifymy.player.ui.component.EmptyState
import app.simplifymy.player.ui.component.GlyphRow
import app.simplifymy.player.ui.component.Hairline
import app.simplifymy.player.ui.component.Icons
import app.simplifymy.player.ui.component.SectionHeader
import app.simplifymy.player.ui.component.SimplifyButton
import app.simplifymy.player.ui.containerViewModel
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Space

/**
 * Every folder with music in it, ticked when ignored. Untick to bring one back; the whole set is
 * written on Save, so nothing changes under the user mid-edit.
 */
@Composable
fun FoldersScreen(
    onBack: () -> Unit,
    viewModel: FoldersViewModel = containerViewModel { FoldersViewModel(it) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        DetailBar(
            title = stringResource(R.string.folders_title),
            onBack = onBack,
            meta = pluralStringResource(
                R.plurals.count_folders, state.folders.size, state.folders.size,
            ),
        )
        if (state.folders.isEmpty()) {
            EmptyState(
                stringResource(R.string.folders_none_title),
                stringResource(R.string.folders_none_message),
                Modifier.padding(top = Space.section),
            )
            return@Column
        }

        SectionHeader(
            stringResource(R.string.folders_section),
            count = state.checked.size.toString(),
        )
        LazyColumn(Modifier.weight(1f)) {
            items(state.folders, key = { it.path }) { folder ->
                val ignored = folder.path in state.checked
                GlyphRow(
                    icon = if (ignored) Icons.Check else Icons.Folder,
                    name = folder.name,
                    // Two folders can share a name, so the row carries the path that decides it.
                    meta = folder.path,
                    tint = if (ignored) Simplify.colors.accent else null,
                    trailing = pluralStringResource(
                        R.plurals.count_tracks, folder.trackCount, folder.trackCount,
                    ),
                    onClick = { viewModel.toggle(folder.path) },
                )
            }
        }
        Hairline()
        SimplifyButton(
            text = stringResource(R.string.action_save),
            onClick = { viewModel.save(onBack) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.screen, vertical = Space.rowGap),
            kind = ButtonKind.Primary,
            enabled = state.dirty,
        )
    }
}
