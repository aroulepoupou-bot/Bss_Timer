package com.example.bsstimer.ai

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.FileOutputStream

object BssAiEngine {
    private val stopWords = setOf(
        "le", "la", "les", "un", "une", "des", "et", "ou", "mais", "donc", "or", "ni",
        "car", "que", "qui", "quoi", "dont", "où", "est", "sont", "pour", "dans", "sur",
        "avec", "par", "pas", "plus", "comment", "pourquoi", "quel", "quelle", "quels",
        "quelles", "suis", "es", "sommes", "êtes", "faire", "veux", "peux"
    )

    fun extractKeywords(text: String): List<String> {
        return text.lowercase()
            .replace(Regex("[^a-zà-ÿ0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length > 2 && !stopWords.contains(it) }
            .distinct()
    }

    private fun getDatabase(context: Context): SQLiteDatabase? {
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
        } catch (_: Exception) {
            null
        }
    }

    fun generateResponse(userQuery: String, context: Context? = null): String {
        val q = userQuery.lowercase()

        // 1. Check learned memory via exact match and smart keyword overlap if context is provided
        if (context != null) {
            val prefs = context.getSharedPreferences("bss_ai_learned", Context.MODE_PRIVATE)
            val exact = prefs.getString(q.trim(), null)
            if (exact != null) return exact

            val queryKeywords = extractKeywords(userQuery)
            if (queryKeywords.isNotEmpty()) {
                val allEntries = prefs.all
                for ((savedKey, savedAnswer) in allEntries) {
                    if (savedAnswer is String) {
                        val savedKeywords = extractKeywords(savedKey)
                        val overlap = queryKeywords.intersect(savedKeywords.toSet())
                        if (overlap.isNotEmpty() && overlap.size >= maxOf(1, (savedKeywords.size * 0.4).toInt())) {
                            return savedAnswer
                        }
                    }
                }
            }
        }

        // 2. Handle greetings and core behavioral rules from Word document
        when {
            q.contains("salut") || q.contains("bonjour") || q.contains("coucou") || q.contains("hey") || q.contains("ça va") || q.contains("ca va") || q.contains("hi") || q.contains("hello") -> {
                return "Bonjour ! Je suis ton assistant BSS AI. Pour que je puisse te conseiller au mieux, quel est ton nombre d'abeilles et ton équipement actuel ?"
            }
            q.contains("wax") || q.contains("beequip") || q.contains("cire") || q.contains("caustic") || q.contains("hard wax") || q.contains("optimizer") || q.contains("turpentine") -> {
                return "Pour toutes tes questions de cirement et d'optimisation de beequips, je te redirige vers le Waxing Tool (Beequip Optimizer) de l'application !"
            }
        }

        // 3. Database-driven RAG search over bss_knowledge_base.sqlite paragraphs
        if (context != null) {
            val db = getDatabase(context)
            if (db != null) {
                try {
                    val keywords = extractKeywords(userQuery)
                    if (keywords.isNotEmpty()) {
                        val clauses = keywords.joinToString(" OR ") { "text LIKE ?" }
                        val args = keywords.map { "%$it%" }.toTypedArray()
                        val cursor = db.rawQuery("SELECT text FROM paragraphs WHERE $clauses LIMIT 3", args)
                        val results = mutableListOf<String>()
                        while (cursor.moveToNext()) {
                            val content = cursor.getString(0)
                            if (!content.isNullOrBlank()) {
                                results.add(content.trim())
                            }
                        }
                        cursor.close()
                        db.close()

                        if (results.isNotEmpty()) {
                            return "D'après notre base de connaissances BSS :\n\n" + results.joinToString("\n\n---\n\n") {
                                if (it.length > 400) it.substring(0, 400) + "..." else it
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Fall through to general guidance
                }
            }
        }

        // 4. Default expert guidance (asking clarifying questions per Bss ia data.docx)
        return "Je n'ai pas assez d'informations précises sur ta situation actuelle pour te conseiller. Pourrais-tu me donner plus de détails sur ton niveau, tes abeilles ou ton équipement ?"
    }
}
