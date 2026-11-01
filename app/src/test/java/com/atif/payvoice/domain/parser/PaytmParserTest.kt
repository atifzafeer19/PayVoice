package com.atif.payvoice.domain.parser

import com.atif.payvoice.core.notification.NotificationData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaytmParserTest {
    private val parser = PaytmParser()
    private val pkg = "net.one97.paytm"

    @Test fun `canParse returns true for Paytm package`() {
        assertTrue(parser.canParse(pkg))
    }

    @Test fun `canParse returns false for other package`() {
        assertFalse(parser.canParse("com.example.other"))
    }

    @Test fun `parses received payment`() {
        val n = NotificationData(pkg, "Paytm", "Received ₹200 from Amit", null, System.currentTimeMillis(), "k1")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(200.0, p!!.amount, 0.01)
        assertEquals("Amit", p.senderName)
        assertEquals("Paytm", p.sourceApp)
        assertEquals("INR", p.currency)
    }

    @Test fun `ignores sent payment`() {
        val n = NotificationData(pkg, "Paytm", "Sent ₹200 to Rahul", null, System.currentTimeMillis(), "k2")
        assertNull(parser.parse(n))
    }

    @Test fun `ignores paid payment`() {
        val n = NotificationData(pkg, "Paytm", "Paid ₹500 at Store", null, System.currentTimeMillis(), "k3")
        assertNull(parser.parse(n))
    }

    @Test fun `ignores payment request`() {
        val n = NotificationData(pkg, "Paytm", "Rahul requested ₹200", null, System.currentTimeMillis(), "k4")
        assertNull(parser.parse(n))
    }

    @Test fun `ignores promotional notification`() {
        val n = NotificationData(pkg, "Paytm", "Flat 10% cashback on movie tickets!", null, System.currentTimeMillis(), "k5")
        assertNull(parser.parse(n))
    }

    @Test fun `returns null when amount not found`() {
        val n = NotificationData(pkg, "Paytm", "Received payment from Amit", null, System.currentTimeMillis(), "k6")
        assertNull(parser.parse(n))
    }

    @Test fun `parses from bigText when text is null`() {
        val n = NotificationData(pkg, "Paytm", null, "Received ₹1,000 from Amit via Paytm", System.currentTimeMillis(), "k7")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(1000.0, p!!.amount, 0.01)
        assertEquals("Amit", p.senderName)
        assertEquals("Paytm", p.sourceApp)
    }

    @Test fun `parses payment with credited keyword`() {
        val n = NotificationData(pkg, "Paytm", "₹750 credited to Paytm Payments Bank from Rohan", null, System.currentTimeMillis(), "k8")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(750.0, p!!.amount, 0.01)
        assertEquals("Rohan", p.senderName)
        assertEquals("Paytm", p.sourceApp)
    }

    @Test fun `ignores failed or declined payment`() {
        val n1 = NotificationData(pkg, "Paytm", "Payment of ₹200 failed", null, System.currentTimeMillis(), "k9")
        assertNull(parser.parse(n1))

        val n2 = NotificationData(pkg, "Paytm", "Payment of ₹200 declined", null, System.currentTimeMillis(), "k10")
        assertNull(parser.parse(n2))
    }

    @Test fun `returns null for non-matching package`() {
        val n = NotificationData("com.other.app", "Paytm", "Received ₹200 from Amit", null, System.currentTimeMillis(), "k11")
        assertNull(parser.parse(n))
    }

    @Test fun `handles payment without sender name`() {
        val n = NotificationData(pkg, "Paytm", "Received ₹200", null, System.currentTimeMillis(), "k12")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(200.0, p!!.amount, 0.01)
        assertNull(p.senderName)
        assertEquals("Paytm", p.sourceApp)
    }
}
