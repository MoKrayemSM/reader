package com.reader.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Schema v1: books + positions. Forward-only, versioned migrations from here
 * (PLAN §7.5). Later milestones add tables via Migration objects, never by
 * bumping without one: notes (M4), sessions (M5).
 */
@Database(
    entities = [BookEntity::class, PositionEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class ReaderDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun positionDao(): PositionDao
}
