package com.rupal.app.capture

import android.content.Context
import android.net.Uri
import com.rupal.app.BuildConfig
import com.rupal.app.data.CaptureEvent
import com.rupal.app.parse.Redactor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * Writes the capture log to a file the user picks, with account numbers, phone numbers and
 * references masked. Used to share samples for tuning the parsers. Nothing is sent anywhere.
 */
object LogExporter {

    suspend fun export(context: Context, target: Uri, events: List<CaptureEvent>) = withContext(Dispatchers.IO) {
        val items = JSONArray()
        events.forEach { e ->
            items.put(
                JSONObject()
                    .put("id", e.id)
                    .put("source", e.source)
                    .put("origin", e.origin)
                    .put("receivedAt", Instant.ofEpochMilli(e.receivedAt).toString())
                    .put("text", Redactor.redact(e.rawText))
                    .put("amountPaise", e.amountPaise ?: JSONObject.NULL)
                    .put("direction", e.direction ?: JSONObject.NULL)
                    .put("counterparty", e.counterparty?.let(Redactor::redact) ?: JSONObject.NULL)
                    .put("upiRefLast4", e.upiRef?.takeLast(4) ?: JSONObject.NULL)
                    .put("accountLast4", e.accountLast4 ?: JSONObject.NULL)
                    .put("receiptScore", e.receiptScore ?: JSONObject.NULL)
                    .put("verdict", e.verdict)
                    .put("duplicateOfId", e.duplicateOfId ?: JSONObject.NULL)
            )
        }
        val root = JSONObject()
            .put("app", "RuPal")
            .put("version", BuildConfig.VERSION_NAME)
            .put("exportedAt", Instant.now().toString())
            .put("note", "Digits are masked. Review names before sharing.")
            .put("events", items)
        context.contentResolver.openOutputStream(target, "wt")?.use { it.write(root.toString(2).toByteArray()) }
            ?: error("Could not open the export file")
    }
}
