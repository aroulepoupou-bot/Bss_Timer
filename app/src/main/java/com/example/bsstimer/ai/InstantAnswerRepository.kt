package com.example.bsstimer.ai

import com.example.bsstimer.ai.rag.MultilingualSearchHelper
import com.example.bsstimer.ai.rag.BundledKnowledgeRepository
import com.example.bsstimer.ai.rag.RetrievedPassage

/** Small, source-controlled replies for repeated messages that do not need retrieval or the LLM. */
object InstantAnswerRepository {
    private val greetings = setOf(
        "hi", "hi there", "hello", "hello there", "hey", "hey there", "yo",
        "salut", "bonjour", "coucou", "bonsoir"
    )
    private val identityQuestions = setOf(
        "who are you", "what are you", "tu es qui", "qui es tu", "c est quoi bss ai", "que peux tu faire"
    )
    private val earlyRedAdviceQuestions = setOf(
        "est ce que aller early red c est bien",
        "est ce que c est bien d aller early red",
        "is early red good",
        "is it good to go early red",
        "should i go early red",
        "should i switch to red early",
        "should i switch to an early red hive"
    )

    fun answerFor(query: String): String? {
        val normalized = MultilingualSearchHelper.normalize(query)
        return when {
            normalized in earlyRedAdviceQuestions -> if (normalized.startsWith("est ")) {
                BundledKnowledgeRepository.EARLY_RED_ANSWER_FR
            } else {
                BundledKnowledgeRepository.EARLY_RED_ANSWER_EN
            }
            normalized in greetings -> greetingReply(normalized)
            normalized in identityQuestions -> identityReply(normalized)
            else -> null
        }
    }

    fun sourcePassageFor(query: String): RetrievedPassage? {
        if (MultilingualSearchHelper.normalize(query) !in earlyRedAdviceQuestions) return null
        val record = BundledKnowledgeRepository.records.first()
        return RetrievedPassage(
            id = record.id,
            documentId = record.documentId,
            documentTitle = record.documentTitle,
            pageNumber = record.pageNumber,
            text = record.text,
            relevanceScore = 100.0
        )
    }

    private fun greetingReply(query: String): String = if (query in setOf("salut", "bonjour", "coucou", "bonsoir")) {
        "Salut ! Je suis BSS AI, spécialisée dans les questions sur Bee Swarm Simulator et les outils de l’application. Que veux-tu savoir ?"
    } else {
        "Hi! I'm BSS AI, specialized in Bee Swarm Simulator and this app's tools. What would you like to know?"
    }

    private fun identityReply(query: String): String = if (query.startsWith("tu ") || query.startsWith("qui ") || query.startsWith("c est") || query.startsWith("que ")) {
        "Je suis BSS AI. Je peux aider avec Bee Swarm Simulator, ses quêtes, abeilles, équipements et les outils de cette application."
    } else {
        "I'm BSS AI. I can help with Bee Swarm Simulator quests, bees, gear, progression, and this app's tools."
    }
}
