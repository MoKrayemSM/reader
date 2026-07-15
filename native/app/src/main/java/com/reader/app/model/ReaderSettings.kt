package com.reader.app.model

enum class ReaderThemeOption { LIGHT, SEPIA, DARK }

/** How the reader lays out a chapter (PLAN §7.2 restores horizontal/vertical modes). */
enum class ReadingMode { PAGED, SCROLL }

/** Typography + theme for the reading surface. Persisted in DataStore. */
data class ReaderSettings(
    val fontSizeSp: Int = DEFAULT_FONT_SP,
    val lineHeightMultiplier: Float = DEFAULT_LINE_HEIGHT,
    val theme: ReaderThemeOption = ReaderThemeOption.LIGHT,
    val readingMode: ReadingMode = DEFAULT_READING_MODE,
) {
    companion object {
        const val MIN_FONT_SP = 12
        const val MAX_FONT_SP = 32
        const val FONT_STEP_SP = 2
        const val DEFAULT_FONT_SP = 18
        const val DEFAULT_LINE_HEIGHT = 1.5f
        val DEFAULT_READING_MODE = ReadingMode.PAGED
    }
}
