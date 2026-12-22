package com.poggymane.vidyo.player

import android.content.Context
import android.util.Log
import android.view.Surface
import com.poggymane.vidyo.player.MPVLib.MpvFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.io.IOException
import kotlin.math.roundToLong

data class Track(val id: Int, val title: String?, val language: String?)

data class Chapter(val index: Int, val title: String?, val startSeconds: Double)

data class PlaybackState(
    val positionSeconds: Long = 0,
    val durationSeconds: Double = 0.0,
    val isPaused: Boolean = false,
    val audioTracks: List<Track> = emptyList(),
    val subtitleTracks: List<Track> = emptyList(),
    val selectedAudioId: Int? = null,
    val selectedSubtitleId: Int? = null,
    val chapters: List<Chapter> = emptyList(),
)

/**
 * Plays one video with libmpv. Call [initialize] once, then [play], and [release] when done.
 *
 * mpv must not be touched after [release], so calls made after it are ignored.
 * Surface and control calls are expected on the main thread.
 */
class MpvPlayer(private val context: Context) : MPVLib.EventObserver {

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var isActive = false
    private var isSurfaceAttached = false
    private var pendingLoadCommand: Array<String>? = null

    fun initialize() {
        val configDir = context.filesDir.path
        val cacheDir = context.cacheDir.path
        writeFontConfig(File(configDir, "fonts.conf"), cacheDir)

        MPVLib.create(context.applicationContext)
        // config=yes is what makes mpv look for fonts.conf in config-dir.
        MPVLib.setOptionString("config", "yes")
        MPVLib.setOptionString("config-dir", configDir)
        MPVLib.setOptionString("gpu-shader-cache-dir", cacheDir)
        MPVLib.setOptionString("icc-cache-dir", cacheDir)
        setPlaybackOptions()
        MPVLib.init()

        // Enabling the window before a surface exists can break video output initialization.
        MPVLib.setOptionString("force-window", "no")
        MPVLib.setOptionString("idle", "once")

        MPVLib.addObserver(this)
        observeProperties()
        isActive = true
    }

    fun release() {
        if (!isActive) return
        isActive = false
        MPVLib.removeObserver(this)
        MPVLib.destroy()
    }

    /** Starts [uri] at [startSeconds]. If no surface is attached yet, it starts once one is. */
    suspend fun play(uri: String, startSeconds: Double) {
        val path = mpvPathFor(context.contentResolver, uri)
        val loadCommand = arrayOf("loadfile", path, "replace", "-1", "start=$startSeconds")
        if (!isActive) return
        if (isSurfaceAttached) {
            MPVLib.command(loadCommand)
        } else {
            pendingLoadCommand = loadCommand
        }
    }

    fun attachSurface(surface: Surface) {
        if (!isActive) return
        MPVLib.attachSurface(surface)
        isSurfaceAttached = true
        // Makes mpv render into the surface even when it otherwise wouldn't, e.g. before the first frame.
        MPVLib.setOptionString("force-window", "yes")

        val loadCommand = pendingLoadCommand
        if (loadCommand != null) {
            pendingLoadCommand = null
            MPVLib.command(loadCommand)
        } else {
            // Video output is switched off while there is no surface; switch it back on.
            MPVLib.setPropertyString("vo", VIDEO_OUTPUT)
        }
    }

    fun setSurfaceSize(width: Int, height: Int) {
        if (!isActive) return
        MPVLib.setPropertyString("android-surface-size", "${width}x$height")
    }

    fun detachSurface() {
        if (!isActive) return
        MPVLib.setPropertyString("vo", "null")
        MPVLib.setPropertyString("force-window", "no")
        MPVLib.detachSurface()
        isSurfaceAttached = false
    }

    fun togglePause() {
        if (!isActive) return
        MPVLib.command(arrayOf("cycle", "pause"))
    }

    fun pause() {
        if (!isActive) return
        MPVLib.setPropertyBoolean("pause", true)
    }

    fun seekTo(seconds: Double) {
        if (!isActive) return
        MPVLib.command(arrayOf("seek", seconds.toString(), "absolute"))
    }

    /** Seeks to the keyframe nearest [seconds]: less exact than [seekTo], but fast enough to follow a finger. */
    fun seekToKeyframe(seconds: Double) {
        if (!isActive) return
        MPVLib.command(arrayOf("seek", seconds.toString(), "absolute+keyframes"))
    }

    fun seekBy(seconds: Double) {
        if (!isActive) return
        MPVLib.command(arrayOf("seek", seconds.toString(), "relative"))
    }

    fun setSpeed(speed: Double) {
        if (!isActive) return
        MPVLib.setPropertyDouble("speed", speed)
    }

    fun selectAudioTrack(id: Int) {
        if (!isActive) return
        MPVLib.setPropertyInt("aid", id)
    }

    /** Pass null to turn subtitles off. */
    fun selectSubtitleTrack(id: Int?) {
        if (!isActive) return
        if (id == null) {
            MPVLib.setPropertyString("sid", "no")
        } else {
            MPVLib.setPropertyInt("sid", id)
        }
    }

    /** The exact current position, or null if no file is loaded. */
    fun positionMs(): Long? = readSecondsAsMs("time-pos")

    /** The loaded file's duration, or null if no file is loaded or it has no known length. */
    fun durationMs(): Long? = readSecondsAsMs("duration")

    private fun readSecondsAsMs(property: String): Long? {
        if (!isActive) return null
        val seconds = MPVLib.getPropertyDouble(property) ?: return null
        return (seconds * 1000).roundToLong()
    }

