package com.example.bsstimer.ai.memory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationManagerTest {

    private class InMemoryConversationStorage : ConversationStorage {
        private val conversations = mutableMapOf<String, Pair<String, Long>>()
        private val messages = mutableListOf<ChatMessage>()
        private var nextId = 1L

        override fun ensureConversation(id: String, title: String, createdAt: Long) {
            if (!conversations.containsKey(id)) {
                conversations[id] = title to createdAt
            }
        }

        override fun insertMessage(message: ChatMessage): Long {
            ensureConversation(
                id = message.conversationId,
                title = "Conversation ${message.conversationId.take(4)}",
                createdAt = message.timestamp
            )
            val id = nextId++
            messages.add(message.copy(id = id))
            return id
        }

        override fun getRecentMessages(conversationId: String, limit: Int): List<ChatMessage> {
            if (limit <= 0) return emptyList()
            return messages
                .filter { it.conversationId == conversationId }
                .takeLast(limit)
        }

        override fun getConversationCreatedAt(conversationId: String): Long? {
            return conversations[conversationId]?.second
        }

        override fun clearConversation(conversationId: String) {
            messages.removeAll { it.conversationId == conversationId }
            conversations.remove(conversationId)
        }
    }

    @Test
    fun getMessagesForConversationReturnsMostRecentInChronologicalOrder() {
        val manager = ConversationManager(InMemoryConversationStorage())
        for (i in 1..25) {
            manager.saveMessage(
                ChatMessage(
                    conversationId = "session_1",
                    sender = if (i % 2 == 1) "You" else "Assistant",
                    text = "Message #$i",
                    timestamp = 1000L + i
                )
            )
        }

        val recent10 = manager.getMessagesForConversation("session_1", limit = 10)
        assertEquals(10, recent10.size)
        assertEquals("Message #16", recent10.first().text)
        assertEquals("Message #25", recent10.last().text)
        assertEquals((16..25).map { "Message #$it" }, recent10.map { it.text })
    }

    @Test
    fun saveMessageAndCreateConversationPreserveOriginalCreatedAt() {
        var now = 10_000L
        val manager = ConversationManager(InMemoryConversationStorage()) { now }

        manager.createConversation("conv_a", "Initial Title")
        assertEquals(10_000L, manager.getConversationCreatedAt("conv_a"))

        now = 50_000L
        manager.saveMessage(ChatMessage(conversationId = "conv_a", sender = "You", text = "Hello", timestamp = 50_000L))
        manager.createConversation("conv_a", "Attempted Overwrite")

        assertEquals(10_000L, manager.getConversationCreatedAt("conv_a"))
        assertEquals(1, manager.getMessagesForConversation("conv_a").size)
    }

    @Test
    fun clearConversationDeletesOnlyTargetConversation() {
        val manager = ConversationManager(InMemoryConversationStorage())
        manager.saveMessage(ChatMessage(conversationId = "c1", sender = "You", text = "One"))
        manager.saveMessage(ChatMessage(conversationId = "c2", sender = "You", text = "Two"))

        manager.clearConversation("c1")

        assertTrue(manager.getMessagesForConversation("c1").isEmpty())
        assertNull(manager.getConversationCreatedAt("c1"))
        assertEquals(1, manager.getMessagesForConversation("c2").size)
    }

    @Test
    fun sqliteQuerySelectsNewestLimitThenOrdersAscending() {
        val normalizedSql = ConversationSql.SELECT_RECENT_MESSAGES.replace(Regex("\\s+"), " ").trim()
        assertTrue(normalizedSql.contains("ORDER BY id DESC LIMIT CAST(? AS INTEGER)"))
        assertTrue(normalizedSql.endsWith("ORDER BY id ASC"))
        assertFalse(normalizedSql.startsWith("SELECT id, conversation_id, sender, text, timestamp FROM messages WHERE"))
    }
}
