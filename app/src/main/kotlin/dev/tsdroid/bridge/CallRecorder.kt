package dev.tsdroid.bridge

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale

class CallRecorder(private val context: Context) {

    private companion object {
        const val SAMPLE_RATE = 48000
        const val CHANNELS = 1
        const val BITS_PER_SAMPLE = 16
        const val BYTES_PER_SAMPLE = BITS_PER_SAMPLE / 8
        const val WAV_HEADER_SIZE = 44
        const val MAX_LOCAL_FRAMES = 4
        const val DEFAULT_FRAME_SAMPLES = SAMPLE_RATE / 50 // 20ms @ 48kHz = 960
        const val RECORDINGS_DIR_NAME = "TS6_Droid_Recordings"
    }

    private val lock = Any()
    private val localFrames = ArrayDeque<ShortArray>(MAX_LOCAL_FRAMES)

    private var tempFile: File? = null
    private var outputStream: BufferedOutputStream? = null
    private var totalSamples: Long = 0L

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _durationSec = MutableStateFlow(0L)
    val durationSec: StateFlow<Long> = _durationSec.asStateFlow()

    fun start(): Boolean {
        synchronized(lock) {
            if (_isRecording.value) return false
            return try {
                val file = File(context.cacheDir, "ts6_rec_${System.currentTimeMillis()}.wav")
                val out = BufferedOutputStream(FileOutputStream(file))
                out.write(ByteArray(WAV_HEADER_SIZE))
                out.flush()
                tempFile = file
                outputStream = out
                localFrames.clear()
                totalSamples = 0L
                _durationSec.value = 0L
                _isRecording.value = true
                true
            } catch (_: Exception) {
                cleanupStreamsLocked(deleteTemp = true)
                _isRecording.value = false
                _durationSec.value = 0L
                false
            }
        }
    }

    fun offerLocalFrame(frame: ShortArray) {
        synchronized(lock) {
            if (!_isRecording.value || frame.isEmpty()) return
            while (localFrames.size >= MAX_LOCAL_FRAMES) {
                localFrames.pollFirst()
            }
            localFrames.addLast(frame.copyOf())
        }
    }

    fun writePlaybackFrame(remoteFrame: ShortArray?) {
        synchronized(lock) {
            if (!_isRecording.value) return
            val out = outputStream ?: return
            val localFrame = localFrames.pollFirst()
            val frameLen = when {
                remoteFrame != null && localFrame != null -> maxOf(remoteFrame.size, localFrame.size)
                remoteFrame != null -> remoteFrame.size
                localFrame != null -> localFrame.size
                else -> DEFAULT_FRAME_SAMPLES
            }
            if (frameLen <= 0) return

            val bytes = ByteArray(frameLen * BYTES_PER_SAMPLE)
            for (i in 0 until frameLen) {
                val r = if (remoteFrame != null && i < remoteFrame.size) remoteFrame[i].toInt() else 0
                val l = if (localFrame != null && i < localFrame.size) localFrame[i].toInt() else 0
                val mixed = (r + l).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                val idx = i * 2
                bytes[idx] = (mixed.toInt() and 0xFF).toByte()
                bytes[idx + 1] = ((mixed.toInt() ushr 8) and 0xFF).toByte()
            }

            try {
                out.write(bytes)
                totalSamples += frameLen.toLong()
                val sec = totalSamples / SAMPLE_RATE.toLong()
                if (sec != _durationSec.value) {
                    _durationSec.value = sec
                }
            } catch (_: Exception) {
                cleanupStreamsLocked(deleteTemp = true)
                _isRecording.value = false
            }
        }
    }

    fun stop(): String? {
        val fileToFinalize: File
        val recordedSamples: Long
        synchronized(lock) {
            if (!_isRecording.value) return null
            _isRecording.value = false
            localFrames.clear()
            recordedSamples = totalSamples
            val out = outputStream
            val tmp = tempFile
            outputStream = null
            tempFile = null
            try {
                out?.flush()
            } catch (_: Exception) {
            }
            try {
                out?.close()
            } catch (_: Exception) {
            }
            fileToFinalize = tmp ?: return null
        }

        return try {
            val dataBytes = recordedSamples * BYTES_PER_SAMPLE.toLong()
            writeWavHeader(fileToFinalize, dataBytes)
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "TS6_${timestamp}.wav"
            saveFinalRecording(fileToFinalize, fileName)
        } catch (_: Exception) {
            fileToFinalize.delete()
            null
        }
    }

    private fun writeWavHeader(file: File, dataBytes: Long) {
        val safeDataBytes = dataBytes.coerceIn(0L, 0xFFFFFFFFL - 36L)
        val chunkSize = (36L + safeDataBytes).toInt()
        val byteRate = SAMPLE_RATE * CHANNELS * BYTES_PER_SAMPLE
        val blockAlign = (CHANNELS * BYTES_PER_SAMPLE).toShort()

        val header = ByteBuffer.allocate(WAV_HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(chunkSize)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(1.toShort())
        header.putShort(CHANNELS.toShort())
        header.putInt(SAMPLE_RATE)
        header.putInt(byteRate)
        header.putShort(blockAlign)
        header.putShort(BITS_PER_SAMPLE.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(safeDataBytes.toInt())

        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(0L)
            raf.write(header.array())
        }
    }

    private fun saveFinalRecording(source: File, fileName: String): String? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/$RECORDINGS_DIR_NAME"
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "audio/wav")
                put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: run {
                    source.delete()
                    return null
                }
            try {
                resolver.openOutputStream(uri)?.use { dst ->
                    FileInputStream(source).use { src ->
                        src.copyTo(dst)
                    }
                } ?: run {
                    resolver.delete(uri, null, null)
                    source.delete()
                    return null
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                source.delete()
                "Download/$RECORDINGS_DIR_NAME/$fileName"
            } catch (_: Exception) {
                resolver.delete(uri, null, null)
                source.delete()
                null
            }
        } else {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
            if (!baseDir.exists()) baseDir.mkdirs()
            val target = File(baseDir, fileName)
            try {
                FileInputStream(source).use { src ->
                    FileOutputStream(target).use { dst ->
                        src.copyTo(dst)
                    }
                }
                source.delete()
                target.absolutePath
            } catch (_: Exception) {
                target.delete()
                source.delete()
                null
            }
        }
    }

    private fun cleanupStreamsLocked(deleteTemp: Boolean) {
        try {
            outputStream?.close()
        } catch (_: Exception) {
        }
        outputStream = null
        if (deleteTemp) {
            tempFile?.delete()
        }
        tempFile = null
        localFrames.clear()
    }
}
