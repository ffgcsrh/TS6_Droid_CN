package dev.tsdroid.ui.screen

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tsdroid.data.UiStyle
import dev.tsdroid.han.R
import dev.tsdroid.ui.icon.AppIcons
import dev.tsdroid.ui.theme.LocalNightMode
import dev.tsdroid.ui.theme.exclusiveCardShape
import dev.tsdroid.ui.theme.exclusiveThemeOrNull
import dev.tsdroid.ui.theme.parseHexColorOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
internal fun ThemeMiniPreview(
    radiusDp: Int,
    useGradient: Boolean,
    useLiquid: Boolean,
    wallpaperPath: String,
    wallpaperDim: Int,
    wallpaperBlur: Int,
    uiOpacity: Int,
    cardBorder: Boolean,
    sessionAccentFill: Boolean,
    isSeaPuzzle: Boolean = false,
    themePreset: Int = if (isSeaPuzzle) 1 else 0,
    uiStyle: UiStyle = UiStyle.ORIGINAL,
    m3OutlinedCards: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val exclusive = exclusiveThemeOrNull(themePreset)
    val cardCorner = if (exclusive != null) exclusiveCardShape(themePreset, (radiusDp * 0.62f).toInt()) else RoundedCornerShape((radiusDp * 0.62f).coerceIn(8f, 18f).dp)
    val outerShape = RoundedCornerShape(24.dp)
    val colors = MaterialTheme.colorScheme
    val alpha = (uiOpacity / 100f).coerceIn(0f, 1f)
    val bgTop = if (useGradient) colors.primaryContainer else colors.background
    val bgBottom = colors.background
    val cardBg = (if (useLiquid) colors.surfaceContainer else colors.surfaceContainerHigh).copy(alpha = alpha)
    val sessionBg = if (sessionAccentFill) colors.primaryContainer.copy(alpha = alpha) else cardBg
    val sessionInk = if (sessionAccentFill) colors.onPrimaryContainer else colors.onSurface
    val cardStroke = when {
        exclusive != null && cardBorder -> Modifier.border(0.9.dp, Brush.linearGradient(exclusive.borderColorsDark.map { it.copy(alpha = 0.75f) }), cardCorner)
        uiStyle == UiStyle.MATERIAL3 -> if (m3OutlinedCards) Modifier.border(0.9.dp, colors.outlineVariant, cardCorner) else Modifier
        uiStyle == UiStyle.NEUMORPHISM -> Modifier.border(0.8.dp, Color.White.copy(alpha = 0.22f), cardCorner)
        !cardBorder -> Modifier
        else -> Modifier.border(0.8.dp, if (useLiquid) Color.White.copy(alpha = 0.35f) else colors.outlineVariant.copy(alpha = 0.65f), cardCorner)
    }
    val wallBitmap by produceState<Bitmap?>(initialValue = null, wallpaperPath) {
        value = if (wallpaperPath.isBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val f = File(wallpaperPath)
                if (!f.exists()) return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(f.absolutePath, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 480 || bounds.outHeight / sample > 720) sample *= 2
                BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
            }.getOrNull()
        }
    }

    Box(
        modifier = modifier
            .size(width = 152.dp, height = 248.dp)
            .clip(outerShape)
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom, bgBottom)))
            .border(1.dp, colors.outlineVariant, outerShape)
    ) {
        wallBitmap?.let { bmp ->
            val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && wallpaperBlur > 0) {
                Modifier.blur((wallpaperBlur * 0.45f).dp)
            } else Modifier
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(blurMod)
            )
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = (wallpaperDim / 100f).coerceIn(0f, 0.8f)))
            )
        }
        if (wallBitmap == null && exclusive != null) {
            val dark = LocalNightMode.current
            val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && wallpaperBlur > 0) {
                Modifier.blur((wallpaperBlur * 0.45f).dp)
            } else Modifier
            Image(
                painter = painterResource(exclusive.bgRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(blurMod)
            )
            Box(
                Modifier.fillMaxSize().background(
                   (if (dark) exclusive.dimTintDark else exclusive.dimTintLight).copy(alpha = (wallpaperDim / 100f).coerceIn(0f, 0.8f)) 
                )
            )
        }
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(width = 58.dp, height = 10.dp).clip(CircleShape).background(colors.onSurface.copy(alpha = 0.78f)))
                Box(Modifier.size(20.dp).clip(CircleShape).background(cardBg))
            }
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier.fillMaxWidth().clip(cardCorner).background(sessionBg).then(cardStroke).padding(9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(Modifier.size(width = 46.dp, height = 6.dp).clip(CircleShape).background(sessionInk.copy(alpha = 0.65f)))
                Box(Modifier.size(width = 76.dp, height = 9.dp).clip(CircleShape).background(sessionInk.copy(alpha = 0.9f)))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.weight(1f).height(14.dp).clip(CircleShape).background(colors.primary))
                    Box(Modifier.size(width = 20.dp, height = 14.dp).clip(CircleShape).background(sessionInk.copy(alpha = 0.18f)))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().clip(cardCorner).background(cardBg).then(cardStroke).padding(horizontal = 9.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(Modifier.size(20.dp).clip(CircleShape).background(colors.primary.copy(alpha = 0.85f)))
                Box(Modifier.weight(1f).height(7.dp).clip(CircleShape).background(colors.onSurface.copy(alpha = 0.48f)))
                Box(Modifier.size(width = 24.dp, height = 14.dp).clip(CircleShape).background(colors.secondaryContainer))
            }
            Spacer(Modifier.weight(1f))
        if (uiStyle == UiStyle.MATERIAL3) {
            Box(Modifier.align(Alignment.End).padding(bottom = 6.dp).size(18.dp).clip(RoundedCornerShape(6.dp)).background(colors.primaryContainer))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(cardBg).padding(horizontal = 12.dp, vertical = 5.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Box(Modifier.size(width = 28.dp, height = 12.dp).clip(CircleShape).background(colors.secondaryContainer))
                Box(Modifier.size(width = 20.dp, height = 12.dp).clip(CircleShape).background(colors.onSurface.copy(alpha = 0.14f)))
            }
        } else {
            Row(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(CircleShape)
                    .background(cardBg)
                    .then(if (cardBorder) Modifier.border(0.7.dp, if (useLiquid) Color.White.copy(alpha = 0.4f) else colors.outlineVariant, CircleShape) else Modifier)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(Modifier.size(width = 40.dp, height = 18.dp).clip(CircleShape).background(colors.primary))
                Box(Modifier.size(width = 40.dp, height = 18.dp).clip(CircleShape).background(colors.onSurface.copy(alpha = 0.14f)))
            }
        }
    }
}
}

