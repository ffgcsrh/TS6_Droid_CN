package dev.tsdroid.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.tsdroid.bridge.MicMode
import dev.tsdroid.bridge.VadGate
import dev.tsdroid.service.KeepAliveScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

private val KEY_AUDIO_GAIN = floatPreferencesKey("audio_gain")
private val KEY_MIC_GAIN = floatPreferencesKey("mic_gain")
private val KEY_SHOW_LINK_THUMBNAILS = booleanPreferencesKey("show_link_thumbnails")
private val KEY_RECEIVED_PREVIEWS = booleanPreferencesKey("received_link_previews")
private val KEY_AUTO_LOAD_IMAGES = booleanPreferencesKey("auto_load_images")
private val KEY_LANGUAGE = stringPreferencesKey("language")
private val KEY_ENABLE_FLOATING_WINDOW = booleanPreferencesKey("enable_floating_window")
private val KEY_KEEP_ALIVE = booleanPreferencesKey("keep_alive")
private val KEY_NOISE_SUPPRESSION = booleanPreferencesKey("noise_suppression")
// Legacy key (this fork stored a plain PTT boolean before microphone modes
// existed); kept only so pre-2.3 installs migrate to KEY_MIC_MODE.
private val KEY_PUSH_TO_TALK = booleanPreferencesKey("push_to_talk")
private val KEY_PTT_MODE = booleanPreferencesKey("ptt_mode")
private val KEY_MIC_MODE = stringPreferencesKey("mic_mode")
private val KEY_VAD_THRESHOLD_DB = floatPreferencesKey("vad_threshold_db")

enum class ChatPattern {
    BREEZE, COSMOS, OCEAN, FOREST, CAFE, PLAIN;

    companion object {
        fun fromSetting(key: String?) = entries.firstOrNull { it.name == key } ?: BREEZE
    }
}

enum class UiStyle {
    ORIGINAL,
    MATERIAL3,
    NEUMORPHISM;

    companion object {
        fun fromSetting(key: String?) = entries.firstOrNull { it.name == key } ?: ORIGINAL
    }
}

data class Appearance(
    val style: UiStyle = UiStyle.ORIGINAL,
    val mode: Int = 0,
    val accent: Int = 0,
    val radius: Int = 23,
    val liquid: Boolean = true,
    val reducedMotion: Boolean = false,
    val gradient: Boolean = true,
    val dynamicColor: Boolean = false,
    val m3OutlinedCards: Boolean = false,
    val neuDepth: Int = 55,
    val overlayOpacity: Int = 95,
    val startCollapsed: Boolean = true,
    val chatPattern: ChatPattern = ChatPattern.BREEZE,
    val colorSpec: Int = 1,
val colorStyle: Int = 0,
val customAccentHex: String = "",
val uiStyle: Int = 0,
val appWallpaperPath: String = "",
val chatWallpaperPath: String = "",
val seedFromWallpaper: Boolean = false,
val wallpaperSeedHex: String = "",
val wallpaperDim: Int = 32,
val wallpaperBlur: Int = 0,
val uiOpacity: Int = 88,
val cardBorder: Boolean = false,
val sessionAccentFill: Boolean = true,
val themePreset: Int = 0,
val themeOverlayStyle: Int = 0,
val themeShowChibi: Boolean = true,
val themeUdimoNav: Boolean = true,
val themeMotion: Boolean = true,
val themeDecor: Boolean = true,
val themeEasterEggs: Boolean = true,
val navIconHomePath: String = "",
val navIconSettingsPath: String = "",
val navIconGroupPath: String = "",
val navIconDmPath: String = "",
val avoidMediaFocusSteal: Boolean = true,
val aecEnabled: Boolean = true,
val agcEnabled: Boolean = false,
val soundCuesEnabled: Boolean = true,
val soundCuesVolume: Int = 70,
val soundCuesChannelEvents: Boolean = true,
val soundCuesMuteToggle: Boolean = true,
val soundCueMessageEnabled: Boolean = true,
val chat24HourTime: Boolean = true,
val duckOnTalkPercent: Int = 0,
val compactChannelTree: Boolean = false,
val usersBeforeChannels: Boolean = true,
val showAuditEvents: Boolean = false,
) {
    fun customNavIconPath(slotKey: String): String = when (slotKey) {
        "home" -> navIconHomePath
        "settings" -> navIconSettingsPath
        "group" -> navIconGroupPath
        "dm" -> navIconDmPath
        else -> ""
    }

    fun withCustomNavIconPath(slotKey: String, path: String): Appearance = when (slotKey) {
        "home" -> copy(navIconHomePath = path)
        "settings" -> copy(navIconSettingsPath = path)
        "group" -> copy(navIconGroupPath = path)
        "dm" -> copy(navIconDmPath = path)
        else -> this
    }
}

