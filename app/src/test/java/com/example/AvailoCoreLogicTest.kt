package com.example

import com.example.data.repository.DiscoveredWhatsAppChat
import com.example.data.repository.NumberReplyRule
import com.example.data.repository.discoveredChatsToJson
import com.example.data.repository.numberReplyRulesToJson
import com.example.data.repository.parseDiscoveredChats
import com.example.data.repository.parseNumberReplyRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AvailoCoreLogicTest {

    @Test
    fun numberReplyRules_roundTripSerialization_preservesGroupsAndNameOnlyContacts() {
        val original = listOf(
            NumberReplyRule(
                number = "+919876543210",
                name = "Mom",
                action = NumberReplyRule.ACTION_ALLOW,
                replies = emptyList(),
                isGroup = false,
                alwaysActive = true
            ),
            NumberReplyRule(
                number = "Rahul Sharma",
                name = "Rahul Sharma",
                action = NumberReplyRule.ACTION_REPLY,
                replies = listOf("Hi [name], back at [back_at]."),
                isGroup = false,
                alwaysActive = false
            ),
            NumberReplyRule(
                number = "Office Updates",
                name = "Office Updates",
                action = NumberReplyRule.ACTION_IGNORE,
                replies = emptyList(),
                isGroup = true,
                alwaysActive = true
            )
        )

        val json = numberReplyRulesToJson(original)
        val restored = parseNumberReplyRules(json)

        assertEquals(3, restored.size)
        assertEquals("Mom", restored[0].name)
        assertEquals(NumberReplyRule.ACTION_ALLOW, restored[0].action)
        assertTrue(restored[0].alwaysActive)

        assertEquals("Rahul Sharma", restored[1].number)
        assertEquals("Hi [name], back at [back_at].", restored[1].replies.first())
        assertFalse(restored[1].isGroup)

        assertEquals("Office Updates", restored[2].name)
        assertEquals(NumberReplyRule.ACTION_IGNORE, restored[2].action)
        assertTrue(restored[2].isGroup)
    }

    @Test
    fun parseNumberReplyRules_handlesMalformedJsonGracefully() {
        assertTrue(parseNumberReplyRules("").isEmpty())
        assertTrue(parseNumberReplyRules("not-valid-json{{{").isEmpty())
    }

    @Test
    fun discoveredChats_roundTripSerialization_preservesMetadata() {
        val chats = listOf(
            DiscoveredWhatsAppChat(title = "Family Group", isGroup = true, timestamp = 1700000000000L),
            DiscoveredWhatsAppChat(title = "Alex", isGroup = false, timestamp = 1700000050000L)
        )

        val restored = parseDiscoveredChats(discoveredChatsToJson(chats))
        assertEquals(2, restored.size)
        assertEquals("Family Group", restored[0].title)
        assertTrue(restored[0].isGroup)
        assertEquals("Alex", restored[1].title)
        assertFalse(restored[1].isGroup)
    }

    @Test
    fun normalizePhoneDigits_stripsFormattingCleanly() {
        assertEquals("919876543210", com.example.data.repository.normalizePhoneDigits("+91 (987) 654-3210"))
        assertEquals("", com.example.data.repository.normalizePhoneDigits("Rahul Sharma"))
    }
}
