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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import dev.tsdroid.data.UiStyle
import dev.tsdroid.han.R
import dev.tsdroid.ui.theme.LocalAppearance
import dev.tsdroid.ui.theme.LocalNeuPalette
import dev.tsdroid.ui.theme.LocalNightMode
import dev.tsdroid.ui.theme.LocalUiStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun AppBackground() {
    val prefs = LocalAppearance.current
    val dark = LocalNightMode.current
    val style = LocalUiStyle.current
    val colors = MaterialTheme.colorScheme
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
        val blurModifier = if (prefs.wallpaperBlur > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(prefs.wallpaperBlur.dp)
        } else Modifier
        val dimAlpha = (prefs.wallpaperDim.coerceIn(0, 80)) / 100f
        val veilTop = if (dark) Color(0xFF071320).copy(alpha = (dimAlpha * 0.72f).coerceIn(0.08f, 0.78f))
            else Color(0xFFFFF8F0).copy(alpha = (dimAlpha * 0.65f).coerceIn(0.06f, 0.72f))
        val veilBottom = if (dark) (if (prefs.mode == 3) Color.Black else Color(0xFF071320)).copy(alpha = (dimAlpha + 0.16f).coerceIn(0.18f, 0.88f))
            else Color(0xFFF8F5F0).copy(alpha = (dimAlpha + 0.12f).coerceIn(0.14f, 0.82f))
        val lineTint = if (dark) Color(0xFFFFC38A).copy(alpha = 0.09f) else Color(0xFF1F5F7A).copy(alpha = 0.08f)
        Box(Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(R.drawable.theme_fatutu_bg),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(blurModifier),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(0f to veilTop, 0.55f to veilTop.copy(alpha = veilTop.alpha * 0.85f), 1f to veilBottom))
            )
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF9E4F).copy(alpha = if (dark) 0.16f else 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.48f, size.height * 0.12f),
                        radius = size.width * 0.62f,
                    ),
                    radius = size.width * 0.62f,
                    center = Offset(size.width * 0.48f, size.height * 0.12f),
                )
                val cols = 4
                val step = size.width / cols
                val stroke = Stroke(width = 1f)
                for (i in 1 until cols) {
                    val x = step * i
                    drawLine(lineTint, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                }
                var y = step
                while (y < size.height) {
                    drawLine(lineTint, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    drawCircle(lineTint, radius = step * 0.12f, center = Offset(step * 1.5f, y), style = stroke)
                    y += step
                }
            }
        }
    } else {
        when (style) {
            UiStyle.ORIGINAL -> {
                if (prefs.gradient) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    0f to colors.primaryContainer,
                                    .46f to colors.surface,
                                    1f to lerp(colors.surface, colors.primary, .09f),
                                )
                            )
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(colors.surface))
                }
            }
            UiStyle.MATERIAL3 -> {
                Box(Modifier.fillMaxSize().background(colors.surface))
            }
            UiStyle.NEUMORPHISM -> {
                val base = LocalNeuPalette.current?.base ?: colors.background
                Box(Modifier.fillMaxSize().background(base))
            }
        }
    }
}
    