private val styleKey = stringPreferencesKey("theme_style")
private val modeKey = intPreferencesKey("theme_mode")
private val accentKey = intPreferencesKey("theme_accent")
private val radiusKey = intPreferencesKey("theme_radius")
private val glassKey = booleanPreferencesKey("theme_liquid")
private val reducedKey = booleanPreferencesKey("theme_reduced")
private val patternKey = stringPreferencesKey("chat_pattern")
private val gradientKey = booleanPreferencesKey("theme_gradient")
private val dynamicColorKey = booleanPreferencesKey("theme_dynamic_color")
private val m3OutlinedKey = booleanPreferencesKey("theme_m3_outlined")
private val neuDepthKey = intPreferencesKey("theme_neu_depth")
private val opacityKey = intPreferencesKey("overlay_opacity")
private val collapsedKey = booleanPreferencesKey("overlay_collapsed")
private val colorSpecKey = intPreferencesKey("theme_color_spec")
private val colorStyleKey = intPreferencesKey("theme_color_style")
private val customAccentKey = stringPreferencesKey("theme_custom_accent_hex")
private val uiStyleKey = intPreferencesKey("theme_ui_style")
private val appWallpaperKey = stringPreferencesKey("theme_app_wallpaper_path")
private val chatWallpaperKey = stringPreferencesKey("theme_chat_wallpaper_path")
private val seedFromWallpaperKey = booleanPreferencesKey("theme_seed_from_wallpaper")
private val wallpaperSeedHexKey = stringPreferencesKey("theme_wallpaper_seed_hex")
private val wallpaperDimKey = intPreferencesKey("theme_wallpaper_dim")
private val wallpaperBlurKey = intPreferencesKey("theme_wallpaper_blur")
private val uiOpacityKey = intPreferencesKey("theme_ui_opacity")
private val cardBorderKey = booleanPreferencesKey("theme_card_border")
private val sessionAccentFillKey = booleanPreferencesKey("theme_session_accent_fill")
private val themePresetKey = intPreferencesKey("theme_preset")
private val themeOverlayStyleKey = intPreferencesKey("theme_overlay_style")
private val themeShowChibiKey = booleanPreferencesKey("theme_show_chibi")
private val themeUdimoNavKey = booleanPreferencesKey("theme_udimo_nav")
private val themeMotionKey = booleanPreferencesKey("theme_motion")
private val themeDecorKey = booleanPreferencesKey("theme_decor_enabled")
private val themeEasterEggsKey = booleanPreferencesKey("theme_easter_eggs_enabled")
private val navIconHomeKey = stringPreferencesKey("nav_icon_home_path")
private val navIconSettingsKey = stringPreferencesKey("nav_icon_settings_path")
private val navIconGroupKey = stringPreferencesKey("nav_icon_group_path")
private val navIconDmKey = stringPreferencesKey("nav_icon_dm_path")
private val avoidMediaFocusStealKey = booleanPreferencesKey("audio_avoid_media_focus_steal")
private val aecEnabledKey = booleanPreferencesKey("audio_aec_enabled")
private val agcEnabledKey = booleanPreferencesKey("audio_agc_enabled")
private val soundCuesEnabledKey = booleanPreferencesKey("sound_cues_enabled")
private val soundCuesVolumeKey = intPreferencesKey("sound_cues_volume")
private val soundCuesChannelEventsKey = booleanPreferencesKey("sound_cues_channel_events")
private val soundCuesMuteToggleKey = booleanPreferencesKey("sound_cues_mute_toggle")
private val soundCueMessageEnabledKey = booleanPreferencesKey("sound_cue_message_enabled")
private val chat24HourTimeKey = booleanPreferencesKey("chat_24_hour_time")
private val AUDIO_DUCK_ON_TALK_PERCENT = intPreferencesKey("audio_duck_on_talk_percent")
private val compactChannelTreeKey = booleanPreferencesKey("tree_compact_mode")
private val usersBeforeChannelsKey = booleanPreferencesKey("tree_users_before_channels")
private val showAuditEventsKey = booleanPreferencesKey("chat_show_audit_events")

