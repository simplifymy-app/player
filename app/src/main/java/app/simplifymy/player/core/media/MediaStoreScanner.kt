package app.simplifymy.player.core.media

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import app.simplifymy.player.core.db.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads every audio file the platform will admit to. The only place MediaStore is queried. */
class MediaStoreScanner(private val context: Context) {

    suspend fun scan(): List<TrackEntity> = withContext(Dispatchers.IO) {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DISPLAY_NAME,
        )
        val tracks = mutableListOf<TrackEntity>()
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 0",
            null,
            null,
        )?.use { cursor ->
            val id = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val data = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val title = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artist = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val album = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumId = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val duration = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val track = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val year = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val size = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val added = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val name = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)

            while (cursor.moveToNext()) {
                // TRACK packs the disc into the thousands: 1002 is disc 1, track 2.
                val raw = cursor.getInt(track)
                tracks += TrackEntity(
                    id = cursor.getLong(id),
                    path = cursor.getString(data) ?: continue,
                    title = cursor.getString(title)?.takeIf { it.isNotBlank() }
                        ?: cursor.getString(name).orEmpty(),
                    artist = cursor.getString(artist).orEmpty().unknownToBlank(),
                    album = cursor.getString(album).orEmpty().unknownToBlank(),
                    albumId = cursor.getLong(albumId),
                    durationMs = cursor.getLong(duration),
                    trackNumber = if (raw > 1000) raw % 1000 else raw,
                    discNumber = if (raw > 1000) raw / 1000 else 1,
                    year = cursor.getInt(year),
                    size = cursor.getLong(size),
                    dateAdded = cursor.getLong(added),
                )
            }
        }
        tracks
    }

    /** Music added or removed while the app is open shows up without asking for a rescan. */
    fun changes(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { trySend(Unit) }
        }
        context.contentResolver.registerContentObserver(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer,
        )
        awaitClose { context.contentResolver.unregisterContentObserver(observer) }
    }

    companion object {
        fun trackUri(id: Long): Uri =
            ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)

        fun albumArtUri(albumId: Long): Uri =
            ContentUris.withAppendedId(MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI, albumId)
    }
}

/** MediaStore writes a literal "<unknown>" rather than leaving the column null. */
private fun String.unknownToBlank(): String = if (this == "<unknown>") "" else this
