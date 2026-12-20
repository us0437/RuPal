package com.rupal.app.parse

import com.rupal.app.parse.ReceiptDetector.Verdict
import org.junit.Assert.assertEquals
import org.junit.Test

class ReceiptDetectorTest {

    private val gpayReceipt = """
        ₹249
        Paid to Blinkit
        blinkit@hdfcbank
        Completed
        21 Dec 2026, 8:42 pm
        UPI transaction ID
        436122879054
        To: Blinkit
        From: State Bank of India
        Google transaction ID
        CICAgKj7tYmXQA
        Powered by UPI
        G Pay
    """.trimIndent()

    @Test
    fun `real receipt passes all four checks`() {
        val r = ReceiptDetector.analyze(gpayReceipt)
        assertEquals(Verdict.RECEIPT, r.verdict)
        assertEquals(4, r.score)
        assertEquals(24_900L, r.payment.amountPaise)
        assertEquals("436122879054", r.payment.upiRef)
        assertEquals("Blinkit", r.payment.counterparty)
        assertEquals(Direction.DEBIT, r.payment.direction)
        assertEquals("Google Pay", r.appHint)
    }

    @Test
    fun `misread rupee sign still finds the amount`() {
        val r = ReceiptDetector.analyze(gpayReceipt.replace("₹249", "Z249"))
        assertEquals(Verdict.RECEIPT, r.verdict)
        assertEquals(24_900L, r.payment.amountPaise)
    }

    @Test
    fun `holiday photo is rejected`() {
        val r = ReceiptDetector.analyze("Goa 2025\nBeach day with friends")
        assertEquals(Verdict.NOT_RECEIPT, r.verdict)
        assertEquals(0, r.score)
    }

    @Test
    fun `chat screenshot asking for money is rejected`() {
        val r = ReceiptDetector.analyze("Rahul: send me ₹500 for dinner\nMe: ok tonight")
        assertEquals(Verdict.NOT_RECEIPT, r.verdict)
    }

    @Test
    fun `failed payment is detected`() {
        val r = ReceiptDetector.analyze("₹500\nPayment failed\nUPI transaction ID 436122879000\nTo: Aman")
        assertEquals(Verdict.FAILED, r.verdict)
    }

    @Test
    fun `pending payment is detected`() {
        val r = ReceiptDetector.analyze("PhonePe\n₹120\nPayment pending\nTransaction ID 436122870001\nPaid to Rapido")
        assertEquals(Verdict.PENDING, r.verdict)
    }

    @Test
    fun `money received receipt is a credit`() {
        val r = ReceiptDetector.analyze(
            "₹2,000\nReceived from Papa\npapa@oksbi\nUPI transaction ID 436199990000\nGoogle Pay"
        )
        assertEquals(Verdict.RECEIPT, r.verdict)
        assertEquals(Direction.CREDIT, r.payment.direction)
    }
}