class SettingsStore(private val context: Context) {
    val appearance = context.settingsDataStore.data.map { p ->
        Appearance(
            style = UiStyle.fromSetting(p[styleKey]),
            mode = (p[modeKey] ?: 0).coerceIn(0, 3),
            accent = (p[accentKey] ?: 0).coerceIn(0, 5),
            radius = (p[radiusKey] ?: 23).coerceIn(12, 30),
            liquid = p[glassKey] ?: true,
            reducedMotion = p[reducedKey] ?: false,
            gradient = p[gradientKey] ?: true,
            dynamicColor = p[dynamicColorKey] ?: false,
            m3OutlinedCards = p[m3OutlinedKey] ?: false,
            neuDepth = (p[neuDepthKey] ?: 55).coerceIn(25, 100),
            chatPattern = ChatPattern.fromSetting(p[patternKey]),
            overlayOpacity = (p[opacityKey] ?: 95).coerceIn(45, 100),
            startCollapsed = p[collapsedKey] ?: true,
            colorSpec = (p[colorSpecKey] ?: 1).coerceIn(0, 1),
            colorStyle = (p[colorStyleKey] ?: 0).coerceIn(0, 6),
            customAccentHex = p[customAccentKey] ?: "",
            uiStyle = (p[uiStyleKey] ?: 0).coerceIn(0, 1),
            appWallpaperPath = p[appWallpaperKey] ?: "",
            chatWallpaperPath = p[chatWallpaperKey] ?: "",
            seedFromWallpaper = p[seedFromWallpaperKey] ?: false,
            wallpaperSeedHex = p[wallpaperSeedHexKey] ?: "",
            wallpaperDim = (p[wallpaperDimKey] ?: 32).coerceIn(0, 80),
            wallpaperBlur = (p[wallpaperBlurKey] ?: 0).coerceIn(0, 24),
            uiOpacity = (p[uiOpacityKey] ?: 88).coerceIn(0, 100),
            cardBorder = p[cardBorderKey] ?: false,
            sessionAccentFill = p[sessionAccentFillKey] ?: true,
            themePreset = (p[themePresetKey] ?: 0).coerceIn(0, 4),
            themeOverlayStyle = (p[themeOverlayStyleKey] ?: 0).coerceIn(0, 3),
            themeShowChibi = p[themeShowChibiKey] ?: true,
            themeUdimoNav = p[themeUdimoNavKey] ?: true,
            themeMotion = p[themeMotionKey] ?: true,
            themeDecor = p[themeDecorKey] ?: true,
            themeEasterEggs = p[themeEasterEggsKey] ?: true,
            navIconHomePath = p[navIconHomeKey] ?: "",
            navIconSettingsPath = p[navIconSettingsKey] ?: "",
            navIconGroupPath = p[navIconGroupKey] ?: "",
            navIconDmPath = p[navIconDmKey] ?: "",
            avoidMediaFocusSteal = p[avoidMediaFocusStealKey] ?: true,
            aecEnabled = p[aecEnabledKey] ?: true,
            agcEnabled = p[agcEnabledKey] ?: false,
            soundCuesEnabled = p[soundCuesEnabledKey] ?: true,
            soundCuesVolume = (p[soundCuesVolumeKey] ?: 70).coerceIn(0, 100),
            soundCuesChannelEvents = p[soundCuesChannelEventsKey] ?: true,
            soundCuesMuteToggle = p[soundCuesMuteToggleKey] ?: true,
            soundCueMessageEnabled = p[soundCueMessageEnabledKey] ?: true,
            chat24HourTime = p[chat24HourTimeKey] ?: true,
            duckOnTalkPercent = (p[AUDIO_DUCK_ON_TALK_PERCENT] ?: 0).coerceIn(0, 80),
            compactChannelTree = p[compactChannelTreeKey] ?: false,
            usersBeforeChannels = p[usersBeforeChannelsKey] ?: true,
            showAuditEvents = p[showAuditEventsKey] ?: false,
        )
    }.distinctUntilChanged()

