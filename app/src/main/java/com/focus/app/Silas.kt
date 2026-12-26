package com.focus.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class Mood { IDLE, READING, KEEN, WORRIED, STERN, SAD, PLEASED }

private val Coat = Color(0xFF52667A)
private val CoatShade = Color(0xFF40525F)
private val CoatEdge = Color(0xFF2A3845)
private val Shirt = Color(0xFFDDE5EA)
private val Skin = Color(0xFFE2C4AE)
private val SkinShade = Color(0xFFC9A68F)
private val Hair = Color(0xFFCBD5DC)
private val HairShade = Color(0xFFA5B3BE)
private val Line = Color(0xFF0B121C)
private val Brass = Color(0xFFD0A24C)
private val BrassShade = Color(0xFF94702D)
private val Steel = Color(0xFFB9C6CF)

private fun path(data: String): Path = PathParser().parsePathString(data).toPath()

private val coatShape = path("M30,326 C38,280 40,200 50,168 C60,155 82,150 100,148 C118,150 140,155 150,168 C160,200 162,280 170,326 C140,333 60,333 30,326 Z")
private val coatRight = path("M100,150 C118,150 140,155 150,168 C160,200 162,280 170,326 C150,330 126,331 106,331 Z")
private val trousers = path("M66,322 L97,322 L95,350 L70,350 Z M105,322 L134,322 L130,350 L107,350 Z")
private val shoes = path("M60,356 C60,348 72,345 95,347 L95,356 Z M107,347 C128,345 140,348 140,356 L107,356 Z")
private val shirtShape = path("M84,146 L116,146 L101,194 Z")
private val tie = path("M97,154 L103,154 L105,178 L100,190 L95,178 Z")
private val lapelLeft = path("M80,138 L68,156 L78,166 L74,174 L101,212 L101,196 Z")
private val lapelRight = path("M120,138 L132,156 L122,166 L126,174 L101,212 L101,196 Z")
private val neck = path("M88,120 L112,120 L114,148 L100,158 L86,148 Z")
private val face = path("M69,78 C69,54 82,46 100,46 C118,46 131,54 131,78 C131,102 118,130 100,130 C82,130 69,102 69,78 Z")
private val hairBack = path("M64,88 C58,56 72,32 102,32 C130,32 142,56 136,88 L130,90 L128,64 L72,64 L70,90 Z")
private val hairFront = path("M67,72 C68,46 90,34 112,38 C128,40 135,54 133,74 C127,62 117,57 105,58 C90,60 76,60 67,72 Z")

/** Silas, the night locksmith. Drawn on a 200 by 360 grid. */
@Composable
fun Silas(mood: Mood, height: Dp, modifier: Modifier = Modifier) {
    Canvas(
        modifier.height(height).aspectRatio(200f / 360f)
            .semantics { contentDescription = "Silas, ${mood.name.lowercase()}" },
    ) {
        scale(size.width / 200f, size.height / 360f, Offset.Zero) { drawSilas(mood) }
    }
}

private fun DrawScope.drawSilas(mood: Mood) {
    drawPath(hairBack, HairShade)
    drawPath(trousers, CoatEdge)
    drawPath(shoes, Line)
    drawPath(coatShape, Coat)
    drawPath(coatRight, CoatShade)
    line("M101,212 L105,330", CoatEdge, 2f)
    line("M56,262 L78,266 M124,266 L146,262", CoatEdge, 2.4f)
    drawCircle(CoatEdge, 3f, Offset(93f, 228f))
    drawCircle(CoatEdge, 3f, Offset(94f, 254f))
    drawCircle(CoatEdge, 3f, Offset(95f, 280f))
    drawPath(neck, SkinShade)
    drawPath(shirtShape, Shirt)
    drawPath(tie, Line)
    drawPath(lapelLeft, CoatShade)
    drawPath(lapelRight, CoatEdge)
    drawOval(SkinShade, Offset(62f, 80f), Size(11f, 20f))
    drawOval(SkinShade, Offset(127f, 80f), Size(11f, 20f))
    drawPath(face, Skin)
    drawPath(hairFront, Hair)
    line("M76,58 C88,48 104,46 118,48 M84,48 C94,42 106,40 116,42", HairShade, 1.6f)
    drawFace(mood)
    drawHands(mood)
}

private fun DrawScope.drawFace(mood: Mood) {
    val left = Offset(85f, 88f)
    val right = Offset(115f, 88f)
    val eyes = listOf(left, right)
    eyes.forEach { drawCircle(Color.White.copy(alpha = 0.35f), 12f, it) }
    when (mood) {
        Mood.PLEASED -> eyes.forEach { line("M${it.x - 5},${it.y + 2} Q${it.x},${it.y - 5} ${it.x + 5},${it.y + 2}", Line, 2.4f) }
        Mood.READING -> eyes.forEach { line("M${it.x - 5},${it.y + 2} Q${it.x},${it.y + 6} ${it.x + 5},${it.y + 2}", Line, 2.4f) }
        Mood.SAD -> eyes.forEach {
            drawCircle(Line, 2.6f, it + Offset(0f, 3f))
            line("M${it.x - 6},${it.y} L${it.x + 6},${it.y}", Line, 1.6f)
        }
        Mood.STERN -> eyes.forEach {
            drawCircle(Line, 3f, it + Offset(0f, 1f))
            line("M${it.x - 6},${it.y - 2.5f} L${it.x + 6},${it.y - 2.5f}", Line, 1.8f)
        }
        Mood.KEEN -> eyes.forEach { drawCircle(Line, 3.8f, it); drawCircle(Color.White, 1.2f, it + Offset(1.2f, -1.4f)) }
        Mood.WORRIED -> eyes.forEach { drawCircle(Line, 2.6f, it) }
        Mood.IDLE -> eyes.forEach { drawCircle(Line, 3f, it) }
    }
    eyes.forEach { drawCircle(Line, 12f, it, style = Stroke(2.4f)) }
    line("M97,87 Q100,84 103,87 M73,86 L68,84 M127,86 L132,84", Line, 2.2f)

    // Brow height at the outer and inner ends.
    val (outer, inner) = when (mood) {
        Mood.STERN -> 69f to 75f
        Mood.SAD, Mood.WORRIED -> 74f to 67f
        Mood.KEEN -> 68f to 66f
        Mood.PLEASED -> 70f to 68f
        else -> 71f to 71f
    }
    line("M75,$outer L93,$inner M125,$outer L107,$inner", HairShade, 4f)
    line("M100,92 L97,105 L102,106", SkinShade, 2f)
    val mouth = when (mood) {
        Mood.PLEASED -> "M90,115 Q100,123 110,115"
        Mood.KEEN -> "M92,116 Q102,121 110,114"
        Mood.SAD -> "M92,119 Q100,113 108,119"
        Mood.WORRIED -> "M93,117 Q97,114 100,117 Q103,120 107,117"
        Mood.STERN -> "M91,117 L109,117"
        else -> "M93,116 Q100,118 107,116"
    }
    line(mouth, Line, 2.2f)
}

