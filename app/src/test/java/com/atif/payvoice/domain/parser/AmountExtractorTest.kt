package com.atif.payvoice.domain.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountExtractorTest {
    @Test fun `extracts rupee symbol amount`() {
        assertEquals(500.0, AmountExtractor.extract("₹500"))
    }
    @Test fun `extracts Rs dot amount`() {
        assertEquals(500.0, AmountExtractor.extract("Rs. 500"))
    }
    @Test fun `extracts Rs amount without dot`() {
        assertEquals(500.0, AmountExtractor.extract("Rs 500"))
    }
    @Test fun `extracts INR amount`() {
        assertEquals(500.0, AmountExtractor.extract("INR 500.00"))
    }
    @Test fun `extracts Indian lakh format`() {
        assertEquals(100000.50, AmountExtractor.extract("₹1,00,000.50"))
    }
    @Test fun `extracts amount with trailing slash-dash`() {
        assertEquals(500.0, AmountExtractor.extract("₹500/-"))
    }
    @Test fun `extracts amount with decimals`() {
        assertEquals(250.75, AmountExtractor.extract("₹250.75"))
    }
    @Test fun `extracts amount from sentence`() {
        assertEquals(500.0, AmountExtractor.extract("You received ₹500 from Rahul"))
    }
    @Test fun `returns null for no amount`() {
        assertNull(AmountExtractor.extract("Payment successful"))
    }
    @Test fun `returns null for empty string`() {
        assertNull(AmountExtractor.extract(""))
    }
}
