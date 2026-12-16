package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.SoundPool
import com.example.R
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AudioSettings

class KarbanAudioManager(context: Context) {

    private val appContext = context.applicationContext

    private var currentSettings: AudioSettings = AudioSettings()
    private var isAppInForeground: Boolean = true

    private var ambientPlayer: MediaPlayer? = null
    private var previewPlayer: MediaPlayer? = null

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val clickSoundId: Int = soundPool.load(appContext, R.raw.sfx_click, 1)
    private val successSoundId: Int = soundPool.load(appContext, R.raw.sfx_success, 1)
    private val warningSoundId: Int = soundPool.load(appContext, R.raw.sfx_warning, 1)
    private val adhanChimeSoundId: Int = soundPool.load(appContext, R.raw.adhan_chime, 1)

    fun updateSettings(settings: AudioSettings) {
        currentSettings = settings
        syncAmbientPlayback()
    }

    fun onForegroundChanged(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (!inForeground) {
            pauseAndReleaseAmbient()
            stopPreview()
        } else {
            syncAmbientPlayback()
        }
    }

    private fun syncAmbientPlayback() {
        if (!isAppInForeground || !currentSettings.ambientEnabled || currentSettings.ambientVolume <= 0.01f) {
            pauseAndReleaseAmbient()
            return
        }

        val vol = perceptualVolume(currentSettings.ambientVolume) * 0.45f
        val player = ambientPlayer
        if (player != null) {
            runCatching {
                player.setVolume(vol, vol)
                if (!player.isPlaying) player.start()
            }
        } else {
            runCatching {
                MediaPlayer.create(appContext, R.raw.ambient_calm)?.apply {
                    isLooping = true
                    setVolume(vol, vol)
                    start()
                    ambientPlayer = this
                }
            }
        }
    }

    private fun pauseAndReleaseAmbient() {
        ambientPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
        ambientPlayer = null
    }

    fun playClick() {
        if (!currentSettings.sfxEnabled || !currentSettings.clickSfxEnabled) return
        val vol = perceptualVolume(currentSettings.sfxVolume) * 0.6f
        if (vol > 0.01f) {
            soundPool.play(clickSoundId, vol, vol, 1, 0, 1f)
        }
    }

    fun playSuccess() {
        if (!currentSettings.sfxEnabled || !currentSettings.successSfxEnabled) return
        val vol = perceptualVolume(currentSettings.sfxVolume)
        if (vol > 0.01f) {
            soundPool.play(successSoundId, vol, vol, 1, 0, 1f)
        }
    }

    fun playWarning() {
        if (!currentSettings.sfxEnabled || !currentSettings.warningSfxEnabled) return
        val vol = perceptualVolume(currentSettings.sfxVolume)
        if (vol > 0.01f) {
            soundPool.play(warningSoundId, vol, vol, 1, 0, 1f)
        }
    }

    fun playAlertPreview(option: AlertSoundOption, volume: Float) {
        stopPreview()
        val vol = perceptualVolume(volume)
        if (option == AlertSoundOption.SILENT || vol <= 0.01f) return

        when (option) {
            AlertSoundOption.SOFT_CHIME -> {
                soundPool.play(successSoundId, vol, vol, 1, 0, 1f)
            }
            AlertSoundOption.ADHAN_CHIME -> {
                soundPool.play(adhanChimeSoundId, vol, vol, 1, 0, 1f)
            }
            AlertSoundOption.SYSTEM_DEFAULT -> {
                runCatching {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    if (uri != null) {
                        previewPlayer = MediaPlayer().apply {
                            setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                    .build()
                            )
                            setDataSource(appContext, uri)
                            setVolume(vol, vol)
                            setOnCompletionListener { mp ->
                                runCatching { mp.release() }
                                if (previewPlayer === mp) previewPlayer = null
                            }
                            prepare()
                            start()
                        }
                    }
                }
            }
            AlertSoundOption.SILENT -> Unit
        }
    }

    fun stopPreview() {
        previewPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        previewPlayer = null
    }

    fun release() {
        pauseAndReleaseAmbient()
        stopPreview()
        runCatching { soundPool.release() }
    }

    private fun perceptualVolume(linear: Float): Float {
        val clamped = linear.coerceIn(0f, 1f)
        return clamped * clamped
    }
}
