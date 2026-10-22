package app.simplifymy.player

import app.simplifymy.player.core.data.LyricsReader
import app.simplifymy.player.core.data.activeIndexAt
import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsReaderTest {

    private val reader = LyricsReader()

    @Test
    fun `parses timestamps into milliseconds`() {
        val lines = reader.parse("[00:12.50]First line\n[01:05.00]Second line")
        assertEquals(2, lines.size)
        assertEquals(12_500L, lines[0].offsetMs)
        assertEquals("First line", lines[0].text)
        assertEquals(65_000L, lines[1].offsetMs)
    }

    @Test
    fun `a line repeated at several stamps becomes several lines`() {
        val lines = reader.parse("[00:10.00][00:20.00]Chorus")
        assertEquals(listOf(10_000L, 20_000L), lines.map { it.offsetMs })
    }

    @Test
    fun `metadata headers and blank lines are dropped`() {
        val lines = reader.parse("[ar:Someone]\n[00:01.00]Only this\n[00:02.00]")
        assertEquals(1, lines.size)
        assertEquals("Only this", lines[0].text)
    }

    @Test
    fun `two-digit fractions are read as hundredths`() {
        assertEquals(1_250L, reader.parse("[00:01.25]x").single().offsetMs)
    }

    @Test
    fun `the active line is the last one already passed`() {
        val lines = reader.parse("[00:00.00]a\n[00:10.00]b\n[00:20.00]c")
        assertEquals(0, lines.activeIndexAt(0))
        assertEquals(1, lines.activeIndexAt(15_000))
        assertEquals(2, lines.activeIndexAt(999_000))
    }

    @Test
    fun `nothing is active before the first stamp`() {
        assertEquals(-1, reader.parse("[00:05.00]a").activeIndexAt(1_000))
    }
}
