package app.simplifymy.player.ui.screen.edit

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.simplifymy.player.R
import app.simplifymy.player.ui.component.BottomSheet
import app.simplifymy.player.ui.component.ButtonKind
import app.simplifymy.player.ui.component.DetailBar
import app.simplifymy.player.ui.component.EmptyState
import app.simplifymy.player.ui.component.Hairline
import app.simplifymy.player.ui.component.Icon
import app.simplifymy.player.ui.component.Icons
import app.simplifymy.player.ui.component.SimplifyButton
import app.simplifymy.player.ui.component.pressable
import app.simplifymy.player.ui.containerViewModel
import app.simplifymy.player.ui.theme.Radius
import app.simplifymy.player.ui.theme.RoleText
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Space
import coil3.compose.AsyncImage

@Composable
fun EditTrackScreen(
    path: String,
    onBack: () -> Unit,
    viewModel: EditTrackViewModel = containerViewModel(key = path) { EditTrackViewModel(it, path) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = Simplify.colors
    var searching by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        if (it.resultCode == Activity.RESULT_OK) viewModel.save(onBack)
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(viewModel::pickImage)
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding()) {
        DetailBar(
            title = stringResource(R.string.menu_edit_metadata),
            onBack = onBack,
            meta = state.track?.path?.substringAfterLast('/'),
        )
        if (state.original == null) {
            state.error?.let {
                EmptyState(stringResource(it), "", Modifier.padding(top = Space.section))
            }
            return@Column
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screen, vertical = Space.base),
            verticalArrangement = Arrangement.spacedBy(Space.rowGap),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.rowGap)) {
                Box(
                    Modifier.size(132.dp).clip(Radius.card).background(colors.surfaceAlt),
                    contentAlignment = Alignment.Center,
                ) {
                    state.cover?.let {
                        AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } ?: Icon(Icons.Album, tint = colors.textFaint, decorative = true)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.base)) {
                    SimplifyButton(
                        stringResource(R.string.cover_search), { searching = true },
                        Modifier.fillMaxWidth(), icon = Icons.Search,
                    )
                    SimplifyButton(
                        stringResource(R.string.cover_pick),
                        { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        Modifier.fillMaxWidth(), icon = Icons.Folder,
                    )
                    SimplifyButton(
                        stringResource(R.string.cover_remove), viewModel::removeCover,
                        Modifier.fillMaxWidth(), ButtonKind.Ghost, enabled = state.cover != null,
                    )
                }
            }

            val tags = state.tags
            TagField(R.string.field_title, tags.title) { v -> viewModel.update { it.copy(title = v) } }
            TagField(R.string.field_artist, tags.artist) { v -> viewModel.update { it.copy(artist = v) } }
            TagField(R.string.field_album, tags.album) { v -> viewModel.update { it.copy(album = v) } }
            TagField(R.string.field_album_artist, tags.albumArtist) { v -> viewModel.update { it.copy(albumArtist = v) } }
            TagField(R.string.field_genre, tags.genre) { v -> viewModel.update { it.copy(genre = v) } }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.base)) {
                NumberField(R.string.field_year, tags.year, Modifier.weight(1f)) { v -> viewModel.update { it.copy(year = v) } }
                NumberField(R.string.field_track, tags.trackNumber, Modifier.weight(1f)) { v -> viewModel.update { it.copy(trackNumber = v) } }
                NumberField(R.string.field_disc, tags.discNumber, Modifier.weight(1f)) { v -> viewModel.update { it.copy(discNumber = v) } }
            }
            TagField(R.string.field_composer, tags.composer) { v -> viewModel.update { it.copy(composer = v) } }
            TagField(R.string.field_comment, tags.comment, singleLine = false) { v -> viewModel.update { it.copy(comment = v) } }
        }

        Hairline()
        state.error?.let {
            RoleText(
                stringResource(it), Simplify.type.meta, color = colors.danger,
                modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = Space.base),
            )
        }
        SimplifyButton(
            text = stringResource(if (state.saving) R.string.edit_saving else R.string.action_save),
            onClick = {
                val request = runCatching { viewModel.writeRequest() }.getOrNull()
                if (request == null) viewModel.save(onBack)
                else permission.launch(IntentSenderRequest.Builder(request).build())
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.rowGap),
            kind = ButtonKind.Primary,
            enabled = state.dirty && !state.saving,
        )
    }

    CoverSearchSheet(visible = searching, viewModel = viewModel, onDismiss = { searching = false })
}

