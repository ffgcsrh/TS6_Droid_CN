package dev.tsdroid.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.tsdroid.data.PrivateConversations
import dev.tsdroid.data.UiStyle
import dev.tsdroid.han.R
import dev.tsdroid.ui.icon.AppIcons
import dev.tsdroid.ui.theme.LocalAppearance
import dev.tsdroid.ui.theme.LocalNeuPalette
import dev.tsdroid.ui.theme.LocalUiStyle
import dev.tsdroid.ui.theme.LocalNightMode
import dev.tsdroid.ui.theme.exclusiveBorder
import dev.tsdroid.ui.theme.exclusiveCardShape
import dev.tsdroid.ui.theme.exclusiveControlShape
import dev.tsdroid.ui.theme.exclusiveThemeOrNull
import androidx.compose.ui.graphics.Brush
import dev.tsdroid.ui.theme.NeuSurfaceStyle
import dev.tsdroid.ui.theme.neuSurface
import dev.tslib.Channel
import dev.tslib.ChannelTree as JChannelTree
import dev.tslib.User

sealed class TreeItem {
    data class ChannelNode(val channel: Channel, val depth: Int) : TreeItem()
    data class UserNode(val user: User, val depth: Int) : TreeItem()
}

private data class ChannelCardBlock(
    val key: String,
    val channel: Channel?,
    val depth: Int,
    val users: List<User>,
    val isSpacer: Boolean,
)

private fun groupChannelBlocks(rows: List<TreeItem>): List<ChannelCardBlock> {
    val result = mutableListOf<ChannelCardBlock>()
    var i = 0
    while (i < rows.size) {
        when (val row = rows[i]) {
            is TreeItem.ChannelNode -> {
                val users = mutableListOf<User>()
                var j = i + 1
                while (j < rows.size) {
                    val userNode = rows[j] as? TreeItem.UserNode ?: break
                    if (userNode.user.channelId != row.channel.id) break
                    users.add(userNode.user)
                    j++
                }
                result.add(
                    ChannelCardBlock(
                        key = "blk_${row.channel.id}",
                        channel = row.channel,
                        depth = row.depth,
                        users = users,
                        isSpacer = parseSpacer(row.channel.name) != null,
                    )
                )
                i = j
            }
            is TreeItem.UserNode -> {
                val chId = row.user.channelId
                val users = mutableListOf<User>()
                var j = i
                while (j < rows.size) {
                    val userNode = rows[j] as? TreeItem.UserNode ?: break
                    if (userNode.user.channelId != chId) break
                    users.add(userNode.user)
                    j++
                }
                result.add(
                    ChannelCardBlock(
                        key = "usr_blk_${chId}_${row.user.id}",
                        channel = null,
                        depth = (row.depth - 1).coerceAtLeast(0),
                        users = users,
                        isSpacer = false,
                    )
                )
                i = j
            }
        }
    }
    return result
}

