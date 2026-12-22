package dev.tsdroid.ui.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileManagerUtilsTest {
    @Test
    fun detectsImageFilesCaseInsensitive() {
        assertTrue(isImageFileName("photo.PNG"))
        assertTrue(isImageFileName("cat.jpeg"))
        assertTrue(isImageFileName("bg.webp"))
        assertFalse(isImageFileName("voice.mp3"))
        assertFalse(isImageFileName("readme"))
    }

    @Test
    fun detectsAudioFilesCaseInsensitive() {
        assertTrue(isAudioFileName("clip.mp3"))
        assertTrue(isAudioFileName("TS6_20261221.WAV"))
        assertTrue(isAudioFileName("cue.ogg"))
        assertTrue(isAudioFileName("recording.m4a"))
        assertTrue(isAudioFileName("voice.opus"))
        assertFalse(isAudioFileName("image.png"))
        assertFalse(isAudioFileName("notes.txt"))
    }

    @Test
    fun sanitizesSharedFileName() {
        assertEquals("report.pdf", sanitizeSharedFileName("/folder/sub/report.pdf"))
        assertEquals("sound.wav", sanitizeSharedFileName("dir\\sound.wav"))
        assertEquals("file", sanitizeSharedFileName("   "))
        assertEquals("clean.txt", sanitizeSharedFileName("clean\u0000.txt"))
        assertEquals("file", sanitizeSharedFileName("."))
        assertEquals("file", sanitizeSharedFileName(".."))
    }

    @Test
    fun identifiesPermissionDeniedErrors() {
        assertTrue(isPermissionDeniedError("insufficient client permissions"))
        assertTrue(isPermissionDeniedError("failed on i_ft_file_browse_power"))
        assertTrue(isPermissionDeniedError("权限不足"))
        assertFalse(isPermissionDeniedError("connection timed out"))
    }

    @Test
    fun formatsElapsedSeconds() {
        assertEquals("00:00", formatTransferElapsed(-5))
        assertEquals("00:09", formatTransferElapsed(9))
        assertEquals("02:05", formatTransferElapsed(125))
    }
}
