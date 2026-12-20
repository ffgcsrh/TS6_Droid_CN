package dev.tsdroid.ui.screen

import android.app.Activity
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import android.graphics.Color as AndroidColor
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mikepenz.markdown.m3.Markdown
import dev.tsdroid.bridge.IdentityFileStore
import dev.tsdroid.bridge.MicMode
import dev.tsdroid.bridge.VadGate
import dev.tsdroid.data.Appearance
import dev.tsdroid.data.SettingsStore
import dev.tsdroid.han.R
import dev.tsdroid.ui.component.AppCard
import dev.tsdroid.ui.component.ChatPatternPicker
import dev.tsdroid.ui.component.ThemePresetPicker
import dev.tsdroid.ui.component.GlassDialog
import dev.tsdroid.ui.icon.AppIcons
import dev.tsdroid.ui.theme.LocalAppearance
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.tsdroid.ui.theme.LocalNightMode
import dev.tsdroid.ui.theme.accents
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import dev.tsdroid.ui.theme.colorSpecOptions
import dev.tsdroid.ui.theme.paletteStyles
import dev.tsdroid.ui.theme.parseHexColorOrNull
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream

@Composable
fun SettingsPage(
    section: Int?,
    onSection: (Int) -> Unit,
    onNavigateToAbout: () -> Unit,
    autoReconnect: Boolean,
    onAutoReconnectChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsStore = remember { SettingsStore(context) }
    val receivedPreviews by settingsStore.receivedPreviews.collectAsStateWithLifecycle(initialValue = false)
    val showLinkThumbnails by settingsStore.showLinkThumbnails.collectAsStateWithLifecycle(initialValue = false)
    val autoLoadImages by settingsStore.autoLoadImages.collectAsStateWithLifecycle(initialValue = false)
    // Default matches the store default (enabled) so the switch does not
    // flash off→on on first composition.
    val enableFloatingWindow by settingsStore.enableFloatingWindow.collectAsStateWithLifecycle(initialValue = true)
    val noiseSuppression by settingsStore.noiseSuppression.collectAsStateWithLifecycle(initialValue = true)
    // Default matches the store default (disabled) so the switch does not flash on→off.
    val keepAlive by settingsStore.keepAlive.collectAsStateWithLifecycle(initialValue = false)
    val audioGain by settingsStore.audioGain.collectAsStateWithLifecycle(initialValue = 1.0f)
    val micGain by settingsStore.micGain.collectAsStateWithLifecycle(initialValue = 1.0f)
    val micMode by settingsStore.micMode.collectAsStateWithLifecycle(initialValue = MicMode.PTT)
    val vadThreshold by settingsStore.vadThresholdDb.collectAsStateWithLifecycle(initialValue = VadGate.DEFAULT_THRESHOLD_DB)

    val languageOptions = listOf(
        "zh" to stringResource(R.string.language_simplified_chinese),
        "en" to stringResource(R.string.language_english),
        "fr" to stringResource(R.string.language_french),
    )
    val selectedLanguageTag by settingsStore.language.collectAsStateWithLifecycle(initialValue = "zh")
    val selectedLanguageLabel = languageOptions.firstOrNull { it.first == selectedLanguageTag }?.second
        ?: stringResource(R.string.language_simplified_chinese)
    var languageMenuExpanded by remember { mutableStateOf(false) }
    var pendingLanguageTag by remember { mutableStateOf<String?>(null) }
    var showLogViewer by remember { mutableStateOf(false) }
    val activity = context as? Activity

    pendingLanguageTag?.let { languageTag ->
        val label = languageOptions.firstOrNull { it.first == languageTag }?.second ?: languageTag
        GlassDialog(
            onDismissRequest = { pendingLanguageTag = null },
            title = stringResource(R.string.language_change_title),
            body = {
                Text(
                    text = stringResource(R.string.language_change_message, label),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingLanguageTag = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        settingsStore.setLanguage(languageTag)
                        activity?.recreate()
                    }
                    pendingLanguageTag = null
                }) {
                    Text(stringResource(R.string.restart))
                }
            },
        )
    }

    if (showLogViewer) {
        LogViewerDialog(onDismiss = { showLogViewer = false })
    }

    // ── 身份导出/导入 ──
    val identityStore = remember { IdentityFileStore(context) }
    var identityUid by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        identityUid = withContext(Dispatchers.IO) { identityStore.readUniqueId() }
    }
    val exportIdentityLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            identityStore.exportTo(out)
                        } ?: false
                    } catch (_: Exception) {
                        false
                    }
                }
                Toast.makeText(
                    context,
                    if (ok) R.string.identity_export_success else R.string.identity_export_failed,
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }
    val importIdentityLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            identityStore.importFrom(input)
                        } ?: false
                    } catch (_: Exception) {
                        false
                    }
                }
                if (ok) {
                    identityUid = withContext(Dispatchers.IO) { identityStore.readUniqueId() }
                    Toast.makeText(context, R.string.identity_import_success, Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, R.string.identity_import_failed, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val prefs = LocalAppearance.current
    val update: (Appearance) -> Unit = { value -> scope.launch { settingsStore.setAppearance(value) } }
    val scrollStates = rememberSaveableStateHolder()
    AnimatedContent(
        targetState = section ?: 0,
        transitionSpec = {
            val forward = targetState != 0
            if (prefs.reducedMotion) EnterTransition.None togetherWith ExitTransition.None
            else pageEnter(forward) togetherWith pageExit(forward)
        },
        label = "settingsSection",
    ) { page ->
        scrollStates.SaveableStateProvider(page) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 15.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (page) {
R.string.app_theme -> {
    var showCustomHexDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showStyleMenu by remember { mutableStateOf(false) }
    var showSpecMenu by remember { mutableStateOf(false) }
    var showUiStyleMenu by remember { mutableStateOf(false) }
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

    // 顶部：无文字极简实时预览图
    ThemeMiniPreview(
        radiusDp = draftRadius.roundToInt(),
        useGradient = prefs.gradient,
        useLiquid = prefs.uiStyle == 0 && prefs.liquid,
        wallpaperPath = if (isBespoke) "" else prefs.appWallpaperPath,
        wallpaperDim = draftDim.roundToInt(),
        wallpaperBlur = draftBlur.roundToInt(),
        uiOpacity = draftUiOpacity.roundToInt(),
        cardBorder = prefs.cardBorder,
        sessionAccentFill = prefs.sessionAccentFill,
        isSeaPuzzle = isBespoke,
        modifier = Modifier.align(Alignment.CenterHorizontally)
    )

    // 主入口卡片：主题方案
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(bottom = if (isBespoke) 12.dp else 4.dp)) {
            Text("主题方案", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
            ThemePresetPicker(
                selectedId = prefs.themePreset,
                onSelect = { preset ->
                    when (preset.id) {
                        1 -> update(
                            prefs.copy(
                                themePreset = 1,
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
    // 卡片 1：界面风格与显示
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("界面风格", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = prefs.uiStyle == 0,
                    onClick = { update(prefs.copy(uiStyle = 0, liquid = true, gradient = true)) },
                    label = { Text("液态玻璃") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = prefs.uiStyle == 1,
                    onClick = { update(prefs.copy(uiStyle = 1, liquid = false, gradient = false)) },
                    label = { Text("Material 3") },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val modes = listOf(
                    stringResource(R.string.theme_system),
                    stringResource(R.string.theme_light),
                    stringResource(R.string.theme_dark),
                    "纯黑",
                )
                modes.forEachIndexed { i, label ->
                    FilterChip(
                        selected = prefs.mode == i,
                        onClick = { update(prefs.copy(mode = i)) },
                        label = { Text(label) }
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.theme_radius), style = MaterialTheme.typography.labelLarge)
                Text("${draftRadius.roundToInt()} dp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Slider(
                value = draftRadius,
                onValueChange = { draftRadius = it },
                onValueChangeFinished = { update(prefs.copy(radius = draftRadius.roundToInt())) },
                valueRange = 12f..30f
            )
        }
    }

    // 卡片 2：配色方案（三色球 + 彩虹选色 + 风格/标准）
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
           Text(stringResource(R.string.theme_accent), style = MaterialTheme.typography.titleMedium)
            val names = listOf(
                stringResource(R.string.theme_blue),
                stringResource(R.string.theme_violet),
                stringResource(R.string.theme_teal),
                stringResource(R.string.theme_rose),
                "暖阳橙",
                "冰川青",
            )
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
                        onClick = {
                            update(prefs.copy(themePreset = 0, accent = i, customAccentHex = "", dynamicColor = false, seedFromWallpaper = false))
                        }
                    )
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(customColor ?: MaterialTheme.colorScheme.surfaceContainerHighest)
                        .border(
                            width = if (customColor != null) 2.5.dp else 1.dp,
                            color = if (customColor != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        )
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
                Row(
                    Modifier.fillMaxWidth().clickable { showStyleMenu = true }.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("色彩风格", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        paletteStyles.getOrElse(prefs.colorStyle) { paletteStyles[0] }.first,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                DropdownMenu(expanded = showStyleMenu, onDismissRequest = { showStyleMenu = false }) {
                    paletteStyles.forEachIndexed { idx, (label, _) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = { update(prefs.copy(colorStyle = idx)); showStyleMenu = false }
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().clickable { showSpecMenu = true }.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("色彩标准", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        colorSpecOptions.getOrElse(prefs.colorSpec) { colorSpecOptions[1] }.first,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                DropdownMenu(expanded = showSpecMenu, onDismissRequest = { showSpecMenu = false }) {
                    colorSpecOptions.forEachIndexed { idx, (label, _) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = { update(prefs.copy(colorSpec = idx)); showSpecMenu = false }
                        )
                    }
                }
            }}
            }
        }
    }

    // 卡片 3：壁纸与背景（合并主页壁纸 + 遮罩/模糊 + 聊天背景）
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(top = 6.dp, bottom = 4.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                    Slider(
                        value = draftDim,
                        onValueChange = { draftDim = it },
                        onValueChangeFinished = { update(prefs.copy(wallpaperDim = draftDim.roundToInt())) },
                        valueRange = 0f..80f
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("壁纸模糊", style = MaterialTheme.typography.labelLarge)
                            Text("${draftBlur.roundToInt()} dp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = draftBlur,
                            onValueChange = { draftBlur = it },
                            onValueChangeFinished = { update(prefs.copy(wallpaperBlur = draftBlur.roundToInt())) },
                            valueRange = 0f..24f
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("聊天相册背景", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { chatWallpaperPicker.launch("image/*") }) {
                        Text(if (prefs.chatWallpaperPath.isNotBlank()) "更换图片" else "相册选图")
                    }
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
            ChatPatternPicker(prefs.chatPattern) {
                update(prefs.copy(chatPattern = it, chatWallpaperPath = ""))
            }
        }
    }

    // 卡片 4：材质、描边与动效
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(bottom = 4.dp)) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("界面透明度", style = MaterialTheme.typography.labelLarge)
                    Text("${draftUiOpacity.roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = draftUiOpacity,
                    onValueChange = { draftUiOpacity = it },
                    onValueChangeFinished = { update(prefs.copy(uiOpacity = draftUiOpacity.roundToInt())) },
                    valueRange = 0f..100f
                )
            }
            SettingsSwitchRow("卡片高光描边", prefs.cardBorder) {
                update(prefs.copy(cardBorder = it))
            }
            SettingsSwitchRow("会话卡片强调色填充", prefs.sessionAccentFill) {
                update(prefs.copy(sessionAccentFill = it))
            }
            if (prefs.uiStyle == 0) {
                SettingsSwitchRow(stringResource(R.string.theme_gradient), prefs.gradient) {
                    update(prefs.copy(gradient = it))
                }
                SettingsSwitchRow(stringResource(R.string.theme_water), prefs.liquid) {
                    update(prefs.copy(liquid = it))
                }
            }
            SettingsSwitchRow(stringResource(R.string.theme_motion), prefs.reducedMotion) {
                update(prefs.copy(reducedMotion = it))
            }
        }
    }

    }

    // 恢复默认外观（带二次确认警告）
    AppCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { showResetDialog = true }
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "恢复默认外观",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Medium
            )
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("恢复默认外观？") },
            text = { Text("确定要重置所有外观设置吗？这会恢复默认界面风格、主题配色、透明度与圆角，并清除已设置的自定义壁纸，操作无法撤销。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (prefs.appWallpaperPath.isNotBlank()) runCatching { File(prefs.appWallpaperPath).delete() }
                        if (prefs.chatWallpaperPath.isNotBlank()) runCatching { File(prefs.chatWallpaperPath).delete() }
                        update(Appearance())
                        showResetDialog = false
                    }
                ) {
                    Text("确认恢复", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("取消") }
            }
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
                R.string.overlay_title -> {
                        AppCard(Modifier.fillMaxWidth()) {
                            Column {
                                // 悬浮窗
                                SettingsSwitchRow(
                                    label = stringResource(R.string.enable_floating_window),
                                    checked = enableFloatingWindow,
                                    onCheckedChange = { enabled ->
                                        scope.launch { settingsStore.setEnableFloatingWindow(enabled) }
                                        if (enabled && !canDrawOverlays(context)) {
                                            // The window cannot appear without this, and only the system settings can
                                            // grant it — so say why, and open that page. Previously the app asked for
                                            // it on the way to the background, where the prompt came out of nowhere.
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.overlay_permission_needed),
                                                Toast.LENGTH_LONG,
                                            ).show()
                                            context.startActivity(
                                                Intent(
                                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                    Uri.parse("package:${context.packageName}"),
                                                ),
                                            )
                                        }
                                    },
                                )
                                SettingsSwitchRow(stringResource(R.string.overlay_mini), prefs.startCollapsed) {
                                    update(prefs.copy(startCollapsed = it))
                                }
                                Column(Modifier.padding(horizontal = 16.dp)) {
                                    PreferenceSlider(R.string.overlay_alpha, prefs.overlayOpacity, 45..100, "%") {
                                        update(prefs.copy(overlayOpacity = it))
                                    }
                                }
                            }
                        }
                        OverlaySample()
                    }
                    R.string.section_audio -> {
                        // ── 音频 ──
                        AppCard(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                SettingsSectionTitle(stringResource(R.string.section_audio))

                                SettingsSwitchRow("不抢占媒体音频焦点（PiliPlus 看视频不暂停）", prefs.avoidMediaFocusSteal) {
                                    update(prefs.copy(avoidMediaFocusSteal = it))
                                }

                                // 扬声器音量增益（0% = 静音）
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                    var gainValue by remember(audioGain) { mutableFloatStateOf(audioGain) }
                                    Text(
                                        text = "${stringResource(R.string.audio_gain)} : ${stringResource(R.string.gain_percent, (gainValue * 100).roundToInt())}",
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Slider(
                                        value = gainValue,
                                        onValueChange = { gainValue = it },
                                        onValueChangeFinished = { scope.launch { settingsStore.setAudioGain(gainValue) } },
                                        valueRange = 0.0f..8.0f,
                                        steps = 31,
                                    )
                                }

                                // 麦克风增益（0% = 关麦；超过 100% 由软限幅防破音）
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                    var micGainValue by remember(micGain) { mutableFloatStateOf(micGain) }
                                    Text(
                                        text = "${stringResource(R.string.mic_gain)} : ${stringResource(R.string.gain_percent, (micGainValue * 100).roundToInt())}",
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Slider(
                                        value = micGainValue,
                                        onValueChange = { micGainValue = it },
                                        onValueChangeFinished = { scope.launch { settingsStore.setMicGain(micGainValue) } },
                                        valueRange = 0.0f..4.0f,
                                        steps = 15,
                                    )
                                }

                                // 麦克风降噪
                                SettingsSwitchRow(
                                    label = stringResource(R.string.noise_suppression),
                                    checked = noiseSuppression,
                                    onCheckedChange = { scope.launch { settingsStore.setNoiseSuppression(it) } },
                                )

                                // ── 麦克风模式：按住说话 / 语音激活 / 开放麦克风 ──
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                    Text(
                                        text = stringResource(R.string.mic_mode),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        FilterChip(
                                            selected = micMode == MicMode.PTT,
                                            onClick = { scope.launch { settingsStore.setMicMode(MicMode.PTT) } },
                                            label = { Text(stringResource(R.string.push_to_talk)) },
                                        )
                                        FilterChip(
                                            selected = micMode == MicMode.VAD,
                                            onClick = { scope.launch { settingsStore.setMicMode(MicMode.VAD) } },
                                            label = { Text(stringResource(R.string.mic_mode_vad)) },
                                        )
                                        FilterChip(
                                            selected = micMode == MicMode.OPEN,
                                            onClick = { scope.launch { settingsStore.setMicMode(MicMode.OPEN) } },
                                            label = { Text(stringResource(R.string.mic_mode_open)) },
                                        )
                                    }
                                    if (micMode == MicMode.VAD) {
                                        var thresholdValue by remember(vadThreshold) { mutableFloatStateOf(vadThreshold) }
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = stringResource(R.string.vad_threshold, thresholdValue.roundToInt()),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        Slider(
                                            value = thresholdValue,
                                            onValueChange = { thresholdValue = it },
                                            onValueChangeFinished = {
                                                scope.launch { settingsStore.setVadThresholdDb(thresholdValue) }
                                            },
                                            valueRange = -70f..-15f,
                                            steps = 54,
                                        )
                                        Text(
                                            text = stringResource(R.string.vad_threshold_hint),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    R.string.identity_section -> {
                        AppCard(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                SettingsSectionTitle(stringResource(R.string.identity_section))
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                    Text(
                                        text = identityUid?.let { stringResource(R.string.identity_uid, it) }
                                            ?: stringResource(R.string.identity_uid_none),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        OutlinedButton(
                                            onClick = { exportIdentityLauncher.launch("ts6droid_identity.ini") },
                                            enabled = identityUid != null,
                                        ) {
                                            Text(stringResource(R.string.identity_export))
                                        }
                                        OutlinedButton(onClick = { importIdentityLauncher.launch(arrayOf("*/*")) }) {
                                            Text(stringResource(R.string.identity_import))
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.identity_warning),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    R.string.section_chat -> {
                        // ── 聊天 ──
                        AppCard(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                SettingsSectionTitle(stringResource(R.string.section_chat))

                                SettingsSwitchRow(
                                    label = stringResource(R.string.show_link_thumbnails),
                                    checked = showLinkThumbnails,
                                    onCheckedChange = { scope.launch { settingsStore.setShowLinkThumbnails(it) } },
                                )
                                SettingsSwitchRow(
                                    label = stringResource(R.string.auto_load_images),
                                    checked = autoLoadImages,
                                    onCheckedChange = { scope.launch { settingsStore.setAutoLoadImages(it) } },
                                )
                                SettingsSwitchRow(
                                    label = stringResource(R.string.received_previews),
                                    checked = receivedPreviews,
                                    onCheckedChange = { scope.launch { settingsStore.setReceivedPreviews(it) } },
                                )
                                Text(stringResource(R.string.preview_privacy), Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    R.string.section_more -> {
                        // ── 更多 ──
                        AppCard(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                SettingsSectionTitle(stringResource(R.string.section_more))

                                // 在卡片内展开三个语言选项。
                                SettingsClickableRow(
                                    label = stringResource(R.string.language_change_title),
                                    onClick = { languageMenuExpanded = !languageMenuExpanded },
                                    trailing = {
                                        Text(
                                            text = selectedLanguageLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = LocalContentColor.current.copy(alpha = 0.72f),
                                        )
                                    },
                                )
                                if (languageMenuExpanded) {
                                    languageOptions.forEach { (tag, label) ->
                                        LanguageOptionRow(
                                            label = label,
                                            selected = tag == selectedLanguageTag,
                                            onClick = {
                                                languageMenuExpanded = false
                                                pendingLanguageTag = tag
                                            },
                                        )
                                    }
                                }

                                // 检查更新
                                UpdateCheckRow(context)

                                // 诊断日志 — reads this process's own logcat, so it also covers
                                // the native tslib output; the viewer handles refresh itself.
                                SettingsClickableRow(
                                    label = stringResource(R.string.diag_log_title),
                                    subtitle = stringResource(R.string.diag_log_hint),
                                    onClick = { showLogViewer = true },
                                )

                                // 关于软件 — last row of the page, where a footer item belongs.
                                SettingsClickableRow(
                                    label = stringResource(R.string.about_software),
                                    onClick = onNavigateToAbout,
                                )
                            }
                        }
                    }
                    else -> {
                        AppCard(Modifier.fillMaxWidth()) {
                            Column {
                                SectionLink(AppIcons.Palette, R.string.app_theme, onSection)
                                SectionLink(AppIcons.Overlay, R.string.overlay_title, onSection)
                            }
                        }
                        AppCard(Modifier.fillMaxWidth()) {
                            Column {
                                SectionLink(AppIcons.MicOn, R.string.section_audio, onSection)
                                SectionLink(AppIcons.Sms, R.string.section_chat, onSection)
                                SettingsSwitchRow(
                                    label = stringResource(R.string.auto_reconnect),
                                    checked = autoReconnect,
                                    onCheckedChange = onAutoReconnectChange,
                                )
                                SettingsSwitchRow(
                                    label = stringResource(R.string.keep_alive_switch),
                                    checked = keepAlive,
                                    onCheckedChange = { scope.launch { settingsStore.setKeepAlive(it) } },
                                )
                            }
                        }
                        AppCard(Modifier.fillMaxWidth()) {
                            Column {
                                SectionLink(AppIcons.Identity, R.string.identity_section, onSection)
                                SectionLink(AppIcons.Tune, R.string.section_more, onSection)
                            }
                        }
                        val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
                        Text("TS6 Droid v$version", Modifier.align(Alignment.CenterHorizontally),
                            style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(86.dp).navigationBarsPadding())
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLink(icon: ImageVector, label: Int, open: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { open(label) }.heightIn(min = 58.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).background(MaterialTheme.colorScheme.primaryContainer,
            androidx.compose.foundation.shape.RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Icon(Icons.AutoMirrored.Filled.NavigateNext, null, Modifier.size(18.dp))
    }
}

@Composable
private fun PreferenceSlider(label: Int, current: Int, range: IntRange, suffix: String, commit: (Int) -> Unit) {
    var value by remember(current) { mutableFloatStateOf(current.toFloat()) }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(stringResource(label), Modifier.weight(1f))
        Text("${value.roundToInt()}$suffix", color = MaterialTheme.colorScheme.primary)
    }
    Slider(value, onValueChange = { value = it }, onValueChangeFinished = { commit(value.roundToInt()) },
        valueRange = range.first.toFloat()..range.last.toFloat())
}

@Composable
private fun OverlaySample() {
    val prefs = LocalAppearance.current
    var collapsed by remember(prefs.startCollapsed) { mutableStateOf(prefs.startCollapsed) }
    Box(
        Modifier.fillMaxWidth().height(184.dp).background(
            androidx.compose.ui.graphics.Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.surfaceContainerHighest),
            ),
            androidx.compose.foundation.shape.RoundedCornerShape(prefs.radius.dp),
        ).padding(16.dp), contentAlignment = Alignment.CenterEnd,
    ) {
        AppCard(Modifier.clickable { collapsed = !collapsed }.graphicsLayer { alpha = prefs.overlayOpacity / 100f },
            shape = if (collapsed) CircleShape else androidx.compose.foundation.shape.RoundedCornerShape(prefs.radius.dp)) {
            if (collapsed) {
                Box(Modifier.size(56.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(AppIcons.Headset, stringResource(R.string.overlay_preview), Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.primary)
                }
            } else {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(stringResource(R.string.overlay_preview) + " · TS6 Droid")
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Icon(AppIcons.MicOn, null)
                        Icon(AppIcons.SpeakerOn, null)
                        Icon(AppIcons.Sms, null)
                    }
                }
            }
        }
    }
}

// ── 可复用组件 ──

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = LocalContentColor.current.copy(alpha = 0.75f),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsClickableRow(
    label: String,
    subtitle: String? = null,
    onClick: () -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {
        Icon(
            Icons.AutoMirrored.Filled.NavigateNext,
            null,
            tint = LocalContentColor.current.copy(alpha = 0.6f),
        )
    },
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalContentColor.current.copy(alpha = 0.72f),
                )
            }
        }
        trailing()
    }
}


@Composable
private fun LanguageOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            // Indented one step further than the row it belongs to, so the choice reads as a
            // sub-item rather than as another setting.
            .padding(start = 32.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) MaterialTheme.colorScheme.primary
            else LocalContentColor.current.copy(alpha = 0.85f),
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = AppIcons.Confirm,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

// ── 悬浮窗权限 ──

/** Whether the app may draw over other apps, i.e. whether the floating window can appear at all. */
private fun canDrawOverlays(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

// ── 检查更新 ──

@Composable
private fun UpdateCheckRow(context: Context) {
    val scope = rememberCoroutineScope()
    val versionName = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    } catch (_: Exception) { "" }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<dev.tsdroid.update.UpdateInfo?>(null) }
    var updateError by remember { mutableStateOf<String?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var isLatestVersion by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var downloadError by remember { mutableStateOf<String?>(null) }

    if (showUpdateDialog && updateInfo != null) {
        GlassDialog(
            onDismissRequest = { if (!isDownloading) { showUpdateDialog = false } },
            title = stringResource(R.string.update_available, updateInfo!!.versionName),
            body = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (isDownloading) {
                        if (downloadProgress >= 0f) {
                            Text("${stringResource(R.string.update_downloading)} ${(downloadProgress * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(progress = { downloadProgress }, modifier = Modifier.fillMaxWidth())
                        } else {
                            // Total size unknown (chunked transfer) — indeterminate progress
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.update_downloading), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        downloadError?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        val changelog = updateInfo!!.changelog
                        if (changelog.isBlank()) {
                            Text(
                                text = stringResource(R.string.update_no_changelog),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        } else {
                            Markdown(
                                content = changelog.take(4000),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }) { Text(stringResource(R.string.update_later)) }
            },
            confirmButton = {
                if (!isDownloading) {
                    FilledTonalButton(onClick = {
                        isDownloading = true
                        downloadError = null
                        downloadProgress = 0f
                        scope.launch {
                            dev.tsdroid.update.InAppUpdater.downloadAndInstall(
                                context = context,
                                downloadUrl = updateInfo!!.downloadUrl,
                                onProgress = { progress ->
                                    downloadProgress = progress.progress
                                    if (progress.state == dev.tsdroid.update.InAppUpdater.DownloadState.FAILED) {
                                        downloadError = progress.error
                                        isDownloading = false
                                    } else if (progress.state == dev.tsdroid.update.InAppUpdater.DownloadState.DONE) {
                                        showUpdateDialog = false
                                    }
                                }
                            )
                            isDownloading = false
                        }
                    }) { Text(stringResource(R.string.update_download)) }
                }
            },
        )
    }

    SettingsClickableRow(
        label = stringResource(R.string.update_check),
        onClick = {
            if (!isCheckingUpdate) {
                isCheckingUpdate = true; isLatestVersion = false; updateInfo = null; updateError = null
                scope.launch {
                    val result = dev.tsdroid.update.UpdateChecker.checkForUpdate(versionName)
                    updateInfo = result.update
                    updateError = result.error
                    if (result.update != null) showUpdateDialog = true
                    else if (result.error == null) isLatestVersion = true
                    isCheckingUpdate = false
                }
            }
        },
        trailing = {
            when {
                isCheckingUpdate -> CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                updateInfo != null -> Text(stringResource(R.string.update_found), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                updateError != null -> Text(updateError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                isLatestVersion -> Text(stringResource(R.string.update_already_latest), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> {}
            }
        },
    )
}

@Composable
private fun ThemeMiniPreview(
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
    modifier: Modifier = Modifier,
) {
    val cardCorner = RoundedCornerShape((radiusDp * 0.62f).coerceIn(8f, 18f).dp)
    val outerShape = RoundedCornerShape(24.dp)
    val colors = MaterialTheme.colorScheme
    val alpha = (uiOpacity / 100f).coerceIn(0f, 1f)
    val bgTop = if (useGradient) colors.primaryContainer else colors.background
    val bgBottom = colors.background
    val cardBg = (if (useLiquid) colors.surfaceContainer else colors.surfaceContainerHigh).copy(alpha = alpha)
    val sessionBg = if (sessionAccentFill) colors.primaryContainer.copy(alpha = alpha) else cardBg
    val sessionInk = if (sessionAccentFill) colors.onPrimaryContainer else colors.onSurface
    val cardStroke = when {
        !cardBorder -> Modifier
        isSeaPuzzle -> Modifier.border(0.9.dp, Brush.linearGradient(listOf(Color(0xFFFFB478).copy(alpha = 0.75f), Color(0xFF7CC7D6).copy(alpha = 0.55f))), cardCorner)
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
        if (wallBitmap == null && isSeaPuzzle) {
            val dark = LocalNightMode.current
            val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && wallpaperBlur > 0) {
                Modifier.blur((wallpaperBlur * 0.45f).dp)
            } else Modifier
            Image(
                painter = painterResource(R.drawable.theme_fatutu_bg),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(blurMod)
            )
            Box(
                Modifier.fillMaxSize().background(
                    (if (dark) Color(0xFF0A1D2B) else Color(0xFFF6EFE6)).copy(alpha = (wallpaperDim / 100f).coerceIn(0f, 0.8f))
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

@Composable
private fun VisualColorPickerDialog(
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
private fun TriToneAccentBall(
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
private fun saveScaledImageAndExtractSeed(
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

private fun extractVibrantHex(bitmap: Bitmap): String {
val thumb = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
var bestColor = android.graphics.Color.rgb(41, 98, 255)
var bestScore = -1f
val hsv = FloatArray(3)
for (y in 0 until thumb.height) {
for (x in 0 until thumb.width) {
val c = thumb.getPixel(x, y)
android.graphics.Color.colorToHSV(c, hsv)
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
