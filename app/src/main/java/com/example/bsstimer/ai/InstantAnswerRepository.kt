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

    private val greetingsEs = setOf("hola", "buenas", "que tal", "saludos")
    private val greetingsDe = setOf("hallo", "guten tag", "moin")
    private val greetingsZh = setOf("你好", "您好", "嗨", "喂")
    private val greetingsPt = setOf("olá", "ola", "oi", "tudo bem")

    private fun greetingReply(query: String): String = when {
        query in setOf("salut", "bonjour", "coucou", "bonsoir") ->
            "Salut ! Je suis BSS AI, spécialisée dans les questions sur Bee Swarm Simulator et les outils de l’application. Que veux-tu savoir ?"
        query in greetingsEs ->
            "¡Hola! Soy BSS AI, especializada en Bee Swarm Simulator y las herramientas de esta aplicación. ¿Qué te gustaría saber?"
        query in greetingsDe ->
            "Hallo! Ich bin BSS AI, spezialisiert auf Bee Swarm Simulator und die Tools dieser App. Was möchtest du wissen?"
        query in greetingsZh ->
            "你好！我是 BSS AI 助手，专门回答有关 Bee Swarm Simulator 和此应用工具的问题。你想知道什么？"
        query in greetingsPt ->
            "Olá! Sou a BSS AI, especializada no Bee Swarm Simulator e nas ferramentas deste aplicativo. O que gostaria de saber?"
        else ->
            "Hi! I'm BSS AI, specialized in Bee Swarm Simulator and this app's tools. What would you like to know?"
    }

    private fun identityReply(query: String): String = when {
        query.startsWith("tu ") || query.startsWith("qui ") || query.startsWith("c est") || query.startsWith("que ") ->
            "Je suis BSS AI. Je peux aider avec Bee Swarm Simulator, ses quêtes, abeilles, équipements et les outils de cette application."
        query.contains("hola") || query.contains("quien") ->
            "Soy BSS AI. Puedo ayudarte con las misiones, abejas, equipo y herramientas del Bee Swarm Simulator."
        query.contains("hallo") || query.contains("wer") ->
            "Ich bin BSS AI. Ich kann dir bei Bee Swarm Simulator Quests, Bienen, Ausrüstung und App-Tools helfen."
        query.contains("你好") || query.contains("是谁") ->
            "我是 BSS AI。我可以解答有关 Bee Swarm Simulator 任务、蜜蜂、装备和应用工具的问题。"
        query.contains("olá") || query.contains("quem") ->
            "Sou a BSS AI. Posso ajudar com missões, abelhas, equipamentos e ferramentas do Bee Swarm Simulator."
        else ->
            "I'm BSS AI. I can help with Bee Swarm Simulator quests, bees, gear, progression, and this app's tools."
    }
}
