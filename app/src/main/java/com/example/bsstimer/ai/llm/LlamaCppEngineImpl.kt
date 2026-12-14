package com.example.bsstimer.ai.llm

import android.content.Context
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

fun interface TokenListener {
    fun onToken(token: String)
}

class LlamaCppEngineImpl(private val context: Context) : LlmEngine {
    private val executor = Executors.newSingleThreadExecutor()
    private val scope = CoroutineScope(SupervisorJob() + executor.asCoroutineDispatcher())
    private val mutex = Mutex()

    private val _status = MutableStateFlow(EngineStatus(statusMessage = "Ready to load model"))
    override val status: Flow<EngineStatus> = _status.asStateFlow()

    @Volatile
    private var isCancelled = false

    private var nativeHandle: Long = 0L

    companion object {
        private var isLibraryLoaded = false
        init {
            try {
                System.loadLibrary("llamacpp_jni")
                isLibraryLoaded = true
            } catch (_: Throwable) {
                isLibraryLoaded = false
            }
        }
    }

    private external fun nativeInit(modelPath: String, nCtx: Int, nThreads: Int): Long
    private external fun nativeGenerateStream(handle: Long, prompt: String, listener: TokenListener)
    private external fun nativeCancel()
    private external fun nativeClose(handle: Long)

    override suspend fun loadModel(modelPath: String): Boolean {
        return mutex.withLock {
            val file = File(modelPath)
            if (!file.exists()) {
                _status.update {
                    it.copy(
                        ready = false,
                        isLocalLlmActive = false,
                        statusMessage = "● RAG Knowledge Base Active (Offline Mode)"
                    )
                }
                return@withLock false
            }

            _status.update { it.copy(statusMessage = "Loading local GGUF model via JNI...") }
            try {
                if (isLibraryLoaded) {
                    nativeHandle = nativeInit(file.absolutePath, 2048, 4)
                }
                _status.update {
                    it.copy(
                        ready = true,
                        isLocalLlmActive = isLibraryLoaded && nativeHandle != 0L,
                        statusMessage = if (isLibraryLoaded && nativeHandle != 0L) "Local LLM Active (Qwen2.5-0.5B-Instruct via llama.cpp JNI)" else "● RAG Knowledge Base Active (Native Lib Pending)"
                    )
                }
                isLibraryLoaded && nativeHandle != 0L
            } catch (e: Exception) {
                _status.update {
                    it.copy(
                        ready = false,
                        isLocalLlmActive = false,
                        statusMessage = "Failed to load model: ${e.message}"
                    )
                }
                false
            }
        }
    }

    override fun generateStream(prompt: String): Flow<String> = callbackFlow {
        isCancelled = false
        _status.update { it.copy(busy = true) }

        if (isLibraryLoaded && nativeHandle != 0L) {
            scope.launch {
                try {
                    nativeGenerateStream(nativeHandle, prompt) { token ->
                        if (!isCancelled && token.isNotEmpty()) {
                            trySend(token)
                        }
                    }
                } catch (e: Exception) {
                    trySend("\n[Error during generation: ${e.message}]")
                } finally {
                    _status.update { it.copy(busy = false) }
                    close()
                }
            }
        } else {
            trySend(prompt)
            _status.update { it.copy(busy = false) }
            close()
        }

        awaitClose {
            cancelGeneration()
        }
    }

    override fun cancelGeneration() {
        isCancelled = true
        if (isLibraryLoaded) {
            try { nativeCancel() } catch (_: Throwable) {}
        }
    }

    override suspend fun close() {
        mutex.withLock {
            cancelGeneration()
            if (isLibraryLoaded && nativeHandle != 0L) {
                try {
                    nativeClose(nativeHandle)
                    nativeHandle = 0L
                } catch (_: Throwable) {}
            }
            _status.update { EngineStatus(statusMessage = "Engine closed") }
        }
        scope.launch {
            executor.shutdown()
        }.invokeOnCompletion { scope.cancel() }
    }
}
