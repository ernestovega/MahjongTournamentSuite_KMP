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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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
 * The celebration of a place of the podium when it shows (Ernesto, 2026-11-30), stronger the higher the place: the
 * third gets a burst of confetti and a halo; the second, more confetti, a brighter halo and twinkling stars around its photo; the winner, all
 * that in gold, fireworks over the podium and a light rain of confetti that goes on while the podium is on screen.
 *
 * [anchor] is the photo (or the name) of the place, in the coordinates of this canvas, which covers the podium.
 */
@Composable
internal fun RankingCelebration(
    place: Int,
    anchor: Rect,
    modifier: Modifier = Modifier,
    /**
     * The halo goes behind the podium, so the flag and the trophy on the photo stay on top of it (Ernesto, 2026-11-30):
     * true draws only the halo, false all the rest.
     */
    behind: Boolean = false,
    /** Only the halo, glowing from the start without its flash: every place of the podium has it (Ernesto, 2026-12-01). */
    steady: Boolean = false,
) {
    if (steady) {
        // A still glow: no endless animation, which would keep the clock of the screen busy for nothing.
        val medal = when (place) {
            1 -> MtsTheme.colors.medalGold
            2 -> MtsTheme.colors.medalSilver
            else -> MtsTheme.colors.medalBronze
        }
        val shine = MaterialTheme.colorScheme.surfaceContainerLowest
        Canvas(modifier) { drawHalo(anchor, medal, shine, INTRO_SECONDS, twinkle = 0.25f, place) }
        return
    }
    val colors = listOf(
        MtsTheme.colors.medalGold,
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MtsTheme.colors.medalSilver,
        MtsTheme.colors.medalBronze,
        MaterialTheme.colorScheme.secondary,
    )
    val medal = when (place) {
        1 -> MtsTheme.colors.medalGold
        2 -> MtsTheme.colors.medalSilver
        else -> MtsTheme.colors.medalBronze
    }
    val shine = MaterialTheme.colorScheme.surfaceContainerLowest
    val intro = remember { Animatable(0f) }
    LaunchedEffect(Unit) { intro.animateTo(1f, tween(durationMillis = INTRO_MILLIS, easing = LinearEasing)) }
    val loops = rememberInfiniteTransition(label = "celebration")
    val twinkle = loops.animateFloat(0f, 1f, infiniteRepeatable(tween(TWINKLE_MILLIS, easing = LinearEasing), RepeatMode.Restart), label = "twinkle")
    val rain = loops.animateFloat(0f, 1f, infiniteRepeatable(tween(RAIN_MILLIS, easing = LinearEasing), RepeatMode.Restart), label = "rain")
    val bits = remember(place) { celebrationBits(place) }
    Canvas(modifier.then(if (behind) Modifier else Modifier.testTag("ranking_celebration_$place"))) {
        val time = intro.value * INTRO_SECONDS
        val piece = 7.dp.toPx()
        if (behind) {
            // Every place has its halo, brighter the higher it is (Ernesto, 2026-11-30).
            drawHalo(anchor, medal, shine, time, twinkle.value, place)
            return@Canvas
        }
        if (place == 1) bits.fireworks.forEach { drawFirework(it, time, colors) }
        bits.burst.forEach { drawBurstBit(it, anchor.center, time, piece, colors) }
        if (place <= 2) bits.stars.forEach { drawStar(it, anchor, time, twinkle.value, medal, shine) }
        if (place == 1) {
            // The rain starts as the burst falls.
            val rainAlpha = ((time - 1.6f) / 1.6f).coerceIn(0f, 1f)
            if (rainAlpha > 0f) bits.rain.forEach { drawRainBit(it, anchor, rain.value, piece, colors, rainAlpha) }
        }
    }
}

private class Bit(
    val x: Float,
    val y: Float,
    val angle: Float,
    val speed: Float,
    val phase: Float,
    val spin: Float,
    val scale: Float,
    val color: Int,
)

/** A rocket: where it goes up from and bursts, when, and its sparks. */
private class Firework(val fromX: Float, val toX: Float, val toY: Float, val start: Float, val color: Int, val sparks: List<Bit>)

private class CelebrationBits(val burst: List<Bit>, val rain: List<Bit>, val stars: List<Bit>, val fireworks: List<Firework>)

