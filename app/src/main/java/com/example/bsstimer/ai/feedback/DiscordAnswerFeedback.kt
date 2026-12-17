package com.example.bsstimer.ai.feedback

import com.example.bsstimer.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class AnswerFeedback(
    val question: String,
    val answer: String,
    val source: String?
)

data class KnowledgeSuggestionFeedback(
    val question: String,
    val currentAnswer: String,
    val requestedChange: String,
    val keywords: String,
    val extraContext: String,
    val proposedAnswer: String,
    val source: String?
)

object DiscordAnswerFeedback {
    suspend fun send(feedback: AnswerFeedback) = sendMessage(buildString {
        appendLine("**BSS Assistant - answer marked helpful**")
        appendLine("**Question:** ${feedback.question}")
        appendLine("**Answer:** ${feedback.answer}")
        feedback.source?.let { appendLine("**Source:** $it") }
    })

    suspend fun sendSuggestion(feedback: KnowledgeSuggestionFeedback) = sendMessage(buildString {
        appendLine("**BSS Assistant - answer correction suggestion**")
        appendLine("**Question:** ${feedback.question}")
        appendLine("**Current answer:** ${feedback.currentAnswer}")
        appendLine("**Requested change:** ${feedback.requestedChange}")
        appendLine("**Keywords:** ${feedback.keywords}")
        appendLine("**Additional context:** ${feedback.extraContext}")
        appendLine("**Suggested structured answer:** ${feedback.proposedAnswer}")
        feedback.source?.let { appendLine("**Source:** $it") }
    })

    suspend fun sendExpectedAnswer(
        question: String,
        expectedAnswer: String,
        keywords: String,
        playerContext: String,
        source: String?
    ) = sendMessage(buildString {
        appendLine("**BSS Assistant - answer requested after five rejections**")
        appendLine("**Question:** $question")
        appendLine("**Expected answer:** $expectedAnswer")
        appendLine("**Keywords / facts:** $keywords")
        appendLine("**Player or game context:** $playerContext")
        source?.let { appendLine("**Last source shown:** $it") }
    })

    private suspend fun sendMessage(content: String) = withContext(Dispatchers.IO) {
        val endpoint = BuildConfig.BSS_FEEDBACK_WEBHOOK
        require(endpoint.isNotBlank()) { "Feedback webhook is not configured in local.properties." }

        val url = URL(endpoint)
        require(url.protocol == "https" && url.host == "discord.com" && url.path.startsWith("/api/webhooks/")) {
            "The configured feedback endpoint is not a Discord HTTPS webhook."
        }

        val payload = JSONObject()
            .put("content", content.trim().take(1850))
            // User text is untrusted; never let a question trigger @everyone or role pings.
            .put("allowed_mentions", JSONObject().put("parse", JSONArray()))
            .toString()

        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8_000
            readTimeout = 8_000
            doOutput = true
            useCaches = false
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("User-Agent", "BSS-Assistant-Feedback")
        }
        try {
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            if (status !in 200..299) {
                val detail = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IllegalStateException("Discord rejected the feedback (HTTP $status${if (detail.isBlank()) "" else ": $detail"}).")
            }
        } finally {
            connection.disconnect()
        }
    }
}
