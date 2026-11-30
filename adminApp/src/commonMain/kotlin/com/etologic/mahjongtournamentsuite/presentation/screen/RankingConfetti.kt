package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * The celebration over the winner of a list (Ernesto, 2026-11-30): a burst of confetti when the first place shows, then
 * a light rain of it that goes on while the podium is on screen.
 */
@Composable
internal fun RankingConfetti(modifier: Modifier = Modifier) {
    val colors = listOf(
        MtsTheme.colors.medalGold,
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MtsTheme.colors.medalSilver,
        MtsTheme.colors.medalBronze,
        MaterialTheme.colorScheme.secondary,
    )
    val burst = remember { Animatable(0f) }
    LaunchedEffect(Unit) { burst.animateTo(1f, tween(durationMillis = BURST_MILLIS, easing = LinearEasing)) }
    val rain = rememberInfiniteTransition(label = "confetti").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(RAIN_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "rain",
    )
    val bits = remember { confettiBits() }
    Canvas(modifier.testTag("ranking_confetti")) {
        val piece = 7.dp.toPx()
        val burstTime = burst.value
        if (burstTime < 1f) {
            bits.burst.forEach { drawBurstBit(it, burstTime, piece, colors) }
        }
        // The rain starts as the burst falls.
        val rainAlpha = ((burstTime - 0.4f) / 0.6f).coerceIn(0f, 1f)
        if (rainAlpha > 0f) bits.rain.forEach { drawRainBit(it, rain.value, piece, colors, rainAlpha) }
    }
}

private class ConfettiBit(
    val x: Float,
    val angle: Float,
    val speed: Float,
    val phase: Float,
    val spin: Float,
    val scale: Float,
    val color: Int,
)

private class ConfettiBits(val burst: List<ConfettiBit>, val rain: List<ConfettiBit>)

/** The same bits every time, so the screenshots do not change. */
private fun confettiBits(): ConfettiBits {
    val random = Random(SEED)
    fun bit() = ConfettiBit(
        x = random.nextFloat(),
        // Up and out, from a little left of straight up to a little right.
        angle = (-PI / 2 + (random.nextFloat() - 0.5f) * PI * 0.95).toFloat(),
        speed = 0.5f + random.nextFloat() * 0.7f,
        phase = random.nextFloat(),
        spin = (random.nextFloat() - 0.5f) * 1_440f,
        scale = 0.6f + random.nextFloat() * 0.8f,
        color = random.nextInt(COLOR_COUNT),
    )
    return ConfettiBits(burst = List(BURST_BITS) { bit() }, rain = List(RAIN_BITS) { bit() })
}

private fun DrawScope.drawBurstBit(bit: ConfettiBit, time: Float, piece: Float, colors: List<Color>) {
    // From the name of the winner, thrown up and out; the air slows it, then it flutters down.
    val t = time * BURST_SECONDS
    val unit = size.height
    val origin = Offset(size.width / 2f, size.height * BURST_ORIGIN)
    val slowed = (1f - exp(-DRAG * t)) / DRAG
    val speed = bit.speed * BURST_SPEED * unit
    val sway = sin((t * 2f + bit.phase) * PI.toFloat()) * piece * 1.5f
    val x = origin.x + cos(bit.angle) * speed * slowed + sway
    val y = origin.y + sin(bit.angle) * speed * slowed + FALL_SPEED * unit * t
    val alpha = (1f - ((time - 0.7f) / 0.3f)).coerceIn(0f, 1f)
    drawBit(Offset(x, y), bit, bit.spin * time, piece, colors[bit.color % colors.size].copy(alpha = alpha))
}

private fun DrawScope.drawRainBit(bit: ConfettiBit, time: Float, piece: Float, colors: List<Color>, alpha: Float) {
    // Down over the winner, the middle third, swaying, and gone before the step of the podium.
    val progress = (time * bit.speed + bit.phase) % 1f
    val y = progress * size.height * RAIN_DEPTH
    val x = (1f + bit.x) / 3f * size.width + sin((progress * 2f + bit.phase) * 2f * PI.toFloat()) * piece * 2f
    val fade = (1f - ((progress - 0.7f) / 0.3f)).coerceIn(0f, 1f) * (progress / 0.1f).coerceIn(0f, 1f)
    drawBit(Offset(x, y), bit, bit.spin * progress, piece, colors[bit.color % colors.size].copy(alpha = alpha * fade * 0.85f))
}

private fun DrawScope.drawBit(center: Offset, bit: ConfettiBit, degrees: Float, piece: Float, color: Color) {
    val width = piece * bit.scale
    val height = width * if (bit.color % 2 == 0) 0.45f else 1f
    rotate(degrees, center) {
        drawRect(color, topLeft = Offset(center.x - width / 2f, center.y - height / 2f), size = Size(width, height))
    }
}

private const val SEED = 2026
private const val COLOR_COUNT = 6
private const val BURST_BITS = 90
private const val RAIN_BITS = 22
private const val BURST_MILLIS = 4_000
private const val BURST_SECONDS = 4f

/** Where the burst starts, down the podium: about the name of the winner. */
private const val BURST_ORIGIN = 0.42f

/** How fast the bits leave, in heights of the podium a second, and how fast the air slows them. */
private const val BURST_SPEED = 2.2f
private const val DRAG = 2.6f

/** How fast the bits fall once slowed, in heights of the podium a second. */
private const val FALL_SPEED = 0.16f
private const val RAIN_MILLIS = 5_000

/** How far down the step the rain falls: over the photo and the name, not over the step. */
private const val RAIN_DEPTH = 0.7f
