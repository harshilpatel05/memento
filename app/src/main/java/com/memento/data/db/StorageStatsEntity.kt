package com.memento.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.memento.core.model.StorageStats

@Entity(tableName = "storage_stats")
data class StorageStatsEntity(
    @PrimaryKey
    val id: Int = 1,
    val deletedCount: Int = 0,
    val totalBytesFreed: Long = 0L,
    val trashedCount: Int = 0,
    val totalBytesInTrash: Long = 0L,
) {
    fun toDomain(): StorageStats = StorageStats(
        deletedCount = deletedCount,
        totalBytesFreed = totalBytesFreed,
        trashedCount = trashedCount,
        totalBytesInTrash = totalBytesInTrash,
    )
}