@Composable
private fun CoverSearchSheet(visible: Boolean, viewModel: EditTrackViewModel, onDismiss: () -> Unit) {
    val search by viewModel.search.collectAsStateWithLifecycle()
    val colors = Simplify.colors
    BottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Space.screen),
            verticalArrangement = Arrangement.spacedBy(Space.rowGap),
        ) {
            RoleText(stringResource(R.string.cover_search_title), Simplify.type.title)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.base)) {
                FieldBox(
                    value = search.query,
                    onChange = viewModel::setQuery,
                    hint = stringResource(R.string.cover_search_hint),
                    modifier = Modifier.weight(1f),
                    keyboard = KeyboardOptions(imeAction = ImeAction.Search),
                    actions = KeyboardActions(onSearch = { viewModel.searchCovers() }),
                )
                SimplifyButton(
                    stringResource(R.string.action_search), viewModel::searchCovers,
                    kind = ButtonKind.Primary, enabled = search.query.isNotBlank() && !search.searching,
                )
            }
            val status = when {
                search.searching -> R.string.cover_searching
                search.failed -> R.string.cover_failed
                search.searched && search.hits.isEmpty() -> R.string.cover_none
                else -> null
            }
            status?.let { RoleText(stringResource(it), Simplify.type.body, color = colors.textMuted) }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.heightIn(max = 420.dp),
                horizontalArrangement = Arrangement.spacedBy(Space.base),
                verticalArrangement = Arrangement.spacedBy(Space.base),
            ) {
                items(search.hits, key = { it.url }) { hit ->
                    Column(
                        Modifier
                            .alpha(if (search.downloading != null && search.downloading != hit) 0.4f else 1f)
                            .pressable({ viewModel.chooseHit(hit, onDismiss) }, enabled = search.downloading == null, shape = Radius.card),
                        verticalArrangement = Arrangement.spacedBy(Space.gutter),
                    ) {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(1f).clip(Radius.card).background(colors.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            hit.thumbnail?.let {
                                AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            } ?: Icon(Icons.Album, tint = colors.textFaint, decorative = true)
                        }
                        RoleText(hit.title, Simplify.type.meta, maxLines = 1)
                        RoleText(hit.artist, Simplify.type.meta, color = colors.textMuted, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun TagField(label: Int, value: String, singleLine: Boolean = true, onChange: (String) -> Unit) {
    LabeledField(label, Modifier.fillMaxWidth()) {
        FieldBox(value, onChange, singleLine = singleLine)
    }
}

@Composable
private fun NumberField(label: Int, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    LabeledField(label, modifier) {
        FieldBox(
            value = value,
            onChange = { onChange(it.filter(Char::isDigit)) },
            keyboard = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }
}

@Composable
private fun LabeledField(label: Int, modifier: Modifier, field: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.gutter)) {
        RoleText(stringResource(label), Simplify.type.meta, color = Simplify.colors.textMuted, maxLines = 1)
        field()
    }
}

@Composable
private fun FieldBox(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    singleLine: Boolean = true,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    actions: KeyboardActions = KeyboardActions.Default,
) {
    val colors = Simplify.colors
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = Space.hitTarget)
            .clip(Radius.control)
            .background(colors.surfaceAlt)
            .padding(horizontal = Space.base + Space.gutter, vertical = Space.base),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty() && hint != null) {
            RoleText(hint, Simplify.type.body, color = colors.textFaint, maxLines = 1)
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = singleLine,
            textStyle = Simplify.type.body.copy(color = colors.text),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = keyboard,
            keyboardActions = actions,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
