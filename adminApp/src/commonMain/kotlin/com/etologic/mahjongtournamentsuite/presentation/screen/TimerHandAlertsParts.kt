package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.BestHandIcon
import com.etologic.mahjongtournamentsuite.presentation.components.BestHandScoreIcon
import com.etologic.mahjongtournamentsuite.presentation.components.BestTableScoreIcon
import com.etologic.mahjongtournamentsuite.presentation.components.ChickenIcon
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhoto
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/**
 * Two white lights leave the top of the frame where the icon sits, run around it in opposite directions
 * with a soft trail and meet at the bottom, where the whole frame flashes once.
 */
internal fun Modifier.lightsAroundFrame(progress: () -> Float, shape: Shape, frame: Dp): Modifier = drawWithContent {
    // Only white: the shine is never yellow (Ernesto, 2026-12-01).
    val glow = Color.White
    drawContent()
    val p = progress()
    val run = stage(p, 0.66f, 0.93f, FastOutSlowInEasing)
    val flash = sin(PI.toFloat() * stage(p, 0.9f, 1f, LinearEasing))
    if ((run <= 0f || run >= 1f) && flash <= 0f) return@drawWithContent
    val stroke = frame.toPx()
    val inset = stroke / 2
    val outline = shape.createOutline(Size(size.width - stroke, size.height - stroke), layoutDirection, this)
    val path = Path().apply {
        addOutline(outline)
        translate(Offset(inset, inset))
    }
    val measure = PathMeasure().apply { setPath(path, false) }
    val length = measure.length
    if (length <= 0f) return@drawWithContent
    if (flash > 0f) drawPath(path, glow.copy(alpha = 0.7f * flash), style = Stroke(width = stroke * 1.4f))
    if (run <= 0f || run >= 1f) return@drawWithContent
    // Where the top centre is along the path.
    var top = 0f
    var nearest = Float.MAX_VALUE
    for (i in 0 until 200) {
        val d = length * i / 200f
        val at = measure.getPosition(d)
        val gap = abs(at.x - size.width / 2) + at.y
        if (gap < nearest) {
            nearest = gap
            top = d
        }
    }
    val trail = length * 0.22f
    val head = run * length / 2
    val fade = 1f - stage(run, 0.8f, 1f, LinearEasing)
    for (direction in listOf(1f, -1f)) {
        val steps = 16
        for (i in 0 until steps) {
            val from = head - trail * (i + 1) / steps
            val to = head - trail * i / steps
            if (to <= 0f) continue
            val segment = Path()
            val start = top + direction * from.coerceAtLeast(0f)
            val end = top + direction * to
            val a = minOf(start, end).let { ((it % length) + length) % length }
            val b = a + abs(end - start)
            if (b <= length) {
                measure.getSegment(a, b, segment, true)
            } else {
                measure.getSegment(a, length, segment, true)
                measure.getSegment(0f, b - length, segment, true)
            }
            val strength = (1f - i / steps.toFloat()) * fade
            drawPath(segment, glow.copy(alpha = 0.45f * strength), style = Stroke(width = stroke * 3.5f, cap = StrokeCap.Butt))
            drawPath(segment, Color.White.copy(alpha = 0.9f * strength), style = Stroke(width = stroke * 1.1f, cap = StrokeCap.Butt))
        }
        // The head of the light, a soft glow.
        val at = measure.getPosition(((top + direction * head) % length + length) % length)
        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = fade), glow.copy(alpha = 0.6f * fade), Color.Transparent), center = at, radius = stroke * 6f),
            radius = stroke * 6f,
            center = at,
        )
    }
}

/** A ring and a crown of small stars that fly out of the icon and fade, over [part] from 0 to 1. */
internal fun DrawScope.burst(part: Float, accent: Color, unit: Float) {
    val white = Color.White
    if (part <= 0f || part >= 1f) return
    val radius = size.minDimension / 2
    val fade = 1f - part
    drawCircle(white.copy(alpha = fade * 0.8f), radius = radius * (1f + part * 1.3f), style = Stroke(width = unit * 0.7f * fade))
    repeat(ALERT_SPARKS) { i ->
        val angle = i * 2 * PI / ALERT_SPARKS + if (i % 2 == 0) 0.0 else 0.18
        val reach = radius * (1.15f + (1.2f + (i % 3) * 0.55f) * part)
        val at = Offset(center.x + cos(angle).toFloat() * reach, center.y + sin(angle).toFloat() * reach)
        val size = unit * (1.5f - (i % 3) * 0.35f) * (0.4f + fade * 0.6f)
        drawPath(star(at, size), (if (i % 3 == 1) accent else white).copy(alpha = fade))
    }
}

