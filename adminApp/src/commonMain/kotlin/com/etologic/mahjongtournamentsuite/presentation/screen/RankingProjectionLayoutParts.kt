package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_part
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.sign

/** The numbers of a place on the podium, at most two: the hand points or chicken hands, the table points, the score. */
@Composable
internal fun RankingPodiumValues(page: RankingPage, row: RankingRow, valueSize: TextUnit, labelSize: TextUnit, compact: Boolean, modifier: Modifier = Modifier) {
    val values = rankingValueColumns(page).take(2)
    Row(
        horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.lg, Alignment.CenterHorizontally),
        modifier = modifier,
    ) {
        values.forEach { column ->
            // On a narrow step the columns share its width: the titles go on two lines, never the numbers.
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = column.value(row),
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = valueSize, lineHeight = valueSize * 1.1f, fontWeight = FontWeight.ExtraBold).inTextFont(),
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = if (compact) column.shortHeader else column.header,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = labelSize, lineHeight = labelSize * 1.2f, letterSpacing = 0.06.em).emphasized(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.widthIn(max = 120.dp),
                )
            }
        }
    }
}

/**
 * The top of a wide screen (Ernesto, 2026-12-01): the tournament in the upper left corner with the logos of its
 * organizers under it, the logo of the EMA in the upper right corner, and in the middle the round, the title of the
 * list and its parts. The whole bottom of the screen is left to the list.
 */
@Composable
internal fun RankingProjectionHeader(
    titles: List<String>,
    current: Int,
    tournamentName: String?,
    roundText: String?,
    /** The title and the parts show only with a list on screen. */
    showTitles: Boolean,
    part: Int,
    parts: Int,
    modifier: Modifier = Modifier,
    organizerLogos: @Composable () -> Unit = {},
    emaLogo: @Composable () -> Unit = {},
    /** The seconds to the next screen while the screens go by themselves, or null when they do not. */
    remainingSeconds: Int? = null,
    intervalSeconds: Int = 0,
    /** The height of the logos of the organizers: the title goes in the middle of their height (Ernesto, 2026-12-01). */
    titleBandHeight: Dp = 0.dp,
) {
    val sideStyle = MaterialTheme.typography.titleLarge.copy(letterSpacing = 0.08.em)
    Row(modifier, verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xl)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            Text(
                text = tournamentName.orEmpty(),
                style = sideStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("ranking_tournament_line"),
            )
            organizerLogos()
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // The round in line with the tournament, and the title in line with the logos of the organizers under it.
            Text(
                text = roundText.orEmpty(),
                style = sideStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.testTag("ranking_round_line"),
            )
            if (showTitles) {
                // The title in the middle of the height of the logos, the dots of its parts right under it and the time
                // to the next screen a thin line under them: nothing takes room from the list (Ernesto, 2026-12-01).
                TitleOverExtras(
                    bandHeight = titleBandHeight,
                    modifier = Modifier.padding(top = MtsTheme.spacing.sm),
                    title = { RankingTitleCarousel(titles, current, compact = false, scale = 1.3f) },
                    extras = { RankingPartsLine(part, parts, remainingSeconds, intervalSeconds, Modifier.padding(top = MtsTheme.spacing.sm)) },
                )
            }
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.TopEnd) { emaLogo() }
    }
}

/**
 * The titles of the lists as a carousel (Ernesto, 2026-11-30): the list on screen big in the middle, the one before it
 * small and grey on the left, the next one on the right. A change of list slides them along.
 */
@Composable
internal fun RankingTitleCarousel(titles: List<String>, current: Int, compact: Boolean, scale: Float, modifier: Modifier = Modifier) {
    val base = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium
    val style = base.copy(fontSize = base.fontSize * scale, lineHeight = base.lineHeight * scale).emphasized()
    val strong = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    // The titles beside go right next to the one on screen, a gap apart (Ernesto, 2026-11-30).
    val measurer = rememberTextMeasurer()
    val widths = remember(titles, style) { titles.map { measurer.measure(it.uppercase(), style, maxLines = 1, softWrap = false).size.width.toFloat() } }
    val centerHalf by animateFloatAsState((widths.getOrNull(current) ?: 0f) / 2f, tween(CAROUSEL_MILLIS, easing = FastOutSlowInEasing), label = "carouselCenter")
    val density = LocalDensity.current
    val gap = with(density) { MtsTheme.spacing.xl.toPx() }
    // Room for the widest title with the widest one beside it on each side, so the titles beside are never cut by the
    // edges (Ernesto, 2026-11-30). On a phone there is nothing beside.
    val sideRoom = if (compact) 0f else 2f * (gap + (widths.maxOrNull() ?: 0f) * CAROUSEL_SIDE_SCALE)
    val minWidth = with(density) { ((widths.maxOrNull() ?: 0f) + sideRoom).toDp() }
    Box(
        modifier
            .widthIn(min = minWidth)
            .clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        titles.forEachIndexed { index, title ->
            val target = rankingCarouselSlot(index, current, titles.size).toFloat()
            val position = remember { Animatable(target) }
            LaunchedEffect(target) {
                val from = position.value
                if (abs(target - from) > 2f) {
                    // Off one side and in by the other: it leaves on its side, out of sight, then waits on the other.
                    position.animateTo(from + sign(from - target), tween(CAROUSEL_MILLIS, easing = FastOutSlowInEasing))
                    position.snapTo(target)
                } else {
                    position.animateTo(target, tween(CAROUSEL_MILLIS, easing = FastOutSlowInEasing))
                }
            }
            val distance = abs(position.value)
            val near = distance.coerceAtMost(1f)
            val size = 1f + (CAROUSEL_SIDE_SCALE - 1f) * near
            // Between the logos of a phone there is no room beside the title: the others only slide out and in.
            val sideAlpha = if (compact) 0f else CAROUSEL_SIDE_ALPHA
            val alpha = if (distance <= 1f) 1f + (sideAlpha - 1f) * near else (sideAlpha * (2f - distance)).coerceAtLeast(0f)
            Text(
                text = title.uppercase(),
                style = style,
                color = lerp(strong, muted, near),
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .graphicsLayer {
                        translationX = position.value * (centerHalf + gap + widths[index] * CAROUSEL_SIDE_SCALE / 2f)
                        scaleX = size
                        scaleY = size
                        this.alpha = alpha
                    }
                    // Each title beside fades out across its own width, from the side of the title on screen to its
                    // outer end, whatever its length (Ernesto, 2026-12-01). On a phone there are none.
                    .then(
                        if (compact) {
                            Modifier
                        } else {
                            Modifier
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                .drawWithContent {
                                    drawContent()
                                    val fade = abs(position.value).coerceAtMost(1f)
                                    if (fade > 0f) {
                                        val inner = Color.Black
                                        val outer = Color.Black.copy(alpha = 1f - fade)
                                        val left = position.value < 0f
                                        drawRect(
                                            brush = Brush.horizontalGradient(
                                                0f to if (left) outer else inner,
                                                1f to if (left) inner else outer,
                                            ),
                                            blendMode = BlendMode.DstIn,
                                        )
                                    }
                                }
                        },
                    )
                    // Only the list on screen is read out.
                    .then(if (index == current) Modifier else Modifier.clearAndSetSemantics {}),
            )
        }
    }
}

