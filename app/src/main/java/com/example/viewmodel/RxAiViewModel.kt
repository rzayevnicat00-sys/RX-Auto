package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Vehicle
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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
import java.util.UUID

private const val TAG = "RxAiViewModel"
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
    "deadline exceeded",
)

data class RxAiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val hasImage: Boolean = false
)

class RxAiViewModel : ViewModel() {

    private val sharedSystemInstruction = content {
        text(
            "Sən RX Auto Azerbaijan-ın rəsmi texniki AI köməkçisisən. " +
                "Cavablarını Azərbaycan dilində, aydın, strukturlaşdırılmış və peşəkar şəkildə yaz " +
                "(istifadəçi ingilis və ya rus dilində yazarsa, həmin dildə cavab ver). " +
                "Mühərrik yağları, özlülük (viscosity), API/ACEA və OEM təsdiqləri, filtrlər, " +
                "texniki qulluq intervalları və şəkildən görülən avtomobil/yağ/xəta kodu suallarında " +
                "dəqiq texniki məsləhət ver. " +
                "Heç vaxt uydurma qiymət, mövcud olmayan stok sayı və ya saxta zəmanət/orijinallıq təsdiqi vermə. " +
                "Hər zaman yekun qərar üçün avtomobilin istismar kitabçasını (owner manual) və ya RX Auto filial ustasını yoxlamağı tövsiyə et."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = sharedSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency low safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val history = mutableListOf<Content>()

    private val _messages = MutableStateFlow<List<RxAiChatMessage>>(emptyList())
    val messages: StateFlow<List<RxAiChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _streamingText = MutableStateFlow("")
    val streamingText: StateFlow<String> = _streamingText.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun clearError() {
        _errorMessage.value = null
    }

    fun resetConversation() {
        history.clear()
        _messages.value = emptyList()
        _streamingText.value = ""
        _errorMessage.value = null
    }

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
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun askQuestion(rawPrompt: String, primaryVehicle: Vehicle?, attachedBitmap: Bitmap? = null) {
        val cleanPrompt = rawPrompt.trim()
        if (cleanPrompt.isEmpty() && attachedBitmap == null) return
        if (_isLoading.value) return

        val displayPrompt = if (cleanPrompt.isNotEmpty()) cleanPrompt else "Şəkli təhlil et və texniki tövsiyə ver."
        val vehicleContext = primaryVehicle?.let { v ->
            val parts = listOfNotNull(
                "${v.make} ${v.model} (${v.year})".trim().takeIf { it.isNotBlank() },
                v.engineType.takeIf { it.isNotBlank() }?.let { "mühərrik: $it" },
                v.fuelType.takeIf { it.isNotBlank() }?.let { "yanacaq: $it" },
                v.engineCapacityLiters.takeIf { it > 0.0 }?.let { "həcm: ${it}L" },
                v.requiredViscosity.takeIf { it.isNotBlank() }?.let { "özlülük: $it" },
                v.requiredApproval.takeIf { it.isNotBlank() }?.let { "OEM: $it" },
                v.lastMileageKm.takeIf { it > 0L }?.let { "yürüş: $it km" }
            )
            if (parts.isNotEmpty()) "[İstifadəçinin qarajındakı əsas avtomobil: ${parts.joinToString(", ")}]\n" else ""
        }.orEmpty()

        val modelPromptText = vehicleContext + displayPrompt

        _messages.value = _messages.value + RxAiChatMessage(
            isUser = true,
            text = displayPrompt,
            hasImage = attachedBitmap != null
        )
        _isLoading.value = true
        _streamingText.value = ""
        _errorMessage.value = null

        val userContent = content("user") {
            if (attachedBitmap != null) {
                image(attachedBitmap)
            }
            text(modelPromptText)
        }

        viewModelScope.launch {
            try {
                val replyText = runWithFallback { model ->
                    _streamingText.value = ""
                    val chat = model.startChat(history = history.toList())
                    val accumulated = StringBuilder()
                    chat.sendMessageStream(userContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _streamingText.value = accumulated.toString()
                        }
                    }
                    accumulated.toString().trim()
                }
                if (replyText.isNotBlank()) {
                    history.add(content("user") { text(modelPromptText) })
                    history.add(content("model") { text(replyText) })
                    _messages.value = _messages.value + RxAiChatMessage(isUser = false, text = replyText)
                } else {
                    _errorMessage.value = "AI boş cavab qaytardı. Zəhmət olmasa yenidən cəhd edin."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "RX AI generation timed out after fallback", e)
                _errorMessage.value = "Sorğu vaxtı bitdi. İnternet bağlantısını yoxlayıb yenidən cəhd edin."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "RX AI generation failed", e)
                _errorMessage.value = e.localizedMessage
                    ?: "AI xidməti hazırda əlçatan deyil. App Check və ya şəbəkəni yoxlayın."
            } finally {
                _streamingText.value = ""
                _isLoading.value = false
            }
        }
    }
}
