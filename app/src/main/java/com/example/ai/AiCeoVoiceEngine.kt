package com.example.ai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import java.util.UUID

private const val VOICE_TAG = "AiCeoVoiceEngine"

enum class VoiceSupportMode {
    NEPALI,
    HINDI_DEVANAGARI_FALLBACK,
    ENGLISH_FALLBACK,
    UNAVAILABLE
}

/**
 * Handles natural phone-call style Nepali/English Text-to-Speech (sentence-by-sentence
 * streaming playback) and SpeechRecognizer voice input with safe emulator fallbacks.
 */
class AiCeoVoiceEngine(
    private val context: Context,
    private val onSpeakingChanged: (Boolean) -> Unit,
    private val onPartialTranscript: (String) -> Unit,
    private val onFinalTranscript: (String) -> Unit,
    private val onListeningChanged: (Boolean) -> Unit,
    private val onVoiceError: (String) -> Unit
) {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var isMutedSpeaker = false
    private var speechBuffer = StringBuilder()
    private var activeLanguageNepali = true
    private var activeUtteranceCount = 0

    var voiceSupportMode: VoiceSupportMode = VoiceSupportMode.UNAVAILABLE
        private set

    fun initTts(preferNepali: Boolean, onReady: (VoiceSupportMode) -> Unit = {}) {
        activeLanguageNepali = preferNepali
        if (tts != null && ttsReady) {
            val mode = applyTtsLocale(preferNepali)
            onReady(mode)
            return
        }
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    tts?.setSpeechRate(0.98f)
                    tts?.setPitch(1.0f)
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            onSpeakingChanged(true)
                        }

                        override fun onDone(utteranceId: String?) {
                            activeUtteranceCount = (activeUtteranceCount - 1).coerceAtLeast(0)
                            if (activeUtteranceCount == 0) {
                                onSpeakingChanged(false)
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            activeUtteranceCount = (activeUtteranceCount - 1).coerceAtLeast(0)
                            if (activeUtteranceCount == 0) {
                                onSpeakingChanged(false)
                            }
                        }
                    })
                    val mode = applyTtsLocale(preferNepali)
                    onReady(mode)
                } else {
                    ttsReady = false
                    voiceSupportMode = VoiceSupportMode.UNAVAILABLE
                    onReady(VoiceSupportMode.UNAVAILABLE)
                }
            }
        } catch (e: Exception) {
            Log.w(VOICE_TAG, "TTS init failed", e)
            voiceSupportMode = VoiceSupportMode.UNAVAILABLE
            onReady(VoiceSupportMode.UNAVAILABLE)
        }
    }

    fun setLanguage(preferNepali: Boolean): VoiceSupportMode {
        activeLanguageNepali = preferNepali
        return if (ttsReady) applyTtsLocale(preferNepali) else voiceSupportMode
    }

    private fun applyTtsLocale(preferNepali: Boolean): VoiceSupportMode {
        val engine = tts ?: return VoiceSupportMode.UNAVAILABLE
        return if (preferNepali) {
            val neLocale = Locale("ne", "NP")
            val neResult = runCatching { engine.isLanguageAvailable(neLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (neResult >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = neLocale
                voiceSupportMode = VoiceSupportMode.NEPALI
                VoiceSupportMode.NEPALI
            } else {
                // Devanagari script is spoken cleanly by hi-IN TTS when ne-NP pack isn't installed.
                val hiLocale = Locale("hi", "IN")
                val hiResult = runCatching { engine.isLanguageAvailable(hiLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                if (hiResult >= TextToSpeech.LANG_AVAILABLE) {
                    engine.language = hiLocale
                    voiceSupportMode = VoiceSupportMode.HINDI_DEVANAGARI_FALLBACK
                    VoiceSupportMode.HINDI_DEVANAGARI_FALLBACK
                } else {
                    engine.language = Locale.US
                    voiceSupportMode = VoiceSupportMode.ENGLISH_FALLBACK
                    VoiceSupportMode.ENGLISH_FALLBACK
                }
            }
        } else {
            engine.language = Locale.US
            voiceSupportMode = VoiceSupportMode.ENGLISH_FALLBACK
            VoiceSupportMode.ENGLISH_FALLBACK
        }
    }

    fun setSpeakerMuted(muted: Boolean) {
        isMutedSpeaker = muted
        if (muted) stopSpeaking()
    }

    fun resetStreamingBuffer() {
        speechBuffer.setLength(0)
    }

    /**
     * Feeds streamed AI text and speaks complete sentences immediately for low-latency voice calls.
     */
    fun feedStreamingDelta(fullTextSoFar: String) {
        if (isMutedSpeaker || !ttsReady) return
        val consumedLen = speechBuffer.length
        if (fullTextSoFar.length <= consumedLen) return
        val tail = fullTextSoFar.substring(consumedLen)
        val boundaryIndex = tail.indexOfLast { it == '।' || it == '.' || it == '?' || it == '!' || it == '\n' }
        if (boundaryIndex >= 0) {
            val chunk = tail.substring(0, boundaryIndex + 1)
            speechBuffer.append(chunk)
            val cleaned = cleanForSpeech(chunk)
            if (cleaned.isNotBlank()) {
                enqueueSentence(cleaned, flush = false)
            }
        }
    }

    fun flushStreamingRemainder(fullText: String) {
        if (isMutedSpeaker || !ttsReady) return
        val consumedLen = speechBuffer.length
        if (fullText.length > consumedLen) {
            val remainder = fullText.substring(consumedLen)
            speechBuffer.append(remainder)
            val cleaned = cleanForSpeech(remainder)
            if (cleaned.isNotBlank()) {
                enqueueSentence(cleaned, flush = false)
            }
        }
    }

    fun speakAll(text: String) {
        if (isMutedSpeaker || !ttsReady) return
        stopSpeaking()
        val cleaned = cleanForSpeech(text)
        if (cleaned.isBlank()) return
        val sentences = cleaned.split(Regex("(?<=[।.?!\\n])\\s+")).filter { it.isNotBlank() }
        if (sentences.isEmpty()) {
            enqueueSentence(cleaned, flush = true)
        } else {
            sentences.forEachIndexed { idx, sentence ->
                enqueueSentence(sentence, flush = idx == 0)
            }
        }
    }

    private fun enqueueSentence(sentence: String, flush: Boolean) {
        val engine = tts ?: return
        if (flush) activeUtteranceCount = 0
        activeUtteranceCount += 1
        val queueMode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val utteranceId = UUID.randomUUID().toString()
        runCatching {
            engine.speak(sentence, queueMode, null, utteranceId)
        }.onFailure { err ->
            activeUtteranceCount = (activeUtteranceCount - 1).coerceAtLeast(0)
            Log.w(VOICE_TAG, "TTS speak failed", err)
            if (activeUtteranceCount == 0) onSpeakingChanged(false)
        }
    }

    fun stopSpeaking() {
        activeUtteranceCount = 0
        runCatching { tts?.stop() }
        onSpeakingChanged(false)
    }

    fun canUseSpeechRecognition(): Boolean =
        runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)

    fun startListening(preferNepali: Boolean) {
        if (!canUseSpeechRecognition()) {
            onVoiceError("Voice input unavailable on this device. Type below to talk to AI CEO.")
            return
        }
        stopSpeaking()
        stopListening()
        try {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        onListeningChanged(true)
                    }

                    override fun onBeginningOfSpeech() = Unit
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        onListeningChanged(false)
                    }

                    override fun onError(error: Int) {
                        onListeningChanged(false)
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH ->
                                if (preferNepali) "केही सुनिएन। फेरि बोल्नुहोस् वा तल टाइप गर्नुहोस्।" else "Didn't catch that. Tap mic to retry."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                if (preferNepali) "आवाज आएन। माइक थिचेर बोल्नुहोस्।" else "No speech heard. Tap mic to speak."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                "Microphone permission required for voice call."
                            else -> "Voice input error ($error). You can also type below."
                        }
                        onVoiceError(msg)
                    }

                    override fun onResults(results: Bundle?) {
                        onListeningChanged(false)
                        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (text.isNotBlank()) {
                            onFinalTranscript(text)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotBlank()) onPartialTranscript(partial)
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (preferNepali) "ne-NP" else "en-US")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, if (preferNepali) "ne-NP" else "en-US")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            onListeningChanged(false)
            Log.w(VOICE_TAG, "SpeechRecognizer start failed", e)
            onVoiceError("Could not start mic. Please type your message below.")
        }
    }

    fun stopListening() {
        runCatching { speechRecognizer?.stopListening() }
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
        onListeningChanged(false)
    }

    fun openTtsInstallSettings() {
        runCatching {
            val intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun release() {
        stopListening()
        stopSpeaking()
        runCatching { tts?.shutdown() }
        tts = null
        ttsReady = false
    }

    private fun cleanForSpeech(raw: String): String =
        raw.replace(Regex("[*_`#~]+"), "")
            .replace("•", "")
            .replace("₹", " रुपैयाँ ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
