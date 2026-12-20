package com.rupal.app.parse

import kotlin.math.abs

/**
 * One payment can reach RuPal up to four ways (receipt, SBI SMS, notification, statement).
 * It must only ever be counted once.
 */
object DedupEngine {

    const val SAME_PAYMENT_WINDOW_MS = 10 * 60 * 1000L

    /** The minimum a stored record needs to expose for duplicate checks. */
    interface Record {
        val id: Long
        val amountPaise: Long?
        val direction: String?
        val upiRef: String?
        val accountLast4: String?
        val receivedAt: Long
    }

    /**
     * Returns the stored record this candidate duplicates, or null if it's new.
     * 1. Same UPI reference: always the same payment.
     * 2. No reference on one side: same amount, direction and account within 10 minutes.
     * Two different references are never the same payment.
     */
    fun <T : Record> findDuplicate(candidate: ParsedPayment, receivedAt: Long, existing: List<T>): T? {
        candidate.upiRef?.let { ref ->
            existing.firstOrNull { it.upiRef == ref }?.let { return it }
        }
        val amount = candidate.amountPaise ?: return null
        val direction = candidate.direction?.name ?: return null
        return existing.firstOrNull { record ->
            record.amountPaise == amount &&
                record.direction == direction &&
                (record.upiRef == null || candidate.upiRef == null) &&
                accountsCompatible(record.accountLast4, candidate.accountLast4) &&
                abs(record.receivedAt - receivedAt) <= SAME_PAYMENT_WINDOW_MS
        }
    }

    private fun accountsCompatible(a: String?, b: String?) = a == null || b == null || a == b
}
