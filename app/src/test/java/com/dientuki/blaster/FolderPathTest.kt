// Defends against a folder wrongly accepted or refused: an overlap let in would list its songs twice,
// and a valid folder refused would leave them out, in both cases with no error anywhere.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderPathTest {
    private val perceptor = FolderPath.of("primary:Music/Perceptor")

    @Test
    fun readsVolumeAndPathFromDocumentId() {
        assertEquals(FolderPath("1234-ABCD", "Music/Perceptor"), FolderPath.of("1234-ABCD:Music/Perceptor"))
    }

    @Test
    fun sameFolderOverlaps() {
        assertTrue(perceptor.overlaps(FolderPath.of("primary:Music/Perceptor")))
    }

    @Test
    fun parentOverlaps() {
        assertTrue(FolderPath.of("primary:Music").overlaps(perceptor))
    }

    @Test
    fun childOverlaps() {
        assertTrue(FolderPath.of("primary:Music/Perceptor/Live").overlaps(perceptor))
    }

    @Test
    fun siblingDoesNotOverlap() {
        assertFalse(FolderPath.of("primary:Music/Downloads").overlaps(perceptor))
    }

    @Test
    fun nameStartingAlikeDoesNotOverlap() {
        assertFalse(FolderPath.of("primary:Music").overlaps(FolderPath.of("primary:Music 2")))
    }

    @Test
    fun samePathOnAnotherStorageDoesNotOverlap() {
        assertFalse(FolderPath.of("1234-ABCD:Music/Perceptor").overlaps(perceptor))
    }

    @Test
    fun wholeDriveOverlapsItsFoldersOnly() {
        val drive = FolderPath.of("1234-ABCD:")

        assertEquals("", drive.path)
        assertTrue(drive.overlaps(FolderPath.of("1234-ABCD:Music")))
        assertFalse(drive.overlaps(perceptor))
    }
}
