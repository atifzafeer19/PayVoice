package com.atif.payvoice.domain.parser

import com.atif.payvoice.core.notification.NotificationData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GenericUPIParserTest {
    private val parser = GenericUPIParser()
    private val bhimPkg = "in.org.npci.upiapp"
    private val bankPkg = "com.sbi.upi"

    @Test fun `canParse returns true for BHIM package`() {
        assertTrue(parser.canParse(bhimPkg))
    }

    @Test fun `canParse returns false for other package`() {
        assertFalse(parser.canParse(bankPkg))
        assertFalse(parser.canParse("com.example.other"))
    }

    @Test fun `parses received payment for BHIM package`() {
        val n = NotificationData(bhimPkg, "BHIM", "Received ₹1,000 from Amit via UPI", null, System.currentTimeMillis(), "k1")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(1000.0, p!!.amount, 0.01)
        assertEquals("Amit", p.senderName)
        assertEquals("BHIM", p.sourceApp)
        assertEquals("INR", p.currency)
    }

    @Test fun `parses credited payment for unknown bank package as fallback`() {
        val n = NotificationData(bankPkg, "SBI UPI", "credited ₹500 to your account", null, System.currentTimeMillis(), "k2")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(500.0, p!!.amount, 0.01)
        assertNull(p.senderName)
        assertEquals("UPI / Bank", p.sourceApp)
        assertEquals("INR", p.currency)
    }

    @Test fun `parses credited payment with sender for unknown bank package`() {
        val n = NotificationData("com.hdfc.bank", "HDFC Bank", "A/C credited with ₹2,500 from Ramesh via UPI", null, System.currentTimeMillis(), "k3")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(2500.0, p!!.amount, 0.01)
        assertEquals("Ramesh", p.senderName)
        assertEquals("UPI / Bank", p.sourceApp)
        assertEquals("INR", p.currency)
    }

    @Test fun `ignores debited notification for bank package`() {
        val n = NotificationData(bankPkg, "SBI UPI", "debited ₹500 from your account", null, System.currentTimeMillis(), "k4")
        assertNull(parser.parse(n))
    }

    @Test fun `ignores sent payment for BHIM package`() {
        val n = NotificationData(bhimPkg, "BHIM", "Paid ₹1,000 to Amit", null, System.currentTimeMillis(), "k5")
        assertNull(parser.parse(n))
    }

    @Test fun `ignores sent keyword`() {
        val n = NotificationData(bhimPkg, "BHIM", "Sent ₹500 to Amit", null, System.currentTimeMillis(), "k6")
        assertNull(parser.parse(n))
    }

    @Test fun `ignores payment request for BHIM`() {
        val n = NotificationData(bhimPkg, "BHIM", "Amit requested ₹500 via BHIM", null, System.currentTimeMillis(), "k7")
        assertNull(parser.parse(n))
    }

    @Test fun `ignores promotional notification`() {
        val n = NotificationData(bhimPkg, "BHIM", "Refer BHIM and earn cash rewards!", null, System.currentTimeMillis(), "k8")
        assertNull(parser.parse(n))
    }

    @Test fun `returns null when amount not found`() {
        val n = NotificationData(bankPkg, "Bank", "Amount credited to your account", null, System.currentTimeMillis(), "k9")
        assertNull(parser.parse(n))
    }

    @Test fun `parses from bigText when text is null`() {
        val n = NotificationData(bhimPkg, "BHIM", null, "Received ₹800 from Priya via UPI", System.currentTimeMillis(), "k10")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(800.0, p!!.amount, 0.01)
        assertEquals("Priya", p.senderName)
        assertEquals("BHIM", p.sourceApp)
    }

    @Test fun `ignores failed or declined payment`() {
        val n1 = NotificationData(bhimPkg, "BHIM", "UPI transaction of ₹500 failed", null, System.currentTimeMillis(), "k11")
        assertNull(parser.parse(n1))

        val n2 = NotificationData(bankPkg, "Bank", "Transaction of ₹500 declined", null, System.currentTimeMillis(), "k12")
        assertNull(parser.parse(n2))
    }

    @Test fun `handles payment without sender name`() {
        val n = NotificationData(bhimPkg, "BHIM", "Received ₹500 via UPI", null, System.currentTimeMillis(), "k13")
        val p = parser.parse(n)
        assertNotNull(p)
        assertEquals(500.0, p!!.amount, 0.01)
        assertNull(p.senderName)
        assertEquals("BHIM", p.sourceApp)
    }
}
