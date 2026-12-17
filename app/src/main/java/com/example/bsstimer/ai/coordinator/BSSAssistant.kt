package com.example.bsstimer.ai.coordinator

import android.content.Context
import com.example.bsstimer.ai.InstantAnswerRepository
import com.example.bsstimer.ai.intent.IntentClassifier
import com.example.bsstimer.ai.intent.UserIntent
import com.example.bsstimer.ai.llm.EngineStatus
import com.example.bsstimer.ai.llm.LlmEngine
import com.example.bsstimer.ai.llm.LlamaCppEngineImpl
import com.example.bsstimer.ai.memory.ChatMessage
import com.example.bsstimer.ai.memory.CollectiveMemoryManager
import com.example.bsstimer.ai.memory.ConversationManager
import com.example.bsstimer.ai.memory.PlayerProfileManager
import com.example.bsstimer.ai.memory.SessionAnswerCorrections
import com.example.bsstimer.ai.prompt.PromptBuilder
import com.example.bsstimer.ai.rag.KnowledgeRetriever
import com.example.bsstimer.ai.rag.RetrievedPassage
import com.example.bsstimer.ai.reasoning.ReasoningEngine
import com.example.bsstimer.ai.reasoning.ToolAction
import com.example.bsstimer.ai.tools.BssToolContextProvider
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeoutOrNull

data class AssistantResponseChunk(
    val tokenChunk: String,
    val isComplete: Boolean = false,
    val fullResponseText: String = "",
    val sources: List<RetrievedPassage> = emptyList(),
    val intent: UserIntent = UserIntent.GENERAL_QA,
    val recommendedAction: ToolAction = ToolAction.NONE,
    val feedbackAllowed: Boolean = true,
    val processingPhase: AssistantProcessingPhase? = null
)

enum class AssistantProcessingPhase { SEARCHING_KNOWLEDGE, GENERATING_ANSWER }

