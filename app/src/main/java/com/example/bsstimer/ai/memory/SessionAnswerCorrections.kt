package com.example.bsstimer.ai.memory

import com.example.bsstimer.ai.rag.MultilingualSearchHelper
import java.util.concurrent.ConcurrentHashMap

/** Corrections supplied explicitly by the player, kept only while this assistant instance lives. */
class SessionAnswerCorrections {
    private val answersByQuestion = ConcurrentHashMap<String, String>()

    fun remember(question: String, expectedAnswer: String) {
        val key = MultilingualSearchHelper.normalize(question)
        if (key.isNotBlank() && expectedAnswer.isNotBlank()) {
            answersByQuestion[key] = expectedAnswer.trim()
        }
    }

    fun find(question: String): String? {
        val key = MultilingualSearchHelper.normalize(question)
        return key.takeIf(String::isNotBlank)?.let(answersByQuestion::get)
    }
}
