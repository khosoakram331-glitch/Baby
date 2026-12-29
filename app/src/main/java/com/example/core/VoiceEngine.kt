package com.example.core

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
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class TtsVoiceOption(
    val name: String,
    val displayLabel: String,
    val localeTag: String,
    val isOfflineCapable: Boolean,
    val isLikelyFemale: Boolean
)

class VoiceEngine(private val context: Context) : TextToSpeech.OnInitListener {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var isTtsInitialized = false
    private var hasRetriedLocale = false

    private val _ttsReady = MutableStateFlow(false)
    val ttsReady: StateFlow<Boolean> = _ttsReady.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<TtsVoiceOption>> = _availableVoices.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<Long?>(null)
    val speakingMessageId: StateFlow<Long?> = _speakingMessageId.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceRmsDb = MutableStateFlow(0f)
    val voiceRmsDb: StateFlow<Float> = _voiceRmsDb.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private val _hasOfflineVoiceForUrdu = MutableStateFlow(false)
    val hasOfflineVoiceForUrdu: StateFlow<Boolean> = _hasOfflineVoiceForUrdu.asStateFlow()

    val isSpeechRecognitionAvailable: Boolean
        get() = try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (_: Exception) {
            false
        }

    init {
        mainHandler.post {
            try {
                tts = TextToSpeech(context.applicationContext, this)
            } catch (e: Exception) {
                _voiceError.value = "Text-to-Speech unavailable: ${e.localizedMessage}"
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsInitialized = true
            _ttsReady.value = true
            refreshVoices()
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    _speakingMessageId.value = null
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    _speakingMessageId.value = null
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _isSpeaking.value = false
                    _speakingMessageId.value = null
                }
            })
        } else {
            _ttsReady.value = false
            _voiceError.value = "TTS voice engine initialize nahi ho saka. Settings → TTS Voices mein voice pack check karein."
        }
    }

    fun refreshVoices() {
        val engine = tts ?: return
        val voices = try {
            engine.voices?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }

        val femaleHints = listOf(
            "female", "woman", "sfg", "tpd", "iol", "iob", "samantha", "aria",
            "jenny", "zira", "karen", "moira", "tessa", "veena", "lekha", "heera",
            "en-us-x-tpf", "en-us-x-sfg", "en-gb-x-gba", "en-in-x-enc", "en-in-x-ena",
            "ur-pk-x-urm", "ur-pk-x-cfn", "ur-in-x-urd", "hi-in-x-hia", "hi-in-x-hie", "#female"
        )
        val maleHints = listOf("male", "-x-iom", "-x-rjs", "-x-enc-local", "david", "mark", "rishi")

        val options = voices
            .filter { v ->
                val lang = v.locale.language.lowercase()
                lang == "en" || lang == "ur" || lang == "hi"
            }
            .map { v ->
                val lower = v.name.lowercase()
                val looksFemale = femaleHints.any { lower.contains(it) } ||
                    (!maleHints.any { lower.contains(it) } && !lower.contains("male"))
                val offline = !v.isNetworkConnectionRequired
                val localeName = v.locale.getDisplayName(Locale.ENGLISH)
                val shortCode = v.name.substringAfterLast("-").take(12)
                TtsVoiceOption(
                    name = v.name,
                    displayLabel = "${if (looksFemale) "♀ " else ""}$localeName ($shortCode)${if (offline) " • Offline" else ""}",
                    localeTag = v.locale.toLanguageTag(),
                    isOfflineCapable = offline,
                    isLikelyFemale = looksFemale
                )
            }
            .sortedWith(
                compareByDescending<TtsVoiceOption> { it.isOfflineCapable }
                    .thenByDescending { it.isLikelyFemale }
                    .thenByDescending { it.localeTag.startsWith("ur") }
                    .thenBy { it.displayLabel }
            )
            .take(30)

        _availableVoices.value = options
        _hasOfflineVoiceForUrdu.value = options.any { it.localeTag.startsWith("ur") && it.isOfflineCapable }
    }

    fun speak(
        text: String,
        languageCode: String,
        preferredVoiceName: String,
        rate: Float,
        pitch: Float,
        volume: Float,
        messageId: Long? = null
    ) {
        val engine = tts
        if (!isTtsInitialized || engine == null) {
            _voiceError.value = "Voice engine abhi tayyar ho raha hai ya offline voice pack missing hai."
            return
        }

        // Clean markdown & emojis so female voice sounds natural and friendly
        val cleanText = text
            .replace(Regex("```[\\s\\S]*?```"), " Screen par code example ready hai. ")
            .replace(Regex("[*_`#>]"), "")
            .replace(Regex("https?://\\S+"), "link")
            .replace(Regex("[•▪▸]"), ", ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(1800)

        if (cleanText.isBlank()) return

        mainHandler.post {
            try {
                engine.stop()
                val targetLocale = when (languageCode) {
                    "ur" -> Locale.forLanguageTag("ur-PK")
                    "roman_ur" -> Locale.forLanguageTag("en-IN")
                    else -> Locale.US
                }

                val selected = selectBestFemaleVoice(engine, preferredVoiceName, targetLocale)
                if (selected != null) {
                    engine.voice = selected
                } else {
                    val res = engine.setLanguage(targetLocale)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.US)
                    }
                }

                engine.setSpeechRate(rate.coerceIn(0.5f, 1.8f))
                engine.setPitch(pitch.coerceIn(0.75f, 1.45f))

                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0.1f, 1.0f))
                }

                val utteranceId = UUID.randomUUID().toString()
                _speakingMessageId.value = messageId
                _isSpeaking.value = true
                val result = engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                if (result == TextToSpeech.ERROR) {
                    _isSpeaking.value = false
                    _speakingMessageId.value = null
                    _voiceError.value = "Awaaz play nahi ho saki. Settings → TTS Voices check karein."
                }
            } catch (e: Exception) {
                _isSpeaking.value = false
                _speakingMessageId.value = null
                _voiceError.value = "Speech error: ${e.localizedMessage}"
            }
        }
    }

    private fun selectBestFemaleVoice(
        engine: TextToSpeech,
        preferredVoiceName: String,
        targetLocale: Locale
    ): Voice? {
        val voices = try {
            engine.voices ?: return null
        } catch (_: Exception) {
            return null
        }

        if (preferredVoiceName.isNotBlank()) {
            voices.firstOrNull { it.name == preferredVoiceName }?.let { return it }
        }

        val matchingLocale = voices.filter {
            it.locale.language.equals(targetLocale.language, ignoreCase = true)
        }
        val pool = if (matchingLocale.isNotEmpty()) matchingLocale else voices.filter {
            it.locale.language.equals("en", ignoreCase = true)
        }
        if (pool.isEmpty()) return null

        val femaleHints = listOf("female", "woman", "sfg", "tpf", "gba", "heera", "veena", "lekha", "aria", "jenny", "samantha", "hia", "hie")
        return pool.sortedWith(
            compareByDescending<Voice> { !it.isNetworkConnectionRequired }
                .thenByDescending { v -> femaleHints.any { v.name.lowercase().contains(it) } }
                .thenByDescending { it.quality }
        ).firstOrNull()
    }

    fun stopSpeaking() {
        mainHandler.post {
            try {
                tts?.stop()
            } catch (_: Exception) {
            }
            _isSpeaking.value = false
            _speakingMessageId.value = null
        }
    }

    fun startListening(
        languageCode: String,
        preferOffline: Boolean,
        onFinalResult: (String) -> Unit
    ) {
        hasRetriedLocale = false
        startListeningInternal(languageCode, preferOffline, onFinalResult)
    }

    private fun startListeningInternal(
        languageCode: String,
        preferOffline: Boolean,
        onFinalResult: (String) -> Unit
    ) {
        mainHandler.post {
            _voiceError.value = null
            _partialTranscript.value = ""

            if (!isSpeechRecognitionAvailable) {
                _voiceError.value = "Phone mein Speech Recognition service nahi mili. Settings → Voice Input check karein ya text likh kar baat karein."
                return@post
            }

            stopSpeakingNow()
            destroyRecognizerNow()

            try {
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
                speechRecognizer = recognizer
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                    }

                    override fun onBeginningOfSpeech() {
                        _isListening.value = true
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        _voiceRmsDb.value = rmsdB.coerceIn(0f, 12f) / 12f
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _voiceRmsDb.value = 0f
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _voiceRmsDb.value = 0f
                        _partialTranscript.value = ""
                        destroyRecognizerLater()

                        // Automatic graceful retry with English fallback if Urdu offline pack is missing
                        if (!hasRetriedLocale &&
                            (error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ||
                                error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED) &&
                            languageCode != "en"
                        ) {
                            hasRetriedLocale = true
                            startListeningInternal("en", preferOffline, onFinalResult)
                            return
                        }

                        val msg = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Mic audio issue aa gaya. Doosri recording app band karke try karein."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mic permission chahiye taake main aapki awaaz sun sakoon."
                            SpeechRecognizer.ERROR_NO_MATCH -> "Yaar, awaaz saaf nahi sunayi di — phir se bolo na!"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Kuch sunayi nahi diya. Jab ready ho, mic tap karke bolo."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Bina internet bolne ke liye offline voice pack download kar lo (Settings → Voice Input)."
                            SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE, SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ->
                                "Ye offline language pack phone mein install nahi hai. Settings → Voice Input se download karein."
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice engine thoda busy hai. Ek second baad try karein."
                            SpeechRecognizer.ERROR_CLIENT -> null
                            else -> "Voice input abhi available nahi (code $error). Type karke bhi baat kar sakte ho!"
                        }
                        if (msg != null) _voiceError.value = msg
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _voiceRmsDb.value = 0f
                        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        _partialTranscript.value = ""
                        destroyRecognizerLater()
                        if (text.isNotBlank()) {
                            onFinalResult(text)
                        } else {
                            _voiceError.value = "Mujhe alfaz samajh nahi aaye, ek baar phir bolo."
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _partialTranscript.value = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val localeTag = when (languageCode) {
                    "ur" -> "ur-PK"
                    "roman_ur" -> "en-PK"
                    else -> "en-US"
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1700L)
                }

                _isListening.value = true
                recognizer.startListening(intent)
            } catch (_: SecurityException) {
                _isListening.value = false
                _voiceError.value = "Microphone permission allow nahi ki gayi."
            } catch (e: Exception) {
                _isListening.value = false
                _voiceError.value = "Voice listening start nahi hui: ${e.localizedMessage}"
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            destroyRecognizerNow()
            _isListening.value = false
            _voiceRmsDb.value = 0f
            _partialTranscript.value = ""
        }
    }

    private fun stopSpeakingNow() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
        _speakingMessageId.value = null
    }

    private fun destroyRecognizerLater() {
        mainHandler.postDelayed({ destroyRecognizerNow() }, 120L)
    }

    private fun destroyRecognizerNow() {
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    fun clearError() {
        _voiceError.value = null
    }

    fun release() {
        mainHandler.post {
            destroyRecognizerNow()
            stopSpeakingNow()
            try {
                tts?.shutdown()
            } catch (_: Exception) {
            }
            tts = null
            _isListening.value = false
            _voiceRmsDb.value = 0f
            _partialTranscript.value = ""
        }
    }
}