private fun DrawScope.drawHands(mood: Mood) {
    when (mood) {
        Mood.READING -> {
            leftSleeve("C38,214 46,238 72,238")
            rightSleeve("C162,214 154,238 128,238")
            drawPath(path("M100,214 C88,206 72,206 60,210 L60,250 C72,246 88,246 100,254 Z"), Night.Light)
            drawPath(path("M100,214 C112,206 128,206 140,210 L140,250 C128,246 112,246 100,254 Z"), Shirt)
            line("M68,219 L92,220 M68,227 L92,228 M68,235 L92,236 M108,220 L132,219 M108,228 L132,227 M108,236 L132,235", HairShade, 1.6f)
            line("M100,214 L100,254", CoatEdge, 2f)
            hand(62f, 238f)
            hand(138f, 238f)
        }
        Mood.STERN -> {
            restingArm()
            padlock(168f, 86f, 1.25f, open = false)
            rightSleeve("C178,196 180,164 169,134")
            hand(168f, 121f)
        }
        Mood.KEEN -> {
            restingArm()
            rightSleeve("C162,214 154,230 136,226")
            padlock(128f, 196f, 0.9f, open = true)
            hand(128f, 225f)
        }
        Mood.WORRIED -> {
            leftSleeve("C38,214 50,230 74,220")
            rightSleeve("C162,214 150,230 128,220")
            padlock(101f, 198f, 0.9f, open = true)
            hand(82f, 217f)
            hand(120f, 217f)
        }
        Mood.SAD -> {
            restingArm()
            padlock(152f, 284f, 0.9f, open = true)
            hand(151f, 266f)
            rightSleeve("C154,206 154,230 151,254")
        }
        Mood.PLEASED -> {
            leftSleeve("C38,214 50,232 78,226")
            rightSleeve("C162,214 150,232 122,226")
            padlock(100f, 202f, 0.95f, open = false)
            hand(82f, 224f)
            hand(119f, 224f)
        }
        Mood.IDLE -> {
            restingArm()
            rightSleeve("C162,214 154,232 136,229")
            padlock(128f, 200f, 0.9f, open = false)
            hand(128f, 228f)
        }
    }
}

private fun DrawScope.restingArm() {
    hand(49f, 266f)
    leftSleeve("C46,206 46,230 49,254")
}

private fun DrawScope.leftSleeve(curve: String) = sleeve(54f, curve, Coat)

private fun DrawScope.rightSleeve(curve: String) = sleeve(146f, curve, CoatShade)

/** The patch at the shoulder hides the outline there, so the arm grows out of the coat. */
private fun DrawScope.sleeve(shoulderX: Float, curve: String, color: Color) {
    val data = "M$shoulderX,180 $curve"
    line(data, CoatEdge, 25f)
    line(data, color, 22f)
    drawCircle(color, 12.6f, Offset(shoulderX, 180f))
}

private fun DrawScope.line(data: String, color: Color, width: Float) =
    drawPath(path(data), color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

private fun DrawScope.hand(x: Float, y: Float) {
    drawCircle(SkinShade, 10.5f, Offset(x, y))
    drawCircle(Skin, 9f, Offset(x - 0.6f, y - 0.6f))
}

/** A brass padlock centred on the top edge of its body. */
private fun DrawScope.padlock(x: Float, y: Float, scale: Float, open: Boolean) {
    fun p(dx: Float, dy: Float) = "${x + dx * scale},${y + dy * scale}"
    val lift = if (open) -8f else 0f
    val rightEnd = if (open) -6f else 2f
    line("M${p(-9f, 2f)} L${p(-9f, -8f + lift)} C${p(-9f, -22f + lift)} ${p(9f, -22f + lift)} ${p(9f, -8f + lift)} L${p(9f, rightEnd + lift)}", Steel, 5f * scale)
    drawRoundRect(Brass, Offset(x - 16 * scale, y), Size(32 * scale, 27 * scale), CornerRadius(4 * scale))
    drawRoundRect(BrassShade, Offset(x - 16 * scale, y + 21 * scale), Size(32 * scale, 6 * scale), CornerRadius(3 * scale))
    drawCircle(Line, 3.6f * scale, Offset(x, y + 10 * scale))
    line("M${p(0f, 10f)} L${p(0f, 17f)}", Line, 3f * scale)
}
