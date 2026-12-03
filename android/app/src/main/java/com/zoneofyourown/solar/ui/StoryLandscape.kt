package com.zoneofyourown.solar.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.zoneofyourown.solar.core.Coordinates
import com.zoneofyourown.solar.core.SolarCalculator
import com.zoneofyourown.solar.core.SunCalculator
import java.time.Instant
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** A decorative landscape, driven by calculated elevation rather than civil clock hours.
 * Horizontal placement follows the solar day; it is not a compass or local terrain view.
 * Nothing runs on an independent animation timer: transitions happen only when inputs change.
 */
@Composable
internal fun StoryLandscape(instant: Instant, coordinates: Coordinates, reducedMotion: Boolean, modifier: Modifier) {
    val sun = SunCalculator.position(instant, coordinates)
    val solar = SolarCalculator.calculate(instant, coordinates.longitude).apparent.toLocalTime()
    val solarHour = solar.toSecondOfDay() / 3600f
    val daylight = ((sun.elevation + 12) / 24).toFloat().coerceIn(0f, 1f)
    val warmth = (1 - abs(sun.elevation - 3) / 18).toFloat().coerceIn(0f, 1f)
    val duration = if (reducedMotion) 0 else 650
    val top by animateColorAsState(lerp(lerp(Color(0xFF101D35), Color(0xFF3E7E89), daylight), Color(0xFF705F75), warmth * .5f), tween(duration), label = "Story sky")
    val base by animateColorAsState(lerp(lerp(Color(0xFF35455D), Color(0xFFF0D3A4), daylight), Color(0xFFEFB17B), warmth * .65f), tween(duration), label = "Story horizon")
    val far by animateColorAsState(lerp(Color(0xFF34405A), Color(0xFFA0AAA0), daylight), tween(duration), label = "Far hills")
    val middle by animateColorAsState(lerp(Color(0xFF273A4D), Color(0xFF6D9689), daylight), tween(duration), label = "Middle hills")
    val near by animateColorAsState(lerp(Color(0xFF1A3441), Color(0xFF3B746D), daylight), tween(duration), label = "Near hills")
    val front by animateColorAsState(lerp(Color(0xFF122B35), Color(0xFF204E48), daylight), tween(duration), label = "Foreground")
    val light by animateFloatAsState(daylight, tween(duration), label = "Daylight")
    val starlight by animateFloatAsState(((-sun.elevation - 4) / 10).toFloat().coerceIn(0f, 1f), tween(duration), label = "Starlight")
    val sunX by animateFloatAsState((55 + (solarHour - 6) / 12 * 280).coerceIn(45f, 344f), tween(duration), label = "Sun horizontal")
    val sunY by animateFloatAsState(350 - sun.elevation.toFloat().coerceIn(0f, 90f) / 90 * 225, tween(duration), label = "Sun elevation")
    val sunAlpha by animateFloatAsState(if (sun.aboveHorizon) 1f else 0f, tween(duration), label = "Sun visibility")

    Canvas(modifier) {
        val wide = size.width > size.height
        val roundScale = (size.height / 790) / (size.width / 390)
        // Keep the Sun readable in compact scene cards, independent of the portrait artwork scale.
        val sunRadius = (size.minDimension * .085f).coerceIn(12.dp.toPx(), 22.dp.toPx()) / (size.height / 790)
        val sunRim = 1.dp.toPx() / (size.height / 790)
        withTransform({ scale(size.width / 390, size.height / 790, pivot = Offset.Zero) }) {
            drawRect(Brush.verticalGradient(listOf(top, base), endY = 580f), size = Size(390f, 790f))
            // Fixed stars keep the scene calm and do not imply actual constellations.
            repeat(45) { i ->
                val x = (sin(i * 133.0 + 18) * .5 + .5).toFloat() * 390
                val y = (cos(i * 97.0 + 2) * .5 + .5).toFloat() * 465
                withTransform({ scale(roundScale, 1f, pivot = Offset(x, y)) }) {
                    drawCircle(Color(0xFFFFF4D1).copy(alpha = (starlight * (.3f + i % 4 * .15f)).coerceIn(0f, 1f)), if (i % 5 == 0) 1.2f else .6f, Offset(x, y))
                }
            }
            for ((x, y, width) in listOf(Triple(36f, 350f, 152f), Triple(265f, 300f, 129f), Triple(340f, 410f, 106f))) {
                drawOval(Color(0xFFFFF4D9).copy(alpha = .06f * light), Offset(x - width / 2, y), Size(width, 4f))
            }
            if (sunAlpha > 0) {
                withTransform({ scale(roundScale, 1f, pivot = Offset(sunX, sunY)) }) {
                    val center = Offset(sunX, sunY)
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFCC70).copy(alpha = .38f * sunAlpha), Color.Transparent), center, sunRadius * 3.2f), sunRadius * 3.2f, center)
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE8A3).copy(alpha = .45f * sunAlpha), Color.Transparent), center, sunRadius * 1.65f), sunRadius * 1.65f, center)
                    drawCircle(Brush.radialGradient(
                        listOf(Color(0xFFFFFBE6).copy(alpha = sunAlpha), Color(0xFFFFE19A).copy(alpha = sunAlpha), Color(0xFFF4B952).copy(alpha = sunAlpha)),
                        Offset(sunX - sunRadius * .25f, sunY - sunRadius * .25f), sunRadius * 1.5f), sunRadius, center)
                    drawCircle(Color(0xFFFFF4CB).copy(alpha = .95f * sunAlpha), sunRadius, center, style = Stroke(sunRim))
                }
            }
            withTransform({ translate(top = -110f) }) {
                filledPath(far) {
                    moveTo(0f, 482f); cubicTo(55f, 442f, 74f, 451f, 124f, 478f)
                    cubicTo(161f, 500f, 175f, 428f, 219f, 444f); cubicTo(282f, 463f, 314f, 420f, 390f, 457f)
                    lineTo(390f, 900f); lineTo(0f, 900f)
                }
                filledPath(middle) {
                    moveTo(0f, 513f); cubicTo(52f, 480f, 104f, 482f, 140f, 502f)
                    cubicTo(199f, 533f, 226f, 471f, 275f, 484f); cubicTo(315f, 476f, 346f, 493f, 390f, 482f)
                    lineTo(390f, 900f); lineTo(0f, 900f)
                }
                drawRect(Brush.verticalGradient(listOf(lerp(Color(0xFF33495A), Color(0xFF9BAC96), light), near), startY = 506f, endY = 657f), Offset(0f, 525f), Size(390f, 200f))
                repeat(23) { i ->
                    val y = 526 + i * 3.3f
                    val span = i % 6 * 4 + 5f
                    drawLine(Color(0xFFEDDAA2).copy(alpha = .22f * sunAlpha), Offset(sunX - span - i / 2f, y), Offset(sunX + span + i / 2f, y), 1f)
                }
                filledPath(near) {
                    moveTo(0f, 510f); cubicTo(60f, 506f, 90f, 524f, 110f, 540f)
                    cubicTo(139f, 557f, 98f, 570f, 57f, 586f); cubicTo(108f, 603f, 137f, 609f, 155f, 641f); lineTo(0f, 701f)
                }
                filledPath(near) {
                    moveTo(390f, 530f); cubicTo(326f, 515f, 302f, 541f, 279f, 552f)
                    cubicTo(252f, 568f, 304f, 571f, 326f, 578f); cubicTo(273f, 596f, 252f, 619f, 262f, 654f); lineTo(390f, 701f)
                }
                filledPath(front) {
                    moveTo(0f, 612f); cubicTo(56f, 590f, 109f, 613f, 147f, 649f)
                    cubicTo(206f, 698f, 296f, 583f, 390f, 617f); lineTo(390f, 900f); lineTo(0f, 900f)
                }
                filledPath(lerp(Color(0xFF263B40), Color(0xFF63765B), light)) {
                    moveTo(183f, 652f); cubicTo(193f, 656f, 188f, 662f, 174f, 671f)
                    cubicTo(153f, 688f, 178f, 707f, 199f, 723f); cubicTo(212f, 732f, 218f, 742f, 224f, 754f)
                    lineTo(192f, 754f); cubicTo(185f, 735f, 154f, 724f, 155f, 704f); cubicTo(148f, 676f, 183f, 667f, 183f, 652f)
                }
                if (!wide) {
                    tree(21f, 656f, 1.8f, front); tree(374f, 672f, 1.5f, front)
                    tree(55f, 626f, .55f, front); tree(325f, 611f, .4f, front)
                }
                val shadow = (302 - sunX) * (1 - sun.elevation.toFloat().coerceIn(0f, 70f) / 80) * .35f
                filledPath(Color(0xFF0F2C2D).copy(alpha = .25f * sunAlpha)) {
                    moveTo(291f, 611f); lineTo(313f, 611f); lineTo(313f + shadow, 619f); lineTo(291f + shadow, 619f)
                }
                withTransform({ translate(top = -40f); scale(roundScale, 1f, pivot = Offset(302f, 600f)) }) {
                    drawRect(lerp(Color(0xFF314544), Color(0xFFB7986A), light), Offset(291f, 593f), Size(22f, 18f))
                    filledPath(front) { moveTo(287f, 594f); lineTo(302f, 582f); lineTo(318f, 594f) }
                    drawRect(lerp(Color(0xFFF5CB7D), Color(0xFFE0D0A2), light), Offset(298f, 599f), Size(6f, 7f))
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFF5CB7D).copy(alpha = starlight * .22f), Color.Transparent), Offset(301f, 603f), 16f), 16f, Offset(301f, 603f))
                }
                repeat(6) { i -> drawCircle(Color(0xFFF3CF85).copy(alpha = starlight * .5f), 1f, Offset(75 + i * 41f, 619 + i % 3 * 8f)) }
            }
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xBB102C2C)), startY = 550f, endY = 790f), size = Size(390f, 790f))
        }
    }
}

private fun DrawScope.filledPath(color: Color, block: Path.() -> Unit) {
    drawPath(Path().apply { block(); close() }, color)
}

private fun DrawScope.tree(x: Float, y: Float, scale: Float, color: Color) {
    drawLine(color, Offset(x, y), Offset(x, y - 70 * scale), 3 * scale)
    repeat(3) { j ->
        val cx = x + (j - 1) * 9 * scale
        val cy = y - (47 + j * 10) * scale
        val rx = (17 - j * 2) * scale
        drawOval(color, Offset(cx - rx, cy - 26 * scale), Size(rx * 2, 52 * scale))
    }
}