/** The same bits every time, so the screenshots do not change. */
private fun celebrationBits(place: Int): CelebrationBits {
    val random = Random(SEED + place)
    fun bit(spread: Double = 0.95) = Bit(
        x = random.nextFloat(),
        y = random.nextFloat(),
        // Up and out, from a little left of straight up to a little right.
        angle = (-PI / 2 + (random.nextFloat() - 0.5f) * PI * spread).toFloat(),
        speed = 0.5f + random.nextFloat() * 0.7f,
        phase = random.nextFloat(),
        spin = (random.nextFloat() - 0.5f) * 1_440f,
        scale = 0.6f + random.nextFloat() * 0.8f,
        color = random.nextInt(COLOR_COUNT),
    )
    val burst = when (place) {
        1 -> 110
        2 -> 75
        else -> 45
    }
    val stars = when (place) {
        1 -> 14
        2 -> 9
        else -> 0
    }
    val fireworks = if (place == 1) {
        FIREWORK_STARTS.map { start ->
            Firework(
                fromX = 0.2f + random.nextFloat() * 0.6f,
                toX = 0.08f + random.nextFloat() * 0.84f,
                // Over the podium, some above it.
                toY = -0.2f + random.nextFloat() * 0.4f,
                start = start,
                color = random.nextInt(COLOR_COUNT),
                sparks = List(SPARKS) { index ->
                    Bit(
                        x = 0f,
                        y = 0f,
                        angle = (index * 2 * PI / SPARKS + random.nextFloat() * 0.2f).toFloat(),
                        speed = 0.75f + random.nextFloat() * 0.5f,
                        phase = random.nextFloat(),
                        spin = 0f,
                        scale = 0.7f + random.nextFloat() * 0.6f,
                        color = random.nextInt(COLOR_COUNT),
                    )
                },
            )
        }
    } else {
        emptyList()
    }
    return CelebrationBits(
        burst = List(burst) { bit() },
        rain = List(if (place == 1) RAIN_BITS else 0) { bit() },
        stars = List(stars) { bit(spread = 2.0) },
        fireworks = fireworks,
    )
}

private fun DrawScope.drawBurstBit(bit: Bit, origin: Offset, time: Float, piece: Float, colors: List<Color>) {
    // From the photo, thrown up and out; the air slows it, then it flutters down.
    if (time >= BURST_SECONDS) return
    val unit = size.height
    val slowed = (1f - exp(-DRAG * time)) / DRAG
    val speed = bit.speed * BURST_SPEED * unit
    val sway = sin((time * 2f + bit.phase) * PI.toFloat()) * piece * 1.5f
    val x = origin.x + cos(bit.angle) * speed * slowed + sway
    val y = origin.y + sin(bit.angle) * speed * slowed + FALL_SPEED * unit * time
    val alpha = (1f - ((time / BURST_SECONDS - 0.7f) / 0.3f)).coerceIn(0f, 1f)
    drawBit(Offset(x, y), bit, bit.spin * time / BURST_SECONDS, piece, colors[bit.color % colors.size].copy(alpha = alpha))
}

private fun DrawScope.drawRainBit(bit: Bit, anchor: Rect, time: Float, piece: Float, colors: List<Color>, alpha: Float) {
    // Down over the winner, as wide as three photos, swaying, and gone before the step of the podium.
    val progress = (time * bit.speed + bit.phase) % 1f
    val y = progress * size.height * RAIN_DEPTH
    val x = anchor.center.x + (bit.x - 0.5f) * anchor.width * 3f + sin((progress * 2f + bit.phase) * 2f * PI.toFloat()) * piece * 2f
    val fade = (1f - ((progress - 0.7f) / 0.3f)).coerceIn(0f, 1f) * (progress / 0.1f).coerceIn(0f, 1f)
    drawBit(Offset(x, y), bit, bit.spin * progress, piece, colors[bit.color % colors.size].copy(alpha = alpha * fade * 0.85f))
}

private fun DrawScope.drawBit(center: Offset, bit: Bit, degrees: Float, piece: Float, color: Color) {
    val width = piece * bit.scale
    val height = width * if (bit.color % 2 == 0) 0.45f else 1f
    rotate(degrees, center) {
        drawRect(color, topLeft = Offset(center.x - width / 2f, center.y - height / 2f), size = Size(width, height))
    }
}

/** How far the halo of each place goes, in radii of its photo, and how bright it is: first, second, third. */
// The photo of the third is smaller: its halo goes further, so it is almost as wide as the one of the second (Ernesto, 2026-12-01).
private val HALO_REACH = floatArrayOf(2.1f, 1.75f, 1.85f)
private val HALO_ALPHA = floatArrayOf(0.5f, 0.38f, 0.3f)

/** A halo of the medal color around the photo: a flash when the place shows, then a slow glow. */
private fun DrawScope.drawHalo(anchor: Rect, medal: Color, shine: Color, time: Float, twinkle: Float, place: Int) {
    val radius = anchor.width / 2f
    val flash = (1f - time / 1.2f).coerceIn(0f, 1f)
    val pulse = 0.5f + 0.5f * sin(twinkle * 2f * PI.toFloat())
    val reach = radius * HALO_REACH[place - 1] * (1f + 0.5f * flash)
    val alpha = (HALO_ALPHA[place - 1] + 0.15f * pulse + 0.4f * flash).coerceAtMost(1f) * (time / 0.25f).coerceIn(0f, 1f)
    val inner = (radius * 0.92f / reach).coerceIn(0f, 0.95f)
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color.Transparent,
            inner to Color.Transparent,
            (inner + 0.04f).coerceAtMost(0.99f) to lerpColor(medal, shine, 0.35f).copy(alpha = alpha),
            1f to medal.copy(alpha = 0f),
            center = anchor.center,
            radius = reach,
        ),
        radius = reach,
        center = anchor.center,
    )
}

