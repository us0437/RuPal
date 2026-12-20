package com.rupal.app.capture

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.rupal.app.rupal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Picks up new SBI SMS as they arrive. Everything else is ignored without being stored. */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        // Long SMS arrive in parts; join the parts per sender.
        val bySender = messages.groupBy { it.originatingAddress.orEmpty() }
        val pending = goAsync()
        val recorder = context.rupal.recorder
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                bySender.forEach { (sender, parts) ->
                    val body = parts.joinToString("") { it.messageBody.orEmpty() }
                    val time = parts.first().timestampMillis
                    recorder.recordSms(sender, body, time)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

/** Reads SBI messages already in the inbox (last [days] days) so the test has data from day one. */
object SmsInboxScanner {

    data class ScanResult(val sbiMessages: Int, val newlySaved: Int)

    suspend fun scan(context: Context, days: Int = 90): ScanResult = withContext(Dispatchers.IO) {
        val since = System.currentTimeMillis() - days * 24L * 60 * 60 * 1000
        val recorder = context.rupal.recorder
        var sbi = 0
        var saved = 0
        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
            "${Telephony.Sms.DATE} > ?",
            arrayOf(since.toString()),
            "${Telephony.Sms.DATE} ASC",
        )?.use { cursor ->
            val addressCol = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val bodyCol = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val dateCol = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
            while (cursor.moveToNext()) {
                val address = cursor.getString(addressCol).orEmpty()
                if (!address.uppercase().contains("SBI")) continue
                sbi++
                val result = recorder.recordSms(address, cursor.getString(bodyCol).orEmpty(), cursor.getLong(dateCol))
                if (result is RecordResult.Saved) saved++
            }
        }
        ScanResult(sbi, saved)
    }
}
