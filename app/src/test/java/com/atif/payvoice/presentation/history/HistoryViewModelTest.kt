package com.atif.payvoice.presentation.history

import com.atif.payvoice.data.local.PaymentLocalStorage
import com.atif.payvoice.data.repository.PaymentRepository
import com.atif.payvoice.domain.model.Payment
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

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

    private fun createPaymentRepository(dispatcher: CoroutineDispatcher): Pair<PaymentLocalStorage, PaymentRepository> {
        val storageDir = tempFolder.newFolder("payment_repo_${System.nanoTime()}")
        val storage = PaymentLocalStorage(storageDir, dispatcher)
        val repository = PaymentRepository(storage, dispatcher)
        return Pair(storage, repository)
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
    fun `initial state reflects empty repository`() = runTest {
        val (_, repository) = createPaymentRepository(testDispatcher)
        val viewModel = HistoryViewModel(repository = repository)
        advanceUntilIdle()

        assertTrue(viewModel.payments.value.isEmpty())
        assertEquals(0.0, viewModel.totalAmount.value, 0.001)
        assertEquals(0, viewModel.paymentCount.value)
    }

    @Test
    fun `state reflects payments added to repository`() = runTest {
        val (_, repository) = createPaymentRepository(testDispatcher)
        val viewModel = HistoryViewModel(repository = repository)
        advanceUntilIdle()

        val payment1 = createPayment("p1", 250.0, "Alice")
        val payment2 = createPayment("p2", 150.0, "Bob")

        repository.addPayment(payment1)
        repository.addPayment(payment2)
        advanceUntilIdle()

        assertEquals(2, viewModel.payments.value.size)
        assertEquals(400.0, viewModel.totalAmount.value, 0.001)
        assertEquals(2, viewModel.paymentCount.value)
        assertEquals("p2", viewModel.payments.value[0].id)
        assertEquals("p1", viewModel.payments.value[1].id)
    }

    @Test
    fun `clearHistory clears repository payments and resets totals`() = runTest {
        val (_, repository) = createPaymentRepository(testDispatcher)
        val viewModel = HistoryViewModel(repository = repository)
        advanceUntilIdle()

        val payment = createPayment("p1", 500.0, "Charlie")
        repository.addPayment(payment)
        advanceUntilIdle()

        assertEquals(1, viewModel.payments.value.size)
        assertEquals(500.0, viewModel.totalAmount.value, 0.001)
        assertEquals(1, viewModel.paymentCount.value)

        viewModel.clearHistory()
        advanceUntilIdle()

        assertTrue(viewModel.payments.value.isEmpty())
        assertEquals(0.0, viewModel.totalAmount.value, 0.001)
        assertEquals(0, viewModel.paymentCount.value)
    }

    @Test
    fun `loadPayments loads pre-existing payments from storage`() = runTest {
        val storageDir = tempFolder.newFolder("payment_repo_${System.nanoTime()}")
        val localStorage = PaymentLocalStorage(storageDir, testDispatcher)
        val payment = createPayment("stored_p1", 750.0, "Dana")
        localStorage.save(payment)

        val repository = PaymentRepository(localStorage, testDispatcher)
        val viewModel = HistoryViewModel(repository = repository)
        advanceUntilIdle()

        assertEquals(1, viewModel.payments.value.size)
        assertEquals(750.0, viewModel.totalAmount.value, 0.001)
        assertEquals(1, viewModel.paymentCount.value)
        assertEquals("stored_p1", viewModel.payments.value[0].id)
    }

    @Test
    fun `provideFactory creates instance of HistoryViewModel`() {
        val (_, repository) = createPaymentRepository(testDispatcher)
        val factory = HistoryViewModel.provideFactory(repository = repository)

        val viewModel = factory.create(HistoryViewModel::class.java)
        assertNotNull(viewModel)
    }
}
