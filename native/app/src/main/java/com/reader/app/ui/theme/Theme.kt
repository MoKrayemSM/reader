package com.reader.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.reader.app.model.ReaderThemeOption

/** App chrome theme (library, top bars). Follows the system light/dark setting. */
@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colorScheme, content = content)
}

/** Colors of the reading surface itself — independent of the app chrome. */
data class ReaderColors(val background: Color, val onBackground: Color)

fun readerColors(option: ReaderThemeOption): ReaderColors = when (option) {
    ReaderThemeOption.LIGHT -> ReaderColors(Color(0xFFFFFFFF), Color(0xFF1A1A1A))
    ReaderThemeOption.SEPIA -> ReaderColors(Color(0xFFFBF0D9), Color(0xFF5B4636))
    ReaderThemeOption.DARK -> ReaderColors(Color(0xFF121212), Color(0xFFCACACA))
}
