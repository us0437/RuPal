package com.rupal.app.parse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DedupEngineTest {

    private data class Rec(
        override val id: Long,
        override val amountPaise: Long?,
        override val direction: String?,
        override val upiRef: String?,
        override val accountLast4: String?,
        override val receivedAt: Long,
    ) : DedupEngine.Record

    private val t0 = 1_766_300_000_000L
    private val minute = 60_000L

    @Test
    fun `same UPI reference is a duplicate even days apart`() {
        val stored = listOf(Rec(1, 24_900, "DEBIT", "436122879054", "1234", t0))
        val candidate = ParsedPayment(24_900, Direction.DEBIT, upiRef = "436122879054")
        assertEquals(1L, DedupEngine.findDuplicate(candidate, t0 + 3 * 24 * 60 * minute, stored)?.id)
    }

    @Test
    fun `no reference - same amount within 10 minutes is a duplicate`() {
        val stored = listOf(Rec(7, 50_000, "DEBIT", "436100001111", "1234", t0))
        val candidate = ParsedPayment(50_000, Direction.DEBIT, accountLast4 = "1234")
        assertEquals(7L, DedupEngine.findDuplicate(candidate, t0 + 4 * minute, stored)?.id)
    }

    @Test
    fun `no reference - outside the window is a new payment`() {
        val stored = listOf(Rec(7, 50_000, "DEBIT", null, null, t0))
        val candidate = ParsedPayment(50_000, Direction.DEBIT)
        assertNull(DedupEngine.findDuplicate(candidate, t0 + 11 * minute, stored))
    }

    @Test
    fun `two different references are never the same payment`() {
        val stored = listOf(Rec(3, 5_000, "DEBIT", "436100000001", null, t0))
        val candidate = ParsedPayment(5_000, Direction.DEBIT, upiRef = "436100000002")
        assertNull(DedupEngine.findDuplicate(candidate, t0 + minute, stored))
    }

    @Test
    fun `different direction or account is not a duplicate`() {
        val stored = listOf(Rec(4, 5_000, "CREDIT", null, "1234", t0))
        assertNull(DedupEngine.findDuplicate(ParsedPayment(5_000, Direction.DEBIT), t0, stored))
        val stored2 = listOf(Rec(5, 5_000, "DEBIT", null, "9999", t0))
        assertNull(DedupEngine.findDuplicate(ParsedPayment(5_000, Direction.DEBIT, accountLast4 = "1234"), t0, stored2))
    }
}
