package com.reader.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.reader.app.model.ReaderSettings
import com.reader.app.model.ReaderThemeOption
import com.reader.app.model.ReadingMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "reader_settings")

/** Typography + theme preferences, backed by Preferences DataStore. */
class SettingsStore(context: Context) {
    private val store = context.applicationContext.dataStore

    private object Keys {
        val fontSize = intPreferencesKey("font_size_sp")
        val lineHeight = floatPreferencesKey("line_height_mult")
        val theme = stringPreferencesKey("theme")
        val readingMode = stringPreferencesKey("reading_mode")
    }

    val settings: Flow<ReaderSettings> = store.data.map { prefs ->
        ReaderSettings(
            fontSizeSp = prefs[Keys.fontSize] ?: ReaderSettings.DEFAULT_FONT_SP,
            lineHeightMultiplier = prefs[Keys.lineHeight] ?: ReaderSettings.DEFAULT_LINE_HEIGHT,
            theme = prefs[Keys.theme]
                ?.let { runCatching { ReaderThemeOption.valueOf(it) }.getOrNull() }
                ?: ReaderThemeOption.LIGHT,
            readingMode = prefs[Keys.readingMode]
                ?.let { runCatching { ReadingMode.valueOf(it) }.getOrNull() }
                ?: ReaderSettings.DEFAULT_READING_MODE,
        )
    }

    suspend fun setFontSize(sp: Int) = store.edit {
        it[Keys.fontSize] = sp.coerceIn(ReaderSettings.MIN_FONT_SP, ReaderSettings.MAX_FONT_SP)
    }

    suspend fun setTheme(theme: ReaderThemeOption) = store.edit {
        it[Keys.theme] = theme.name
    }

    suspend fun setReadingMode(mode: ReadingMode) = store.edit {
        it[Keys.readingMode] = mode.name
    }
}
