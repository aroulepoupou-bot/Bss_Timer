package com.example.bsstimer.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bsstimer.ai.coordinator.BSSAssistant
import com.example.bsstimer.ai.llm.EngineStatus
import com.example.bsstimer.ai.memory.ChatMessage
import com.example.bsstimer.ai.memory.PlayerProfile
import com.example.bsstimer.ai.rag.RetrievedPassage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiAssistantUiState(
    val conversationId: String = "default_session",
    val messages: List<ChatMessage> = emptyList(),
    val busy: Boolean = false,
    val streamingText: String = "",
    val sources: List<RetrievedPassage> = emptyList(),
    val playerProfile: PlayerProfile = PlayerProfile(),
    val engineStatus: EngineStatus = EngineStatus(statusMessage = "BSS AI Assistant Ready")
)

class AiAssistantViewModel(app: Application) : AndroidViewModel(app) {
    val assistant = BSSAssistant(app)

    private val _uiState = MutableStateFlow(AiAssistantUiState())
    val uiState: StateFlow<AiAssistantUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            assistant.initialize()
            loadHistory()
            _uiState.update { it.copy(playerProfile = assistant.profileManager.getProfile()) }
        }

        viewModelScope.launch {
            assistant.engineStatus.collect { status ->
                _uiState.update { it.copy(engineStatus = status) }
            }
        }
    }

    fun loadHistory() {
        val history = assistant.conversationManager.getMessagesForConversation(_uiState.value.conversationId, limit = 30)
        if (history.isEmpty()) {
            val initial = ChatMessage(
                conversationId = _uiState.value.conversationId,
                sender = "Assistant",
                text = "Bonjour ! Je suis ton assistant BSS AI. Pose-moi tes questions sur Bee Swarm Simulator, tes quêtes ou ta progression !"
            )
            assistant.conversationManager.saveMessage(initial)
            _uiState.update { it.copy(messages = listOf(initial)) }
        } else {
            _uiState.update { it.copy(messages = history) }
        }
    }

    fun sendQuery(query: String) {
        if (query.isBlank() || _uiState.value.busy) return

        viewModelScope.launch {
            _uiState.update { it.copy(busy = true, streamingText = "", sources = emptyList()) }

            assistant.askAssistant(_uiState.value.conversationId, query).collect { chunk ->
                if (chunk.isComplete) {
                    val updated = assistant.conversationManager.getMessagesForConversation(_uiState.value.conversationId, limit = 30)
                    _uiState.update {
                        it.copy(
                            busy = false,
                            streamingText = "",
                            messages = updated,
                            sources = chunk.sources
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            streamingText = it.streamingText + chunk.tokenChunk,
                            sources = chunk.sources
                        )
                    }
                }
            }
        }
    }

    fun stopGeneration() {
        assistant.stopGeneration()
        _uiState.update { it.copy(busy = false, streamingText = "") }
    }

    fun updateProfile(profile: PlayerProfile) {
        assistant.profileManager.updateProfile(profile)
        _uiState.update { it.copy(playerProfile = profile) }
    }

    fun clearChat() {
        assistant.conversationManager.clearConversation(_uiState.value.conversationId)
        loadHistory()
    }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch {
            assistant.close()
        }
    }
}
