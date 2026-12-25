package com.example.assistant

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceController"

interface VoiceCallback {
    fun onListeningStarted()
    fun onRmsLevel(normalizedLevel: Float)
    fun onPartialTranscript(text: String)
    fun onFinalTranscript(text: String)
    fun onRecognitionError(message: String)
    fun onSpeakingStarted()
    fun onSpeakingFinished()
}

class VoiceController(
    context: Context,
    private val callback: VoiceCallback
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var pendingSpeech: String? = null
    private var isListeningActive = false

    init {
        initTextToSpeech()
    }

    private fun initTextToSpeech() {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val spanishLocale = Locale("es", "ES")
                val result = engine.setLanguage(spanishLocale)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.language = Locale.getDefault()
                }
                engine.setSpeechRate(1.04f)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post { callback.onSpeakingStarted() }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post { callback.onSpeakingFinished() }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post { callback.onSpeakingFinished() }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        mainHandler.post { callback.onSpeakingFinished() }
                    }
                })
                isTtsReady = true
                pendingSpeech?.let { queued ->
                    pendingSpeech = null
                    speak(queued)
                }
            } else {
                Log.w(TAG, "TextToSpeech initialization failed with status $status")
            }
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(appContext)
    }

    fun startListening() {
        mainHandler.post {
            stopSpeakingInternal()
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                callback.onRecognitionError(
                    "El reconocimiento de voz no está disponible en este dispositivo. Usa el campo de texto inferior."
                )
                return@post
            }

            try {
                if (speechRecognizer == null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                        setRecognitionListener(createListener())
                    }
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                isListeningActive = true
                speechRecognizer?.startListening(intent)
                callback.onListeningStarted()
            } catch (e: Exception) {
                isListeningActive = false
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                callback.onRecognitionError("No se pudo iniciar el micrófono: ${e.localizedMessage}")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            if (isListeningActive) {
                isListeningActive = false
                try {
                    speechRecognizer?.stopListening()
                } catch (e: Exception) {
                    Log.w(TAG, "Error stopping speech recognizer", e)
                }
            }
        }
    }

    fun cancelListening() {
        mainHandler.post {
            isListeningActive = false
            try {
                speechRecognizer?.cancel()
            } catch (e: Exception) {
                Log.w(TAG, "Error cancelling speech recognizer", e)
            }
        }
    }

    fun speak(text: String) {
        if (text.isBlank()) return
        mainHandler.post {
            if (!isTtsReady) {
                pendingSpeech = text
                return@post
            }
            val utteranceId = UUID.randomUUID().toString()
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }
    }

    fun stopSpeaking() {
        mainHandler.post { stopSpeakingInternal() }
    }

    private fun stopSpeakingInternal() {
        pendingSpeech = null
        try {
            if (tts?.isSpeaking == true) {
                tts?.stop()
                callback.onSpeakingFinished()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed stopping TTS", e)
        }
    }

    fun release() {
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = null
            } catch (e: Exception) {
                Log.w(TAG, "Error destroying SpeechRecognizer", e)
            }
            try {
                tts?.stop()
                tts?.shutdown()
                tts = null
            } catch (e: Exception) {
                Log.w(TAG, "Error shutting down TTS", e)
            }
        }
    }

    private fun createListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            callback.onListeningStarted()
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) {
            // Typical SpeechRecognizer RMS range is -2 dB (silence) to +10 dB (loud speech)
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            callback.onRmsLevel(normalized)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            isListeningActive = false
        }

        override fun onError(error: Int) {
            isListeningActive = false
            val message = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH ->
                    "No alcancé a escucharte con claridad. Intenta hablar de nuevo o escribe tu orden."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                    "No detecté voz. Pulsa el botón lateral cuando quieras hablar."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    "Falta el permiso de micrófono para escucharte."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "Sin conexión para el reconocimiento de voz."
                SpeechRecognizer.ERROR_AUDIO ->
                    "No se pudo capturar audio desde el micrófono."
                else ->
                    "Reconocimiento de voz interrumpido (código $error)."
            }
            callback.onRecognitionError(message)
        }

        override fun onResults(results: Bundle?) {
            isListeningActive = false
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull()?.trim().orEmpty()
            if (best.isNotEmpty()) {
                callback.onFinalTranscript(best)
            } else {
                callback.onRecognitionError("No se detectó texto en el audio.")
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val partial = matches?.firstOrNull()?.trim().orEmpty()
            if (partial.isNotEmpty()) {
                callback.onPartialTranscript(partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
