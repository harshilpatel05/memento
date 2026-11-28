package com.memento.platform.storage

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import com.memento.core.model.ScreenshotCandidate
import com.memento.domain.diagnostics.AppDiagnostics

class MediaStoreScreenshotDataSource(
    private val context: Context,
) {
    fun queryRecentCandidates(lookbackMs: Long = 180_000L): List<ScreenshotCandidate> {
        val candidates = mutableListOf<ScreenshotCandidate>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATA,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Images.Media.RELATIVE_PATH else MediaStore.Images.Media.DATA,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.DATE_MODIFIED,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Images.Media.IS_PENDING else MediaStore.Images.Media._ID,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) MediaStore.Images.Media.IS_TRASHED else MediaStore.Images.Media._ID,
        )

        try {
            val cursor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val queryArgs = Bundle().apply {
                    putString(
                        android.content.ContentResolver.QUERY_ARG_SQL_SORT_ORDER,
                        "${MediaStore.Images.Media.DATE_ADDED} DESC",
                    )
                    putInt(android.content.ContentResolver.QUERY_ARG_LIMIT, 20)
                }
                context.contentResolver.query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    queryArgs,
                    null,
                )
            } else {
                @Suppress("DEPRECATION")
                context.contentResolver.query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${MediaStore.Images.Media.DATE_ADDED} DESC",
                )
            }

            cursor?.use {
                val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val dataIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
                val relIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)
                } else -1
                val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val bucketIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val addedIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val modIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED)
                val pendingIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Images.Media.IS_PENDING)
                } else -1
                val trashedIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Images.Media.IS_TRASHED)
                } else -1

                var count = 0
                while (cursor.moveToNext() && count < 20) {
                    count++
                    val id = cursor.getLong(idIdx)
                    val data = cursor.getString(dataIdx) ?: ""
                    val relPath = if (relIdx >= 0) cursor.getString(relIdx) ?: "" else data
                    val name = cursor.getString(nameIdx) ?: ""
                    val mime = cursor.getString(mimeIdx)
                    val bucket = cursor.getString(bucketIdx)
                    val size = cursor.getLong(sizeIdx)
                    val rawAdded = cursor.getLong(addedIdx)
                    val rawMod = cursor.getLong(modIdx)
                    val added = if (rawAdded > 100_000_000_000L) rawAdded else rawAdded * 1000L
                    val mod = if (rawMod > 100_000_000_000L) rawMod else rawMod * 1000L
                    val isPending = if (pendingIdx >= 0) cursor.getInt(pendingIdx) else 0
                    val isTrashed = if (trashedIdx >= 0) cursor.getInt(trashedIdx) else 0

                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id).toString()

                    candidates.add(
                        ScreenshotCandidate(
                            mediaStoreId = id,
                            contentUri = uri,
                            filePath = data,
                            relativePath = relPath,
                            displayName = name,
                            mimeType = mime,
                            bucketDisplayName = bucket,
                            sizeBytes = size,
                            dateAddedEpochMs = added,
                            dateModifiedEpochMs = mod,
                            isPending = isPending,
                            isTrashed = isTrashed,
                        ),
                    )
                }
            }
            AppDiagnostics.log("MediaStore", "Successfully fetched ${candidates.size} recent media rows")
        } catch (e: Exception) {
            AppDiagnostics.log("MediaStore", "Failed to query candidates: ${e.message}")
        }

        return candidates
    }
}
