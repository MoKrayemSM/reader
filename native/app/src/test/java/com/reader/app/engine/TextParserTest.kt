package com.reader.app.engine

import com.reader.app.engine.model.Paragraph
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextParserTest {

    @Test
    fun splitsParagraphsOnBlankLines() {
        val chapter = TextParser.parse("First para.\n\nSecond para.")
        val paras = chapter.blocks.filterIsInstance<Paragraph>()
        assertEquals(2, paras.size)
        assertEquals("First para.", paras[0].text)
        assertEquals("Second para.", paras[1].text)
    }

    @Test
    fun joinsSoftWrappedLinesWithinAParagraph() {
        val chapter = TextParser.parse("Line one\nline two\n\nNext.")
        val paras = chapter.blocks.filterIsInstance<Paragraph>()
        assertEquals("Line one line two", paras[0].text)
        assertEquals("Next.", paras[1].text)
    }

    @Test
    fun offsetsAreContiguousAndMonotonic() {
        val chapter = TextParser.parse("AAA\n\nBBBB\n\nCC")
        val paras = chapter.blocks.filterIsInstance<Paragraph>()
        // "AAA" -> [0,3), "BBBB" -> [4,8), "CC" -> [9,11)
        assertEquals(0, paras[0].startOffset)
        assertEquals(3, paras[0].endOffset)
        assertEquals(4, paras[1].startOffset)
        assertEquals(8, paras[1].endOffset)
        assertEquals(9, paras[2].startOffset)
        assertEquals(11, paras[2].endOffset)
        assertEquals(11, chapter.charCount)
        // strictly increasing starts
        for (i in 1 until paras.size) {
            assertTrue(paras[i].startOffset > paras[i - 1].startOffset)
        }
    }

    @Test
    fun normalizesCrlfAndCollapsesSpaces() {
        val chapter = TextParser.parse("A  spaced\r\nline\r\n\r\nTail")
        val paras = chapter.blocks.filterIsInstance<Paragraph>()
        assertEquals("A spaced line", paras[0].text)
        assertEquals("Tail", paras[1].text)
    }

    @Test
    fun emptyInputYieldsNoParagraphs() {
        val chapter = TextParser.parse("   \n\n   ")
        assertEquals(0, chapter.blocks.size)
        assertEquals(0, chapter.charCount)
    }

    @Test
    fun leadingAndTrailingBlankLinesIgnored() {
        val chapter = TextParser.parse("\n\n\nOnly one.\n\n\n")
        val paras = chapter.blocks.filterIsInstance<Paragraph>()
        assertEquals(1, paras.size)
        assertEquals("Only one.", paras[0].text)
        assertEquals(0, paras[0].startOffset)
    }
}
