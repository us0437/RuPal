package com.rupal.app.parse

import java.math.BigDecimal
import java.math.RoundingMode

enum class Direction { DEBIT, CREDIT }

/** The fields RuPal extracts from any source (SMS, notification, receipt). Any of them may be missing. */
data class ParsedPayment(
    val amountPaise: Long? = null,
    val direction: Direction? = null,
    val counterparty: String? = null,
    val upiRef: String? = null,
    val accountLast4: String? = null,
) {
    val isEmpty: Boolean get() = amountPaise == null && direction == null
}

object Money {
    /** "1,240.50" -> 124050. Returns null for anything that isn't a positive amount. */
    fun toPaise(raw: String): Long? {
        val cleaned = raw.replace(",", "").trim().trimEnd('.')
        if (cleaned.isEmpty()) return null
        return try {
            val paise = BigDecimal(cleaned).movePointRight(2).setScale(0, RoundingMode.HALF_UP)
            paise.longValueExact().takeIf { it > 0 }
        } catch (e: NumberFormatException) {
            null
        } catch (e: ArithmeticException) {
            null
        }
    }

    /** 124050 -> "₹1,240.50", 24900 -> "₹249". Indian digit grouping. */
    fun format(paise: Long): String {
        val rupees = paise / 100
        val rest = paise % 100
        val digits = rupees.toString()
        val grouped = if (digits.length <= 3) digits else {
            val last3 = digits.takeLast(3)
            val head = digits.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
            "$head,$last3"
        }
        return if (rest == 0L) "₹$grouped" else "₹$grouped.${rest.toString().padStart(2, '0')}"
    }
}
