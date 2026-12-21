package dev.tsdroid.data

data class ChannelMemberSnapshot(
    val id: Int,
    val channelId: Long,
    val nickname: String,
    val clientType: Int = 0,
)

data class ChannelAuditEvent(
    val nickname: String,
    val joined: Boolean,
)

/**
 * Computes member joins/leaves for the user's current channel between two snapshots.
 * Returns an empty list on initial load or when the user switched channels themselves,
 * avoiding a burst of misleading join/leave messages.
 */
internal fun diffChannelMembers(
    prevChannelId: Long?,
    prevUsers: List<ChannelMemberSnapshot>,
    nextChannelId: Long?,
    nextUsers: List<ChannelMemberSnapshot>,
    selfId: Int?,
): List<ChannelAuditEvent> {
    if (prevChannelId == null || nextChannelId == null || prevChannelId != nextChannelId) {
        return emptyList()
    }
    val prevInChannel = prevUsers
        .filter { it.channelId == prevChannelId && it.clientType == 0 && it.id != selfId }
        .associateBy { it.id }
    val nextInChannel = nextUsers
        .filter { it.channelId == nextChannelId && it.clientType == 0 && it.id != selfId }
        .associateBy { it.id }

    val events = mutableListOf<ChannelAuditEvent>()
    nextInChannel.forEach { (id, user) ->
        if (id !in prevInChannel) {
            events.add(ChannelAuditEvent(user.nickname, joined = true))
        }
    }
    prevInChannel.forEach { (id, user) ->
        if (id !in nextInChannel) {
            events.add(ChannelAuditEvent(user.nickname, joined = false))
        }
    }
    return events
}
