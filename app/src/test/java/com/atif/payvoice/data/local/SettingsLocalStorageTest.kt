package com.atif.payvoice.data.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsLocalStorageTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createSettingsStorage(scope: kotlinx.coroutines.CoroutineScope): SettingsLocalStorage {
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { tempFolder.newFile("test_settings_${System.nanoTime()}.preferences_pb") }
        )
        return SettingsLocalStorage(testDataStore)
    }

    @Test
    fun `default values match specified requirements`() = runTest {
        val storage = createSettingsStorage(backgroundScope)

        assertTrue(storage.voiceEnabled.first())
        assertTrue(storage.includeSenderName.first())
        assertTrue(storage.includeAmount.first())
        assertEquals(1.0f, storage.speechRate.first(), 0.001f)
        assertFalse(storage.onboardingCompleted.first())
    }

    @Test
    fun `setVoiceEnabled updates voiceEnabled flow`() = runTest {
        val storage = createSettingsStorage(backgroundScope)

        storage.setVoiceEnabled(false)
        assertFalse(storage.voiceEnabled.first())

        storage.setVoiceEnabled(true)
        assertTrue(storage.voiceEnabled.first())
    }

    @Test
    fun `setIncludeSenderName updates includeSenderName flow`() = runTest {
        val storage = createSettingsStorage(backgroundScope)

        storage.setIncludeSenderName(false)
        assertFalse(storage.includeSenderName.first())

        storage.setIncludeSenderName(true)
        assertTrue(storage.includeSenderName.first())
    }

    @Test
    fun `setIncludeAmount updates includeAmount flow`() = runTest {
        val storage = createSettingsStorage(backgroundScope)

        storage.setIncludeAmount(false)
        assertFalse(storage.includeAmount.first())

        storage.setIncludeAmount(true)
        assertTrue(storage.includeAmount.first())
    }

    @Test
    fun `setSpeechRate updates speechRate flow`() = runTest {
        val storage = createSettingsStorage(backgroundScope)

        storage.setSpeechRate(1.5f)
        assertEquals(1.5f, storage.speechRate.first(), 0.001f)

        storage.setSpeechRate(0.75f)
        assertEquals(0.75f, storage.speechRate.first(), 0.001f)
    }

    @Test
    fun `setOnboardingCompleted updates onboardingCompleted flow`() = runTest {
        val storage = createSettingsStorage(backgroundScope)

        storage.setOnboardingCompleted(true)
        assertTrue(storage.onboardingCompleted.first())

        storage.setOnboardingCompleted(false)
        assertFalse(storage.onboardingCompleted.first())
    }

    @Test
    fun `multiple settings update independently without interfering`() = runTest {
        val storage = createSettingsStorage(backgroundScope)

        storage.setVoiceEnabled(false)
        storage.setIncludeSenderName(false)
        storage.setIncludeAmount(true)
        storage.setSpeechRate(1.25f)
        storage.setOnboardingCompleted(true)

        assertFalse(storage.voiceEnabled.first())
        assertFalse(storage.includeSenderName.first())
        assertTrue(storage.includeAmount.first())
        assertEquals(1.25f, storage.speechRate.first(), 0.001f)
        assertTrue(storage.onboardingCompleted.first())
    }
}
