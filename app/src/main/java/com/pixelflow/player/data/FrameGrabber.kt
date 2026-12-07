package com.pixelflow.player.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Saves the exact video frame at a position as a full-resolution JPEG in Pictures/Pixel Flow.
 * Decoded straight from the file, so it has no player controls or HUDs in it.
 */
object FrameGrabber {
    const val ALBUM = "Pixel Flow"

    /** Returns null on success, or a short reason it failed. */
    suspend fun saveFrame(context: Context, video: VideoItem, positionMs: Long): String? = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext "Frame grabs need Android 10 or newer"

        val frame: Bitmap = MediaMetadataRetriever().let { retriever ->
            try {
                retriever.setDataSource(context, video.uri)
                retriever.getFrameAtTime(positionMs.coerceAtLeast(0L) * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
            } catch (e: Exception) {
                e.printStackTrace()
                null
            } finally {
                try { retriever.release() } catch (_: Exception) { }
            }
        } ?: return@withContext "Couldn't read this frame"

        val base = video.title.substringBeforeLast('.').ifBlank { "video" }.replace(Regex("[^A-Za-z0-9._ -]"), "_")
        val totalSec = positionMs / 1000
        val stamp = String.format(Locale.US, "%02d-%02d-%03d", totalSec / 60, totalSec % 60, positionMs % 1000)
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "${base}_$stamp.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/$ALBUM")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext "Couldn't create the picture".also { frame.recycle() }
        try {
            resolver.openOutputStream(uri)?.use { out -> frame.compress(Bitmap.CompressFormat.JPEG, 95, out) }
                ?: throw IllegalStateException("no output stream")
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            null
        } catch (e: Exception) {
            e.printStackTrace()
            resolver.delete(uri, null, null)
            "Couldn't save the frame"
        } finally {
            frame.recycle()
        }
    }
}
