package app.simplifymy.player

import android.content.Context
import app.simplifymy.player.core.data.CoverSearch
import app.simplifymy.player.core.data.LibraryRepository
import app.simplifymy.player.core.data.LyricsReader
import app.simplifymy.player.core.db.AppDatabase
import app.simplifymy.player.core.media.MediaStoreScanner
import app.simplifymy.player.core.media.MediaWriter
import app.simplifymy.player.core.media.TagEditor
import app.simplifymy.player.core.prefs.PlaybackMemory
import app.simplifymy.player.core.prefs.SettingsStore
import app.simplifymy.player.playback.MediaPlayerController
import app.simplifymy.player.playback.PlayerController
import coil3.SingletonImageLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class AppContainer(context: Context) {
    private val app = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val database = AppDatabase.open(app)
    val settings = SettingsStore(app)
    val library = LibraryRepository(database, MediaStoreScanner(app))
    val lyrics = LyricsReader()
    val mediaWriter = MediaWriter(app)
    val tagEditor = TagEditor(app)
    val coverSearch = CoverSearch()

    val player: PlayerController by lazy {
        MediaPlayerController(
            context = app,
            scope = scope,
            onTrackStarted = { track ->
                scope.launch {
                    if (settings.settings.first().keepHistory) library.recordPlay(track.path)
                }
            },
            onQueueChanged = { paths, index, positionMs ->
                scope.launch { settings.remember(PlaybackMemory(paths, index, positionMs)) }
            },
        )
    }

    fun start() {
        scope.launch {
            library.sync()
            if (settings.settings.first().resumeOnStart) restoreQueue()
        }
        scope.launch { library.changes.debounce(SYNC_DEBOUNCE_MS).collect { library.sync() } }
    }

    fun rescan(onDone: (Int) -> Unit = {}) {
        scope.launch { onDone(library.sync()) }
    }

    fun forgetArtwork() {
        SingletonImageLoader.get(app).memoryCache?.clear()
    }

    private companion object { const val SYNC_DEBOUNCE_MS = 500L }

    private suspend fun restoreQueue() {
        val memory = settings.memory.first()
        if (memory.paths.isEmpty()) return
        val tracks = library.tracksForPaths(memory.paths)
        if (tracks.isEmpty()) return
        (player as? MediaPlayerController)?.restore(tracks, memory.index, memory.positionMs)
    }
}
