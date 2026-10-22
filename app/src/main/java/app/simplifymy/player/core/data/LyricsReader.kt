package app.simplifymy.player.core.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class LyricLine(val offsetMs: Long, val text: String)

/** An .lrc file beside the audio file. Nothing is fetched — the app has no network permission. */
class LyricsReader {

    suspend fun read(audioPath: String): List<LyricLine> = withContext(Dispatchers.IO) {
        val file = File(audioPath).let { File(it.parentFile, it.nameWithoutExtension + ".lrc") }
        if (!file.isFile) return@withContext emptyList()
        runCatching { parse(file.readText()) }.getOrDefault(emptyList())
    }

    fun parse(content: String): List<LyricLine> = content.lineSequence()
        .flatMap { line ->
            val text = line.substringAfterLast(']').trim()
            STAMP.findAll(line).map { match ->
                val (minutes, seconds, fraction) = match.destructured
                val millis = fraction.padEnd(3, '0').take(3).toLong()
                LyricLine(minutes.toLong() * 60_000 + seconds.toLong() * 1_000 + millis, text)
            }
        }
        .filter { it.text.isNotEmpty() }
        .sortedBy { it.offsetMs }
        .toList()

    private companion object {
        val STAMP = Regex("""\[(\d{1,2}):(\d{2})[.:](\d{1,3})]""")
    }
}

/** The line that should be lit at [positionMs], or -1 before the first one. */
fun List<LyricLine>.activeIndexAt(positionMs: Long): Int =
    indexOfLast { it.offsetMs <= positionMs }
