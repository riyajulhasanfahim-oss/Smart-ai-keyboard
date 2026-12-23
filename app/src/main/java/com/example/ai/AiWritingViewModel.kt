package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "AiWritingViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

enum class AiWritingTask(val label: String, val shortLabel: String) {
    FIX_GRAMMAR("Fix Grammar & Spelling", "Grammar"),
    REWRITE_FORMAL("Rewrite Formally", "Formal"),
    REWRITE_FRIENDLY("Rewrite Friendly", "Friendly"),
    MAKE_CONCISE("Make Concise", "Concise"),
    TRANSLATE_EN_TO_BN("Translate to Bangla", "→ বাংলা"),
    TRANSLATE_BN_TO_EN("Translate to English", "→ English"),
    POLISH_VOICE("Polish Voice Transcript", "Polish")
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String, val task: AiWritingTask) : AiUiState
    data class Error(val message: String) : AiUiState
}

class AiWritingViewModel : ViewModel() {

    private val systemPrompt = content {
        text(
            "You are Smart AI Keyboard's writing assistant specialized in natural Bangla (বাংলা) and English. " +
                "Return ONLY the transformed text ready to copy or send, with no markdown fences, preamble, or meta commentary. " +
                "Preserve the author's meaning and respect Unicode Bangla spelling."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun runTask(input: String, task: AiWritingTask, onCompleted: () -> Unit = {}) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            _uiState.value = AiUiState.Error("Enter or dictate some text first.")
            return
        }
        val prompt = when (task) {
            AiWritingTask.FIX_GRAMMAR ->
                "Correct grammar, punctuation, and spelling in the exact same language (Bangla or English):\n\n$trimmed"
            AiWritingTask.REWRITE_FORMAL ->
                "Rewrite the following text in a clear, respectful, formal tone in the same language:\n\n$trimmed"
            AiWritingTask.REWRITE_FRIENDLY ->
                "Rewrite the following text in a warm, natural, friendly tone in the same language:\n\n$trimmed"
            AiWritingTask.MAKE_CONCISE ->
                "Make the following text shorter and clearer while keeping the core message in the same language:\n\n$trimmed"
            AiWritingTask.TRANSLATE_EN_TO_BN ->
                "Translate the following text into natural, idiomatic Unicode Bangla (বাংলা):\n\n$trimmed"
            AiWritingTask.TRANSLATE_BN_TO_EN ->
                "Translate the following Bangla text into natural, fluent English:\n\n$trimmed"
            AiWritingTask.POLISH_VOICE ->
                "Clean up filler words, fix punctuation, and format this voice transcript naturally in the same language:\n\n$trimmed"
        }

        viewModelScope.launch {
            _uiState.value = AiUiState.Loading
            try {
                val fullText = runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _uiState.value = AiUiState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
                if (fullText.isNotBlank()) {
                    _uiState.value = AiUiState.Success(fullText.trim(), task)
                    onCompleted()
                } else {
                    _uiState.value = AiUiState.Error("The AI assistant returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI writing request timed out after fallback", e)
                _uiState.value = AiUiState.Error("Request timed out. Check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI writing request failed", e)
                _uiState.value = AiUiState.Error(e.localizedMessage ?: "AI request failed.")
            }
        }
    }

    fun clear() {
        _uiState.value = AiUiState.Idle
    }
}
