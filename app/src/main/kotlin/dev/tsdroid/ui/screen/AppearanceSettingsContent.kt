package dev.tsdroid.ui.screen

import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.tsdroid.data.Appearance
import dev.tsdroid.data.UiStyle
import dev.tsdroid.han.R
import dev.tsdroid.ui.component.AppCard
import dev.tsdroid.ui.component.ChatPatternPicker
import dev.tsdroid.ui.component.ThemePresetPicker
import dev.tsdroid.ui.component.UiStylePicker
import dev.tsdroid.ui.icon.AppIcons
import dev.tsdroid.ui.theme.accents
import dev.tsdroid.ui.theme.colorSpecOptions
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
                    val name = "custom_wallpaper_${System.currentTimeMillis()}.jpg"
                    val saved = saveScaledImageAndExtractSeed(context, uri, name, extractSeed = true)
                    if (saved != null && oldPath.isNotBlank() && oldPath != saved.first) {
                        runCatching { File(oldPath).delete() }
                    }
                    saved
                }
                if (result != null) {
                    update(
                        prefs.copy(
                            appWallpaperPath = result.first,
                            wallpaperSeedHex = result.second ?: prefs.wallpaperSeedHex,
                            seedFromWallpaper = if (result.second != null) true else prefs.seedFromWallpaper,
                            dynamicColor = false,
                        )
                    )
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
                    val name = "custom_chat_bg_${System.currentTimeMillis()}.jpg"
                    val saved = saveScaledImageAndExtractSeed(context, uri, name, extractSeed = false)
                    if (saved != null && oldPath.isNotBlank() && oldPath != saved.first) {
                        runCatching { File(oldPath).delete() }
                    }
                    saved
                }
                if (result != null) {
                    update(prefs.copy(chatWallpaperPath = result.first))
                } else {
                    Toast.makeText(context, "读取聊天背景失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val currentTestVer = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    }
    if (currentTestVer.isNotBlank()) {
        Text(
            "当前测试版本：$currentTestVer",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
    val isBespoke = prefs.themePreset == 1

    ThemeMiniPreview(
        radiusDp = draftRadius.roundToInt(),
        useGradient = prefs.gradient,
        useLiquid = prefs.style == UiStyle.ORIGINAL && prefs.liquid,
        wallpaperPath = if (isBespoke) "" else prefs.appWallpaperPath,
        wallpaperDim = draftDim.roundToInt(),
        wallpaperBlur = draftBlur.roundToInt(),
        uiOpacity = draftUiOpacity.roundToInt(),
        cardBorder = prefs.cardBorder,
        sessionAccentFill = prefs.sessionAccentFill,
        isSeaPuzzle = isBespoke,
            uiStyle = prefs.style,
            m3OutlinedCards = prefs.m3OutlinedCards,
        modifier = Modifier.align(Alignment.CenterHorizontally)
    )

    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(bottom = if (isBespoke) 12.dp else 4.dp)) {
            ThemePresetPicker(
                selectedId = prefs.themePreset,
                onSelect = { preset ->
                    when (preset.id) {
                        1 -> update(
                            prefs.copy(
                                themePreset = 1,
                                style = UiStyle.ORIGINAL,
                                uiStyle = 0,
                                liquid = true,
                                gradient = true,
                                uiOpacity = 74,
                                wallpaperDim = 34,
                                wallpaperBlur = 0,
                                cardBorder = true,
                                sessionAccentFill = true,
                                radius = 24,
                                dynamicColor = false,
                                seedFromWallpaper = false,
                                customAccentHex = "",
                                appWallpaperPath = "",
                                chatPattern = preset.chatPattern ?: prefs.chatPattern,
                                chatWallpaperPath = "",
                            )
                        )
                        else -> update(prefs.copy(themePreset = 0))
                    }
                }
            )
            if (isBespoke) {
                Column(
                    Modifier
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("图图石子 · 贝壳海屿", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text("「这片海很小，一枚贝壳就能承载」", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f))
                    Text("已全应用接管配色、主屏与聊天背景、落日海沫描边及底栏。如需手动选色或更换其他壁纸，请切回「自由定制」。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f))
                }
            }
        }
    }

    if (isBespoke) {
        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(bottom = 4.dp)) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("专属主题微调", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val modes = listOf(stringResource(R.string.theme_system), stringResource(R.string.theme_light), stringResource(R.string.theme_dark), "纯黑")
                        modes.forEachIndexed { i, label -> FilterChip(selected = prefs.mode == i, onClick = { update(prefs.copy(mode = i)) }, label = { Text(label) }) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("背景遮罩", style = MaterialTheme.typography.labelLarge)
                        Text("${draftDim.roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(value = draftDim, onValueChange = { draftDim = it }, onValueChangeFinished = { update(prefs.copy(wallpaperDim = draftDim.roundToInt())) }, valueRange = 0f..80f)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("背景模糊", style = MaterialTheme.typography.labelLarge)
                            Text("${draftBlur.roundToInt()} dp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(value = draftBlur, onValueChange = { draftBlur = it }, onValueChangeFinished = { update(prefs.copy(wallpaperBlur = draftBlur.roundToInt())) }, valueRange = 0f..24f)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("界面透明度", style = MaterialTheme.typography.labelLarge)
                        Text("${draftUiOpacity.roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(value = draftUiOpacity, onValueChange = { draftUiOpacity = it }, onValueChangeFinished = { update(prefs.copy(uiOpacity = draftUiOpacity.roundToInt())) }, valueRange = 0f..100f)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.theme_radius), style = MaterialTheme.typography.labelLarge)
                        Text("${draftRadius.roundToInt()} dp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(value = draftRadius, onValueChange = { draftRadius = it }, onValueChangeFinished = { update(prefs.copy(radius = draftRadius.roundToInt())) }, valueRange = 12f..30f)
                }
                SettingsSwitchRow("卡片高光描边", prefs.cardBorder) { update(prefs.copy(cardBorder = it)) }
                SettingsSwitchRow("会话卡片强调色填充", prefs.sessionAccentFill) { update(prefs.copy(sessionAccentFill = it)) }
                SettingsSwitchRow(stringResource(R.string.theme_motion), prefs.reducedMotion) { update(prefs.copy(reducedMotion = it)) }
            }
        }
    } else {
    
        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("界面风格", style = MaterialTheme.typography.titleMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(UiStyle.ORIGINAL to "原版", UiStyle.MATERIAL3 to "Material 3", UiStyle.NEUMORPHISM to "新拟态").forEach { (st, label) -> FilterChip(selected = prefs.style == st, onClick = { update(prefs.copy(style = st, uiStyle = if (st == UiStyle.MATERIAL3) 1 else 0)) }, label = { Text(label) }, modifier = Modifier.weight(1f)) } }
                                val styleHint = when (prefs.style) { UiStyle.ORIGINAL -> "液态玻璃悬浮底栏、通透高光与柔和渐变背景"; UiStyle.MATERIAL3 -> "Material 3 贴边底栏、悬浮按钮与清晰层级"; UiStyle.NEUMORPHISM -> "柔和立体浮雕卡片与拟物阴影深度" }; Text(styleHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      Text(stringResource(R.string.theme_mode), style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val modes = listOf(stringResource(R.string.theme_system), stringResource(R.string.theme_light), stringResource(R.string.theme_dark), "纯黑")
                    modes.forEachIndexed { i, label ->
                        FilterChip(selected = prefs.mode == i, onClick = { update(prefs.copy(mode = i)) }, label = { Text(label) })
                    }
                }
                if (prefs.style != UiStyle.MATERIAL3) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.theme_radius), style = MaterialTheme.typography.labelLarge)
                        Text("${draftRadius.roundToInt()} dp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(value = draftRadius, onValueChange = { draftRadius = it }, onValueChangeFinished = { update(prefs.copy(radius = draftRadius.roundToInt())) }, valueRange = 12f..30f)
                }
                if (prefs.style == UiStyle.NEUMORPHISM) {
                    PreferenceSlider(R.string.theme_neu_depth, prefs.neuDepth, 25..100, "%") {
                        update(prefs.copy(neuDepth = it))
                    }
                }
            }
        }

        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.theme_accent), style = MaterialTheme.typography.titleMedium)
                val names = listOf(stringResource(R.string.theme_blue), stringResource(R.string.theme_violet), stringResource(R.string.theme_teal), stringResource(R.string.theme_rose), "暖阳橙", "冰川青")
                val isAutoColor = (prefs.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) || (prefs.seedFromWallpaper && prefs.appWallpaperPath.isNotBlank())
                if (isAutoColor) {
                    val srcLabel = if (prefs.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "当前跟随系统壁纸取色，点击下方色球可切回手动配色" else "当前跟随软件壁纸取色，点击下方色球可切回手动配色"
                    Text(srcLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp).alpha(if (isAutoColor) 0.48f else 1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    accents.forEachIndexed { i, color ->
                        val name = names.getOrElse(i) { "颜色${i + 1}" }
                        val selected = !prefs.dynamicColor && !prefs.seedFromWallpaper && customColor == null && prefs.accent == i
                        TriToneAccentBall(
                            seed = color,
                            selected = selected,
                            contentDescription = name,
                            onClick = { update(prefs.copy(themePreset = 0, accent = i, customAccentHex = "", dynamicColor = false, seedFromWallpaper = false)) }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(customColor ?: MaterialTheme.colorScheme.surfaceContainerHighest)
                            .border(width = if (customColor != null) 2.5.dp else 1.dp, color = if (customColor != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape = CircleShape)
                            .clickable { showCustomHexDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        if (customColor != null) {
                            Icon(AppIcons.Confirm, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        } else {
                            Text("+", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SettingsSwitchRow("跟随系统壁纸取色", prefs.dynamicColor) {
                        update(prefs.copy(themePreset = 0, dynamicColor = it, seedFromWallpaper = if (it) false else prefs.seedFromWallpaper))
                    }
                }
                if (prefs.appWallpaperPath.isNotBlank()) {
                    SettingsSwitchRow("跟随软件壁纸取色", prefs.seedFromWallpaper) {
                        update(prefs.copy(themePreset = 0, seedFromWallpaper = it, dynamicColor = if (it) false else prefs.dynamicColor))
                    }
                }
                if (!(prefs.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)) {
                    Box(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().clickable { showStyleMenu = true }.padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("色彩风格", style = MaterialTheme.typography.bodyLarge)
                            Text(paletteStyles.getOrElse(prefs.colorStyle) { paletteStyles[0] }.first, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        DropdownMenu(expanded = showStyleMenu, onDismissRequest = { showStyleMenu = false }) {
                            paletteStyles.forEachIndexed { idx, (label, _) ->
                                DropdownMenuItem(text = { Text(label) }, onClick = { update(prefs.copy(colorStyle = idx)); showStyleMenu = false })
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().clickable { showSpecMenu = true }.padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("色彩标准", style = MaterialTheme.typography.bodyLarge)
                            Text(colorSpecOptions.getOrElse(prefs.colorSpec) { colorSpecOptions[1] }.first, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        DropdownMenu(expanded = showSpecMenu, onDismissRequest = { showSpecMenu = false }) {
                            colorSpecOptions.forEachIndexed { idx, (label, _) ->
                                DropdownMenuItem(text = { Text(label) }, onClick = { update(prefs.copy(colorSpec = idx)); showSpecMenu = false })
                            }
                        }
                    }
                }
            }
        }

        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(top = 6.dp, bottom = 4.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("主页壁纸", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { appWallpaperPicker.launch("image/*") }) { Text(if (prefs.appWallpaperPath.isNotBlank()) "更换图片" else "选择图片") }
                        if (prefs.appWallpaperPath.isNotBlank()) {
                            TextButton(onClick = {
                                runCatching { File(prefs.appWallpaperPath).delete() }
                                update(prefs.copy(appWallpaperPath = "", seedFromWallpaper = false, wallpaperSeedHex = ""))
                            }) { Text("清除") }
                        }
                    }
                }
                if (prefs.appWallpaperPath.isNotBlank()) {
                    Column(Modifier.padding(horizontal = 14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("壁纸遮罩", style = MaterialTheme.typography.labelLarge)
                            Text("${draftDim.roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(value = draftDim, onValueChange = { draftDim = it }, onValueChangeFinished = { update(prefs.copy(wallpaperDim = draftDim.roundToInt())) }, valueRange = 0f..80f)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("壁纸模糊", style = MaterialTheme.typography.labelLarge)
                                Text("${draftBlur.roundToInt()} dp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(value = draftBlur, onValueChange = { draftBlur = it }, onValueChangeFinished = { update(prefs.copy(wallpaperBlur = draftBlur.roundToInt())) }, valueRange = 0f..24f)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("聊天相册背景", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { chatWallpaperPicker.launch("image/*") }) { Text(if (prefs.chatWallpaperPath.isNotBlank()) "更换图片" else "相册选图") }
                        if (prefs.chatWallpaperPath.isNotBlank()) {
                            TextButton(onClick = {
                                runCatching { File(prefs.chatWallpaperPath).delete() }
                                update(prefs.copy(chatWallpaperPath = ""))
                            }) { Text("清除") }
                        }
                    }
                }
                if (prefs.chatWallpaperPath.isNotBlank()) {
                    Text("当前聊天背景使用相册图片，点选下方图案将替换为图案背景", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
                }
                ChatPatternPicker(prefs.chatPattern) { update(prefs.copy(chatPattern = it, chatWallpaperPath = "")) }
            }
        }

        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(bottom = 4.dp)) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("界面透明度", style = MaterialTheme.typography.labelLarge)
                        Text("${draftUiOpacity.roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(value = draftUiOpacity, onValueChange = { draftUiOpacity = it }, onValueChangeFinished = { update(prefs.copy(uiOpacity = draftUiOpacity.roundToInt())) }, valueRange = 0f..100f)
                }
                if (prefs.style != UiStyle.NEUMORPHISM) { SettingsSwitchRow("会话卡片强调色填充", prefs.sessionAccentFill) { update(prefs.copy(sessionAccentFill = it)) } }
                when (prefs.style) {
                    UiStyle.ORIGINAL -> {
                SettingsSwitchRow("卡片高光描边", prefs.cardBorder) { update(prefs.copy(cardBorder = it)) }
                        SettingsSwitchRow(stringResource(R.string.theme_gradient), prefs.gradient) { update(prefs.copy(gradient = it)) }
                        SettingsSwitchRow(stringResource(R.string.theme_water), prefs.liquid) { update(prefs.copy(liquid = it)) }
                    }
                    UiStyle.MATERIAL3 -> {
                        SettingsSwitchRow(stringResource(R.string.theme_m3_outlined), prefs.m3OutlinedCards) { update(prefs.copy(m3OutlinedCards = it)) }
                    }
                    UiStyle.NEUMORPHISM -> Unit
                }
                SettingsSwitchRow(stringResource(R.string.theme_motion), prefs.reducedMotion) { update(prefs.copy(reducedMotion = it)) }
            }
        }
    }

    AppCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clickable { showResetDialog = true }.padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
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
