package dev.tsdroid.ui.component

import android.media.MediaPlayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.tsdroid.han.R
import java.io.File
import kotlinx.coroutines.delay

@Composable
fun AudioPreviewDialog(
    fileName: String,
    localFile: File,
    onShareExternal: () -> Unit,
    onDismiss: () -> Unit,
) {
    var isPlaying by remember { mutableStateOf(false) }
    var isReady by remember { mutableStateOf(false) }
    var isSeeking by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(0) }

    val player = remember(localFile.absolutePath) {
        MediaPlayer()
    }

    DisposableEffect(player) {
        var disposed = false
        try {
            player.setDataSource(localFile.absolutePath)
            player.setOnPreparedListener { mp ->
                if (disposed) return@setOnPreparedListener
                runCatching {
                    durationMs = mp.duration.coerceAtLeast(0)
                    isReady = true
                    mp.start()
                    isPlaying = true
                }.onFailure {
                    loadError = "无法开始播放该音频文件"
                    isPlaying = false
                    isReady = false
                }
            }
            player.setOnCompletionListener { mp ->
                if (disposed) return@setOnCompletionListener
                isPlaying = false
                positionMs = 0
                runCatching { mp.seekTo(0) }
            }
            player.setOnErrorListener { _, _, _ ->
                if (disposed) return@setOnErrorListener true
                loadError = "无法解码或播放该音频文件"
                isPlaying = false
                isReady = false
                true
            }
            player.prepareAsync()
        } catch (e: Exception) {
            loadError = "读取音频失败：${e.message ?: "未知错误"}"
        }
        onDispose {
            disposed = true
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
    }

    LaunchedEffect(isPlaying, isReady, isSeeking) {
        while (isPlaying && isReady && !isSeeking) {
            positionMs = runCatching { player.currentPosition }.getOrDefault(positionMs)
            delay(200)
        }
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "音频预览",
        body = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.AudioFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = fileName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (loadError != null) {
                    Text(
                        text = loadError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    val safeDuration = durationMs.coerceAtLeast(1)
                    AppSlider(
                        value = positionMs.coerceIn(0, safeDuration).toFloat(),
                        onValueChange = { next ->
                            isSeeking = true
                            positionMs = next.toInt()
                        },
                        onValueChangeFinished = {
                            if (isReady) {
                                runCatching { player.seekTo(positionMs) }
                            }
                            isSeeking = false
                        },
                        valueRange = 0f..safeDuration.toFloat(),
                        enabled = isReady,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = formatTransferElapsed(positionMs / 1000L),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (isReady) formatTransferElapsed(durationMs / 1000L) else "加载中…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppTonalButton(
                            onClick = {
                                if (!isReady) return@AppTonalButton
                                if (isPlaying) {
                                    runCatching { player.pause() }
                                    isPlaying = false
                                } else {
                                    runCatching { player.start() }
                                    isPlaying = true
                                }
                            },
                            enabled = isReady,
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isPlaying) "暂停" else "播放")
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        dismissButton = {
            AppTextButton(onClick = onShareExternal) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("分享")
            }
        },
        confirmButton = {
            AppTextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}
