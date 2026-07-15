package com.reader.app.ui.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reader.app.model.ReaderSettings
import com.reader.app.model.ReaderThemeOption
import com.reader.app.model.ReadingMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderSettingsSheet(
    settings: ReaderSettings,
    onIncreaseFont: () -> Unit,
    onDecreaseFont: () -> Unit,
    onSelectTheme: (ReaderThemeOption) -> Unit,
    onSelectReadingMode: (ReadingMode) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Text("Text size", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onDecreaseFont,
                    enabled = settings.fontSizeSp > ReaderSettings.MIN_FONT_SP,
                ) { Text("A", fontSize = 14.sp) }
                Text("${settings.fontSizeSp} sp", modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = onIncreaseFont,
                    enabled = settings.fontSizeSp < ReaderSettings.MAX_FONT_SP,
                ) { Text("A", fontSize = 22.sp) }
            }

            Spacer(Modifier.height(24.dp))
            Text("Theme", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ThemeChip("Light", ReaderThemeOption.LIGHT, settings.theme, onSelectTheme)
                ThemeChip("Sepia", ReaderThemeOption.SEPIA, settings.theme, onSelectTheme)
                ThemeChip("Dark", ReaderThemeOption.DARK, settings.theme, onSelectTheme)
            }

            Spacer(Modifier.height(24.dp))
            Text("Reading mode", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ModeChip("Paged", ReadingMode.PAGED, settings.readingMode, onSelectReadingMode)
                ModeChip("Scroll", ReadingMode.SCROLL, settings.readingMode, onSelectReadingMode)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeChip(
    label: String,
    option: ReadingMode,
    selected: ReadingMode,
    onSelect: (ReadingMode) -> Unit,
) {
    FilterChip(
        selected = option == selected,
        onClick = { onSelect(option) },
        label = { Text(label) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeChip(
    label: String,
    option: ReaderThemeOption,
    selected: ReaderThemeOption,
    onSelect: (ReaderThemeOption) -> Unit,
) {
    FilterChip(
        selected = option == selected,
        onClick = { onSelect(option) },
        label = { Text(label) },
    )
}
