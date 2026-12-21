package dev.tsdroid.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.tsdroid.ui.theme.ExclusiveChibiPeek
import dev.tsdroid.ui.theme.ExclusiveMosaicStrip
import dev.tsdroid.ui.theme.ExclusiveNavSlotIcon
import dev.tsdroid.ui.theme.exclusiveBorder
import dev.tsdroid.ui.theme.exclusiveControlShape
import dev.tsdroid.ui.theme.exclusiveCardShape
import dev.tsdroid.ui.theme.exclusiveThemeOrNull
import dev.tsdroid.data.UiStyle
import dev.tsdroid.ui.theme.LocalAppearance
import dev.tsdroid.ui.theme.LocalNeuPalette
import dev.tsdroid.ui.theme.LocalNightMode
import dev.tsdroid.ui.theme.LocalUiStyle
import dev.tsdroid.ui.theme.NeuSurfaceStyle
import dev.tsdroid.ui.theme.neuSurface
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * One entry of [LiquidGlassNavBar] / [AppBottomNavBar] / [AppSegmentedTabs].
 */
data class LiquidGlassNavItem(
    val icon: ImageVector,
    val label: String,
    val unread: Int = 0,
    val slotKey: String = "",
)

/** Semantic surface role so [AppPanel] & [AppCard] render properly across all 3 UI styles. */
enum class PanelRole {
    Card,
    Dialog,
    Sheet,
    Menu,
    FullScreen,
}