/** Stars of four points that twinkle around the photo. */
private fun DrawScope.drawStar(bit: Bit, anchor: Rect, time: Float, twinkle: Float, medal: Color, shine: Color) {
    val radius = anchor.width / 2f
    val appear = ((time - 0.2f - bit.phase * 0.8f) / 0.4f).coerceIn(0f, 1f)
    if (appear <= 0f) return
    val wave = sin(((twinkle + bit.phase) % 1f) * 2f * PI.toFloat())
    val size = radius * 0.22f * bit.scale * (0.35f + 0.65f * ((wave + 1f) / 2f)) * appear
    val distance = radius * (1.25f + bit.speed)
    val angle = bit.phase * 2f * PI.toFloat()
    val center = Offset(anchor.center.x + cos(angle) * distance, anchor.center.y + sin(angle) * distance * 0.85f)
    val color = lerpColor(medal, shine, 0.55f)
    val path = Path().apply {
        moveTo(center.x, center.y - size)
        quadraticTo(center.x, center.y, center.x + size, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + size)
        quadraticTo(center.x, center.y, center.x - size, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - size)
        close()
    }
    drawPath(path, color.copy(alpha = appear))
}

/** A rocket goes up from under the podium, bursts into sparks that fall and fade, with a short trail each. */
private fun DrawScope.drawFirework(firework: Firework, time: Float, colors: List<Color>) {
    val t = time - firework.start
    if (t < 0f) return
    val from = Offset(firework.fromX * size.width, size.height)
    val top = Offset(firework.toX * size.width, firework.toY * size.height)
    val color = colors[firework.color % colors.size]
    if (t < ROCKET_SECONDS) {
        val progress = t / ROCKET_SECONDS
        val eased = 1f - (1f - progress) * (1f - progress)
        val head = Offset(from.x + (top.x - from.x) * eased, from.y + (top.y - from.y) * eased)
        val tail = Offset(from.x + (top.x - from.x) * (eased - 0.12f).coerceAtLeast(0f), from.y + (top.y - from.y) * (eased - 0.12f).coerceAtLeast(0f))
        drawLine(color.copy(alpha = 0.8f), tail, head, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        return
    }
    val b = t - ROCKET_SECONDS
    if (b > SPARK_SECONDS) return
    val reach = maxOf(size.height * 0.36f, size.width * 0.14f)
    val fade = (1f - b / SPARK_SECONDS).coerceIn(0f, 1f)
    // A flash where it bursts.
    if (b < 0.25f) drawCircle(color.copy(alpha = 0.5f * (1f - b / 0.25f)), radius = reach * 0.25f, center = top)
    firework.sparks.forEach { spark ->
        fun at(s: Float): Offset {
            val slowed = (1f - exp(-SPARK_DRAG * s)) / SPARK_DRAG
            return Offset(
                top.x + cos(spark.angle) * spark.speed * reach * SPARK_DRAG * slowed / 1.2f,
                top.y + sin(spark.angle) * spark.speed * reach * SPARK_DRAG * slowed / 1.2f + 0.5f * SPARK_GRAVITY * size.height * s * s,
            )
        }
        val sparkColor = if (spark.color % 3 == 0) colors[spark.color % colors.size] else color
        val head = at(b)
        drawLine(sparkColor.copy(alpha = fade * 0.9f), at((b - 0.12f).coerceAtLeast(0f)), head, strokeWidth = 2.5.dp.toPx() * spark.scale, cap = StrokeCap.Round)
    }
}

private fun lerpColor(from: Color, to: Color, fraction: Float) = androidx.compose.ui.graphics.lerp(from, to, fraction)

private const val SEED = 2026
private const val COLOR_COUNT = 6
private const val RAIN_BITS = 22
private const val SPARKS = 36

/** The fireworks of the winner: when each rocket goes up, in seconds from its reveal. */
private val FIREWORK_STARTS = listOf(0.15f, 0.7f, 1.3f, 2.0f, 2.6f, 3.4f)

private const val INTRO_MILLIS = 6_000
private const val INTRO_SECONDS = 6f
private const val BURST_SECONDS = 4f
private const val TWINKLE_MILLIS = 2_400
private const val RAIN_MILLIS = 5_000

/** How fast the confetti leaves, in heights of the podium a second, and how fast the air slows it. */
private const val BURST_SPEED = 2.2f
private const val DRAG = 2.6f

/** How fast the confetti falls once slowed, in heights of the podium a second. */
private const val FALL_SPEED = 0.16f

private const val ROCKET_SECONDS = 0.55f
private const val SPARK_SECONDS = 1.5f
private const val SPARK_DRAG = 2.4f
private const val SPARK_GRAVITY = 0.12f

/** How far down the podium the rain falls: over the photo and the name, not over the step. */
private const val RAIN_DEPTH = 0.7f
