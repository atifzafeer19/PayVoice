package com.atif.payvoice.domain.parser

import com.atif.payvoice.core.notification.NotificationData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhonePeParserTest {
    private val parser = PhonePeParser()
    private val pkg = "com.phonepe.app"

    @Test fun `canParse returns true for PhonePe package`() {
        assertTrue(parser.canParse(pkg))
    }

    @Test fun `canParse returns false for other package`() {
        assertFalse(parser.canParse("com.example.other"))
    }

    @Test fun `parses received payment`() {
        val n = NotificationData(pkg, "PhonePe", "Received ₹1,000 from Amit via UPI", null, System.currentTimeMillis(), "k1")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(1000.0, p!!.amount, 0.01)
        assertEquals("Amit", p.senderName)
        assertEquals("PhonePe", p.sourceApp)
        assertEquals("INR", p.currency)
    }

    @Test fun `ignores sent payment`() {
        val n = NotificationData(pkg, "PhonePe", "Paid ₹1,000 to Amit", null, System.currentTimeMillis(), "k2")
        assertNull(parser.parse(n))
    }

    @Test fun `ignores sent keyword`() {
        val n = NotificationData(pkg, "PhonePe", "Sent ₹500 to Amit", null, System.currentTimeMillis(), "k3")
        assertNull(parser.parse(n))
    }

    @Test fun `ignores payment request`() {
        val n = NotificationData(pkg, "PhonePe", "Amit requested ₹500 via PhonePe", null, System.currentTimeMillis(), "k4")
        assertNull(parser.parse(n))
    }

    @Test fun `ignores promotional notification`() {
        val n = NotificationData(pkg, "PhonePe", "Get ₹50 cashback on your next recharge!", null, System.currentTimeMillis(), "k5")
        assertNull(parser.parse(n))
    }

    @Test fun `returns null when amount not found`() {
        val n = NotificationData(pkg, "PhonePe", "Payment received from Amit", null, System.currentTimeMillis(), "k6")
        assertNull(parser.parse(n))
    }

    @Test fun `parses from bigText when text is null`() {
        val n = NotificationData(pkg, "PhonePe", null, "Received ₹1,500 from Priya via UPI", System.currentTimeMillis(), "k7")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(1500.0, p!!.amount, 0.01)
        assertEquals("Priya", p.senderName)
        assertEquals("PhonePe", p.sourceApp)
    }

    @Test fun `parses payment with credited keyword`() {
        val n = NotificationData(pkg, "PhonePe", "₹250 credited from Suresh", null, System.currentTimeMillis(), "k8")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(250.0, p!!.amount, 0.01)
        assertEquals("Suresh", p.senderName)
        assertEquals("PhonePe", p.sourceApp)
    }

    @Test fun `ignores failed or declined payment`() {
        val n1 = NotificationData(pkg, "PhonePe", "Payment of ₹500 failed", null, System.currentTimeMillis(), "k9")
        assertNull(parser.parse(n1))

        val n2 = NotificationData(pkg, "PhonePe", "Payment of ₹500 declined", null, System.currentTimeMillis(), "k10")
        assertNull(parser.parse(n2))
    }

    @Test fun `returns null for non-matching package`() {
        val n = NotificationData("com.other.app", "PhonePe", "Received ₹1,000 from Amit via UPI", null, System.currentTimeMillis(), "k11")
        assertNull(parser.parse(n))
    }

    @Test fun `handles payment without sender name`() {
        val n = NotificationData(pkg, "PhonePe", "Received ₹500 via UPI", null, System.currentTimeMillis(), "k12")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(500.0, p!!.amount, 0.01)
        assertNull(p.senderName)
        assertEquals("PhonePe", p.sourceApp)
    }
}
