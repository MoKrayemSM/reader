package com.reader.app.engine.pagination

import com.reader.app.engine.TextParser
import com.reader.app.engine.model.Paragraph
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageSlicingTest {

    // "AAAAA" @0..5, sep@5, "BBBBB" @6..11, sep@11, "CCCCC" @12..17
    private val paragraphs = listOf(
        Paragraph(text = "AAAAA", startOffset = 0, endOffset = 5),
        Paragraph(text = "BBBBB", startOffset = 6, endOffset = 11),
        Paragraph(text = "CCCCC", startOffset = 12, endOffset = 17),
    )

    @Test
    fun sliceReturnsWholeParagraphsInRange() {
        val slices = sliceParagraphs(paragraphs, Page(0, 0, 11))
        assertEquals(2, slices.size)
        assertEquals("AAAAA", slices[0].text)
        assertEquals("BBBBB", slices[1].text)
        assertTrue(slices.all { it.startsParagraph && it.endsParagraph })
    }

    @Test
    fun sliceCutsAParagraphSpanningAPageBoundary() {
        // Page ends mid-"BBBBB" at global offset 9 (local index 3).
        val firstHalf = sliceParagraphs(paragraphs, Page(0, 6, 9))
        assertEquals(1, firstHalf.size)
        assertEquals("BBB", firstHalf[0].text)
        assertTrue(firstHalf[0].startsParagraph)
        assertFalse(firstHalf[0].endsParagraph)

        val secondHalf = sliceParagraphs(paragraphs, Page(0, 9, 17))
        assertEquals("BB", secondHalf[0].text)
        assertFalse(secondHalf[0].startsParagraph)
        assertTrue(secondHalf[0].endsParagraph)
        assertEquals(9, secondHalf[0].startOffset)
    }

    @Test
    fun sliceSkipsParagraphsOutsideRange() {
        val slices = sliceParagraphs(paragraphs, Page(0, 12, 17))
        assertEquals(1, slices.size)
        assertEquals("CCCCC", slices[0].text)
    }

    @Test
    fun sliceIgnoresTheSeparatorGapBetweenParagraphs() {
        // A page whose range is only the separator [5,6) has no visible text.
        val slices = sliceParagraphs(paragraphs, Page(0, 5, 6))
        assertTrue(slices.isEmpty())
    }

    @Test
    fun sliceRoundTripsWithTextParserOffsets() {
        val chapter = TextParser.parse("AAA\n\nBBBB\n\nCC")
        val paras = chapter.blocks.filterIsInstance<Paragraph>()
        // A page covering the whole chapter reproduces every paragraph's text.
        val slices = sliceParagraphs(paras, Page(0, 0, chapter.charCount))
        assertEquals(paras.map { it.text }, slices.map { it.text })
    }
}
