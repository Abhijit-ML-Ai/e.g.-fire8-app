package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Plays the bundled original no-copyright Fire8 background soundtrack (res/raw/fire8_anthem.m4a)
 * in a seamless loop at medium volume (40%) while the app is in the foreground.
 *
 * Automatically pauses when the app moves to the background or loses audio focus
 * (calls, videos, Free Fire), and ducks briefly for transient notifications.
 */
object BackgroundMusicPlayer {
    const val MEDIUM_VOLUME = 0.40f
    private const val DUCK_VOLUME = 0.14f
    private const val PREFS_NAME = "fire8_bg_music_prefs"
    private const val KEY_ENABLED = "bg_music_enabled"

    private val _isEnabled = MutableStateFlow(true)
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    @Volatile
    private var prefsLoaded = false

    @Volatile
    private var isHostInForeground = false

    @Volatile
    private var hasAudioFocus = false

    private var mediaPlayer: MediaPlayer? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                setPlayerVolume(MEDIUM_VOLUME)
                if (isHostInForeground && _isEnabled.value) {
                    runCatching {
                        val mp = mediaPlayer
                        if (mp != null && !mp.isPlaying) mp.start()
                    }
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                setPlayerVolume(DUCK_VOLUME)
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                runCatching {
                    val mp = mediaPlayer
                    if (mp != null && mp.isPlaying) mp.pause()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                hasAudioFocus = false
                runCatching {
                    val mp = mediaPlayer
                    if (mp != null && mp.isPlaying) mp.pause()
                }
            }
        }
    }

    fun ensureLoaded(context: Context) {
        if (prefsLoaded) return
        val enabled = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)
        _isEnabled.value = enabled
        prefsLoaded = true
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        prefsLoaded = true
        _isEnabled.value = enabled
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
        if (enabled && isHostInForeground) {
            startIfAllowed(appContext)
        } else {
            pausePlayback()
            abandonAudioFocus()
        }
    }

    fun onHostResume(context: Context) {
        val appContext = context.applicationContext
        ensureLoaded(appContext)
        isHostInForeground = true
        if (_isEnabled.value) {
            startIfAllowed(appContext)
        }
    }

    fun onHostPause() {
        isHostInForeground = false
        pausePlayback()
        abandonAudioFocus()
    }

    fun onHostDestroy() {
        isHostInForeground = false
        abandonAudioFocus()
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    private fun startIfAllowed(appContext: Context) {
        if (!isHostInForeground || !_isEnabled.value) return
        if (!requestAudioFocus(appContext)) return
        runCatching {
            val existing = mediaPlayer
            val mp = if (existing != null) {
                existing
            } else {
                createPlayer(appContext)?.also { mediaPlayer = it } ?: return
            }
            setPlayerVolume(MEDIUM_VOLUME)
            if (!mp.isPlaying) {
                mp.start()
            }
        }
    }

    private fun pausePlayback() {
        runCatching {
            val mp = mediaPlayer
            if (mp != null && mp.isPlaying) {
                mp.pause()
            }
        }
    }

    private fun setPlayerVolume(volume: Float) {
        runCatching {
            val clamped = volume.coerceIn(0f, 1f)
            mediaPlayer?.setVolume(clamped, clamped)
        }
    }

    private fun createPlayer(appContext: Context): MediaPlayer? = runCatching {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val afd = appContext.resources.openRawResourceFd(R.raw.fire8_anthem) ?: return null
        MediaPlayer().apply {
            setAudioAttributes(attrs)
            afd.use {
                setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            isLooping = true
            setVolume(MEDIUM_VOLUME, MEDIUM_VOLUME)
            setOnErrorListener { _, _, _ ->
                runCatching { release() }
                mediaPlayer = null
                true
            }
            prepare()
        }
    }.getOrNull()

    private fun requestAudioFocus(appContext: Context): Boolean {
        val manager = audioManager
            ?: (appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.also { audioManager = it }
            ?: return false

        if (hasAudioFocus) return true

        val granted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                    .also { focusRequest = it }
                manager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                manager.requestAudioFocus(
                    audioFocusListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        }.getOrDefault(false)

        hasAudioFocus = granted
        return granted
    }

    private fun abandonAudioFocus() {
        val manager = audioManager ?: return
        hasAudioFocus = false
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { manager.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                manager.abandonAudioFocus(audioFocusListener)
            }
        }
    }
}
