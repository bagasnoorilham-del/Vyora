package com.vyora.editor.engine.media

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.vyora.editor.data.model.TimelineClip
import com.vyora.editor.data.model.TrackType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaImportManager(private val context: Context) {

    suspend fun importMediaAsClip(uri: Uri, targetTrack: TrackType): TimelineClip =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            val displayName = queryDisplayName(uri) ?: targetTrack.displayName
            val durationMs = when (targetTrack) {
                TrackType.IMAGE -> 3000L
                else -> extractDurationMs(uri).coerceAtLeast(1000L)
            }

            TimelineClip(
                trackType = targetTrack,
                name = displayName,
                mediaUri = uri.toString(),
                startTimeMs = 0L,
                durationMs = durationMs,
                trimStartMs = 0L,
                trimEndMs = durationMs,
                sourceDurationMs = durationMs
            )
        }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }

    private fun extractDurationMs(uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            durStr?.toLongOrNull() ?: 5000L
        } catch (_: Exception) {
            5000L
        } finally {
            runCatching { retriever.release() }
        }
    }
}
