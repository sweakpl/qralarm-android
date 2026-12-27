package com.sweak.qralarm.core.ui.sound

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.annotation.RawRes
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Player.COMMAND_SET_VOLUME
import androidx.media3.exoplayer.ExoPlayer
import com.sweak.qralarm.R
import com.sweak.qralarm.core.domain.alarm.Alarm.Ringtone
import com.sweak.qralarm.core.domain.alarm.MAX_VIBRATION_INTENSITY_PERCENTAGE
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.pow
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class AlarmRingtonePlayer(
    private val context: Context,
    private val vibrator: Vibrator
) {
    private val playerScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private var systemDefaultRingtoneLookupJob: Job? = null

    private var player: ExoPlayer? = null

    private var alarmPlaybackListener: Player.Listener? = null
    private var hasFallenBackToBundledRingtone = false

    private var previewPlaybackListener: Player.Listener? = null

    lateinit var volumeIncreaseJob: Job
    lateinit var vibrationJob: Job

    val isVibrationIntensitySupported: Boolean
        get() = vibrator.hasAmplitudeControl()

    private fun initializePlayer() {
        if (player == null) {
            player = ExoPlayer.Builder(context).build()
        }
    }

    suspend fun isSystemDefaultAlarmRingtoneAvailable(): Boolean =
        withContext(Dispatchers.IO) { querySystemDefaultAlarmRingtoneUri() != null }

    fun playAlarmRingtone(ringtone: Ringtone, volumeIncreaseSeconds: Int) {
        cancelSystemDefaultRingtoneLookup()

        when (ringtone) {
            Ringtone.CUSTOM_SOUND -> startAlarmRingtone(
                alarmRingtoneUri = getOriginalAlarmRingtoneUri(Ringtone.GENTLE_GUITAR),
                volumeIncreaseSeconds = volumeIncreaseSeconds
            )

            Ringtone.SYSTEM_DEFAULT -> {
                systemDefaultRingtoneLookupJob = playerScope.launch {
                    startAlarmRingtone(
                        alarmRingtoneUri = lookUpSystemDefaultAlarmRingtoneUri()
                            ?: getOriginalAlarmRingtoneUri(Ringtone.GENTLE_GUITAR),
                        volumeIncreaseSeconds = volumeIncreaseSeconds
                    )
                }
            }

            else -> startAlarmRingtone(
                alarmRingtoneUri = getOriginalAlarmRingtoneUri(ringtone),
                volumeIncreaseSeconds = volumeIncreaseSeconds
            )
        }
    }

    fun playAlarmRingtone(alarmRingtoneUri: Uri, volumeIncreaseSeconds: Int) {
        cancelSystemDefaultRingtoneLookup()
        startAlarmRingtone(alarmRingtoneUri, volumeIncreaseSeconds)
    }

    private fun startAlarmRingtone(alarmRingtoneUri: Uri, volumeIncreaseSeconds: Int) {
        initializePlayer()
        ensureAlarmPlaybackListener()

        player?.apply {
            setMediaItem(MediaItem.fromUri(alarmRingtoneUri))
            repeatMode = Player.REPEAT_MODE_ALL
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_ALARM)
                    .build(),
                false
            )
            playWhenReady = false
            prepare()
        }

        if (player?.isCommandAvailable(COMMAND_SET_VOLUME) == true) {
            if (::volumeIncreaseJob.isInitialized) volumeIncreaseJob.cancel()

            if (volumeIncreaseSeconds > 0) {
                player?.volume = 0f

                val totalMilliseconds = volumeIncreaseSeconds * 1000.0
                val steps = 100
                val perStepDelayMilliseconds = (totalMilliseconds / steps).toLong()
                val power = 2.0 // quadratic ease-in

                volumeIncreaseJob = playerScope.launch {
                    for (i in 0..steps) {
                        val progress = i.toDouble() / steps
                        val scaledVolume = progress.pow(power).toFloat()
                        player?.volume = scaledVolume
                        if (i < steps) delay(perStepDelayMilliseconds.milliseconds)
                    }
                }
            } else {
                player?.volume = 1f
            }
        }

        player?.play()
    }

    private fun ensureAlarmPlaybackListener() {
        if (alarmPlaybackListener != null) return

        alarmPlaybackListener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (hasFallenBackToBundledRingtone) return
                hasFallenBackToBundledRingtone = true

                playAlarmRingtone(
                    alarmRingtoneUri = getOriginalAlarmRingtoneUri(Ringtone.GENTLE_GUITAR),
                    volumeIncreaseSeconds = 0
                )
            }
        }.also { player?.addListener(it) }
    }

    fun playAlarmRingtonePreview(
        ringtone: Ringtone,
        onPreviewCompleted: (hasErrorOccurred: Boolean) -> Unit
    ) {
        cancelSystemDefaultRingtoneLookup()

        when (ringtone) {
            Ringtone.CUSTOM_SOUND -> onPreviewCompleted(true)

            Ringtone.SYSTEM_DEFAULT -> {
                systemDefaultRingtoneLookupJob = playerScope.launch {
                    val systemDefaultUri = lookUpSystemDefaultAlarmRingtoneUri()

                    if (systemDefaultUri == null) {
                        onPreviewCompleted(true)
                    } else {
                        startAlarmRingtonePreview(systemDefaultUri, onPreviewCompleted)
                    }
                }
            }

            else -> startAlarmRingtonePreview(
                getOriginalAlarmRingtoneUri(ringtone),
                onPreviewCompleted
            )
        }
    }

    fun playAlarmRingtonePreview(
        alarmRingtoneUri: Uri,
        onPreviewCompleted: (hasErrorOccurred: Boolean) -> Unit
    ) {
        cancelSystemDefaultRingtoneLookup()
        startAlarmRingtonePreview(alarmRingtoneUri, onPreviewCompleted)
    }

    private fun startAlarmRingtonePreview(
        alarmRingtoneUri: Uri,
        onPreviewCompleted: (hasErrorOccurred: Boolean) -> Unit
    ) {
        initializePlayer()

        previewPlaybackListener?.let { player?.removeListener(it) }

        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    completePreview(hasErrorOccurred = false, onPreviewCompleted)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                completePreview(hasErrorOccurred = true, onPreviewCompleted)
            }
        }
        previewPlaybackListener = listener

        player?.apply {
            setMediaItem(MediaItem.fromUri(alarmRingtoneUri))
            repeatMode = Player.REPEAT_MODE_OFF
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            addListener(listener)
            playWhenReady = true
            prepare()
        }
    }

    private fun completePreview(
        hasErrorOccurred: Boolean,
        onPreviewCompleted: (hasErrorOccurred: Boolean) -> Unit
    ) {
        previewPlaybackListener?.let { player?.removeListener(it) }
        previewPlaybackListener = null

        stop()
        onPreviewCompleted(hasErrorOccurred)
    }

    fun stop() {
        cancelSystemDefaultRingtoneLookup()
        if (::volumeIncreaseJob.isInitialized) volumeIncreaseJob.cancel()
        if (::vibrationJob.isInitialized) vibrationJob.cancel()

        hasFallenBackToBundledRingtone = false

        vibrator.cancel()

        player?.apply {
            stop()
            clearMediaItems()
        }
    }

    fun startVibration(intensityPercentage: Int, delaySeconds: Int) {
        if (::vibrationJob.isInitialized) vibrationJob.cancel()

        vibrationJob = playerScope.launch {
            if (delaySeconds > 0) {
                delay(delaySeconds.seconds)
            }

            while (isActive) {
                vibrateOnce(intensityPercentage)
                delay(2.seconds)
            }
        }
    }

    @Suppress("DEPRECATION")
    fun vibrateOnce(intensityPercentage: Int) {
        val vibrationEffect = VibrationEffect.createWaveform(
            longArrayOf(1000, 1000),
            intArrayOf(
                MAX_VIBRATION_AMPLITUDE * intensityPercentage / MAX_VIBRATION_INTENSITY_PERCENTAGE,
                0
            ),
            -1
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val vibrationAttributes = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_ALARM)
                .build()

            vibrator.vibrate(vibrationEffect, vibrationAttributes)
        } else {
            val vibrationAudioAttributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                .build()
            vibrator.vibrate(vibrationEffect, vibrationAudioAttributes)
        }
    }

    private fun getOriginalAlarmRingtoneUri(ringtone: Ringtone): Uri {
        return ("android.resource://"
                + context.packageName
                + "/"
                + getOriginalRingtoneResourceId(ringtone)).toUri()
    }

    // The query is a binder call that can't be interrupted. Launching it in playerScope rather than
    // with withContext keeps it out of the timeout block, so the timeout only abandons waiting:
    private suspend fun lookUpSystemDefaultAlarmRingtoneUri(): Uri? =
        withTimeoutOrNull(SYSTEM_DEFAULT_RINGTONE_LOOKUP_TIMEOUT) {
            playerScope.async(Dispatchers.IO) { querySystemDefaultAlarmRingtoneUri() }.await()
        }

    private fun querySystemDefaultAlarmRingtoneUri(): Uri? {
        return try {
            RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
        } catch (_: Exception) {
            null
        }
    }

    private fun cancelSystemDefaultRingtoneLookup() {
        systemDefaultRingtoneLookupJob?.cancel()
        systemDefaultRingtoneLookupJob = null
    }

    @RawRes
    private fun getOriginalRingtoneResourceId(ringtone: Ringtone): Int {
        return when (ringtone) {
            Ringtone.GENTLE_GUITAR -> R.raw.gentle_guitar
            Ringtone.KALIMBA -> R.raw.kalimba
            Ringtone.CLASSIC_ALARM -> R.raw.classic_alarm
            Ringtone.ALARM_CLOCK -> R.raw.alarm_clock
            Ringtone.ROOSTER -> R.raw.rooster
            Ringtone.AIR_HORN -> R.raw.air_horn
            Ringtone.SYSTEM_DEFAULT, Ringtone.CUSTOM_SOUND -> -1
        }
    }

    fun onDestroy() {
        playerScope.cancel()
        vibrator.cancel()
        player?.release()
        player = null
        alarmPlaybackListener = null
        previewPlaybackListener = null
    }

    companion object {
        private const val MAX_VIBRATION_AMPLITUDE = 255
        private val SYSTEM_DEFAULT_RINGTONE_LOOKUP_TIMEOUT = 3.seconds
    }
}
