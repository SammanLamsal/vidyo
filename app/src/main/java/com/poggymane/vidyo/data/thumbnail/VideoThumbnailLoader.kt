package com.poggymane.vidyo.data.thumbnail

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.LruCache
import androidx.core.graphics.scale
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Produces small list thumbnails for videos: the file's embedded cover art if it has one,
 * otherwise a frame from early in the video.
 */
class VideoThumbnailLoader(private val context: Context) {

    private val cache = object : LruCache<String, Bitmap>(cacheSizeBytes()) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val undecodableUris = ConcurrentHashMap.newKeySet<String>()
    private val decodeDispatcher = Dispatchers.IO.limitedParallelism(MAX_PARALLEL_DECODES)

    fun cached(uri: String): Bitmap? = cache.get(uri)

    suspend fun load(uri: String): Bitmap? {
        cached(uri)?.let { return it }
        if (uri in undecodableUris) return null

        // Results are cached inside the decode block so a decode that finishes after its caller
        // was cancelled (e.g. the row scrolled away) isn't wasted.
        return withContext(decodeDispatcher) {
            val thumbnail = decodeThumbnail(uri)
            if (thumbnail == null) {
                undecodableUris += uri
            } else {
                cache.put(uri, thumbnail)
            }
            thumbnail
        }
    }

    private fun decodeThumbnail(uri: String): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri.toUri())
            embeddedCoverArt(retriever) ?: earlyFrame(retriever)
        } catch (_: RuntimeException) {
            // MediaMetadataRetriever throws for formats and codecs the platform can't read.
            null
        } finally {
            releaseQuietly(retriever)
        }
    }

    private fun embeddedCoverArt(retriever: MediaMetadataRetriever): Bitmap? {
        val pictureBytes = retriever.embeddedPicture ?: return null
        val bitmap = BitmapFactory.decodeByteArray(pictureBytes, 0, pictureBytes.size) ?: return null
        return scaleToThumbnailWidth(bitmap)
    }

    private fun earlyFrame(retriever: MediaMetadataRetriever): Bitmap? {
        val durationMs = retriever
            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull()
            ?: 0L
        // Skips past intros and black opening frames.
        val frameTimeUs = durationMs * 1000 / 10
        val option = MediaMetadataRetriever.OPTION_CLOSEST_SYNC

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val frameHeight = THUMBNAIL_WIDTH_PX * 9 / 16
            return retriever.getScaledFrameAtTime(frameTimeUs, option, THUMBNAIL_WIDTH_PX, frameHeight)
        }
        return retriever.getFrameAtTime(frameTimeUs, option)?.let(::scaleToThumbnailWidth)
    }

    private fun scaleToThumbnailWidth(bitmap: Bitmap): Bitmap {
        if (bitmap.width <= THUMBNAIL_WIDTH_PX) return bitmap
        val height = bitmap.height * THUMBNAIL_WIDTH_PX / bitmap.width
        return bitmap.scale(THUMBNAIL_WIDTH_PX, height)
    }

    // release() declares IOException from API 29; a failed release must not discard the thumbnail.
    private fun releaseQuietly(retriever: MediaMetadataRetriever) {
        try {
            retriever.release()
        } catch (_: IOException) {
        }
    }

    private companion object {
        const val THUMBNAIL_WIDTH_PX = 320
        const val MAX_PARALLEL_DECODES = 2

        fun cacheSizeBytes(): Int = (Runtime.getRuntime().maxMemory() / 8).toInt()
    }
}
