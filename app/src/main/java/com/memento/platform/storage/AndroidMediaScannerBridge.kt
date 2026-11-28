package com.memento.platform.storage

import android.content.ContentUris
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class AndroidMediaScannerBridge(
    private val context: Context,
) : MediaScannerBridge {

    override suspend fun scanFile(path: String, mimeType: String?) {
        suspendCancellableCoroutine { cont ->
            MediaScannerConnection.scanFile(
                context,
                arrayOf(path),
                if (mimeType != null) arrayOf(mimeType) else null,
            ) { _, _ ->
                if (cont.isActive) {
                    cont.resume(Unit)
                }
            }
        }
    }

    override suspend fun deleteMediaStoreRowIfPresent(mediaStoreId: Long, contentUri: String) {
        try {
            val uri = if (contentUri.isNotBlank()) {
                Uri.parse(contentUri)
            } else {
                ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, mediaStoreId)
            }
            context.contentResolver.delete(uri, null, null)
        } catch (_: Exception) {
        }
    }
}
