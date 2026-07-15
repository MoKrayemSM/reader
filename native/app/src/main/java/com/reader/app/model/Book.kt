package com.reader.app.model

enum class BookFormat { TEXT, EPUB, PDF }

enum class BookSource { BUNDLED, IMPORTED }

/** Library-level book metadata. Content itself lives on disk, not in this object. */
data class Book(
    val id: String,
    val title: String,
    val author: String,
    val format: BookFormat,
    val source: BookSource,
    val wordCount: Int,
    val createdAt: Long,
)
