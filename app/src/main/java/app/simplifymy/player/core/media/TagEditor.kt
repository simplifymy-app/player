package app.simplifymy.player.core.media

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Process
import android.provider.MediaStore
import app.simplifymy.player.core.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.audio.mp3.MP3File
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.TagOptionSingleton
import org.jaudiotagger.tag.id3.ID3v23Tag
import org.jaudiotagger.tag.reference.ID3V2Version
import org.jaudiotagger.tag.images.ArtworkFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.logging.Level
import java.util.logging.Logger
import kotlin.coroutines.resume

data class TrackTags(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumArtist: String = "",
    val genre: String = "",
    val year: String = "",
    val trackNumber: String = "",
    val discNumber: String = "",
    val composer: String = "",
    val comment: String = "",
)

sealed interface CoverEdit {
    data object Keep : CoverEdit
    data object Remove : CoverEdit
    class Replace(val jpeg: ByteArray) : CoverEdit
}

class TagEditor(private val context: Context) {

    init {
        TagOptionSingleton.getInstance().isAndroid = true
        TagOptionSingleton.getInstance().iD3V2Version = ID3V2Version.ID3_V23
        Logger.getLogger("org.jaudiotagger").level = Level.OFF
    }

    fun writeRequest(track: Track): IntentSender? {
        val uri = MediaStoreScanner.trackUri(track.id)
        val granted = context.checkUriPermission(
            uri, Process.myPid(), Process.myUid(), Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        ) == PackageManager.PERMISSION_GRANTED
        return if (granted) null else MediaStore.createWriteRequest(context.contentResolver, listOf(uri)).intentSender
    }

    suspend fun read(track: Track): Pair<TrackTags, ByteArray?> = withContext(Dispatchers.IO) {
        withCopy(track) { file ->
            val tag = AudioFileIO.read(file).tagOrCreateDefault
            val tags = TrackTags(
                title = tag.getFirst(FieldKey.TITLE),
                artist = tag.getFirst(FieldKey.ARTIST),
                album = tag.getFirst(FieldKey.ALBUM),
                albumArtist = tag.getFirst(FieldKey.ALBUM_ARTIST),
                genre = tag.getFirst(FieldKey.GENRE),
                year = tag.getFirst(FieldKey.YEAR),
                trackNumber = tag.getFirst(FieldKey.TRACK),
                discNumber = tag.getFirst(FieldKey.DISC_NO),
                composer = tag.getFirst(FieldKey.COMPOSER),
                comment = tag.getFirst(FieldKey.COMMENT),
            )
            tags to tag.firstArtwork?.binaryData
        }
    }

    suspend fun write(track: Track, tags: TrackTags, cover: CoverEdit) = withContext(Dispatchers.IO) {
        val uri = MediaStoreScanner.trackUri(track.id)
        withCopy(track) { file ->
            val audio = AudioFileIO.read(file)
            if (audio is MP3File && audio.hasID3v2Tag() && audio.iD3v2Tag !is ID3v23Tag) {
                audio.setID3v2Tag(ID3v23Tag(audio.iD3v2TagAsv24))
            }
            val tag = audio.tagOrCreateAndSetDefault
            listOf(
                FieldKey.TITLE to tags.title,
                FieldKey.ARTIST to tags.artist,
                FieldKey.ALBUM to tags.album,
                FieldKey.ALBUM_ARTIST to tags.albumArtist,
                FieldKey.GENRE to tags.genre,
                FieldKey.YEAR to tags.year,
                FieldKey.TRACK to tags.trackNumber,
                FieldKey.DISC_NO to tags.discNumber,
                FieldKey.COMPOSER to tags.composer,
                FieldKey.COMMENT to tags.comment,
            ).forEach { (key, value) ->
                if (value.isBlank()) tag.deleteField(key) else tag.setField(key, value.trim())
            }
            when (cover) {
                CoverEdit.Keep -> Unit
                CoverEdit.Remove -> tag.deleteArtworkField()
                is CoverEdit.Replace -> {
                    tag.deleteArtworkField()
                    tag.setField(
                        ArtworkFactory.getNew().apply {
                            binaryData = cover.jpeg
                            mimeType = "image/jpeg"
                            pictureType = FRONT_COVER
                        }
                    )
                }
            }
            audio.commit()
            context.contentResolver.openOutputStream(uri, "wt")!!.use { out ->
                file.inputStream().use { it.copyTo(out) }
            }
        }
        scan(track.path)
    }

    suspend fun readImage(uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }?.let(::toCoverJpeg)
    }

    private fun <T> withCopy(track: Track, block: (File) -> T): T {
        val extension = track.path.substringAfterLast('.', "mp3")
        val dir = File(context.cacheDir, "tags").apply { mkdirs() }
        val file = File(dir, "edit.$extension")
        try {
            context.contentResolver.openInputStream(MediaStoreScanner.trackUri(track.id))!!.use { input ->
                file.outputStream().use { input.copyTo(it) }
            }
            return block(file)
        } finally {
            dir.listFiles()?.forEach { it.delete() }
        }
    }

    private suspend fun scan(path: String) = suspendCancellableCoroutine { done ->
        MediaScannerConnection.scanFile(context, arrayOf(path), null) { _, _ -> done.resume(Unit) }
    }

    private companion object { const val FRONT_COVER = 3 }
}

private const val COVER_MAX_PX = 1200

fun toCoverJpeg(bytes: ByteArray): ByteArray? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= COVER_MAX_PX) sample *= 2
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
        ?: return null
    val scale = COVER_MAX_PX.toFloat() / maxOf(bitmap.width, bitmap.height)
    val sized = if (scale < 1f) {
        Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
    } else bitmap
    return ByteArrayOutputStream().use { out ->
        sized.compress(Bitmap.CompressFormat.JPEG, 90, out)
        out.toByteArray()
    }
}
