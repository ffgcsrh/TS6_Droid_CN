package dev.tsdroid.ui.component

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import dev.tsdroid.ui.theme.LocalAppearance
import dev.tsdroid.ui.theme.LocalNightMode
import java.io.File

@Composable
fun AppBackground() {
    val prefs = LocalAppearance.current
    val dark = LocalNightMode.current
    val wallpaper = remember(prefs.appWallpaperPath) {
        if (prefs.appWallpaperPath.isNotBlank() && File(prefs.appWallpaperPath).exists()) {
            runCatching { BitmapFactory.decodeFile(prefs.appWallpaperPath)?.asImageBitmap() }.getOrNull()
        } else null
    }
    if (wallpaper != null) {
        Box(Modifier.fillMaxSize()) {
            Image(
                bitmap = wallpaper,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background((if (dark) Color.Black else Color.White).copy(alpha = if (dark) 0.36f else 0.28f))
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
