package com.rupal.app.parse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RedactorAndMoneyTest {

    @Test
    fun `masks accounts and references but keeps amounts`() {
        assertEquals(
            "A/c XXXXXXX8901 debited Rs.150000 ref XXXXXXXX9054",
            Redactor.redact("A/c 12345678901 debited Rs.150000 ref 436122879054"),
        )
    }

    @Test
    fun `masks phone numbers inside UPI IDs`() {
        assertEquals("Paid to XXXXXX3210@ybl", Redactor.redact("Paid to 9876543210@ybl"))
    }

    @Test
    fun `keeps amounts written with paise`() {
        assertEquals("Debited 1500000.00 today", Redactor.redact("Debited 1500000.00 today"))
    }

    @Test
    fun `formats rupees with Indian grouping`() {
        assertEquals("₹249", Money.format(24_900))
        assertEquals("₹1,240.50", Money.format(124_050))
        assertEquals("₹15,104", Money.format(1_510_400))
        assertEquals("₹12,34,567", Money.format(123_456_700))
    }

    @Test
    fun `parses amounts to paise`() {
        assertEquals(124_050L, Money.toPaise("1,240.50"))
        assertEquals(25_000L, Money.toPaise("250.0"))
        assertNull(Money.toPaise("0"))
        assertNull(Money.toPaise("abc"))
    }
}
