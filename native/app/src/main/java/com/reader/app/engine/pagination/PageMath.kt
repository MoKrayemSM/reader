package com.reader.app.engine.pagination

/**
 * A single measured line of text, addressed in chapter-offset space. Produced by
 * the Android measuring layer ([StaticLayoutPaginator]) but consumed by the pure
 * [cutPages] below — so the page-cutting logic is JVM-unit-testable without ever
 * touching `StaticLayout`.
 */
data class MeasuredLine(
    val startOffset: Int,
    val endOffset: Int,
    /** Vertical space this line occupies, including any leading paragraph gap. */
    val heightPx: Float,
)

/**
 * Greedily packs [lines] into pages no taller than [contentHeightPx]. A line
 * that starts a page is always placed even if it alone overflows the viewport
 * (huge font, tiny screen), so pagination always terminates.
 *
 * Page ranges are contiguous — each page ends where the next begins — and the
 * final page ends at [charCount], so the pages tile `[0, charCount)` and
 * [pageIndexForOffset] is total. Pure: no Android dependency, fully testable.
 */
fun cutPages(
    lines: List<MeasuredLine>,
    chapterIndex: Int,
    contentHeightPx: Float,
    charCount: Int,
): List<Page> {
    if (lines.isEmpty()) return listOf(Page(chapterIndex, 0, charCount))

    val pages = mutableListOf<Page>()
    var pageStart = lines.first().startOffset
    var used = 0f
    for (line in lines) {
        val startsPage = used == 0f
        val fits = used + line.heightPx <= contentHeightPx
        if (!startsPage && !fits) {
            // This line overflows the current page; it opens the next one.
            pages.add(Page(chapterIndex, pageStart, line.startOffset))
            pageStart = line.startOffset
            used = 0f
        }
        used += line.heightPx
    }
    pages.add(Page(chapterIndex, pageStart, charCount))
    return pages
}

/**
 * The page to show for a saved character [offset]: the last page whose range
 * starts at or before it. Returns 0 for an empty list or an offset before the
 * first page. Mirrors [com.reader.app.engine.paragraphIndexForOffset] so both
 * reading modes restore from the same saved offset. Pure — no Android.
 */
fun pageIndexForOffset(pages: List<Page>, offset: Int): Int {
    if (pages.isEmpty()) return 0
    return pages.indexOfLast { it.startOffset <= offset }.coerceAtLeast(0)
}

/**
 * Reading progress as a 0..1 fraction for a character [offset] in a chapter of
 * [charCount] characters. Clamped and safe for an empty chapter. Pure.
 */
fun progressForOffset(offset: Int, charCount: Int): Float {
    if (charCount <= 0) return 0f
    return (offset.toFloat() / charCount).coerceIn(0f, 1f)
}