/** A small four-pointed star centred on [at]. */
private fun star(at: Offset, size: Float): Path = Path().apply {
    val inner = size * 0.28f
    moveTo(at.x, at.y - size)
    lineTo(at.x + inner, at.y - inner)
    lineTo(at.x + size, at.y)
    lineTo(at.x + inner, at.y + inner)
    lineTo(at.x, at.y + size)
    lineTo(at.x - inner, at.y + inner)
    lineTo(at.x - size, at.y)
    lineTo(at.x - inner, at.y - inner)
    close()
}

/** Whether this layout of [text] overflows its lines or breaks a word in two. */
internal fun TextLayoutResult.cutsAWord(text: String): Boolean {
    if (hasVisualOverflow) return true
    return (0 until lineCount - 1).any { line ->
        val end = getLineEnd(line)
        end in 1 until text.length && !text[end - 1].isWhitespace() && !text[end].isWhitespace()
    }
}

/** This text with everything but [number] at [size]. */
internal fun String.withSmallWords(number: String, size: TextUnit): AnnotatedString = buildAnnotatedString {
    val at = this@withSmallWords.indexOf(number)
    if (at < 0) {
        append(this@withSmallWords)
        return@buildAnnotatedString
    }
    withStyle(SpanStyle(fontSize = size)) { append(this@withSmallWords.substring(0, at)) }
    append(number)
    withStyle(SpanStyle(fontSize = size)) { append(this@withSmallWords.substring(at + number.length)) }
}

/** A very soft shadow under the texts of the card: enough to lift them, not so much that they blur on a projector. */
@Composable
internal fun Dp.textShadow(): Shadow = with(LocalDensity.current) {
    Shadow(Color.Black.copy(alpha = 0.18f), offset = Offset(0f, (this@textShadow * 0.25f).toPx()), blurRadius = (this@textShadow * 0.6f).toPx())
}

/**
 * A text size of [units] times this unit, the same on every device: the alert grows with the window, not with the font
 * size of the system, so a big font never pushes it off the screen.
 */
@Composable
internal fun Dp.fontSize(units: Float): TextUnit = with(LocalDensity.current) { (this@fontSize * units).toSp() }

/** Thin lines with a diamond in the middle and a dot at each end, all in the accent color, between the title and the player. */
@Composable
internal fun Ornament(accent: Color, unit: Dp, progress: () -> Float) {
    val line = (unit * 0.25f).coerceAtLeast(1.dp)
    // The lines open out of the diamond, which turns into place.
    val opening: GraphicsLayerScope.(TransformOrigin) -> Unit = { origin ->
        val part = stage(progress(), 0.44f, 0.64f)
        transformOrigin = origin
        scaleX = part
        alpha = part
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(unit * 1.5f)) {
        Row(Modifier.graphicsLayer { opening(TransformOrigin(1f, 0.5f)) }, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(unit * 0.7f).background(accent, CircleShape))
            Box(Modifier.width(unit * 14).height(line).background(accent.copy(alpha = 0.5f)))
        }
        Box(
            Modifier
                .graphicsLayer {
                    val part = stage(progress(), 0.42f, 0.62f, EaseOutBack)
                    scaleX = part
                    scaleY = part
                    rotationZ = (1f - part) * 180f
                }.size(unit * 1.4f)
                .rotate(45f)
                .background(accent),
        )
        Row(Modifier.graphicsLayer { opening(TransformOrigin(0f, 0.5f)) }, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(unit * 14).height(line).background(accent.copy(alpha = 0.5f)))
            Box(Modifier.size(unit * 0.7f).background(accent, CircleShape))
        }
    }
}

/**
 * The photo of the player in a ring of the accent color, or a person when there is none, with the flag (🌐 without a
 * country) on its bottom corner, as on the podium of the ranking (Ernesto, 2026-12-01). It pops into place, and the flag
 * comes in just after it.
 */