    suspend fun setAppearance(value: Appearance) {
        context.settingsDataStore.edit { p ->
            p[styleKey] = value.style.name
            p[modeKey] = value.mode
            p[accentKey] = value.accent
            p[radiusKey] = value.radius
            p[glassKey] = value.liquid
            p[reducedKey] = value.reducedMotion
            p[gradientKey] = value.gradient
            p[dynamicColorKey] = value.dynamicColor
            p[m3OutlinedKey] = value.m3OutlinedCards
            p[neuDepthKey] = value.neuDepth.coerceIn(25, 100)
            p[patternKey] = value.chatPattern.name
            p[opacityKey] = value.overlayOpacity
            p[collapsedKey] = value.startCollapsed
            p[colorSpecKey] = value.colorSpec
            p[colorStyleKey] = value.colorStyle
            p[customAccentKey] = value.customAccentHex
            p[uiStyleKey] = value.uiStyle
            p[appWallpaperKey] = value.appWallpaperPath
            p[chatWallpaperKey] = value.chatWallpaperPath
            p[seedFromWallpaperKey] = value.seedFromWallpaper
            p[wallpaperSeedHexKey] = value.wallpaperSeedHex
            p[wallpaperDimKey] = value.wallpaperDim
            p[wallpaperBlurKey] = value.wallpaperBlur
            p[uiOpacityKey] = value.uiOpacity
            p[cardBorderKey] = value.cardBorder
            p[sessionAccentFillKey] = value.sessionAccentFill
            p[themePresetKey] = value.themePreset
            p[themeOverlayStyleKey] = value.themeOverlayStyle
            p[themeShowChibiKey] = value.themeShowChibi
            p[themeUdimoNavKey] = value.themeUdimoNav
            p[themeMotionKey] = value.themeMotion
            p[themeDecorKey] = value.themeDecor
            p[themeEasterEggsKey] = value.themeEasterEggs
            p[navIconHomeKey] = value.navIconHomePath
            p[navIconSettingsKey] = value.navIconSettingsPath
            p[navIconGroupKey] = value.navIconGroupPath
            p[navIconDmKey] = value.navIconDmPath
            p[avoidMediaFocusStealKey] = value.avoidMediaFocusSteal
            p[aecEnabledKey] = value.aecEnabled
            p[agcEnabledKey] = value.agcEnabled
            p[soundCuesEnabledKey] = value.soundCuesEnabled
            p[soundCuesVolumeKey] = value.soundCuesVolume.coerceIn(0, 100)
            p[soundCuesChannelEventsKey] = value.soundCuesChannelEvents
            p[soundCuesMuteToggleKey] = value.soundCuesMuteToggle
            p[soundCueMessageEnabledKey] = value.soundCueMessageEnabled
            p[chat24HourTimeKey] = value.chat24HourTime
            p[AUDIO_DUCK_ON_TALK_PERCENT] = value.duckOnTalkPercent.coerceIn(0, 80)
            p[compactChannelTreeKey] = value.compactChannelTree
            p[usersBeforeChannelsKey] = value.usersBeforeChannels
            p[showAuditEventsKey] = value.showAuditEvents
        }
    }

