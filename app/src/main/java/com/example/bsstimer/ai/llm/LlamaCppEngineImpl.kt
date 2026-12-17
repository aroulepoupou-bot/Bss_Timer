package com.example.bsstimer.ai.llm

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.withContext

fun interface TokenListener {
    fun onToken(token: String)
}

class LlmUnavailableException(message: String) : IllegalStateException(message)

class LlamaCppEngineImpl(@Suppress("UNUSED_PARAMETER") context: Context) : LlmEngine {
    private val executor = Executors.newSingleThreadExecutor()
    private val dispatcher = executor.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val mutex = Mutex()

    private val _status = MutableStateFlow(EngineStatus(statusMessage = "Local model has not been loaded."))
    override val status: Flow<EngineStatus> = _status.asStateFlow()

    @Volatile
    private var isCancelled = false

    @Volatile
    private var nativeHandle: Long = 0L

    companion object {
        private val isLibraryLoaded: Boolean = try {
            System.loadLibrary("llamacpp_jni")
            true
        } catch (_: Throwable) {
            false
        }
    }

    private external fun nativeInit(modelPath: String, nCtx: Int, nThreads: Int): Long
    private external fun nativeGenerateStream(handle: Long, prompt: String, listener: TokenListener)
    private external fun nativeCancel()
    private external fun nativeClose(handle: Long)

    override suspend fun loadModel(modelPath: String): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val requestedFile = File(modelPath)
            val file = if (!requestedFile.exists() && requestedFile.name == "qwen2.5-0.5b-instruct-q4_k_m.gguf") {
                val destination = File(requestedFile.parentFile ?: return@withLock false, requestedFile.name)
                val partial = File(destination.parentFile, destination.name + ".download")
                _status.value = EngineStatus(statusMessage = "Downloading Qwen GGUF model (about 490 MB)…")
                try {
                    val url = URL("https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf")
                    val connection = (url.openConnection() as HttpURLConnection).apply {
                        connectTimeout = 30_000
                        readTimeout = 60_000
                        instanceFollowRedirects = true
                    }
                    connection.connect()
                    if (connection.responseCode !in 200..299) throw IllegalStateException("Model download failed (HTTP ${connection.responseCode}).")
                    connection.inputStream.use { input -> partial.outputStream().buffered().use(input::copyTo) }
                    connection.disconnect()
                    if (partial.length() < 100_000_000L) throw IllegalStateException("Downloaded model file is incomplete.")
                    if (!partial.renameTo(destination)) throw IllegalStateException("Could not install downloaded model file.")
                    destination
                } catch (e: Exception) {
                    partial.delete()
                    _status.value = EngineStatus(statusMessage = "Local AI unavailable: model download failed (${e.message ?: "network error"}).")
                    return@withLock false
                }
            } else requestedFile
            if (!file.isFile || file.length() == 0L) {
                nativeHandle = 0L
                _status.value = EngineStatus(
                    statusMessage = "Local AI unavailable: the GGUF model file is missing or empty."
                )
                return@withLock false
            }
            if (!isLibraryLoaded) {
                nativeHandle = 0L
                _status.value = EngineStatus(
                    statusMessage = "Local AI unavailable: the llama.cpp native library is missing."
                )
                return@withLock false
            }

            _status.value = EngineStatus(statusMessage = "Loading local GGUF model...")
            try {
                // Keep the memory footprint and prefill time reasonable on entry-level Android devices.
                nativeHandle = nativeInit(file.absolutePath, 512, 2)
                if (nativeHandle == 0L) {
                    throw LlmUnavailableException("llama.cpp could not initialize the model.")
                }
                _status.value = EngineStatus(
                    ready = true,
                    isLocalLlmActive = true,
                    statusMessage = "Local LLM active (Qwen2.5-0.5B-Instruct via llama.cpp JNI)."
                )
                true
            } catch (e: LinkageError) {
                nativeHandle = 0L
                _status.value = EngineStatus(
                    statusMessage = "Local AI unavailable: native initialization failed (${e.message ?: "JNI error"})."
                )
                false
            } catch (e: Exception) {
                nativeHandle = 0L
                _status.value = EngineStatus(
                    statusMessage = "Local AI unavailable: model loading failed (${e.message ?: "unknown error"})."
                )
                false
            }
        }
    }

    override fun generateStream(prompt: String): Flow<String> = callbackFlow {
        val handle = nativeHandle
        if (!isLibraryLoaded || handle == 0L || !_status.value.ready) {
            close(LlmUnavailableException(_status.value.statusMessage))
            return@callbackFlow
        }
        if (prompt.isBlank()) {
            close(IllegalArgumentException("The LLM prompt is empty."))
            return@callbackFlow
        }

        isCancelled = false
        _status.update { it.copy(busy = true) }
        val generation = scope.launch {
            try {
                nativeGenerateStream(handle, prompt) { token ->
                    if (!isCancelled && token.isNotEmpty()) trySend(token)
                }
                close()
            } catch (e: LinkageError) {
                _status.update {
                    it.copy(statusMessage = "Local AI generation failed: ${e.message ?: "JNI error"}.")
                }
                close(e)
            } catch (e: Exception) {
                _status.update {
                    it.copy(statusMessage = "Local AI generation failed: ${e.message ?: "unknown error"}.")
                }
                close(e)
            } finally {
                _status.update { it.copy(busy = false) }
            }
        }

        awaitClose {
            if (!generation.isCompleted) {
                cancelGeneration()
                generation.cancel()
            }
        }
    }

    override fun cancelGeneration() {
        isCancelled = true
        if (isLibraryLoaded && nativeHandle != 0L) {
            try {
                nativeCancel()
            } catch (_: LinkageError) {
                // The generation flow reports native failures to its collector.
            }
        }
    }

    override suspend fun close() = withContext(Dispatchers.IO) {
        mutex.withLock {
            cancelGeneration()
            if (isLibraryLoaded && nativeHandle != 0L) {
                try {
                    nativeClose(nativeHandle)
                } catch (_: LinkageError) {
                    // Closing is best effort; the engine is marked unavailable below.
                }
            }
            nativeHandle = 0L
            _status.value = EngineStatus(statusMessage = "Local AI engine closed.")
        }
        scope.cancel()
        dispatcher.close()
    }
}
