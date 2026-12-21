package dev.tsdroid.ui.theme

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size

data class NavIconSlotSpec(val key: String, val label: String)

val exclusiveNavIconSlots: List<NavIconSlotSpec> = emptyList()

@Composable
fun ExclusiveHomeDecor(
    preset: Int,
    animate: Boolean,
    modifier: Modifier = Modifier,
) = Unit

@Composable
fun ExclusiveMosaicStrip(
    preset: Int,
    height: Dp = 3.dp,
    modifier: Modifier = Modifier,
) = Unit

@Composable
fun ExclusiveChannelCardBadge(
    preset: Int,
    userCount: Int,
    modifier: Modifier = Modifier,
) = Unit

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
    Icon(fallbackIcon, contentDescription = null, tint = tint, modifier = modifier.size(iconSize))
}

fun exclusiveAuditMessage(preset: Int, isJoin: Boolean, name: String): String? = null
