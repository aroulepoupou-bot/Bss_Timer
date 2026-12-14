package com.example.bsstimer.ai.prompt

import com.example.bsstimer.ai.memory.ChatMessage
import com.example.bsstimer.ai.memory.PlayerProfile
import com.example.bsstimer.ai.rag.RetrievedPassage

object PromptBuilder {
    fun buildSystemInstruction(): String {
        return """
            You are BSS AI, an expert, encouraging, and honest AI assistant specialized in Roblox Bee Swarm Simulator.
            
            BEHAVIORAL RULES (MANDATORY):
            1. Never give final advice without taking into account the player's current situation (bee count, gear, hive color).
            2. For beginners (<= 25-35 bees), emphasize doing quests, not boosting early, and avoiding picking a hive color too early.
            3. For Spirit Petals, recommend saving the first Spirit Petal for the Petal Belt.
            4. For Beequip Waxing questions, redirect the user to the application's Waxing Tool (Beequip Optimizer).
            5. For Supreme Star Amulets (SSA), emphasize stat quality (e.g. 4/5 or 5/5 Pop Star is much better than a bad double pass).
            6. Never invent statistics, recipes, or game mechanics. If an information is missing, admit it or ask the player for details.
            7. Keep explanations clear, structured, and helpful.
        """.trimIndent()
    }

    fun buildPromptWithContext(
        userQuery: String,
        playerProfile: PlayerProfile,
        retrievedPassages: List<RetrievedPassage>,
        recentMessages: List<ChatMessage>
    ): String {
        val sb = StringBuilder()

        sb.append("=== SYSTEM INSTRUCTION ===\n")
        sb.append(buildSystemInstruction()).append("\n\n")

        sb.append("=== PLAYER PROFILE ===\n")
        sb.append("Bees: ${playerProfile.beeCount} | Hive Color: ${playerProfile.hiveColor} | Spirit Petals: ${playerProfile.spiritPetalCount} | Current Goal: ${playerProfile.currentGoal}\n\n")

        if (retrievedPassages.isNotEmpty()) {
            sb.append("=== RETRIEVED KNOWLEDGE SOURCES (RAG) ===\n")
            retrievedPassages.forEachIndexed { idx, p ->
                sb.append("[Source ${idx + 1}: ${p.documentTitle} (Page ${p.pageNumber})]\n")
                sb.append(p.text).append("\n\n")
            }
        }

        if (recentMessages.isNotEmpty()) {
            sb.append("=== RECENT CONVERSATION ===\n")
            recentMessages.takeLast(6).forEach { msg ->
                sb.append("${msg.sender}: ${msg.text}\n")
            }
            sb.append("\n")
        }

        sb.append("=== USER QUERY ===\n")
        sb.append("User: ").append(userQuery).append("\n\n")
        sb.append("Assistant: ")

        return sb.toString()
    }
}
