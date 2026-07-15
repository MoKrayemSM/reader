package com.reader.app.model

/**
 * Where the reader left off, addressed by character offset within a chapter
 * (PLAN §4). Page numbers are never persisted — offsets survive re-pagination.
 */
data class ReadingPosition(
    val bookId: String,
    val chapterIndex: Int,
    val charOffset: Int,
    val progress: Float,
    val updatedAt: Long,
)
