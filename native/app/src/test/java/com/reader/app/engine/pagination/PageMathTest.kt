package com.reader.app.engine.pagination

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PageMathTest {

    private fun line(start: Int, end: Int, height: Float = 10f) =
        MeasuredLine(startOffset = start, endOffset = end, heightPx = height)

    // ---- cutPages ---------------------------------------------------------

    @Test
    fun emptyLinesYieldOneFullChapterPage() {
        val pages = cutPages(emptyList(), chapterIndex = 3, contentHeightPx = 100f, charCount = 42)
        assertEquals(listOf(Page(3, 0, 42)), pages)
    }

    @Test
    fun packsLinesUpToViewportHeight() {
        // 6 lines of height 10; viewport 25 → 2 lines per page → 3 pages.
        val lines = listOf(
            line(0, 5), line(5, 10), line(10, 15),
            line(15, 20), line(20, 25), line(25, 30),
        )
        val pages = cutPages(lines, chapterIndex = 0, contentHeightPx = 25f, charCount = 30)
        assertEquals(3, pages.size)
        assertEquals(Page(0, 0, 10), pages[0])
        assertEquals(Page(0, 10, 20), pages[1])
        assertEquals(Page(0, 20, 30), pages[2])
    }

    @Test
    fun pagesTileTheChapterContiguously() {
        val lines = listOf(line(0, 5), line(5, 10), line(11, 16), line(16, 21))
        val pages = cutPages(lines, chapterIndex = 0, contentHeightPx = 20f, charCount = 21)
        // Contiguous: each page ends exactly where the next begins.
        for (i in 0 until pages.lastIndex) {
            assertEquals(pages[i].endOffset, pages[i + 1].startOffset)
        }
        assertEquals(0, pages.first().startOffset)
        assertEquals(21, pages.last().endOffset)
    }

    @Test
    fun oversizeLineStillGetsItsOwnPage() {
        // A single line taller than the viewport must not loop forever.
        val lines = listOf(line(0, 5, height = 50f), line(5, 10, height = 50f))
        val pages = cutPages(lines, chapterIndex = 0, contentHeightPx = 20f, charCount = 10)
        assertEquals(2, pages.size)
        assertEquals(Page(0, 0, 5), pages[0])
        assertEquals(Page(0, 5, 10), pages[1])
    }

    @Test
    fun singlePageWhenEverythingFits() {
        val lines = listOf(line(0, 5), line(5, 10))
        val pages = cutPages(lines, chapterIndex = 0, contentHeightPx = 1000f, charCount = 10)
        assertEquals(listOf(Page(0, 0, 10)), pages)
    }

    // ---- pageIndexForOffset ----------------------------------------------

    @Test
    fun pageIndexEmptyReturnsZero() {
        assertEquals(0, pageIndexForOffset(emptyList(), 5))
    }

    @Test
    fun pageIndexBeforeFirstReturnsZero() {
        val pages = listOf(Page(0, 0, 10), Page(0, 10, 20))
        assertEquals(0, pageIndexForOffset(pages, -3))
    }

    @Test
    fun pageIndexMapsOffsetToContainingPage() {
        val pages = listOf(Page(0, 0, 10), Page(0, 10, 20), Page(0, 20, 30))
        assertEquals(0, pageIndexForOffset(pages, 0))
        assertEquals(0, pageIndexForOffset(pages, 9))
        assertEquals(1, pageIndexForOffset(pages, 10))
        assertEquals(1, pageIndexForOffset(pages, 15))
        assertEquals(2, pageIndexForOffset(pages, 20))
        assertEquals(2, pageIndexForOffset(pages, 999))
    }

    @Test
    fun offsetSurvivesRepaginationToDifferentPageCount() {
        // Same chapter, coarse vs fine pagination; an offset maps to the page
        // that contains it in either layout (PLAN §4: restore by offset).
        val coarse = listOf(Page(0, 0, 20), Page(0, 20, 40))
        val fine = listOf(Page(0, 0, 10), Page(0, 10, 20), Page(0, 20, 30), Page(0, 30, 40))
        val offset = 25
        assertEquals(1, pageIndexForOffset(coarse, offset))
        assertEquals(2, pageIndexForOffset(fine, offset))
        assertTrue(coarse[1].startOffset <= offset && offset < coarse[1].endOffset)
        assertTrue(fine[2].startOffset <= offset && offset < fine[2].endOffset)
    }

    // ---- progressForOffset -----------------------------------------------

    @Test
    fun progressIsZeroForEmptyChapter() {
        assertEquals(0f, progressForOffset(10, 0), 0f)
    }

    @Test
    fun progressIsClampedFraction() {
        assertEquals(0f, progressForOffset(0, 100), 1e-6f)
        assertEquals(0.5f, progressForOffset(50, 100), 1e-6f)
        assertEquals(1f, progressForOffset(100, 100), 1e-6f)
        assertEquals(1f, progressForOffset(150, 100), 1e-6f)
    }
}
