package dev.tsdroid.ui.component

import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import dev.tsdroid.ui.theme.LocalAppearance
import dev.tsdroid.ui.theme.LocalNightMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun AppBackground() {
    val prefs = LocalAppearance.current
    val dark = LocalNightMode.current
    val wallpaper by produceState<ImageBitmap?>(initialValue = null, key1 = prefs.appWallpaperPath) {
        value = if (prefs.appWallpaperPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                val f = File(prefs.appWallpaperPath)
                if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() }.getOrNull() else null
            }
        } else null
    }
    if (wallpaper != null) {
        val blurModifier = if (prefs.wallpaperBlur > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(prefs.wallpaperBlur.dp)
        } else Modifier
        val dimAlpha = (prefs.wallpaperDim.coerceIn(0, 80)) / 100f
        Box(Modifier.fillMaxSize()) {
            Image(
                bitmap = wallpaper!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(blurModifier)
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background((if (dark) Color.Black else Color.White).copy(alpha = dimAlpha))
            )
        }
    } else if (prefs.themePreset == 1) {
        val topGlow = if (dark) Color(0xFF472512) else Color(0xFFFFD8B8)
        val midSea = if (dark) Color(0xFF0E2A47) else Color(0xFFD9EEF5)
        val deepSea = if (dark) (if (prefs.mode == 3) Color.Black else Color(0xFF071320)) else Color(0xFFF8F5F0)
        val lineTint = if (dark) Color(0xFFFFC38A).copy(alpha = 0.08f) else Color(0xFF1F5F7A).copy(alpha = 0.09f)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to topGlow,
                    0.28f to midSea,
                    1f to deepSea,
                )
            )
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF9E4F).copy(alpha = if (dark) 0.24f else 0.30f), Color.Transparent),
                        center = Offset(size.width * 0.42f, size.height * 0.14f),
                        radius = size.width * 0.65f,
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.42f, size.height * 0.14f),
                )
                val cols = 4
                val step = size.width / cols
                val stroke = Stroke(width = 1.2f)
                for (i in 1 until cols) {
                    val x = step * i
                    drawLine(lineTint, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.2f)
                }
                var y = step
                while (y < size.height) {
                    drawLine(lineTint, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.2f)
                    drawCircle(lineTint, radius = step * 0.13f, center = Offset(step * 1.5f, y), style = stroke)
                    y += step
                }
            }
        }
    } else if (prefs.gradient) {
        val colors = MaterialTheme.colorScheme
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(
            0f to colors.primaryContainer,
            .46f to colors.surface,
            1f to androidx.compose.ui.graphics.lerp(colors.surface, colors.primary, .09f),
        )))
    }
}
