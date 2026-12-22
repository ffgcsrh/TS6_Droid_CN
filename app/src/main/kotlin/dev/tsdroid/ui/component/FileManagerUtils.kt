package dev.tsdroid.ui.component

private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "gif", "webp", "bmp")
private val AUDIO_EXTENSIONS = setOf("mp3", "wav", "ogg", "m4a", "aac", "flac", "opus")

internal fun isImageFileName(name: String): Boolean {
    val ext = name.substringAfterLast('.', "").lowercase()
    return ext in IMAGE_EXTENSIONS
}

internal fun isAudioFileName(name: String): Boolean {
    val ext = name.substringAfterLast('.', "").lowercase()
    return ext in AUDIO_EXTENSIONS
}

internal fun sanitizeSharedFileName(raw: String): String {
    val leaf = raw.replace('\\', '/').substringAfterLast('/').replace("\u0000", "").trim()
    return if (leaf.isEmpty() || leaf == "." || leaf == "..") "file" else leaf
}

internal fun isPermissionDeniedError(message: String): Boolean {
    val lower = message.lowercase()
    return lower.contains("insufficient") ||
        lower.contains("permission") ||
        lower.contains("not allowed") ||
        lower.contains("access denied") ||
        lower.contains("b_ft_") ||
        lower.contains("i_ft_") ||
        lower.contains("b_channel_") ||
        message.contains("权限") ||
        message.contains("无权")
}

internal fun formatTransferElapsed(elapsedSec: Long): String {
    val safe = elapsedSec.coerceAtLeast(0L)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}
