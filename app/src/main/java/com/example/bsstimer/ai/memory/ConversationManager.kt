package com.example.bsstimer.ai.memory

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class ChatMessage(
    val id: Long = 0,
    val conversationId: String,
    val sender: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

object ConversationSql {
    const val SELECT_RECENT_MESSAGES = """
        SELECT id, conversation_id, sender, text, timestamp
        FROM (
            SELECT id, conversation_id, sender, text, timestamp
            FROM messages
            WHERE conversation_id = ?
            ORDER BY id DESC
            LIMIT CAST(? AS INTEGER)
        )
        ORDER BY id ASC
    """
}

interface ConversationStorage {
    fun ensureConversation(id: String, title: String, createdAt: Long)
    fun insertMessage(message: ChatMessage): Long
    fun getRecentMessages(conversationId: String, limit: Int): List<ChatMessage>
    fun updateLatestAssistantMessage(conversationId: String, text: String): Boolean = false
    fun getConversationCreatedAt(conversationId: String): Long?
    fun clearConversation(conversationId: String)
    fun close() {}
}

class ConversationDbHelper(context: Context) : SQLiteOpenHelper(context, "bss_ai_conversations.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE conversations (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE messages (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                conversation_id TEXT NOT NULL,
                sender TEXT NOT NULL,
                text TEXT NOT NULL,
                timestamp INTEGER NOT NULL,
                FOREIGN KEY(conversation_id) REFERENCES conversations(id) ON DELETE CASCADE
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS messages")
        db.execSQL("DROP TABLE IF EXISTS conversations")
        onCreate(db)
    }
}

class SqliteConversationStorage(context: Context) : ConversationStorage {
    private val dbHelper = ConversationDbHelper(context)
    private val dbLock = Any()

    override fun ensureConversation(id: String, title: String, createdAt: Long) {
        synchronized(dbLock) {
            val db = dbHelper.writableDatabase
            val cv = ContentValues().apply {
                put("id", id)
                put("title", title)
                put("created_at", createdAt)
            }
            // Use CONFLICT_IGNORE so existing conversations preserve their original created_at and avoid cascade deletes.
            db.insertWithOnConflict("conversations", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }

    override fun insertMessage(message: ChatMessage): Long {
        synchronized(dbLock) {
            val db = dbHelper.writableDatabase
            ensureConversation(
                id = message.conversationId,
                title = "Conversation ${message.conversationId.take(4)}",
                createdAt = message.timestamp
            )
            val cv = ContentValues().apply {
                put("conversation_id", message.conversationId)
                put("sender", message.sender)
                put("text", message.text)
                put("timestamp", message.timestamp)
            }
            return db.insert("messages", null, cv)
        }
    }

    override fun updateLatestAssistantMessage(conversationId: String, text: String): Boolean {
        synchronized(dbLock) {
            val db = dbHelper.writableDatabase
            val values = ContentValues().apply { put("text", text) }
            val changed = db.update(
                "messages",
                values,
                "id = (SELECT id FROM messages WHERE conversation_id = ? AND sender = 'Assistant' ORDER BY id DESC LIMIT 1)",
                arrayOf(conversationId)
            )
            return changed > 0
        }
    }

    override fun getRecentMessages(conversationId: String, limit: Int): List<ChatMessage> {
        if (limit <= 0) return emptyList()
        synchronized(dbLock) {
            val db = dbHelper.readableDatabase
            val list = mutableListOf<ChatMessage>()
            db.rawQuery(
                ConversationSql.SELECT_RECENT_MESSAGES.trimIndent(),
                arrayOf(conversationId, limit.toString())
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(
                        ChatMessage(
                            id = cursor.getLong(0),
                            conversationId = cursor.getString(1),
                            sender = cursor.getString(2),
                            text = cursor.getString(3),
                            timestamp = cursor.getLong(4)
                        )
                    )
                }
            }
            return list
        }
    }

    override fun getConversationCreatedAt(conversationId: String): Long? {
        synchronized(dbLock) {
            val db = dbHelper.readableDatabase
            db.rawQuery(
                "SELECT created_at FROM conversations WHERE id = ? LIMIT 1",
                arrayOf(conversationId)
            ).use { cursor ->
                return if (cursor.moveToFirst()) cursor.getLong(0) else null
            }
        }
    }

    override fun clearConversation(conversationId: String) {
        synchronized(dbLock) {
            val db = dbHelper.writableDatabase
            db.delete("messages", "conversation_id = ?", arrayOf(conversationId))
            db.delete("conversations", "id = ?", arrayOf(conversationId))
        }
    }

    override fun close() {
        synchronized(dbLock) {
            dbHelper.close()
        }
    }
}

class ConversationManager internal constructor(
    private val storage: ConversationStorage,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    constructor(context: Context) : this(SqliteConversationStorage(context))

    fun createConversation(id: String, title: String) {
        storage.ensureConversation(id, title, clock())
    }

    fun saveMessage(message: ChatMessage): Long {
        return storage.insertMessage(message)
    }

    fun replaceLatestAssistantMessage(conversationId: String, text: String) {
        if (!storage.updateLatestAssistantMessage(conversationId, text)) {
            storage.insertMessage(ChatMessage(conversationId = conversationId, sender = "Assistant", text = text))
        }
    }

    fun getMessagesForConversation(conversationId: String, limit: Int = 20): List<ChatMessage> {
        return storage.getRecentMessages(conversationId, limit)
    }

    fun getConversationCreatedAt(conversationId: String): Long? {
        return storage.getConversationCreatedAt(conversationId)
    }

    fun clearConversation(conversationId: String) {
        storage.clearConversation(conversationId)
    }

    fun close() {
        storage.close()
    }
}
