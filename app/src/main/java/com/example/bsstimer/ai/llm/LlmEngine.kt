package com.example.bsstimer.ai.llm

import kotlinx.coroutines.flow.Flow

data class EngineStatus(
    val ready: Boolean = false,
    val busy: Boolean = false,
    val statusMessage: String = "Engine uninitialized",
    val isLocalLlmActive: Boolean = false
)

interface LlmEngine {
    val status: Flow<EngineStatus>
    suspend fun loadModel(modelPath: String): Boolean
    fun generateStream(prompt: String): Flow<String>
    fun cancelGeneration()
    suspend fun close()
}
