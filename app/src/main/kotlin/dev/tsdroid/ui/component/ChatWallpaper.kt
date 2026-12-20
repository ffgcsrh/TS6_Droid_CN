package dev.tsdroid.ui.component

import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.tsdroid.data.ChatPattern
import dev.tsdroid.data.UiStyle
import dev.tsdroid.han.R
import dev.tsdroid.ui.icon.AppIcons
import dev.tsdroid.ui.theme.LocalAppearance
import dev.tsdroid.ui.theme.LocalNeuPalette
import dev.tsdroid.ui.theme.LocalNightMode
import dev.tsdroid.ui.theme.LocalUiStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private data class Wallpaper(
    val label: Int,
    val light: List<Color>,
    val dark: List<Color>,
    val icons: List<androidx.compose.ui.graphics.vector.ImageVector>,
)

private fun colors(a: Long, b: Long, c: Long) = listOf(Color(a), Color(b), Color(c))

private val ChatPattern.wallpaper get() = wallpapers.getValue(this)

private val wallpapers by lazy {
    with(Icons.Outlined) {
        mapOf(
            ChatPattern.BREEZE to Wallpaper(R.string.pattern_breeze,
                colors(0xFFBEDFF5, 0xFFD7F5CF, 0xFFC8EDDC), colors(0xFF142942, 0xFF224747, 0xFF1E394B),
                listOf(Headphones, SportsEsports, FavoriteBorder, CameraAlt, Cloud, StarBorder, Pets, ChatBubbleOutline)),
            ChatPattern.COSMOS to Wallpaper(R.string.pattern_cosmos,
                colors(0xFFC8D7FF, 0xFFE6D8FF, 0xFFF5DDEB), colors(0xFF151F43, 0xFF362952, 0xFF402643),
                listOf(RocketLaunch, Public, DarkMode, AutoAwesome, Flare, SatelliteAlt, StarOutline)),
            ChatPattern.OCEAN to Wallpaper(R.string.pattern_ocean,
                colors(0xFFBDEDEB, 0xFFBBDAFA, 0xFFD8ECFF), colors(0xFF103E48, 0xFF143354, 0xFF182944),
                listOf(Sailing, Waves, Surfing, Anchor, BeachAccess, ScubaDiving, WaterDrop)),
            ChatPattern.FOREST to Wallpaper(R.string.pattern_forest,
                colors(0xFFDCEAC1, 0xFFC9E5C9, 0xFFF7E9C4), colors(0xFF203B35, 0xFF15362E, 0xFF39402B),
                listOf(Forest, Landscape, Hiking, Park, LocalFlorist, Cabin, Grass, Terrain)),
            ChatPattern.CAFE to Wallpaper(R.string.pattern_cafe,
                colors(0xFFFFE8CD, 0xFFF9D8D1, 0xFFECD9C8), colors(0xFF3C2D26, 0xFF432733, 0xFF312936),
                listOf(Coffee, BakeryDining, Icecream, Cookie, Cake, LocalPizza, BrunchDining)),
            ChatPattern.PLAIN to Wallpaper(R.string.pattern_plain, emptyList(), emptyList(), emptyList()),
        )
    }
}

