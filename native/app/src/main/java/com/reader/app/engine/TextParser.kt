package com.reader.app.engine

import com.reader.app.engine.model.Chapter
import com.reader.app.engine.model.Paragraph

/**
 * Parses a plain-text book into a single chapter of paragraph blocks.
 *
 * Rules:
 *  - Paragraphs are separated by a blank line (one or more).
 *  - Soft-wrapped lines inside a paragraph are joined with a single space.
 *  - Character offsets are assigned over the *normalized* paragraph text so that
 *    positions and (later) search share one coordinate space. Each paragraph is
 *    followed by a single separator character in that space, so offsets are
 *    deterministic and stable across app restarts for the same input.
 */
object TextParser {

    private val PARAGRAPH_BREAK = Regex("\n[ \t]*\n")
    private val INNER_WHITESPACE = Regex("[ \t]*\n[ \t]*")
    private val COLLAPSE_SPACES = Regex(" +")

    fun parse(raw: String): Chapter {
        val normalized = raw.replace("\r\n", "\n").replace('\r', '\n')
        val paragraphs = mutableListOf<Paragraph>()
        var offset = 0

        for (chunk in normalized.split(PARAGRAPH_BREAK)) {
            val text = chunk.trim()
                .replace(INNER_WHITESPACE, " ")
                .replace(COLLAPSE_SPACES, " ")
            if (text.isEmpty()) continue

            val start = offset
            val end = start + text.length
            paragraphs.add(Paragraph(text = text, startOffset = start, endOffset = end))
            offset = end + 1 // +1 for the inter-paragraph separator in offset space
        }

        val charCount = paragraphs.lastOrNull()?.endOffset ?: 0
        return Chapter(index = 0, blocks = paragraphs, charCount = charCount)
    }
}
