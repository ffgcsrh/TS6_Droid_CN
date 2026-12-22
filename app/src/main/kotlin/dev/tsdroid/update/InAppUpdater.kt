package dev.tsdroid.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object InAppUpdater {
    private const val TAG = "InAppUpdater"

    enum class DownloadState {
        IDLE, DOWNLOADING, DONE, FAILED
    }

    data class DownloadProgress(
        val state: DownloadState = DownloadState.IDLE,
        val progress: Float = 0f,
        val error: String? = null,
    ) {
        companion object {
            /** Sentinel for "total size unknown" (chunked transfer). */
            const val UNKNOWN_PROGRESS = -1f
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        downloadUrl: String,
        fileName: String = "update.apk",
        onProgress: (DownloadProgress) -> Unit = {},
    ): Boolean = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            onProgress(DownloadProgress(DownloadState.DOWNLOADING, 0f))

            val safeName = dev.tsdroid.ui.component.sanitizeSharedFileName(fileName)
            val cacheDir = File(context.cacheDir, "updates").also { it.mkdirs() }
            val apkFile = File(cacheDir, safeName)

            val url = URL(downloadUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 60000
            }

            val totalSize = conn.contentLengthLong
            var downloaded = 0L

            conn.inputStream.use { input ->
                FileOutputStream(apkFile).use { output ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        downloaded += bytesRead
                        val progress = if (totalSize > 0) {
                            (downloaded.toFloat() / totalSize).coerceIn(0f, 1f)
                        } else {
                            DownloadProgress.UNKNOWN_PROGRESS
                        }
                        onProgress(DownloadProgress(DownloadState.DOWNLOADING, progress))
                    }
                }
            }

            onProgress(DownloadProgress(DownloadState.DOWNLOADING, 1f))

            installApk(context, apkFile)

            onProgress(DownloadProgress(DownloadState.DONE))
            true
        } catch (e: Exception) {
            Log.e(TAG, "Download/install failed", e)
            onProgress(DownloadProgress(DownloadState.FAILED, error = e.message ?: "下载失败"))
            false
        } finally {
            conn?.disconnect()
        }
    }

    private fun installApk(context: Context, apkFile: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            clipData = android.content.ClipData.newRawUri(apkFile.name, uri)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    fun clearCache(context: Context) {
        val cacheDir = File(context.cacheDir, "updates")
        if (cacheDir.exists()) {
            cacheDir.listFiles()?.forEach { it.delete() }
        }
    }
}