@Composable
internal fun ChatWallpaper(pattern: ChatPattern, modifier: Modifier = Modifier, sample: Boolean = false) {
    val spec = pattern.wallpaper
    val dark = LocalNightMode.current
    val style = LocalUiStyle.current
    val neu = LocalNeuPalette.current
    val palette = if (dark) spec.dark else spec.light
    val base = if (style == UiStyle.NEUMORPHISM && neu != null) neu.base else MaterialTheme.colorScheme.background
    val prefs = LocalAppearance.current
    val customPath = if (!sample) prefs.chatWallpaperPath else ""
    val customBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = customPath) {
        value = if (customPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                val f = File(customPath)
                if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() }.getOrNull() else null
            }
        } else null
    }
    if (customBitmap != null) {
        val blurModifier = if (prefs.wallpaperBlur > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(prefs.wallpaperBlur.dp)
        } else Modifier
        val dimAlpha = (prefs.wallpaperDim.coerceIn(0, 80)) / 100f
        Box(modifier.background(base)) {
            Image(
                bitmap = customBitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(blurModifier)
            )
            Box(
                Modifier.fillMaxSize().background((if (dark) Color.Black else Color.White).copy(alpha = dimAlpha))
            )
        }
        return
    }
    if (!sample && prefs.themePreset == 1) {
        val oceanIcons = ChatPattern.OCEAN.wallpaper.icons.map { rememberVectorPainter(it) }
        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur((prefs.wallpaperBlur.coerceAtLeast(6)).dp)
        } else Modifier
        val dimBase = (prefs.wallpaperDim.coerceIn(20, 80)) / 100f
        val scrimColors = if (dark) {
            listOf(Color(0xFF2E1A10).copy(alpha = (dimBase + 0.14f).coerceAtMost(0.86f)), Color(0xFF0A1D33).copy(alpha = (dimBase + 0.24f).coerceAtMost(0.90f)))
        } else {
            listOf(Color(0xFFFFEFE0).copy(alpha = (dimBase + 0.26f).coerceAtMost(0.88f)), Color(0xFFEAF4F8).copy(alpha = (dimBase + 0.30f).coerceAtMost(0.90f)))
        }
        val fatutuInk = ColorFilter.tint((if (dark) Color(0xFFFFD9B3) else Color(0xFF1F5F7A)).copy(alpha = 0.11f))
        Box(modifier.background(base)) {
            Image(
                painter = painterResource(R.drawable.theme_fatutu_bg),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(blurModifier),
            )
            Box(
                Modifier.fillMaxSize().background(Brush.verticalGradient(scrimColors)).drawBehind {
                    val pitch = 52.dp.toPx()
                    for (row in 0..(size.height / pitch).toInt() + 1) {
                        for (col in 0..(size.width / pitch).toInt() + 1) {
                            val seed = row * 37 + col * 17
                            val icon = oceanIcons[(row * 3 + col * 5 + row / 2) % oceanIcons.size]
                            val side = pitch * (.40f + (seed % 11) * .015f)
                            val x = (col + (row % 2) * .5f) * pitch
                            val y = (row + .22f + seed % 5 * .04f) * pitch
                            withTransform({
                                translate(x - side / 2, y - side / 2)
                                rotate((seed * 13 % 67 - 33).toFloat(), Offset(side / 2, side / 2))
                            }) {
                                with(icon) { draw(Size(side, side), colorFilter = fatutuInk) }
                            }
                        }
                    }
                }
            )
        }
        return
    }
    // In Neumorphism, softly blend colorful wallpapers toward the matte base so bubble shadows stay 3D.
    val effectivePalette = if (!sample && style == UiStyle.NEUMORPHISM && palette.isNotEmpty()) {
        palette.map { androidx.compose.ui.graphics.lerp(base, it, 0.28f) }
    } else palette
    val gradient = (prefs.gradient || style != UiStyle.ORIGINAL) && effectivePalette.isNotEmpty()
    val icons = spec.icons.map { rememberVectorPainter(it) }
    val ink = ColorFilter.tint(
        (if (dark) Color.White else Color(0xFF163853))
            .copy(alpha = if (sample) .32f else if (style == UiStyle.NEUMORPHISM) .075f else .105f)
    )
    Box(modifier.background(base).drawBehind {
        if (gradient) drawRect(Brush.linearGradient(effectivePalette))
        if (icons.isEmpty()) return@drawBehind
        // Position in dp, independent of the message list and keyboard height.
        val pitch = (if (sample) 25.dp else 48.dp).toPx()
        for (row in 0..(size.height / pitch).toInt() + 1) {
            for (col in 0..(size.width / pitch).toInt() + 1) {
                val seed = row * 37 + col * 17
                val icon = icons[(row * 3 + col * 5 + row / 2) % icons.size]
                val side = pitch * (.42f + (seed % 13) * .016f)
                val x = (col + (row % 2) * .5f) * pitch
                val y = (row + .22f + seed % 5 * .04f) * pitch
                withTransform({
                    translate(x - side / 2, y - side / 2)
                    rotate((seed * 13 % 67 - 33).toFloat(), Offset(side / 2, side / 2))
                }) {
                    with(icon) { draw(Size(side, side), colorFilter = ink) }
                }
            }
        }
    })
}

