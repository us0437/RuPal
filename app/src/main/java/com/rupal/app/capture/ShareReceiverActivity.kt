package com.rupal.app.capture

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.rupal.app.parse.ReceiptDetector
import com.rupal.app.rupal
import com.rupal.app.ui.RuPalBackground
import com.rupal.app.ui.ShareResultScreen
import com.rupal.app.ui.theme.RuPalTheme
import kotlinx.coroutines.launch

/** Receives a shared receipt image (or text), reads it on the phone and checks it's a real receipt. */
class ShareReceiverActivity : ComponentActivity() {

    sealed interface UiState {
        data object Reading : UiState
        data class Ready(val text: String, val result: ReceiptDetector.Result) : UiState
        data class Saved(val result: ReceiptDetector.Result, val duplicateOfId: Long?, val alreadySeen: Boolean) : UiState
        data class Error(val message: String) : UiState
    }

    private var state by mutableStateOf<UiState>(UiState.Reading)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent {
            RuPalTheme {
                RuPalBackground {
                    ShareResultScreen(state = state, onSave = ::save, onClose = ::finish)
                }
            }
        }
        if (savedInstanceState == null) read(intent)
    }

    private fun read(intent: Intent) {
        lifecycleScope.launch {
            state = try {
                val text = when {
                    intent.type?.startsWith("image/") == true -> {
                        val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                            ?: error("No image was shared")
                        OcrEngine.recognize(this@ShareReceiverActivity, uri)
                    }
                    else -> intent.getStringExtra(Intent.EXTRA_TEXT) ?: error("Nothing was shared")
                }
                if (text.isBlank()) UiState.Error("No text could be read from this image.")
                else UiState.Ready(text, ReceiptDetector.analyze(text))
            } catch (e: Exception) {
                UiState.Error(e.message ?: "This image couldn't be read.")
            }
        }
    }

    private fun save() {
        val ready = state as? UiState.Ready ?: return
        lifecycleScope.launch {
            val outcome = rupal.recorder.recordShare(ready.text, ready.result, System.currentTimeMillis())
            state = when (outcome) {
                is RecordResult.Saved -> UiState.Saved(ready.result, outcome.duplicateOfId, alreadySeen = false)
                RecordResult.AlreadySeen -> UiState.Saved(ready.result, null, alreadySeen = true)
                RecordResult.Ignored -> UiState.Error("This couldn't be saved.")
            }
        }
    }
}
