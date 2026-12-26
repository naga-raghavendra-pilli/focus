package com.focus.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.focus.core.Dial
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val craters = listOf(
    Triple(-0.42f, -0.38f, 0.17f), Triple(0.38f, -0.52f, 0.11f), Triple(0.55f, 0.2f, 0.15f),
    Triple(-0.6f, 0.22f, 0.1f), Triple(-0.2f, 0.62f, 0.14f), Triple(0.3f, 0.6f, 0.08f),
    Triple(0.02f, -0.72f, 0.07f),
)

/** The full moon with its red ring. [fraction] of the ring is lit, clockwise from the top. */
@Composable
fun Moon(
    fraction: Float,
    text: String,
    caption: String,
    modifier: Modifier = Modifier,
    track: Color = Color(0xFF2B3A4D),
    knob: Boolean = false,
) {
    Box(modifier.widthIn(max = 300.dp).fillMaxWidth().aspectRatio(1f), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val ring = size.minDimension / 2 - 16.dp.toPx()
            val moon = ring - 20.dp.toPx()
            drawCircle(
                Brush.radialGradient(
                    listOf(Night.Light.copy(alpha = 0.22f), Color.Transparent), radius = size.minDimension / 2,
                ),
            )
            drawCircle(Night.Light, moon)
            craters.forEach { (x, y, r) ->
                drawCircle(Color(0xFFD2DCE3), moon * r, center + Offset(x * moon, y * moon))
            }
            val stroke = 9.dp.toPx()
            drawCircle(track, ring, style = Stroke(stroke))
            val sweep = 360f * fraction.coerceIn(0f, 1f)
            if (sweep > 0f) {
                drawArc(
                    Night.Red, -90f, sweep, false,
                    center - Offset(ring, ring), Size(ring * 2, ring * 2),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            if (knob) {
                val angle = Math.toRadians(sweep - 90.0)
                val at = center + Offset((cos(angle) * ring).toFloat(), (sin(angle) * ring).toFloat())
                drawCircle(Night.Light, 14.dp.toPx(), at)
                drawCircle(Night.Red, 9.dp.toPx(), at)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, color = Night.Ink, style = MaterialTheme.typography.displayLarge, maxLines = 1)
            Text(caption, color = Color(0xFF33424F), style = MaterialTheme.typography.bodyLarge, maxLines = 1)
        }
    }
}

/** The moon as a dial: drag around it, or tap its ring, to set the minutes. */
@Composable
fun MoonDial(minutes: Int, min: Int, max: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val current by rememberUpdatedState(minutes)
    val change by rememberUpdatedState(onChange)
    Moon(
        fraction = minutes / max.toFloat(),
        text = "$minutes",
        caption = if (minutes == 1) "minute" else "minutes",
        knob = true,
        modifier = modifier
            .semantics(mergeDescendants = true) {
                contentDescription = "Minutes"
                progressBarRangeInfo = ProgressBarRangeInfo(minutes.toFloat(), min.toFloat()..max.toFloat())
                setProgress { change(it.roundToInt().coerceIn(min, max)); true }
            }
            .pointerInput(min, max) {
                detectTapGestures { at ->
                    val from = at - Offset(size.width / 2f, size.height / 2f)
                    if (from.getDistance() > size.width * 0.33f) {
                        change(Dial.minutesAt(Dial.degrees(from.x, from.y), min, max))
                    }
                }
            }
            .pointerInput(min, max) {
                var last: Int? = null
                detectDragGestures(onDragStart = { last = null }) { pointer, _ ->
                    pointer.consume()
                    val from = pointer.position - Offset(size.width / 2f, size.height / 2f)
                    val next = Dial.minutesAt(Dial.degrees(from.x, from.y), min, max, last)
                    last = next
                    if (next != current) change(next)
                }
            },
    )
}
