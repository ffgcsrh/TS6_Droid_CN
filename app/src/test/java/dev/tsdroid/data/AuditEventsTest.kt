package dev.tsdroid.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuditEventsTest {
    @Test
    fun skipsInitialLoadAndChannelSwitch() {
        val alice = ChannelMemberSnapshot(id = 2, channelId = 10, nickname = "Alice")
        assertTrue(diffChannelMembers(null, emptyList(), 10, listOf(alice), selfId = 1).isEmpty())
        assertTrue(diffChannelMembers(10, listOf(alice), 20, listOf(alice), selfId = 1).isEmpty())
    }

    @Test
    fun reportsMemberJoinAndLeaveInCurrentChannelOnly() {
        val prev = listOf(
            ChannelMemberSnapshot(id = 1, channelId = 10, nickname = "Me"),
            ChannelMemberSnapshot(id = 2, channelId = 10, nickname = "Alice"),
            ChannelMemberSnapshot(id = 3, channelId = 99, nickname = "Bob"),
        )
        val next = listOf(
            ChannelMemberSnapshot(id = 1, channelId = 10, nickname = "Me"),
            ChannelMemberSnapshot(id = 3, channelId = 10, nickname = "Bob"),
            ChannelMemberSnapshot(id = 4, channelId = 10, nickname = "QueryBot", clientType = 1),
        )
        val events = diffChannelMembers(10, prev, 10, next, selfId = 1)
        assertEquals(
            listOf(
                ChannelAuditEvent("Bob", joined = true),
                ChannelAuditEvent("Alice", joined = false),
            ),
            events,
        )
    }
}
