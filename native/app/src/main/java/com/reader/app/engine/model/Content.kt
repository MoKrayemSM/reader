package com.reader.app.engine.model

/**
 * The engine's content model. Every block carries its character-offset range
 * within the chapter — the universal address for reading position, highlights,
 * and search (PLAN §4). M1 produces only [Paragraph] from txt; EPUB (M3) adds
 * Heading/Image/Divider blocks.
 */
sealed interface Block {
    val startOffset: Int
    val endOffset: Int
}

data class Paragraph(
    val text: String,
    override val startOffset: Int,
    override val endOffset: Int,
) : Block

data class Chapter(
    val index: Int,
    val blocks: List<Block>,
    /** Total addressable characters in the chapter (exclusive upper bound). */
    val charCount: Int,
)
