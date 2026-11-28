package com.memento.platform.storage

import android.content.Context
import com.memento.core.model.DeletionMode
import com.memento.core.model.TemporaryScreenshot
import com.memento.core.model.TrashedScreenshot
import com.memento.platform.permissions.PermissionChecker
import java.io.File

class SilentFileDeleter(
    private val context: Context,
    private val fileOps: FileOperations,
    private val mediaScanner: MediaScannerBridge,
    private val permissionChecker: PermissionChecker,
) {
    private val trashDir: File by lazy {
        File(context.filesDir, "memento_trash").apply {
            mkdirs()
            val nomedia = File(this, ".nomedia")
            if (!nomedia.exists()) {
                nomedia.createNewFile()
            }
        }
    }

    suspend fun deleteOrTrash(
        screenshot: TemporaryScreenshot,
        mode: DeletionMode,
        nowEpochMs: Long,
    ): DeleteOutcome {
        val srcPath = screenshot.filePath
        if (!fileOps.exists(srcPath)) {
            mediaScanner.deleteMediaStoreRowIfPresent(screenshot.mediaStoreId, screenshot.contentUri)
            return DeleteOutcome.AlreadyMissing
        }

        if (!permissionChecker.hasAllFilesAccess()) {
            return DeleteOutcome.PermissionMissing
        }

        return when (mode) {
            DeletionMode.PERMANENT -> {
                val size = fileOps.length(srcPath).takeIf { it > 0 } ?: screenshot.sizeBytes
                val deleted = fileOps.delete(srcPath)
                if (deleted) {
                    mediaScanner.deleteMediaStoreRowIfPresent(screenshot.mediaStoreId, screenshot.contentUri)
                    DeleteOutcome.PermanentlyDeleted(size)
                } else {
                    DeleteOutcome.Failed("Could not delete file at $srcPath")
                }
            }
            DeletionMode.TRASH -> {
                val filename = File(srcPath).name
                val tmpDest = File(trashDir, "$filename.tmp").absolutePath
                val finalDest = File(trashDir, "${screenshot.id}_$filename").absolutePath

                val copied = fileOps.copyWithVerify(srcPath, tmpDest)
                if (!copied) {
                    return DeleteOutcome.Failed("Failed to copy to trash")
                }

                val moved = fileOps.moveAtomicInAppDir(tmpDest, finalDest)
                if (!moved) {
                    fileOps.delete(tmpDest)
                    return DeleteOutcome.Failed("Failed to atomically move into trash")
                }

                val deletedSrc = fileOps.delete(srcPath)
                if (!deletedSrc) {
                    fileOps.delete(finalDest)
                    return DeleteOutcome.Failed("Failed to remove original file after trashing")
                }

                mediaScanner.deleteMediaStoreRowIfPresent(screenshot.mediaStoreId, screenshot.contentUri)

                val trashed = TrashedScreenshot(
                    id = screenshot.id,
                    originalMediaStoreId = screenshot.mediaStoreId,
                    originalFilePath = screenshot.filePath,
                    originalRelativePath = screenshot.relativePath,
                    trashFilePath = finalDest,
                    displayName = screenshot.displayName,
                    mimeType = screenshot.mimeType,
                    sizeBytes = screenshot.sizeBytes,
                    trashedAtEpochMs = nowEpochMs,
                )
                DeleteOutcome.MovedToTrash(trashed)
            }
        }
    }
}