@Composable
fun AppPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    elevation: Dp = 8.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    role: PanelRole = PanelRole.Dialog,
    content: @Composable BoxScope.(Color) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val style = LocalUiStyle.current
    val prefs = LocalAppearance.current
    val night = LocalNightMode.current
    val neu = LocalNeuPalette.current
    val exclusive = exclusiveThemeOrNull(prefs.themePreset)
    val alpha = (prefs.uiOpacity / 100f).coerceIn(0f, 1f)
    val borderColors = exclusive?.let { if (night) it.borderColorsDark else it.borderColorsLight }

    val surfaceModifier = when (style) {
        UiStyle.ORIGINAL -> {
            val glass = prefs.liquid
            val panelColor = if (glass) colors.surfaceContainer.copy(alpha = alpha) else colors.surfaceContainerHigh.copy(alpha = alpha)
            val borderModifier = when {
                !prefs.cardBorder -> Modifier
                borderColors != null -> Modifier.border(1.dp, Brush.linearGradient(borderColors.map { it.copy(alpha = if (night) 0.62f else 0.78f) }), shape)
                glass -> Modifier.border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (night) 0.24f else 0.72f),
                            colors.outlineVariant.copy(alpha = 0.28f),
                        )
                    ),
                    shape,
                )
                else -> Modifier.border(1.dp, colors.outlineVariant.copy(alpha = 0.55f), shape)
            }
            val highlightModifier = if (glass && alpha > 0.02f) {
                Modifier.background(
                    Brush.verticalGradient(
                        listOf(
                            if (borderColors != null) borderColors.first().copy(alpha = if (night) 0.12f else 0.24f)
                            else Color.White.copy(alpha = if (night) 0.08f else 0.26f),
                            Color.Transparent,
                        )
                    ),
                    shape,
                )
            } else Modifier
            modifier
                .then(if (glass && elevation > 0.dp && alpha > 0.65f) Modifier.shadow(elevation, shape) else Modifier)
                .clip(shape)
                .background(panelColor, shape)
                .then(highlightModifier)
                .then(borderModifier)
        }
        UiStyle.MATERIAL3 -> {
            val containerColor = when (role) {
                PanelRole.Card -> (if (exclusive != null) colors.surfaceContainerLow else if (prefs.m3OutlinedCards) colors.surface else colors.surfaceContainerLow).copy(alpha = alpha)
                PanelRole.Dialog -> colors.surfaceContainerHigh.copy(alpha = if (exclusive != null) (alpha + 0.08f).coerceAtMost(0.96f) else alpha)
                PanelRole.Sheet -> colors.surfaceContainerLow.copy(alpha = if (exclusive != null) (alpha + 0.08f).coerceAtMost(0.96f) else alpha)
                PanelRole.Menu -> colors.surfaceContainer.copy(alpha = if (exclusive != null) (alpha + 0.08f).coerceAtMost(0.96f) else alpha)
                PanelRole.FullScreen -> colors.surface
            }
            val m3Elevation = when (role) {
                PanelRole.Card -> 0.dp
                PanelRole.Dialog -> 3.dp
                PanelRole.Sheet -> 2.dp
                PanelRole.Menu -> 3.dp
                PanelRole.FullScreen -> 0.dp
            }
            val borderMod = when {
                exclusive != null && prefs.cardBorder && role != PanelRole.FullScreen ->
                    Modifier.exclusiveBorder(prefs.themePreset, night, shape, width = 1.dp)
                (role == PanelRole.Card && prefs.m3OutlinedCards) || role == PanelRole.Menu ->
                    Modifier.border(1.dp, colors.outlineVariant.copy(alpha = 0.6f), shape)
                else -> Modifier
            }
            val highlightMod = if (exclusive != null && role != PanelRole.FullScreen && borderColors != null && alpha > 0.02f) {
                Modifier.background(
                    Brush.verticalGradient(
                        listOf(
                            borderColors.first().copy(alpha = if (night) 0.12f else 0.22f),
                            Color.Transparent,
                        )
                    ),
                    shape,
                )
            } else Modifier
            modifier
                .then(if (m3Elevation > 0.dp && alpha > 0.65f) Modifier.shadow(m3Elevation, shape) else Modifier)
                .clip(shape)
                .background(containerColor, shape)
                .then(highlightMod)
                .then(borderMod)
        }
        UiStyle.NEUMORPHISM -> {
            if (neu == null || role == PanelRole.FullScreen) {
                modifier
                    .background(neu?.base ?: colors.surface, shape)
                    .clip(shape)
            } else {
                val neuElevation = when (role) {
                    PanelRole.Card -> elevation.coerceIn(4.dp, 8.dp)
                    PanelRole.Dialog -> 9.dp
                    PanelRole.Sheet -> 8.dp
                    PanelRole.Menu -> 7.dp
                    PanelRole.FullScreen -> 0.dp
                }
                val bg = when (role) {
                    PanelRole.Dialog, PanelRole.Menu -> neu.elevatedBase
                    else -> neu.base
                }
                modifier
                    .neuSurface(
                        palette = neu,
                        shape = shape,
                        style = NeuSurfaceStyle.Raised,
                        elevation = neuElevation,
                        containerColor = bg,
                    )
                    .clip(shape)
            }
        }
    }

    Box(surfaceModifier.padding(contentPadding)) {
        content(colors.onSurface)
    }
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    elevation: Dp = 2.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    role: PanelRole = PanelRole.Card,
    content: @Composable () -> Unit,
) {
    val style = LocalUiStyle.current
    val prefs = LocalAppearance.current
    val resolvedShape = shape ?: if (exclusiveThemeOrNull(prefs.themePreset) != null) {
        exclusiveCardShape(prefs.themePreset, prefs.radius)
    } else when (style) {
        UiStyle.MATERIAL3 -> RoundedCornerShape(16.dp)
        else -> RoundedCornerShape(prefs.radius.dp)
    }
    val resolvedElevation = if (style == UiStyle.NEUMORPHISM && elevation <= 2.dp) 5.dp else elevation
    AppPanel(modifier, resolvedShape, resolvedElevation, contentPadding, role = role) { ink ->
        CompositionLocalProvider(LocalContentColor provides ink) { content() }
    }
}

/**
 * Style-adaptive bottom navigation bar for top-level destinations (Home / Settings).
 *
 * - [UiStyle.ORIGINAL]: Floating refractive [LiquidGlassNavBar].
 * - [UiStyle.MATERIAL3]: Standard docked Material 3 [NavigationBar] (intended for `Scaffold.bottomBar`).
 * - [UiStyle.NEUMORPHISM]: Floating tactile soft-UI dock with raised capsule + sliding inset/raised pill.
 */
