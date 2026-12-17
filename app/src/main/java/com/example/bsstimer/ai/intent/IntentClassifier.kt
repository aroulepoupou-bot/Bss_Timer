package com.example.bsstimer.ai.intent

import com.example.bsstimer.ai.rag.MultilingualSearchHelper

enum class UserIntent {
    GET_ITEM_CRAFT,      // How to get/craft an item
    USE_ITEM_REWARDS,    // What rewards an item gives / how to use it
    EVALUATE_ITEM_LEVEL, // Is an item worth it for player level/stage
    COMPARE_STRATEGIES,  // Compare two items, hives, or strategies
    WAXING_QUESTION,     // Waxing, caustic, hard wax, beequips
    BOND_CALCULATION,    // Bee leveling, bond cost, treat cost
    PROGRESSION_ADVICE,  // Beginner, 25 bees, hive color choice
    SPIRIT_PETAL_ADVICE, // Spirit petal / Petal belt vs wand
    SSA_ADVICE,          // Supreme Star Amulet stats quality
    GENERAL_QA           // General BSS question
}

object IntentClassifier {
    private val comparisonPattern = Regex("\\b(?:vs|versus|compare|compar(?:e|er|aison)|difference|différence)\\b")
    private val wordOuRegex = Regex("\\bou\\b")

    private fun hasAny(text: String, vararg terms: String): Boolean = terms.any(text::contains)

    fun classifyIntent(query: String): UserIntent {
        val q = MultilingualSearchHelper.normalize(query)

        val comparison = comparisonPattern.containsMatchIn(q) || wordOuRegex.containsMatchIn(q)
        return when {
            comparison && hasAny(q, "ssa", "supreme star", "pop star", "spirit petal", "petal belt", "petal wand", "mask", "wand", "belt", "wax", "beequip", "ruche", "hive", "abeille", "bee") -> UserIntent.COMPARE_STRATEGIES
            hasAny(q, "ssa", "supreme star", "pop star", "star shower", "guiding star", "gummy star", "scorching star", "star saw") -> {
                UserIntent.SSA_ADVICE
            }
            hasAny(q, "spirit petal", "petal belt", "petal wand", "petale spirituel", "ceinture petale", "baguette petale") -> {
                UserIntent.SPIRIT_PETAL_ADVICE
            }
            hasAny(q, "wax", "beequip", "cire", "cera", "caustic", "caustique", "turpentine", "terebenthine", "hard wax", "soft wax", "smooth wax") -> {
                UserIntent.WAXING_QUESTION
            }
            q.contains("bond") || q.contains("treat") || q.contains("friandise") || (q.contains("level") || q.contains("niveau") || q.contains("nivel")) && (q.contains("bee") || q.contains("abeille") || q.contains("abeja") || q.contains("honey") || q.contains("miel") || q.contains("cost") || q.contains("cout")) -> {
                UserIntent.BOND_CALCULATION
            }
            hasAny(q, "comment obtenir", "comment fabriquer", "how to get", "how do i get", "como consigo", "craft", "recette", "receta", "materiaux pour", "materials for") -> {
                UserIntent.GET_ITEM_CRAFT
            }
            q.contains("donne") || q.contains("recompense") || q.contains("reward") || q.contains("que donne") || q.contains("what items") -> {
                UserIntent.USE_ITEM_REWARDS
            }
            q.contains("interessant") || q.contains("rentable") || q.contains("worth") || q.contains("est ce que") || q.contains("dois je prendre") -> {
                UserIntent.EVALUATE_ITEM_LEVEL
            }
            comparison -> {
                UserIntent.COMPARE_STRATEGIES
            }
            q.contains("25") || q.contains("debutant") || q.contains("commencer") || q.contains("couleur") || q.contains("hive color") || q.contains("mixed hive") || q.contains("ruche mixte") || q.contains("colmena mixta") -> {
                UserIntent.PROGRESSION_ADVICE
            }
            else -> UserIntent.GENERAL_QA
        }
    }
}
