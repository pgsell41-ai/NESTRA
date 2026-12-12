package com.example.nestra.search

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class VoiceSearchState {
    data object Idle : VoiceSearchState()
    data object Listening : VoiceSearchState()
    data class Result(val transcript: String) : VoiceSearchState()
    data class Unavailable(val message: String) : VoiceSearchState()
}

data class VoiceCapability(
    val isRecognitionAvailable: Boolean,
    val isOnDeviceOfflineSupported: Boolean
)

class VoiceSearchManager(private val context: Context) {

    private val _state = MutableStateFlow<VoiceSearchState>(VoiceSearchState.Idle)
    val state: StateFlow<VoiceSearchState> = _state.asStateFlow()

    private var recognizer: SpeechRecognizer? = null

    fun checkCapabilities(): VoiceCapability {
        val available = SpeechRecognizer.isRecognitionAvailable(context)
        val onDevice = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        } else {
            false
        }
        return VoiceCapability(
            isRecognitionAvailable = available,
            isOnDeviceOfflineSupported = onDevice
        )
    }

    fun startListening(languageTag: String = "en-IN") {
        val capability = checkCapabilities()
        if (!capability.isRecognitionAvailable && !capability.isOnDeviceOfflineSupported) {
            _state.value = VoiceSearchState.Unavailable(
                "Offline speech recognition is not installed on this device. You can still type queries like \"Where is my passport?\" or \"Mera charger kahan hai?\"."
            )
            return
        }

        stopListening()

        val activeRecognizer = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && capability.isOnDeviceOfflineSupported) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }
        }.getOrNull()

        if (activeRecognizer == null) {
            _state.value = VoiceSearchState.Unavailable(
                "Could not initialize device speech recognizer. Manual text search remains ready."
            )
            return
        }

        recognizer = activeRecognizer
        activeRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = VoiceSearchState.Listening
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Offline voice language pack is missing on this device. Please install offline speech data in Android settings or use text search."
                    SpeechRecognizer.ERROR_NO_MATCH ->
                        "Didn't catch that. Try speaking clearly or type your query."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        "Microphone permission is required for voice search."
                    else ->
                        "Voice search unavailable right now (code $error). Manual search is ready."
                }
                _state.value = VoiceSearchState.Unavailable(msg)
                destroyRecognizer()
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val top = matches?.firstOrNull()?.trim().orEmpty()
                if (top.isNotEmpty()) {
                    _state.value = VoiceSearchState.Result(top)
                } else {
                    _state.value = VoiceSearchState.Unavailable("No speech recognized. Please try again.")
                }
                destroyRecognizer()
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        _state.value = VoiceSearchState.Listening
        runCatching {
            activeRecognizer.startListening(intent)
        }.onFailure {
            _state.value = VoiceSearchState.Unavailable(
                "Offline voice input is not available on this device. Use manual search instead."
            )
            destroyRecognizer()
        }
    }

    fun stopListening() {
        runCatching { recognizer?.stopListening() }
        destroyRecognizer()
        if (_state.value is VoiceSearchState.Listening) {
            _state.value = VoiceSearchState.Idle
        }
    }

    fun resetState() {
        _state.value = VoiceSearchState.Idle
    }

    private fun destroyRecognizer() {
        runCatching { recognizer?.destroy() }
        recognizer = null
    }
}
