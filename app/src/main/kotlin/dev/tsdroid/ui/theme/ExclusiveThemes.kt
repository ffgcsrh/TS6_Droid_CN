package dev.tsdroid.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tsdroid.han.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
    fun hasWaveRipple(overlayStyle: Int): Boolean = when (id) {
        1 -> true
        3 -> overlayStyle == 1 || overlayStyle == 3
        else -> false
    }
}

val exclusiveThemes: List<ExclusiveThemeSpec> = listOf(
    ExclusiveThemeSpec(
        id = 1,
        title = "图图石子",
        subtitle = "壳中海 · 原皮",
        quote = "「这片海很小，一枚贝壳就能承载」",
        sessionBadge = "航海星图",
        channelMarker = "▲",
        bgRes = R.drawable.theme_fatutu_orig_bg,
        chibiRes = R.drawable.chibi_fatutu_orig,
        udimoRes = R.drawable.udimo_fatutu,
        accentDot = Color(0xFFDFC896),
        borderColorsDark = listOf(Color(0xFFDFC896), Color(0xFF62B8C6)),
        borderColorsLight = listOf(Color(0xFFB38B40), Color(0xFF2E8596)),
        navPillDark = listOf(Color(0xFF1A5B6E), Color(0xFF2E8596)),
        navPillLight = listOf(Color(0xFF1B6478), Color(0xFF3E9AB0)),
        dimTintDark = Color(0xFF071B24),
        dimTintLight = Color(0xFFF3EFE6),
        overlayOptions = listOf("船舵罗盘环", "浮光海贝环"),
    ),
    ExclusiveThemeSpec(
        id = 2,
        title = "图图石子",
        subtitle = "故梦罅隙间",
        quote = "「落日与绳网之间，拼起失散的潮声」",
        sessionBadge = "暮潮拼图",
        channelMarker = "❖",
        bgRes = R.drawable.theme_fatutu_dream_bg,
        chibiRes = R.drawable.chibi_fatutu_dream,
        udimoRes = R.drawable.udimo_fatutu,
        accentDot = Color(0xFFFF9E4F),
        borderColorsDark = listOf(Color(0xFFFFB478), Color(0xFF7CC7D6)),
        borderColorsLight = listOf(Color(0xFFE07A2F), Color(0xFF53A3B5)),
        navPillDark = listOf(Color(0xFFC85A1E), Color(0xFFFF9E4F)),
        navPillLight = listOf(Color(0xFFE07A2F), Color(0xFFFFB478)),
        dimTintDark = Color(0xFF131926),
        dimTintLight = Color(0xFFF9EFE4),
        overlayOptions = listOf("缺口落日拼图徽", "斜纹绳网浮球", "暮潮双弧浮标", "椰网三灯星轨"),
    ),
    ExclusiveThemeSpec(
        id = 3,
        title = "图图石子",
        subtitle = "曲线的居所",
        quote = "「直线属于人类，曲线属于高迪与海洋」",
        sessionBadge = "巴特略拱廊",
        channelMarker = "◠",
        bgRes = R.drawable.theme_fatutu_batllo_bg,
        chibiRes = R.drawable.chibi_fatutu_batllo,
        udimoRes = R.drawable.udimo_fatutu,
        accentDot = Color(0xFF44C4D3),
        borderColorsDark = listOf(Color(0xFF44C4D3), Color(0xFFE8BE67)),
        borderColorsLight = listOf(Color(0xFF1B7FA8), Color(0xFFC99B3B)),
        navPillDark = listOf(Color(0xFF135E82), Color(0xFF33A9BF)),
        navPillLight = listOf(Color(0xFF1B7FA8), Color(0xFF44C4D3)),
        dimTintDark = Color(0xFF091B29),
        dimTintLight = Color(0xFFEAF6FA),
        overlayOptions = listOf("高迪彩绘琉璃窗", "巴特略海浪蝠鲼", "Discovery 取景镜", "海洋脊骨流线环"),
    ),
    ExclusiveThemeSpec(
        id = 4,
        title = "37",
        subtitle = "线与数 · 爱琴海",
        quote = "「在众多六星之间，她是闪亮的黄金」",
        sessionBadge = "柏拉图公理",
        channelMarker = "◈",
        bgRes = R.drawable.theme_37_geo_bg,
        chibiRes = R.drawable.chibi_37_geo,
        udimoRes = R.drawable.udimo_37,
        accentDot = Color(0xFF5FAFD6),
        borderColorsDark = listOf(Color(0xFF7CC8EC), Color(0xFFD5B46C)),
        borderColorsLight = listOf(Color(0xFF2D769E), Color(0xFFB59044)),
        navPillDark = listOf(Color(0xFF245F82), Color(0xFF4FA0C9)),
        navPillLight = listOf(Color(0xFF2D769E), Color(0xFF6BB5DB)),
        dimTintDark = Color(0xFF0B1924),
        dimTintLight = Color(0xFFF4EFE3),
        overlayOptions = listOf("正六边形星盘", "八面体菱晶投影", "黄金八角几何徽"),
    ),
)

