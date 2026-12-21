package dev.tsdroid.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin

enum class SoundCue {
    CONNECTED,
    DISCONNECTED,
    JOIN_CHANNEL,
    LEAVE_CHANNEL,
    MIC_MUTE,
    MIC_UNMUTE,
}

class SoundCuePlayer(private val context: Context) {

    @Volatile
    var enabled: Boolean = true

    @Volatile
    var volumePercent: Int = 70

    @Volatile
    var channelEventsEnabled: Boolean = true

    @Volatile
    var muteToggleEnabled: Boolean = true

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "SoundCuePlayer").apply { isDaemon = true }
    }

    @Volatile
    private var lastPlayedAt = 0L

    fun play(cue: SoundCue) {
        if (!enabled) return
        val vol = (volumePercent.coerceIn(0, 100)) / 100f
        if (vol <= 0.01f) return
        when (cue) {
            SoundCue.CONNECTED, SoundCue.DISCONNECTED,
            SoundCue.JOIN_CHANNEL, SoundCue.LEAVE_CHANNEL,
            -> if (!channelEventsEnabled) return
            SoundCue.MIC_MUTE, SoundCue.MIC_UNMUTE -> if (!muteToggleEnabled) return
        }
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null && audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastPlayedAt < 180L && cue != SoundCue.MIC_MUTE && cue != SoundCue.MIC_UNMUTE) {
            return
        }
        lastPlayedAt = now

        executor.execute {
            runCatching {
                val pcm = synthesize(cue, vol)
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = (pcm.size * 1000L) / SAMPLE_RATE
                Thread.sleep(durationMs + 60L)
                track.stop()
                track.release()
            }.onFailure {
                Log.w(TAG, "Failed to play cue=$cue", it)
            }
        }
    }

    fun release() {
        executor.shutdownNow()
    }

    private data class ToneNote(val freqHz: Double, val durationMs: Int, val gapMs: Int = 18)

    private fun synthesize(cue: SoundCue, volume: Float): ShortArray {
        val notes = when (cue) {
            SoundCue.CONNECTED -> listOf(
                ToneNote(523.25, 70),
                ToneNote(659.25, 75),
                ToneNote(783.99, 130, 0),
            )
            SoundCue.DISCONNECTED -> listOf(
                ToneNote(493.88, 85),
                ToneNote(392.00, 145, 0),
            )
            SoundCue.JOIN_CHANNEL -> listOf(
                ToneNote(587.33, 60),
                ToneNote(880.00, 105, 0),
            )
            SoundCue.LEAVE_CHANNEL -> listOf(
                ToneNote(659.25, 60),
                ToneNote(440.00, 110, 0),
            )
            SoundCue.MIC_MUTE -> listOf(ToneNote(420.0, 52, 0))
            SoundCue.MIC_UNMUTE -> listOf(ToneNote(660.0, 52, 0))
        }
        val totalSamples = notes.sumOf { ((it.durationMs + it.gapMs) * SAMPLE_RATE) / 1000 }
        val out = ShortArray(totalSamples)
        var cursor = 0
        val peak = (volume * 0.42f * Short.MAX_VALUE).toDouble()
        for (note in notes) {
            val toneSamples = (note.durationMs * SAMPLE_RATE) / 1000
            val fadeSamples = (toneSamples * 0.18).toInt().coerceAtLeast(16)
            for (i in 0 until toneSamples) {
                val env = when {
                    i < fadeSamples -> i.toDouble() / fadeSamples
                    i > toneSamples - fadeSamples -> (toneSamples - i).toDouble() / fadeSamples
                    else -> 1.0
                }
                val t = i.toDouble() / SAMPLE_RATE
                val wave = 0.85 * sin(2.0 * PI * note.freqHz * t) +
                    0.15 * sin(4.0 * PI * note.freqHz * t)
                val sample = (wave * env * peak).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                if (cursor + i < out.size) {
                    out[cursor + i] = sample.toShort()
                }
            }
            cursor += toneSamples + (note.gapMs * SAMPLE_RATE) / 1000
        }
        return out
    }

    private companion object {
        const val TAG = "SoundCuePlayer"
        const val SAMPLE_RATE = 24000
    }
}
