package com.example.assistant

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.assistant.model.AssistantAction
import com.example.assistant.model.AssistantActionType
import com.example.assistant.model.AssistantState
import com.example.assistant.model.ChatMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "AssistantViewModel"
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

data class AssistantUiState(
    val assistantState: AssistantState = AssistantState.IDLE,
    val audioLevel: Float = 0f,
    val liveTranscript: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val errorMessage: String? = null,
    val isVoiceReplyEnabled: Boolean = true,
    val isDefaultAssistant: Boolean = false,
    val hasMicPermission: Boolean = false,
    val powerSurgeCounter: Int = 0
)

class AssistantViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private val conversationHistory = mutableListOf<Pair<String, String>>()
    private var activeInferenceJob: Job? = null

    private val assistantSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "spokenReply" to Schema.string(
                    description = "Natural, concise, helpful spoken response in the user's language (default Spanish), 1 to 3 sentences unless the user asked for details."
                ),
                "intentType" to Schema.enumeration(
                    values = listOf(
                        "CONVERSATION",
                        "SET_ALARM",
                        "SET_TIMER",
                        "WEB_SEARCH",
                        "OPEN_URL",
                        "DIAL_PHONE",
                        "SEND_MESSAGE",
                        "CALENDAR_EVENT",
                        "DEVICE_SETTINGS"
                    ),
                    description = "Best matching Android assistant intent or CONVERSATION for general questions."
                ),
                "actionLabel" to Schema.string(
                    description = "Short human-readable chip label if an action is triggered, e.g. 'Alarma • 07:30' or empty string."
                ),
                "queryOrTarget" to Schema.string(
                    description = "Target parameter: 'HH:mm' for SET_ALARM, integer seconds for SET_TIMER, search query for WEB_SEARCH, URL for OPEN_URL, phone number for DIAL_PHONE/SEND_MESSAGE, settings category (wifi/bluetooth/sound/display/assistant) for DEVICE_SETTINGS, or event title."
                ),
                "secondaryParam" to Schema.string(
                    description = "Optional extra label, alarm message, SMS body, or event title."
                )
            ),
            optionalProperties = listOf("actionLabel", "queryOrTarget", "secondaryParam")
        )
    }

    private val systemPrompt = content {
        text(
            """
            Eres Aura Voz, un asistente de voz inteligente de última generación integrado en Android.
            Responde siempre con naturalidad, fluidez, cercanía y brevedad adecuada para lectura en voz alta (máximo 2-3 frases claras salvo que pidan una explicación extensa).
            Detecta la intención del usuario en lenguaje natural (por ejemplo: poner alarmas, temporizadores, buscar en internet, abrir ajustes de Wi-Fi/Bluetooth/pantalla/asistente, crear eventos de calendario, preparar mensajes o llamadas) y elige el intentType correspondiente.
            Para preguntas generales, resúmenes, consejos o conversación libre, usa intentType = "CONVERSATION".
            Responde en el mismo idioma del usuario (por defecto español).
            """.trimIndent()
        )
    }

    private fun createStructuredModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = assistantSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createStructuredModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createStructuredModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val voiceController = VoiceController(
        context = application,
        callback = object : VoiceCallback {
            override fun onListeningStarted() {
                _uiState.update {
                    it.copy(
                        assistantState = AssistantState.LISTENING,
                        errorMessage = null
                    )
                }
            }

            override fun onRmsLevel(normalizedLevel: Float) {
                _uiState.update { state ->
                    if (state.assistantState == AssistantState.LISTENING) {
                        state.copy(audioLevel = normalizedLevel)
                    } else {
                        state
                    }
                }
            }

            override fun onPartialTranscript(text: String) {
                _uiState.update { it.copy(liveTranscript = text) }
            }

            override fun onFinalTranscript(text: String) {
                _uiState.update { it.copy(liveTranscript = "", audioLevel = 0f) }
                submitCommand(text)
            }

            override fun onRecognitionError(message: String) {
                _uiState.update {
                    it.copy(
                        assistantState = AssistantState.IDLE,
                        audioLevel = 0f,
                        liveTranscript = "",
                        errorMessage = message
                    )
                }
            }

            override fun onSpeakingStarted() {
                _uiState.update {
                    it.copy(assistantState = AssistantState.SPEAKING, audioLevel = 0.55f)
                }
            }

            override fun onSpeakingFinished() {
                _uiState.update { state ->
                    if (state.assistantState == AssistantState.SPEAKING) {
                        state.copy(assistantState = AssistantState.IDLE, audioLevel = 0f)
                    } else {
                        state
                    }
                }
            }
        }
    )

    fun refreshSystemStatus(hasMicPermission: Boolean) {
        val isDefault = DigitalAssistantHelper.isDefaultDigitalAssistant(getApplication())
        _uiState.update {
            it.copy(
                hasMicPermission = hasMicPermission,
                isDefaultAssistant = isDefault
            )
        }
    }

    fun triggerPowerButtonActivation() {
        _uiState.update { it.copy(powerSurgeCounter = it.powerSurgeCounter + 1, errorMessage = null) }
        when (_uiState.value.assistantState) {
            AssistantState.IDLE -> startVoiceCapture()
            AssistantState.LISTENING -> {
                val partial = _uiState.value.liveTranscript.trim()
                voiceController.stopListening()
                if (partial.isNotEmpty()) {
                    _uiState.update { it.copy(liveTranscript = "", audioLevel = 0f) }
                    submitCommand(partial)
                } else {
                    _uiState.update { it.copy(assistantState = AssistantState.IDLE, audioLevel = 0f) }
                }
            }
            AssistantState.PROCESSING -> {
                activeInferenceJob?.cancel()
                _uiState.update { it.copy(assistantState = AssistantState.IDLE, audioLevel = 0f) }
            }
            AssistantState.SPEAKING -> {
                voiceController.stopSpeaking()
                startVoiceCapture()
            }
        }
    }

    fun startVoiceCapture() {
        if (!_uiState.value.hasMicPermission) {
            _uiState.update {
                it.copy(
                    assistantState = AssistantState.IDLE,
                    errorMessage = "Concede permiso de micrófono para usar comandos de voz."
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                assistantState = AssistantState.LISTENING,
                liveTranscript = "",
                errorMessage = null
            )
        }
        voiceController.startListening()
    }

    fun toggleVoiceReply() {
        val newValue = !_uiState.value.isVoiceReplyEnabled
        if (!newValue) {
            voiceController.stopSpeaking()
        }
        _uiState.update { it.copy(isVoiceReplyEnabled = newValue) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearConversation() {
        activeInferenceJob?.cancel()
        voiceController.cancelListening()
        voiceController.stopSpeaking()
        conversationHistory.clear()
        _uiState.update {
            it.copy(
                assistantState = AssistantState.IDLE,
                audioLevel = 0f,
                liveTranscript = "",
                messages = emptyList(),
                errorMessage = null
            )
        }
    }

    fun executeMessageAction(action: AssistantAction) {
        AssistantActionExecutor.execute(getApplication(), action)
    }

    fun submitCommand(rawInput: String) {
        val prompt = rawInput.trim()
        if (prompt.isEmpty()) return

        voiceController.cancelListening()
        voiceController.stopSpeaking()
        activeInferenceJob?.cancel()

        val userMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = prompt
        )
        val assistantMsgId = UUID.randomUUID().toString()

        _uiState.update { state ->
            state.copy(
                assistantState = AssistantState.PROCESSING,
                audioLevel = 0.25f,
                liveTranscript = "",
                errorMessage = null,
                messages = state.messages + userMessage
            )
        }

        activeInferenceJob = viewModelScope.launch {
            try {
                val promptWithContext = buildContextualPrompt(prompt)
                val jsonString = runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(promptWithContext).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                        }
                    }
                    buffer.toString()
                }

                if (jsonString.isBlank()) {
                    _uiState.update {
                        it.copy(
                            assistantState = AssistantState.IDLE,
                            audioLevel = 0f,
                            errorMessage = "El modelo devolvió una respuesta vacía. Intenta nuevamente."
                        )
                    }
                    return@launch
                }

                val parsed = parseStructuredReply(jsonString)
                val executed = parsed.action?.let { action ->
                    AssistantActionExecutor.execute(getApplication(), action)
                } ?: false
                val finalAction = parsed.action?.copy(executed = executed)

                conversationHistory.add("Usuario" to prompt)
                conversationHistory.add("Aura Voz" to parsed.spokenReply)
                if (conversationHistory.size > 12) {
                    conversationHistory.removeAt(0)
                    conversationHistory.removeAt(0)
                }

                val assistantMessage = ChatMessage(
                    id = assistantMsgId,
                    isUser = false,
                    text = parsed.spokenReply,
                    action = finalAction
                )

                _uiState.update { state ->
                    state.copy(
                        messages = state.messages + assistantMessage,
                        errorMessage = null
                    )
                }

                if (_uiState.value.isVoiceReplyEnabled) {
                    voiceController.speak(parsed.spokenReply)
                    // Safety fallback in case TTS engine does not fire UtteranceProgressListener
                    delay(400L)
                    if (_uiState.value.assistantState == AssistantState.PROCESSING) {
                        _uiState.update {
                            it.copy(assistantState = AssistantState.IDLE, audioLevel = 0f)
                        }
                    }
                } else {
                    _uiState.update {
                        it.copy(assistantState = AssistantState.IDLE, audioLevel = 0f)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Assistant inference timed out after fallback", e)
                _uiState.update {
                    it.copy(
                        assistantState = AssistantState.IDLE,
                        audioLevel = 0f,
                        errorMessage = "La respuesta tardó demasiado. Verifica tu conexión e inténtalo de nuevo."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI assistant inference failed", e)
                _uiState.update {
                    it.copy(
                        assistantState = AssistantState.IDLE,
                        audioLevel = 0f,
                        errorMessage = e.localizedMessage ?: "No se pudo procesar la orden."
                    )
                }
            }
        }
    }

    private fun buildContextualPrompt(currentQuery: String): String {
        if (conversationHistory.isEmpty()) return currentQuery
        val historyText = conversationHistory.takeLast(6).joinToString("\n") { (role, text) ->
            "$role: $text"
        }
        return "Historial reciente:\n$historyText\n\nOrden actual del usuario: $currentQuery"
    }

    private data class ParsedReply(
        val spokenReply: String,
        val action: AssistantAction?
    )

    private fun parseStructuredReply(jsonString: String): ParsedReply {
        val json = JSONObject(jsonString)
        val spokenReply = json.optString("spokenReply").ifBlank {
            "Listo, aquí tienes la respuesta."
        }
        val intentRaw = json.optString("intentType", "CONVERSATION")
        val actionType = runCatching { AssistantActionType.valueOf(intentRaw) }
            .getOrDefault(AssistantActionType.CONVERSATION)

        val action = if (actionType != AssistantActionType.CONVERSATION) {
            val target = json.optString("queryOrTarget", "")
            val secondary = json.optString("secondaryParam", "")
            val label = json.optString("actionLabel").ifBlank {
                defaultActionLabel(actionType, target)
            }
            AssistantAction(
                type = actionType,
                label = label,
                queryOrTarget = target,
                secondaryParam = secondary
            )
        } else {
            null
        }
        return ParsedReply(spokenReply = spokenReply, action = action)
    }

    private fun defaultActionLabel(type: AssistantActionType, target: String): String {
        return when (type) {
            AssistantActionType.SET_ALARM -> "Alarma $target".trim()
            AssistantActionType.SET_TIMER -> "Temporizador $target".trim()
            AssistantActionType.WEB_SEARCH -> "Buscar: $target".trim()
            AssistantActionType.OPEN_URL -> "Abrir enlace"
            AssistantActionType.DIAL_PHONE -> "Marcar $target".trim()
            AssistantActionType.SEND_MESSAGE -> "Mensaje a $target".trim()
            AssistantActionType.CALENDAR_EVENT -> "Evento de calendario"
            AssistantActionType.DEVICE_SETTINGS -> "Ajustes de $target".trim()
            AssistantActionType.CONVERSATION -> ""
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
    }
}
