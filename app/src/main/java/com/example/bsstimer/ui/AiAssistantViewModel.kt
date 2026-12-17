package com.example.bsstimer.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bsstimer.ai.coordinator.BSSAssistant
import com.example.bsstimer.ai.coordinator.AssistantProcessingPhase
import com.example.bsstimer.ai.intent.UserIntent
import com.example.bsstimer.ai.feedback.AnswerFeedback
import com.example.bsstimer.ai.feedback.DiscordAnswerFeedback
import com.example.bsstimer.ai.feedback.KnowledgeSuggestionFeedback
import com.example.bsstimer.ai.llm.EngineStatus
import com.example.bsstimer.ai.memory.ChatMessage
import com.example.bsstimer.ai.memory.KnowledgeProposal
import com.example.bsstimer.ai.memory.PlayerProfile
import com.example.bsstimer.ai.rag.RetrievedPassage
import com.example.bsstimer.ai.reasoning.ToolAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext

data class AiAssistantUiState(
    val conversationId: String = "default_session",
    val messages: List<ChatMessage> = emptyList(),
    val busy: Boolean = false,
    val errorMessage: String? = null,
    val streamingText: String = "",
    val sources: List<RetrievedPassage> = emptyList(),
    val intent: UserIntent = UserIntent.GENERAL_QA,
    val recommendedAction: ToolAction = ToolAction.NONE,
    val playerProfile: PlayerProfile = PlayerProfile(),
    val engineStatus: EngineStatus = EngineStatus(statusMessage = "BSS AI Assistant Ready"),
    val pendingProposals: List<KnowledgeProposal> = emptyList(),
    val answerFeedbackVisible: Boolean = false,
    val answerConfirmed: Boolean = false,
    val answerCandidates: List<RetrievedPassage> = emptyList(),
    val answerCandidateIndex: Int = 0,
    val lastQuestion: String = "",
    val answerFeedbackSending: Boolean = false,
    val answerFeedbackError: String? = null,
    val negativeAnswerCount: Int = 0,
    val expectedAnswerDialogVisible: Boolean = false,
    val suggestionDraft: String = "",
    val suggestionGenerationBusy: Boolean = false,
    val suggestionGenerationError: String? = null,
    val knowledgeFeedbackSending: Boolean = false,
    val knowledgeFeedbackError: String? = null,
    val processingPhase: AssistantProcessingPhase? = null,
    val generationStartedAtElapsed: Long = 0L
)

