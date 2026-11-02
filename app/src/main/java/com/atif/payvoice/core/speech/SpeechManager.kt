package com.atif.payvoice.core.speech

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentLinkedQueue

interface TextToSpeechEngine {
    fun setLanguage(loc: Locale): Int
    fun setSpeechRate(rate: Float): Int
    fun speak(text: CharSequence, queueMode: Int, params: Bundle?, utteranceId: String): Int
    fun stop(): Int
    fun shutdown()
    fun getVoices(): Set<Voice>? = null
    fun setVoice(voice: Voice): Int = TextToSpeech.SUCCESS
    fun setPitch(pitch: Float): Int = TextToSpeech.SUCCESS
}

interface ChimePlayer {
    fun playChime()
}

class AndroidChimePlayer : ChimePlayer {
    override fun playChime() {
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 180)
            Handler(Looper.getMainLooper()).postDelayed({
                try {
                    toneGen.release()
                } catch (_: Throwable) {}
            }, 250)
        } catch (_: Throwable) {
            // Audio hardware not available (e.g. JVM unit test runner or headless environment)
        }
    }
}

internal class AndroidTextToSpeechEngine(
    private val tts: TextToSpeech
) : TextToSpeechEngine {
    override fun setLanguage(loc: Locale): Int = tts.setLanguage(loc)
    override fun setSpeechRate(rate: Float): Int = tts.setSpeechRate(rate)
    override fun speak(text: CharSequence, queueMode: Int, params: Bundle?, utteranceId: String): Int =
        tts.speak(text, queueMode, params, utteranceId)
    override fun stop(): Int = tts.stop()
    override fun shutdown() = tts.shutdown()
    override fun getVoices(): Set<Voice>? = try { tts.voices } catch (_: Throwable) { null }
    override fun setVoice(voice: Voice): Int = try { tts.setVoice(voice) } catch (_: Throwable) { TextToSpeech.ERROR }
    override fun setPitch(pitch: Float): Int = try { tts.setPitch(pitch) } catch (_: Throwable) { TextToSpeech.ERROR }
}

