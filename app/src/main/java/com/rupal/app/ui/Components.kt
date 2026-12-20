package com.rupal.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.geometry.Offset
import com.rupal.app.ui.theme.RuPalColors
import com.rupal.app.ui.theme.RuPalType

/** Soft light falling from the top of the screen. */
@Composable
fun RuPalBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RuPalColors.Bg)
            .background(
                Brush.radialGradient(
                    colors = listOf(RuPalColors.BgTop, Color.Transparent),
                    center = Offset(540f, -80f),
                    radius = 1400f,
                )
            ),
        content = content,
    )
}

/** A raised card: drop shadow, top-lit gradient and a thin highlight along the top edge. */
@Composable
fun RaisedCard(
    modifier: Modifier = Modifier,
    tint: Color? = null,
    corner: Dp = 22.dp,
    elevation: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    val fill = if (tint != null) Brush.verticalGradient(listOf(tint, tint))
    else Brush.verticalGradient(listOf(RuPalColors.SurfaceTop, RuPalColors.Surface))
    Column(
        modifier = modifier
            .shadow(elevation, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(fill)
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.09f), RuPalColors.Line)), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

/** Primary action: brass with a light top edge and a warm glow. */
@Composable
fun BrassButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .shadow(if (enabled) 10.dp else 0.dp, shape, ambientColor = RuPalColors.Brass, spotColor = RuPalColors.Brass)
            .clip(shape)
            .background(
                if (enabled) Brush.verticalGradient(listOf(RuPalColors.BrassLight, RuPalColors.BrassDeep))
                else Brush.verticalGradient(listOf(RuPalColors.SurfaceHigh, RuPalColors.SurfaceHigh))
            )
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.4f), Color.Transparent)), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = RuPalType.Button, color = if (enabled) RuPalColors.BrassInk else RuPalColors.Dim)
    }
}

/** Secondary action: outlined, sits flat on the surface. */
@Composable
fun OutlineButton(text: String, modifier: Modifier = Modifier, color: Color = RuPalColors.Ivory, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .border(1.dp, RuPalColors.Line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = RuPalType.Button.copy(fontSize = 14.sp), color = color)
    }
}

/** Small pill label, e.g. the source of a captured item. */
@Composable
fun Chip(text: String, fg: Color, bg: Color) {
    Text(
        text = text,
        style = RuPalType.Small.copy(fontWeight = FontWeight.Bold),
        color = fg,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    )
}

@Composable
fun SectionLabel(text: String, color: Color = RuPalColors.Dim) {
    Text(text.uppercase(), style = RuPalType.Label, color = color, modifier = Modifier.fillMaxWidth())
}

