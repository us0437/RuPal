package com.rupal.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rupal.app.capture.LogExporter
import com.rupal.app.capture.RuPalNotificationListener
import com.rupal.app.capture.SmsInboxScanner
import com.rupal.app.data.CaptureEvent
import com.rupal.app.data.Source
import com.rupal.app.parse.Money
import com.rupal.app.rupal
import com.rupal.app.ui.theme.RuPalColors
import com.rupal.app.ui.theme.RuPalType
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** v0.1 capture test: shows what RuPal can see from each source, so the parsers can be tuned. */
@Composable
fun SpikeScreen(noScreenLock: Boolean) {
    val context = LocalContext.current
    val dao = remember { context.rupal.database.captureDao() }
    val events by remember { dao.observeAll() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()

    var smsGranted by remember { mutableStateOf(hasSmsPermission(context)) }
    var listenerOn by remember { mutableStateOf(isListenerEnabled(context)) }
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        smsGranted = hasSmsPermission(context)
        listenerOn = isListenerEnabled(context)
        onPauseOrDispose { }
    }

    val scan: () -> Unit = {
        status = "Reading SBI messages…"
        scope.launch {
            val result = SmsInboxScanner.scan(context)
            status = "Found ${result.sbiMessages} SBI messages from the last 90 days · ${result.newlySaved} new"
        }
    }
    val smsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        smsGranted = grants.values.all { it }
        if (smsGranted) scan() else status = "SMS permission wasn't given"
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            runCatching { LogExporter.export(context, uri, dao.all()) }
                .onSuccess { status = "Exported. Digits are masked; check names before sharing." }
                .onFailure { status = "Export failed: ${it.message}" }
        }
    }

    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val dir = LocalLayoutDirection.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = insets.calculateStartPadding(dir) + 20.dp,
            end = insets.calculateEndPadding(dir) + 20.dp,
            top = insets.calculateTopPadding() + 16.dp,
            bottom = insets.calculateBottomPadding() + 32.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Wordmark()
                Spacer(Modifier.weight(1f))
                Chip("Capture test · v0.1", RuPalColors.Brass, RuPalColors.BrassTint)
            }
        }
        item {
            Text(
                "This build only collects. Use your phone normally for about a week; every payment RuPal can " +
                    "see appears below. Everything stays encrypted on this phone.",
                style = RuPalType.Body, color = RuPalColors.Muted,
            )
        }
        if (noScreenLock) item {
            RaisedCard(tint = RuPalColors.AmberTint) {
                Text("Your phone has no screen lock", style = RuPalType.Heading, color = RuPalColors.Amber)
                Text("Set a fingerprint or PIN in Settings so RuPal can lock itself.", style = RuPalType.Small, color = RuPalColors.Muted)
            }
        }

        item { SectionLabel("Sources") }
        item {
            SourceCard(
                title = "Shared receipts",
                count = events.count { it.source == Source.SHARE },
                state = "On",
                stateColor = RuPalColors.Sage,
                hint = "After paying, tap Share on the GPay or PhonePe receipt and pick RuPal · Log expense.",
            )
        }
        item {
            SourceCard(
                title = "SBI SMS",
                count = events.count { it.source == Source.SMS },
                state = if (smsGranted) "On" else "Off",
                stateColor = if (smsGranted) RuPalColors.Sage else RuPalColors.Dim,
                hint = if (smsGranted) "New SBI messages are read as they arrive. OTPs are never stored."
                else "Lets RuPal read SBI debit and credit messages. Nothing else is stored.",
                action = if (smsGranted) "Re-scan last 90 days" else "Allow SMS and scan",
                onAction = {
                    if (smsGranted) scan()
                    else smsLauncher.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS))
                },
            )
        }
        item {
            SourceCard(
                title = "Payment notifications",
                count = events.count { it.source == Source.NOTIFICATION },
                state = if (listenerOn) "On" else "Off",
                stateColor = if (listenerOn) RuPalColors.Sage else RuPalColors.Dim,
                hint = if (listenerOn) "Reading notifications from GPay, PhonePe, Paytm, BHIM, YONO and CRED only."
                else "If Android says “Restricted setting”: open App info for RuPal → ⋮ → Allow restricted settings, then try again.",
                action = if (listenerOn) null else "Turn on",
                onAction = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
            )
        }
        status?.let { item { Text(it, style = RuPalType.Small, color = RuPalColors.Brass) } }

        item {
            val dupes = events.count { it.duplicateOfId != null }
            SectionLabel(
                "Captured · ${events.size}" +
                    if (dupes > 0) " · $dupes duplicate${if (dupes == 1) "" else "s"} flagged" else ""
            )
        }
        if (events.isEmpty()) item {
            Text("Nothing yet. Share a receipt or allow SMS to see the first items.", style = RuPalType.Small, color = RuPalColors.Dim)
        }
        items(events, key = { it.id }) { EventCard(it) }

        item { Spacer(Modifier.height(6.dp)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineButton("Export masked log", Modifier.weight(1f)) {
                    exportLauncher.launch("rupal-capture-log.json")
                }
                OutlineButton("Delete everything", Modifier.weight(1f), color = RuPalColors.Coral) { confirmDelete = true }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete everything?", style = RuPalType.Heading) },
            text = { Text("Every captured item is removed from this phone. This can't be undone.", style = RuPalType.Body) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch { dao.deleteAll(); status = "All captured items deleted" }
                }) { Text("Delete", color = RuPalColors.Coral) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
            containerColor = RuPalColors.SurfaceHigh,
        )
    }
}

