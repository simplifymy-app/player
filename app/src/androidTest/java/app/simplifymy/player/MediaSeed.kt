package app.simplifymy.player

import android.content.ContentValues
import android.content.Context
import android.provider.MediaStore
import java.io.ByteArrayOutputStream

/**
 * Seeds throwaway audio into MediaStore so the suite never depends on what is on the device.
 * The frames are MPEG-1 Layer III with zero main data, which decodes to silence.
 */
object MediaSeed {
    const val FOLDER = "SimplifyE2E"
    const val ARTIST = "Simplify Tester"
    const val ALBUM = "Scratch Album"

    private const val RELATIVE_PATH = "Music/$FOLDER"
    private val FRAME = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0xC4.toByte()) +
        ByteArray(413)
    private const val FRAME_MS = 1152.0 / 44100.0 * 1000.0

    fun insert(context: Context, titles: List<String>) {
        titles.forEachIndexed { index, title ->
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, "e2e_$index.mp3")
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/mpeg")
                put(MediaStore.Audio.Media.RELATIVE_PATH, RELATIVE_PATH)
                put(MediaStore.Audio.Media.IS_MUSIC, 1)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return@forEachIndexed
            resolver.openOutputStream(uri)?.use { it.write(mp3(title, index + 1, 4 + index)) }
            resolver.update(uri, ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }, null, null)
        }
    }

    fun clear(context: Context) {
        context.contentResolver.delete(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            "${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ?",
            arrayOf("%$FOLDER%"),
        )
    }

    private fun mp3(title: String, track: Int, seconds: Int): ByteArray {
        val frames = (seconds * 1000 / FRAME_MS).toInt()
        val out = ByteArrayOutputStream()
        out.write(id3(title, track))
        repeat(frames) { out.write(FRAME) }
        return out.toByteArray()
    }

    private fun id3(title: String, track: Int): ByteArray {
        val body = ByteArrayOutputStream()
        listOf("TIT2" to title, "TPE1" to ARTIST, "TALB" to ALBUM, "TRCK" to track.toString())
            .forEach { (id, text) ->
                val payload = byteArrayOf(0) + text.toByteArray(Charsets.ISO_8859_1)
                body.write(id.toByteArray(Charsets.ISO_8859_1))
                body.write(intBytes(payload.size))
                body.write(byteArrayOf(0, 0))
                body.write(payload)
            }
        val frames = body.toByteArray()
        val size = frames.size
        val syncsafe = byteArrayOf(
            ((size shr 21) and 0x7F).toByte(), ((size shr 14) and 0x7F).toByte(),
            ((size shr 7) and 0x7F).toByte(), (size and 0x7F).toByte(),
        )
        return "ID3".toByteArray(Charsets.ISO_8859_1) + byteArrayOf(3, 0, 0) + syncsafe + frames
    }

    private fun intBytes(value: Int) = byteArrayOf(
        (value shr 24).toByte(), (value shr 16).toByte(), (value shr 8).toByte(), value.toByte(),
    )
}
