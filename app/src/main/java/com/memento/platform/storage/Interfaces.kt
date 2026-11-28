package com.memento.platform.storage

import com.memento.core.model.TrashedScreenshot

interface FileOperations {
    fun exists(path: String): Boolean
    fun length(path: String): Long
    fun delete(path: String): Boolean
    fun copyWithVerify(srcPath: String, destPath: String): Boolean
    fun moveAtomicInAppDir(tmpPath: String, finalPath: String): Boolean
    fun ensureDir(dirPath: String): Boolean
}

interface MediaScannerBridge {
    suspend fun scanFile(path: String, mimeType: String? = null)
    suspend fun deleteMediaStoreRowIfPresent(mediaStoreId: Long, contentUri: String)
}

sealed interface DeleteOutcome {
    data class PermanentlyDeleted(val bytesFreed: Long) : DeleteOutcome
    data class MovedToTrash(val trashedItem: TrashedScreenshot) : DeleteOutcome
    data object AlreadyMissing : DeleteOutcome
    data object PermissionMissing : DeleteOutcome
    data class Failed(val reason: String) : DeleteOutcome
}
