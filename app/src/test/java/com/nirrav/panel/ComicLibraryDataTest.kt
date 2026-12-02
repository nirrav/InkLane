package com.nirrav.panel

import com.nirrav.panel.data.ComicFavoritesStorage
import com.nirrav.panel.data.ComicReadingHistoryStorage
import com.nirrav.panel.data.stripCbrExtension
import org.junit.Assert.assertEquals
import org.junit.Test

class ComicLibraryDataTest {

    @Test
    fun toggleFavoriteSet_addsAndRemovesComicUris() {
        val uriA = "content://comics/a.cbr"
        val uriB = "content://comics/b.cbr"

        val addedA = ComicFavoritesStorage.toggleFavoriteSet(emptySet(), uriA)
        assertEquals(setOf(uriA), addedA)

        val addedB = ComicFavoritesStorage.toggleFavoriteSet(addedA, uriB)
        assertEquals(setOf(uriA, uriB), addedB)

        val removedA = ComicFavoritesStorage.toggleFavoriteSet(addedB, uriA)
        assertEquals(setOf(uriB), removedA)
    }

    @Test
    fun calculateProgressPercent_computesClampedOneBasedPercentage() {
        assertEquals(0, ComicReadingHistoryStorage.calculateProgressPercent(0, 0))
        assertEquals(5, ComicReadingHistoryStorage.calculateProgressPercent(0, 20))
        assertEquals(50, ComicReadingHistoryStorage.calculateProgressPercent(9, 20))
        assertEquals(100, ComicReadingHistoryStorage.calculateProgressPercent(19, 20))
        assertEquals(100, ComicReadingHistoryStorage.calculateProgressPercent(25, 20))
    }

    @Test
    fun stripCbrExtension_removesOnlyCbrSuffixCaseInsensitively() {
        assertEquals("Batman Year One", stripCbrExtension("Batman Year One.cbr"))
        assertEquals("Saga Vol 1", stripCbrExtension("Saga Vol 1.CBR"))
        assertEquals("Watchmen.cbz", stripCbrExtension("Watchmen.cbz"))
    }
}
