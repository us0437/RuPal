package com.rupal.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupal.app.capture.ShareReceiverActivity.UiState
import com.rupal.app.parse.Money
import com.rupal.app.parse.ReceiptDetector
import com.rupal.app.parse.ReceiptDetector.Verdict
import com.rupal.app.ui.theme.RuPalColors
import com.rupal.app.ui.theme.RuPalType

@Composable
fun ShareResultScreen(state: UiState, onSave: () -> Unit, onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionLabel("New expense", RuPalColors.Dim)
        when (state) {
            UiState.Reading -> Column(
                Modifier.fillMaxWidth().padding(top = 80.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CircularProgressIndicator(color = RuPalColors.Brass)
                Text("Reading the receipt on this phone…", style = RuPalType.Body, color = RuPalColors.Muted)
            }
            is UiState.Error -> {
                RaisedCard(tint = RuPalColors.CoralTint) {
                    Text("Couldn't read this", style = RuPalType.Heading, color = RuPalColors.Coral)
                    Text(state.message, style = RuPalType.Small, color = RuPalColors.Muted)
                }
                OutlineButton("Close", Modifier.fillMaxWidth(), onClick = onClose)
            }
            is UiState.Ready -> ReadyContent(state, onSave, onClose)
            is UiState.Saved -> SavedContent(state, onClose)
        }
    }
}

@Composable
private fun ReadyContent(state: UiState.Ready, onSave: () -> Unit, onClose: () -> Unit) {
    val result = state.result
    AmountHeader(result)
    when (result.verdict) {
        Verdict.RECEIPT -> ChecksCard(result, RuPalColors.SageTint, RuPalColors.Sage, "Verified payment receipt")
        Verdict.PENDING -> ChecksCard(result, RuPalColors.AmberTint, RuPalColors.Amber, "Payment is still pending")
        Verdict.FAILED -> ChecksCard(result, RuPalColors.CoralTint, RuPalColors.Coral, "This payment failed. It won't be counted.")
        Verdict.NOT_RECEIPT -> ChecksCard(result, RuPalColors.CoralTint, RuPalColors.Coral, "This doesn't look like a payment receipt")
    }
    RawText(state.text)
    Spacer(Modifier.height(4.dp))
    when (result.verdict) {
        Verdict.RECEIPT, Verdict.PENDING -> BrassButton("Save to capture log", Modifier.fillMaxWidth(), onClick = onSave)
        Verdict.FAILED, Verdict.NOT_RECEIPT -> {
            OutlineButton("Save as a test sample", Modifier.fillMaxWidth(), onClick = onSave)
            Text(
                "Test samples help tune the receipt check. They're marked as not counted.",
                style = RuPalType.Small, color = RuPalColors.Dim,
            )
        }
    }
    OutlineButton("Cancel", Modifier.fillMaxWidth(), onClick = onClose)
}

@Composable
private fun AmountHeader(result: ReceiptDetector.Result) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        result.payment.counterparty?.let {
            Text("Paid to $it", style = RuPalType.Body, color = RuPalColors.Muted, textAlign = TextAlign.Center)
        }
        Text(
            result.payment.amountPaise?.let(Money::format) ?: "—",
            style = RuPalType.Display.copy(fontSize = 52.sp),
            color = RuPalColors.Ivory,
        )
        result.appHint?.let { Text("From $it", style = RuPalType.Small, color = RuPalColors.Dim) }
    }
}

@Composable
private fun ChecksCard(result: ReceiptDetector.Result, tint: androidx.compose.ui.graphics.Color, accent: androidx.compose.ui.graphics.Color, title: String) {
    RaisedCard(tint = tint) {
        Text(title, style = RuPalType.Heading, color = RuPalColors.Ivory)
        Text("${result.score} of 4 checks passed · read on this phone", style = RuPalType.Small, color = accent)
        result.checks.forEach { check ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (check.passed) "✓" else "✕", style = RuPalType.Small, color = if (check.passed) RuPalColors.Sage else RuPalColors.Coral)
                Text(check.name, style = RuPalType.Small, color = RuPalColors.Ivory, modifier = Modifier.weight(1f))
                check.detail?.let { Text(it, style = RuPalType.Small, color = RuPalColors.Muted) }
            }
        }
    }
}

@Composable
private fun RawText(text: String) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clickable { open = !open }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(if (open) "Hide what RuPal read" else "Show what RuPal read", style = RuPalType.Small, color = RuPalColors.Brass)
        if (open) Text(text, style = RuPalType.Small, color = RuPalColors.Muted)
    }
}

@Composable
private fun SavedContent(state: UiState.Saved, onClose: () -> Unit) {
    AmountHeader(state.result)
    when {
        state.alreadySeen -> RaisedCard(tint = RuPalColors.AmberTint) {
            Text("Already captured", style = RuPalType.Heading, color = RuPalColors.Amber)
            Text("You shared this exact receipt before. Nothing was added.", style = RuPalType.Small, color = RuPalColors.Muted)
        }
        state.duplicateOfId != null -> RaisedCard(tint = RuPalColors.AmberTint) {
            Text("Same payment as #${state.duplicateOfId}", style = RuPalType.Heading, color = RuPalColors.Amber)
            Text("RuPal already has this payment from another source. It won't be counted twice.", style = RuPalType.Small, color = RuPalColors.Muted)
        }
        else -> RaisedCard(tint = RuPalColors.SageTint) {
            Text("Saved", style = RuPalType.Heading, color = RuPalColors.Sage)
            Text("The receipt image was not kept. Only the text RuPal read is stored, encrypted.", style = RuPalType.Small, color = RuPalColors.Muted)
        }
    }
    BrassButton("Done", Modifier.fillMaxWidth(), onClick = onClose)
}
