package app.simplifymy.player.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import app.simplifymy.player.core.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MediaPlayerController(
    context: Context,
    private val scope: CoroutineScope,
    private val onTrackStarted: (Track) -> Unit,
    private val onQueueChanged: (paths: List<String>, index: Int, positionMs: Long) -> Unit,
) : PlayerController {

    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val _position = MutableStateFlow(PlaybackPosition())
    override val position: StateFlow<PlaybackPosition> = _position.asStateFlow()

    private var controller: MediaController? = null
    private var ticker: Job? = null
    private var lastStartedPath: String? = null

    init {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            controller = future.get().apply { addListener(PlayerListener()) }
            publish()
        }, ContextCompat.getMainExecutor(context))
    }

    private inner class PlayerListener : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) startTicking() else stopTicking()
            publish()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            publish()
            remember()
            mediaItem?.toTrack()?.let { track ->
                if (track.path != lastStartedPath) {
                    lastStartedPath = track.path
                    onTrackStarted(track)
                }
            }
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            publish()
            remember()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = publish()

        override fun onRepeatModeChanged(repeatMode: Int) = publish()

        override fun onPlaybackStateChanged(playbackState: Int) = publish()
    }

    override fun play(tracks: List<Track>, startIndex: Int) {
        val player = controller ?: return
        if (tracks.isEmpty()) return
        player.setMediaItems(tracks.map(Track::toMediaItem), startIndex.coerceIn(tracks.indices), 0)
        player.prepare()
        player.play()
    }

    override fun toggle() {
        val player = controller ?: return
        if (player.isPlaying) player.pause() else player.play()
    }

    override fun pause() {
        controller?.pause()
    }

    override fun next() {
        controller?.seekToNextMediaItem()
    }

    override fun previous() {
        val player = controller ?: return
        if (player.currentPosition > RESTART_THRESHOLD_MS || !player.hasPreviousMediaItem()) {
            player.seekTo(0)
        } else {
            player.seekToPreviousMediaItem()
        }
    }

    override fun skipBack() {
        controller?.seekToPreviousMediaItem()
    }

    override fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0))
        publishPosition()
    }

    override fun jumpTo(index: Int) {
        val player = controller ?: return
        if (index in 0 until player.mediaItemCount) {
            player.seekTo(index, 0)
            player.play()
        }
    }

    override fun playNext(tracks: List<Track>) {
        val player = controller ?: return
        val at = (player.currentMediaItemIndex + 1).coerceAtMost(player.mediaItemCount)
        player.addMediaItems(at, tracks.map(Track::toMediaItem))
        if (player.mediaItemCount == tracks.size) player.prepare()
    }

    override fun addToQueue(tracks: List<Track>) {
        val player = controller ?: return
        player.addMediaItems(tracks.map(Track::toMediaItem))
        if (player.mediaItemCount == tracks.size) player.prepare()
    }

    override fun removeFromQueue(index: Int) {
        val player = controller ?: return
        if (index in 0 until player.mediaItemCount) player.removeMediaItem(index)
    }

    override fun moveInQueue(from: Int, to: Int) {
        val player = controller ?: return
        val count = player.mediaItemCount
        if (from in 0 until count && to in 0 until count && from != to) player.moveMediaItem(from, to)
    }

    override fun refresh(tracks: List<Track>) {
        val player = controller ?: return
        val byPath = tracks.associateBy { it.path }
        for (index in 0 until player.mediaItemCount) {
            val track = byPath[player.getMediaItemAt(index).toTrack().path] ?: continue
            player.replaceMediaItem(index, track.toMediaItem())
        }
    }

    override fun setShuffle(shuffle: Boolean) {
        controller?.shuffleModeEnabled = shuffle
    }

    fun restore(tracks: List<Track>, index: Int, positionMs: Long) {
        val player = controller ?: return
        if (tracks.isEmpty() || player.mediaItemCount > 0) return
        player.setMediaItems(tracks.map(Track::toMediaItem), index.coerceIn(tracks.indices), positionMs)
        player.prepare()
        lastStartedPath = tracks.getOrNull(index)?.path
        publish()
    }

    override fun release() {
        stopTicking()
        controller?.release()
        controller = null
    }

    private fun startTicking() {
        stopTicking()
        ticker = scope.launch {
            while (true) {
                publishPosition()
                delay(TICK_MS)
            }
        }
    }

    private fun stopTicking() {
        ticker?.cancel()
        ticker = null
    }

    private fun publish() {
        val player = controller ?: return
        val queue = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).toTrack() }
        val index = player.currentMediaItemIndex.coerceAtLeast(0)
        val duration = player.duration.takeIf { it > 0 } ?: queue.getOrNull(index)?.durationMs ?: 0
        _state.value = PlaybackState(
            track = queue.getOrNull(index),
            queue = queue,
            index = index,
            playing = player.isPlaying,
            durationMs = duration,
            shuffle = player.shuffleModeEnabled,
            nextIndex = player.nextMediaItemIndex,
            previousIndex = player.previousMediaItemIndex,
        )
        _position.value = PlaybackPosition(player.currentPosition.coerceAtLeast(0), duration)
    }

    private fun publishPosition() {
        val player = controller ?: return
        val duration = player.duration.takeIf { it > 0 } ?: _position.value.durationMs
        _position.value = PlaybackPosition(player.currentPosition.coerceAtLeast(0), duration)
    }

    private fun remember() {
        val current = _state.value
        onQueueChanged(current.queue.map(Track::path), current.index, _position.value.positionMs)
    }

    private companion object { const val TICK_MS = 250L; const val RESTART_THRESHOLD_MS = 3_000L }
}
