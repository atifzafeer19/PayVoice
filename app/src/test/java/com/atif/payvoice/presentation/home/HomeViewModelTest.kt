package com.atif.payvoice.presentation.home

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.atif.payvoice.data.local.PaymentLocalStorage
import com.atif.payvoice.data.local.SettingsLocalStorage
import com.atif.payvoice.data.repository.PaymentRepository
import com.atif.payvoice.domain.model.Payment
import kotlinx.coroutines.CoroutineDispatcher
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

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()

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

    private fun createPaymentRepository(dispatcher: CoroutineDispatcher): PaymentRepository {
        val storageDir = tempFolder.newFolder("payment_repo_${System.nanoTime()}")
        return PaymentRepository(PaymentLocalStorage(storageDir), dispatcher)
    }

    private fun createPayment(
        id: String,
        amount: Double,
        senderName: String? = "Sender",
        receivedAt: Long = 1000L
    ) = Payment(
        id = id,
        amount = amount,
        currency = "INR",
        senderName = senderName,
        sourceApp = "Google Pay",
        transactionReference = "REF_$id",
        receivedAt = receivedAt
    )

    @Test
    fun `initial uiState reflects zero amounts, empty payments, and access status`() = runTest {
        val repository = createPaymentRepository(testDispatcher)
        val settings = createSettingsStorage(backgroundScope)
        var accessGranted = true

        val viewModel = HomeViewModel(
            repository = repository,
            settingsStorage = settings,
            accessChecker = { accessGranted }
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(0.0, state.totalAmount, 0.001)
        assertEquals(0, state.paymentCount)
        assertTrue(state.recentPayments.isEmpty())
        assertTrue(state.notificationAccessGranted)
        assertTrue(state.isListening)
        assertTrue(state.voiceEnabled)
    }

    @Test
    fun `initial uiState reflects missing access permission`() = runTest {
        val repository = createPaymentRepository(testDispatcher)
        val settings = createSettingsStorage(backgroundScope)

        val viewModel = HomeViewModel(
            repository = repository,
            settingsStorage = settings,
            accessChecker = { false }
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.notificationAccessGranted)
        assertFalse(state.isListening)
    }

    @Test
    fun `uiState updates totalAmount, paymentCount, and recentPayments when payments arrive`() = runTest {
        val repository = createPaymentRepository(testDispatcher)
        val settings = createSettingsStorage(backgroundScope)

        val viewModel = HomeViewModel(
            repository = repository,
            settingsStorage = settings,
            accessChecker = { true }
        )
        advanceUntilIdle()

        val p1 = createPayment("pay_1", 500.0, "Rahul", receivedAt = 1000L)
        repository.addPayment(p1)
        advanceUntilIdle()

        val state1 = viewModel.uiState.value
        assertEquals(500.0, state1.totalAmount, 0.001)
        assertEquals(1, state1.paymentCount)
        assertEquals(1, state1.recentPayments.size)
        assertEquals(p1, state1.recentPayments[0])

        val p2 = createPayment("pay_2", 250.0, "Priya", receivedAt = 2000L)
        repository.addPayment(p2)
        advanceUntilIdle()

        val state2 = viewModel.uiState.value
        assertEquals(750.0, state2.totalAmount, 0.001)
        assertEquals(2, state2.paymentCount)
        assertEquals(2, state2.recentPayments.size)
        // Most recent first
        assertEquals(p2, state2.recentPayments[0])
        assertEquals(p1, state2.recentPayments[1])
    }

    @Test
    fun `recentPayments contains at most 5 payments even when more arrive`() = runTest {
        val repository = createPaymentRepository(testDispatcher)
        val settings = createSettingsStorage(backgroundScope)

        val viewModel = HomeViewModel(
            repository = repository,
            settingsStorage = settings,
            accessChecker = { true }
        )
        advanceUntilIdle()

        for (i in 1..8) {
            val payment = createPayment(
                id = "pay_$i",
                amount = 100.0 * i,
                senderName = "Sender $i",
                receivedAt = 1000L * i
            )
            repository.addPayment(payment)
        }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(8, state.paymentCount)
        assertEquals(3600.0, state.totalAmount, 0.001)
        assertEquals(5, state.recentPayments.size)

        // Repository prepends each new payment, so newest (pay_8..pay_4) should be the first 5
        assertEquals("pay_8", state.recentPayments[0].id)
        assertEquals("pay_7", state.recentPayments[1].id)
        assertEquals("pay_6", state.recentPayments[2].id)
        assertEquals("pay_5", state.recentPayments[3].id)
        assertEquals("pay_4", state.recentPayments[4].id)
    }

    @Test
    fun `refreshStatus re-evaluates accessChecker and updates uiState`() = runTest {
        val repository = createPaymentRepository(testDispatcher)
        val settings = createSettingsStorage(backgroundScope)
        var accessGranted = false

        val viewModel = HomeViewModel(
            repository = repository,
            settingsStorage = settings,
            accessChecker = { accessGranted }
        )
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.notificationAccessGranted)
        assertFalse(viewModel.uiState.value.isListening)

        // Grant access and refresh
        accessGranted = true
        viewModel.refreshStatus()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.notificationAccessGranted)
        assertTrue(viewModel.uiState.value.isListening)

        // Revoke access and refresh
        accessGranted = false
        viewModel.refreshStatus()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.notificationAccessGranted)
        assertFalse(viewModel.uiState.value.isListening)
    }

    @Test
    fun `uiState updates when voiceEnabled setting changes`() = runTest {
        val repository = createPaymentRepository(testDispatcher)
        val settings = createSettingsStorage(backgroundScope)

        val viewModel = HomeViewModel(
            repository = repository,
            settingsStorage = settings,
            accessChecker = { true }
        )
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.voiceEnabled)

        settings.setVoiceEnabled(false)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.voiceEnabled)

        settings.setVoiceEnabled(true)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.voiceEnabled)
    }

    @Test
    fun `provideFactory instantiates HomeViewModel`() = runTest {
        val repository = createPaymentRepository(testDispatcher)
        val settings = createSettingsStorage(backgroundScope)

        val factory = HomeViewModel.provideFactory(
            repository = repository,
            settingsStorage = settings,
            context = android.app.Application(),
            accessChecker = { true }
        )

        val createdVm = factory.create(HomeViewModel::class.java)
        assertNotNull(createdVm)
        advanceUntilIdle()
        assertTrue(createdVm.uiState.value.isListening)
    }
}
