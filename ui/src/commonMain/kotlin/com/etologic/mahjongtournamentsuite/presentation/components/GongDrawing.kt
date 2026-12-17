package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.etologic.mahjongtournamentsuite.presentation.theme.GongPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * The gong at rest, still and silent, as a picture: the same drawing as the gong that starts a round in the Timer
 * (GongStage), here for the dialog that reminds a player of the own table (Ernesto, 2026-12-17).
 */
@Composable
fun GongPicture(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawGong(GongGeometry.of(size), t = -1f, swingSign = 1f, hit = null, alpha = 1f)
    }
}

/** Where the parts of the gong go on a stage: [s] is the side of the square that holds the frame. */
class GongGeometry(val origin: Offset, val s: Float) {
    val discCenter: Offset get() = p(0.5f, 0.52f)
    val r: Float get() = s * 0.30f
    val pivot: Offset get() = p(0.5f, 0.15f)

    fun p(x: Float, y: Float) = Offset(origin.x + x * s, origin.y + y * s)

    /** A point of the stage as a fraction of the radius of the disc from its center. */
    fun fractionOf(point: Offset) = Offset((point.x - discCenter.x) / r, (point.y - discCenter.y) / r)

    fun pointOf(fraction: Offset) = Offset(discCenter.x + fraction.x * r, discCenter.y + fraction.y * r)

    companion object {
        fun of(size: Size): GongGeometry {
            val s = min(size.width, size.height) * 0.98f
            return GongGeometry(Offset((size.width - s) / 2f, (size.height - s) / 2f), s)
        }
    }
}

fun DrawScope.drawGong(g: GongGeometry, t: Float, swingSign: Float, hit: Offset?, alpha: Float) {
    if (alpha <= 0f) return
    val s = g.s
    val ringing = t >= 0f
    // Sound waves leave the gong after the strike.
    if (ringing) {
        for (i in 0 until 3) {
            val p = ((t - i * 0.28f) / 1.5f)
            if (p in 0f..1f) {
                drawCircle(
                    color = GongPalette.Brass,
                    radius = g.r * (1.05f + 0.9f * p),
                    center = g.discCenter,
                    style = Stroke(width = s * 0.014f * (1f - p)),
                    alpha = alpha * 0.55f * (1f - p),
                )
            }
        }
    }

    // The stand: two posts on their feet, a bar low between them and a beam with upturned ends.
    fun post(x: Float) {
        drawRect(
            brush = Brush.horizontalGradient(listOf(GongPalette.WoodLight, GongPalette.WoodMid, GongPalette.WoodDark), startX = g.p(x, 0f).x, endX = g.p(x + 0.055f, 0f).x),
            topLeft = g.p(x, 0.12f),
            size = Size(0.055f * s, 0.83f * s),
            alpha = alpha,
        )
    }
    post(0.10f)
    post(0.845f)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(GongPalette.WoodLight, GongPalette.WoodDark), startY = g.p(0f, 0.885f).y, endY = g.p(0f, 0.915f).y),
        topLeft = g.p(0.15f, 0.885f),
        size = Size(0.70f * s, 0.03f * s),
        cornerRadius = CornerRadius(s * 0.008f),
        alpha = alpha,
    )
    for (x in floatArrayOf(0.045f, 0.775f)) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(GongPalette.WoodMid, GongPalette.WoodDark), startY = g.p(0f, 0.94f).y, endY = g.p(0f, 0.99f).y),
            topLeft = g.p(x, 0.94f),
            size = Size(0.18f * s, 0.05f * s),
            cornerRadius = CornerRadius(s * 0.015f),
            alpha = alpha,
        )
    }
    drawRect(
        brush = Brush.verticalGradient(listOf(GongPalette.WoodLight, GongPalette.WoodDark), startY = g.p(0f, 0.105f).y, endY = g.p(0f, 0.15f).y),
        topLeft = g.p(0.07f, 0.105f),
        size = Size(0.86f * s, 0.045f * s),
        alpha = alpha,
    )
    val cap = Path().apply {
        moveTo(g.p(0.005f, 0.025f))
        quadraticTo(g.p(0.07f, 0.082f), g.p(0.17f, 0.082f))
        lineTo(g.p(0.83f, 0.082f))
        quadraticTo(g.p(0.93f, 0.082f), g.p(0.995f, 0.025f))
        lineTo(g.p(0.99f, 0.06f))
        quadraticTo(g.p(0.93f, 0.112f), g.p(0.83f, 0.112f))
        lineTo(g.p(0.17f, 0.112f))
        quadraticTo(g.p(0.07f, 0.112f), g.p(0.01f, 0.06f))
        close()
    }
    drawPath(cap, Brush.verticalGradient(listOf(GongPalette.Lacquer, GongPalette.LacquerShadow), startY = g.p(0f, 0.03f).y, endY = g.p(0f, 0.112f).y), alpha = alpha)
    for (x in floatArrayOf(0.1275f, 0.8725f)) {
        drawCircle(GongPalette.Brass, radius = s * 0.016f, center = g.p(x, 0.13f), alpha = alpha)
    }

    // The gong sways from its cords like a pendulum, and shivers as it rings.
    val sway = if (ringing) swingSign * 6.5f * exp(-t / 1.1f) * sin(2f * PI.toFloat() * 0.8f * t) else 0f
    val shiver = if (ringing) 1f + 0.03f * exp(-t / 0.28f) * sin(2f * PI.toFloat() * 12f * t) else 1f
    val jitter = if (ringing) s * 0.007f * exp(-t / 0.22f) * sin(2f * PI.toFloat() * 21f * t) else 0f
    rotate(sway, pivot = g.pivot) {
        // The cords, from the beam to the rim.
        for ((from, angle) in listOf(0.40f to -116f, 0.60f to -64f)) {
            val rad = angle * PI.toFloat() / 180f
            val rim = Offset(g.discCenter.x + g.r * 0.96f * cos(rad), g.discCenter.y + g.r * 0.96f * sin(rad))
            drawLine(GongPalette.Cord, g.p(from, 0.15f), rim, strokeWidth = s * 0.009f, cap = StrokeCap.Round, alpha = alpha)
        }
        translate(left = jitter) {
            scale(shiver, shiver, pivot = g.discCenter) {
                drawDisc(g, t, hit, alpha)
            }
        }
    }
}