@Composable
internal fun AlertPhoto(shown: ShownTimerAlert, name: String, size: Dp, unit: Dp, accent: Color, progress: () -> Float) {
    Box(
        Modifier.graphicsLayer {
            val part = stage(progress(), 0.47f, 0.69f, EaseOutBack)
            scaleX = 0.4f + 0.6f * part
            scaleY = 0.4f + 0.6f * part
            alpha = stage(progress(), 0.47f, 0.56f, LinearEasing)
        },
    ) {
        // Raised a little, like the icon (Ernesto, 2026-12-01).
        Box(
            Modifier
                .shadow(unit * 1.2f, CircleShape)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .border((unit * 0.5f).coerceAtLeast(2.dp), accent, CircleShape)
                .padding((unit * 0.8f).coerceAtLeast(3.dp)),
        ) {
            PlayerPhoto(shown.photoUrl, name, size = size)
        }
        // The box takes the corner: the flag itself sits in its tooltip.
        Box(
            Modifier.align(Alignment.BottomEnd).graphicsLayer {
                val part = stage(progress(), 0.58f, 0.74f, EaseOutBack)
                scaleX = part
                scaleY = part
                rotationZ = (1f - part) * -25f
            },
        ) {
            // A real flag is raised too; the 🌐 of a player without a country has no card to lift.
            val raised = shown.country.isNotBlank() && !shown.country.equals("EU", ignoreCase = true)
            CountryFlag(
                shown.country,
                width = size * 0.42f,
                modifier = (if (raised) Modifier.shadow(unit * 0.6f, MaterialTheme.shapes.extraSmall) else Modifier).clip(MaterialTheme.shapes.extraSmall),
            )
        }
    }
}

/**
 * The name of the player. A name that wraps takes only the width of its longest line, not the whole row, so the photo
 * and the name stay centred together (Ernesto, 2026-12-01).
 */
@Composable
internal fun AlertName(name: String, unit: Dp, fontUnits: Float, centered: Boolean, modifier: Modifier = Modifier) {
    var linesWidth by remember(name) { mutableStateOf<Int?>(null) }
    Text(
        name,
        modifier = modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            val width = linesWidth?.coerceAtMost(placeable.width) ?: placeable.width
            layout(width, placeable.height) { placeable.place(0, 0) }
        },
        onTextLayout = { result ->
            linesWidth = if (centered) null else ceil((0 until result.lineCount).maxOf { result.getLineRight(it) }).toInt()
        },
        fontSize = unit.fontSize(fontUnits),
        lineHeight = unit.fontSize(fontUnits * 1.1f),
        style = (LocalTextStyle.current.copy(shadow = unit.textShadow())).emphasized(),
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        maxLines = if (centered) 3 else 2,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * The icon with a soft shadow of its own shape under it, so a white icon (the chicken) stands out on the light disc
 * (Ernesto, 2026-12-01).
 */
@Composable
internal fun RaisedAlertIcon(alert: TimerHandAlert, size: Dp) {
    val lift = size * 0.07f
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .offset(y = lift)
                .blur(lift, BlurredEdgeTreatment.Unbounded)
                .drawWithContent {
                    val shadow = Paint().apply { colorFilter = ColorFilter.tint(Color.Black.copy(alpha = 0.5f), BlendMode.SrcIn) }
                    drawIntoCanvas { canvas ->
                        canvas.saveLayer(Rect(Offset.Zero, this.size), shadow)
                        drawContent()
                        canvas.restore()
                    }
                },
        ) {
            AlertIcon(alert, size)
        }
        AlertIcon(alert, size)
    }
}

@Composable
private fun AlertIcon(alert: TimerHandAlert, size: Dp) {
    when (alert) {
        is TimerHandAlert.ChickenHand -> ChickenIcon(size = size)
        // The gold of the first place. The palm of the hand sits right and low in its glyph, with the thumb out to the
        // left: the icon moves up and left so the hand looks centred in its disc (Ernesto, 2026-12-01).
        is TimerHandAlert.BestHand -> BestHandIcon(place = 1, size = size, modifier = Modifier.offset(x = -size * 0.08f, y = -size * 0.06f), contentDescription = null)
        is TimerHandAlert.BestTableScore -> BestTableScoreIcon(place = 1, size = size, contentDescription = null)
        is TimerHandAlert.BestHandScore -> BestHandScoreIcon(place = 1, size = size, contentDescription = null)
    }
}