class BSSAssistant(
    private val context: Context,
    val engine: LlmEngine = LlamaCppEngineImpl(context)
) {
    companion object {
        const val GENERATION_TIMEOUT_MS = 20_000L
    }

    val profileManager = PlayerProfileManager(context)
    val conversationManager = ConversationManager(context)
    private val sessionAnswerCorrections = SessionAnswerCorrections()
    val collectiveMemory = CollectiveMemoryManager(context)
    val retriever = KnowledgeRetriever(context, collectiveMemory)
    val toolContextProvider = BssToolContextProvider(context)
    val engineStatus: Flow<EngineStatus> = engine.status

    suspend fun initialize(modelPath: String? = null): Boolean {
        val modelFile = modelPath?.let(::File)
            ?: File(context.filesDir, "qwen2.5-0.5b-instruct-q4_k_m.gguf")
        return engine.loadModel(modelFile.absolutePath)
    }

    fun askAssistant(
        conversationId: String,
        userQuery: String
    ): Flow<AssistantResponseChunk> = flow {
        // 1. Save User Message
        val userMsg = ChatMessage(conversationId = conversationId, sender = "You", text = userQuery)
        conversationManager.saveMessage(userMsg)

        sessionAnswerCorrections.find(userQuery)?.let { reply ->
            conversationManager.saveMessage(
                ChatMessage(conversationId = conversationId, sender = "Assistant", text = reply)
            )
            emit(
                AssistantResponseChunk(
                    tokenChunk = "",
                    isComplete = true,
                    fullResponseText = reply,
                    intent = IntentClassifier.classifyIntent(userQuery),
                    feedbackAllowed = false
                )
            )
            return@flow
        }

        // Greetings and a few recurring identity questions are source-controlled replies;
        // answer them immediately without SQLite retrieval or model inference.
        InstantAnswerRepository.answerFor(userQuery)?.let { reply ->
            conversationManager.saveMessage(
                ChatMessage(conversationId = conversationId, sender = "Assistant", text = reply)
            )
            emit(
                AssistantResponseChunk(
                    tokenChunk = "",
                    isComplete = true,
                    fullResponseText = reply,
                    sources = listOfNotNull(InstantAnswerRepository.sourcePassageFor(userQuery)),
                    intent = IntentClassifier.classifyIntent(userQuery),
                    feedbackAllowed = false
                )
            )
            return@flow
        }

        // 2. Classify Intent & Disambiguate
        val intent = IntentClassifier.classifyIntent(userQuery)

        emit(
            AssistantResponseChunk(
                tokenChunk = "",
                intent = intent,
                processingPhase = AssistantProcessingPhase.SEARCHING_KNOWLEDGE
            )
        )

        // 3. Retrieve RAG Knowledge Passages (guide corpus + admin-VERIFIED collective knowledge)
        // A single short source keeps prefill responsive on entry-level phones.
        val passages = retriever.retrieveRelevantPassages(userQuery, maxPassages = 5)

        // 4. Extract deterministic facts from Kotlin app tools (Craft, Bond, Beequip/Wax, Timers)
        val toolFacts = toolContextProvider.extractRelevantToolFacts(userQuery)

        // 5. Load Profile and Conversation Context
        val profile = profileManager.getProfile()
        // The current user message was just persisted above. Keep only prior turns here because
        // PromptBuilder adds userQuery separately; otherwise the current question is duplicated.
        val history = conversationManager.getMessagesForConversation(conversationId, limit = 5)
            .dropLast(1)

        // Tool navigation remains deterministic; response content is generated by the LLM.
        val recommendedAction = ReasoningEngine.recommendedActionFor(intent)

        // 6. Send the original question together with its context and tool facts to the LLM.
        val prompt = PromptBuilder.buildPromptWithContext(
            userQuery = userQuery,
            playerProfile = profile,
            retrievedPassages = passages,
            recentMessages = history,
            toolFacts = toolFacts
        )
        var accumulated = ""

        emit(
            AssistantResponseChunk(
                tokenChunk = "",
                sources = passages,
                intent = intent,
                recommendedAction = recommendedAction,
                processingPhase = AssistantProcessingPhase.GENERATING_ANSWER
            )
        )

        val generationFinished = withTimeoutOrNull(GENERATION_TIMEOUT_MS) {
            engine.generateStream(prompt).collect { chunk ->
                accumulated += chunk
                emit(
                    AssistantResponseChunk(
                        tokenChunk = chunk,
                        isComplete = false,
                        sources = passages,
                        intent = intent,
                        recommendedAction = recommendedAction,
                        processingPhase = AssistantProcessingPhase.GENERATING_ANSWER
                    )
                )
            }
            true
        }

        if (generationFinished != true || accumulated.isBlank()) {
            engine.cancelGeneration()
            // On slower phones, answer from the retrieved evidence instead of leaving the user
            // waiting forever for local decoding. This is explicitly labeled as a knowledge-base result.
            accumulated = when {
                passages.isNotEmpty() -> {
                    val p = passages.first()
                    "${p.text}\n\nSource : ${p.citation}."
                }
                toolFacts.isNotEmpty() -> toolFacts.joinToString("\n")
                else -> "Je n'ai pas trouvé de source Bee Swarm assez pertinente dans la base de connaissances. Précise l'abeille, la quête, l'objet ou la stratégie concernée. / I couldn't find a relevant Bee Swarm source in the knowledge base. Please name the bee, quest, item, or strategy."
            }
        }

        // 7. Save Assistant Response
        val assistantMsg = ChatMessage(conversationId = conversationId, sender = "Assistant", text = accumulated)
        conversationManager.saveMessage(assistantMsg)

        emit(
            AssistantResponseChunk(
                tokenChunk = "",
                isComplete = true,
                fullResponseText = accumulated,
                sources = passages,
                intent = intent,
                recommendedAction = recommendedAction
            )
        )
    }

    fun submitUserCorrection(category: String, question: String, correction: String) {
        collectiveMemory.proposeCorrection(category, question, correction)
    }

    fun rememberAnswerCorrection(question: String, expectedAnswer: String) {
        sessionAnswerCorrections.remember(question, expectedAnswer)
    }

    fun stopGeneration() {
        engine.cancelGeneration()
    }

    suspend fun close() {
        engine.close()
    }
}