    suspend fun setSoundCueMessageEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[soundCueMessageEnabledKey] = enabled }
    }

    suspend fun setChat24HourTime(enabled: Boolean) {
        context.settingsDataStore.edit { it[chat24HourTimeKey] = enabled }
    }

    suspend fun setDuckOnTalkPercent(percent: Int) {
        context.settingsDataStore.edit { it[AUDIO_DUCK_ON_TALK_PERCENT] = percent.coerceIn(0, 80) }
    }

    suspend fun setCompactChannelTree(enabled: Boolean) {
        context.settingsDataStore.edit { it[compactChannelTreeKey] = enabled }
    }

    suspend fun setUsersBeforeChannels(enabled: Boolean) {
        context.settingsDataStore.edit { it[usersBeforeChannelsKey] = enabled }
    }

    suspend fun setShowAuditEvents(enabled: Boolean) {
        context.settingsDataStore.edit { it[showAuditEventsKey] = enabled }
    }


    val audioGain: Flow<Float> = context.settingsDataStore.data
        .map { it[KEY_AUDIO_GAIN] ?: 1.0f }

    /** Manual mic gain multiplier: 0 = mic off, 4 = +12 dB boost. */
    val micGain: Flow<Float> = context.settingsDataStore.data
        .map { it[KEY_MIC_GAIN] ?: 1.0f }

    val receivedPreviews: Flow<Boolean> = context.settingsDataStore.data
        .map { it[KEY_RECEIVED_PREVIEWS] ?: false }

    suspend fun setReceivedPreviews(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_RECEIVED_PREVIEWS] = enabled }
    }

    val showLinkThumbnails: Flow<Boolean> = context.settingsDataStore.data
        .map { it[KEY_SHOW_LINK_THUMBNAILS] ?: false }

    // Default off: auto-fetching remote images from chat links leaks the
    // user's IP to arbitrary servers; users can opt in
    val autoLoadImages: Flow<Boolean> = context.settingsDataStore.data
        .map { it[KEY_AUTO_LOAD_IMAGES] ?: false }

    val language: Flow<String> = context.settingsDataStore.data
        .map { it[KEY_LANGUAGE] ?: "zh" }

    val enableFloatingWindow: Flow<Boolean> = context.settingsDataStore.data
        .map { it[KEY_ENABLE_FLOATING_WINDOW] ?: true }

    suspend fun setAudioGain(gain: Float) {
        context.settingsDataStore.edit { it[KEY_AUDIO_GAIN] = gain }
    }

    suspend fun setMicGain(gain: Float) {
        context.settingsDataStore.edit { it[KEY_MIC_GAIN] = gain }
    }

    suspend fun setShowLinkThumbnails(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_SHOW_LINK_THUMBNAILS] = enabled }
    }

    suspend fun setAutoLoadImages(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_AUTO_LOAD_IMAGES] = enabled }
    }

    suspend fun setLanguage(language: String) {
        context.settingsDataStore.edit { it[KEY_LANGUAGE] = language }
    }

    /**
     * Keep a live session alive across a process kill.
     *
     * Off by default so swiping the app away from recents cleanly disconnects from the server and
     * notifies other clients immediately. Users who want background recovery after a ROM kills the
     * process can opt in from Settings.
     */
    val keepAlive: Flow<Boolean> = context.settingsDataStore.data
        .map { it[KEY_KEEP_ALIVE] ?: false }
        .distinctUntilChanged()

    suspend fun setKeepAlive(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_KEEP_ALIVE] = enabled }
        // There may be no service collecting preferences between recovery attempts.
        if (!enabled) withContext(NonCancellable + Dispatchers.IO) {
            SessionSnapshotStore(context).clear()
            KeepAliveScheduler.cancel(context)
        }
    }

    suspend fun setEnableFloatingWindow(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_ENABLE_FLOATING_WINDOW] = enabled }
    }

    val noiseSuppression: Flow<Boolean> = context.settingsDataStore.data
        .map { it[KEY_NOISE_SUPPRESSION] ?: true }

    /**
     * Push-to-talk instead of voice activity.
     *
     * Persisted (rather than living in the server screen's view model) because the floating window
     * needs it too: without knowing the mode it cannot offer a talk button that does not fight the
     * voice-activity setting.
     */
    val pushToTalk: Flow<Boolean> = context.settingsDataStore.data
        .map { it[KEY_PUSH_TO_TALK] ?: true }

    suspend fun setPushToTalk(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_PUSH_TO_TALK] = enabled }
    }

    suspend fun setNoiseSuppression(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_NOISE_SUPPRESSION] = enabled }
    }

    /**
     * Microphone mode. Migrates the legacy boolean: true was push-to-talk;
     * false was an ungated open microphone (the old UI mislabeled it
     * "voice activation", but mapping it to VAD would silence users after
     * upgrade, so it maps to OPEN to keep behavior unchanged).
     *
     * Two legacy keys are honoured: [KEY_PTT_MODE] from the upstream fork and
     * [KEY_PUSH_TO_TALK], which is what this fork stored before microphone
     * modes existed. Both being absent means a fresh install, i.e. PTT.
     */
    val micMode: Flow<MicMode> = context.settingsDataStore.data
        .map { prefs ->
            prefs[KEY_MIC_MODE]?.let { MicMode.from(it) }
                ?: run {
                    val ptt = prefs[KEY_PTT_MODE] ?: prefs[KEY_PUSH_TO_TALK] ?: true
                    if (ptt) MicMode.PTT else MicMode.OPEN
                }
        }

    suspend fun setMicMode(mode: MicMode) {
        context.settingsDataStore.edit { it[KEY_MIC_MODE] = mode.toRaw() }
    }

    /** VAD activation threshold in dBFS. */
    val vadThresholdDb: Flow<Float> = context.settingsDataStore.data
        .map { it[KEY_VAD_THRESHOLD_DB] ?: VadGate.DEFAULT_THRESHOLD_DB }

    suspend fun setVadThresholdDb(db: Float) {
        context.settingsDataStore.edit { it[KEY_VAD_THRESHOLD_DB] = db }
    }
}
