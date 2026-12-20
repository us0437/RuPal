package com.rupal.app.parse

/**
 * Decides whether text read from a shared image (or shared text) is a real UPI payment receipt,
 * and pulls out its fields. Four independent checks; a receipt needs at least three, including
 * the amount and the transaction ID.
 */
object ReceiptDetector {

    enum class Verdict { RECEIPT, NOT_RECEIPT, FAILED, PENDING }

    data class Check(val name: String, val passed: Boolean, val detail: String? = null)

    data class Result(
        val verdict: Verdict,
        val score: Int,
        val checks: List<Check>,
        val payment: ParsedPayment,
        val appHint: String?,
    )

    fun analyze(text: String): Result {
        val lower = text.lowercase()
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }

        val success = SUCCESS.containsMatchIn(lower)
        val failed = FAILED.containsMatchIn(lower)
        val pending = PENDING.containsMatchIn(lower)
        val confirmed = CONFIRMED.containsMatchIn(lower)
        val amountPaise = findAmount(text, lines)

        val txnId = TXN_LABELLED.find(text)?.groupValues?.get(1) ?: STANDALONE_12.find(text)?.value
        // Prefer the payee's name ("Paid to Blinkit"); fall back to the UPI ID.
        val payee = PAYEE_LABELLED.find(text)?.groupValues?.get(1)?.trim()?.takeIf { it.length >= 2 }
            ?: VPA.find(text)?.value

        val markers = LAYOUT_MARKERS.count { lower.contains(it) }
        val appHint = APP_NAMES.entries.firstOrNull { (key, _) -> lower.contains(key) }?.value

        val checks = listOf(
            Check("Amount and status", amountPaise != null && (success || failed || pending),
                amountPaise?.let { Money.format(it) }),
            Check("UPI transaction ID", txnId != null, txnId),
            Check("Payee or UPI ID", payee != null, payee),
            Check("Receipt layout", markers >= 2, appHint ?: if (markers > 0) "$markers labels" else null),
        )
        val score = checks.count { it.passed }

        val verdict = when {
            failed && amountPaise != null -> Verdict.FAILED
            pending && !confirmed && amountPaise != null -> Verdict.PENDING
            score >= 3 && amountPaise != null && txnId != null -> Verdict.RECEIPT
            else -> Verdict.NOT_RECEIPT
        }

        val direction = if (RECEIVED.containsMatchIn(lower)) Direction.CREDIT else Direction.DEBIT
        return Result(
            verdict = verdict,
            score = score,
            checks = checks,
            payment = ParsedPayment(
                amountPaise = amountPaise,
                direction = if (amountPaise != null) direction else null,
                counterparty = payee,
                upiRef = txnId,
            ),
            appHint = appHint,
        )
    }

    private fun findAmount(text: String, lines: List<String>): Long? {
        CURRENCY_AMOUNT.find(text)?.groupValues?.get(1)?.let(Money::toPaise)?.let { return it }
        // OCR often misreads the ₹ sign; fall back to a line near the top that is just a number.
        return lines.take(10).firstNotNullOfOrNull { BARE_AMOUNT_LINE.matchEntire(it)?.groupValues?.get(1) }
            ?.let(Money::toPaise)
    }

    private val SUCCESS = Regex("\\b(?:paid|payment successful|successful|completed|success|sent|received)\\b")
    /** Words that settle a payment as done; "paid to" alone doesn't, since pending receipts show it too. */
    private val CONFIRMED = Regex("\\b(?:payment successful|successful|completed|success)\\b")
    private val FAILED = Regex("\\b(?:failed|declined|unsuccessful)\\b")
    private val PENDING = Regex("\\b(?:pending|processing|in progress)\\b")
    private val RECEIVED = Regex("\\b(?:received from|money received|you received)\\b")

    private val CURRENCY_AMOUNT = Regex("(?:₹|Rs\\.?|INR)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE)
    private val BARE_AMOUNT_LINE = Regex("^[₹%?zZ]?\\s*([0-9]{1,3}(?:,[0-9]{2,3})*(?:\\.[0-9]{2})?)$")

    private val TXN_LABELLED = Regex(
        "(?:UPI\\s*(?:transaction|txn|ref(?:erence)?)\\s*(?:ID|No\\.?|number)?|UTR(?:\\s*No\\.?)?|Transaction\\s*ID|Txn\\s*ID|Reference\\s*(?:ID|No\\.?))\\s*[:\\-]?\\s*([0-9]{12})\\b",
        RegexOption.IGNORE_CASE,
    )
    private val STANDALONE_12 = Regex("(?<![0-9])[0-9]{12}(?![0-9])")
    private val VPA = Regex("[A-Za-z0-9.\\-_]{2,}@[A-Za-z]{2,}")
    private val PAYEE_LABELLED = Regex(
        "\\b(?:Paid to|Sent to|Received from|To|From)\\s*:?\\s*\\n?\\s*([A-Z][A-Za-z .&'\\-]{1,40})",
    )

    private val LAYOUT_MARKERS = listOf(
        "google pay", "gpay", "g pay", "phonepe", "paytm", "bhim",
        "upi transaction id", "google transaction id", "transaction id", "utr",
        "banking name", "debited from", "credited to", "powered by upi", "upi lite",
    )
    private val APP_NAMES = linkedMapOf(
        "google pay" to "Google Pay", "gpay" to "Google Pay", "g pay" to "Google Pay",
        "phonepe" to "PhonePe", "paytm" to "Paytm", "bhim" to "BHIM",
    )
}