@Composable
internal fun VisualColorPickerDialog(
    initialColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit,
) {
    val initHsv = remember(initialColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialColor.toArgb(), it) }
    }
    var hue by remember { mutableStateOf(initHsv[0]) }
    var sat by remember { mutableStateOf(initHsv[1].coerceAtLeast(0.15f)) }
    var value by remember { mutableStateOf(initHsv[2].coerceAtLeast(0.3f)) }
    var showHexInput by remember { mutableStateOf(false) }
    var hexText by remember { mutableStateOf("#%06X".format(initialColor.toArgb() and 0xFFFFFF)) }
    val currentColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("自定义主题色") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(currentColor)
                            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    )
                    Text("拖动下面滑条挑选喜欢的颜色", style = MaterialTheme.typography.bodySmall)
                }
                Text("色相（选颜色）", style = MaterialTheme.typography.labelMedium)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                            )
                        )
                )
                Slider(value = hue, onValueChange = { hue = it }, valueRange = 0f..360f)
                Text("浓淡", style = MaterialTheme.typography.labelMedium)
                Slider(value = sat, onValueChange = { sat = it }, valueRange = 0f..1f)
                Text("明暗", style = MaterialTheme.typography.labelMedium)
                Slider(value = value, onValueChange = { value = it }, valueRange = 0.2f..1f)

                TextButton(onClick = {
                    if (!showHexInput) hexText = "#%06X".format(currentColor.toArgb() and 0xFFFFFF)
                    showHexInput = !showHexInput
                }) {
                    Text(if (showHexInput) "收起高级色号" else "高级：输入色号")
                }
                if (showHexInput) {
                    val parsed = parseHexColorOrNull(hexText)
                    OutlinedTextField(
                        value = hexText,
                        onValueChange = {
                            hexText = it
                            val p = parseHexColorOrNull(it)
                            if (p != null) {
                                val hsv = FloatArray(3)
                                AndroidColor.colorToHSV(p.toArgb(), hsv)
                                hue = hsv[0]; sat = hsv[1]; value = hsv[2]
                            }
                        },
                        singleLine = true,
                        label = { Text("色号（如 #FF69B4）") },
                        isError = parsed == null
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(currentColor) }) { Text("应用") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
internal fun TriToneAccentBall(
    seed: Color,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val ring = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(42.dp)
            .semantics { this.contentDescription = contentDescription }
            .clip(CircleShape)
            .then(if (selected) Modifier.border(2.5.dp, ring, CircleShape) else Modifier)
            .padding(if (selected) 3.dp else 0.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize().clip(CircleShape)) {
            drawArc(seed.copy(alpha = 0.72f), 180f, 180f, true, Offset.Zero, Size(size.width, size.height))
            drawArc(seed.copy(alpha = 0.35f), 0f, 180f, true, Offset.Zero, Size(size.width, size.height))
            drawCircle(seed, radius = size.minDimension * 0.24f)
        }
        if (selected) {
            Icon(AppIcons.Confirm, null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

internal fun saveScaledImageAndExtractSeed(
    context: Context,
    uri: Uri,
    fileName: String,
    extractSeed: Boolean,
): Pair<String, String?>? = runCatching {
    val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
    val maxDim = 1600
    var sample = 1
    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts) ?: return@runCatching null
    val outFile = File(context.filesDir, fileName)
    FileOutputStream(outFile).use { fos ->
        bmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
    }
    val seedHex = if (extractSeed) extractVibrantHex(bmp) else null
    bmp.recycle()
    outFile.absolutePath to seedHex
}.getOrNull()

internal fun extractVibrantHex(bitmap: Bitmap): String {
    val thumb = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
    var bestColor = AndroidColor.rgb(41, 98, 255)
    var bestScore = -1f
    val hsv = FloatArray(3)
    for (y in 0 until thumb.height) {
        for (x in 0 until thumb.width) {
            val c = thumb.getPixel(x, y)
            AndroidColor.colorToHSV(c, hsv)
            val score = hsv[1] * (1f - kotlin.math.abs(hsv[2] - 0.55f))
            if (score > bestScore && hsv[2] in 0.15f..0.92f) {
                bestScore = score
                bestColor = c
            }
        }
    }
    if (thumb !== bitmap) thumb.recycle()
    return "#%06X".format(bestColor and 0xFFFFFF)
}