/** Where the title of list [index] goes in the carousel: 0 in the middle, -1 on the left, 1 on the right, beyond out of sight. */
internal fun rankingCarouselSlot(index: Int, current: Int, count: Int): Int {
    if (count <= 0) return 0
    var slot = ((index - current) % count + count) % count
    if (slot > count / 2) slot -= count
    return slot
}

private const val CAROUSEL_SIDE_SCALE = 0.42f

private const val CAROUSEL_SIDE_ALPHA = 0.55f

private const val CAROUSEL_MILLIS = 600

/**
 * The countdown empties smoothly, not a step each second (Ernesto, 2026-11-30): through each second it goes on to the
 * next value. A new count starts full.
 */
@Composable
private fun rememberSmoothCountdown(remaining: Int, total: Int): () -> Float {
    val count = total.coerceAtLeast(1)
    // How much of the current second has passed. It runs as an endless animation, which the UI tests do not wait for:
    // there the countdown moves a step each second.
    val passed = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(remaining) {
        passed.floatValue = 0f
        val start = withInfiniteAnimationFrameNanos { it }
        while (passed.floatValue < 1f) {
            withInfiniteAnimationFrameNanos { now -> passed.floatValue = ((now - start) / 1_000_000_000f).coerceIn(0f, 1f) }
        }
    }
    return { ((remaining - passed.floatValue) / count).coerceIn(0f, 1f) }
}

/**
 * Under the title of a wide screen, a thin line with a stretch for each part of the list (Ernesto, 2026-12-01): the
 * parts already shown full, the one on screen filling up with the time to the next screen, the next ones empty. With
 * one part it is only the time, and nothing when the screens do not go by themselves.
 */
@Composable
internal fun RankingPartsLine(part: Int, parts: Int, remainingSeconds: Int?, intervalSeconds: Int, modifier: Modifier = Modifier) {
    if (parts <= 1 && remainingSeconds == null) return
    val count = parts.coerceAtLeast(1)
    val description = stringResource(Res.string.ranking_control_part, part, count)
    val color = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    Row(
        modifier = modifier
            .width(RANKING_COUNTDOWN_LINE_WIDTH)
            .testTag("ranking_footer")
            .semantics(mergeDescendants = true) { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
    ) {
        repeat(count) { index ->
            val stretch = Modifier.weight(1f).height(RANKING_PARTS_LINE_HEIGHT)
            when {
                index + 1 < part -> Box(stretch.background(color, CircleShape))
                index + 1 > part -> Box(stretch.background(track, CircleShape))
                remainingSeconds == null -> Box(stretch.background(color, CircleShape))
                else -> {
                    val left = rememberSmoothCountdown(remainingSeconds, intervalSeconds)
                    LinearProgressIndicator(
                        progress = { 1f - left() },
                        modifier = stretch.testTag("ranking_countdown"),
                        color = color,
                        trackColor = track,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                }
            }
        }
    }
}

/** The height of the line of the parts and the time under the title of a wide screen. */
private val RANKING_PARTS_LINE_HEIGHT = 4.dp

/** The same countdown on a phone: a thin bar under the title. */
@Composable
internal fun RankingCountdownBar(remaining: Int, total: Int, modifier: Modifier = Modifier) {
    // It fills from left to right as the next screen comes near (Ernesto, 2026-12-14), like the line of the projection.
    val left = rememberSmoothCountdown(remaining, total)
    LinearProgressIndicator(
        progress = { 1f - left() },
        modifier = modifier.fillMaxWidth().height(4.dp),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

/** The smallest and the biggest row of a wide screen: the rows grow to fill the column, up to a size that still looks good. */
internal val MIN_ROW_HEIGHT = 40.dp

internal val MAX_ROW_HEIGHT = 76.dp

/**
 * The projected ranking sizes its text to the screen, not to the font size of the device: a bigger font of the system
 * would push the rows out of their parts.
 */
@Composable
internal fun RankingFixedFontScale(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f), content = content)
}