fun exclusiveThemeOrNull(preset: Int): ExclusiveThemeSpec? =
    exclusiveThemes.firstOrNull { it.id == preset }

fun isExclusiveTheme(preset: Int): Boolean = preset in 1..4

fun exclusiveColorScheme(preset: Int, dark: Boolean, amoled: Boolean): ColorScheme = when (preset) {
    1 -> if (dark) darkColorScheme(
        primary = Color(0xFFDFC896),
        onPrimary = Color(0xFF2B210B),
        primaryContainer = Color(0xFF133E4D),
        onPrimaryContainer = Color(0xFFF6E7C1),
        secondary = Color(0xFF62B8C6),
        onSecondary = Color(0xFF04272E),
        secondaryContainer = Color(0xFF0E3540),
        onSecondaryContainer = Color(0xFFC4EEF5),
        tertiary = Color(0xFFF0A77E),
        onTertiary = Color(0xFF3A1806),
        tertiaryContainer = Color(0xFF4E2610),
        onTertiaryContainer = Color(0xFFFFDCC8),
        background = if (amoled) Color.Black else Color(0xFF071921),
        onBackground = Color(0xFFECEAE2),
        surface = if (amoled) Color.Black else Color(0xFF081D26),
        onSurface = Color(0xFFECEAE2),
        surfaceVariant = Color(0xFF15313D),
        onSurfaceVariant = Color(0xFFB5CBD2),
        surfaceContainerLowest = if (amoled) Color.Black else Color(0xFF051319),
        surfaceContainerLow = if (amoled) Color(0xFF071319) else Color(0xFF0C232E),
        surfaceContainer = if (amoled) Color(0xFF0B1C24) else Color(0xFF102C38),
        surfaceContainerHigh = if (amoled) Color(0xFF102530) else Color(0xFF163745),
        surfaceContainerHighest = if (amoled) Color(0xFF16313E) else Color(0xFF1D4353),
        outline = Color(0xFF6D8C96),
        outlineVariant = Color(0xFF284B57),
    ) else lightColorScheme(
        primary = Color(0xFF186073),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFCBEBF2),
        onPrimaryContainer = Color(0xFF072B36),
        secondary = Color(0xFF9C7630),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFF5E6C4),
        onSecondaryContainer = Color(0xFF332305),
        tertiary = Color(0xFFC26438),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDFD0),
        onTertiaryContainer = Color(0xFF3D1705),
        background = Color(0xFFF5F2EA),
        onBackground = Color(0xFF132229),
        surface = Color(0xFFF5F2EA),
        onSurface = Color(0xFF132229),
        surfaceVariant = Color(0xFFDFEAEB),
        onSurfaceVariant = Color(0xFF3D5259),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF1EDE2),
        surfaceContainer = Color(0xFFEBE6D9),
        surfaceContainerHigh = Color(0xFFE4DFD0),
        surfaceContainerHighest = Color(0xFFDDD7C6),
        outline = Color(0xFF6C8188),
        outlineVariant = Color(0xFFC4D1D4),
    )

    2 -> if (dark) darkColorScheme(
        primary = Color(0xFFFFA961),
        onPrimary = Color(0xFF3B1902),
        primaryContainer = Color(0xFF5A2A0E),
        onPrimaryContainer = Color(0xFFFFDEC2),
        secondary = Color(0xFF7CC7D6),
        onSecondary = Color(0xFF062730),
        secondaryContainer = Color(0xFF173D4A),
        onSecondaryContainer = Color(0xFFC6EFF7),
        tertiary = Color(0xFFF4CE86),
        onTertiary = Color(0xFF362505),
        tertiaryContainer = Color(0xFF4F380C),
        onTertiaryContainer = Color(0xFFFFECC6),
        background = if (amoled) Color.Black else Color(0xFF111622),
        onBackground = Color(0xFFF4EAE0),
        surface = if (amoled) Color.Black else Color(0xFF141B29),
        onSurface = Color(0xFFF4EAE0),
        surfaceVariant = Color(0xFF282E3E),
        onSurfaceVariant = Color(0xFFC9C2BA),
        surfaceContainerLowest = if (amoled) Color.Black else Color(0xFF0C101A),
        surfaceContainerLow = if (amoled) Color(0xFF0D111C) else Color(0xFF1A2130),
        surfaceContainer = if (amoled) Color(0xFF131926) else Color(0xFF202839),
        surfaceContainerHigh = if (amoled) Color(0xFF192131) else Color(0xFF283145),
        surfaceContainerHighest = if (amoled) Color(0xFF212B3E) else Color(0xFF313C52),
        outline = Color(0xFF8C847E),
        outlineVariant = Color(0xFF3D4454),
    ) else lightColorScheme(
        primary = Color(0xFFD16622),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDFC7),
        onPrimaryContainer = Color(0xFF401902),
        secondary = Color(0xFF27778A),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFC8ECF5),
        onSecondaryContainer = Color(0xFF062831),
        tertiary = Color(0xFFA6782B),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFBE7C0),
        onTertiaryContainer = Color(0xFF362203),
        background = Color(0xFFFCF4EC),
        onBackground = Color(0xFF231B15),
        surface = Color(0xFFFCF4EC),
        onSurface = Color(0xFF231B15),
        surfaceVariant = Color(0xFFF0E2D6),
        onSurfaceVariant = Color(0xFF5A4B40),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF8EDE3),
        surfaceContainer = Color(0xFFF2E4D8),
        surfaceContainerHigh = Color(0xFFEBDACC),
        surfaceContainerHighest = Color(0xFFE4D0C0),
        outline = Color(0xFF8A7A6E),
        outlineVariant = Color(0xFFD8C6B8),
    )

    3 -> if (dark) darkColorScheme(
        primary = Color(0xFF4FD0DE),
        onPrimary = Color(0xFF03282E),
        primaryContainer = Color(0xFF0F4C63),
        onPrimaryContainer = Color(0xFFC2F5FA),
        secondary = Color(0xFFE8BE67),
        onSecondary = Color(0xFF332303),
        secondaryContainer = Color(0xFF4D370A),
        onSecondaryContainer = Color(0xFFFFEAB8),
        tertiary = Color(0xFF7FA6F0),
        onTertiary = Color(0xFF0B224D),
        tertiaryContainer = Color(0xFF1A3A75),
        onTertiaryContainer = Color(0xFFD8E6FF),
        background = if (amoled) Color.Black else Color(0xFF071826),
        onBackground = Color(0xFFE8F2F7),
        surface = if (amoled) Color.Black else Color(0xFF0A1E2E),
        onSurface = Color(0xFFE8F2F7),
        surfaceVariant = Color(0xFF173347),
        onSurfaceVariant = Color(0xFFB0C9D9),
        surfaceContainerLowest = if (amoled) Color.Black else Color(0xFF05111C),
        surfaceContainerLow = if (amoled) Color(0xFF071623) else Color(0xFF0E2538),
        surfaceContainer = if (amoled) Color(0xFF0C1E2E) else Color(0xFF132E44),
        surfaceContainerHigh = if (amoled) Color(0xFF12283C) else Color(0xFF1A3952),
        surfaceContainerHighest = if (amoled) Color(0xFF18334C) else Color(0xFF214563),
        outline = Color(0xFF6B8DA3),
        outlineVariant = Color(0xFF244861),
    ) else lightColorScheme(
        primary = Color(0xFF147299),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC5EEFA),
        onPrimaryContainer = Color(0xFF04293A),
        secondary = Color(0xFFA67C24),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFFBE9BE),
        onSecondaryContainer = Color(0xFF332203),
        tertiary = Color(0xFF3360B5),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFD9E6FF),
        onTertiaryContainer = Color(0xFF0B224D),
        background = Color(0xFFEEF7FA),
        onBackground = Color(0xFF0F222E),
        surface = Color(0xFFEEF7FA),
        onSurface = Color(0xFF0F222E),
        surfaceVariant = Color(0xFFD8EAF0),
        onSurfaceVariant = Color(0xFF395261),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFE7F2F7),
        surfaceContainer = Color(0xFFDFEDF3),
        surfaceContainerHigh = Color(0xFFD6E7EE),
        surfaceContainerHighest = Color(0xFFCDE1EA),
        outline = Color(0xFF658191),
        outlineVariant = Color(0xFFB8CFD9),
    )

    else -> if (dark) darkColorScheme(
        primary = Color(0xFF7CC8EC),
        onPrimary = Color(0xFF062536),
        primaryContainer = Color(0xFF184863),
        onPrimaryContainer = Color(0xFFD2F0FF),
        secondary = Color(0xFFD5B46C),
        onSecondary = Color(0xFF2E2206),
        secondaryContainer = Color(0xFF47350E),
        onSecondaryContainer = Color(0xFFF7E5B7),
        tertiary = Color(0xFF9AC5D8),
        onTertiary = Color(0xFF0C2630),
        tertiaryContainer = Color(0xFF20414E),
        onTertiaryContainer = Color(0xFFD7EEF7),
        background = if (amoled) Color.Black else Color(0xFF0B1620),
        onBackground = Color(0xFFECECE6),
        surface = if (amoled) Color.Black else Color(0xFF0E1B27),
        onSurface = Color(0xFFECECE6),
        surfaceVariant = Color(0xFF1F303F),
        onSurfaceVariant = Color(0xFFB8C7D1),
        surfaceContainerLowest = if (amoled) Color.Black else Color(0xFF071018),
        surfaceContainerLow = if (amoled) Color(0xFF0A141E) else Color(0xFF122230),
        surfaceContainer = if (amoled) Color(0xFF0F1B28) else Color(0xFF172A3A),
        surfaceContainerHigh = if (amoled) Color(0xFF152434) else Color(0xFF1E3346),
        surfaceContainerHighest = if (amoled) Color(0xFF1C2E42) else Color(0xFF263E54),
        outline = Color(0xFF788F9E),
        outlineVariant = Color(0xFF2D4354),
    ) else lightColorScheme(
        primary = Color(0xFF286F96),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFCDEAF8),
        onPrimaryContainer = Color(0xFF072638),
        secondary = Color(0xFF997732),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFF5E6C1),
        onSecondaryContainer = Color(0xFF2E2005),
        tertiary = Color(0xFF437387),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFD3EDF7),
        onTertiaryContainer = Color(0xFF0B2733),
        background = Color(0xFFF6F2E8),
        onBackground = Color(0xFF15212A),
        surface = Color(0xFFF6F2E8),
        onSurface = Color(0xFF15212A),
        surfaceVariant = Color(0xFFE4E6DF),
        onSurfaceVariant = Color(0xFF45545E),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF1ECE0),
        surfaceContainer = Color(0xFFEAE5D7),
        surfaceContainerHigh = Color(0xFFE3DDCE),
        surfaceContainerHighest = Color(0xFFDBD4C3),
        outline = Color(0xFF73828C),
        outlineVariant = Color(0xFFC6CCD0),
    )
}

