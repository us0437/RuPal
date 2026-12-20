package com.rupal.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.rupal.app.parse.DedupEngine

object Source {
    const val SHARE = "SHARE"
    const val SMS = "SMS"
    const val NOTIFICATION = "NOTIFICATION"
}

object Verdicts {
    const val PARSED = "PARSED"
    const val UNPARSED = "UNPARSED"
}

/**
 * One captured item in the v0.1 capture test. Raw text is kept here (encrypted, on this phone only)
 * so the parsers can be tuned; from v0.3 the ledger stores parsed fields only.
 */
@Entity(
    tableName = "capture_events",
    indices = [Index("upiRef"), Index("receivedAt"), Index("textHash")],
)
data class CaptureEvent(
    @PrimaryKey(autoGenerate = true) override val id: Long = 0,
    val source: String,
    val origin: String,
    override val receivedAt: Long,
    val rawText: String,
    override val amountPaise: Long?,
    override val direction: String?,
    val counterparty: String?,
    override val upiRef: String?,
    override val accountLast4: String?,
    val receiptScore: Int?,
    val verdict: String,
    val duplicateOfId: Long?,
    val textHash: String,
) : DedupEngine.Record
