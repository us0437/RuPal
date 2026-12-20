package com.rupal.app.parse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SbiSmsParserTest {

    @Test
    fun `UPI debit SMS`() {
        val p = SbiSmsParser.parse(
            "Dear UPI user A/C X1234 debited by 250.0 on date 21Dec26 trf to BLINKIT Refno 436122879054. " +
                "If not u? call 1800111109. -SBI"
        )!!
        assertEquals(25_000L, p.amountPaise)
        assertEquals(Direction.DEBIT, p.direction)
        assertEquals("1234", p.accountLast4)
        assertEquals("436122879054", p.upiRef)
        assertEquals("BLINKIT", p.counterparty)
    }

    @Test
    fun `UPI credit SMS`() {
        val p = SbiSmsParser.parse(
            "Dear SBI UPI User, ur A/cX1234 credited by Rs2000 on 21Dec26 by RAHUL SHARMA (Ref no 436100001111)"
        )!!
        assertEquals(200_000L, p.amountPaise)
        assertEquals(Direction.CREDIT, p.direction)
        assertEquals("1234", p.accountLast4)
        assertEquals("436100001111", p.upiRef)
        assertEquals("RAHUL SHARMA", p.counterparty)
    }

    @Test
    fun `IMPS debit takes the user's side, not the receiver's`() {
        val p = SbiSmsParser.parse(
            "Dear Customer, Your a/c no. XXXXXXXX1234 is debited for Rs.1500.00 on 21-12-2026 and " +
                "a/c XXXXXXXX5678 credited (IMPS Ref no 612345678901). -SBI"
        )!!
        assertEquals(150_000L, p.amountPaise)
        assertEquals(Direction.DEBIT, p.direction)
        assertEquals("1234", p.accountLast4)
        assertEquals("612345678901", p.upiRef)
    }

    @Test
    fun `netbanking debit with balance uses the transaction amount`() {
        val p = SbiSmsParser.parse(
            "Your A/C XXXXX1234 Debited INR 1,240.50 on 21/12/26 -Transferred to AMAZON PAY. Avl Balance INR 10,000.00"
        )!!
        assertEquals(124_050L, p.amountPaise)
        assertEquals(Direction.DEBIT, p.direction)
        assertEquals("AMAZON PAY", p.counterparty)
    }

    @Test
    fun `payment app notification text`() {
        val p = SbiSmsParser.parse("₹2,000 received from Papa")!!
        assertEquals(200_000L, p.amountPaise)
        assertEquals(Direction.CREDIT, p.direction)
        assertEquals("Papa", p.counterparty)
    }

    @Test
    fun `VPA is preferred as counterparty`() {
        val p = SbiSmsParser.parse("A/c X1234 debited Rs 1240 to VPA swiggy@icici UPI Ref 612300004444")!!
        assertEquals("swiggy@icici", p.counterparty)
        assertEquals("612300004444", p.upiRef)
    }

    @Test
    fun `OTP messages are never parsed`() {
        val otp = "OTP for txn of Rs 500 at BLINKIT is 123456. Do not share. -SBI"
        assertTrue(SbiSmsParser.isSensitive(otp))
        assertNull(SbiSmsParser.parse(otp))
    }

    @Test
    fun `non transaction text returns null`() {
        assertNull(SbiSmsParser.parse("Your SBI YONO app has a new version available"))
    }

    @Test
    fun `sender detection`() {
        assertTrue(SbiSmsParser.isFromSbi("VM-SBIUPI"))
        assertTrue(SbiSmsParser.isFromSbi("JD-CBSSBI-T"))
        assertEquals(false, SbiSmsParser.isFromSbi("AD-HDFCBK"))
    }
}
