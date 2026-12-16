package com.poggymane.vidyo.player

import android.content.Context
import android.view.Surface

/**
 * Kotlin side of the JNI glue in `src/main/jni`, ported from mpv-android.
 *
 * libmpv's state lives in native globals, so there can only be one player per process.
 * Prefer [MpvPlayer] over calling this directly.
 */
@Suppress("unused") // The native code calls the callbacks below by name.
object MPVLib {
    init {
        System.loadLibrary("mpv")
        System.loadLibrary("player")
    }

    external fun create(appContext: Context)
    external fun init()
    external fun destroy()
    external fun attachSurface(surface: Surface)
    external fun detachSurface()

    external fun command(command: Array<out String>)

    external fun setOptionString(name: String, value: String): Int

    external fun getPropertyInt(property: String): Int?
    external fun setPropertyInt(property: String, value: Int)
    external fun getPropertyDouble(property: String): Double?
    external fun setPropertyDouble(property: String, value: Double)
    external fun getPropertyBoolean(property: String): Boolean?
    external fun setPropertyBoolean(property: String, value: Boolean)
    external fun getPropertyString(property: String): String?
    external fun setPropertyString(property: String, value: String)

    external fun observeProperty(property: String, format: Int)

    private val observers = mutableListOf<EventObserver>()

    @JvmStatic
    fun addObserver(observer: EventObserver) {
        synchronized(observers) { observers.add(observer) }
    }

    @JvmStatic
    fun removeObserver(observer: EventObserver) {
        synchronized(observers) { observers.remove(observer) }
    }

    @JvmStatic
    fun eventProperty(property: String, value: Long) {
        synchronized(observers) { observers.forEach { it.eventProperty(property, value) } }
    }

    @JvmStatic
    fun eventProperty(property: String, value: Boolean) {
        synchronized(observers) { observers.forEach { it.eventProperty(property, value) } }
    }

    @JvmStatic
    fun eventProperty(property: String, value: Double) {
        synchronized(observers) { observers.forEach { it.eventProperty(property, value) } }
    }

    @JvmStatic
    fun eventProperty(property: String, value: String) {
        synchronized(observers) { observers.forEach { it.eventProperty(property, value) } }
    }

    @JvmStatic
    fun eventProperty(property: String) {
        synchronized(observers) { observers.forEach { it.eventProperty(property) } }
    }

    @JvmStatic
    fun event(eventId: Int) {
        synchronized(observers) { observers.forEach { it.event(eventId) } }
    }

    // The native event thread already writes every log message to logcat under the "mpv" tag,
    // but it looks this method up at startup, so it has to exist.
    @JvmStatic
    fun logMessage(prefix: String, level: Int, text: String) = Unit

    /** Called on mpv's event thread. A property with no value (e.g. no file loaded) arrives without one. */
    interface EventObserver {
        fun eventProperty(property: String) {}
        fun eventProperty(property: String, value: Long) {}
        fun eventProperty(property: String, value: Boolean) {}
        fun eventProperty(property: String, value: String) {}
        fun eventProperty(property: String, value: Double) {}
        fun event(eventId: Int) {}
    }

    object MpvFormat {
        const val MPV_FORMAT_NONE: Int = 0
        const val MPV_FORMAT_STRING: Int = 1
        const val MPV_FORMAT_FLAG: Int = 3
        const val MPV_FORMAT_INT64: Int = 4
        const val MPV_FORMAT_DOUBLE: Int = 5
    }
}
