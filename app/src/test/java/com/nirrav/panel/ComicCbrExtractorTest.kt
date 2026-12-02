package com.nirrav.panel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComicCbrExtractorTest {

    @Test
    fun naturalSortKey_ordersNumericPageNamesCorrectly() {
        val unsorted = listOf(
            "chapter1/page10.jpg",
            "chapter1/page2.jpg",
            "chapter1/page100.png",
            "chapter1/page1.jpg",
            "chapter1/page20.webp"
        )

        val sorted = unsorted.sortedBy { ComicCbrExtractor.naturalSortKey(it) }

        assertEquals(
            listOf(
                "chapter1/page1.jpg",
                "chapter1/page2.jpg",
                "chapter1/page10.jpg",
                "chapter1/page20.webp",
                "chapter1/page100.png"
            ),
            sorted
        )
    }

    @Test
    fun isSupportedImageName_acceptsOnlyComicImageFormats() {
        assertTrue(ComicCbrExtractor.isSupportedImageName("page01.jpg"))
        assertTrue(ComicCbrExtractor.isSupportedImageName("page02.JPEG"))
        assertTrue(ComicCbrExtractor.isSupportedImageName("page03.png"))
        assertTrue(ComicCbrExtractor.isSupportedImageName("page04.webp"))
        assertTrue(ComicCbrExtractor.isSupportedImageName("page05.GIF"))

        assertFalse(ComicCbrExtractor.isSupportedImageName("ComicInfo.xml"))
        assertFalse(ComicCbrExtractor.isSupportedImageName("readme.txt"))
        assertFalse(ComicCbrExtractor.isSupportedImageName("no_extension"))
    }
}
