package com.atif.payvoice.core.speech

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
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
}

class SpeechManager internal constructor(
    private val context: Context?,
    private val engineFactory: ((Context?, TextToSpeech.OnInitListener) -> TextToSpeechEngine)?
) : TextToSpeech.OnInitListener {

    constructor(context: Context) : this(context, null)

    private val lock = Any()
    private var tts: TextToSpeechEngine? = null

    @Volatile
    private var _isReady: Boolean = false
    val isReady: Boolean
        get() = _isReady

    private val pendingAnnouncements = ConcurrentLinkedQueue<PendingAnnouncement>()

    private data class PendingAnnouncement(val text: String, val rate: Float)

    fun initialize() {
        synchronized(lock) {
            if (tts == null) {
                tts = engineFactory?.invoke(context, this)
                    ?: run {
                        val nonNullContext = checkNotNull(context) {
                            "Context must not be null when using default TextToSpeech engine"
                        }
                        val appContext = nonNullContext.applicationContext ?: nonNullContext
                        AndroidTextToSpeechEngine(TextToSpeech(appContext, this))
                    }
            }
        }
    }

    override fun onInit(status: Int) {
        synchronized(lock) {
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts
                if (engine != null) {
                    var langResult = engine.setLanguage(Locale.US)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        langResult = engine.setLanguage(Locale.ENGLISH)
                    }

                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        logError(TAG, "Language not supported or missing data: $langResult")
                        _isReady = false
                    } else {
                        _isReady = true
                        logDebug(TAG, "TextToSpeech initialized successfully")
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

    fun announce(text: String, rate: Float = 1.0f) {
        synchronized(lock) {
            if (_isReady && tts != null) {
                speakInternal(text, rate)
            } else {
                logDebug(TAG, "TTS not ready yet, queuing announcement: $text")
                pendingAnnouncements.offer(PendingAnnouncement(text, rate))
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
            speakInternal(pending.text, pending.rate)
        }
    }

    private fun speakInternal(text: String, rate: Float) {
        val engine = tts ?: return
        try {
            engine.setSpeechRate(rate)
            val utteranceId = UUID.randomUUID().toString()
            engine.speak(text, TextToSpeech.QUEUE_ADD, null, utteranceId)
        } catch (e: Exception) {
            logError(TAG, "Failed to speak announcement: $text", e)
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
    }
}