class SpeechManager internal constructor(
    private val context: Context?,
    private val chimePlayer: ChimePlayer? = null,
    private val engineFactory: ((Context?, TextToSpeech.OnInitListener) -> TextToSpeechEngine)? = null
) : TextToSpeech.OnInitListener {

    constructor(context: Context) : this(
        context = context,
        chimePlayer = AndroidChimePlayer(),
        engineFactory = null
    )

    private val lock = Any()
    private var tts: TextToSpeechEngine? = null

    @Volatile
    private var _isReady: Boolean = false
    val isReady: Boolean
        get() = _isReady

    private val pendingAnnouncements = ConcurrentLinkedQueue<PendingAnnouncement>()

    private data class PendingAnnouncement(val text: String, val rate: Float, val playChime: Boolean)

    fun initialize() {
        synchronized(lock) {
            if (tts == null) {
                tts = engineFactory?.invoke(context, this)
                    ?: run {
                        val nonNullContext = checkNotNull(context) {
                            "Context must not be null when using default TextToSpeech engine"
                        }
                        val appContext = nonNullContext.applicationContext ?: nonNullContext
                        val preferredEngine = findPreferredEnginePackage(appContext)
                        val ttsInstance = if (preferredEngine != null) {
                            TextToSpeech(appContext, this, preferredEngine)
                        } else {
                            TextToSpeech(appContext, this)
                        }
                        AndroidTextToSpeechEngine(ttsInstance)
                    }
            }
        }
    }

    override fun onInit(status: Int) {
        synchronized(lock) {
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts
                if (engine != null) {
                    var selectedLocale = INDIAN_ENGLISH
                    var langResult = engine.setLanguage(INDIAN_ENGLISH)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        selectedLocale = Locale.ENGLISH
                        langResult = engine.setLanguage(Locale.ENGLISH)
                    }
                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        selectedLocale = Locale.US
                        langResult = engine.setLanguage(Locale.US)
                    }

                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        logError(TAG, "Language not supported or missing data: $langResult")
                        _isReady = false
                    } else {
                        _isReady = true
                        logDebug(TAG, "TextToSpeech initialized with locale: $selectedLocale")
                        trySelectBestVoice(engine, selectedLocale)
                        drainPendingAnnouncements()
                    }
                } else {
                    _isReady = false
                }
            } else {
                logError(TAG, "TextToSpeech init failed with status: $status")
                _isReady = false
            }
        }
    }

    fun announce(text: String, rate: Float = 1.0f, playChime: Boolean = true) {
        synchronized(lock) {
            if (_isReady && tts != null) {
                speakInternal(text, rate, playChime)
            } else {
                logDebug(TAG, "TTS not ready yet, queuing announcement: $text")
                pendingAnnouncements.offer(PendingAnnouncement(text, rate, playChime))
                if (tts == null) {
                    initialize()
                }
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            pendingAnnouncements.clear()
            try {
                tts?.stop()
            } catch (e: Exception) {
                logError(TAG, "Error stopping TTS", e)
            }
        }
    }

    fun shutdown() {
        synchronized(lock) {
            _isReady = false
            pendingAnnouncements.clear()
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (e: Exception) {
                logError(TAG, "Error shutting down TTS", e)
            } finally {
                tts = null
            }
        }
    }

    private fun drainPendingAnnouncements() {
        while (pendingAnnouncements.isNotEmpty()) {
            val pending = pendingAnnouncements.poll() ?: break
            speakInternal(pending.text, pending.rate, pending.playChime)
        }
    }

    private fun speakInternal(text: String, rate: Float, playChime: Boolean) {
        val engine = tts ?: return
        try {
            if (playChime) {
                chimePlayer?.playChime()
            }

            engine.setSpeechRate(rate)

            val params = Bundle().apply {
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }

            val utteranceId = UUID.randomUUID().toString()
            engine.speak(text, TextToSpeech.QUEUE_ADD, params, utteranceId)
        } catch (e: Exception) {
            logError(TAG, "Failed to speak announcement: $text", e)
        }
    }

    private fun trySelectBestVoice(engine: TextToSpeechEngine, targetLocale: Locale) {
        try {
            val voices = engine.getVoices() ?: return
            val matchingVoices = voices.filter { voice ->
                voice.locale.language.equals(targetLocale.language, ignoreCase = true) &&
                    (voice.locale.country.isEmpty() || voice.locale.country.equals(targetLocale.country, ignoreCase = true))
            }
            if (matchingVoices.isEmpty()) return

            val bestVoice = matchingVoices.maxByOrNull { voice ->
                var score = 0
                val name = voice.name.lowercase(Locale.ROOT)
                if (!voice.isNetworkConnectionRequired) score += 50
                if (name.contains("en-in") || name.contains("india")) score += 30
                if (name.contains("neural") || name.contains("high") || name.contains("natural")) score += 20
                if (voice.quality >= Voice.QUALITY_HIGH) score += 20
                if (name.contains("local")) score += 10
                if (voice.quality == Voice.QUALITY_LOW || name.contains("low")) score -= 30
                score
            }
            if (bestVoice != null) {
                engine.setVoice(bestVoice)
                logDebug(TAG, "Selected natural voice: ${bestVoice.name}")
            }
        } catch (e: Throwable) {
            logDebug(TAG, "Voice selection not supported or failed: ${e.message}")
        }
    }

    private fun findPreferredEnginePackage(context: Context): String? {
        return try {
            val pm = context.packageManager
            pm.getPackageInfo(GOOGLE_TTS_ENGINE_PACKAGE, 0)
            GOOGLE_TTS_ENGINE_PACKAGE
        } catch (_: Throwable) {
            null
        }
    }

    private fun logDebug(tag: String, msg: String) {
        try {
            Log.d(tag, msg)
        } catch (_: Throwable) {
            // Android Log not available on JVM unit test runner
        }
    }

    private fun logError(tag: String, msg: String, tr: Throwable? = null) {
        try {
            if (tr != null) Log.e(tag, msg, tr) else Log.e(tag, msg)
        } catch (_: Throwable) {
            // Android Log not available on JVM unit test runner
        }
    }

    companion object {
        private const val TAG = "SpeechManager"
        const val GOOGLE_TTS_ENGINE_PACKAGE = "com.google.android.tts"
        val INDIAN_ENGLISH: Locale = Locale.forLanguageTag("en-IN")
    }
}