fun exclusiveCardShape(preset: Int, fallbackRadiusDp: Int): Shape = when (preset) {
    1 -> RoundedCornerShape(18.dp)
    2 -> RoundedCornerShape(topStart = 22.dp, topEnd = 6.dp, bottomEnd = 22.dp, bottomStart = 6.dp)
    3 -> RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 10.dp, bottomEnd = 10.dp)
    4 -> CutCornerShape(12.dp)
    else -> RoundedCornerShape(fallbackRadiusDp.dp)
}

fun exclusiveControlShape(preset: Int, fallback: Shape = CircleShape): Shape = when (preset) {
    1 -> RoundedCornerShape(14.dp)
    2 -> RoundedCornerShape(topStart = 14.dp, topEnd = 4.dp, bottomEnd = 14.dp, bottomStart = 4.dp)
    3 -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    4 -> CutCornerShape(8.dp)
    else -> fallback
}

fun exclusiveSmallShape(preset: Int, fallback: Shape = RoundedCornerShape(10.dp)): Shape = when (preset) {
    1 -> RoundedCornerShape(10.dp)
    2 -> RoundedCornerShape(topStart = 10.dp, topEnd = 3.dp, bottomEnd = 10.dp, bottomStart = 3.dp)
    3 -> RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 5.dp, bottomEnd = 5.dp)
    4 -> CutCornerShape(6.dp)
    else -> fallback
}