    override fun eventProperty(property: String) {
        when (property) {
            "track-list" -> _state.update { readTracks(it) }
            "chapter-list" -> _state.update { it.copy(chapters = readChapters()) }
            AUDIO_ID -> _state.update { it.copy(selectedAudioId = null) }
            SUBTITLE_ID -> _state.update { it.copy(selectedSubtitleId = null) }
            "duration" -> _state.update { it.copy(durationSeconds = 0.0) }
        }
    }

    override fun eventProperty(property: String, value: Long) {
        when (property) {
            "time-pos" -> _state.update { it.copy(positionSeconds = value) }
            AUDIO_ID -> _state.update { it.copy(selectedAudioId = value.toInt()) }
            SUBTITLE_ID -> _state.update { it.copy(selectedSubtitleId = value.toInt()) }
        }
    }

    override fun eventProperty(property: String, value: Double) {
        if (property == "duration") {
            _state.update { it.copy(durationSeconds = value) }
        }
    }

    override fun eventProperty(property: String, value: Boolean) {
        if (property == "pause") {
            _state.update { it.copy(isPaused = value) }
        }
    }

    private fun setPlaybackOptions() {
        MPVLib.setOptionString("profile", "fast")
        MPVLib.setOptionString("vo", VIDEO_OUTPUT)
        MPVLib.setOptionString("gpu-context", "android")
        MPVLib.setOptionString("opengl-es", "yes")
        MPVLib.setOptionString("hwdec", "mediacodec,mediacodec-copy")
        MPVLib.setOptionString("hwdec-codecs", "h264,hevc,mpeg4,mpeg2video,vp8,vp9,av1")
        MPVLib.setOptionString("ao", "audiotrack,opensles")
        MPVLib.setOptionString("audio-set-media-role", "yes")
        // Mobile devices can't afford mpv's default demuxer cache.
        MPVLib.setOptionString("demuxer-max-bytes", DEMUXER_CACHE_BYTES.toString())
        MPVLib.setOptionString("demuxer-max-back-bytes", DEMUXER_CACHE_BYTES.toString())
        // Stay on the last frame at the end, so the saved position equals the duration and
        // the video counts as watched.
        MPVLib.setOptionString("keep-open", "yes")
    }

    private fun observeProperties() {
        MPVLib.observeProperty("time-pos", MpvFormat.MPV_FORMAT_INT64)
        MPVLib.observeProperty("duration", MpvFormat.MPV_FORMAT_DOUBLE)
        MPVLib.observeProperty("pause", MpvFormat.MPV_FORMAT_FLAG)
        MPVLib.observeProperty("track-list", MpvFormat.MPV_FORMAT_NONE)
        MPVLib.observeProperty("chapter-list", MpvFormat.MPV_FORMAT_NONE)
        MPVLib.observeProperty(AUDIO_ID, MpvFormat.MPV_FORMAT_INT64)
        MPVLib.observeProperty(SUBTITLE_ID, MpvFormat.MPV_FORMAT_INT64)
    }

    private fun readTracks(state: PlaybackState): PlaybackState {
        val audioTracks = mutableListOf<Track>()
        val subtitleTracks = mutableListOf<Track>()
        val count = MPVLib.getPropertyInt("track-list/count") ?: 0
        for (index in 0 until count) {
            // The list can change while it is being read, so a vanished entry is skipped.
            val type = MPVLib.getPropertyString("track-list/$index/type") ?: continue
            val id = MPVLib.getPropertyInt("track-list/$index/id") ?: continue
            val track = Track(
                id = id,
                title = MPVLib.getPropertyString("track-list/$index/title"),
                language = MPVLib.getPropertyString("track-list/$index/lang"),
            )
            when (type) {
                "audio" -> audioTracks += track
                "sub" -> subtitleTracks += track
            }
        }
        return state.copy(audioTracks = audioTracks, subtitleTracks = subtitleTracks)
    }

    private fun readChapters(): List<Chapter> {
        val chapters = mutableListOf<Chapter>()
        val count = MPVLib.getPropertyInt("chapter-list/count") ?: 0
        for (index in 0 until count) {
            // The list can change while it is being read, so a vanished entry is skipped.
            val startSeconds = MPVLib.getPropertyDouble("chapter-list/$index/time") ?: continue
            val title = MPVLib.getPropertyString("chapter-list/$index/title")
                ?.takeIf { it.isNotBlank() && it != UNTITLED_MKV_CHAPTER }
            chapters += Chapter(index, title, startSeconds)
        }
        return chapters
    }

    /** Points fontconfig (used by libass for subtitles) at Android's system fonts. */
    private fun writeFontConfig(file: File, cacheDir: String) {
        val config = """
            <fontconfig>
            <dir>/system/fonts/</dir>
            <dir>/product/fonts/</dir>
            <cachedir>$cacheDir</cachedir>
            <alias><family>serif</family><prefer><family>Noto Serif</family></prefer></alias>
            <alias><family>sans-serif</family><prefer><family>Roboto</family><family>Noto Sans</family></prefer></alias>
            <alias><family>monospace</family><prefer><family>Droid Sans Mono</family></prefer></alias>
            </fontconfig>
        """.trimIndent()
        try {
            file.writeText(config)
        } catch (error: IOException) {
            Log.w(TAG, "Couldn't write fonts.conf; text subtitles may not render", error)
        }
    }

    private companion object {
        const val TAG = "MpvPlayer"
        const val VIDEO_OUTPUT = "gpu"
        const val AUDIO_ID = "current-tracks/audio/id"
        const val SUBTITLE_ID = "current-tracks/sub/id"
        const val DEMUXER_CACHE_BYTES = 64 * 1024 * 1024

        /** The title mpv makes up for Matroska chapters without one. Other formats leave it empty. */
        const val UNTITLED_MKV_CHAPTER = "(unnamed)"
    }
}
