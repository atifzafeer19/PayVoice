package com.atif.payvoice

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.atif.payvoice.data.local.SettingsLocalStorage
import com.atif.payvoice.presentation.navigation.AppNavigation
import com.atif.payvoice.ui.theme.PayVoiceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as? PayVoiceApplication
        val settingsStorage = app?.settingsStorage ?: SettingsLocalStorage(applicationContext)
        val paymentRepository = app?.paymentRepository
        val speechManager = app?.speechManager

        setContent {
            PayVoiceTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(
                        settingsStorage = settingsStorage,
                        paymentRepository = paymentRepository,
                        speechManager = speechManager
                    )
                }
            }
        }
    }
}