@Composable
internal fun ChatPatternPicker(selected: ChatPattern, onSelect: (ChatPattern) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(14.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.chat_background), style = MaterialTheme.typography.titleMedium)
        ChatPattern.entries.chunked(3).forEach { group ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                group.forEach { pattern ->
                    val chosen = selected == pattern
                    val shape = RoundedCornerShape(14.dp)
                    Column(Modifier.weight(1f).clip(shape).selectable(chosen, role = Role.RadioButton) {
                        onSelect(pattern)
                    }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().height(65.dp).clip(shape)
                            .border(if (chosen) 2.dp else 1.dp, if (chosen) colors.primary else colors.outlineVariant, shape)) {
                            ChatWallpaper(pattern, Modifier.matchParentSize(), sample = true)
                            if (chosen) Icon(AppIcons.Confirm, null, Modifier.align(Alignment.Center)
                                .background(colors.primary, CircleShape).padding(4.dp).size(16.dp), colors.onPrimary)
                        }
                        Text(stringResource(pattern.wallpaper.label), Modifier.padding(top = 4.dp),
                            color = if (chosen) colors.primary else colors.onSurface,
                            style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

internal data class ThemePresetItem(
    val id: Int,
    val title: String,
    val subtitle: String,
    val gradientDark: List<Color>,
    val gradientLight: List<Color>,
    val accentDot: Color,
    val chatPattern: ChatPattern?,
    val previewDrawableRes: Int? = null,
)

internal val themePresetItems = listOf(
    ThemePresetItem(
        id = 0,
        title = "自由定制",
        subtitle = "自选配色与壁纸",
        gradientDark = listOf(Color(0xFF1F2B3D), Color(0xFF151922)),
        gradientLight = listOf(Color(0xFFE3ECFA), Color(0xFFF4F6FA)),
        accentDot = Color(0xFF1765DE),
        chatPattern = null,
        previewDrawableRes = null,
    ),
    ThemePresetItem(
        id = 1,
        title = "图图石子",
        subtitle = "贝壳海屿",
        gradientDark = listOf(Color(0xFF5A2C12), Color(0xFF0E2A47)),
        gradientLight = listOf(Color(0xFFFFD8B8), Color(0xFFCBEBF5)),
        accentDot = Color(0xFFFF9E4F),
        chatPattern = ChatPattern.OCEAN,
        previewDrawableRes = R.drawable.theme_fatutu_bg,
    ),
)

@Composable
internal fun ThemePresetPicker(
    selectedId: Int,
    onSelect: (ThemePresetItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val dark = LocalNightMode.current
    Column(modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("主题方案", style = MaterialTheme.typography.titleMedium)
        themePresetItems.chunked(3).forEach { group ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                group.forEach { preset ->
                    val chosen = selectedId == preset.id
                    val shape = RoundedCornerShape(14.dp)
                    val bg = if (dark) preset.gradientDark else preset.gradientLight
                    Column(
                        Modifier.weight(1f).clip(shape).selectable(chosen, role = Role.RadioButton) { onSelect(preset) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier.fillMaxWidth().height(76.dp).clip(shape)
                                .background(Brush.linearGradient(bg))
                                .border(if (chosen) 2.dp else 1.dp, if (chosen) colors.primary else colors.outlineVariant, shape)
                        ) {
                            if (preset.previewDrawableRes != null) {
                                Image(
                                    painter = painterResource(preset.previewDrawableRes),
                                    contentDescription = preset.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    Modifier.fillMaxSize().background(
                                        Brush.verticalGradient(
                                            0f to Color.Transparent,
                                            0.65f to Color.Black.copy(alpha = 0.12f),
                                            1f to Color.Black.copy(alpha = 0.42f),
                                        )
                                    )
                                )
                            }
                            Box(
                                Modifier.align(Alignment.TopEnd).padding(6.dp).size(10.dp)
                                    .clip(CircleShape).background(preset.accentDot)
                                    .border(1.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                            )
                            if (chosen) {
                                Icon(
                                    AppIcons.Confirm, null,
                                    Modifier.align(Alignment.Center).background(colors.primary, CircleShape).padding(4.dp).size(16.dp),
                                    colors.onPrimary
                                )
                            }
                        }
                        Text(
                            preset.title,
                            Modifier.padding(top = 5.dp),
                            color = if (chosen) colors.primary else colors.onSurface,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (preset.subtitle.isNotBlank()) {
                            Text(
                                preset.subtitle,
                                color = colors.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                repeat(3 - group.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
