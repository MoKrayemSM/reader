package com.reader.app.engine.pagination

import com.reader.app.engine.model.Paragraph

/**
 * A slice of one paragraph that falls on a page. When a paragraph spans a page
 * boundary it yields two slices on two pages; [startsParagraph] / [endsParagraph]
 * tell the renderer whether to draw the inter-paragraph gap on either side.
 */
data class PageSlice(
    val text: String,
    val startOffset: Int,
    /** True when this slice begins at the paragraph's first character. */
    val startsParagraph: Boolean,
    /** True when this slice reaches the paragraph's last character. */
    val endsParagraph: Boolean,
)

/**
 * The paragraph fragments visible on [page], in order. The paged renderer draws
 * these with the **same** typography the paginator measured with, so the lines
 * re-wrap identically. Because pages are cut at measured line boundaries, each
 * slice starts at a line start and Compose reproduces the break positions.
 *
 * Pure — no Android — so slicing is unit-tested directly.
 */
fun sliceParagraphs(paragraphs: List<Paragraph>, page: Page): List<PageSlice> {
    val slices = mutableListOf<PageSlice>()
    for (p in paragraphs) {
        // Skip paragraphs entirely before or after the page range.
        if (p.endOffset <= page.startOffset || p.startOffset >= page.endOffset) continue
        val localStart = (page.startOffset - p.startOffset).coerceIn(0, p.text.length)
        val localEnd = (page.endOffset - p.startOffset).coerceIn(0, p.text.length)
        if (localEnd <= localStart) continue
        slices += PageSlice(
            text = p.text.substring(localStart, localEnd),
            startOffset = p.startOffset + localStart,
            startsParagraph = localStart == 0,
            endsParagraph = localEnd == p.text.length,
        )
    }
    return slices
}
