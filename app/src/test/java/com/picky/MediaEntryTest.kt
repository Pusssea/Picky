package com.picky

import com.picky.domain.*
import org.junit.Assert.*
import org.junit.Test

class MediaEntryTest {
    private val folder = Folder("primary", "DCIM/Camera/")
    private val photo = Photo(42, "content://media/primary/images/media/42", 202610, 9, folder)
    private val current = MediaEntry(photo.key, folder, "img.jpg", false)

    @Test fun onlyReviewedMatchingTrashedRowsAreConfirmed() {
        val yes = current.copy(trashed = true)
        val other = yes.copy(key = "unreviewed")
        assertEquals(listOf(photo.key), confirmedInTrash(listOf(photo.key, "missing", photo.key, "kept"),
            listOf(yes, other, current.copy(key = "kept"))))
        assertTrue(confirmedInTrash(listOf(photo.key), emptyList()).isEmpty())
    }

    @Test fun reusedIdOrDifferentVolumeDoesNotMatch() {
        for (stale in listOf(photo.copy(generation = 10), photo.copy(uri = "content://media/card/images/media/42"))) {
            assertFalse(stale.canRequestTrash(current))
            assertTrue(confirmedInTrash(listOf(stale.key), listOf(current.copy(trashed = true))).isEmpty())
        }
    }

    @Test fun preflightRequiresCurrentVisibleSource() {
        assertTrue(photo.canRequestTrash(current))
        assertFalse(photo.canRequestTrash(null))
        assertFalse(photo.canRequestTrash(current.copy(trashed = true)))
        assertFalse(photo.canRequestTrash(current.copy(folder = folder.copy(path = "Pictures/Other/"))))
        assertFalse(photo.copy(folder = null).canRequestTrash(current.copy(folder = null)))
    }

    @Test fun readOnlyShareDoesNotAllowMovesOrTrash() {
        for (path in listOf("Pictures/oh_pictures/", "PICTURES/OH_PICTURES/DCIM/Camera/")) {
            val share = folder.copy(path = path)
            val item = photo.copy(folder = share)
            assertFalse(folder.accepts(share))
            assertFalse(share.accepts(folder))
            assertTrue(Session().eligible(item))
            assertTrue(Album(listOf(item)).destinations.isEmpty())
            assertFalse(item.canRequestTrash(current.copy(folder = share)))
            assertTrue(confirmedInTrash(listOf(item.key), listOf(current.copy(folder = share, trashed = true))).isEmpty())
        }
        assertNull(newAlbumFolder("primary", "oh_pictures"))
        assertTrue(folder.copy(path = "Pictures/oh_pictures2/").movable)
        assertTrue(folder.copy(path = "DCIM/oh_pictures/").movable)
    }
}
