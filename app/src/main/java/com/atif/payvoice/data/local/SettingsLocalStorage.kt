package com.atif.payvoice.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsLocalStorage(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.dataStore)

    companion object {
        val KEY_VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
        val KEY_INCLUDE_SENDER_NAME = booleanPreferencesKey("include_sender_name")
        val KEY_INCLUDE_AMOUNT = booleanPreferencesKey("include_amount")
        val KEY_SPEECH_RATE = floatPreferencesKey("speech_rate")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")

        const val DEFAULT_VOICE_ENABLED = true
        const val DEFAULT_INCLUDE_SENDER_NAME = true
        const val DEFAULT_INCLUDE_AMOUNT = true
        const val DEFAULT_SPEECH_RATE = 1.0f
        const val DEFAULT_ONBOARDING_COMPLETED = false
    }

    private val preferencesFlow: Flow<Preferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val voiceEnabled: Flow<Boolean> = preferencesFlow.map { preferences ->
        preferences[KEY_VOICE_ENABLED] ?: DEFAULT_VOICE_ENABLED
    }

    val includeSenderName: Flow<Boolean> = preferencesFlow.map { preferences ->
        preferences[KEY_INCLUDE_SENDER_NAME] ?: DEFAULT_INCLUDE_SENDER_NAME
    }

    val includeAmount: Flow<Boolean> = preferencesFlow.map { preferences ->
        preferences[KEY_INCLUDE_AMOUNT] ?: DEFAULT_INCLUDE_AMOUNT
    }

    val speechRate: Flow<Float> = preferencesFlow.map { preferences ->
        preferences[KEY_SPEECH_RATE] ?: DEFAULT_SPEECH_RATE
    }

    val onboardingCompleted: Flow<Boolean> = preferencesFlow.map { preferences ->
        preferences[KEY_ONBOARDING_COMPLETED] ?: DEFAULT_ONBOARDING_COMPLETED
    }

    suspend fun setVoiceEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_VOICE_ENABLED] = enabled
        }
    }

    suspend fun setIncludeSenderName(include: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_INCLUDE_SENDER_NAME] = include
        }
    }

    suspend fun setIncludeAmount(include: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_INCLUDE_AMOUNT] = include
        }
    }

    suspend fun setSpeechRate(rate: Float) {
        dataStore.edit { preferences ->
            preferences[KEY_SPEECH_RATE] = rate
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_ONBOARDING_COMPLETED] = completed
        }
    }
}
