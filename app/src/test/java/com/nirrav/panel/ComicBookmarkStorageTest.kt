package com.nirrav.panel

import org.junit.Assert.assertEquals
import org.junit.Test

class ComicBookmarkStorageTest {

    @Test
    fun parseBookmarks_handlesEmptyNullAndValidIndices() {
        assertEquals(emptySet<Int>(), ComicBookmarkStorage.parseBookmarks(null))
        assertEquals(emptySet<Int>(), ComicBookmarkStorage.parseBookmarks(""))
        assertEquals(setOf(0, 4, 12), ComicBookmarkStorage.parseBookmarks("0,4,12"))
        assertEquals(setOf(1, 5), ComicBookmarkStorage.parseBookmarks("1,,bad,5,"))
    }

    @Test
    fun formatBookmarks_sortsIndicesAscending() {
        assertEquals("", ComicBookmarkStorage.formatBookmarks(emptySet()))
        assertEquals("0,3,15", ComicBookmarkStorage.formatBookmarks(setOf(15, 0, 3)))
    }
}
