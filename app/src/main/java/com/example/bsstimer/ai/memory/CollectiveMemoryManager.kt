package com.example.bsstimer.ai.memory

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

enum class KnowledgeStatus {
    PENDING,
    VERIFIED,
    REJECTED,
    SUPERSEDED
}

data class KnowledgeProposal(
    val id: Long = 0,
    val category: String,
    val question: String,
    val proposedAnswer: String,
    val status: KnowledgeStatus = KnowledgeStatus.PENDING,
    val source: String = "User Correction",
    val timestamp: Long = System.currentTimeMillis()
)

data class ErrorMemory(
    val id: Long = 0,
    val question: String,
    val incorrectAnswer: String,
    val correctAnswer: String,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis()
)

fun interface VerifiedKnowledgeProvider {
    fun getVerifiedKnowledge(): List<KnowledgeProposal>
}

interface CollectiveMemoryStore {
    fun insertProposal(category: String, question: String, proposedAnswer: String, source: String, timestamp: Long): Long
    fun insertError(question: String, incorrectAnswer: String, correctAnswer: String, reason: String, timestamp: Long): Long
    fun updateProposalStatus(id: Long, status: KnowledgeStatus)
    fun getProposalsByStatus(status: KnowledgeStatus): List<KnowledgeProposal>
    fun getErrorMemories(limit: Int): List<ErrorMemory>
    fun close() {}
}

class CollectiveMemoryDbHelper(context: Context) : SQLiteOpenHelper(context, "bss_ai_collective_memory.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE knowledge_proposals (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                category TEXT NOT NULL,
                question TEXT NOT NULL,
                proposed_answer TEXT NOT NULL,
                status TEXT NOT NULL,
                source TEXT NOT NULL,
                timestamp INTEGER NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE error_memories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                question TEXT NOT NULL,
                incorrect_answer TEXT NOT NULL,
                correct_answer TEXT NOT NULL,
                reason TEXT NOT NULL,
                timestamp INTEGER NOT NULL
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS knowledge_proposals")
        db.execSQL("DROP TABLE IF EXISTS error_memories")
        onCreate(db)
    }
}

class SqliteCollectiveMemoryStore(context: Context) : CollectiveMemoryStore {
    private val dbHelper = CollectiveMemoryDbHelper(context)
    private val dbLock = Any()

    override fun insertProposal(
        category: String,
        question: String,
        proposedAnswer: String,
        source: String,
        timestamp: Long
    ): Long {
        synchronized(dbLock) {
            val db = dbHelper.writableDatabase
            val cv = ContentValues().apply {
                put("category", category)
                put("question", question)
                put("proposed_answer", proposedAnswer)
                put("status", KnowledgeStatus.PENDING.name)
                put("source", source)
                put("timestamp", timestamp)
            }
            return db.insert("knowledge_proposals", null, cv)
        }
    }

    override fun insertError(
        question: String,
        incorrectAnswer: String,
        correctAnswer: String,
        reason: String,
        timestamp: Long
    ): Long {
        synchronized(dbLock) {
            val db = dbHelper.writableDatabase
            val cv = ContentValues().apply {
                put("question", question)
                put("incorrect_answer", incorrectAnswer)
                put("correct_answer", correctAnswer)
                put("reason", reason)
                put("timestamp", timestamp)
            }
            return db.insert("error_memories", null, cv)
        }
    }

    override fun updateProposalStatus(id: Long, status: KnowledgeStatus) {
        synchronized(dbLock) {
            val db = dbHelper.writableDatabase
            val cv = ContentValues().apply {
                put("status", status.name)
            }
            db.update("knowledge_proposals", cv, "id = ?", arrayOf(id.toString()))
        }
    }

    override fun getProposalsByStatus(status: KnowledgeStatus): List<KnowledgeProposal> {
        synchronized(dbLock) {
            val db = dbHelper.readableDatabase
            val list = mutableListOf<KnowledgeProposal>()
            db.rawQuery(
                "SELECT id, category, question, proposed_answer, status, source, timestamp FROM knowledge_proposals WHERE status = ?",
                arrayOf(status.name)
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(
                        KnowledgeProposal(
                            id = cursor.getLong(0),
                            category = cursor.getString(1),
                            question = cursor.getString(2),
                            proposedAnswer = cursor.getString(3),
                            status = KnowledgeStatus.valueOf(cursor.getString(4)),
                            source = cursor.getString(5),
                            timestamp = cursor.getLong(6)
                        )
                    )
                }
            }
            return list
        }
    }

    override fun getErrorMemories(limit: Int): List<ErrorMemory> {
        synchronized(dbLock) {
            val db = dbHelper.readableDatabase
            val list = mutableListOf<ErrorMemory>()
            db.rawQuery(
                "SELECT id, question, incorrect_answer, correct_answer, reason, timestamp FROM error_memories ORDER BY id DESC LIMIT CAST(? AS INTEGER)",
                arrayOf(limit.toString())
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(
                        ErrorMemory(
                            id = cursor.getLong(0),
                            question = cursor.getString(1),
                            incorrectAnswer = cursor.getString(2),
                            correctAnswer = cursor.getString(3),
                            reason = cursor.getString(4),
                            timestamp = cursor.getLong(5)
                        )
                    )
                }
            }
            return list
        }
    }

    override fun close() {
        synchronized(dbLock) {
            dbHelper.close()
        }
    }
}

class CollectiveMemoryManager internal constructor(
    private val store: CollectiveMemoryStore,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : VerifiedKnowledgeProvider {
    constructor(context: Context) : this(SqliteCollectiveMemoryStore(context))

    fun proposeCorrection(category: String, question: String, proposedAnswer: String, source: String = "User Feedback"): Long {
        return store.insertProposal(category, question, proposedAnswer, source, clock())
    }

    fun recordError(question: String, incorrectAnswer: String, correctAnswer: String, reason: String): Long {
        return store.insertError(question, incorrectAnswer, correctAnswer, reason, clock())
    }

    fun verifyProposal(id: Long) {
        store.updateProposalStatus(id, KnowledgeStatus.VERIFIED)
    }

    fun rejectProposal(id: Long) {
        store.updateProposalStatus(id, KnowledgeStatus.REJECTED)
    }

    fun getPendingProposals(): List<KnowledgeProposal> {
        return store.getProposalsByStatus(KnowledgeStatus.PENDING)
            .filter { it.status == KnowledgeStatus.PENDING }
    }

    override fun getVerifiedKnowledge(): List<KnowledgeProposal> {
        return store.getProposalsByStatus(KnowledgeStatus.VERIFIED)
            .filter { it.status == KnowledgeStatus.VERIFIED }
    }

    fun getErrorMemories(): List<ErrorMemory> {
        return store.getErrorMemories(limit = 20)
    }

    fun close() {
        store.close()
    }
}
