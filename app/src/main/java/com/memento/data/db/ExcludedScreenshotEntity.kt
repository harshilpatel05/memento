package com.memento.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "excluded_screenshots")
data class ExcludedScreenshotEntity(
    @PrimaryKey
    val mediaStoreId: Long,
    val reason: String,
    val excludedAtEpochMs: Long,
)
