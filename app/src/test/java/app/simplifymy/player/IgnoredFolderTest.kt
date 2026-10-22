package app.simplifymy.player

import app.simplifymy.player.core.model.isInsideFolder
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IgnoredFolderTest {

    private val folder = "/storage/emulated/0/Music"

    @Test
    fun `a file directly in the folder is inside it`() {
        assertTrue("$folder/song.mp3".isInsideFolder(folder))
    }

    @Test
    fun `a file in a subfolder is inside it`() {
        assertTrue("$folder/Live/1995/song.mp3".isInsideFolder(folder))
    }

    @Test
    fun `the folder itself counts as inside`() {
        assertTrue(folder.isInsideFolder(folder))
    }

    /** The separator is what stops "/Music" from also hiding "/Music Videos". */
    @Test
    fun `a sibling whose name merely starts the same is outside`() {
        assertFalse("/storage/emulated/0/Music Videos/clip.mp3".isInsideFolder(folder))
        assertFalse("/storage/emulated/0/Musical/song.mp3".isInsideFolder(folder))
    }

    @Test
    fun `an unrelated folder is outside`() {
        assertFalse("/storage/emulated/0/Downloads/song.mp3".isInsideFolder(folder))
    }
}