@Composable
private fun SourceCard(
    title: String,
    count: Int,
    state: String,
    stateColor: androidx.compose.ui.graphics.Color,
    hint: String,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    RaisedCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = RuPalType.Heading, color = RuPalColors.Ivory, modifier = Modifier.weight(1f))
            Text(state, style = RuPalType.Small, color = stateColor)
            Spacer(Modifier.weight(0.05f))
            Text("$count", style = RuPalType.Amount, color = RuPalColors.Ivory)
        }
        Text(hint, style = RuPalType.Small, color = RuPalColors.Muted)
        if (action != null) BrassButton(action, Modifier.fillMaxWidth(), onClick = onAction)
    }
}

@Composable
private fun EventCard(e: CaptureEvent) {
    var expanded by rememberSaveable(e.id) { mutableStateOf(false) }
    RaisedCard(modifier = Modifier.fillMaxWidth().animateContentSize().clickable { expanded = !expanded }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val (label, fg, bg) = sourceStyle(e)
            Chip(label, fg, bg)
            Spacer(Modifier.weight(1f))
            Text(TIME.format(Instant.ofEpochMilli(e.receivedAt)), style = RuPalType.Small, color = RuPalColors.Dim)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(e.counterparty ?: "Unknown payee", style = RuPalType.Heading, color = RuPalColors.Ivory)
                val (verdict, color) = verdictStyle(e)
                Text(verdict, style = RuPalType.Small, color = color)
            }
            e.amountPaise?.let {
                val credit = e.direction == "CREDIT"
                Text(
                    (if (credit) "+" else "−") + Money.format(it),
                    style = RuPalType.Amount,
                    color = if (credit) RuPalColors.Sage else RuPalColors.Ivory,
                )
            }
        }
        if (e.duplicateOfId != null) {
            Chip("Duplicate of #${e.duplicateOfId} · won't be counted twice", RuPalColors.Amber, RuPalColors.AmberTint)
        }
        if (expanded) {
            Text("#${e.id} · what RuPal read", style = RuPalType.Label, color = RuPalColors.Dim)
            Text(e.rawText, style = RuPalType.Small, color = RuPalColors.Muted)
        }
    }
}

private fun sourceStyle(e: CaptureEvent): Triple<String, androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color> =
    when (e.source) {
        Source.SMS -> Triple("SBI SMS", RuPalColors.Sky, RuPalColors.SkyTint)
        Source.NOTIFICATION -> Triple(
            RuPalNotificationListener.APP_LABELS[e.origin] ?: "Notification", RuPalColors.Sage, RuPalColors.SageTint,
        )
        else -> Triple("Receipt · ${e.origin}", RuPalColors.Brass, RuPalColors.BrassTint)
    }

private fun verdictStyle(e: CaptureEvent): Pair<String, androidx.compose.ui.graphics.Color> = when (e.verdict) {
    "RECEIPT" -> "Verified receipt · ${e.receiptScore}/4 checks" to RuPalColors.Sage
    "NOT_RECEIPT" -> "Not a receipt · ${e.receiptScore}/4 checks (test sample)" to RuPalColors.Coral
    "FAILED" -> "Failed payment · never counted" to RuPalColors.Coral
    "PENDING" -> "Pending payment" to RuPalColors.Amber
    "PARSED" -> listOfNotNull("Read", e.accountLast4?.let { "A/c ••$it" }, e.upiRef?.let { "Ref ••${it.takeLast(4)}" })
        .joinToString(" · ") to RuPalColors.Muted
    else -> "Couldn't find an amount" to RuPalColors.Dim
}

private val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM, h:mm a").withZone(ZoneId.systemDefault())

private fun hasSmsPermission(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED

private fun isListenerEnabled(context: Context) =
    NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