@Composable
fun AppBottomNavBar(
    items: List<LiquidGlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pager: PagerState? = null,
) {
    if (items.isEmpty()) return
    when (LocalUiStyle.current) {
        UiStyle.ORIGINAL -> {
            LiquidGlassNavBar(
                items = items,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                modifier = modifier,
                pager = pager,
            )
        }
        UiStyle.MATERIAL3 -> {
            M3BottomNavBar(
                items = items,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                modifier = modifier,
            )
        }
        UiStyle.NEUMORPHISM -> {
            NeumorphicFloatingNavBar(
                items = items,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                modifier = modifier,
                pager = pager,
            )
        }
    }
}

@Composable
private fun M3BottomNavBar(
    items: List<LiquidGlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val prefs = LocalAppearance.current
    val night = LocalNightMode.current
    val exclusive = exclusiveThemeOrNull(prefs.themePreset)
    val alpha = (prefs.uiOpacity / 100f).coerceIn(0f, 1f)
    if (exclusive == null) {
        NavigationBar(
        modifier = modifier,
        containerColor = colors.surfaceContainer.copy(alpha = alpha),
        tonalElevation = 0.dp,
    ) {
        items.forEachIndexed { index, item ->
            val active = index == selectedIndex
            NavigationBarItem(
                selected = active,
                onClick = { onSelect(index) },
                icon = {
                    Box {
                        Icon(item.icon, contentDescription = item.label)
                        if (item.unread > 0) {
                            Badge(Modifier.align(Alignment.TopEnd).offset(10.dp, (-4).dp)) {
                                Text(if (item.unread > 99) "99+" else item.unread.toString())
                            }
                        }
                    }
                },
                label = {
                    Text(
                        text = item.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.onSecondaryContainer,
                    selectedTextColor = colors.onSurface,
                    indicatorColor = colors.secondaryContainer,
                    unselectedIconColor = colors.onSurfaceVariant,
                    unselectedTextColor = colors.onSurfaceVariant,
                ),
            )
        }
        }
    } else {
        val borderCols = if (night) exclusive.borderColorsDark else exclusive.borderColorsLight
        val pillCols = if (night) exclusive.navPillDark else exclusive.navPillLight
        val indicatorShape = exclusiveControlShape(prefs.themePreset, CircleShape)
        Box(modifier = modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceContainer.copy(alpha = (alpha + 0.08f).coerceAtMost(0.95f)))
                    .navigationBarsPadding(),
            ) {
                if (prefs.themeDecor) {
                    ExclusiveMosaicStrip(preset = prefs.themePreset, height = 3.dp)
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    borderCols.map { it.copy(alpha = if (night) 0.48f else 0.56f) }
                                )
                            )
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(76.dp)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEachIndexed { index, item ->
                        val active = index == selectedIndex
                        val tint = if (active) Color(0xFFFFFBF4) else colors.onSurfaceVariant
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(indicatorShape)
                                .semantics(mergeDescendants = true) {
                                    role = Role.Tab
                                    selected = active
                                }
                                .clickable { onSelect(index) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(78.dp)
                                    .height(42.dp)
                                    .clip(indicatorShape)
                                    .then(
                                        if (active) {
                                            Modifier
                                                .background(Brush.horizontalGradient(pillCols), indicatorShape)
                                                .then(
                                                    if (prefs.cardBorder) {
                                                        Modifier.border(
                                                            1.dp,
                                                            Brush.horizontalGradient(borderCols.map { it.copy(alpha = if (night) 0.72f else 0.85f) }),
                                                            indicatorShape,
                                                        )
                                                    } else Modifier
                                                )
                                        } else {
                                            Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                ExclusiveNavSlotIcon(
                                    preset = prefs.themePreset,
                                    slotKey = item.slotKey,
                                    customPath = prefs.customNavIconPath(item.slotKey),
                                    fallbackUdimoRes = exclusive.udimoRes,
                                    fallbackIcon = item.icon,
                                    tint = tint,
                                    active = active,
                                    iconSize = 32.dp,
                                    useUdimo = prefs.themeUdimoNav,
                                )
                                if (item.unread > 0) {
                                    Badge(Modifier.align(Alignment.TopEnd).offset(2.dp, (-2).dp)) {
                                        Text(if (item.unread > 99) "99+" else item.unread.toString())
                                    }
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = item.label,
                                color = if (active) colors.onSurface else colors.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            if (prefs.themeShowChibi) {
                ExclusiveChibiPeek(
                    preset = prefs.themePreset,
                    showChibi = true,
                    animate = prefs.themeMotion && !prefs.reducedMotion,
                    size = 78.dp,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = (-10).dp, y = (-66).dp).zIndex(2f),
                )
            }
        }
    }
}

@Composable
private fun NeumorphicFloatingNavBar(
    items: List<LiquidGlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    barHeight: Dp = 66.dp,
    itemWidth: Dp = 104.dp,
    pager: PagerState? = null,
) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(top = 8.dp, bottom = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        NeumorphicTabs(
            items = items,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            modifier = Modifier
                .width(minOf(itemWidth * items.size, maxWidth))
                .height(barHeight),
            pager = pager,
            raisedOuter = true,
        )
    }
}

/**
 * Style-adaptive inline segmented tab control (used by [SessionDock] for Group Chat / Private).
 */
@Composable
fun AppSegmentedTabs(
    items: List<LiquidGlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pager: PagerState? = null,
) {
    if (items.isEmpty()) return
    when (LocalUiStyle.current) {
        UiStyle.ORIGINAL -> {
            LiquidTabs(items, selectedIndex, onSelect, modifier, pager)
        }
        UiStyle.MATERIAL3 -> {
            M3SegmentedTabs(items, selectedIndex, onSelect, modifier, pager)
        }
        UiStyle.NEUMORPHISM -> {
            NeumorphicTabs(items, selectedIndex, onSelect, modifier, pager, raisedOuter = false)
        }
    }
}

@Composable
private fun M3SegmentedTabs(
    items: List<LiquidGlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pager: PagerState? = null,
) {
    val colors = MaterialTheme.colorScheme
    val prefs = LocalAppearance.current
    val night = LocalNightMode.current
    val exclusive = exclusiveThemeOrNull(prefs.themePreset)
    val borderCols = exclusive?.let { if (night) it.borderColorsDark else it.borderColorsLight }
    val pillCols = exclusive?.let { if (night) it.navPillDark else it.navPillLight }
    val tabShape = exclusiveControlShape(prefs.themePreset, CircleShape)
    val reduced = prefs.reducedMotion
    val count = items.size
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val visible = selectedIndex in items.indices
    val animPos by animateFloatAsState(
        targetValue = selectedIndex.coerceAtLeast(0).toFloat(),
        animationSpec = if (reduced || pager != null) tween(0) else spring(0.82f, 520f),
        label = "m3TabPos",
    )

    BoxWithConstraints(
        modifier
            .clip(tabShape)
            .background(colors.surfaceContainerHigh, tabShape)
            .then(
                if (exclusive != null) {
                    Modifier.exclusiveBorder(prefs.themePreset, night, tabShape, width = 1.dp)
                } else {
                    Modifier.border(1.dp, colors.outlineVariant.copy(alpha = 0.7f), tabShape)
                }
            ),
    ) {
        val slot = (maxWidth - 8.dp).coerceAtLeast(0.dp) / count
        if (visible) {
            Box(
                Modifier
                    .padding(4.dp)
                    .width(slot)
                    .fillMaxHeight()
                    .graphicsLayer {
                        val x = if (pager != null) pager.currentPage + pager.currentPageOffsetFraction else animPos
                        val phys = if (rtl) count - 1 - x else x
                        translationX = phys * size.width
                    }
                    .then(
                        if (exclusive != null && pillCols != null && borderCols != null) {
                            Modifier
                                .background(Brush.horizontalGradient(pillCols), tabShape)
                                .then(
                                    if (prefs.cardBorder) {
                                        Modifier.border(
                                            1.dp,
                                            Brush.horizontalGradient(borderCols.map { it.copy(alpha = if (night) 0.72f else 0.85f) }),
                                            tabShape,
                                        )
                                    } else Modifier
                                )
                        } else {
                            Modifier.background(colors.secondaryContainer, tabShape)
                        }
                    ),
            )
        }
        Row(Modifier.fillMaxSize().padding(horizontal = 4.dp)) {
            items.forEachIndexed { index, item ->
                val active = index == selectedIndex
                val tint = if (active) (if (exclusive != null) Color(0xFFFFFBF4) else colors.onSecondaryContainer) else colors.onSurfaceVariant
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(tabShape)
                        .semantics(mergeDescendants = true) {
                            role = Role.Tab
                            selected = active
                        }
                        .clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box {
                        if (exclusive != null) {
                            ExclusiveNavSlotIcon(
                                preset = prefs.themePreset,
                                slotKey = item.slotKey,
                                customPath = prefs.customNavIconPath(item.slotKey),
                                fallbackUdimoRes = exclusive.udimoRes,
                                fallbackIcon = item.icon,
                                tint = tint,
                                active = active,
                                iconSize = 26.dp,
                                useUdimo = prefs.themeUdimoNav,
                            )
                        } else {
                            Icon(item.icon, null, Modifier.size(20.dp), tint)
                        }
                        if (item.unread > 0) {
                            Badge(Modifier.align(Alignment.TopEnd).offset(10.dp, (-3).dp)) {
                                Text(if (item.unread > 99) "99+" else item.unread.toString())
                            }
                        }
                    }
                    Text(
                        item.label,
                        color = tint,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun NeumorphicTabs(
    items: List<LiquidGlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pager: PagerState? = null,
    raisedOuter: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val neu = LocalNeuPalette.current
    val reduced = LocalAppearance.current.reducedMotion
    val count = items.size
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val visible = selectedIndex in items.indices
    val animPos by animateFloatAsState(
        targetValue = selectedIndex.coerceAtLeast(0).toFloat(),
        animationSpec = if (reduced || pager != null) tween(0) else spring(0.78f, 480f),
        label = "neuTabPos",
    )

    val outerMod = if (neu != null) {
        Modifier.neuSurface(
            palette = neu,
            shape = CircleShape,
            style = if (raisedOuter) NeuSurfaceStyle.Raised else NeuSurfaceStyle.Inset,
            elevation = if (raisedOuter) 7.dp else 4.dp,
            containerColor = if (raisedOuter) neu.base else neu.recessedBase,
        )
    } else {
        Modifier.background(colors.surfaceContainer, CircleShape)
    }

    BoxWithConstraints(modifier.then(outerMod)) {
        val insetPad = 5.dp
        val slot = (maxWidth - insetPad * 2).coerceAtLeast(0.dp) / count
        if (visible && neu != null) {
            Box(
                Modifier
                    .padding(insetPad)
                    .width(slot)
                    .fillMaxHeight()
                    .graphicsLayer {
                        val x = if (pager != null) pager.currentPage + pager.currentPageOffsetFraction else animPos
                        val phys = if (rtl) count - 1 - x else x
                        translationX = phys * size.width
                    }
                    .neuSurface(
                        palette = neu,
                        shape = CircleShape,
                        style = if (raisedOuter) NeuSurfaceStyle.Inset else NeuSurfaceStyle.Convex,
                        elevation = 4.dp,
                        containerColor = if (raisedOuter) neu.recessedBase else neu.elevatedBase,
                    ),
            )
        }
        Row(Modifier.fillMaxSize().padding(horizontal = insetPad)) {
            items.forEachIndexed { index, item ->
                val active = index == selectedIndex
                val tint = if (active) colors.primary else colors.onSurfaceVariant
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .semantics(mergeDescendants = true) {
                            role = Role.Tab
                            selected = active
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box {
                        Icon(item.icon, null, Modifier.size(20.dp), tint)
                        if (item.unread > 0) {
                            Badge(Modifier.align(Alignment.TopEnd).offset(10.dp, (-3).dp)) {
                                Text(if (item.unread > 99) "99+" else item.unread.toString())
                            }
                        }
                    }
                    Text(
                        item.label,
                        color = tint,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (active) {
                        Spacer(Modifier.height(2.dp))
                        Box(
                            Modifier
                                .width(14.dp)
                                .height(2.5.dp)
                                .background(colors.primary, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidGlassNavBar(
    items: List<LiquidGlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    barHeight: Dp = 64.dp,
    /** Width given to each item. The capsule hugs the items instead of filling the window. */
    itemWidth: Dp = 92.dp,
    horizontalMargin: Dp = 16.dp,
    topMargin: Dp = 8.dp,
    bottomMargin: Dp = 12.dp,
    pager: PagerState? = null,
) {
    if (items.isEmpty()) return
    val prefs = LocalAppearance.current
    val exclusive = exclusiveThemeOrNull(prefs.themePreset)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = horizontalMargin)
            .padding(top = topMargin, bottom = bottomMargin),
        contentAlignment = Alignment.Center,
    ) {
        val barWidth = minOf(itemWidth * items.size, maxWidth)
        Box(contentAlignment = Alignment.BottomCenter) {
            LiquidTabs(
                items, selectedIndex, onSelect,
                Modifier.width(barWidth).height(barHeight),
                pager = pager,
            )
            if (exclusive != null && prefs.themeShowChibi) {
                ExclusiveChibiPeek(
                    preset = prefs.themePreset,
                    showChibi = true,
                    animate = prefs.themeMotion && !prefs.reducedMotion,
                    size = 70.dp,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-58).dp).zIndex(2f),
                )
            }
        }
    }
}

/** Selection is committed only on release. A cancelled drag always returns to the active page. */
@Composable
fun LiquidTabs(
    items: List<LiquidGlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pager: PagerState? = null,
) {
    if (items.isEmpty()) return
    val prefs = LocalAppearance.current
    val select by rememberUpdatedState(onSelect)
    val count = items.size
    var finger by remember { mutableStateOf<Float?>(null) }
    val tracking = finger != null || pager?.isScrollInProgress == true
    val activeIndex by rememberUpdatedState(selectedIndex)
    var raised by remember { mutableStateOf(false) }
    var touch by remember { mutableStateOf(0) }
    LaunchedEffect(tracking, touch) {
        if (tracking || raised || touch > 0) {
            raised = true
            if (!tracking) {
                kotlinx.coroutines.delay(75)
                raised = false
            }
        }
    }
    val reduce = prefs.reducedMotion
    val goal = finger ?: selectedIndex.coerceAtLeast(0).toFloat()
    val position by animateFloatAsState(
        goal, if (reduce || pager != null) tween(0) else spring(if (tracking) .93f else .68f, if (tracking) 2800f else 620f),
        label = "dockPosition",
    )
    val lift by animateFloatAsState(
        if (prefs.liquid && raised && !reduce) 1f else 0f, spring(.68f, 850f), label = "dockLift",
    )
    val visible = tracking || selectedIndex in items.indices
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    BoxWithConstraints(
        modifier.graphicsLayer {
            scaleX = 1f + lift * .025f
            scaleY = 1f + lift * .035f
        }.pointerInput(count, rtl, pager) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val slot = (size.width - 8.dp.toPx()).coerceAtLeast(1f) / count
                fun point(x: Float) = ((if (rtl) size.width - x else x) - 4.dp.toPx()) / slot
                val start = point(down.position.x).toInt().coerceIn(items.indices)
                val speed = VelocityTracker()
                speed.addPosition(down.uptimeMillis, down.position)
                down.consume()
                touch++
                finger = start.toFloat()
                val original = activeIndex
                var dragged = false
                var committed = false
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed || event.changes.size > 1) break
                        val delta = point(change.position.x) - point(down.position.x)
                        val raw = start + delta
                        val bound = raw.coerceIn(0f, count - 1f)
                        if (pager == null) {
                            finger = bound + (raw - bound).coerceIn(-1f, 1f) * .12f
                        } else if (dragged || abs(delta) > .06f) {
                            dragged = true
                            val current = pager.currentPage + pager.currentPageOffsetFraction
                            pager.dispatchRawDelta((bound - current) * pager.layoutInfo.pageSize)
                        }
                        speed.addPosition(change.uptimeMillis, change.position)
                        change.consume()
                        if (!change.pressed) {
                            if (change.position.y in -size.height * .5f..size.height * 1.5f) {
                                val vx = speed.calculateVelocity().x * if (rtl) -1f else 1f
                                val coast = if (abs(delta) < .12f) 0f else (vx * .065f / slot).coerceIn(-.4f, .4f)
                                committed = true
                                select((bound + coast).roundToInt().coerceIn(items.indices))
                            }
                            break
                        }
                    }
                } finally {
                    finger = null
                    if (dragged && !committed && original in items.indices) select(original)
                }
            }
        },
    ) {
        val colors = MaterialTheme.colorScheme
        val glass = prefs.liquid
        val night = LocalNightMode.current
        val exclusive = exclusiveThemeOrNull(prefs.themePreset)
        val exBorderColors = exclusive?.let { if (night) it.borderColorsDark else it.borderColorsLight }
        val exPillColors = exclusive?.let { if (night) it.navPillDark else it.navPillLight }
        val slot = (maxWidth - 8.dp).coerceAtLeast(0.dp) / count
        val direction = if (rtl) -1f else 1f
        // Keep animation reads in draw/layer scopes. Both text passes share exactly the same lens.
        val lens = {
            // Read pager offsets during drawing only. A second spring here would trail the page.
            val x = if (pager != null) pager.currentPage + pager.currentPageOffsetFraction else position
            val lag = if (pager != null) {
                val offset = (x - pager.settledPage).coerceIn(-1f, 1f)
                1.7f * offset * (1f - abs(offset)) * direction
            } else (goal - position) * direction
            val strain = if (glass && !reduce) (lag * .38f).coerceIn(-.20f, .20f) else 0f
            DockLens(if (rtl) count - 1 - x else x, lift, strain)
        }
        val navAlpha = (prefs.uiOpacity / 100f).coerceIn(0f, 1f)
        Box(
            Modifier.matchParentSize()
                .then(if (navAlpha > 0.65f) Modifier.shadow(if (glass) 6.dp else 1.dp, CircleShape) else Modifier)
                .background(colors.surfaceContainer.copy(alpha = navAlpha), CircleShape)
                .then(
                    when {
                        !prefs.cardBorder -> Modifier
                        exBorderColors != null -> Modifier.border(1.dp, Brush.linearGradient(exBorderColors.map { it.copy(alpha = if (night) 0.62f else 0.78f) }), CircleShape)
                        glass -> Modifier.border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (night) .28f else .95f),
                                    colors.outlineVariant.copy(alpha = .35f),
                                )
                            ),
                            CircleShape,
                        )
                        else -> Modifier
                    }
                )
        )
        if (visible) {
            Box(
                Modifier.padding(4.dp).width(slot).fillMaxHeight()
                    .graphicsLayer {
                        val frame = lens()
                        translationX = (if (rtl) count - 1 - frame.position else frame.position) * size.width * direction
                        scaleX = frame.widthScale
                        scaleY = frame.heightScale
                        shape = CircleShape
                        shadowElevation = frame.lift * 7.dp.toPx()
                    }
                    .then(if (exPillColors != null) Modifier.background(Brush.horizontalGradient(exPillColors), CircleShape) else Modifier.background(colors.primaryContainer, CircleShape))
                    .then(
                        if (glass) Modifier.background(
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = if (night) .15f else .46f),
                                    Color.Transparent,
                                    colors.primary.copy(alpha = .10f),
                                )
                            ),
                            CircleShape,
                        ).border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (night) .48f else .95f),
                                    Color.Transparent,
                                    colors.primary.copy(alpha = .25f),
                                )
                            ),
                            CircleShape,
                        ) else Modifier
                    ),
            )
        }
        // Clip the unmodified ink out of the lens, then draw a magnified, tinted copy inside it.
        // Only the first row participates in hit testing and accessibility.
        repeat(if (visible) 2 else 1) { pass ->
            val inside = pass == 1
            val tint = if (inside) (if (exclusive != null) Color(0xFFFFFBF4) else colors.primary) else colors.onSurfaceVariant
            Row(
                Modifier.fillMaxSize().padding(horizontal = 4.dp)
                    .then(if (inside) Modifier.clearAndSetSemantics {} else Modifier)
            ) {
                items.forEachIndexed { i, item ->
                    val physicalIndex = if (rtl) count - 1 - i else i
                    val semantics = if (inside) Modifier else Modifier.semantics(mergeDescendants = true) {
                        role = Role.Tab
                        selected = i == selectedIndex
                        onClick { select(i); true }
                    }
                    Column(
                        Modifier.weight(1f).fillMaxHeight().then(semantics)
                            .then(if (visible) Modifier.lensInk(physicalIndex, inside, lens) else Modifier)
                            .graphicsLayer(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box {
                            if (exclusive != null) {
                                ExclusiveNavSlotIcon(
                                    preset = prefs.themePreset,
                                    slotKey = item.slotKey,
                                    customPath = prefs.customNavIconPath(item.slotKey),
                                    fallbackUdimoRes = exclusive.udimoRes,
                                    fallbackIcon = item.icon,
                                    tint = tint,
                                    active = inside,
                                    iconSize = if (inside) 28.dp else 26.dp,
                                    useUdimo = prefs.themeUdimoNav,
                                )
                            } else {
                                Icon(item.icon, null, Modifier.size(21.dp), tint)
                            }
                            if (item.unread > 0) {
                                Badge(Modifier.align(Alignment.TopEnd).offset(10.dp, (-3).dp)) {
                                    Text(if (item.unread > 99) "99+" else item.unread.toString())
                                }
                            }
                        }
                        Text(
                            item.label, color = tint, style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

internal data class DockLens(val position: Float, val lift: Float, val strain: Float) {
    val widthScale get() = 1f + .17f * lift + abs(strain)
    val heightScale get() = 1f + .28f * lift - abs(strain) * .72f

    // The middle of a glyph travels with the finger. Its ends bend back towards the
    // stationary ink at the rim, so a lens crossing a character visibly stretches it.
    fun displacement(x: Float, center: Float, half: Float, width: Float): Float {
        val u = ((x - center) / half).coerceIn(-1f, 1f)
        val dome = 1f - u * u
        val magnify = (x - width * .5f) * (.16f * lift + abs(strain) * .52f)
        return dome * (magnify + width * (.13f * strain - .065f * u * lift))
    }
}

private fun Modifier.lensInk(index: Int, inside: Boolean, frame: () -> DockLens) = drawWithContent {
    val lens = frame()
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@drawWithContent
    val x = (.5f + lens.position - index) * w
    val half = w * lens.widthScale / 2f
    val radius = (h / 2f - 4.dp.toPx()) * lens.heightScale
    val left = x - half
    val right = x + half
    if (right <= 0f || left >= w) {
        if (!inside) drawContent()
        return@drawWithContent
    }
    val path = Path().apply {
        addRoundRect(RoundRect(left, h / 2 - radius, right, h / 2 + radius, CornerRadius(radius)))
    }
    if (!inside) {
        clipPath(path, ClipOp.Difference) { this@drawWithContent.drawContent() }
        return@drawWithContent
    }
    clipPath(path) {
        if (lens.lift < .001f && abs(lens.strain) < .001f) {
            this@drawWithContent.drawContent()
        } else {
            // Reuse the single recorded icon + label layer. Integer strip boundaries
            // avoid seams and work on Android 10 without a bitmap readback or AGSL.
            val step = (w / 16).roundToInt().coerceAtLeast(1)
            val start = left.toInt().coerceAtLeast(0)
            val end = kotlin.math.ceil(right).toInt().coerceAtMost(w.toInt())
            for (a in start until end step step) {
                val b = minOf(a + step, end)
                val from = a - lens.displacement(a.toFloat(), x, half, w)
                val to = b - lens.displacement(b.toFloat(), x, half, w)
                val sx = (b - a) / (to - from)
                clipRect(a.toFloat(), 0f, b.toFloat(), h) {
                    translate(a - from * sx, 0f) {
                        scale(sx, 1f + .16f * lens.lift, Offset(0f, h / 2f)) {
                            this@drawWithContent.drawContent()
                        }
                    }
                }
            }
        }
    }
}
