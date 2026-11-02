package com.atif.payvoice.presentation.settings

import android.app.Application
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.atif.payvoice.core.speech.SpeechManager
import com.atif.payvoice.core.speech.TextToSpeechEngine
import com.atif.payvoice.data.local.SettingsLocalStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()

    private class FakeTextToSpeechEngine : TextToSpeechEngine {
        val spokenItems = mutableListOf<SpokenItem>()
        var configuredRate: Float = 1.0f

        data class SpokenItem(
            val text: CharSequence,
            val queueMode: Int,
            val params: Bundle?,
            val utteranceId: String,
            val rate: Float
        )

        override fun setLanguage(loc: Locale): Int = TextToSpeech.SUCCESS

        override fun setSpeechRate(rate: Float): Int {
            configuredRate = rate
            return TextToSpeech.SUCCESS
        }

        override fun speak(
            text: CharSequence,
            queueMode: Int,
            params: Bundle?,
            utteranceId: String
        ): Int {
            spokenItems.add(SpokenItem(text, queueMode, params, utteranceId, configuredRate))
            return TextToSpeech.SUCCESS
        }

        override fun stop(): Int = TextToSpeech.SUCCESS

        override fun shutdown() {}
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createSettingsStorage(scope: CoroutineScope): SettingsLocalStorage {
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { tempFolder.newFile("test_settings_${System.nanoTime()}.preferences_pb") }
        )
        return SettingsLocalStorage(testDataStore)
    }

    private fun createSpeechManager(fakeEngine: FakeTextToSpeechEngine): SpeechManager {
        val manager = SpeechManager(null) { _, _ -> fakeEngine }
        manager.initialize()
        manager.onInit(TextToSpeech.SUCCESS)
        return manager
    }

    @Test
    fun `initial uiState has default settings and reflects granted access`() = runTest {
        val settings = createSettingsStorage(backgroundScope)
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createSpeechManager(fakeEngine)

        val viewModel = SettingsViewModel(
            settingsStorage = settings,
            speechManager = speechManager,
            accessChecker = { true }
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.voiceEnabled)
        assertTrue(state.includeSenderName)
        assertTrue(state.includeAmount)
        assertEquals(1.0f, state.speechRate, 0.001f)
        assertTrue(state.notificationAccessEnabled)
    }

    @Test
    fun `initial uiState reflects missing notification access`() = runTest {
        val settings = createSettingsStorage(backgroundScope)
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createSpeechManager(fakeEngine)

        val viewModel = SettingsViewModel(
            settingsStorage = settings,
            speechManager = speechManager,
            accessChecker = { false }
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.notificationAccessEnabled)
    }

    @Test
    fun `setVoiceEnabled updates uiState and persists to storage`() = runTest {
        val settings = createSettingsStorage(backgroundScope)
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createSpeechManager(fakeEngine)

        val viewModel = SettingsViewModel(
            settingsStorage = settings,
            speechManager = speechManager,
            accessChecker = { true }
        )
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.voiceEnabled)

        viewModel.setVoiceEnabled(false).join()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.voiceEnabled)
        assertFalse(settings.voiceEnabled.first())

        viewModel.setVoiceEnabled(true).join()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.voiceEnabled)
        assertTrue(settings.voiceEnabled.first())
    }

    @Test
    fun `setIncludeSenderName updates uiState and persists to storage`() = runTest {
        val settings = createSettingsStorage(backgroundScope)
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createSpeechManager(fakeEngine)

        val viewModel = SettingsViewModel(
            settingsStorage = settings,
            speechManager = speechManager,
            accessChecker = { true }
        )
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.includeSenderName)

        viewModel.setIncludeSenderName(false).join()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.includeSenderName)
        assertFalse(settings.includeSenderName.first())

        viewModel.setIncludeSenderName(true).join()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.includeSenderName)
        assertTrue(settings.includeSenderName.first())
    }

    @Test
    fun `setIncludeAmount updates uiState and persists to storage`() = runTest {
        val settings = createSettingsStorage(backgroundScope)
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createSpeechManager(fakeEngine)

        val viewModel = SettingsViewModel(
            settingsStorage = settings,
            speechManager = speechManager,
            accessChecker = { true }
        )
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.includeAmount)

        viewModel.setIncludeAmount(false).join()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.includeAmount)
        assertFalse(settings.includeAmount.first())

        viewModel.setIncludeAmount(true).join()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.includeAmount)
        assertTrue(settings.includeAmount.first())
    }

    @Test
    fun `setSpeechRate updates uiState and persists to storage`() = runTest {
        val settings = createSettingsStorage(backgroundScope)
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createSpeechManager(fakeEngine)

        val viewModel = SettingsViewModel(
            settingsStorage = settings,
            speechManager = speechManager,
            accessChecker = { true }
        )
        advanceUntilIdle()
        assertEquals(1.0f, viewModel.uiState.value.speechRate, 0.001f)

        viewModel.setSpeechRate(1.5f).join()
        advanceUntilIdle()
        assertEquals(1.5f, viewModel.uiState.value.speechRate, 0.001f)
        assertEquals(1.5f, settings.speechRate.first(), 0.001f)

        viewModel.setSpeechRate(0.7f).join()
        advanceUntilIdle()
        assertEquals(0.7f, viewModel.uiState.value.speechRate, 0.001f)
        assertEquals(0.7f, settings.speechRate.first(), 0.001f)
    }

    @Test
    fun `refreshNotificationAccess re-evaluates accessChecker and updates uiState`() = runTest {
        val settings = createSettingsStorage(backgroundScope)
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createSpeechManager(fakeEngine)
        var accessGranted = false

        val viewModel = SettingsViewModel(
            settingsStorage = settings,
            speechManager = speechManager,
            accessChecker = { accessGranted }
        )
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.notificationAccessEnabled)

        accessGranted = true
        viewModel.refreshNotificationAccess()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.notificationAccessEnabled)

        accessGranted = false
        viewModel.refreshNotificationAccess()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.notificationAccessEnabled)
    }

    @Test
    fun `testVoice speaks default announcement with sender and amount at default rate`() = runTest {
        val settings = createSettingsStorage(backgroundScope)
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createSpeechManager(fakeEngine)

        val viewModel = SettingsViewModel(
            settingsStorage = settings,
            speechManager = speechManager,
            accessChecker = { true }
        )
        advanceUntilIdle()

        viewModel.testVoice()
        advanceUntilIdle()

        assertEquals(1, fakeEngine.spokenItems.size)
        val spoken = fakeEngine.spokenItems.first()
        assertEquals("Payment received. 500 rupees from Rahul.", spoken.text.toString())
        assertEquals(1.0f, spoken.rate, 0.001f)
    }

    @Test
    fun `testVoice respects includeSenderName false and configured speechRate`() = runTest {
        val settings = createSettingsStorage(backgroundScope)
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createSpeechManager(fakeEngine)

        val viewModel = SettingsViewModel(
            settingsStorage = settings,
            speechManager = speechManager,
            accessChecker = { true }
        )
        advanceUntilIdle()

        viewModel.setIncludeSenderName(false).join()
        viewModel.setSpeechRate(1.4f).join()
        advanceUntilIdle()

        viewModel.testVoice()
        advanceUntilIdle()

        assertEquals(1, fakeEngine.spokenItems.size)
        val spoken = fakeEngine.spokenItems.first()
        assertEquals("Payment received. 500 rupees.", spoken.text.toString())
        assertEquals(1.4f, spoken.rate, 0.001f)
    }

    @Test
    fun `testVoice respects includeAmount false`() = runTest {
        val settings = createSettingsStorage(backgroundScope)
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createSpeechManager(fakeEngine)

        val viewModel = SettingsViewModel(
            settingsStorage = settings,
            speechManager = speechManager,
            accessChecker = { true }
        )
        advanceUntilIdle()

        viewModel.setIncludeAmount(false).join()
        advanceUntilIdle()

        viewModel.testVoice()
        advanceUntilIdle()

        assertEquals(1, fakeEngine.spokenItems.size)
        val spoken = fakeEngine.spokenItems.first()
        assertEquals("Payment received from Rahul.", spoken.text.toString())
        assertEquals(1.0f, spoken.rate, 0.001f)
    }

    @Test
    fun `testVoice with both sender and amount disabled speaks base phrase`() = runTest {
        val settings = createSettingsStorage(backgroundScope)
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createSpeechManager(fakeEngine)

        val viewModel = SettingsViewModel(
            settingsStorage = settings,
            speechManager = speechManager,
            accessChecker = { true }
        )
        advanceUntilIdle()

        viewModel.setIncludeSenderName(false).join()
        viewModel.setIncludeAmount(false).join()
        advanceUntilIdle()

        viewModel.testVoice()
        advanceUntilIdle()

        assertEquals(1, fakeEngine.spokenItems.size)
        val spoken = fakeEngine.spokenItems.first()
        assertEquals("Payment received.", spoken.text.toString())
    }

    @Test
    fun `provideFactory instantiates SettingsViewModel with context or application`() = runTest {
        val settings = createSettingsStorage(backgroundScope)
        val fakeEngine = FakeTextToSpeechEngine()
        val speechManager = createSpeechManager(fakeEngine)

        val factoryWithApp = SettingsViewModel.provideFactory(
            settingsStorage = settings,
            speechManager = speechManager,
            application = Application(),
            accessChecker = { true }
        )
        val vmFromApp = factoryWithApp.create(SettingsViewModel::class.java)
        assertNotNull(vmFromApp)

        val factoryWithContext = SettingsViewModel.provideFactory(
            settingsStorage = settings,
            speechManager = speechManager,
            context = Application(),
            accessChecker = { true }
        )
        val vmFromContext = factoryWithContext.create(SettingsViewModel::class.java)
        assertNotNull(vmFromContext)
    }
}
