package com.rupal.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.rupal.app.R

/** "Midnight & brass": the palette from the approved UX canvas. */
object RuPalColors {
    val Bg = Color(0xFF0E1013)
    val BgTop = Color(0xFF1A1E25)
    val Surface = Color(0xFF16191E)
    val SurfaceTop = Color(0xFF1B1F25)
    val SurfaceHigh = Color(0xFF1D2127)
    val Recess = Color(0xFF0B0D10)
    val Line = Color(0xFF272C34)
    val Ivory = Color(0xFFF3EFE6)
    val Muted = Color(0xFFA0A5AD)
    val Dim = Color(0xFF8A9099)
    val Brass = Color(0xFFD6B67E)
    val BrassLight = Color(0xFFE4C994)
    val BrassDeep = Color(0xFFCDAA6C)
    val BrassInk = Color(0xFF1A1408)
    val BrassTint = Color(0xFF221F18)
    val Sage = Color(0xFF86C5A4)
    val SageTint = Color(0xFF142019)
    val Amber = Color(0xFFF0B35A)
    val AmberTint = Color(0xFF1E1A12)
    val Coral = Color(0xFFF2826A)
    val CoralTint = Color(0xFF241514)
    val Sky = Color(0xFF8EBBF0)
    val SkyTint = Color(0xFF16263A)
}

@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int, weight: Int) =
    Font(res, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

/** Fraunces: amounts and headings. */
val Fraunces = FontFamily(
    variable(R.font.fraunces, 400),
    variable(R.font.fraunces, 500),
    variable(R.font.fraunces, 600),
)

/** Manrope: everything else. */
val Manrope = FontFamily(
    variable(R.font.manrope, 400),
    variable(R.font.manrope, 500),
    variable(R.font.manrope, 600),
    variable(R.font.manrope, 700),
    variable(R.font.manrope, 800),
)

object RuPalType {
    val Display = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Medium, fontSize = 42.sp, letterSpacing = (-0.02).em)
    val Title = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Medium, fontSize = 28.sp)
    val Amount = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Medium, fontSize = 20.sp)
    val Heading = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    val Body = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp)
    val Small = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 17.sp)
    val Label = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 0.12.em)
    val Button = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
}

@Composable
fun RuPalTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = RuPalColors.Brass,
            onPrimary = RuPalColors.BrassInk,
            background = RuPalColors.Bg,
            onBackground = RuPalColors.Ivory,
            surface = RuPalColors.Surface,
            onSurface = RuPalColors.Ivory,
            error = RuPalColors.Coral,
        ),
        content = content,
    )
}
