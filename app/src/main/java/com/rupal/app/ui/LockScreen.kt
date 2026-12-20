package com.rupal.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupal.app.ui.theme.RuPalColors
import com.rupal.app.ui.theme.RuPalType

@Composable
fun LockScreen(message: String?, onUnlock: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Wordmark(size = 44)
        Spacer(Modifier.height(10.dp))
        Text("Locked", style = RuPalType.Body, color = RuPalColors.Muted)
        if (message != null) {
            Spacer(Modifier.height(16.dp))
            Text(message, style = RuPalType.Small, color = RuPalColors.Coral, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(32.dp))
        BrassButton("Unlock", modifier = Modifier.fillMaxWidth(), onClick = onUnlock)
    }
}

@Composable
fun Wordmark(size: Int = 28) {
    Text(
        buildAnnotatedString {
            append("Ru")
            withStyle(SpanStyle(color = RuPalColors.Brass)) { append("Pal") }
        },
        style = RuPalType.Title.copy(fontSize = size.sp),
        color = RuPalColors.Ivory,
    )
}
