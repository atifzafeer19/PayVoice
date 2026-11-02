package com.atif.payvoice.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.atif.payvoice.PayVoiceApplication
import com.atif.payvoice.core.speech.SpeechManager
import com.atif.payvoice.data.local.PaymentLocalStorage
import com.atif.payvoice.data.local.SettingsLocalStorage
import com.atif.payvoice.data.repository.PaymentRepository
import com.atif.payvoice.presentation.history.HistoryScreen
import com.atif.payvoice.presentation.history.HistoryViewModel
import com.atif.payvoice.presentation.home.HomeScreen
import com.atif.payvoice.presentation.home.HomeViewModel
import com.atif.payvoice.presentation.onboarding.OnboardingScreen
import com.atif.payvoice.presentation.settings.SettingsScreen
import com.atif.payvoice.presentation.settings.SettingsViewModel
import com.atif.payvoice.service.PaymentNotificationService
import kotlinx.coroutines.launch

object AppRoutes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
}

@Composable
fun AppNavigation(
    settingsStorage: SettingsLocalStorage? = null,
    paymentRepository: PaymentRepository? = null,
    speechManager: SpeechManager? = null,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val app = context.applicationContext as? PayVoiceApplication

    val currentSettingsStorage = settingsStorage ?: app?.settingsStorage ?: remember {
        PaymentNotificationService.settingsLocalStorage ?: SettingsLocalStorage(context.applicationContext ?: context)
    }

    val repository = paymentRepository ?: app?.paymentRepository ?: remember {
        PaymentNotificationService.paymentRepository ?: PaymentRepository(
            PaymentLocalStorage(context.filesDir)
        ).also {
            PaymentNotificationService.paymentRepository = it
        }
    }
    val currentSpeechManager = speechManager ?: app?.speechManager ?: remember {
        PaymentNotificationService.speechManager ?: SpeechManager(context.applicationContext ?: context).also {
            it.initialize()
            PaymentNotificationService.speechManager = it
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val onboardingCompleted by currentSettingsStorage.onboardingCompleted.collectAsState(initial = null)

    if (onboardingCompleted == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val startDestination = if (onboardingCompleted == true) {
        AppRoutes.HOME
    } else {
        AppRoutes.ONBOARDING
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(AppRoutes.ONBOARDING) {
            OnboardingScreen(
                onContinue = {
                    coroutineScope.launch {
                        currentSettingsStorage.setOnboardingCompleted(true)
                    }
                    navController.navigate(AppRoutes.HOME) {
                        popUpTo(AppRoutes.ONBOARDING) {
                            inclusive = true
                        }
                    }
                }
            )
        }
        composable(AppRoutes.HOME) {
            val homeViewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.provideFactory(
                    repository = repository,
                    settingsStorage = currentSettingsStorage,
                    context = context
                )
            )
            HomeScreen(
                viewModel = homeViewModel,
                onNavigateToHistory = {
                    navController.navigate(AppRoutes.HISTORY)
                },
                onNavigateToSettings = {
                    navController.navigate(AppRoutes.SETTINGS)
                }
            )
        }
        composable(AppRoutes.HISTORY) {
            val historyViewModel: HistoryViewModel = viewModel(
                factory = HistoryViewModel.provideFactory(
                    repository = repository
                )
            )
            HistoryScreen(
                viewModel = historyViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        composable(AppRoutes.SETTINGS) {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.provideFactory(
                    settingsStorage = currentSettingsStorage,
                    speechManager = currentSpeechManager,
                    context = context
                )
            )
            SettingsScreen(
                viewModel = settingsViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
