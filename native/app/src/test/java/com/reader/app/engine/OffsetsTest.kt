package com.reader.app.engine

import com.reader.app.engine.model.Paragraph
import org.junit.Assert.assertEquals
import org.junit.Test

class OffsetsTest {

    private fun paras(vararg starts: Int): List<Paragraph> =
        starts.map { Paragraph(text = "x", startOffset = it, endOffset = it + 1) }

    @Test
    fun emptyListReturnsZero() {
        assertEquals(0, paragraphIndexForOffset(emptyList(), 42))
    }

    @Test
    fun offsetBeforeFirstReturnsZero() {
        assertEquals(0, paragraphIndexForOffset(paras(0, 10, 20), -5))
    }

    @Test
    fun exactStartMatchesThatParagraph() {
        val p = paras(0, 10, 20)
        assertEquals(0, paragraphIndexForOffset(p, 0))
        assertEquals(1, paragraphIndexForOffset(p, 10))
        assertEquals(2, paragraphIndexForOffset(p, 20))
    }

    @Test
    fun offsetInsideRangeMapsToContainingParagraph() {
        val p = paras(0, 10, 20)
        assertEquals(0, paragraphIndexForOffset(p, 5))
        assertEquals(1, paragraphIndexForOffset(p, 15))
        assertEquals(2, paragraphIndexForOffset(p, 999))
    }

    @Test
    fun roundTripsWithTextParserOffsets() {
        val chapter = TextParser.parse("AAA\n\nBBBB\n\nCC")
        val p = chapter.blocks.filterIsInstance<Paragraph>()
        // An offset saved from the 2nd paragraph must restore to index 1.
        assertEquals(1, paragraphIndexForOffset(p, p[1].startOffset))
        // Mid-range of the 3rd paragraph restores to index 2.
        assertEquals(2, paragraphIndexForOffset(p, p[2].startOffset))
    }
}
