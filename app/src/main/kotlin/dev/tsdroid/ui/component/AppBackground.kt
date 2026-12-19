package dev.tsdroid.ui.component

import android.graphics.BitmapFactory
import android.os.Build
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
import androidx.compose.ui.graphics.asImageBitmap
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
    } else if (prefs.gradient) {
        val colors = MaterialTheme.colorScheme
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(
            0f to colors.primaryContainer,
            .46f to colors.surface,
            1f to androidx.compose.ui.graphics.lerp(colors.surface, colors.primary, .09f),
        )))
    }
}
