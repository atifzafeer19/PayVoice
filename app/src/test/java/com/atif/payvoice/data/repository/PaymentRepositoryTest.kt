package com.atif.payvoice.data.repository

import com.atif.payvoice.data.local.PaymentLocalStorage
import com.atif.payvoice.domain.model.Payment
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PaymentRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var storageDir: File
    private lateinit var storage: PaymentLocalStorage
    private lateinit var repository: PaymentRepository

    @Before
    fun setUp() {
        storageDir = tempFolder.newFolder("payment_repo_test")
        storage = PaymentLocalStorage(storageDir)
        repository = PaymentRepository(storage)
    }

    private fun createPayment(
        id: String = "pay_1",
        amount: Double = 500.0,
        currency: String = "INR",
        senderName: String? = "Rahul",
        sourceApp: String = "Google Pay",
        transactionReference: String? = "UPI123456",
        receivedAt: Long = 1000L
    ) = Payment(
        id = id,
        amount = amount,
        currency = currency,
        senderName = senderName,
        sourceApp = sourceApp,
        transactionReference = transactionReference,
        receivedAt = receivedAt
    )

    @Test
    fun `initial StateFlow values are empty and zero`() {
        assertTrue(repository.payments.value.isEmpty())
        assertEquals(0.0, repository.totalAmount.value, 0.001)
        assertEquals(0, repository.paymentCount.value)
    }

    @Test
    fun `loadPayments populates cached list, count, and total sum`() = runTest {
        val p1 = createPayment(id = "1", amount = 100.0, receivedAt = 1000L)
        val p2 = createPayment(id = "2", amount = 250.50, receivedAt = 2000L)
        storage.save(p1)
        storage.save(p2)

        repository.loadPayments()

        assertEquals(2, repository.payments.value.size)
        assertEquals(2, repository.paymentCount.value)
        assertEquals(350.50, repository.totalAmount.value, 0.001)
        // Storage loads newest first
        assertEquals("2", repository.payments.value[0].id)
        assertEquals("1", repository.payments.value[1].id)
    }

    @Test
    fun `loadPayments with empty storage resets flows to empty and zero`() = runTest {
        repository.loadPayments()

        assertTrue(repository.payments.value.isEmpty())
        assertEquals(0, repository.paymentCount.value)
        assertEquals(0.0, repository.totalAmount.value, 0.001)
    }

    @Test
    fun `addPayment saves to storage and updates payments, totalAmount, and paymentCount`() = runTest {
        val p1 = createPayment(id = "1", amount = 150.0)

        repository.addPayment(p1)

        assertEquals(listOf(p1), repository.payments.value)
        assertEquals(1, repository.paymentCount.value)
        assertEquals(150.0, repository.totalAmount.value, 0.001)

        // Verify persisted to storage
        val stored = storage.loadAll()
        assertEquals(1, stored.size)
        assertEquals(p1, stored[0])

        val p2 = createPayment(id = "2", amount = 350.0)
        repository.addPayment(p2)

        assertEquals(2, repository.payments.value.size)
        assertEquals(2, repository.paymentCount.value)
        assertEquals(500.0, repository.totalAmount.value, 0.001)

        val storedAfterSecond = storage.loadAll()
        assertEquals(2, storedAfterSecond.size)
    }

    @Test
    fun `payments list is maintained newest-first when addPayment is called`() = runTest {
        val p1 = createPayment(id = "1", amount = 100.0, receivedAt = 1000L)
        val p2 = createPayment(id = "2", amount = 200.0, receivedAt = 2000L)
        val p3 = createPayment(id = "3", amount = 300.0, receivedAt = 3000L)

        repository.addPayment(p1)
        repository.addPayment(p2)
        repository.addPayment(p3)

        val cached = repository.payments.value
        assertEquals(3, cached.size)
        assertEquals("3", cached[0].id)
        assertEquals("2", cached[1].id)
        assertEquals("1", cached[2].id)
    }

    @Test
    fun `clearHistory wipes storage and resets flows`() = runTest {
        val p1 = createPayment(id = "1", amount = 200.0)
        val p2 = createPayment(id = "2", amount = 300.0)

        repository.addPayment(p1)
        repository.addPayment(p2)
        assertEquals(2, repository.paymentCount.value)

        repository.clearHistory()

        assertTrue(repository.payments.value.isEmpty())
        assertEquals(0, repository.paymentCount.value)
        assertEquals(0.0, repository.totalAmount.value, 0.001)

        assertTrue(storage.loadAll().isEmpty())
        assertEquals(0, storage.count())
    }
}
