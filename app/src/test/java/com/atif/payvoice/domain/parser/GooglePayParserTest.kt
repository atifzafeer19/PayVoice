package com.atif.payvoice.domain.parser

import com.atif.payvoice.core.notification.NotificationData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GooglePayParserTest {
    private val parser = GooglePayParser()
    private val pkg = "com.google.android.apps.nbu.paisa.user"
    private val merchantPkg = "com.google.android.apps.nbu.paisa.merchant"

    @Test fun `canParse returns true for Google Pay package`() {
        assertTrue(parser.canParse(pkg))
    }

    @Test fun `canParse returns true for Google Pay merchant package`() {
        assertTrue(parser.canParse(merchantPkg))
    }

    @Test fun `canParse returns false for other package`() {
        assertFalse(parser.canParse("com.example.other"))
    }

    @Test fun `parses real Google Pay notification with paid you in title`() {
        // Real log samples from user's live device:
        val n1 = NotificationData(
            packageName = pkg,
            title = "SK RAMIJUL ISLAM paid you ₹60.00",
            text = "Payment from PhonePe",
            bigText = "Payment from PhonePe",
            timestamp = System.currentTimeMillis(),
            key = "gpay_real_1"
        )
        val p1 = parser.parse(n1)
        assertNotNull(p1)
        assertEquals(60.0, p1!!.amount, 0.01)
        assertEquals("SK RAMIJUL ISLAM", p1.senderName)
        assertEquals("Google Pay", p1.sourceApp)
        assertEquals("INR", p1.currency)

        val n2 = NotificationData(
            packageName = pkg,
            title = "RUPA BIBI paid you ₹100.00",
            text = "Payment from PhonePe",
            bigText = "Payment from PhonePe",
            timestamp = System.currentTimeMillis(),
            key = "gpay_real_2"
        )
        val p2 = parser.parse(n2)
        assertNotNull(p2)
        assertEquals(100.0, p2!!.amount, 0.01)
        assertEquals("RUPA BIBI", p2.senderName)

        val n3 = NotificationData(
            packageName = pkg,
            title = "SUJIT KUMAR DAS paid you ₹150.00",
            text = "Tap to view.",
            bigText = "Tap to view.",
            timestamp = System.currentTimeMillis(),
            key = "gpay_real_3"
        )
        val p3 = parser.parse(n3)
        assertNotNull(p3)
        assertEquals(150.0, p3!!.amount, 0.01)
        assertEquals("SUJIT KUMAR DAS", p3.senderName)
    }

    @Test fun `parses real Google Pay notification with sent you in title`() {
        val n = NotificationData(
            packageName = pkg,
            title = "Alice sent you ₹250",
            text = "Payment from UPI",
            bigText = null,
            timestamp = System.currentTimeMillis(),
            key = "gpay_sent_you"
        )
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(250.0, p!!.amount, 0.01)
        assertEquals("Alice", p.senderName)
    }

    @Test fun `parses received payment`() {
        val n = NotificationData(pkg, "Google Pay", "Received ₹500 from Rahul", null, System.currentTimeMillis(), "key1")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(500.0, p!!.amount, 0.01)
        assertEquals("Rahul", p.senderName)
        assertEquals("Google Pay", p.sourceApp)
        assertEquals("INR", p.currency)
    }

    @Test fun `ignores sent payment`() {
        val n = NotificationData(pkg, "Google Pay", "Sent ₹500 to Rahul", null, System.currentTimeMillis(), "key2")
        assertNull(parser.parse(n))
    }

    @Test fun `ignores you paid payment`() {
        val n = NotificationData(pkg, "Google Pay", "You paid ₹500 to Merchant", null, System.currentTimeMillis(), "key2_b")
        assertNull(parser.parse(n))
    }

    @Test fun `ignores payment request`() {
        val n = NotificationData(pkg, "Google Pay", "Rahul requested ₹500", null, System.currentTimeMillis(), "key3")
        assertNull(parser.parse(n))
    }

    @Test fun `ignores promotional notification`() {
        val n = NotificationData(pkg, "Google Pay", "Get 50% cashback on your next recharge!", null, System.currentTimeMillis(), "key4")
        assertNull(parser.parse(n))
    }

    @Test fun `returns null when amount not found`() {
        val n = NotificationData(pkg, "Google Pay", "Payment received from Rahul", null, System.currentTimeMillis(), "key5")
        assertNull(parser.parse(n))
    }

    @Test fun `parses from bigText when text is null`() {
        val n = NotificationData(pkg, "Google Pay", null, "Received ₹1,200 from Priya", System.currentTimeMillis(), "key6")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(1200.0, p!!.amount, 0.01)
        assertEquals("Priya", p.senderName)
    }

    @Test fun `parses payment with credited keyword`() {
        val n = NotificationData(pkg, "Google Pay", "₹250 credited from Suresh", null, System.currentTimeMillis(), "key7")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(250.0, p!!.amount, 0.01)
        assertEquals("Suresh", p.senderName)
    }

    @Test fun `ignores failed or declined payment`() {
        val n1 = NotificationData(pkg, "Google Pay", "Payment of ₹500 failed", null, System.currentTimeMillis(), "key8")
        assertNull(parser.parse(n1))

        val n2 = NotificationData(pkg, "Google Pay", "Payment of ₹500 declined", null, System.currentTimeMillis(), "key9")
        assertNull(parser.parse(n2))
    }

    @Test fun `returns null for non-matching package`() {
        val n = NotificationData("com.other.app", "Title", "Received ₹500 from Rahul", null, System.currentTimeMillis(), "key10")
        assertNull(parser.parse(n))
    }

    @Test fun `handles payment without sender name`() {
        val n = NotificationData(pkg, "Google Pay", "Received ₹500", null, System.currentTimeMillis(), "key11")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(500.0, p!!.amount, 0.01)
        assertNull(p.senderName)
    }
}
