package com.poggymane.vidyo.player

import android.content.ContentResolver
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.IOException

/**
 * Turns a video's `content://` uri into something libmpv can open, the way mpv-android does.
 *
 * If the document is a plain file this app can read, its real path is used so mpv reads it
 * directly. Otherwise the `content://` uri is passed through: this FFmpeg build opens it via
 * Android's content resolver (see `av_jni_set_android_app_ctx` in `jni/main.cpp`).
 */
suspend fun mpvPathFor(contentResolver: ContentResolver, uri: String): String =
    withContext(Dispatchers.IO) {
        readableRealPathOf(contentResolver, uri) ?: uri
    }

private fun readableRealPathOf(contentResolver: ContentResolver, uri: String): String? =
    try {
        contentResolver.openFileDescriptor(uri.toUri(), "r")?.use { descriptor ->
            val path = File("/proc/self/fd/${descriptor.fd}").canonicalPath
            path.takeIf { !it.startsWith("/proc") && canActuallyRead(it) }
        }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

// File.canRead() can report true for paths that scoped storage then refuses to open.
private fun canActuallyRead(path: String): Boolean =
    try {
        FileInputStream(path).use { it.read() }
        true
    } catch (_: IOException) {
        false
    } catch (_: SecurityException) {
        false
    }
