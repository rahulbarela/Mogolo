package com.example.engine

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.RawRes
import com.example.data.model.SelectedMedia
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object MediaMetadataHelper {
    fun inspectMedia(context: Context, uri: Uri): SelectedMedia {
        var displayName = "video_${System.currentTimeMillis() % 10000}.mp4"
        var sizeBytes = 0L
        try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }
        } catch (_: Exception) {
            uri.lastPathSegment?.let { displayName = it }
        }

        var durationMs = 0L
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            durationMs = durStr?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            // Keep 0L if unavailable
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        return SelectedMedia(
            uri = uri,
            displayName = displayName,
            durationMs = durationMs,
            sizeBytes = sizeBytes
        )
    }

    fun ensureRawAssetCached(context: Context, @RawRes rawResId: Int, fileName: String): File {
        val dir = File(context.cacheDir, "bundled").apply { mkdirs() }
        val outFile = File(dir, fileName)
        if (!outFile.exists() || outFile.length() == 0L) {
            context.resources.openRawResource(rawResId).use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
        }
        return outFile
    }

    fun formatDuration(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            String.format(Locale.US, "%d KB", (bytes / 1024L).coerceAtLeast(1L))
        }
    }
}