fun exclusiveSheetShape(preset: Int): Shape = when (preset) {
    1 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    2 -> RoundedCornerShape(topStart = 26.dp, topEnd = 8.dp)
    3 -> RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    4 -> CutCornerShape(topStart = 18.dp, topEnd = 18.dp)
    else -> RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
}

fun Modifier.exclusiveBorder(
    preset: Int,
    dark: Boolean,
    shape: Shape,
    enabled: Boolean = true,
    width: Dp = 1.dp,
    alpha: Float = if (dark) 0.65f else 0.78f,
): Modifier {
    if (!enabled) return this
    val spec = exclusiveThemeOrNull(preset) ?: return this
    val cols = if (dark) spec.borderColorsDark else spec.borderColorsLight
    return this.border(width, Brush.linearGradient(cols.map { it.copy(alpha = alpha) }), shape)
}

fun exclusiveBubbleShape(preset: Int, isMe: Boolean): Shape = when (preset) {
    1 -> RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomEnd = if (isMe) 4.dp else 18.dp,
        bottomStart = if (isMe) 18.dp else 4.dp,
    )
    2 -> RoundedCornerShape(
        topStart = if (isMe) 18.dp else 6.dp,
        topEnd = if (isMe) 6.dp else 18.dp,
        bottomStart = 18.dp,
        bottomEnd = 18.dp,
    )
    3 -> RoundedCornerShape(
        topStart = 22.dp,
        topEnd = 22.dp,
        bottomStart = if (isMe) 18.dp else 6.dp,
        bottomEnd = if (isMe) 6.dp else 18.dp,
    )
    4 -> CutCornerShape(
        topStart = 10.dp,
        topEnd = 10.dp,
        bottomStart = if (isMe) 10.dp else 2.dp,
        bottomEnd = if (isMe) 2.dp else 10.dp,
    )
    else -> RoundedCornerShape(18.dp)
}