@Composable
fun ChannelTree(
    channels: List<Channel>,
    users: List<User>,
    onChannelClick: (Long) -> Unit,
    onUserClick: ((User) -> Unit)? = null,
    onUserLongClick: ((User) -> Unit)? = null,
    onUserLongPress: ((User) -> Unit)? = null,
    onChannelLongPress: ((Channel) -> Unit)? = null,
    onWhisperClick: ((User) -> Unit)? = null,
    mutedUserIds: Set<Int> = emptySet(),
    whisperChannelIds: Set<Long> = emptySet(),
    whisperTargetKeys: Set<String> = emptySet(),
    whisperTalkingUserIds: Set<Int> = emptySet(),
    whisperModeActive: Boolean = false,
    channelIcons: Map<Long, ImageBitmap> = emptyMap(),
    userAvatars: Map<String, ImageBitmap> = emptyMap(),
    selfId: Int? = null,
    modifier: Modifier = Modifier,
) {
    // Filter nulls early — JNI arrays can contain null elements
    @Suppress("USELESS_CAST")
    val safeUsers = remember(users) { users.filterNotNull() }
    val prefs = LocalAppearance.current
    val compact = prefs.compactChannelTree
    val usersBeforeChannels = prefs.usersBeforeChannels
    val flattened = remember(channels, safeUsers, usersBeforeChannels) {
        buildTreeItems(channels, safeUsers, usersBeforeChannels)
    }
    val current = safeUsers.find { it.id == selfId }?.channelId
    val expandable = remember(channels) {
        channels.filterNotNull().filter { parseSpacer(it.name) == null }.map { it.id }.toSet()
    }
    var folded by remember { mutableStateOf(emptySet<Long>()) }
    LaunchedEffect(current, expandable) {
        val parents = channels.filterNotNull().associate { it.id to it.parentId }
        folded = folded.intersect(expandable) - channelPath(current, parents)
    }
    val treeItems = remember(flattened, folded) { visibleTreeItems(flattened, folded) }
    val style = LocalUiStyle.current
    val neu = LocalNeuPalette.current
    val radius = when (style) {
        UiStyle.MATERIAL3 -> 16.dp
        else -> prefs.radius.dp
    }
    val reduced = prefs.reducedMotion
    val userCountByChannel = remember(safeUsers) {
        safeUsers.groupingBy { it.channelId }.eachCount()
    }

    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.room_list),
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AppTextButton(onClick = { folded = if (folded.isEmpty()) expandable else emptySet() }) {
                Text(stringResource(if (folded.isEmpty()) R.string.collapse_all else R.string.expand_all))
            }
        }

        if (style == UiStyle.ORIGINAL) {
            LazyColumn(Modifier.weight(1f)) {
                items(treeItems.size, key = { index ->
                    when (val item = treeItems[index]) {
                        is TreeItem.ChannelNode -> "ch_${item.channel.id}"
                        is TreeItem.UserNode -> "usr_${item.user.id}"
                    }
                }) { index ->
                    val item = treeItems[index]
                    val channel = (item as? TreeItem.ChannelNode)?.channel
                    val spacer = channel?.let { parseSpacer(it.name) } != null
                    val prev = treeItems.getOrNull(index - 1)
                    val next = treeItems.getOrNull(index + 1)
                    val start = channel != null || (item is TreeItem.UserNode && when (prev) {
                        is TreeItem.ChannelNode -> prev.channel.id != item.user.channelId
                        is TreeItem.UserNode -> prev.user.channelId != item.user.channelId
                        null -> true
                    })
                    val end = next !is TreeItem.UserNode || when (item) {
                        is TreeItem.ChannelNode -> next.user.channelId != item.channel.id
                        is TreeItem.UserNode -> next.user.channelId != item.user.channelId
                    }
                    val top = if (start) radius else 0.dp
                    val bottom = if (end) radius else 0.dp
                    val exclusive = exclusiveThemeOrNull(prefs.themePreset)
                    val night = LocalNightMode.current
                    val card = if (exclusive != null && start && end) exclusiveCardShape(prefs.themePreset, prefs.radius)
                        else RoundedCornerShape(top, top, bottom, bottom)
                    val depth = when (item) {
                        is TreeItem.ChannelNode -> item.depth
                        is TreeItem.UserNode -> (item.depth - 1).coerceAtLeast(0)
                    }
                    val placement = if (reduced) Modifier else Modifier.animateItem()
                    val exBorderMod = if (exclusive != null && !spacer && prefs.cardBorder) {
                        val cols = if (night) exclusive.borderColorsDark else exclusive.borderColorsLight
                        Modifier.border(0.9.dp, Brush.linearGradient(cols.map { it.copy(alpha = if (night) 0.52f else 0.68f) }), card)
                    } else Modifier
                    Box(
                        placement.fillMaxWidth()
                            .padding(
                                start = (depth.coerceAtMost(5) * 10).dp,
                                bottom = if (end) (if (compact) 4.dp else 8.dp) else 0.dp,
                            )
                            .background(if (spacer) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = (prefs.uiOpacity / 100f).coerceIn(0.65f, 0.96f)), card)
                            .then(exBorderMod),
                    ) {
                        when (item) {
                            is TreeItem.ChannelNode -> ChannelRow(
                                channel = item.channel,
                                userCount = userCountByChannel[item.channel.id] ?: 0,
                                expanded = item.channel.id !in folded,
                                current = item.channel.id == current,
                                onExpand = {
                                    val id = item.channel.id
                                    folded = if (id in folded) folded - id else folded + id
                                },
                                onJoin = { onChannelClick(item.channel.id) },
                                onLongClick = onChannelLongPress?.let { { it(item.channel) } },
                                isWhisperTarget = item.channel.id in whisperChannelIds,
                                icon = channelIcons[item.channel.iconId],
                                compact = compact,
                            )
                            is TreeItem.UserNode -> UserItem(
                                user = item.user,
                                avatar = item.user.uid?.let { userAvatars[it] },
                                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, bottom = if (end) (if (compact) 3.dp else 5.dp) else 0.dp),
                                onClick = onUserClick?.let { { it(item.user) } },
                                onLongClick = onUserLongPress?.let { { it(item.user) } },
                                onToggleMute = onUserLongClick?.let { { it(item.user) } },
                                onToggleWhisper = onWhisperClick?.let { { it(item.user) } },
                                isLocallyMuted = item.user.id in mutedUserIds,
                                isWhisperTarget = PrivateConversations.keyFor(item.user.uid, item.user.id) in whisperTargetKeys,
                                isWhisperTalking = item.user.id in whisperTalkingUserIds,
                                isWhisperModeActive = whisperModeActive,
                                isSelf = item.user.id == selfId,
                                compact = compact,
                            )
                        }
                    }
                }
            }
        } else {
            // Material 3 & Neumorphism render each channel + its direct users as one unified card block
            // (and render a standalone indented member card when sub-channels precede direct members).
            val blocks = remember(treeItems) { groupChannelBlocks(treeItems) }
            val colors = MaterialTheme.colorScheme
            val night = LocalNightMode.current
            val exclusive = exclusiveThemeOrNull(prefs.themePreset)
            val cardShape = if (exclusive != null) exclusiveCardShape(prefs.themePreset, prefs.radius) else RoundedCornerShape(radius)
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    horizontal = if (style == UiStyle.NEUMORPHISM) 10.dp else 4.dp,
                    vertical = if (compact) 3.dp else (if (style == UiStyle.NEUMORPHISM) 8.dp else 4.dp),
                ),
                verticalArrangement = Arrangement.spacedBy(
                    when {
                        compact && style == UiStyle.NEUMORPHISM -> 8.dp
                        compact -> 4.dp
                        style == UiStyle.NEUMORPHISM -> 14.dp
                        else -> 8.dp
                    }
                ),
            ) {
                items(blocks, key = { it.key }) { block ->
                    val placement = if (reduced) Modifier else Modifier.animateItem()
                    val containerMod = when {
                        block.isSpacer -> Modifier
                        style == UiStyle.NEUMORPHISM && neu != null -> {
                            Modifier
                                .neuSurface(neu, cardShape, NeuSurfaceStyle.Raised, elevation = if (compact) 3.dp else 5.dp)
                                .clip(cardShape)
                        }
                        exclusive != null -> {
                            val bg = colors.surfaceContainerLow.copy(alpha = (prefs.uiOpacity / 100f).coerceIn(0.68f, 0.96f))
                            Modifier
                                .background(bg, cardShape)
                                .clip(cardShape)
                                .exclusiveBorder(prefs.themePreset, night, cardShape, enabled = prefs.cardBorder, width = 1.dp)
                        }
                        else -> {
                            val bg = if (prefs.m3OutlinedCards) colors.surface else colors.surfaceContainerLow
                            Modifier
                                .background(bg, cardShape)
                                .then(
                                    if (prefs.m3OutlinedCards) Modifier.border(1.dp, colors.outlineVariant, cardShape)
                                    else Modifier
                                )
                                .clip(cardShape)
                        }
                    }
                    Column(
                        placement
                            .fillMaxWidth()
                            .padding(start = (block.depth.coerceAtMost(5) * 10).dp)
                            .then(containerMod),
                    ) {
                        val ch = block.channel
                        if (ch != null) {
                            if (exclusive != null && prefs.themeDecor) {
                                dev.tsdroid.ui.theme.ExclusiveMosaicStrip(preset = prefs.themePreset, height = 3.dp)
                            }
                            ChannelRow(
                                channel = ch,
                                userCount = userCountByChannel[ch.id] ?: 0,
                                expanded = ch.id !in folded,
                                current = ch.id == current,
                                onExpand = {
                                    val id = ch.id
                                    folded = if (id in folded) folded - id else folded + id
                                },
                                onJoin = { onChannelClick(ch.id) },
                                onLongClick = onChannelLongPress?.let { { it(ch) } },
                                isWhisperTarget = ch.id in whisperChannelIds,
                                icon = channelIcons[ch.iconId],
                                compact = compact,
                            )
                        }
                        if (block.users.isNotEmpty()) {
                            if (ch != null) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    color = colors.outlineVariant.copy(alpha = 0.4f),
                                )
                            }
                            block.users.forEachIndexed { idx, user ->
                                UserItem(
                                    user = user,
                                    avatar = user.uid?.let { userAvatars[it] },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = 14.dp,
                                            end = 4.dp,
                                            top = if (ch == null && idx == 0) (if (compact) 3.dp else 6.dp) else 0.dp,
                                            bottom = if (idx == block.users.lastIndex) (if (compact) 3.dp else 6.dp) else 0.dp,
                                        ),
                                    onClick = onUserClick?.let { { it(user) } },
                                    onLongClick = onUserLongPress?.let { { it(user) } },
                                    onToggleMute = onUserLongClick?.let { { it(user) } },
                                    onToggleWhisper = onWhisperClick?.let { { it(user) } },
                                    isLocallyMuted = user.id in mutedUserIds,
                                    isWhisperTarget = PrivateConversations.keyFor(user.uid, user.id) in whisperTargetKeys,
                                    isWhisperTalking = user.id in whisperTalkingUserIds,
                                    isWhisperModeActive = whisperModeActive,
                                    isSelf = user.id == selfId,
                                    compact = compact,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun channelPath(current: Long?, parents: Map<Long, Long>): Set<Long> {
    val path = mutableSetOf<Long>()
    var id = current
    while (id != null && id in parents && path.add(id)) id = parents[id]
    return path
}

internal fun visibleTreeItems(rows: List<TreeItem>, folded: Set<Long>): List<TreeItem> {
    if (folded.isEmpty()) return rows
    var hiddenBelow = Int.MAX_VALUE
    return rows.filter { row ->
        when (row) {
            is TreeItem.ChannelNode -> if (row.depth > hiddenBelow) false else {
                hiddenBelow = if (row.channel.id in folded) row.depth else Int.MAX_VALUE
                true
            }
            is TreeItem.UserNode -> row.depth <= hiddenBelow
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChannelRow(
    channel: Channel,
    userCount: Int,
    expanded: Boolean,
    current: Boolean,
    onExpand: () -> Unit,
    onJoin: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    isWhisperTarget: Boolean = false,
    icon: ImageBitmap? = null,
    compact: Boolean = false,
) {
    val spacer = remember(channel.name) { parseSpacer(channel.name) }

    if (spacer != null) {
        when (spacer.type) {
            SpacerType.REPEAT -> {
                HorizontalDivider(
                    modifier = Modifier.padding(
                        start = 0.dp, top = 4.dp, bottom = 4.dp, end = 8.dp,
                    ),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
            else -> {
                val align = when (spacer.type) {
                    SpacerType.CENTER -> TextAlign.Center
                    SpacerType.RIGHT -> TextAlign.End
                    else -> TextAlign.Start
                }
                val hasText = spacer.displayText.isNotEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 0.dp,
                            top = if (hasText) 4.dp else 2.dp,
                            bottom = if (hasText) 4.dp else 2.dp,
                            end = 8.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = spacer.displayText.ifEmpty { " " },
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = align,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    } else {
        val style = LocalUiStyle.current
        val neu = LocalNeuPalette.current
        val colors = MaterialTheme.colorScheme
        val angle by animateFloatAsState(
            if (expanded) 90f else 0f, tween(if (LocalAppearance.current.reducedMotion) 0 else 180),
            label = "expandChannel",
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = if (compact) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
        ) {
            Row(
                Modifier.weight(1f).heightIn(min = if (compact) 38.dp else 50.dp)
                    .combinedClickable(
                        onClick = if (channel.hasPassword && !current) onJoin else onExpand,
                        onLongClick = onLongClick,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
            ) {
                Icon(
                    AppIcons.Chevron,
                    stringResource(if (expanded) R.string.collapse_room else R.string.expand_room, channel.name),
                    Modifier.size(if (compact) 26.dp else 32.dp).combinedClickable(onClick = onExpand).padding(if (compact) 4.dp else 6.dp).rotate(angle),
                )
                if (icon != null) Image(icon, null, Modifier.size(if (compact) 16.dp else 20.dp), contentScale = ContentScale.Fit)
                Text(
                    channel.name,
                    Modifier.weight(1f, fill = false),
                    style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isWhisperTarget) Icon(
                    AppIcons.Whisper,
                    stringResource(R.string.whisper_channel_target),
                    Modifier.size(if (compact) 14.dp else 16.dp),
                    tint = colors.tertiary,
                )
                if (channel.hasPassword) Icon(
                    AppIcons.Lock,
                    stringResource(R.string.channel_password_required),
                    Modifier.size(if (compact) 12.dp else 14.dp),
                )
                Text("($userCount)", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                val rowPrefs = LocalAppearance.current
                if (exclusiveThemeOrNull(rowPrefs.themePreset) != null && rowPrefs.themeDecor && !compact) {
                    dev.tsdroid.ui.theme.ExclusiveChannelCardBadge(preset = rowPrefs.themePreset, userCount = userCount)
                }
            }
            if (current) {
                Row(
                    modifier = if (style == UiStyle.NEUMORPHISM && neu != null) {
                        Modifier
                            .neuSurface(neu, CircleShape, NeuSurfaceStyle.Inset, elevation = 2.5.dp)
                            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 3.dp else 5.dp)
                    } else Modifier,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(AppIcons.Channel, null, Modifier.size(if (compact) 14.dp else 16.dp), tint = colors.primary)
                    Text(
                        stringResource(R.string.current_room),
                        color = colors.primary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            } else if (style == UiStyle.NEUMORPHISM && neu != null) {
                Box(
                    modifier = Modifier
                        .neuSurface(neu, CircleShape, NeuSurfaceStyle.Raised, elevation = 3.5.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onJoin)
                        .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 4.dp else 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.join_voice),
                        color = colors.primary,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                TextButton(
                    onClick = onJoin,
                    shape = exclusiveControlShape(LocalAppearance.current.themePreset, CircleShape),
                    contentPadding = if (compact) PaddingValues(horizontal = 10.dp, vertical = 2.dp) else ButtonDefaults.TextButtonContentPadding,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (style == UiStyle.MATERIAL3) colors.secondaryContainer else colors.primaryContainer,
                        contentColor = if (style == UiStyle.MATERIAL3) colors.onSecondaryContainer else colors.primary,
                    ),
                ) { Text(stringResource(R.string.join_voice)) }
            }
        }
    }
}

internal fun buildTreeItems(
    channels: List<Channel>,
    users: List<User>,
    usersBeforeChannels: Boolean = true,
): List<TreeItem> {
    if (channels.isEmpty()) return emptyList()

    // Filter out any null elements that may come from JNI
    @Suppress("USELESS_CAST")
    val safeChannels = channels.filterNotNull()
    @Suppress("USELESS_CAST")
    val safeUsers = users.filterNotNull()

    if (safeChannels.isEmpty()) return emptyList()

    val tree = JChannelTree.fromChannels(safeChannels.toTypedArray())
    val usersByChannel = safeUsers.groupBy { it.channelId }

    val items = mutableListOf<TreeItem>()

    fun addChannel(channel: Channel, depth: Int) {
        items.add(TreeItem.ChannelNode(channel, depth))
        val directUsers = usersByChannel[channel.id].orEmpty()
        val children = tree.getChildren(channel.id)?.filterNotNull().orEmpty()
        if (usersBeforeChannels) {
            directUsers.forEach { user ->
                items.add(TreeItem.UserNode(user, depth + 1))
            }
            children.forEach { child ->
                addChannel(child, depth + 1)
            }
        } else {
            children.forEach { child ->
                addChannel(child, depth + 1)
            }
            directUsers.forEach { user ->
                items.add(TreeItem.UserNode(user, depth + 1))
            }
        }
    }

    try {
        tree.roots?.filterNotNull()?.forEach { root -> addChannel(root, 0) }
    } finally {
        tree.close()
    }
    return items
}
