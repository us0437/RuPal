package com.rupal.app.parse

/**
 * Parses SBI transaction SMS (UPI, IMPS, netbanking) and short payment-app notification texts.
 * Works on the message text alone, entirely on the device.
 */
object SbiSmsParser {

    /** SBI senders look like "VM-SBIUPI", "AD-SBIINB-S", "JD-CBSSBI-T". */
    fun isFromSbi(sender: String): Boolean = sender.uppercase().contains("SBI")

    /** OTPs and PIN messages are never stored, not even temporarily. */
    fun isSensitive(text: String): Boolean = SENSITIVE.containsMatchIn(text)

    fun parse(text: String): ParsedPayment? {
        val t = text.replace(WHITESPACE, " ").trim()
        if (t.isEmpty() || isSensitive(t)) return null

        val amount = AMOUNT_PATTERNS.firstNotNullOfOrNull { it.find(t)?.groupValues?.get(1) }
            ?.let(Money::toPaise)
        val direction = detectDirection(t)
        if (amount == null && direction == null) return null

        val account = ACCOUNT.find(t)?.groupValues?.get(1)?.takeLast(4)
        val ref = REF.find(t)?.groupValues?.get(1)
        val counterparty = findCounterparty(t, direction)

        return ParsedPayment(
            amountPaise = amount,
            direction = direction,
            counterparty = counterparty,
            upiRef = ref,
            accountLast4 = account,
        )
    }

    /** The earliest debit or credit keyword wins, which picks the user's side in IMPS messages. */
    private fun detectDirection(t: String): Direction? {
        val debit = DEBIT_WORDS.find(t)?.range?.first
        val credit = CREDIT_WORDS.find(t)?.range?.first
        return when {
            debit != null && (credit == null || debit < credit) -> Direction.DEBIT
            credit != null -> Direction.CREDIT
            else -> null
        }
    }

    private fun findCounterparty(t: String, direction: Direction?): String? {
        VPA.find(t)?.let { return it.value }
        val patterns = if (direction == Direction.CREDIT) CREDIT_PARTY else DEBIT_PARTY
        return patterns.firstNotNullOfOrNull { it.find(t)?.groupValues?.get(1)?.trim() }
            ?.takeIf { it.length >= 2 }
    }

    private val WHITESPACE = Regex("\\s+")
    private val SENSITIVE = Regex("\\bOTP\\b|one[- ]time password|\\bPIN\\b|verification code", RegexOption.IGNORE_CASE)

    private const val NUM = "([0-9][0-9,]*(?:\\.[0-9]{1,2})?)"
    private val AMOUNT_PATTERNS = listOf(
        Regex("(?:debited|credited|sent|received|paid|transferred)\\s+(?:by|for|with|of)?\\s*(?:Rs\\.?|INR|₹)\\s*$NUM", RegexOption.IGNORE_CASE),
        Regex("(?:Rs\\.?|INR|₹)\\s*$NUM", RegexOption.IGNORE_CASE),
        Regex("(?:debited|credited)\\s+(?:by|for|with)\\s+$NUM", RegexOption.IGNORE_CASE),
    )

    private val DEBIT_WORDS = Regex("\\b(?:debited|sent|paid|withdrawn|transferred|trf to|spent|deducted)\\b", RegexOption.IGNORE_CASE)
    private val CREDIT_WORDS = Regex("\\b(?:credited|received|deposited|refund(?:ed)?)\\b", RegexOption.IGNORE_CASE)

    private val ACCOUNT = Regex("(?:A/?C|a/c|Acct|account)\\s*(?:no\\.?)?\\s*[:\\-]?\\s*[Xx*]*\\s*([0-9]{3,6})\\b", RegexOption.IGNORE_CASE)
    private val REF = Regex(
        "(?:UPI\\s*Ref(?:\\s*No)?|Ref(?:erence)?\\s*(?:No\\.?|Number)?|Refno|RRN|UTR|Txn\\s*(?:ID|No\\.?))\\s*[:.\\-]?\\s*([0-9]{10,16})",
        RegexOption.IGNORE_CASE,
    )
    private val VPA = Regex("[A-Za-z0-9.\\-_]{2,}@[A-Za-z]{2,}")

    private const val PARTY = "([A-Za-z][A-Za-z0-9&.'\\- ]{1,40}?)"
    private const val STOP = "(?=\\s+(?:Ref|Refno|on|UPI|via|IMPS|NEFT|Avl|If)\\b|\\s*[.(]|$)"
    private val DEBIT_PARTY = listOf(
        Regex("trf to\\s+$PARTY$STOP", RegexOption.IGNORE_CASE),
        Regex("(?:transferred|paid|sent)\\s+to\\s+$PARTY$STOP", RegexOption.IGNORE_CASE),
        Regex("(?:Rs\\.?|INR|₹)\\s*[0-9][0-9,.]*\\s+to\\s+$PARTY$STOP", RegexOption.IGNORE_CASE),
    )
    private val CREDIT_PARTY = listOf(
        Regex("(?:received from|credited by|from)\\s+(?!Rs|INR|₹|[0-9])$PARTY$STOP", RegexOption.IGNORE_CASE),
        Regex("\\bby\\s+(?!Rs|INR|₹|[0-9])$PARTY$STOP", RegexOption.IGNORE_CASE),
    )
}
