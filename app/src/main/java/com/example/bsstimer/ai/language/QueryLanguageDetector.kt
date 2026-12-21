package com.example.bsstimer.ai.language

import com.example.bsstimer.ai.rag.MultilingualSearchHelper

/**
 * Detects which of the supported languages the user wrote in.
 * Ambiguous or token-free queries fall back to the language chosen in Settings.
 */
object QueryLanguageDetector {
    val supported = setOf("en", "fr", "es", "de", "zh", "pt")

    private val markers: Map<String, List<String>> = mapOf(
        "fr" to listOf(
            "abeille", "abeilles", "ruche", "cire", "comment", "pourquoi", "quel", "quelle",
            "quels", "quelles", "quete", "quetes", "bonjour", "salut", "planteur", "friandise",
            "gelee", "masque", "ceinture", "baguette", "obtenir", "recette", "niveau", "amitie",
            "debutant", "miell", "collee", "colle", "est ce", "je veux", "mon ", "ma "
        ),
        "es" to listOf(
            "abeja", "abejas", "colmena", "cera", "mision", "misiones", "jalea", "maceta",
            "hola", "conseguir", "cual", "receta", "vinculo", "principiante", "mascara",
            "varita", "cinturon", "como consigo", "que es", "para que"
        ),
        "de" to listOf(
            "biene", "bienen", "bienenstock", "wachs", "honig", "warum", "wie", "pflanzer",
            "anfaenger", "bindung", "maske", "gurtel", "kleber", "rezept", "bekommen",
            "leckerli", "ausrustung", "geistblute", "kaustisch", "atzend"
        ),
        "pt" to listOf(
            "abelha", "abelhas", "colmeia", "geleia", "plantador", "voce", "nao", "missao",
            "missoes", "vinculo", "iniciante", "mascara", "varinha", "cinto", "receita",
            "como faco", "como fazer", "ola", "oi", "petisco", "equipamento"
        ),
        "en" to listOf(
            "bee", "bees", "hive", "wax", "honey", "how", "what", "why", "quest", "quests",
            "planter", "bond", "mask", "should", "craft", "recipe", "beginner", "treat",
            "the ", "gear", "beequip"
        )
    )

    fun detect(query: String, fallback: String = "en"): String {
        val safeFallback = fallback.takeIf { it in supported } ?: "en"
        if (query.any { isHan(it) }) return "zh"
        val normalized = MultilingualSearchHelper.normalize(query)
        if (normalized.isBlank()) return safeFallback

        val scores = linkedMapOf("fr" to 0, "es" to 0, "de" to 0, "pt" to 0, "en" to 0)
        for ((lang, words) in markers) {
            for (word in words) {
                if (containsTerm(normalized, word)) scores[lang] = scores.getValue(lang) + 2
            }
        }
        val best = scores.maxBy { it.value }
        if (best.value == 0) return safeFallback
        val tied = scores.filter { it.value == best.value }.keys
        if (tied.size > 1) {
            if (safeFallback in tied) return safeFallback
            return tied.first()
        }
        return best.key
    }

    fun languageName(code: String): String = when (code) {
        "fr" -> "French"
        "es" -> "Spanish"
        "de" -> "German"
        "zh" -> "Chinese"
        "pt" -> "Portuguese"
        else -> "English"
    }

    private fun containsTerm(normalized: String, term: String): Boolean {
        if (term.endsWith(" ")) return normalized.contains(term)
        return Regex("\\b${Regex.escape(term)}\\b").containsMatchIn(normalized)
    }

    private fun isHan(c: Char): Boolean {
        val cp = c.code
        return cp in 0x3400..0x4DBF || cp in 0x4E00..0x9FFF
    }
}
