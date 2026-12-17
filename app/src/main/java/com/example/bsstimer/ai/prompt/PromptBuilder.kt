package com.example.bsstimer.ai.prompt

import com.example.bsstimer.ai.memory.ChatMessage
import com.example.bsstimer.ai.memory.PlayerProfile
import com.example.bsstimer.ai.rag.RetrievedPassage

object PromptBuilder {
    fun buildSystemInstruction(): String {
        return """
            You are BSS Assistant, a concise and honest helper for Roblox Bee Swarm Simulator and the tools in this app.
            Answer questions about BSS: gameplay, bees, quests, gear, items, progression, strategies, and app tools.
            If the question is clearly unrelated to Bee Swarm Simulator or this app, politely say in the user's language that you only answer BSS and app-tool questions, then invite a relevant question. Do not answer the unrelated question.
            If it might be about BSS but is unclear, ask one short clarifying question instead of refusing.
            Reply in the user's language. Understand paraphrases and typos; do not require exact wording from the source documents.
            Base Bee Swarm answers primarily on the retrieved knowledge passages and verified app-tool facts. Combine relevant evidence into a direct answer in your own words; do not merely copy a whole passage. Use the player profile only when relevant.
            Never invent game mechanics, stats, recipes, sources, or real-time checks. If the knowledge passages and tool facts do not contain the answer, say that the available BSS knowledge does not cover it and ask for a useful detail.
            Give a direct, useful answer and stop when it is complete.
        """.trimIndent()
    }

    fun buildPromptWithContext(
        userQuery: String,
        playerProfile: PlayerProfile,
        retrievedPassages: List<RetrievedPassage>,
        recentMessages: List<ChatMessage>,
        toolFacts: List<String> = emptyList()
    ): String {
        val sb = StringBuilder()

        // Qwen Instruct requires its chat markers; plain "Assistant:" prompts often continue
        // indefinitely instead of treating the query as a turn and emitting an end token.
        sb.append("<|im_start|>system\n")
        sb.append(buildSystemInstruction()).append("\n<|im_end|>\n")

        recentMessages.takeLast(4).forEach { msg ->
            val role = if (msg.sender.equals("Assistant", ignoreCase = true)) "assistant" else "user"
            sb.append("<|im_start|>").append(role).append("\n")
            sb.append(msg.text.takeLast(600)).append("\n<|im_end|>\n")
        }

        sb.append("<|im_start|>user\n")
        sb.append("=== PLAYER PROFILE ===\n")
        sb.append("Bees: ${playerProfile.beeCount} | Hive Color: ${playerProfile.hiveColor} | Spirit Petals: ${playerProfile.spiritPetalCount} | Current Goal: ${playerProfile.currentGoal}\n\n")

        if (toolFacts.isNotEmpty()) {
            sb.append("=== VERIFIED APP TOOL DATA ===\n")
            toolFacts.forEach { fact ->
                sb.append("- ").append(fact).append("\n")
            }
            sb.append("\n")
        }

        if (retrievedPassages.isNotEmpty()) {
            sb.append("=== RETRIEVED KNOWLEDGE SOURCES (RAG) ===\n")
            retrievedPassages.forEachIndexed { idx, p ->
                val tag = if (p.isVerifiedCollective) " [ADMIN VERIFIED]" else ""
                val pageLabel = p.pageNumber.takeIf { it > 0 }?.let { " (Page $it)" }.orEmpty()
                sb.append("[Source ${idx + 1}: ${p.documentTitle}$pageLabel$tag]\n")
                sb.append(p.text.take(600)).append("\n\n")
            }
        }

        if (recentMessages.isNotEmpty()) {
            sb.append("=== RECENT CONVERSATION ===\n")
        }

        sb.append("=== USER QUERY ===\n").append(userQuery).append("\n")
        sb.append("Answer briefly and stop after answering. If sources do not contain the answer, say so.\n")
        sb.append("<|im_end|>\n<|im_start|>assistant\n")

        return sb.toString()
    }
}
