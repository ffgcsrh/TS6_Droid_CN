package dev.tsdroid.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 正式版（release）空实现占位：不包含任何内置主题资源与文案。 */
data class ExclusiveThemeSpec(
    val id: Int,
    val title: String,
    val subtitle: String,
    val quote: String,
    val sessionBadge: String,
    val channelMarker: String,
    val bgRes: Int,
    val chibiRes: Int,
    val udimoRes: Int,
    val accentDot: Color,
    val borderColorsDark: List<Color>,
    val borderColorsLight: List<Color>,
    val navPillDark: List<Color>,
    val navPillLight: List<Color>,
    val dimTintDark: Color,
    val dimTintLight: Color,
    val overlayOptions: List<String>,
) {
    fun hasWaveRipple(overlayStyle: Int): Boolean = false
}

val exclusiveThemes: List<ExclusiveThemeSpec> = emptyList()

fun exclusiveThemeOrNull(preset: Int): ExclusiveThemeSpec? = null

fun isExclusiveTheme(preset: Int): Boolean = false

fun exclusiveColorScheme(preset: Int, dark: Boolean, amoled: Boolean): ColorScheme =
    if (dark) darkColorScheme() else lightColorScheme()

fun exclusiveCardShape(preset: Int, fallbackRadiusDp: Int): Shape =
    RoundedCornerShape(fallbackRadiusDp.dp)

fun exclusiveControlShape(preset: Int, fallback: Shape = CircleShape): Shape = fallback

fun exclusiveSmallShape(preset: Int, fallback: Shape = RoundedCornerShape(10.dp)): Shape = fallback

fun exclusiveSheetShape(preset: Int): Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

fun Modifier.exclusiveBorder(
    preset: Int,
    dark: Boolean,
    shape: Shape,
    enabled: Boolean = true,
    width: Dp = 1.dp,
    alpha: Float = if (dark) 0.65f else 0.78f,
): Modifier = this

fun exclusiveBubbleShape(preset: Int, isMe: Boolean): Shape = RoundedCornerShape(18.dp)

fun exclusiveOverlayShape(preset: Int, overlayStyle: Int): Shape = CircleShape

@Composable
fun ExclusiveChibiPeek(
    preset: Int,
    showChibi: Boolean,
    animate: Boolean,
    size: Dp = 78.dp,
    modifier: Modifier = Modifier,
) = Unit

@Composable
fun ExclusiveOverlayEmblem(
    preset: Int,
    overlayStyle: Int,
    accentColor: Color,
    secondaryColor: Color,
    animate: Boolean,
    modifier: Modifier = Modifier,
) = Unit

@Composable
fun ExclusiveOverlayPreviewBadge(
    preset: Int,
    overlayStyle: Int,
    selected: Boolean,
    animate: Boolean,
    modifier: Modifier = Modifier,
) = Unit

@Composable
fun ExclusiveStyledFab(
    preset: Int,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 42.dp,
) = Unit