private fun DrawScope.drawDisc(g: GongGeometry, t: Float, hit: Offset?, alpha: Float) {
    val c = g.discCenter
    val r = g.r
    val s = g.s
    drawCircle(Color.Black, radius = r, center = c + Offset(s * 0.012f, s * 0.02f), alpha = alpha * 0.22f)
    drawCircle(
        brush = Brush.radialGradient(
            0f to GongPalette.BronzeLight,
            0.35f to GongPalette.BronzeMid,
            0.78f to GongPalette.BronzeDeep,
            1f to GongPalette.BronzeEdge,
            center = c + Offset(-r * 0.22f, -r * 0.25f),
            radius = r * 1.25f,
        ),
        radius = r,
        center = c,
        alpha = alpha,
    )
    // The hammered rings of the bronze.
    for (k in 1..6) {
        drawCircle(GongPalette.BronzeEdge, radius = r * (0.2f + 0.105f * k), center = c, style = Stroke(width = s * 0.0025f), alpha = alpha * 0.16f)
    }
    drawCircle(GongPalette.BronzeEdge, radius = r * 0.975f, center = c, style = Stroke(width = s * 0.03f), alpha = alpha * 0.9f)
    drawCircle(GongPalette.BronzeLight, radius = r * 0.92f, center = c, style = Stroke(width = s * 0.006f), alpha = alpha * 0.45f)
    // The boss in the middle, raised.
    drawCircle(
        brush = Brush.radialGradient(listOf(GongPalette.BossLight, GongPalette.BronzeMid, GongPalette.BossShadow), center = c + Offset(-r * 0.05f, -r * 0.06f), radius = r * 0.3f),
        radius = r * 0.27f,
        center = c,
        alpha = alpha,
    )
    drawCircle(GongPalette.BronzeEdge, radius = r * 0.27f, center = c, style = Stroke(width = s * 0.005f), alpha = alpha * 0.6f)
    // The shine of the light on the bronze.
    drawArc(
        color = Color.White,
        startAngle = 200f,
        sweepAngle = 55f,
        useCenter = false,
        topLeft = c - Offset(r * 0.78f, r * 0.78f),
        size = Size(r * 1.56f, r * 1.56f),
        style = Stroke(width = s * 0.018f, cap = StrokeCap.Round),
        alpha = alpha * 0.35f,
    )
    if (t < 0f) return
    // The bronze flashes and glints while it rings, and waves run out from where the mallet hit.
    val disc = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
    clipPath(disc) {
        val glint = exp(-t / 0.6f) * (0.5f + 0.5f * sin(2f * PI.toFloat() * 5f * t))
        drawCircle(Color.White, radius = r, center = c, alpha = alpha * 0.22f * glint)
        val origin = hit?.let { Offset(c.x + it.x * r, c.y + it.y * r) } ?: c
        drawCircle(Color.White, radius = r * 0.35f * (0.4f + t * 3f).coerceAtMost(1f), center = origin, alpha = alpha * 0.7f * exp(-t / 0.12f))
        for (i in 0 until 4) {
            val p = (t - i * 0.11f) / 0.9f
            if (p in 0f..1f) {
                drawCircle(
                    color = GongPalette.Ripple,
                    radius = r * 2.1f * p,
                    center = origin,
                    style = Stroke(width = s * 0.01f * (1f - p)),
                    alpha = alpha * 0.75f * (1f - p),
                )
            }
        }
    }
}

private fun Path.moveTo(point: Offset) = moveTo(point.x, point.y)
private fun Path.lineTo(point: Offset) = lineTo(point.x, point.y)
private fun Path.quadraticTo(control: Offset, end: Offset) = quadraticTo(control.x, control.y, end.x, end.y)
