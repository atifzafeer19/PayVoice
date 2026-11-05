package com.atif.payvoice.domain.parser

import com.atif.payvoice.core.notification.NotificationData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PaymentDetectorTest {

    private lateinit var gpayParser: GooglePayParser
    private lateinit var phonePeParser: PhonePeParser
    private lateinit var paytmParser: PaytmParser
    private lateinit var fallbackParser: GenericUPIParser
    private var currentTime: Long = 100_000L

    private lateinit var detector: PaymentDetector

    @Before
    fun setUp() {
        gpayParser = GooglePayParser()
        phonePeParser = PhonePeParser()
        paytmParser = PaytmParser()
        fallbackParser = GenericUPIParser()
        currentTime = 100_000L

        detector = PaymentDetector(
            parsers = listOf(gpayParser, phonePeParser, paytmParser),
            fallbackParser = fallbackParser,
            timeProvider = { currentTime }
        )
    }

    @Test
    fun `routes to correct parser by package`() {
        val gpayNotif = NotificationData(
            packageName = GooglePayParser.PACKAGE_NAME,
            title = "Google Pay",
            text = "Received ₹500 from Alice via UPI",
            bigText = null,
            timestamp = currentTime,
            key = "gpay_1"
        )
        val gpayPayment = detector.detect(gpayNotif)
        assertNotNull(gpayPayment)
        assertEquals(500.0, gpayPayment!!.amount, 0.01)
        assertEquals("Google Pay", gpayPayment.sourceApp)
        assertEquals("Alice", gpayPayment.senderName)

        val phonePeNotif = NotificationData(
            packageName = PhonePeParser.PACKAGE_NAME,
            title = "PhonePe",
            text = "Received ₹1,200 from Bob",
            bigText = null,
            timestamp = currentTime,
            key = "phonepe_1"
        )
        val phonePePayment = detector.detect(phonePeNotif)
        assertNotNull(phonePePayment)
        assertEquals(1200.0, phonePePayment!!.amount, 0.01)
        assertEquals("PhonePe", phonePePayment.sourceApp)
        assertEquals("Bob", phonePePayment.senderName)

        val paytmNotif = NotificationData(
            packageName = PaytmParser.PACKAGE_NAME,
            title = "Paytm",
            text = "Received ₹350 from Charlie",
            bigText = null,
            timestamp = currentTime,
            key = "paytm_1"
        )
        val paytmPayment = detector.detect(paytmNotif)
        assertNotNull(paytmPayment)
        assertEquals(350.0, paytmPayment!!.amount, 0.01)
        assertEquals("Paytm", paytmPayment.sourceApp)
        assertEquals("Charlie", paytmPayment.senderName)
    }

    @Test
    fun `ignores bank SMS from messaging applications`() {
        val messagingNotif = NotificationData(
            packageName = "com.google.android.apps.messaging",
            title = "AD-IOBCHN-S",
            text = "Your a/c no. XXXXX48 is credited by Rs.100.00 on 2026-11-05 19:20:25.851, from RAJA BACHAR...",
            bigText = null,
            timestamp = currentTime,
            key = "msg_1"
        )
        val payment = detector.detect(messagingNotif)
        assertNull("Messaging app notifications (Bank SMS) must be excluded from payment announcements", payment)
    }

    @Test
    fun `falls back to GenericUPIParser for unknown package with valid payment text`() {
        val bankNotif = NotificationData(
            packageName = "com.sbi.upi",
            title = "SBI UPI",
            text = "credited ₹500 to your account from Ramesh via UPI",
            bigText = null,
            timestamp = currentTime,
            key = "sbi_1"
        )
        val payment = detector.detect(bankNotif)
        assertNotNull(payment)
        assertEquals(500.0, payment!!.amount, 0.01)
        assertEquals("UPI / Bank", payment.sourceApp)
        assertEquals("Ramesh", payment.senderName)
    }

    @Test
    fun `returns null for unparseable notification`() {
        val promoNotif = NotificationData(
            packageName = GooglePayParser.PACKAGE_NAME,
            title = "Google Pay Offers",
            text = "Get 50% cashback on your next recharge!",
            bigText = null,
            timestamp = currentTime,
            key = "promo_1"
        )
        assertNull(detector.detect(promoNotif))

        val sentNotif = NotificationData(
            packageName = PhonePeParser.PACKAGE_NAME,
            title = "PhonePe",
            text = "Paid ₹500 to Merchant",
            bigText = null,
            timestamp = currentTime,
            key = "sent_1"
        )
        assertNull(detector.detect(sentNotif))

        val failedNotif = NotificationData(
            packageName = PaytmParser.PACKAGE_NAME,
            title = "Paytm",
            text = "Payment of ₹250 failed",
            bigText = null,
            timestamp = currentTime,
            key = "failed_1"
        )
        assertNull(detector.detect(failedNotif))

        val unknownPromoNotif = NotificationData(
            packageName = "com.random.app",
            title = "Spam",
            text = "Click here to claim your reward",
            bigText = null,
            timestamp = currentTime,
            key = "spam_1"
        )
        assertNull(detector.detect(unknownPromoNotif))
    }

    @Test
    fun `deduplicates same notification key within time window`() {
        val notif1 = NotificationData(
            packageName = GooglePayParser.PACKAGE_NAME,
            title = "Google Pay",
            text = "Received ₹500 from Alice",
            bigText = null,
            timestamp = currentTime,
            key = "key_dup_1"
        )

        val firstPayment = detector.detect(notif1)
        assertNotNull(firstPayment)

        // Same notification 5 seconds later (within 30s window)
        currentTime += 5_000L
        val duplicateNotif = NotificationData(
            packageName = GooglePayParser.PACKAGE_NAME,
            title = "Google Pay",
            text = "Received ₹500 from Alice",
            bigText = null,
            timestamp = currentTime,
            key = "key_dup_1"
        )

        assertTrue(detector.isDuplicate(firstPayment!!, duplicateNotif))
        val secondPayment = detector.detect(duplicateNotif)
        assertNull("Duplicate notification within 30s should return null", secondPayment)
    }

    @Test
    fun `allows same amount from different notification keys`() {
        val notif1 = NotificationData(
            packageName = GooglePayParser.PACKAGE_NAME,
            title = "Google Pay",
            text = "Received ₹500 from Alice",
            bigText = null,
            timestamp = currentTime,
            key = "key_user_A"
        )
        val notif2 = NotificationData(
            packageName = GooglePayParser.PACKAGE_NAME,
            title = "Google Pay",
            text = "Received ₹500 from Bob",
            bigText = null,
            timestamp = currentTime,
            key = "key_user_B"
        )

        val payment1 = detector.detect(notif1)
        val payment2 = detector.detect(notif2)

        assertNotNull(payment1)
        assertNotNull(payment2)
        assertEquals(500.0, payment1!!.amount, 0.01)
        assertEquals(500.0, payment2!!.amount, 0.01)
    }

    @Test
    fun `allows same key after time window expires`() {
        val notif1 = NotificationData(
            packageName = GooglePayParser.PACKAGE_NAME,
            title = "Google Pay",
            text = "Received ₹500 from Alice",
            bigText = null,
            timestamp = currentTime,
            key = "key_expire_1"
        )

        val firstPayment = detector.detect(notif1)
        assertNotNull(firstPayment)

        // Advance time by 31 seconds (> 30s window)
        currentTime += 31_000L
        val secondNotif = NotificationData(
            packageName = GooglePayParser.PACKAGE_NAME,
            title = "Google Pay",
            text = "Received ₹500 from Alice",
            bigText = null,
            timestamp = currentTime,
            key = "key_expire_1"
        )

        assertFalse(detector.isDuplicate(firstPayment!!, secondNotif))
        val secondPayment = detector.detect(secondNotif)
        assertNotNull("Payment with same key after >30s should be detected", secondPayment)
    }

    @Test
    fun `prunes cache entries older than 60 seconds`() {
        val notif1 = NotificationData(
            packageName = GooglePayParser.PACKAGE_NAME,
            title = "Google Pay",
            text = "Received ₹500 from Alice",
            bigText = null,
            timestamp = currentTime,
            key = "key_prune_1"
        )
        val payment1 = detector.detect(notif1)
        assertNotNull(payment1)
        assertEquals(1, detector.dedupCache.size)

        // Advance time by 61 seconds (> 60s expiration)
        currentTime += 61_000L

        val notif2 = NotificationData(
            packageName = PhonePeParser.PACKAGE_NAME,
            title = "PhonePe",
            text = "Received ₹200 from Bob",
            bigText = null,
            timestamp = currentTime,
            key = "key_prune_2"
        )
        val payment2 = detector.detect(notif2)
        assertNotNull(payment2)

        // Old entry should have been pruned, only new entry should remain
        assertEquals(1, detector.dedupCache.size)
        val expectedOldKey = "key_prune_1|500.0|Google Pay"
        val expectedNewKey = "key_prune_2|200.0|PhonePe"
        assertFalse(detector.dedupCache.containsKey(expectedOldKey))
        assertTrue(detector.dedupCache.containsKey(expectedNewKey))
    }
}
