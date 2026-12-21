package dev.tsdroid.ui.screen

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import dev.tsdroid.data.UiStyle
import dev.tsdroid.han.R
import dev.tsdroid.service.SoundCue
import dev.tsdroid.service.SoundCuePlayer
import dev.tsdroid.service.TsConnectionService
import dev.tsdroid.ui.component.AppCard
import dev.tsdroid.ui.component.AppFilterChip
import dev.tsdroid.ui.component.AppSlider
import dev.tsdroid.ui.component.AppSwitch
import dev.tsdroid.ui.component.AppTextButton
import dev.tsdroid.ui.component.AppTonalButton
import dev.tsdroid.ui.component.ChatPatternPicker
import dev.tsdroid.ui.component.GlassDialog
import dev.tsdroid.ui.component.UiStylePicker
import dev.tsdroid.ui.component.uiStyleLabelRes
import dev.tsdroid.ui.icon.AppIcons
import dev.tsdroid.ui.theme.LocalAppearance
import dev.tsdroid.ui.theme.LocalNeuPalette
import dev.tsdroid.ui.theme.LocalUiStyle
import dev.tsdroid.ui.theme.NeuSurfaceStyle
import dev.tsdroid.ui.theme.accents
import dev.tsdroid.ui.theme.neuSurface
import dev.tsdroid.ui.theme.supportsDynamicColor
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
                AppTextButton(onClick = { pendingLanguageTag = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            confirmButton = {
                AppTextButton(onClick = {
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
            val spacing = if (LocalUiStyle.current == UiStyle.NEUMORPHISM) 16.dp else 12.dp
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(spacing),
            ) {
                when (page) {
                    R.string.app_theme -> {
                                   AppearanceSettingsContent(
                                       context = context,
                                       prefs = prefs,
                                       update = update,
                                       scope = scope,
                                       )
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
                                SettingsSwitchRow("不中断媒体播放", prefs.avoidMediaFocusSteal, subtitle = "语音或悬浮窗运行时不暂停音乐与视频") {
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
                                    AppSlider(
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
                                    AppSlider(
                                        value = micGainValue,
                                        onValueChange = { micGainValue = it },
                                        onValueChangeFinished = { scope.launch { settingsStore.setMicGain(micGainValue) } },
                                        valueRange = 0.0f..4.0f,
                                        steps = 15,
                                    )
                                }

                                // 麦克风降噪
                                SettingsSwitchRow(
                                    label = "噪声消除", subtitle = "消除麦克风输入信号中的背景噪音",
                                    checked = noiseSuppression,
                                    onCheckedChange = { scope.launch { settingsStore.setNoiseSuppression(it) } },
                                )
                                SettingsSwitchRow("回声消除", prefs.aecEnabled, subtitle = "调整输入信号以减少周围环境的回声") { update(prefs.copy(aecEnabled = it)) }
                                SettingsSwitchRow("自动增益控制", prefs.agcEnabled, subtitle = "自动均衡麦克风输入音量") { update(prefs.copy(agcEnabled = it)) }; Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) { var duckOnTalkValue by remember(prefs.duckOnTalkPercent) { mutableFloatStateOf(prefs.duckOnTalkPercent.toFloat()) }; val duckOnTalk = ((duckOnTalkValue / 10f).roundToInt() * 10).coerceIn(0, 80); Text(text = "发言时减弱他人音量：${if (duckOnTalk == 0) "关闭" else "${duckOnTalk}%"}", style = MaterialTheme.typography.bodyLarge); Text(text = "在您发言时，降低其他用户的音量", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(4.dp)); AppSlider(value = duckOnTalkValue, onValueChange = { duckOnTalkValue = ((it / 10f).roundToInt() * 10).coerceIn(0, 80).toFloat() }, onValueChangeFinished = { val snapped = ((duckOnTalkValue / 10f).roundToInt() * 10).coerceIn(0, 80); scope.launch { settingsStore.setDuckOnTalkPercent(snapped) } }, valueRange = 0f..80f, steps = 7) }
                                SettingsSectionTitle("声音通知")
                                SettingsSwitchRow("启用提示音", prefs.soundCuesEnabled, subtitle = "遵循系统静音与免打扰设置") { update(prefs.copy(soundCuesEnabled = it)) }
                                if (prefs.soundCuesEnabled) {
                                    var pickingCue by remember { mutableStateOf<SoundCue?>(null) }
                                    var cueVersion by remember { mutableIntStateOf(0) }
                                    val cuePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                                        val target = pickingCue
                                        pickingCue = null
                                        if (uri != null && target != null) {
                                            if (SoundCuePlayer.importCustomCue(context, target, uri)) {
                                                cueVersion++
                                                SoundCuePlayer(context).play(target, force = true)
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                        var cueVol by remember(prefs.soundCuesVolume) { mutableFloatStateOf(prefs.soundCuesVolume.toFloat()) }
                                        Text(text = "提示音音量 : ${cueVol.roundToInt()}%", style = MaterialTheme.typography.bodyLarge)
                                        Spacer(Modifier.height(4.dp))
                                        Slider(value = cueVol, onValueChange = { cueVol = it }, onValueChangeFinished = { update(prefs.copy(soundCuesVolume = cueVol.roundToInt().coerceIn(0, 100))) }, valueRange = 0f..100f)
                                    }
                                    SettingsSwitchRow("进出频道提示音", prefs.soundCuesChannelEvents) { update(prefs.copy(soundCuesChannelEvents = it)) }
                                    SettingsSwitchRow("开关麦提示音", prefs.soundCuesMuteToggle) { update(prefs.copy(soundCuesMuteToggle = it)) }
                                    SettingsSwitchRow("收到消息与戳人提示音", prefs.soundCueMessageEnabled, subtitle = "收到频道/私聊消息或戳人时播放提示音") { scope.launch { settingsStore.setSoundCueMessageEnabled(it) } }
                                    SettingsSectionTitle("自定义提示音")
                                    Text(
                                        text = "可导入电脑客户端的 .wav 等音频文件替换内置提示音",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    )
                                    SoundCue.entries.forEach { cue ->
                                        val isCustom = remember(cue, cueVersion) { SoundCuePlayer.hasCustomCue(context, cue) }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                                Text(text = cue.displayName, style = MaterialTheme.typography.bodyLarge)
                                                Text(
                                                    text = if (isCustom) "已导入自定义音频" else "内置提示音",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { AppTextButton(onClick = { SoundCuePlayer(context).play(cue, force = true) }) { Text("聆听") };
                                                AppTextButton(onClick = {
                                                    pickingCue = cue
                                                    cuePicker.launch(arrayOf("audio/*"))
                                                }) { Text("导入") }
                                                if (isCustom) {
                                                    AppTextButton(onClick = {
                                                        SoundCuePlayer.clearCustomCue(context, cue)
                                                        cueVersion++
                                                    }) { Text("恢复") }
                                                }
                                            }
                                        }
                                    } }
                                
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
                                        AppFilterChip(
                                            selected = micMode == MicMode.PTT,
                                            onClick = { scope.launch { settingsStore.setMicMode(MicMode.PTT) } },
                                            label = { Text(stringResource(R.string.push_to_talk)) },
                                        )
                                        AppFilterChip(
                                            selected = micMode == MicMode.VAD,
                                            onClick = { scope.launch { settingsStore.setMicMode(MicMode.VAD) } },
                                            label = { Text(stringResource(R.string.mic_mode_vad)) },
                                        )
                                        AppFilterChip(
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
                                        AppSlider(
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
                                        AppTonalButton(
                                            onClick = { exportIdentityLauncher.launch("ts6droid_identity.ini") },
                                            enabled = identityUid != null,
                                            outlined = true,
                                        ) {
                                            Text(stringResource(R.string.identity_export))
                                        }
                                        AppTonalButton(
                                            onClick = { importIdentityLauncher.launch(arrayOf("*/*")) },
                                            outlined = true,
                                        ) {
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
                                SettingsSwitchRow(
                                    label = "将时间戳格式化为 24 小时制",
                                    checked = prefs.chat24HourTime,
                                    subtitle = "时间戳以 24 小时格式显示",
                                    onCheckedChange = { scope.launch { settingsStore.setChat24HourTime(it) } },
                                )
                                SettingsSwitchRow(
                                    label = "显示审核事件",
                                    checked = prefs.showAuditEvents,
                                    subtitle = "在频道聊天中显示成员进出频道提示",
                                    onCheckedChange = { scope.launch { settingsStore.setShowAuditEvents(it) } },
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
                                SectionLink(
                                    icon = AppIcons.Palette,
                                    label = R.string.app_theme,
                                    open = onSection,
                                    badge = dev.tsdroid.ui.theme.exclusiveThemeOrNull(prefs.themePreset)?.let { "专属 · ${it.title}" } ?: stringResource(uiStyleLabelRes(prefs.style)),
                                )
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
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (LocalUiStyle.current == UiStyle.MATERIAL3) {
                            Spacer(Modifier.height(16.dp))
                        } else {
                            Spacer(Modifier.height(86.dp).navigationBarsPadding())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLink(
    icon: ImageVector,
    label: Int,
    open: (Int) -> Unit,
    badge: String? = null,
) {
    val style = LocalUiStyle.current
    val neu = LocalNeuPalette.current
    val colors = MaterialTheme.colorScheme
    val prefs = LocalAppearance.current
    Row(
        Modifier.fillMaxWidth().clickable { open(label) }.heightIn(min = 58.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val iconShape = dev.tsdroid.ui.theme.exclusiveSmallShape(prefs.themePreset, RoundedCornerShape(12.dp))
        Box(
            modifier = Modifier
                .size(36.dp)
                .then(
                    if (style == UiStyle.NEUMORPHISM && neu != null) {
                        Modifier.neuSurface(neu, iconShape, NeuSurfaceStyle.Inset, elevation = 3.dp)
                    } else {
                        Modifier.background(colors.primaryContainer, iconShape)
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                null,
                Modifier.size(20.dp),
                tint = if (style == UiStyle.MATERIAL3) colors.onPrimaryContainer else colors.primary,
            )
        }
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (badge != null) {
            val badgeShape = dev.tsdroid.ui.theme.exclusiveSmallShape(prefs.themePreset, CircleShape)
            val badgeModifier = if (style == UiStyle.NEUMORPHISM && neu != null) {
                Modifier
                    .neuSurface(neu, badgeShape, NeuSurfaceStyle.Inset, elevation = 2.5.dp)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            } else {
                Modifier
                    .background(colors.secondaryContainer, badgeShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            }
            Box(badgeModifier) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (style == UiStyle.MATERIAL3) colors.onSecondaryContainer else colors.primary,
                )
            }
        }
        Icon(Icons.AutoMirrored.Filled.NavigateNext, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
    }
}

@Composable
internal fun PreferenceSlider(label: Int, current: Int, range: IntRange, suffix: String, commit: (Int) -> Unit) {
    var value by remember(current) { mutableFloatStateOf(current.toFloat()) }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(stringResource(label), Modifier.weight(1f))
        Text("${value.roundToInt()}$suffix", color = MaterialTheme.colorScheme.primary)
    }
    AppSlider(
        value = value,
        onValueChange = { value = it },
        onValueChangeFinished = { commit(value.roundToInt()) },
        valueRange = range.first.toFloat()..range.last.toFloat(),
    )
}

@Composable
private fun OverlaySample() {
    val prefs = LocalAppearance.current
    val style = LocalUiStyle.current
    var collapsed by remember(prefs.startCollapsed) { mutableStateOf(prefs.startCollapsed) }
    val sampleRadius = if (style == UiStyle.MATERIAL3) 20.dp else prefs.radius.dp
    Box(
        Modifier.fillMaxWidth().height(184.dp).background(
            androidx.compose.ui.graphics.Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.surfaceContainerHighest),
            ),
            dev.tsdroid.ui.theme.exclusiveCardShape(prefs.themePreset, sampleRadius.value.toInt()),
        ).padding(16.dp), contentAlignment = Alignment.CenterEnd,
    ) {
        AppCard(
            Modifier.clickable { collapsed = !collapsed }.graphicsLayer { alpha = prefs.overlayOpacity / 100f },
            shape = if (collapsed) CircleShape else dev.tsdroid.ui.theme.exclusiveCardShape(prefs.themePreset, sampleRadius.value.toInt()),
        ) {
            if (collapsed) {
                Box(Modifier.size(56.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(AppIcons.Headset, stringResource(R.string.overlay_preview), Modifier.size(32.dp),
                        tint = if (style == UiStyle.MATERIAL3) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary)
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
internal fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = LocalContentColor.current.copy(alpha = 0.75f),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

@Composable
internal fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    subtitle: String? = null,
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        AppSwitch(checked = checked, onCheckedChange = onCheckedChange)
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
                AppTextButton(onClick = { showUpdateDialog = false }) { Text(stringResource(R.string.update_later)) }
            },
            confirmButton = {
                if (!isDownloading) {
                    AppTonalButton(onClick = {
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
