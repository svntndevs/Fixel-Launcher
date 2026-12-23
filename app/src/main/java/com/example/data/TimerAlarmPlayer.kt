package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Plays an audible alarm sound + vibration pulse on the alarm audio stream when the
 * launcher's Clock Widget countdown timer completes.
 */
class TimerAlarmPlayer(
    private val scope: CoroutineScope
) {
    private var mediaPlayer: MediaPlayer? = null
    private var ringtone: Ringtone? = null
    private var toneGenerator: ToneGenerator? = null
    private var toneJob: Job? = null
    private var vibrator: Vibrator? = null
    private var isPlayingInternal: Boolean = false

    val isPlaying: Boolean
        get() = isPlayingInternal

    fun startAlarm(context: Context, playOneShotPreview: Boolean = false) {
        stopAlarm()
        val appContext = context.applicationContext
        val alarmAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val uri = runCatching {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        }.getOrNull()

        var audioStarted = false

        if (uri != null) {
            audioStarted = runCatching {
                val player = MediaPlayer().apply {
                    setAudioAttributes(alarmAttributes)
                    setDataSource(appContext, uri)
                    isLooping = !playOneShotPreview
                    prepare()
                    if (playOneShotPreview) {
                        setOnCompletionListener {
                            stopAlarm()
                        }
                    }
                    start()
                }
                mediaPlayer = player
                true
            }.getOrDefault(false)

            if (!audioStarted) {
                audioStarted = runCatching {
                    val rt = RingtoneManager.getRingtone(appContext, uri) ?: return@runCatching false
                    rt.audioAttributes = alarmAttributes
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        rt.isLooping = !playOneShotPreview
                    }
                    rt.play()
                    ringtone = rt
                    true
                }.getOrDefault(false)
            }
        }

        if (!audioStarted) {
            runCatching {
                val gen = ToneGenerator(AudioManager.STREAM_ALARM, 92)
                toneGenerator = gen
                toneJob = scope.launch(Dispatchers.Default) {
                    val cycles = if (playOneShotPreview) 2 else 30
                    repeat(cycles) {
                        if (!isActive) return@launch
                        runCatching { gen.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 420) }
                        delay(650L)
                    }
                    if (playOneShotPreview) {
                        stopAlarm()
                    }
                }
                audioStarted = true
            }
        }

        if (!playOneShotPreview) {
            startVibration(appContext)
        }
        isPlayingInternal = audioStarted || vibrator != null
    }

    private fun startVibration(context: Context) {
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vib != null && vib.hasVibrator()) {
                vibrator = vib
                val timings = longArrayOf(0L, 420L, 380L)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib.vibrate(VibrationEffect.createWaveform(timings, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(timings, 0)
                }
            }
        }
    }

    fun stopAlarm() {
        isPlayingInternal = false
        toneJob?.cancel()
        toneJob = null
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null
        runCatching { ringtone?.stop() }
        ringtone = null
        runCatching {
            toneGenerator?.stopTone()
            toneGenerator?.release()
        }
        toneGenerator = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }
}