private fun regularPolygonShape(sides: Int, rotationDeg: Float = -90f): Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minOf(cx, cy)
    for (i in 0 until sides) {
        val angle = ((rotationDeg + i * (360f / sides)) * PI / 180.0)
        val x = cx + (r * cos(angle)).toFloat()
        val y = cy + (r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private val HexagonOverlayShape: Shape = regularPolygonShape(6, -90f)
private val DiamondOverlayShape: Shape = regularPolygonShape(4, -90f)
private val OctagonOverlayShape: Shape = regularPolygonShape(8, -67.5f)

fun exclusiveOverlayShape(preset: Int, overlayStyle: Int): Shape = when (preset) {
    2 -> if (overlayStyle == 0) RoundedCornerShape(16.dp) else CircleShape
    3 -> when (overlayStyle) {
        0 -> RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
        2 -> RoundedCornerShape(14.dp)
        else -> CircleShape
    }
    4 -> when (overlayStyle) {
        1 -> DiamondOverlayShape
        2 -> OctagonOverlayShape
        else -> HexagonOverlayShape
    }
    else -> CircleShape
}

@Composable
fun ExclusiveChibiPeek(
    preset: Int,
    showChibi: Boolean,
    animate: Boolean,
    size: Dp = 78.dp,
    modifier: Modifier = Modifier,
) {
    val spec = exclusiveThemeOrNull(preset) ?: return
    if (!showChibi) return
    val bobOffset = if (animate) {
        val transition = rememberInfiniteTransition(label = "chibiBob")
        val v by transition.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
            label = "chibiY",
        )
        v
    } else 0f
    Image(
        painter = painterResource(spec.chibiRes),
        contentDescription = "${spec.title}小人立绘",
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .graphicsLayer { translationY = bobOffset },
    )
}

@Composable
fun ExclusiveOverlayEmblem(
    preset: Int,
    overlayStyle: Int,
    accentColor: Color,
    secondaryColor: Color,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "overlayAnim")
        val v by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
            label = "overlayPhase",
        )
        v
    } else 0f

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.36f
        val stroke = Stroke(width = size.minDimension * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thin = Stroke(width = size.minDimension * 0.032f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (preset) {
            1 -> when (overlayStyle) {
                1 -> {
                    drawArc(
                        color = accentColor,
                        startAngle = 195f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r * 0.7f),
                        size = Size(r * 2f, r * 1.6f),
                        style = stroke,
                    )
                    for (deg in listOf(-45f, -15f, 15f, 45f)) {
                        val rad = ((deg - 90f) * PI / 180.0)
                        drawLine(
                            color = secondaryColor,
                            start = Offset(cx, cy + r * 0.55f),
                            end = Offset(cx + (r * 0.95f * cos(rad)).toFloat(), cy + (r * 0.95f * sin(rad)).toFloat()),
                            strokeWidth = stroke.width * 0.7f,
                            cap = StrokeCap.Round,
                        )
                    }
                    drawCircle(accentColor, radius = r * 0.2f, center = Offset(cx, cy + r * 0.42f))
                }
                else -> {
                    rotate(phase * 360f * 0.15f) {
                        drawCircle(accentColor, radius = r * 0.72f, style = stroke)
                        drawCircle(secondaryColor, radius = r * 0.24f, style = thin)
                        for (i in 0 until 8) {
                            val rad = (i * 45.0 * PI / 180.0)
                            drawLine(
                                color = if (i % 2 == 0) accentColor else secondaryColor,
                                start = Offset(cx + (r * 0.24f * cos(rad)).toFloat(), cy + (r * 0.24f * sin(rad)).toFloat()),
                                end = Offset(cx + (r * 1.04f * cos(rad)).toFloat(), cy + (r * 1.04f * sin(rad)).toFloat()),
                                strokeWidth = stroke.width * 0.8f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
            }

            2 -> when (overlayStyle) {
                1 -> {
                    drawCircle(secondaryColor.copy(alpha = 0.28f), radius = r * 0.92f)
                    drawCircle(accentColor, radius = r * 0.92f, style = stroke)
                    for (offset in listOf(-0.45f, 0f, 0.45f)) {
                        val d = r * offset
                        drawLine(accentColor.copy(alpha = 0.85f), Offset(cx - r * 0.7f, cy + d - r * 0.35f), Offset(cx + r * 0.7f, cy + d + r * 0.35f), strokeWidth = thin.width)
                        drawLine(accentColor.copy(alpha = 0.85f), Offset(cx - r * 0.7f, cy + d + r * 0.35f), Offset(cx + r * 0.7f, cy + d - r * 0.35f), strokeWidth = thin.width)
                    }
                }
                2 -> {
                    drawArc(accentColor, 200f, 140f, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = stroke)
                    drawArc(secondaryColor, 20f, 140f, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = stroke)
                    drawCircle(accentColor, radius = r * 0.32f, center = Offset(cx, cy))
                }
                3 -> {
                    drawCircle(secondaryColor.copy(alpha = 0.55f), radius = r * 0.82f, style = thin)
                    for (i in 0 until 3) {
                        val rad = ((i * 120f - 90f) * PI / 180.0)
                        val px = cx + (r * 0.82f * cos(rad)).toFloat()
                        val py = cy + (r * 0.82f * sin(rad)).toFloat()
                        drawCircle(accentColor, radius = r * 0.22f, center = Offset(px, py))
                    }
                }
                else -> {
                    val s = r * 1.45f
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(cx - s / 2f, cy - s / 2f),
                        size = Size(s, s),
                        cornerRadius = CornerRadius(r * 0.35f),
                        style = stroke,
                    )
                    drawCircle(accentColor, radius = r * 0.28f, center = Offset(cx + s * 0.48f, cy))
                    drawCircle(secondaryColor, radius = r * 0.24f, center = Offset(cx, cy - s * 0.45f))
                }
            }

            3 -> when (overlayStyle) {
                1 -> {
                    val manta = Path().apply {
                        moveTo(cx, cy - r * 0.85f)
                        quadraticTo(cx + r * 0.95f, cy - r * 0.1f, cx + r * 0.45f, cy + r * 0.4f)
                        lineTo(cx, cy + r * 0.2f)
                        lineTo(cx - r * 0.45f, cy + r * 0.4f)
                        quadraticTo(cx - r * 0.95f, cy - r * 0.1f, cx, cy - r * 0.85f)
                        close()
                    }
                    drawPath(manta, color = accentColor.copy(alpha = 0.26f))
                    drawPath(manta, color = accentColor, style = stroke)
                    drawLine(secondaryColor, Offset(cx, cy + r * 0.2f), Offset(cx, cy + r * 0.95f), strokeWidth = thin.width, cap = StrokeCap.Round)
                }
                2 -> {
                    val len = r * 0.45f
                    val box = r * 0.85f
                    drawLine(accentColor, Offset(cx - box, cy - box + len), Offset(cx - box, cy - box), stroke.width, StrokeCap.Round)
                    drawLine(accentColor, Offset(cx - box, cy - box), Offset(cx - box + len, cy - box), stroke.width, StrokeCap.Round)
                    drawLine(accentColor, Offset(cx + box - len, cy - box), Offset(cx + box, cy - box), stroke.width, StrokeCap.Round)
                    drawLine(accentColor, Offset(cx + box, cy - box), Offset(cx + box, cy - box + len), stroke.width, StrokeCap.Round)
                    drawLine(accentColor, Offset(cx - box, cy + box - len), Offset(cx - box, cy + box), stroke.width, StrokeCap.Round)
                    drawLine(accentColor, Offset(cx - box, cy + box), Offset(cx - box + len, cy + box), stroke.width, StrokeCap.Round)
                    drawLine(accentColor, Offset(cx + box - len, cy + box), Offset(cx + box, cy + box), stroke.width, StrokeCap.Round)
                    drawLine(accentColor, Offset(cx + box, cy + box - len), Offset(cx + box, cy + box), stroke.width, StrokeCap.Round)
                    drawCircle(Color(0xFFFF5252), radius = r * 0.26f, center = Offset(cx, cy))
                }
                3 -> {
                    drawArc(accentColor, -75f, 150f, false, Offset(cx - r * 0.85f, cy - r * 0.85f), Size(r * 1.7f, r * 1.7f), style = stroke)
                    drawArc(secondaryColor, 105f, 150f, false, Offset(cx - r * 0.85f, cy - r * 0.85f), Size(r * 1.7f, r * 1.7f), style = stroke)
                    for (dy in listOf(-0.4f, 0f, 0.4f)) {
                        drawLine(accentColor, Offset(cx - r * 0.35f, cy + r * dy), Offset(cx + r * 0.35f, cy + r * dy), strokeWidth = thin.width, cap = StrokeCap.Round)
                    }
                }
                else -> {
                    val arch = Path().apply {
                        moveTo(cx - r * 0.72f, cy + r * 0.78f)
                        lineTo(cx - r * 0.72f, cy - r * 0.1f)
                        quadraticTo(cx, cy - r * 1.15f, cx + r * 0.72f, cy - r * 0.1f)
                        lineTo(cx + r * 0.72f, cy + r * 0.78f)
                        close()
                    }
                    drawPath(arch, color = accentColor.copy(alpha = 0.22f))
                    drawPath(arch, color = accentColor, style = stroke)
                    drawLine(secondaryColor, Offset(cx, cy - r * 0.6f), Offset(cx, cy + r * 0.76f), thin.width)
                    drawLine(secondaryColor, Offset(cx - r * 0.7f, cy + r * 0.15f), Offset(cx + r * 0.7f, cy + r * 0.15f), thin.width)
                }
            }

            else -> when (overlayStyle) {
                1 -> {
                    drawPolygon(cx, cy, r * 0.96f, 4, -90f, accentColor, stroke)
                    drawPolygon(cx, cy, r * 0.56f, 4, -90f, secondaryColor, thin)
                    drawLine(secondaryColor.copy(alpha = 0.75f), Offset(cx, cy - r * 0.96f), Offset(cx, cy + r * 0.96f), thin.width)
                    drawLine(secondaryColor.copy(alpha = 0.75f), Offset(cx - r * 0.96f, cy), Offset(cx + r * 0.96f, cy), thin.width)
                }
                2 -> {
                    drawPolygon(cx, cy, r * 0.96f, 8, -67.5f, accentColor, stroke)
                    rotate(phase * 360f * 0.1f) {
                        drawPolygon(cx, cy, r * 0.62f, 4, -45f, secondaryColor, thin)
                        drawPolygon(cx, cy, r * 0.62f, 4, 0f, accentColor.copy(alpha = 0.8f), thin)
                    }
                }
                else -> {
                    drawPolygon(cx, cy, r * 0.96f, 6, -90f, accentColor, stroke)
                    rotate(phase * 360f * 0.08f) {
                        drawPolygon(cx, cy, r * 0.76f, 3, -90f, secondaryColor, thin)
                        drawPolygon(cx, cy, r * 0.76f, 3, 90f, accentColor.copy(alpha = 0.8f), thin)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawPolygon(
    cx: Float,
    cy: Float,
    radius: Float,
    sides: Int,
    rotationDeg: Float,
    color: Color,
    style: Stroke,
) {
    val path = Path()
    for (i in 0 until sides) {
        val angle = ((rotationDeg + i * (360f / sides)) * PI / 180.0)
        val x = cx + (radius * cos(angle)).toFloat()
        val y = cy + (radius * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color, style = style)
}

@Composable
fun ExclusiveOverlayPreviewBadge(
    preset: Int,
    overlayStyle: Int,
    selected: Boolean,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val spec = exclusiveThemeOrNull(preset) ?: return
    val dark = LocalNightMode.current
    val borderColors = if (dark) spec.borderColorsDark else spec.borderColorsLight
    val shape = exclusiveOverlayShape(preset, overlayStyle)
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(shape)
            .background(if (dark) spec.dimTintDark.copy(alpha = 0.88f) else spec.dimTintLight.copy(alpha = 0.92f), shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                brush = Brush.linearGradient(borderColors),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        ExclusiveOverlayEmblem(
            preset = preset,
            overlayStyle = overlayStyle,
            accentColor = borderColors[0],
            secondaryColor = borderColors.getOrElse(1) { borderColors[0] },
            animate = animate,
            modifier = Modifier.size(34.dp),
        )
    }
}
@Composable
fun ExclusiveStyledFab(
    preset: Int,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 42.dp,
) {
    val spec = exclusiveThemeOrNull(preset) ?: return
    val dark = LocalNightMode.current
    val shape = if (preset == 4) CutCornerShape(8.dp) else exclusiveControlShape(preset)
    val fillColors = if (dark) spec.navPillDark else spec.navPillLight
    val borderColors = if (dark) spec.borderColorsDark else spec.borderColorsLight
    val accent = borderColors.first()
    val secondary = borderColors.getOrElse(1) { accent }

    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.Transparent,
        shadowElevation = 3.dp,
        modifier = modifier.size(buttonSize),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(fillColors), shape)
                .border(1.5.dp, Brush.linearGradient(borderColors), shape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * 0.38f
                val thin = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                when (preset) {
                    1 -> { // 壳中海：罗盘刻度微饰
                        drawCircle(accent.copy(alpha = 0.28f), radius = r * 1.05f, style = thin)
                        for (i in 0 until 4) {
                            val rad = (i * 90.0 * PI / 180.0)
                            drawLine(
                                color = accent.copy(alpha = 0.55f),
                                start = Offset(cx + (r * 0.86f * cos(rad)).toFloat(), cy + (r * 0.86f * sin(rad)).toFloat()),
                                end = Offset(cx + (r * 1.15f * cos(rad)).toFloat(), cy + (r * 1.15f * sin(rad)).toFloat()),
                                strokeWidth = 1.4.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                    2 -> { // 故梦罅隙间：斜角拼图星点微饰
                        drawCircle(Color.White.copy(alpha = 0.38f), radius = 2.4.dp.toPx(), center = Offset(size.width * 0.22f, size.height * 0.22f))
                        drawCircle(secondary.copy(alpha = 0.52f), radius = 2.4.dp.toPx(), center = Offset(size.width * 0.78f, size.height * 0.78f))
                        drawArc(
                            color = Color.White.copy(alpha = 0.26f),
                            startAngle = 190f,
                            sweepAngle = 70f,
                            useCenter = false,
                            topLeft = Offset(cx - r, cy - r),
                            size = Size(r * 2f, r * 2f),
                            style = thin,
                        )
                    }
                    3 -> { // 曲线的居所：高迪拱顶弧线与马赛克金点
                        val arch = Path().apply {
                            moveTo(size.width * 0.16f, size.height * 0.54f)
                            quadraticTo(cx, size.height * 0.04f, size.width * 0.84f, size.height * 0.54f)
                        }
                        drawPath(arch, color = secondary.copy(alpha = 0.42f), style = thin)
                        drawCircle(secondary.copy(alpha = 0.55f), radius = 2.dp.toPx(), center = Offset(size.width * 0.22f, size.height * 0.80f))
                        drawCircle(secondary.copy(alpha = 0.55f), radius = 2.dp.toPx(), center = Offset(size.width * 0.78f, size.height * 0.80f))
                    }
                    4 -> { // 37 · 线与数：八边形内嵌黄金菱晶线框
                        drawPolygon(cx, cy, r * 1.06f, 4, -90f, secondary.copy(alpha = 0.48f), thin)
                        drawPolygon(cx, cy, r * 1.02f, 8, -67.5f, accent.copy(alpha = 0.26f), thin)
                    }
                }
            }
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(if (buttonSize >= 50.dp) 26.dp else 22.dp),
            )
        }
    }
}
