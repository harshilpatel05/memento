package com.memento.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TemporaryScreenshotEntity::class,
        TrashedScreenshotEntity::class,
        ExcludedScreenshotEntity::class,
        StorageStatsEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class MementoDatabase : RoomDatabase() {
    abstract fun screenshotDao(): ScreenshotDao
}