class AiAssistantViewModel internal constructor(
    app: Application,
    val assistant: BSSAssistant,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    autoInitialize: Boolean = true
) : AndroidViewModel(app) {

    constructor(app: Application) : this(
        app = app,
        assistant = BSSAssistant(app),
        ioDispatcher = Dispatchers.IO,
        autoInitialize = true
    )

    private val _uiState = MutableStateFlow(AiAssistantUiState())
    val uiState: StateFlow<AiAssistantUiState> = _uiState.asStateFlow()

    init {
        if (autoInitialize) {
            viewModelScope.launch {
                assistant.initialize()
                val (initialMessages, pending, profile) = withContext(ioDispatcher) {
                    val messages = loadHistoryFromStorage(_uiState.value.conversationId)
                    val proposals = assistant.collectiveMemory.getPendingProposals()
                    val prof = assistant.profileManager.getProfile()
                    Triple(messages, proposals, prof)
                }
                _uiState.update {
                    it.copy(
                        messages = initialMessages,
                        pendingProposals = pending,
                        playerProfile = profile
                    )
                }
            }

            viewModelScope.launch {
                assistant.engineStatus.collect { status ->
                    _uiState.update { it.copy(engineStatus = status) }
                }
            }
        }
    }

    private fun loadHistoryFromStorage(conversationId: String): List<ChatMessage> =
        assistant.conversationManager.getMessagesForConversation(conversationId, limit = 30)

    fun loadHistory() {
        val conversationId = _uiState.value.conversationId
        viewModelScope.launch {
            val history = withContext(ioDispatcher) {
                loadHistoryFromStorage(conversationId)
            }
            _uiState.update { it.copy(messages = history) }
        }
    }

    fun sendQuery(query: String) {
        if (query.isBlank() || _uiState.value.busy) return
        val conversationId = _uiState.value.conversationId

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busy = true,
                    errorMessage = null,
                    streamingText = "",
                    sources = emptyList(),
                    recommendedAction = ToolAction.NONE,
                    answerFeedbackVisible = false,
                    answerConfirmed = false,
                    answerCandidates = emptyList(),
                    answerCandidateIndex = 0,
                    lastQuestion = query,
                    answerFeedbackSending = false,
                    answerFeedbackError = null,
                    negativeAnswerCount = 0,
                    expectedAnswerDialogVisible = false,
                    suggestionDraft = "",
                    suggestionGenerationBusy = false,
                    suggestionGenerationError = null,
                    knowledgeFeedbackSending = false,
                    knowledgeFeedbackError = null,
                    processingPhase = AssistantProcessingPhase.SEARCHING_KNOWLEDGE,
                    generationStartedAtElapsed = 0L
                )
            }

            try {
                assistant.askAssistant(conversationId, query)
                    // RAG scans SQLite passages and must never run on Compose's main thread.
                    .flowOn(ioDispatcher)
                    .collect { chunk ->
                    if (chunk.isComplete) {
                        val updated = withContext(ioDispatcher) {
                            assistant.conversationManager.getMessagesForConversation(conversationId, limit = 30)
                        }
                        _uiState.update {
                            it.copy(
                                busy = false,
                                errorMessage = null,
                                streamingText = "",
                                messages = updated,
                                sources = chunk.sources,
                                intent = chunk.intent,
                                recommendedAction = chunk.recommendedAction,
                                answerFeedbackVisible = updated.lastOrNull()?.sender == "Assistant" && chunk.feedbackAllowed,
                                answerConfirmed = false,
                                answerCandidates = chunk.sources,
                                answerCandidateIndex = 0,
                                negativeAnswerCount = 0,
                                expectedAnswerDialogVisible = false,
                                processingPhase = null,
                                generationStartedAtElapsed = 0L
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                streamingText = it.streamingText + chunk.tokenChunk,
                                sources = chunk.sources,
                                intent = chunk.intent,
                                recommendedAction = chunk.recommendedAction,
                                processingPhase = chunk.processingPhase ?: it.processingPhase,
                                generationStartedAtElapsed = if (
                                    chunk.processingPhase == AssistantProcessingPhase.GENERATING_ANSWER && it.generationStartedAtElapsed == 0L
                                ) android.os.SystemClock.elapsedRealtime() else it.generationStartedAtElapsed
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val updated = withContext(ioDispatcher) {
                    assistant.conversationManager.getMessagesForConversation(conversationId, limit = 30)
                }
                _uiState.update {
                    it.copy(
                        busy = false,
                        streamingText = "",
                        messages = updated,
                        errorMessage = e.message ?: "The language model could not generate a response.",
                        recommendedAction = ToolAction.NONE,
                        processingPhase = null,
                        generationStartedAtElapsed = 0L
                    )
                }
            }
        }
    }

    fun submitCorrection(category: String, question: String, correction: String) {
        viewModelScope.launch {
            val pending = withContext(ioDispatcher) {
                assistant.submitUserCorrection(category, question, correction)
                assistant.collectiveMemory.getPendingProposals()
            }
            _uiState.update { it.copy(pendingProposals = pending) }
        }
    }

    fun verifyAdminProposal(id: Long) {
        viewModelScope.launch {
            val pending = withContext(ioDispatcher) {
                assistant.collectiveMemory.verifyProposal(id)
                assistant.collectiveMemory.getPendingProposals()
            }
            _uiState.update { it.copy(pendingProposals = pending) }
        }
    }

    fun rejectAdminProposal(id: Long) {
        viewModelScope.launch {
            val pending = withContext(ioDispatcher) {
                assistant.collectiveMemory.rejectProposal(id)
                assistant.collectiveMemory.getPendingProposals()
            }
            _uiState.update { it.copy(pendingProposals = pending) }
        }
    }

    fun refreshAdminProposals() {
        viewModelScope.launch {
            val pending = withContext(ioDispatcher) {
                assistant.collectiveMemory.getPendingProposals()
            }
            _uiState.update { it.copy(pendingProposals = pending) }
        }
    }

    fun stopGeneration() {
        assistant.stopGeneration()
        _uiState.update {
            it.copy(
                busy = false,
                streamingText = "",
                errorMessage = null,
                processingPhase = null,
                generationStartedAtElapsed = 0L
            )
        }
    }

    fun confirmAnswer() {
        val state = _uiState.value
        if (!state.answerFeedbackVisible || state.answerFeedbackSending) return
        val answer = state.messages.lastOrNull()?.takeIf { it.sender == "Assistant" }?.text ?: return
        val source = state.sources.firstOrNull()?.citation
        _uiState.update { it.copy(answerFeedbackSending = true, answerFeedbackError = null) }
        viewModelScope.launch {
            try {
                DiscordAnswerFeedback.send(
                    AnswerFeedback(
                        question = state.lastQuestion,
                        answer = answer,
                        source = source
                    )
                )
                _uiState.update {
                    it.copy(
                        answerFeedbackVisible = false,
                        answerConfirmed = true,
                        answerFeedbackSending = false,
                        answerFeedbackError = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        answerFeedbackSending = false,
                        answerFeedbackError = e.message ?: "Could not send feedback to Discord."
                    )
                }
            }
        }
    }

    fun rejectAnswerAndTryNext() {
        val state = _uiState.value
        if (!state.answerFeedbackVisible || state.answerFeedbackSending) return
        val noCount = state.negativeAnswerCount + 1
        val nextIndex = state.answerCandidateIndex + 1
        val nextPassage = state.answerCandidates.getOrNull(nextIndex)
        val replacement = if (nextPassage != null) {
            "${nextPassage.text}\n\nSource: ${nextPassage.citation}."
        } else {
            "Je n’ai pas trouvé d’autre passage pertinent dans la base. Reformule la question en précisant l’abeille, l’objet ou l’objectif."
        }
        val updatedMessages = state.messages.toMutableList()
        val assistantIndex = updatedMessages.indexOfLast { it.sender == "Assistant" }
        if (assistantIndex >= 0) {
            updatedMessages[assistantIndex] = updatedMessages[assistantIndex].copy(text = replacement)
        }
        _uiState.update {
            it.copy(
                messages = updatedMessages,
                sources = listOfNotNull(nextPassage),
                answerCandidateIndex = if (nextPassage != null) nextIndex else state.answerCandidateIndex,
                answerFeedbackVisible = true,
                answerConfirmed = false,
                answerFeedbackError = null,
                negativeAnswerCount = noCount,
                expectedAnswerDialogVisible = noCount >= 5
            )
        }
        if (nextPassage != null || noCount == 1) {
            assistant.conversationManager.replaceLatestAssistantMessage(state.conversationId, replacement)
        }
    }

    fun dismissExpectedAnswerDialog() {
        _uiState.update { it.copy(expectedAnswerDialogVisible = false) }
    }

    fun generateSuggestionDraft(requestedChange: String, keywords: String, extraContext: String) {
        val state = _uiState.value
        if (state.suggestionGenerationBusy) return
        val currentAnswer = state.messages.lastOrNull()?.takeIf { it.sender == "Assistant" }?.text.orEmpty()
        _uiState.update { it.copy(suggestionGenerationBusy = true, suggestionGenerationError = null, suggestionDraft = "") }
        viewModelScope.launch {
            try {
                val prompt = """
                    <|im_start|>system
                    Rewrite a short, clear Bee Swarm Simulator answer using only the facts supplied below.
                    Do not invent game mechanics. Keep correct information unless the requested change removes it.
                    If facts are insufficient, make a cautious draft and state what detail is missing.
                    Return only the proposed answer, in the same language as the question.
                    <|im_end|>
                    <|im_start|>user
                    Question: ${state.lastQuestion.take(300)}
                    Current answer: ${currentAnswer.take(700)}
                    Requested change: ${requestedChange.take(250)}
                    Keywords / facts to use: ${keywords.take(400)}
                    Additional context: ${extraContext.take(300)}
                    <|im_end|>
                    <|im_start|>assistant
                """.trimIndent()
                val draft = withContext(ioDispatcher) {
                    withTimeoutOrNull(15_000L) {
                        buildString { assistant.engine.generateStream(prompt).collect { append(it) } }.trim()
                    }
                }
                if (draft.isNullOrBlank()) {
                    assistant.engine.cancelGeneration()
                    _uiState.update {
                        it.copy(suggestionGenerationBusy = false, suggestionGenerationError = "The model could not draft a response. Add the expected wording yourself.")
                    }
                } else {
                    _uiState.update { it.copy(suggestionGenerationBusy = false, suggestionDraft = draft) }
                }
            } catch (e: Exception) {
                assistant.engine.cancelGeneration()
                _uiState.update {
                    it.copy(suggestionGenerationBusy = false, suggestionGenerationError = e.message ?: "Could not draft a response.")
                }
            }
        }
    }

    fun submitAnswerSuggestion(
        requestedChange: String,
        keywords: String,
        extraContext: String,
        proposedAnswer: String
    ) {
        val state = _uiState.value
        if (state.knowledgeFeedbackSending) return
        val currentAnswer = state.messages.lastOrNull()?.takeIf { it.sender == "Assistant" }?.text.orEmpty()
        val source = state.sources.firstOrNull()?.citation
        _uiState.update { it.copy(knowledgeFeedbackSending = true, knowledgeFeedbackError = null) }
        viewModelScope.launch {
            try {
                DiscordAnswerFeedback.sendSuggestion(
                    KnowledgeSuggestionFeedback(
                        question = state.lastQuestion,
                        currentAnswer = currentAnswer,
                        requestedChange = requestedChange,
                        keywords = keywords,
                        extraContext = extraContext,
                        proposedAnswer = proposedAnswer,
                        source = source
                    )
                )
                _uiState.update {
                    it.copy(knowledgeFeedbackSending = false, answerFeedbackVisible = false, answerConfirmed = true, knowledgeFeedbackError = null)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(knowledgeFeedbackSending = false, knowledgeFeedbackError = e.message ?: "Could not send this suggestion.")
                }
            }
        }
    }

    fun submitExpectedAnswer(expectedAnswer: String, keywords: String, playerContext: String) {
        val state = _uiState.value
        if (state.knowledgeFeedbackSending) return
        // Use the player's explicit expected answer immediately in this active chat session.
        // Discord collection remains separate; it does not silently rewrite the shared corpus.
        assistant.rememberAnswerCorrection(state.lastQuestion, expectedAnswer)
        val source = state.sources.firstOrNull()?.citation
        _uiState.update { it.copy(knowledgeFeedbackSending = true, knowledgeFeedbackError = null) }
        viewModelScope.launch {
            try {
                DiscordAnswerFeedback.sendExpectedAnswer(
                    question = state.lastQuestion,
                    expectedAnswer = expectedAnswer,
                    keywords = keywords,
                    playerContext = playerContext,
                    source = source
                )
                _uiState.update {
                    it.copy(
                        knowledgeFeedbackSending = false,
                        expectedAnswerDialogVisible = false,
                        answerFeedbackVisible = false,
                        answerConfirmed = true,
                        knowledgeFeedbackError = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(knowledgeFeedbackSending = false, knowledgeFeedbackError = e.message ?: "Could not send the expected answer.")
                }
            }
        }
    }

    fun updateProfile(profile: PlayerProfile) {
        viewModelScope.launch {
            withContext(ioDispatcher) {
                assistant.profileManager.updateProfile(profile)
            }
            _uiState.update { it.copy(playerProfile = profile) }
        }
    }

    fun clearChat() {
        val conversationId = _uiState.value.conversationId
        viewModelScope.launch {
            val history = withContext(ioDispatcher) {
                assistant.conversationManager.clearConversation(conversationId)
                loadHistoryFromStorage(conversationId)
            }
            _uiState.update { it.copy(messages = history) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        CoroutineScope(SupervisorJob() + ioDispatcher).launch {
            assistant.close()
        }
    }
}
