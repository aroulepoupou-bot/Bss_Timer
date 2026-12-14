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

class ConversationManager(context: Context) {
    private val dbHelper = ConversationDbHelper(context)

    fun createConversation(id: String, title: String) {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("id", id)
            put("title", title)
            put("created_at", System.currentTimeMillis())
        }
        db.insertWithOnConflict("conversations", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun saveMessage(message: ChatMessage): Long {
        val db = dbHelper.writableDatabase
        createConversation(message.conversationId, "Conversation ${message.conversationId.take(4)}")
        val cv = ContentValues().apply {
            put("conversation_id", message.conversationId)
            put("sender", message.sender)
            put("text", message.text)
            put("timestamp", message.timestamp)
        }
        return db.insert("messages", null, cv)
    }

    fun getMessagesForConversation(conversationId: String, limit: Int = 20): List<ChatMessage> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<ChatMessage>()
        val cursor = db.rawQuery(
            "SELECT id, conversation_id, sender, text, timestamp FROM messages WHERE conversation_id = ? ORDER BY id ASC LIMIT ?",
            arrayOf(conversationId, limit.toString())
        )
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
        cursor.close()
        return list
    }

    fun clearConversation(conversationId: String) {
        val db = dbHelper.writableDatabase
        db.delete("messages", "conversation_id = ?", arrayOf(conversationId))
        db.delete("conversations", "id = ?", arrayOf(conversationId))
    }
}
