package dev.tsdroid.ui.theme

import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class NavIconSlotSpec(val key: String, val label: String)

val exclusiveNavIconSlots: List<NavIconSlotSpec> = listOf(
    NavIconSlotSpec("home", "主页"),
    NavIconSlotSpec("settings", "设置"),
    NavIconSlotSpec("group", "群聊"),
    NavIconSlotSpec("dm", "私信"),
)

private val batlloMosaicColors = listOf(
    Color(0xFF4FD0DE),
    Color(0xFFE8BE67),
    Color(0xFF2B69B8),
    Color(0xFFEFF4F8),
    Color(0xFF3AB6C9),
    Color(0xFFDFB156),
    Color(0xFF6A8CE0),
)

/**
 * 仅在测试版首页顶部留白区渲染的极简装饰层，完全避开壁纸中心人物主体与文字。
 */
@Composable
fun ExclusiveHomeDecor(
    preset: Int,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val spec = exclusiveThemeOrNull(preset) ?: return
    val dark = LocalNightMode.current
    val cols = if (dark) spec.borderColorsDark else spec.borderColorsLight
    val primary = cols.first()
    val secondary = cols.getOrElse(1) { primary }
    val pulse = if (animate) {
        val tr = rememberInfiniteTransition(label = "exHomeDecor")
        val v by tr.animateFloat(
            initialValue = 0.38f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
            label = "exPulse",
        )
        v
    } else 0.85f

    Canvas(modifier = modifier.fillMaxWidth().height(110.dp)) {
        val w = size.width
        val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
        when (preset) {
            1 -> { // 壳中海：淡沙金经纬弧 + 5 枚灵贝珠
                val cx = w / 2f
                val cy = size.height * 0.96f
                drawArc(
                    color = primary.copy(alpha = 0.32f),
                    startAngle = 210f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.38f, cy - 86.dp.toPx()),
                    size = Size(w * 0.76f, 152.dp.toPx()),
                    style = stroke,
                )
                listOf(-136f, -113f, -90f, -67f, -44f).forEachIndexed { idx, deg ->
                    val rad = deg * PI / 180.0
                    val px = cx + (w * 0.33f * cos(rad)).toFloat()
                    val py = cy + (66.dp.toPx() * sin(rad)).toFloat()
                    val lit = idx < 3
                    drawCircle(
                        color = (if (lit) primary else secondary).copy(alpha = if (lit) 0.78f * pulse else 0.38f),
                        radius = 3.2.dp.toPx(),
                        center = Offset(px, py),
                    )
                }
            }
            2 -> { // 故梦罅隙间：轻盈拼图缝线与暮潮微光点
                val y = 24.dp.toPx()
                val mx = w * 0.38f
                val r = 9.dp.toPx()
                drawLine(primary.copy(alpha = 0.32f), Offset(18.dp.toPx(), y), Offset(mx - r, y), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = primary.copy(alpha = 0.32f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(mx - r, y - r),
                    size = Size(r * 2, r * 2),
                    style = stroke,
                )
                drawLine(secondary.copy(alpha = 0.28f), Offset(mx + r, y), Offset(w - 18.dp.toPx(), y), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(primary.copy(alpha = 0.42f * pulse), radius = 3.2.dp.toPx(), center = Offset(w - 30.dp.toPx(), y - 10.dp.toPx()))
                drawCircle(secondary.copy(alpha = 0.32f), radius = 2.4.dp.toPx(), center = Offset(w - 44.dp.toPx(), y + 10.dp.toPx()))
            }
            3 -> { // 曲线的居所：极简外角取景框 + 呼吸红点
                val l = 16.dp.toPx()
                val top = 12.dp.toPx()
                val left = 12.dp.toPx()
                val right = w - 12.dp.toPx()
                val lineCol = primary.copy(alpha = 0.56f)
                drawLine(lineCol, Offset(left, top), Offset(left + l, top), 1.6.dp.toPx(), StrokeCap.Round)
                drawLine(lineCol, Offset(left, top), Offset(left, top + l), 1.6.dp.toPx(), StrokeCap.Round)
                drawLine(lineCol, Offset(right, top), Offset(right - l, top), 1.6.dp.toPx(), StrokeCap.Round)
                drawLine(lineCol, Offset(right, top), Offset(right, top + l), 1.6.dp.toPx(), StrokeCap.Round)
                drawCircle(Color(0xFFFF5252).copy(alpha = pulse), radius = 3.8.dp.toPx(), center = Offset(right - 14.dp.toPx(), top + 12.dp.toPx()))
            }
            4 -> { // 37 · 线与数：极淡双三角六星盘细线
                val cx = w / 2f
                val cy = 32.dp.toPx()
                val r = 20.dp.toPx()
                val thin = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val up = Path().apply {
                    for (i in 0 until 3) {
                        val rad = (-90f + i * 120f) * PI / 180.0
                        val px = cx + (r * cos(rad)).toFloat()
                        val py = cy + (r * sin(rad)).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                val dn = Path().apply {
                    for (i in 0 until 3) {
                        val rad = (90f + i * 120f) * PI / 180.0
                        val px = cx + (r * cos(rad)).toFloat()
                        val py = cy + (r * sin(rad)).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(up, color = primary.copy(alpha = 0.36f * pulse), style = thin)
                drawPath(dn, color = secondary.copy(alpha = 0.32f), style = thin)
                drawLine(primary.copy(alpha = 0.18f), Offset(22.dp.toPx(), cy), Offset(cx - r - 12.dp.toPx(), cy), 0.9.dp.toPx())
                drawLine(secondary.copy(alpha = 0.18f), Offset(cx + r + 12.dp.toPx(), cy), Offset(w - 22.dp.toPx(), cy), 0.9.dp.toPx())
            }
        }
    }
}

/** 巴特略之家的极细无描边碎瓷彩带（仅 preset == 3 渲染）。 */
@Composable
fun ExclusiveMosaicStrip(
    preset: Int,
    height: Dp = 3.dp,
    modifier: Modifier = Modifier,
) {
    if (preset != 3) return
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        var x = 0f
        var idx = 0
        val gap = 2.dp.toPx()
        while (x < size.width) {
            val segW = (18 + (idx * 13) % 22).dp.toPx()
            val drawW = minOf(segW - gap, size.width - x)
            if (drawW > 0f) {
                drawRect(
                    color = batlloMosaicColors[idx % batlloMosaicColors.size].copy(alpha = 0.88f),
                    topLeft = Offset(x, 0f),
                    size = Size(drawW, size.height),
                )
            }
            x += segW
            idx++
        }
    }
}

/** 频道卡片右上角的克制微装饰（无描边，不抢文字焦点）。 */
@Composable
fun ExclusiveChannelCardBadge(
    preset: Int,
    userCount: Int,
    modifier: Modifier = Modifier,
) {
    val spec = exclusiveThemeOrNull(preset) ?: return
    val dark = LocalNightMode.current
    val cols = if (dark) spec.borderColorsDark else spec.borderColorsLight
    val primary = cols.first()
    val secondary = cols.getOrElse(1) { primary }

    when (preset) {
        1 -> Canvas(modifier = modifier.size(width = 48.dp, height = 10.dp)) {
            val lit = userCount.coerceIn(0, 5)
            val step = size.width / 5f
            for (i in 0 until 5) {
                drawCircle(
                    color = if (i < lit) primary else secondary.copy(alpha = 0.28f),
                    radius = 3.2.dp.toPx(),
                    center = Offset(step * i + step / 2f, size.height / 2f),
                )
            }
        }
        2 -> Canvas(modifier = modifier.size(width = 36.dp, height = 10.dp)) {
            val lit = userCount.coerceIn(0, 3)
            val step = size.width / 3f
            for (i in 0 until 3) {
                drawCircle(
                    color = if (i < lit) primary else secondary.copy(alpha = 0.34f),
                    radius = 3.5.dp.toPx(),
                    center = Offset(step * i + step / 2f, size.height / 2f),
                )
            }
        }
        4 -> Canvas(modifier = modifier.size(14.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension * 0.46f
            val hex = Path().apply {
                for (i in 0 until 6) {
                    val rad = (-90f + i * 60f) * PI / 180.0
                    val px = cx + (r * cos(rad)).toFloat()
                    val py = cy + (r * sin(rad)).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(hex, color = primary.copy(alpha = if (userCount > 0) 0.32f else 0.14f))
        }
    }
}

/**
 * 底栏导航槽位独立图标：
 * 1) 若用户为该槽位导入了自定义图片（PNG/WebP/JPG），优先居中渲染；
 * 2) 否则主槽位（home / group）展示内置尤提姆，其余槽位展示各不相同的原创主题矢量图标。
 */
@Composable
fun ExclusiveNavSlotIcon(
    preset: Int,
    slotKey: String,
    customPath: String,
    fallbackUdimoRes: Int,
    fallbackIcon: ImageVector,
    tint: Color,
    active: Boolean,
    iconSize: Dp,
    useUdimo: Boolean,
    modifier: Modifier = Modifier,
) {
    val customBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = customPath) {
        value = if (customPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                val f = File(customPath)
                if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() }.getOrNull() else null
            }
        } else null
    }
    Box(modifier = modifier.size(iconSize), contentAlignment = Alignment.Center) {
        when {
            customBitmap != null -> {
                Image(
                    bitmap = customBitmap!!,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(iconSize)
                        .clip(RoundedCornerShape(8.dp))
                        .graphicsLayer { alpha = if (active) 1f else 0.72f },
                )
            }
            !useUdimo -> {
                Icon(fallbackIcon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize * 0.68f))
            }
            slotKey == "home" || slotKey == "group" -> {
                Image(
                    painter = painterResource(fallbackUdimoRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer { alpha = if (active) 1f else 0.72f },
                )
            }
            else -> {
                ThemeSlotVectorIcon(
                    preset = preset,
                    slotKey = slotKey,
                    primary = tint,
                    active = active,
                    modifier = Modifier.size(iconSize * 0.74f).padding(1.dp),
                )
            }
        }
    }
}

@Composable
private fun ThemeSlotVectorIcon(
    preset: Int,
    slotKey: String,
    primary: Color,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val col = primary.copy(alpha = if (active) 1f else 0.78f)
    val soft = primary.copy(alpha = if (active) 0.48f else 0.32f)
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.42f
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (slotKey) {
            "settings" -> when (preset) {
                1 -> { // 海星齿轮
                    val p = Path().apply {
                        for (i in 0 until 10) {
                            val rad = (-90f + i * 36f) * PI / 180.0
                            val rr = if (i % 2 == 0) r else r * 0.48f
                            val px = cx + (rr * cos(rad)).toFloat()
                            val py = cy + (rr * sin(rad)).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(p, color = col)
                    drawCircle(Color.Transparent, radius = r * 0.2f, center = Offset(cx, cy), style = stroke)
                }
                2 -> { // 绳网暖灯
                    drawCircle(col, radius = r * 0.88f)
                    drawLine(soft, Offset(cx - r * 0.7f, cy - r * 0.25f), Offset(cx + r * 0.7f, cy + r * 0.45f), 1.3.dp.toPx())
                    drawLine(soft, Offset(cx - r * 0.7f, cy + r * 0.45f), Offset(cx + r * 0.7f, cy - r * 0.25f), 1.3.dp.toPx())
                }
                3 -> { // 巴特略拱窗
                    drawRoundRect(
                        color = soft,
                        topLeft = Offset(cx - r * 0.75f, cy - r * 0.9f),
                        size = Size(r * 1.5f, r * 1.8f),
                        cornerRadius = CornerRadius(r * 0.65f, r * 0.65f),
                    )
                    drawCircle(col, radius = r * 0.44f, center = Offset(cx, cy - r * 0.15f))
                }
                else -> { // 正六星盘
                    val t1 = Path().apply {
                        for (i in 0 until 3) {
                            val rad = (-90f + i * 120f) * PI / 180.0
                            val px = cx + (r * cos(rad)).toFloat()
                            val py = cy + (r * sin(rad)).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    val t2 = Path().apply {
                        for (i in 0 until 3) {
                            val rad = (90f + i * 120f) * PI / 180.0
                            val px = cx + (r * cos(rad)).toFloat()
                            val py = cy + (r * sin(rad)).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(t1, color = col, style = stroke)
                    drawPath(t2, color = soft, style = stroke)
                }
            }
            else -> when (preset) { // dm / 其它槽位
                2 -> { // 拼图私信
                    val s = r * 1.35f
                    drawRoundRect(col, Offset(cx - s / 2f, cy - s / 2f), Size(s, s), CornerRadius(r * 0.28f))
                    drawCircle(col, radius = r * 0.26f, center = Offset(cx + s * 0.46f, cy))
                    drawCircle(soft, radius = r * 0.24f, center = Offset(cx, cy - s * 0.45f))
                }
                3 -> { // 蝠鲼信使
                    val manta = Path().apply {
                        moveTo(cx, cy - r * 0.85f)
                        lineTo(cx + r * 0.95f, cy - r * 0.05f)
                        lineTo(cx + r * 0.42f, cy + r * 0.4f)
                        lineTo(cx, cy + r * 0.15f)
                        lineTo(cx - r * 0.42f, cy + r * 0.4f)
                        lineTo(cx - r * 0.95f, cy - r * 0.05f)
                        close()
                    }
                    drawPath(manta, color = col)
                    drawLine(soft, Offset(cx, cy + r * 0.15f), Offset(cx, cy + r * 0.92f), 1.6.dp.toPx(), StrokeCap.Round)
                }
                4 -> { // 三角折信
                    drawRoundRect(soft, Offset(cx - r, cy - r * 0.7f), Size(r * 2f, r * 1.4f), CornerRadius(r * 0.2f))
                    val flap = Path().apply {
                        moveTo(cx - r * 0.92f, cy - r * 0.62f)
                        lineTo(cx, cy + r * 0.18f)
                        lineTo(cx + r * 0.92f, cy - r * 0.62f)
                        close()
                    }
                    drawPath(flap, color = col)
                }
                else -> { // 漂流信 / 贝壳悄悄话
                    drawRoundRect(soft, Offset(cx - r, cy - r * 0.7f), Size(r * 2f, r * 1.4f), CornerRadius(r * 0.42f))
                    drawCircle(col, radius = r * 0.28f, center = Offset(cx, cy))
                }
            }
        }
    }
}

fun exclusiveAuditMessage(preset: Int, isJoin: Boolean, name: String): String? = when (preset) {
    1 -> if (isJoin) "$name 乘独木舟靠岸了" else "$name 随潮水离开了频道"
    2 -> if (isJoin) "咔哒！$name 的拼图归位了" else "$name 暂时收起了碎片"
    3 -> if (isJoin) "[REC] $name 游入了取景框" else "[REC] $name 游出了镜头"
    4 -> if (isJoin) "三角鳍海豚 $name 加入了爱琴海" else "$name 离开了公理圆盘"
    else -> null
}
