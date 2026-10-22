package app.simplifymy.player.playback

import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import app.simplifymy.player.core.media.MediaStoreScanner
import app.simplifymy.player.core.media.albumArtwork
import app.simplifymy.player.core.model.Track
import kotlinx.coroutines.flow.StateFlow

/** Everything that changes only when the queue or the track does. */
data class PlaybackState(
    val track: Track? = null,
    val queue: List<Track> = emptyList(),
    val index: Int = 0,
    val playing: Boolean = false,
    val durationMs: Long = 0,
    val shuffle: Boolean = false,
) {
    val loaded: Boolean get() = track != null
}

/**
 * The playhead, kept apart from [PlaybackState] on purpose: it ticks several times a second, and
 * folding it into the shared state recomposed every list on screen.
 */
data class PlaybackPosition(val positionMs: Long = 0, val durationMs: Long = 0) {
    val progress: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

/** One interface, so screens never learn which engine is behind it. */
interface PlayerController {
    val state: StateFlow<PlaybackState>
    val position: StateFlow<PlaybackPosition>

    fun play(tracks: List<Track>, startIndex: Int = 0)
    fun toggle()
    fun pause()
    fun next()
    fun previous()
    fun seekTo(positionMs: Long)
    fun jumpTo(index: Int)

    fun playNext(tracks: List<Track>)
    fun addToQueue(tracks: List<Track>)
    fun removeFromQueue(index: Int)
    fun moveInQueue(from: Int, to: Int)

    fun setShuffle(shuffle: Boolean)
    fun release()
}

private const val KEY_ID = "id"
private const val KEY_ALBUM_ID = "albumId"
private const val KEY_DURATION = "durationMs"
private const val KEY_TRACK_NUMBER = "trackNumber"
private const val KEY_DISC_NUMBER = "discNumber"
private const val KEY_YEAR = "year"
private const val KEY_SIZE = "size"
private const val KEY_DATE_ADDED = "dateAdded"
private const val KEY_FAVORITE = "favorite"

/**
 * The queue lives in the player's own timeline, so a track round-trips through its MediaItem
 * rather than being mirrored in a second list.
 */
fun Track.toMediaItem(): MediaItem {
    val extras = Bundle().apply {
        putLong(KEY_ID, id)
        putLong(KEY_ALBUM_ID, albumId)
        putLong(KEY_DURATION, durationMs)
        putInt(KEY_TRACK_NUMBER, trackNumber)
        putInt(KEY_DISC_NUMBER, discNumber)
        putInt(KEY_YEAR, year)
        putLong(KEY_SIZE, size)
        putLong(KEY_DATE_ADDED, dateAdded)
        putBoolean(KEY_FAVORITE, favorite)
    }
    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .setTrackNumber(trackNumber)
        .setArtworkUri(albumArtwork(albumId)?.uri)
        .setIsBrowsable(false)
        .setIsPlayable(true)
        .setExtras(extras)
        .build()
    return MediaItem.Builder()
        .setMediaId(path)
        .setUri(MediaStoreScanner.trackUri(id))
        .setMediaMetadata(metadata)
        .build()
}

fun MediaItem.toTrack(): Track {
    val extras = mediaMetadata.extras
    return Track(
        id = extras?.getLong(KEY_ID) ?: 0,
        path = mediaId,
        title = mediaMetadata.title?.toString().orEmpty(),
        artist = mediaMetadata.artist?.toString().orEmpty(),
        album = mediaMetadata.albumTitle?.toString().orEmpty(),
        albumId = extras?.getLong(KEY_ALBUM_ID) ?: 0,
        durationMs = extras?.getLong(KEY_DURATION) ?: 0,
        trackNumber = extras?.getInt(KEY_TRACK_NUMBER) ?: 0,
        discNumber = extras?.getInt(KEY_DISC_NUMBER) ?: 1,
        year = extras?.getInt(KEY_YEAR) ?: 0,
        size = extras?.getLong(KEY_SIZE) ?: 0,
        dateAdded = extras?.getLong(KEY_DATE_ADDED) ?: 0,
        favorite = extras?.getBoolean(KEY_FAVORITE) ?: false,
    )
}
