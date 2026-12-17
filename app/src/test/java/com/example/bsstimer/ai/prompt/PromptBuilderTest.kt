package com.example.bsstimer.ai.prompt

import com.example.bsstimer.ai.intent.IntentClassifier
import com.example.bsstimer.ai.intent.UserIntent
import com.example.bsstimer.ai.memory.ChatMessage
import com.example.bsstimer.ai.memory.PlayerProfile
import com.example.bsstimer.ai.rag.RetrievedPassage
import com.example.bsstimer.ai.reasoning.ReasoningEngine
import com.example.bsstimer.ai.reasoning.ToolAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptBuilderTest {
    @Test
    fun promptContainsOriginalQuestionAndAvailableContext() {
        val question = "How can I get the Planter of Plenty?"
        val passage = RetrievedPassage(
            id = 1,
            documentId = "guide-1",
            documentTitle = "Progression Guide",
            pageNumber = 12,
            text = "The Planter of Plenty is a late-game planter.",
            relevanceScore = 4.0
        )
        val history = listOf(
            ChatMessage(
                conversationId = "test",
                sender = "You",
                text = "I have 45 bees."
            )
        )

        val prompt = PromptBuilder.buildPromptWithContext(
            userQuery = question,
            playerProfile = PlayerProfile(beeCount = 45, hiveColor = "Blue"),
            retrievedPassages = listOf(passage),
            recentMessages = history
        )

        assertTrue(prompt.contains("=== USER QUERY ===\n$question"))
        assertTrue(prompt.contains("Bees: 45 | Hive Color: Blue"))
        assertTrue(prompt.contains(passage.text))
        assertTrue(prompt.contains("<|im_start|>user\nI have 45 bees."))
    }

    @Test
    fun promptIncludesVerifiedToolDataAndAdminVerifiedTag() {
        val verifiedPassage = RetrievedPassage(
            id = -1,
            documentId = "verified_Gear",
            documentTitle = "Admin Verified (Gear)",
            pageNumber = 1,
            text = "Always prioritize Petal Belt first.",
            relevanceScore = 10.0,
            isVerifiedCollective = true
        )
        val toolFacts = listOf("Craft Recipe [Belts] Petal Belt: Honey: 15B, Spirit Petal: 1")

        val prompt = PromptBuilder.buildPromptWithContext(
            userQuery = "Quelle recette pour Petal Belt ?",
            playerProfile = PlayerProfile(),
            retrievedPassages = listOf(verifiedPassage),
            recentMessages = emptyList(),
            toolFacts = toolFacts
        )

        assertTrue(prompt.contains("=== VERIFIED APP TOOL DATA ==="))
        assertTrue(prompt.contains("Craft Recipe [Belts] Petal Belt: Honey: 15B, Spirit Petal: 1"))
        assertTrue(prompt.contains("[ADMIN VERIFIED]"))
    }

    @Test
    fun intentClassifierAndReasoningEngineRouteBondAndAccentedFrenchQueries() {
        val bondIntent = IntentClassifier.classifyIntent("Combien de miel coûte le bond niveau 15 ?")
        assertEquals(UserIntent.BOND_CALCULATION, bondIntent)
        assertEquals(ToolAction.BOND_CALCULATOR, ReasoningEngine.recommendedActionFor(bondIntent))

        val waxIntent = IntentClassifier.classifyIntent("Quelle cire caustique utiliser sur mon beequip ?")
        assertEquals(UserIntent.WAXING_QUESTION, waxIntent)
        assertEquals(ToolAction.WAXING_TOOL, ReasoningEngine.recommendedActionFor(waxIntent))
    }
}
