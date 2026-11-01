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

    @Test fun `canParse returns true for Google Pay package`() {
        assertTrue(parser.canParse(pkg))
    }

    @Test fun `canParse returns false for other package`() {
        assertFalse(parser.canParse("com.example.other"))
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
