package com.atif.payvoice.core.speech

import android.os.Bundle
import android.speech.tts.TextToSpeech
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class SpeechManagerTest {

    private class FakeChimePlayer : ChimePlayer {
        var chimeCount = 0
        override fun playChime() {
            chimeCount++
        }
    }

    private class FakeTextToSpeechEngine(
        var languageStatus: Int = TextToSpeech.LANG_AVAILABLE
    ) : TextToSpeechEngine {
        val spokenItems = mutableListOf<SpokenItem>()
        var configuredRate: Float = 1.0f
        var stopped = false
        var shutDown = false
        val setLanguages = mutableListOf<Locale>()

        data class SpokenItem(
            val text: CharSequence,
            val queueMode: Int,
            val params: Bundle?,
            val utteranceId: String,
            val rate: Float
        )

        override fun setLanguage(loc: Locale): Int {
            setLanguages.add(loc)
            return languageStatus
        }

        override fun setSpeechRate(rate: Float): Int {
            configuredRate = rate
            return TextToSpeech.SUCCESS
        }

        override fun speak(text: CharSequence, queueMode: Int, params: Bundle?, utteranceId: String): Int {
            spokenItems.add(SpokenItem(text, queueMode, params, utteranceId, configuredRate))
            return TextToSpeech.SUCCESS
        }

        override fun stop(): Int {
            stopped = true
            return TextToSpeech.SUCCESS
        }

        override fun shutdown() {
            shutDown = true
        }
    }

    @Test
    fun `initial state is not ready`() {
        val fakeEngine = FakeTextToSpeechEngine()
        val manager = SpeechManager(context = null, chimePlayer = null) { _, _ -> fakeEngine }

        assertFalse(manager.isReady)
    }

    @Test
    fun `successful onInit sets isReady to true and selects Indian English first`() {
        val fakeEngine = FakeTextToSpeechEngine()
        val manager = SpeechManager(context = null, chimePlayer = null) { _, _ -> fakeEngine }

        manager.initialize()
        manager.onInit(TextToSpeech.SUCCESS)

        assertTrue(manager.isReady)
        assertEquals(SpeechManager.INDIAN_ENGLISH, fakeEngine.setLanguages.first())
    }

    @Test
    fun `failed onInit status sets isReady to false`() {
        val fakeEngine = FakeTextToSpeechEngine()
        val manager = SpeechManager(context = null, chimePlayer = null) { _, _ -> fakeEngine }

        manager.initialize()
        manager.onInit(TextToSpeech.ERROR)

        assertFalse(manager.isReady)
    }

    @Test
    fun `unsupported language falls back through chain and sets isReady to false if all fail`() {
        val fakeEngine = FakeTextToSpeechEngine(languageStatus = TextToSpeech.LANG_NOT_SUPPORTED)
        val manager = SpeechManager(context = null, chimePlayer = null) { _, _ -> fakeEngine }

        manager.initialize()
        manager.onInit(TextToSpeech.SUCCESS)

        assertFalse(manager.isReady)
        assertTrue(fakeEngine.setLanguages.contains(SpeechManager.INDIAN_ENGLISH))
        assertTrue(fakeEngine.setLanguages.contains(Locale.ENGLISH))
        assertTrue(fakeEngine.setLanguages.contains(Locale.US))
    }

    @Test
    fun `announcements queued before onInit are drained once ready`() {
        val fakeEngine = FakeTextToSpeechEngine()
        val fakeChime = FakeChimePlayer()
        val manager = SpeechManager(context = null, chimePlayer = fakeChime) { _, _ -> fakeEngine }

        manager.initialize()
        manager.announce("Pending one", 1.0f)
        manager.announce("Pending two", 1.5f)

        assertEquals(0, fakeEngine.spokenItems.size)
        assertEquals(0, fakeChime.chimeCount)

        manager.onInit(TextToSpeech.SUCCESS)

        assertEquals(2, fakeEngine.spokenItems.size)
        assertEquals(2, fakeChime.chimeCount)
        assertEquals("Pending one", fakeEngine.spokenItems[0].text.toString())
        assertEquals(1.0f, fakeEngine.spokenItems[0].rate)
        assertEquals(TextToSpeech.QUEUE_ADD, fakeEngine.spokenItems[0].queueMode)

        assertEquals("Pending two", fakeEngine.spokenItems[1].text.toString())
        assertEquals(1.5f, fakeEngine.spokenItems[1].rate)
        assertEquals(TextToSpeech.QUEUE_ADD, fakeEngine.spokenItems[1].queueMode)
    }

    @Test
    fun `announce speaks immediately if ready and plays chime`() {
        val fakeEngine = FakeTextToSpeechEngine()
        val fakeChime = FakeChimePlayer()
        val manager = SpeechManager(context = null, chimePlayer = fakeChime) { _, _ -> fakeEngine }

        manager.initialize()
        manager.onInit(TextToSpeech.SUCCESS)

        manager.announce("Immediate payment", 1.25f, playChime = true)

        assertEquals(1, fakeEngine.spokenItems.size)
        assertEquals(1, fakeChime.chimeCount)
        assertEquals("Immediate payment", fakeEngine.spokenItems[0].text.toString())
        assertEquals(1.25f, fakeEngine.spokenItems[0].rate)
        assertEquals(TextToSpeech.QUEUE_ADD, fakeEngine.spokenItems[0].queueMode)
    }

    @Test
    fun `announce with playChime false does not trigger chime player`() {
        val fakeEngine = FakeTextToSpeechEngine()
        val fakeChime = FakeChimePlayer()
        val manager = SpeechManager(context = null, chimePlayer = fakeChime) { _, _ -> fakeEngine }

        manager.initialize()
        manager.onInit(TextToSpeech.SUCCESS)

        manager.announce("Silent alert", 1.0f, playChime = false)

        assertEquals(1, fakeEngine.spokenItems.size)
        assertEquals(0, fakeChime.chimeCount)
    }

    @Test
    fun `stop clears pending queue and stops engine`() {
        val fakeEngine = FakeTextToSpeechEngine()
        val manager = SpeechManager(context = null, chimePlayer = null) { _, _ -> fakeEngine }

        manager.initialize()
        manager.announce("Not yet ready")

        manager.stop()
        assertTrue(fakeEngine.stopped)

        // Completing onInit should not drain cleared queue
        manager.onInit(TextToSpeech.SUCCESS)
        assertEquals(0, fakeEngine.spokenItems.size)
    }

    @Test
    fun `shutdown stops and releases engine and sets isReady to false`() {
        val fakeEngine = FakeTextToSpeechEngine()
        val manager = SpeechManager(context = null, chimePlayer = null) { _, _ -> fakeEngine }

        manager.initialize()
        manager.onInit(TextToSpeech.SUCCESS)
        assertTrue(manager.isReady)

        manager.shutdown()
        assertFalse(manager.isReady)
        assertTrue(fakeEngine.stopped)
        assertTrue(fakeEngine.shutDown)
    }
}
