package com.atif.payvoice.data.local

import com.atif.payvoice.domain.model.Payment
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PaymentLocalStorageTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var storageDir: File
    private lateinit var storage: PaymentLocalStorage

    @Before
    fun setUp() {
        storageDir = tempFolder.newFolder("payvoice_test")
        storage = PaymentLocalStorage(storageDir)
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
    fun `save and loadAll round-trips a payment`() = runTest {
        val payment = createPayment()

        storage.save(payment)
        val loaded = storage.loadAll()

        assertEquals(1, loaded.size)
        assertEquals(payment, loaded[0])
    }

    @Test
    fun `save multiple payments and loadAll returns newest first`() = runTest {
        val p1 = createPayment(id = "1", amount = 100.0, receivedAt = 1000L)
        val p2 = createPayment(id = "2", amount = 200.0, receivedAt = 3000L)
        val p3 = createPayment(id = "3", amount = 300.0, receivedAt = 2000L)

        storage.save(p1)
        storage.save(p2)
        storage.save(p3)

        val loaded = storage.loadAll()

        assertEquals(3, loaded.size)
        assertEquals("2", loaded[0].id)
        assertEquals("3", loaded[1].id)
        assertEquals("1", loaded[2].id)
    }

    @Test
    fun `loadAll returns empty list for missing file`() = runTest {
        val loaded = storage.loadAll()
        assertTrue(loaded.isEmpty())
    }

    @Test
    fun `loadAll returns empty list for corrupted file`() = runTest {
        val file = File(storageDir, "payments.json")
        file.writeText("{corrupted json invalid syntax\n")

        val loaded = storage.loadAll()
        assertTrue(loaded.isEmpty())
    }

    @Test
    fun `clear removes all payments and deletes file`() = runTest {
        storage.save(createPayment())
        assertEquals(1, storage.count())

        storage.clear()

        assertEquals(0, storage.count())
        val file = File(storageDir, "payments.json")
        assertFalse(file.exists())
    }

    @Test
    fun `totalAmount sums correctly`() = runTest {
        storage.save(createPayment(id = "1", amount = 150.50))
        storage.save(createPayment(id = "2", amount = 249.50))
        storage.save(createPayment(id = "3", amount = 100.00))

        val total = storage.totalAmount()
        assertEquals(500.00, total, 0.001)
    }

    @Test
    fun `totalAmount returns zero when storage is empty`() = runTest {
        val total = storage.totalAmount()
        assertEquals(0.0, total, 0.001)
    }

    @Test
    fun `count returns correct number`() = runTest {
        assertEquals(0, storage.count())

        storage.save(createPayment(id = "1"))
        assertEquals(1, storage.count())

        storage.save(createPayment(id = "2"))
        assertEquals(2, storage.count())
    }

    @Test
    fun `toJson and fromJson serialization round-trips all fields`() {
        val payment = createPayment(
            id = "pay_999",
            amount = 1234.56,
            currency = "INR",
            senderName = "Amit Kumar",
            sourceApp = "PhonePe",
            transactionReference = "TXN987654321",
            receivedAt = 1699999999000L
        )

        val jsonStr = payment.toJson()
        val deserialized = Payment.fromJson(jsonStr)

        assertEquals(payment, deserialized)
    }

    @Test
    fun `toJson and fromJson handles null optional fields`() {
        val payment = createPayment(
            id = "pay_nulls",
            amount = 50.0,
            currency = "INR",
            senderName = null,
            sourceApp = "Paytm",
            transactionReference = null,
            receivedAt = 1699999999000L
        )

        val jsonStr = payment.toJson()
        val deserialized = Payment.fromJson(jsonStr)

        assertEquals(payment, deserialized)
        assertNull(deserialized.senderName)
        assertNull(deserialized.transactionReference)
    }

    @Test
    fun `save creates parent directory if filesDir does not exist`() = runTest {
        val nestedDir = File(storageDir, "nested/payments/dir")
        val nestedStorage = PaymentLocalStorage(nestedDir)

        nestedStorage.save(createPayment())

        assertEquals(1, nestedStorage.count())
    }
}
