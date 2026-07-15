package com.reader.app.engine.pagination

import android.text.StaticLayout
import android.text.TextPaint
import com.reader.app.engine.model.Chapter
import com.reader.app.engine.model.Paragraph

/**
 * Measures paragraphs with the platform text stack — `StaticLayout` → Minikin →
 * HarfBuzz (shaping) / FreeType (fonts) — and cuts real pages. This is where the
 * "measure text, cut pages" recipe (PLAN §3, the FBReader/Lithium/Moon+ recipe)
 * actually runs; nothing here counts characters to fake page breaks.
 *
 * Each paragraph is laid out independently at the content width, mirroring the
 * paged renderer which draws one `Text` per paragraph slice. Every laid-out line
 * is mapped back to chapter-offset space and its pixel height recorded (plus the
 * inter-paragraph gap on a paragraph's first line), then [cutPages] — pure —
 * packs the lines into pages.
 */
class StaticLayoutPaginator : Paginator {

    override fun paginate(chapter: Chapter, params: PaginationParams): List<Page> {
        if (!params.isMeasurable) return listOf(Page(chapter.index, 0, chapter.charCount))
        val paragraphs = chapter.blocks.filterIsInstance<Paragraph>()
        if (paragraphs.isEmpty()) return listOf(Page(chapter.index, 0, chapter.charCount))

        val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            textSize = params.fontSizePx
        }
        val width = params.contentWidthPx
        // Compose lineHeight = multiplier × fontSize. StaticLayout applies the
        // multiplier over the font's default line height instead — a known
        // fidelity gap (see report); close enough that breaks land on the same
        // characters, which is what page cutting needs.
        val spacingMultiplier = params.lineHeightMultiplier

        val lines = ArrayList<MeasuredLine>()
        for ((pIndex, paragraph) in paragraphs.withIndex()) {
            val layout = buildLayout(paragraph.text, paint, width, spacingMultiplier)
            val leadingGap = if (pIndex == 0) 0f else params.paragraphSpacingPx.toFloat()
            for (i in 0 until layout.lineCount) {
                val lineHeight = (layout.getLineBottom(i) - layout.getLineTop(i)).toFloat()
                lines += MeasuredLine(
                    startOffset = paragraph.startOffset + layout.getLineStart(i),
                    endOffset = paragraph.startOffset + layout.getLineEnd(i),
                    heightPx = lineHeight + if (i == 0) leadingGap else 0f,
                )
            }
        }
        return cutPages(lines, chapter.index, params.contentHeightPx.toFloat(), chapter.charCount)
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        spacingMultiplier: Float,
    ): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setLineSpacing(0f, spacingMultiplier)
            .setIncludePad(false)
            .build()
}
