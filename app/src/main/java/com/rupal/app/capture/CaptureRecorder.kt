package com.rupal.app.capture

import com.rupal.app.data.CaptureDao
import com.rupal.app.data.CaptureEvent
import com.rupal.app.data.Source
import com.rupal.app.data.Verdicts
import com.rupal.app.parse.DedupEngine
import com.rupal.app.parse.ParsedPayment
import com.rupal.app.parse.ReceiptDetector
import com.rupal.app.parse.SbiSmsParser
import java.security.MessageDigest

sealed interface RecordResult {
    /** Not a payment source RuPal watches, or an OTP/PIN message (never stored). */
    data object Ignored : RecordResult
    /** This exact message was already captured earlier (e.g. inbox re-scan). */
    data object AlreadySeen : RecordResult
    /** Stored. [duplicateOfId] is set when the same payment already arrived from another source. */
    data class Saved(val id: Long, val duplicateOfId: Long?) : RecordResult
}

/** Single entry point for every capture source: parse, check for duplicates, store encrypted. */
class CaptureRecorder(private val dao: CaptureDao) {

    suspend fun recordSms(sender: String, body: String, timestamp: Long): RecordResult {
        if (!SbiSmsParser.isFromSbi(sender) || SbiSmsParser.isSensitive(body)) return RecordResult.Ignored
        val hash = sha256("sms|$sender|$body")
        if (dao.countByHash(hash) > 0) return RecordResult.AlreadySeen
        val parsed = SbiSmsParser.parse(body)
        return save(Source.SMS, sender, body, timestamp, parsed, null,
            if (parsed != null) Verdicts.PARSED else Verdicts.UNPARSED, hash)
    }

    suspend fun recordNotification(packageName: String, text: String, timestamp: Long): RecordResult {
        if (text.isBlank() || SbiSmsParser.isSensitive(text)) return RecordResult.Ignored
        val hash = sha256("notif|$packageName|$text")
        if (dao.countByHash(hash) > 0) return RecordResult.AlreadySeen
        val parsed = SbiSmsParser.parse(text)
        return save(Source.NOTIFICATION, packageName, text, timestamp, parsed, null,
            if (parsed != null) Verdicts.PARSED else Verdicts.UNPARSED, hash)
    }

    suspend fun recordShare(text: String, result: ReceiptDetector.Result, timestamp: Long): RecordResult {
        val hash = sha256("share|$text")
        if (dao.countByHash(hash) > 0) return RecordResult.AlreadySeen
        val origin = result.appHint ?: "Shared image"
        return save(Source.SHARE, origin, text, timestamp, result.payment, result.score, result.verdict.name, hash)
    }

    private suspend fun save(
        source: String,
        origin: String,
        text: String,
        timestamp: Long,
        parsed: ParsedPayment?,
        score: Int?,
        verdict: String,
        hash: String,
    ): RecordResult {
        val countsAsPayment = parsed != null && verdict != ReceiptDetector.Verdict.NOT_RECEIPT.name &&
            verdict != ReceiptDetector.Verdict.FAILED.name
        val duplicate = if (countsAsPayment) findDuplicate(parsed, timestamp) else null
        val id = dao.insert(
            CaptureEvent(
                source = source,
                origin = origin,
                receivedAt = timestamp,
                rawText = text,
                amountPaise = parsed?.amountPaise,
                direction = parsed?.direction?.name,
                counterparty = parsed?.counterparty,
                upiRef = parsed?.upiRef,
                accountLast4 = parsed?.accountLast4,
                receiptScore = score,
                verdict = verdict,
                duplicateOfId = duplicate?.id,
                textHash = hash,
            )
        )
        return RecordResult.Saved(id, duplicate?.id)
    }

    private suspend fun findDuplicate(parsed: ParsedPayment, timestamp: Long): CaptureEvent? {
        parsed.upiRef?.let { ref -> dao.byRef(ref)?.let { return it } }
        val window = DedupEngine.SAME_PAYMENT_WINDOW_MS
        val candidates = dao.dedupCandidates(timestamp - window, timestamp + window)
        return DedupEngine.findDuplicate(parsed, timestamp, candidates)
    }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
}
