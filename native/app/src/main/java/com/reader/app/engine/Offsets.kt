package com.reader.app.engine

import com.reader.app.engine.model.Paragraph

/**
 * The paragraph to scroll to for a saved character [offset]: the last paragraph
 * whose range starts at or before it. Returns 0 for an empty list or an offset
 * before the first paragraph. Pure so it can be unit-tested without Android.
 */
fun paragraphIndexForOffset(paragraphs: List<Paragraph>, offset: Int): Int {
    if (paragraphs.isEmpty()) return 0
    return paragraphs.indexOfLast { it.startOffset <= offset }.coerceAtLeast(0)
}
