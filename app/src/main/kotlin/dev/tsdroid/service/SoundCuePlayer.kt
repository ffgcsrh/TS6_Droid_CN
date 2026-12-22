package dev.tsdroid.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin

enum class SoundCue(val displayName: String) {
    CONNECTED("连接成功"),
    DISCONNECTED("断开连接"),
    JOIN_CHANNEL("进入频道"),
    LEAVE_CHANNEL("离开频道"),
    MIC_MUTE("静音麦克风"),
    MIC_UNMUTE("取消静音"),
    MESSAGE_RECEIVED("收到聊天消息"),
    POKE_RECEIVED("收到戳人提示"),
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

    @Volatile
    private var messageCuesEnabled: Boolean = true

    fun setMessageCuesEnabled(enabled: Boolean) {
        messageCuesEnabled = enabled
    }

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "SoundCuePlayer").apply { isDaemon = true }
    }

    @Volatile
    private var lastPlayedAt = 0L

    fun play(cue: SoundCue, force: Boolean = false) {
        if (!force && !enabled) return
        val vol = (volumePercent.coerceIn(0, 100)) / 100f
        if (!force && vol <= 0.01f) return
        if (!force) {
            when (cue) {
                SoundCue.CONNECTED, SoundCue.DISCONNECTED,
                SoundCue.JOIN_CHANNEL, SoundCue.LEAVE_CHANNEL,
                -> if (!channelEventsEnabled) return
                SoundCue.MIC_MUTE, SoundCue.MIC_UNMUTE -> if (!muteToggleEnabled) return
                SoundCue.MESSAGE_RECEIVED, SoundCue.POKE_RECEIVED -> if (!messageCuesEnabled) return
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
        }
        val playVol = if (force && vol <= 0.05f) 0.7f else vol

        if (executor.isShutdown) return
        try {
            executor.execute {
                val customFile = customFileFor(context, cue)
                if (customFile.exists() && customFile.length() > 0L) {
                    val played = runCatching {
                        playCustomFile(customFile, playVol)
                    }.onFailure {
                        Log.w(TAG, "Custom cue failed for $cue, falling back to synthesized", it)
                    }.getOrDefault(false)
                    if (played) return@execute
                }
                var track: AudioTrack? = null
                try {
                    val pcm = synthesize(cue, playVol)
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    val format = AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                    track = AudioTrack.Builder()
                        .setAudioAttributes(attrs)
                        .setAudioFormat(format)
                        .setBufferSizeInBytes(pcm.size * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track.write(pcm, 0, pcm.size)
                    track.play()
                    val durationMs = (pcm.size * 1000L) / SAMPLE_RATE
                    Thread.sleep(durationMs + 60L)
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to play cue=$cue", e)
                } finally {
                    track?.let {
                        runCatching { it.stop() }
                        runCatching { it.release() }
                    }
                }
            }
        } catch (_: java.util.concurrent.RejectedExecutionException) {
            // Player was already released.
        }
    }

    private fun playCustomFile(file: File, volume: Float): Boolean {
        val mp = MediaPlayer()
        return try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            mp.setDataSource(file.absolutePath)
            mp.setVolume(volume, volume)
            mp.prepare()
            val durationMs = mp.duration.coerceIn(100, 4000).toLong()
            mp.start()
            Thread.sleep(durationMs + 80L)
            true
        } finally {
            runCatching { mp.stop() }
            runCatching { mp.release() }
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
            SoundCue.MESSAGE_RECEIVED -> listOf(
                ToneNote(660.0, 55, 22),
                ToneNote(880.0, 85, 0),
            )
            SoundCue.POKE_RECEIVED -> listOf(
                ToneNote(880.0, 55, 22),
                ToneNote(1046.0, 55, 22),
                ToneNote(1318.0, 95, 0),
            )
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

    companion object {
        private const val TAG = "SoundCuePlayer"
        private const val SAMPLE_RATE = 24000

        fun customFileFor(context: Context, cue: SoundCue): File {
            val dir = File(context.filesDir, "sound_cues")
            if (!dir.exists()) dir.mkdirs()
            return File(dir, cue.name.lowercase())
        }

        fun hasCustomCue(context: Context, cue: SoundCue): Boolean {
            val f = customFileFor(context, cue)
            return f.exists() && f.length() > 0L
        }

        fun importCustomCue(context: Context, cue: SoundCue, uri: Uri): Boolean = runCatching {
            val dest = customFileFor(context, cue)
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return false
            dest.length() > 0L
        }.getOrDefault(false)

        fun clearCustomCue(context: Context, cue: SoundCue) {
            runCatching { customFileFor(context, cue).delete() }
        }
    }
}
