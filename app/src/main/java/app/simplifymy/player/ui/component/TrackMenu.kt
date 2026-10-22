package app.simplifymy.player.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.simplifymy.player.R
import app.simplifymy.player.container
import app.simplifymy.player.core.model.Playlist
import app.simplifymy.player.core.model.Track
import app.simplifymy.player.ui.LocalEditTrack
import app.simplifymy.player.ui.rememberPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun rememberTrackMenu(
    scope: CoroutineScope,
    onOpenAlbum: ((Long) -> Unit)? = null,
    onOpenArtist: ((String) -> Unit)? = null,
    onRemove: ((Track) -> Unit)? = null,
    removeLabelRes: Int? = null,
): (Track) -> List<MenuItem> {
    val context = LocalContext.current
    val library = context.container.library
    val writer = context.container.mediaWriter
    val player = rememberPlayer()
    var pending by remember { mutableStateOf<Track?>(null) }
    val deletion = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { context.container.rescan() }

    pending?.let { track ->
        AddToPlaylistSheet(
            onDismiss = { pending = null },
            onPick = { playlist -> scope.launch { library.addToPlaylist(playlist.id, listOf(track.path)) } },
            onCreate = { name ->
                scope.launch { library.addToPlaylist(library.createPlaylist(name), listOf(track.path)) }
            },
        )
    }

    val playNext = stringResource(R.string.menu_play_next)
    val addToQueue = stringResource(R.string.menu_add_to_queue)
    val addFavorite = stringResource(R.string.menu_add_favorite)
    val removeFavorite = stringResource(R.string.menu_remove_favorite)
    val addToPlaylist = stringResource(R.string.menu_add_to_playlist)
    val goToAlbum = stringResource(R.string.menu_go_to_album)
    val goToArtist = stringResource(R.string.menu_go_to_artist)
    val removeLabel = removeLabelRes?.let { stringResource(it) }
    val deleteLabel = stringResource(R.string.menu_delete_file)
    val editLabel = stringResource(R.string.menu_edit_metadata)
    val editTrack = LocalEditTrack.current

    return { track ->
        buildList {
            add(MenuItem(playNext) { player.playNext(listOf(track)) })
            add(MenuItem(addToQueue) { player.addToQueue(listOf(track)) })
            add(
                MenuItem(if (track.favorite) removeFavorite else addFavorite) {
                    scope.launch { library.setFavorite(track.path, !track.favorite) }
                }
            )
            add(MenuItem(addToPlaylist) { pending = track })
            if (onOpenAlbum != null && track.albumId > 0) {
                add(MenuItem(goToAlbum) { onOpenAlbum(track.albumId) })
            }
            if (onOpenArtist != null && track.artist.isNotBlank()) {
                add(MenuItem(goToArtist) { onOpenArtist(track.artist) })
            }
            if (onRemove != null && removeLabel != null) {
                add(MenuItem(removeLabel, danger = true) { onRemove(track) })
            }
            add(MenuItem(editLabel) { editTrack(track.path) })
            add(
                MenuItem(deleteLabel, danger = true) {
                    val request = runCatching { writer.deleteRequest(listOf(track)) }.getOrNull()
                    if (request != null) {
                        deletion.launch(IntentSenderRequest.Builder(request).build())
                    }
                }
            )
        }
    }
}

@Composable
private fun AddToPlaylistSheet(
    onDismiss: () -> Unit,
    onPick: (Playlist) -> Unit,
    onCreate: (String) -> Unit,
) {
    val library = LocalContext.current.container.library
    val playlists by library.playlists.collectAsStateWithLifecycle(emptyList())
    var creating by remember { mutableStateOf(false) }

    BottomSheet(visible = !creating, onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth()) {
            SectionHeader(stringResource(R.string.menu_add_to_playlist))
            MenuLine(MenuItem(stringResource(R.string.menu_new_playlist)) {}) { creating = true }
            playlists.forEach { playlist ->
                MenuLine(MenuItem(playlist.name) {}) { onPick(playlist); onDismiss() }
            }
        }
    }
    TextFieldDialog(
        visible = creating,
        title = stringResource(R.string.playlist_new_title),
        hint = stringResource(R.string.playlist_name_hint),
        confirm = stringResource(R.string.action_create),
        onConfirm = { name -> onCreate(name); onDismiss() },
        onDismiss = { creating = false; onDismiss() },
    )
}
