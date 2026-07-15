package com.reader.app.engine.pagination

/**
 * A single cut page: a contiguous character range `[startOffset, endOffset)`
 * within a chapter (PLAN §4). Reading position restores by [startOffset] — page
 * numbers are never persisted, so pages survive re-pagination. Across a
 * chapter's pages the ranges are contiguous and cover `[0, charCount)`, which
 * makes [pageIndexForOffset] total (every offset lands on exactly one page).
 */
data class Page(
    val chapterIndex: Int,
    val startOffset: Int,
    val endOffset: Int,
)

/**
 * The result of paginating one chapter: the cut [pages] plus the [paramsKey]
 * they were measured against and the [bookId] they belong to. The key lets the
 * [PageCache] detect staleness when settings or viewport change.
 */
data class Pagination(
    val bookId: String,
    val paramsKey: String,
    val pages: List<Page>,
)
