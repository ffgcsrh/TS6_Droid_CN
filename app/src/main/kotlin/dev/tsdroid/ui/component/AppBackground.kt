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
import dev.tsdroid.ui.theme.exclusiveThemeOrNull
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
    } else if (exclusiveThemeOrNull(prefs.themePreset) != null) {
        val spec = exclusiveThemeOrNull(prefs.themePreset)!!
        val blurModifier = if (prefs.wallpaperBlur > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(prefs.wallpaperBlur.dp)
        } else Modifier
        val dimAlpha = (prefs.wallpaperDim.coerceIn(0, 80)) / 100f
        val baseTint = if (dark) spec.dimTintDark else spec.dimTintLight
        val veilTop = baseTint.copy(alpha = (dimAlpha * 0.72f).coerceIn(0f, 0.78f))
        val veilBottom = (if (dark && prefs.mode == 3) Color.Black else baseTint).copy(alpha = (dimAlpha + 0.10f).coerceIn(0f, 0.86f))
        Box(Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(spec.bgRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(blurModifier),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(0f to veilTop, 0.55f to veilTop.copy(alpha = veilTop.alpha * 0.85f), 1f to veilBottom))
            )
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
