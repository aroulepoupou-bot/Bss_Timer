package com.example.bsstimer.ai.rag

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.FileOutputStream

data class RetrievedPassage(
    val id: Int,
    val documentId: String,
    val documentTitle: String,
    val pageNumber: Int,
    val text: String,
    val relevanceScore: Double
)

class KnowledgeRetriever(private val context: Context) {
    private val stopWords = setOf(
        "le", "la", "les", "un", "une", "des", "et", "ou", "mais", "donc", "ni",
        "car", "que", "qui", "quoi", "dont", "où", "est", "sont", "pour", "dans", "sur",
        "avec", "par", "pas", "plus", "comment", "pourquoi", "quel", "quelle", "quels",
        "quelles", "suis", "es", "sommes", "êtes", "faire", "veux", "peux", "the", "a",
        "an", "and", "or", "but", "in", "on", "at", "to", "for", "with", "is", "are"
    )

    private fun extractKeywords(text: String): List<String> {
        return text.lowercase()
            .replace(Regex("[^a-zà-ÿ0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length > 2 && !stopWords.contains(it) }
            .distinct()
    }

    private fun getDatabase(): SQLiteDatabase? {
        val dbFile = File(context.getDatabasePath("bss_knowledge.db").path)
        if (!dbFile.exists()) {
            dbFile.parentFile?.mkdirs()
            try {
                context.assets.open("bss_knowledge_base.sqlite").use { input ->
                    FileOutputStream(dbFile).use { output ->
                        input.copyTo(output)
                    }
                }
            } catch (_: Exception) {
                return null
            }
        }
        return try {
            SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
        } catch (e: Exception) {
            null
        }
    }

    fun retrieveRelevantPassages(userQuery: String, maxPassages: Int = 3): List<RetrievedPassage> {
        val keywords = extractKeywords(userQuery)
        if (keywords.isEmpty()) return emptyList()

        val db = getDatabase() ?: return emptyList()
        val passageList = mutableListOf<RetrievedPassage>()

        try {
            val clauses = keywords.joinToString(" OR ") { "p.text LIKE ?" }
            val args = keywords.map { "%$it%" }.toTypedArray()

            val query = """
                SELECT p.id, p.document_id, COALESCE(d.title, p.document_id) as doc_title, p.page_number, p.text
                FROM paragraphs p
                LEFT JOIN documents d ON p.document_id = d.id
                WHERE $clauses
            """.trimIndent()

            val cursor = db.rawQuery(query, args)
            val candidates = mutableListOf<Triple<Int, String, Pair<Int, String>>>() // id, docId, (page, text), docTitle
            val docTitleMap = mutableMapOf<String, String>()

            while (cursor.moveToNext()) {
                val id = cursor.getInt(0)
                val docId = cursor.getString(1)
                val docTitle = cursor.getString(2)
                val pageNum = cursor.getInt(3)
                val text = cursor.getString(4)

                docTitleMap[docId] = docTitle
                candidates.add(Triple(id, docId, Pair(pageNum, text)))
            }
            cursor.close()

            // BM25 / TF-IDF scoring over extracted candidates
            val cleanUserQuery = userQuery.lowercase().trim()
            val scored = candidates.map { (id, docId, pageAndText) ->
                val (pageNum, text) = pageAndText
                val textLower = text.lowercase()
                var score = 0.0

                if (textLower.contains(cleanUserQuery)) {
                    score += 20.0
                }

                keywords.forEach { kw ->
                    val count = textLower.split(kw).size - 1
                    if (count > 0) {
                        score += (count * 1.5) + (if (textLower.contains(" $kw ")) 2.0 else 0.0)
                    }
                }

                RetrievedPassage(
                    id = id,
                    documentId = docId,
                    documentTitle = docTitleMap[docId] ?: docId,
                    pageNumber = pageNum,
                    text = text.trim(),
                    relevanceScore = score
                )
            }.filter { it.relevanceScore > 0.0 }
                .sortedByDescending { it.relevanceScore }
                .take(maxPassages)

            passageList.addAll(scored)
        } catch (e: Exception) {
            // Log or fallback
        } finally {
            try { db.close() } catch (_: Exception) {}
        }

        return passageList
    }
}
