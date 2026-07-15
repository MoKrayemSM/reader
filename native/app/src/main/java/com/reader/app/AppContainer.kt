package com.reader.app

import android.content.Context
import androidx.room.Room
import com.reader.app.data.BookFiles
import com.reader.app.data.BookRepository
import com.reader.app.data.LibrarySeeder
import com.reader.app.data.SettingsStore
import com.reader.app.data.db.ReaderDatabase

/**
 * Manual dependency container (no Hilt yet — recorded trigger: add DI when the
 * graph outgrows this). Owns the singletons the UI layer needs.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: ReaderDatabase = Room.databaseBuilder(
        appContext,
        ReaderDatabase::class.java,
        "reader.db",
    ).build()

    private val files = BookFiles(appContext)

    val repository = BookRepository(database.bookDao(), database.positionDao(), files)
    val settingsStore = SettingsStore(appContext)
    val seeder = LibrarySeeder(appContext, database.bookDao(), files)
}
