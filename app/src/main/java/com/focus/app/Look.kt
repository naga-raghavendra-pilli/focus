package com.focus.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Night {
    val Background = Color(0xFF17212F)
    val Study = Color(0xFF0A0F17)
    val Block = Color(0xFF3A0D12)
    val Pass = Color(0xFF8FA9B8)
    val Light = Color(0xFFE6ECF0)
    val Ink = Color(0xFF0B121C)
    val Red = Color(0xFFF0452F)
    val OnRed = Color(0xFF1A0A0C)
    val Muted = Color(0xFFA9B8C4)
}

val Barlow = FontFamily(
    Font(R.font.barlow_condensed_regular, FontWeight.Normal),
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Barlow, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private val type = Typography(
    displayLarge = style(64, 64, FontWeight.SemiBold),
    headlineLarge = style(40, 42, FontWeight.SemiBold),
    headlineMedium = style(28, 32, FontWeight.SemiBold),
    titleLarge = style(24, 28, FontWeight.SemiBold),
    titleMedium = style(20, 24, FontWeight.SemiBold),
    bodyLarge = style(20, 26),
    bodyMedium = style(18, 24),
    bodySmall = style(16, 20),
    labelLarge = style(20, 24, FontWeight.SemiBold),
    labelMedium = style(16, 20),
    labelSmall = style(16, 20),
)

@Composable
fun FocusTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(
        primary = Night.Red,
        onPrimary = Night.OnRed,
        background = Night.Background,
        onBackground = Night.Light,
        surface = Night.Background,
        onSurface = Night.Light,
        onSurfaceVariant = Night.Muted,
        outline = Night.Muted,
        secondaryContainer = Night.Light,
        onSecondaryContainer = Night.Ink,
    ),
    typography = type,
    content = content,
)

private val corner = RoundedCornerShape(6.dp)

@Composable
fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick, modifier.fillMaxWidth().heightIn(min = 56.dp), enabled, corner,
        ButtonDefaults.buttonColors(containerColor = Night.Red, contentColor = Night.OnRed),
    ) { Text(text, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center) }
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, color: Color = Night.Light, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick, modifier.fillMaxWidth().heightIn(min = 52.dp), shape = corner,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.5f)),
    ) { Text(text) }
}

/** Rooftops along the foot of a screen, with a few lit windows. */
@Composable
fun Skyline(building: Color, window: Color, modifier: Modifier = Modifier) {
    val widths = listOf(0.11f, 0.08f, 0.14f, 0.07f, 0.12f, 0.1f, 0.09f, 0.13f, 0.16f)
    val heights = listOf(0.55f, 0.8f, 0.45f, 0.95f, 0.6f, 0.75f, 0.4f, 0.88f, 0.58f)
    Canvas(modifier.fillMaxWidth().height(110.dp)) {
        var x = 0f
        widths.forEachIndexed { i, share ->
            val w = size.width * share
            val top = size.height * (1 - heights[i])
            drawRect(building, Offset(x, top), Size(w + 1f, size.height - top))
            if (i % 3 == 1) drawRect(building, Offset(x + w * 0.45f, top - 14.dp.toPx()), Size(2.dp.toPx(), 14.dp.toPx()))
            for (row in 0..5) for (col in 0..2) {
                if ((i * 7 + row * 5 + col * 3) % 11 != 0) continue
                val y = top + (10 + row * 14).dp.toPx()
                if (y < size.height - 8.dp.toPx()) {
                    drawRect(window, Offset(x + w * (0.2f + col * 0.27f), y), Size(4.dp.toPx(), 6.dp.toPx()))
                }
            }
            x += w
        }
    }
}
