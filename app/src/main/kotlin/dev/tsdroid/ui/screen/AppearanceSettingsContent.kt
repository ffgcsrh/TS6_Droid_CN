package dev.tsdroid.ui.screen

import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.tsdroid.data.Appearance
import dev.tsdroid.data.ChatPattern
import dev.tsdroid.data.UiStyle
import dev.tsdroid.han.R
import dev.tsdroid.ui.component.AppCard
import dev.tsdroid.ui.component.ChatPatternPicker
import dev.tsdroid.ui.component.ThemePresetPicker
import dev.tsdroid.ui.icon.AppIcons
import dev.tsdroid.ui.theme.ExclusiveOverlayPreviewBadge
import dev.tsdroid.ui.theme.accents
import dev.tsdroid.ui.theme.colorSpecOptions
import dev.tsdroid.ui.theme.exclusiveThemeOrNull
import dev.tsdroid.ui.theme.paletteStyles
import dev.tsdroid.ui.theme.parseHexColorOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
internal fun ColumnScope.AppearanceSettingsContent(
    context: Context,
    prefs: Appearance,
    update: (Appearance) -> Unit,
    scope: CoroutineScope,
) {
    var showCustomHexDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showStyleMenu by remember { mutableStateOf(false) }
    var showSpecMenu by remember { mutableStateOf(false) }
    var expandedGroups by remember { mutableStateOf(emptySet<String>()) }
    fun toggleGroup(id: String) { expandedGroups = if (id in expandedGroups) expandedGroups - id else expandedGroups + id }
    var bespokeExpanded by remember { mutableStateOf(true) }

    var draftRadius by remember(prefs.radius) { mutableStateOf(prefs.radius.toFloat()) }
    var draftDim by remember(prefs.wallpaperDim) { mutableStateOf(prefs.wallpaperDim.toFloat()) }
    var draftBlur by remember(prefs.wallpaperBlur) { mutableStateOf(prefs.wallpaperBlur.toFloat()) }
    var draftUiOpacity by remember(prefs.uiOpacity) { mutableStateOf(prefs.uiOpacity.toFloat()) }
    val customColor = parseHexColorOrNull(prefs.customAccentHex)

    val appWallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val oldPath = prefs.appWallpaperPath
                val result = withContext(Dispatchers.IO) {
                    val saved = saveScaledImageAndExtractSeed(context, uri, "custom_wallpaper_${System.currentTimeMillis()}.jpg", extractSeed = true)
                    if (saved != null && oldPath.isNotBlank() && oldPath != saved.first) runCatching { File(oldPath).delete() }
                    saved
                }
                if (result != null) {
                    update(prefs.copy(appWallpaperPath = result.first, wallpaperSeedHex = result.second ?: prefs.wallpaperSeedHex, seedFromWallpaper = if (result.second != null) true else prefs.seedFromWallpaper, dynamicColor = false))
                } else {
                    Toast.makeText(context, "读取壁纸失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val chatWallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val oldPath = prefs.chatWallpaperPath
                val result = withContext(Dispatchers.IO) {
                    val saved = saveScaledImageAndExtractSeed(context, uri, "custom_chat_bg_${System.currentTimeMillis()}.jpg", extractSeed = false)
                    if (saved != null && oldPath.isNotBlank() && oldPath != saved.first) runCatching { File(oldPath).delete() }
                    saved
                }
                if (result != null) update(prefs.copy(chatWallpaperPath = result.first))
                else Toast.makeText(context, "读取聊天背景失败", Toast.LENGTH_SHORT).show()
            }
        }
    }

    var pendingNavSlotKey by remember { mutableStateOf("") }
    val navIconPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val slot = pendingNavSlotKey
        if (uri != null && slot.isNotBlank()) {
            scope.launch {
                val oldPath = prefs.customNavIconPath(slot)
                val result = withContext(Dispatchers.IO) {
                    val saved = saveScaledImageAndExtractSeed(context, uri, "nav_icon_${slot}_${System.currentTimeMillis()}.png", extractSeed = false)
                    if (saved != null && oldPath.isNotBlank() && oldPath != saved.first) runCatching { File(oldPath).delete() }
                    saved
                }
                if (result != null) {
                    update(prefs.withCustomNavIconPath(slot, result.first))
                } else {
                    Toast.makeText(context, "读取图标失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
        pendingNavSlotKey = ""
    }

    val currentTestVer = remember(context) { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "" }
    if (currentTestVer.isNotBlank()) {
        val verPrefix = if (dev.tsdroid.ui.theme.exclusiveThemes.isNotEmpty()) "当前测试版本" else "当前版本"
        Text("$verPrefix：$currentTestVer", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
    }

    val activeExclusive = exclusiveThemeOrNull(prefs.themePreset)
    val isBespoke = activeExclusive != null
    val modes = listOf(stringResource(R.string.theme_system), stringResource(R.string.theme_light), stringResource(R.string.theme_dark), "纯黑")
    val modeLabel = modes.getOrElse(prefs.mode) { modes[0] }
    val styleName = when (prefs.style) { UiStyle.ORIGINAL -> "原版"; UiStyle.MATERIAL3 -> "Material 3"; UiStyle.NEUMORPHISM -> "新拟态" }
    val accentNames = listOf(stringResource(R.string.theme_blue), stringResource(R.string.theme_violet), stringResource(R.string.theme_teal), stringResource(R.string.theme_rose), "暖阳橙", "冰川青")
    val paletteLabel = paletteStyles.getOrElse(prefs.colorStyle) { paletteStyles[0] }.first
    val chatPatternLabel = when (prefs.chatPattern) {
        ChatPattern.BREEZE -> "薄荷微风"; ChatPattern.COSMOS -> "星际漫游"; ChatPattern.OCEAN -> "海岛假日"
        ChatPattern.FOREST -> "森林露营"; ChatPattern.CAFE -> "午后咖啡"; ChatPattern.PLAIN -> "无涂鸦"
    }

    ThemeMiniPreview(
        radiusDp = draftRadius.roundToInt(), useGradient = prefs.gradient, useLiquid = prefs.style == UiStyle.ORIGINAL && prefs.liquid,
        wallpaperPath = if (isBespoke) "" else prefs.appWallpaperPath, wallpaperDim = draftDim.roundToInt(), wallpaperBlur = draftBlur.roundToInt(),
        uiOpacity = draftUiOpacity.roundToInt(), cardBorder = prefs.cardBorder, sessionAccentFill = prefs.sessionAccentFill,
        isSeaPuzzle = isBespoke, themePreset = prefs.themePreset, uiStyle = prefs.style, m3OutlinedCards = prefs.m3OutlinedCards,
        modifier = Modifier.align(Alignment.CenterHorizontally)
    )

    if (dev.tsdroid.ui.theme.exclusiveThemes.isNotEmpty()) {
        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(bottom = if (isBespoke) 12.dp else 4.dp)) {
                ThemePresetPicker(selectedId = prefs.themePreset, onSelect = { preset ->
                    if (preset.id in 1..4) {
                        val resetOverlay = if (prefs.themePreset == preset.id) prefs.themeOverlayStyle else 0
                        update(prefs.copy(
                            themePreset = preset.id,
                            themeOverlayStyle = resetOverlay,
                            style = UiStyle.MATERIAL3,
                            uiStyle = 1,
                            liquid = false,
                            gradient = true,
                            m3OutlinedCards = false,
                            uiOpacity = 84,
                            wallpaperDim = 24,
                            wallpaperBlur = 0,
                            cardBorder = false,
                            sessionAccentFill = true,
                            radius = 18,
                            dynamicColor = false,
                            seedFromWallpaper = false,
                            customAccentHex = "",
                            appWallpaperPath = "",
                            chatPattern = preset.chatPattern ?: prefs.chatPattern,
                            chatWallpaperPath = "",
                        ))
                    } else {
                        update(prefs.copy(themePreset = 0))
                    }
                })
                if (activeExclusive != null) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp).fillMaxWidth().clip(dev.tsdroid.ui.theme.exclusiveSmallShape(activeExclusive.id, RoundedCornerShape(14.dp))).background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)).padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${activeExclusive.title} · ${activeExclusive.subtitle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(activeExclusive.quote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f))
                        Text("已接管配色、壁纸、界面造型与底栏；此项仅测试版提供，切回「自由定制」即可恢复常规外观。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f))
                    }
                }
            }
        }
    }

    if (activeExclusive != null) {
        val currentOverlayLabel = activeExclusive.overlayOptions.getOrElse(prefs.themeOverlayStyle) { activeExclusive.overlayOptions.first() }
        AppCard(Modifier.fillMaxWidth()) {
            CollapsibleSettingsGroup(AppIcons.Tune, "专属主题设置", "$currentOverlayLabel · $modeLabel · 遮罩 ${draftDim.roundToInt()}%", bespokeExpanded, { bespokeExpanded = !bespokeExpanded }) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("悬浮窗造型", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        activeExclusive.overlayOptions.forEachIndexed { idx, label ->
                            val selected = prefs.themeOverlayStyle == idx
                            Column(
                                modifier = Modifier
                                    .clip(dev.tsdroid.ui.theme.exclusiveSmallShape(activeExclusive.id, RoundedCornerShape(14.dp)))
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else Color.Transparent)
                                    .clickable { update(prefs.copy(themeOverlayStyle = idx)) }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ExclusiveOverlayPreviewBadge(
                                    preset = activeExclusive.id,
                                    overlayStyle = idx,
                                    selected = selected,
                                    animate = prefs.themeMotion && !prefs.reducedMotion,
                                )
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Text("明暗模式", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        modes.forEachIndexed { i, label -> FilterChip(selected = prefs.mode == i, onClick = { update(prefs.copy(mode = i)) }, label = { Text(label) }) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("壁纸暗度遮罩", style = MaterialTheme.typography.labelLarge); Text("${draftDim.roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
                    Slider(value = draftDim, onValueChange = { draftDim = it }, onValueChangeFinished = { update(prefs.copy(wallpaperDim = draftDim.roundToInt())) }, valueRange = 0f..80f)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("壁纸模糊", style = MaterialTheme.typography.labelLarge); Text("${draftBlur.roundToInt()} dp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
                        Slider(value = draftBlur, onValueChange = { draftBlur = it }, onValueChangeFinished = { update(prefs.copy(wallpaperBlur = draftBlur.roundToInt())) }, valueRange = 0f..24f)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("界面卡片透明度", style = MaterialTheme.typography.labelLarge); Text("${draftUiOpacity.roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
                    Slider(value = draftUiOpacity, onValueChange = { draftUiOpacity = it }, onValueChangeFinished = { update(prefs.copy(uiOpacity = draftUiOpacity.roundToInt())) }, valueRange = 0f..100f)
                    if (dev.tsdroid.ui.theme.exclusiveNavIconSlots.isNotEmpty()) {
                        Text("底栏图标与表情包", style = MaterialTheme.typography.labelLarge)
                        Text(
                            "支持分别为不同底栏选项从相册导入 PNG / WebP / JPG 表情或贴纸。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        dev.tsdroid.ui.theme.exclusiveNavIconSlots.forEach { slot ->
                            val savedPath = prefs.customNavIconPath(slot.key)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    if (savedPath.isNotBlank()) "${slot.label}（已自定义）" else "${slot.label}（默认主题图标）",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = {
                                        pendingNavSlotKey = slot.key
                                        navIconPicker.launch("image/*")
                                    }) { Text("选图") }
                                    if (savedPath.isNotBlank()) {
                                        TextButton(onClick = {
                                            runCatching { File(savedPath).delete() }
                                            update(prefs.withCustomNavIconPath(slot.key, ""))
                                        }) { Text("恢复") }
                                    }
                                }
                            }
                        }
                    }
                }
                SettingsSwitchRow("显示专属小人立绘", prefs.themeShowChibi) { update(prefs.copy(themeShowChibi = it)) }
                SettingsSwitchRow("主题风格底栏", prefs.themeUdimoNav, subtitle = "主选项使用内置动物图标，其余选项自动区分图标") { update(prefs.copy(themeUdimoNav = it)) }
                SettingsSwitchRow("主题细部装饰", prefs.themeDecor, subtitle = "首页顶部与频道卡片顶沿的轻量化装饰元素") { update(prefs.copy(themeDecor = it)) }
                SettingsSwitchRow("主题彩蛋文案", prefs.themeEasterEggs, subtitle = "开启审核事件后使用贴合主题风格的进出提示") { update(prefs.copy(themeEasterEggs = it)) }
                SettingsSwitchRow("专属微动效", prefs.themeMotion) { update(prefs.copy(themeMotion = it)) }
                SettingsSwitchRow("主题描边高光", prefs.cardBorder, subtitle = "默认关闭，打开后为卡片与按钮添加双色描边") { update(prefs.copy(cardBorder = it)) }
                SettingsSwitchRow("会话卡片强调色填充", prefs.sessionAccentFill) { update(prefs.copy(sessionAccentFill = it)) }
                Spacer(Modifier.height(4.dp))
            }
        }
    } else {
        val styleSubtitle = if (prefs.style == UiStyle.MATERIAL3) "$styleName · $modeLabel" else "$styleName · $modeLabel · 圆角 ${draftRadius.roundToInt()}dp"
        val colorSubtitle = when {
            prefs.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> "跟随系统壁纸取色"
            prefs.seedFromWallpaper && prefs.appWallpaperPath.isNotBlank() -> "跟随软件壁纸取色 · $paletteLabel"
            customColor != null -> "自定义 ${prefs.customAccentHex.uppercase()} · $paletteLabel"
            else -> "${accentNames.getOrElse(prefs.accent) { accentNames[0] }} · $paletteLabel"
        }
        val wallpaperSubtitle = "${if (prefs.appWallpaperPath.isNotBlank()) "已设主页壁纸" else "默认背景"} · ${if (prefs.chatWallpaperPath.isNotBlank()) "相册聊天图" else chatPatternLabel}"
        val materialSubtitle = buildString {
            append("透明度 ${draftUiOpacity.roundToInt()}%")
            if (prefs.style == UiStyle.ORIGINAL && prefs.cardBorder) append(" · 高光描边")
            if (prefs.style == UiStyle.MATERIAL3 && prefs.m3OutlinedCards) append(" · 描边卡片")
            if (prefs.reducedMotion) append(" · 减少动效")
        }
        val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)

        AppCard(Modifier.fillMaxWidth()) {
            Column {
                CollapsibleSettingsGroup(AppIcons.Overlay, "界面风格与显示", styleSubtitle, "style" in expandedGroups, { toggleGroup("style") }) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(UiStyle.ORIGINAL to "原版", UiStyle.MATERIAL3 to "Material 3", UiStyle.NEUMORPHISM to "新拟态").forEach { (st, label) ->
                                FilterChip(selected = prefs.style == st, onClick = { update(prefs.copy(style = st, uiStyle = if (st == UiStyle.MATERIAL3) 1 else 0)) }, label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }, modifier = Modifier.weight(1f))
                            }
                        }
                        val styleHint = when (prefs.style) { UiStyle.ORIGINAL -> "液态玻璃悬浮底栏、通透高光与柔和渐变背景"; UiStyle.MATERIAL3 -> "Material 3 贴边底栏、悬浮按钮与清晰层级"; UiStyle.NEUMORPHISM -> "柔和立体浮雕卡片与拟物阴影深度" }
                        Text(styleHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(stringResource(R.string.theme_mode), style = MaterialTheme.typography.labelLarge)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            modes.forEachIndexed { i, label -> FilterChip(selected = prefs.mode == i, onClick = { update(prefs.copy(mode = i)) }, label = { Text(label) }) }
                        }
                        if (prefs.style != UiStyle.MATERIAL3) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text(stringResource(R.string.theme_radius), style = MaterialTheme.typography.labelLarge); Text("${draftRadius.roundToInt()} dp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
                            Slider(value = draftRadius, onValueChange = { draftRadius = it }, onValueChangeFinished = { update(prefs.copy(radius = draftRadius.roundToInt())) }, valueRange = 12f..30f)
                        }
                        if (prefs.style == UiStyle.NEUMORPHISM) {
                            PreferenceSlider(R.string.theme_neu_depth, prefs.neuDepth, 25..100, "%") { update(prefs.copy(neuDepth = it)) }
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = dividerColor)
                CollapsibleSettingsGroup(AppIcons.Palette, "配色与取色", colorSubtitle, "color" in expandedGroups, { toggleGroup("color") }) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val isAutoColor = (prefs.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) || (prefs.seedFromWallpaper && prefs.appWallpaperPath.isNotBlank())
                        if (isAutoColor) {
                            val srcLabel = if (prefs.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "当前跟随系统壁纸取色，点击下方色球可切回手动配色" else "当前跟随软件壁纸取色，点击下方色球可切回手动配色"
                            Text(srcLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 2.dp))
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp).alpha(if (isAutoColor) 0.48f else 1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            accents.forEachIndexed { i, color ->
                                val selected = !prefs.dynamicColor && !prefs.seedFromWallpaper && customColor == null && prefs.accent == i
                                TriToneAccentBall(seed = color, selected = selected, contentDescription = accentNames.getOrElse(i) { "颜色${i + 1}" }, onClick = { update(prefs.copy(themePreset = 0, accent = i, customAccentHex = "", dynamicColor = false, seedFromWallpaper = false)) })
                            }
                            Box(Modifier.size(42.dp).clip(CircleShape).background(customColor ?: MaterialTheme.colorScheme.surfaceContainerHighest).border(width = if (customColor != null) 2.5.dp else 1.dp, color = if (customColor != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape = CircleShape).clickable { showCustomHexDialog = true }, contentAlignment = Alignment.Center) {
                                if (customColor != null) Icon(AppIcons.Confirm, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                else Text("+", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            SettingsSwitchRow("跟随系统壁纸取色", prefs.dynamicColor) { update(prefs.copy(themePreset = 0, dynamicColor = it, seedFromWallpaper = if (it) false else prefs.seedFromWallpaper)) }
                        }
                        if (prefs.appWallpaperPath.isNotBlank()) {
                            SettingsSwitchRow("跟随软件壁纸取色", prefs.seedFromWallpaper) { update(prefs.copy(themePreset = 0, seedFromWallpaper = it, dynamicColor = if (it) false else prefs.dynamicColor)) }
                        }
                        if (!(prefs.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)) {
                            Box(Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth().clickable { showStyleMenu = true }.padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("色彩风格", style = MaterialTheme.typography.bodyLarge); Text(paletteLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
                                DropdownMenu(expanded = showStyleMenu, onDismissRequest = { showStyleMenu = false }) { paletteStyles.forEachIndexed { idx, (label, _) -> DropdownMenuItem(text = { Text(label) }, onClick = { update(prefs.copy(colorStyle = idx)); showStyleMenu = false }) } }
                            }
                            Box(Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth().clickable { showSpecMenu = true }.padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("色彩标准", style = MaterialTheme.typography.bodyLarge); Text(colorSpecOptions.getOrElse(prefs.colorSpec) { colorSpecOptions[1] }.first, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
                                DropdownMenu(expanded = showSpecMenu, onDismissRequest = { showSpecMenu = false }) { colorSpecOptions.forEachIndexed { idx, (label, _) -> DropdownMenuItem(text = { Text(label) }, onClick = { update(prefs.copy(colorSpec = idx)); showSpecMenu = false }) } }
                            }
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = dividerColor)
                CollapsibleSettingsGroup(AppIcons.Home, "壁纸与聊天背景", wallpaperSubtitle, "wallpaper" in expandedGroups, { toggleGroup("wallpaper") }) {
                    Column(Modifier.padding(bottom = 8.dp)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("主页壁纸", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { appWallpaperPicker.launch("image/*") }) { Text(if (prefs.appWallpaperPath.isNotBlank()) "更换图片" else "选择图片") }
                                if (prefs.appWallpaperPath.isNotBlank()) TextButton(onClick = { runCatching { File(prefs.appWallpaperPath).delete() }; update(prefs.copy(appWallpaperPath = "", seedFromWallpaper = false, wallpaperSeedHex = "")) }) { Text("清除") }
                            }
                        }
                        if (prefs.appWallpaperPath.isNotBlank()) {
                            Column(Modifier.padding(horizontal = 14.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("壁纸遮罩", style = MaterialTheme.typography.labelLarge); Text("${draftDim.roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
                                Slider(value = draftDim, onValueChange = { draftDim = it }, onValueChangeFinished = { update(prefs.copy(wallpaperDim = draftDim.roundToInt())) }, valueRange = 0f..80f)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("壁纸模糊", style = MaterialTheme.typography.labelLarge); Text("${draftBlur.roundToInt()} dp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
                                    Slider(value = draftBlur, onValueChange = { draftBlur = it }, onValueChangeFinished = { update(prefs.copy(wallpaperBlur = draftBlur.roundToInt())) }, valueRange = 0f..24f)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("聊天相册背景", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { chatWallpaperPicker.launch("image/*") }) { Text(if (prefs.chatWallpaperPath.isNotBlank()) "更换图片" else "相册选图") }
                                if (prefs.chatWallpaperPath.isNotBlank()) TextButton(onClick = { runCatching { File(prefs.chatWallpaperPath).delete() }; update(prefs.copy(chatWallpaperPath = "")) }) { Text("清除") }
                            }
                        }
                        if (prefs.chatWallpaperPath.isNotBlank()) Text("当前聊天背景使用相册图片，点选下方图案将替换为图案背景", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
                        ChatPatternPicker(prefs.chatPattern) { update(prefs.copy(chatPattern = it, chatWallpaperPath = "")) }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = dividerColor)
                CollapsibleSettingsGroup(AppIcons.Tune, "材质、透明度与动效", materialSubtitle, "material" in expandedGroups, { toggleGroup("material") }) {
                    Column(Modifier.padding(bottom = 8.dp)) {
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("界面透明度", style = MaterialTheme.typography.labelLarge); Text("${draftUiOpacity.roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
                            Slider(value = draftUiOpacity, onValueChange = { draftUiOpacity = it }, onValueChangeFinished = { update(prefs.copy(uiOpacity = draftUiOpacity.roundToInt())) }, valueRange = 0f..100f)
                        }
                        if (prefs.style != UiStyle.NEUMORPHISM) SettingsSwitchRow("会话卡片强调色填充", prefs.sessionAccentFill) { update(prefs.copy(sessionAccentFill = it)) }
                        when (prefs.style) {
                            UiStyle.ORIGINAL -> {
                                SettingsSwitchRow("卡片高光描边", prefs.cardBorder) { update(prefs.copy(cardBorder = it)) }
                                SettingsSwitchRow(stringResource(R.string.theme_gradient), prefs.gradient) { update(prefs.copy(gradient = it)) }
                                SettingsSwitchRow(stringResource(R.string.theme_water), prefs.liquid) { update(prefs.copy(liquid = it)) }
                            }
                            UiStyle.MATERIAL3 -> SettingsSwitchRow(stringResource(R.string.theme_m3_outlined), prefs.m3OutlinedCards) { update(prefs.copy(m3OutlinedCards = it)) }
                            UiStyle.NEUMORPHISM -> Unit
                        }
                        SettingsSwitchRow(stringResource(R.string.theme_motion), prefs.reducedMotion) { update(prefs.copy(reducedMotion = it)) }
                    }
                }
            }
        }
    }

    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 4.dp)) {
            SettingsSectionTitle("频道列表")
            SettingsSwitchRow(
                label = "紧凑型频道列表",
                checked = prefs.compactChannelTree,
                subtitle = "缩小频道与成员行距，同屏显示更多内容",
                onCheckedChange = { update(prefs.copy(compactChannelTree = it)) },
            )
            SettingsSwitchRow(
                label = "在频道前面显示客户端",
                checked = prefs.usersBeforeChannels,
                subtitle = "关闭后将先显示子频道，再显示当前频道成员",
                onCheckedChange = { update(prefs.copy(usersBeforeChannels = it)) },
            )
        }
    }

    AppCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clickable { showResetDialog = true }.padding(horizontal = 14.dp, vertical = 14.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("恢复默认外观", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Medium)
        }
    }
    Spacer(Modifier.height(20.dp).navigationBarsPadding())

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("恢复默认外观？") },
            text = { Text("确定要重置所有外观设置吗？这会恢复默认界面风格、主题配色、透明度与圆角，并清除已设置的自定义壁纸，操作无法撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    if (prefs.appWallpaperPath.isNotBlank()) runCatching { File(prefs.appWallpaperPath).delete() }
                    if (prefs.chatWallpaperPath.isNotBlank()) runCatching { File(prefs.chatWallpaperPath).delete() }
                    update(Appearance())
                    showResetDialog = false
                }) { Text("确认恢复", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("取消") } }
        )
    }

    if (showCustomHexDialog) {
        VisualColorPickerDialog(
            initialColor = customColor ?: accents[prefs.accent.coerceIn(0, accents.lastIndex)],
            onDismiss = { showCustomHexDialog = false },
            onConfirm = { picked ->
                val hex = "#%06X".format(picked.toArgb() and 0xFFFFFF)
                update(prefs.copy(themePreset = 0, customAccentHex = hex, dynamicColor = false, seedFromWallpaper = false))
                showCustomHexDialog = false
            }
        )
    }
}

@Composable
private fun CollapsibleSettingsGroup(
    icon: ImageVector,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val arrowRotation by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "accordionArrow")
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)), contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(19.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(imageVector = AppIcons.Expand, contentDescription = if (expanded) "收起" else "展开", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp).rotate(arrowRotation))
        }
        AnimatedVisibility(visible = expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.fillMaxWidth(), content = content)
        }
    }
}
