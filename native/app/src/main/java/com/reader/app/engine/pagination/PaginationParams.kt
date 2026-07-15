package com.reader.app.engine.pagination

/**
 * Everything that affects where page cuts land. Two params with equal [key]
 * produce identical pagination for the same content — that is the cache
 * identity. Sizes are in **pixels** so the engine never touches dp/sp
 * conversion: the composable resolves density once (via `LocalDensity`) and
 * hands over already-resolved values, keeping the paginator free of Compose
 * types and unit-test friendly.
 */
data class PaginationParams(
    val viewportWidthPx: Int,
    val viewportHeightPx: Int,
    val fontSizeSp: Int,
    val lineHeightMultiplier: Float,
    val horizontalPaddingPx: Int,
    val verticalPaddingPx: Int,
    /** Space between paragraphs, mirroring the paged renderer's paragraph gap. */
    val paragraphSpacingPx: Int,
    /** px-per-sp incl. the user's font scale, for sp→px inside the paginator. */
    val pixelsPerSp: Float,
) {
    /** Text column width after horizontal padding. */
    val contentWidthPx: Int
        get() = (viewportWidthPx - 2 * horizontalPaddingPx).coerceAtLeast(1)

    /** Text column height after vertical padding — the budget [cutPages] fills. */
    val contentHeightPx: Int
        get() = (viewportHeightPx - 2 * verticalPaddingPx).coerceAtLeast(1)

    /** Font size resolved to pixels for the measuring `TextPaint`. */
    val fontSizePx: Float
        get() = fontSizeSp * pixelsPerSp

    /** True once the composable has reported a real (non-zero) viewport. */
    val isMeasurable: Boolean
        get() = viewportWidthPx > 0 && viewportHeightPx > 0

    /** Stable cache key — any field that shifts a line break invalidates it. */
    fun key(): String =
        "w$viewportWidthPx-h$viewportHeightPx-f$fontSizeSp-l$lineHeightMultiplier-" +
            "hp$horizontalPaddingPx-vp$verticalPaddingPx-ps$paragraphSpacingPx-pps$pixelsPerSp"
}
