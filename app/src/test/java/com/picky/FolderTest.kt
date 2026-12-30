package com.picky

import com.picky.domain.*
import com.picky.domain.Decision.*
import org.junit.Assert.*
import org.junit.Test

class FolderTest {
    private val source = Folder("phone", "Pictures/Work/")
    private val other = Folder("phone", "DCIM/Work/")
    private val folders = (1..4).map { Folder("phone", "Pictures/Trip$it/") }

    @Test fun newAlbumsAreSafeAndStayVisibleWhileEmpty() {
        val target = newAlbumFolder("phone", "  周末  ")!!
        assertEquals("Pictures/周末/", target.path)
        for (invalid in listOf("", "..", "../escape", "A/B", "QQ", "BILIbilI", ".hidden", "bad:name"))
            assertNull(newAlbumFolder("phone", invalid))
        val library = Album(emptyList(), setOf(target))
        assertTrue(target in library.destinations)
        assertTrue(library.folders.getValue(target).isEmpty())
    }

    @Test fun batchMustBeOnSameVolumeAndExcludeCurrentFolder() {
        val photos = listOf(Photo(1, "one", 202501, folder = source), Photo(2, "two", 202501, folder = other))
        assertTrue(photos.canFileIn(folders[0]))
        assertFalse(photos.canFileIn(source))
        assertFalse(photos.canFileIn(folders[0].copy(volume = "sd")))
        assertFalse(photos.canFileIn(folders[0].copy(path = "Pictures/QQ/")))
        assertFalse(emptyList<Photo>().canFileIn(other))
    }

    @Test fun appFoldersStayReadableButAreNotSuggested() {
        for (path in listOf("Pictures/QQ/", "Pictures/BiLiBiLi/", "DCIM/Screen_shots/",
            "Pictures/tencent/MobileQQ/photos/", "Pictures/Weixin/")) {
            val generated = Folder("phone", path)
            assertFalse(generated.suggested)
            assertTrue(source.accepts(generated))
        }
        assertTrue(Folder("phone", "Pictures/QQ旅行/").suggested)
        assertTrue(Folder("phone", "DCIM/Camera/").suggested)
    }

    @Test fun idsDisambiguateNamesAndRejectUnsafePaths() {
        assertNotEquals(source.id, other.id)
        assertTrue(other.accepts(source))
        assertFalse(other.accepts(other))
        assertFalse(other.accepts(source.copy(volume = "sdcard")))
        assertFalse(other.accepts(source.copy(path = "Pictures/../")))
        assertFalse(other.accepts(source.copy(path = "Android/data/")))
        assertFalse(other.accepts(null))
    }

    @Test fun centerAlwaysStarsAndEachDestinationHasAHitZone() {
        for (count in 0..4) {
            val targets = Targets(folders.take(count))
            assertNull(targets.nearest(.5f))
            assertEquals(folders.take(count), (0..100).mapNotNull { targets.nearest(it / 100f) }.distinct())
        }
        assertEquals(folders.first(), Targets(folders).nearest(-.2f))
        assertEquals(folders.last(), Targets(folders).nearest(1.2f))
    }

    @Test fun transferIsNotAStarAndUndoRestoresPriorQueue() {
        val photo = Photo(1, "file", 202612, 13, source)
        val round = Session()
        round.remaining.add(photo)
        round.mark(photo, REMOVE)
        val transfer = Transfer(source.path, other.path)
        round.apply(Step(photo, FAVORITE, round.previous(photo), transfer))
        assertNull(round.previous(photo))
        assertEquals(Transfer(other.path, source.path), transfer.reverse())
        round.rewind()
        assertEquals(REMOVE, round.previous(photo))
    }
}
