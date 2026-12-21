package dev.tsdroid.ui.component

import dev.tslib.Channel
import dev.tslib.User
import org.junit.Assert.assertEquals
import org.junit.Test

class ChannelTreeOrderingTest {
    private fun channel(id: Long, parentId: Long, name: String, order: Int = 0): Channel =
        Channel(id, parentId, name, "", "", order, true, false, false, false, 4, 6, -1, -1, 0, 0L, 0L)

    private fun user(id: Int, channelId: Long, name: String): User =
        User(id, "uid-$id", id.toLong(), channelId, name, 0, false, false, false, true, true, false, false, false, false, false, 0, "", longArrayOf(), 0L, "", "", "", "", "", 0L)

    @Test
    fun usersBeforeChannelsPlacesDirectMembersAboveSubChannels() {
        val channels = listOf(channel(1, 0, "Root"), channel(2, 1, "Sub", order = 0))
        val users = listOf(user(10, 1, "Alice"), user(20, 2, "Bob"))

        val labels = buildTreeItems(channels, users, usersBeforeChannels = true).map {
            when (it) {
                is TreeItem.ChannelNode -> "C:${it.channel.name}"
                is TreeItem.UserNode -> "U:${it.user.nickname}"
            }
        }
        assertEquals(listOf("C:Root", "U:Alice", "C:Sub", "U:Bob"), labels)
    }

    @Test
    fun subChannelsFirstPlacesDirectMembersAfterSubChannels() {
        val channels = listOf(channel(1, 0, "Root"), channel(2, 1, "Sub", order = 0))
        val users = listOf(user(10, 1, "Alice"), user(20, 2, "Bob"))

        val labels = buildTreeItems(channels, users, usersBeforeChannels = false).map {
            when (it) {
                is TreeItem.ChannelNode -> "C:${it.channel.name}"
                is TreeItem.UserNode -> "U:${it.user.nickname}"
            }
        }
        assertEquals(listOf("C:Root", "C:Sub", "U:Bob", "U:Alice"), labels)
    }
}
