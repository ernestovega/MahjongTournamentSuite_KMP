package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhoto
import com.etologic.mahjongtournamentsuite.presentation.theme.GangOfThreeFontFamily
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import kotlinx.coroutines.delay
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.country
import mahjongtournamentsuite.adminapp.generated.resources.photo
import mahjongtournamentsuite.adminapp.generated.resources.podium_place_1
import mahjongtournamentsuite.adminapp.generated.resources.podium_place_2
import mahjongtournamentsuite.adminapp.generated.resources.podium_place_3
import mahjongtournamentsuite.adminapp.generated.resources.points
import mahjongtournamentsuite.adminapp.generated.resources.ranking_column_place
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_part
import mahjongtournamentsuite.adminapp.generated.resources.score
import mahjongtournamentsuite.adminapp.generated.resources.table_points
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sign

/*
 * The look of the projected ranking (Ernesto, 2026-11-29, design 4 of the proposals): the first part of each list shows
 * its top three on a podium of three steps, centered in height, with the next rows beside it; the other parts show the
 * rows in two columns. On a phone the rows go under the podium, in one column. The colors are those of the app (the grey
 * pages and white or dark grey rows); the green, or the color of the organizer, marks the countdown and the part.
 */

/** Where the rows of the parts go, once the screen knows its size: see [rankingPartCount]. */
internal data class RankingPartLayout(val firstRows: Int, val perPart: Int, val podiumPlaces: Int = RANKING_PODIUM_PLACES)

/**
 * The body of a list of the ranking: the podium and the rows of [part]. It tells [onLayout] how many rows each part
 * takes, and [onMaxRowsChanged] how many rows the screen holds at a readable size (for the control of the rows).
 */
@Composable
internal fun RankingProjectionBody(
    page: RankingPage,
    part: Int,
    /** The rows a wide screen shows in a part after the first one: half in each column. */
    rowsPerScreen: Int,
    compact: Boolean,
    /** How the list shows its top three: alone and bigger, beside the rows, or as rows (Ernesto, 2026-11-30). */
    podiumMode: RankingPodiumMode = RankingPodiumMode.WITH_LIST,
    onLayout: (RankingPartLayout) -> Unit,
    onMaxRowsChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // A new list or part comes in softly and quickly (Ernesto, 2026-12-01): the old one fades out a little to the left,
    // the new one fades in while its rows slide in one after the other.
    AnimatedContent(
        targetState = RankingBodyState(page, part),
        contentKey = { it.page.key to it.part },
        transitionSpec = {
            (fadeIn(tween(BODY_IN_MILLIS, delayMillis = BODY_OUT_MILLIS / 2)))
                .togetherWith(fadeOut(tween(BODY_OUT_MILLIS)) + slideOutHorizontally(tween(BODY_OUT_MILLIS, easing = FastOutSlowInEasing)) { -it / 24 })
        },
        modifier = modifier,
        label = "rankingBody",
    ) { state ->
        RankingProjectionBodyContent(state.page, state.part, rowsPerScreen, compact, podiumMode, onLayout, onMaxRowsChanged, Modifier.fillMaxSize())
    }
}

private data class RankingBodyState(val page: RankingPage, val part: Int)

private const val BODY_IN_MILLIS = 260
private const val BODY_OUT_MILLIS = 200

/** How long each row waits after the one above it to slide in, and how long it slides. */
private const val ROW_STAGGER_MILLIS = 35L
private const val ROW_SLIDE_MILLIS = 380
private val ROW_SLIDE_DISTANCE = 40.dp

@Composable
private fun RankingProjectionBodyContent(
    page: RankingPage,
    part: Int,
    rowsPerScreen: Int,
    compact: Boolean,
    podiumMode: RankingPodiumMode,
    onLayout: (RankingPartLayout) -> Unit,
    onMaxRowsChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val height = maxHeight
        val podiumAlone = podiumMode == RankingPodiumMode.FULL_SCREEN
        val withPodium = podiumMode != RankingPodiumMode.NONE
        if (compact) {
            // A phone reads the ranking in the hand: the text of a list, a little bigger on a tablet held upright.
            val scale = (maxWidth / COMPACT_REFERENCE_WIDTH).coerceIn(1f, COMPACT_MAX_TEXT_SCALE)
            val fontSize = 16.sp * scale
            val rowHeight = 32.dp * scale + MtsTheme.spacing.md
            val gap = MtsTheme.spacing.xs
            val headerHeight = 32.dp * scale
            val podiumHeight = if (podiumAlone) minOf(height, 400.dp * scale) else minOf(height * 0.46f, 320.dp * scale)
            // The podium can take a little more than its share, with long names and its numbers: the rows under it are
            // counted with the room it really takes, so the last one is never cut.
            var podiumTaken by remember { mutableStateOf(0.dp) }
            val density = LocalDensity.current
            val perPart = rowsThatFit(height - headerHeight, rowHeight, gap).coerceAtLeast(1)
            val firstRows = when (podiumMode) {
                RankingPodiumMode.FULL_SCREEN -> 0
                RankingPodiumMode.WITH_LIST -> rowsThatFit(height - maxOf(podiumHeight, podiumTaken) - MtsTheme.spacing.md - headerHeight, rowHeight, gap)
                RankingPodiumMode.NONE -> perPart
            }
            val layout = RankingPartLayout(firstRows, perPart, podiumPlaces = if (withPodium) RANKING_PODIUM_PLACES else 0)
            LaunchedEffect(layout) {
                onLayout(layout)
                onMaxRowsChanged(MAX_ROWS_PER_SCROLL)
            }
            val rows = page.rows.slice(rankingPartRows(page.rows.size, part, layout.firstRows, layout.perPart, layout.podiumPlaces))
            val sizes = RankingRowSizes(rowHeight, gap, headerHeight, fontSize, compact = true)
            Column(Modifier.fillMaxSize(), verticalArrangement = if (podiumAlone && part == 0) Arrangement.Center else Arrangement.Top) {
                if (part == 0 && withPodium) {
                    RankingPodium(
                        page,
                        height = podiumHeight,
                        width = this@BoxWithConstraints.maxWidth,
                        compact = true,
                        alone = podiumAlone,
                        modifier = Modifier.onSizeChanged { podiumTaken = with(density) { it.height.toDp() } },
                    )
                    Spacer(Modifier.height(MtsTheme.spacing.md))
                }
                if (rows.isNotEmpty()) RankingRowsColumn(page, rows, sizes, Modifier.fillMaxWidth())
            }
        } else {
            val gap = MtsTheme.spacing.sm
            val headerHeight = 32.dp
            val maxPerColumn = rowsThatFit(height - headerHeight, MIN_ROW_HEIGHT, gap).coerceAtLeast(1)
            // The rows of a screen go half in each column (Ernesto, 2026-11-29).
            val perColumn = ceil(rowsPerScreen / 2f).toInt().coerceIn(1, maxPerColumn)
            val layout = rankingPartLayout(perColumn, podiumMode)
            LaunchedEffect(layout, maxPerColumn) {
                onLayout(layout)
                onMaxRowsChanged(maxPerColumn * 2)
            }
            val rowHeight = ((height - headerHeight - gap * perColumn.toFloat()) / perColumn.toFloat()).coerceIn(MIN_ROW_HEIGHT, MAX_ROW_HEIGHT)
            // Smaller than the row allows, so that long names fit (Ernesto, 2026-12-01).
            val fontSize = (rowHeight.value * 0.34f).coerceIn(14f, 28f).sp
            val sizes = RankingRowSizes(rowHeight, gap, headerHeight, fontSize, compact = false)
            val rows = page.rows.slice(rankingPartRows(page.rows.size, part, layout.firstRows, layout.perPart, layout.podiumPlaces))
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxxl)) {
                if (part == 0 && withPodium) {
                    // The podium in the middle of the height of the list beside it, or of the screen when alone
                    // (Ernesto, 2026-11-29 and 2026-12-01).
                    val listHeight = if (rows.isEmpty()) height else minOf(height, headerHeight + (sizes.rowHeight + gap) * rows.size.toFloat())
                    CenteredOver(
                        span = listHeight,
                        modifier = Modifier.weight(if (rows.isEmpty()) 1f else 0.47f).fillMaxHeight(),
                    ) {
                        // Alone, the podium takes most of the width (Ernesto, 2026-11-30).
                        val podiumWidth = if (podiumAlone) minOf(this@BoxWithConstraints.maxWidth * 0.8f, 1600.dp) else minOf(this@BoxWithConstraints.maxWidth * 0.47f, 960.dp)
                        RankingPodium(page, height = height, width = podiumWidth, compact = false, alone = podiumAlone, listTextSize = fontSize)
                    }
                    if (rows.isNotEmpty()) RankingRowsColumn(page, rows, sizes, Modifier.weight(0.53f))
                } else {
                    RankingRowsColumn(page, rows.take(perColumn), sizes, Modifier.weight(1f))
                    RankingRowsColumn(page, rows.drop(perColumn), sizes, Modifier.weight(1f))
                }
            }
        }
    }
}

/** The rows that fit in [height] under the header of the columns: each row with the gap above it. */
private fun rowsThatFit(height: Dp, rowHeight: Dp, gap: Dp): Int = floor((height / (rowHeight + gap)).toDouble()).toInt().coerceAtLeast(0)

private class RankingRowSizes(val rowHeight: Dp, val gap: Dp, val headerHeight: Dp, val fontSize: TextUnit, val compact: Boolean)

/** A value at the end of each row, such as the table points, with its header. */
private class RankingValueColumn(
    val header: String,
    val strong: Boolean,
    /** The header where there is little room: "Points" for "Table points" under the podium of a phone (Ernesto, 2026-12-01). */
    val shortHeader: String = header,
    val value: (RankingRow) -> String,
)

@Composable
private fun rankingValueColumns(page: RankingPage): List<RankingValueColumn> {
    val points = stringResource(Res.string.table_points)
    val shortPoints = stringResource(Res.string.points)
    val score = stringResource(Res.string.score)
    return remember(page.extraHeader, page.showPoints, page.showScore, points, shortPoints, score) {
        listOfNotNull(
            page.extraHeader?.let { header -> RankingValueColumn(header, strong = true) { it.extra.orEmpty() } },
            RankingValueColumn(points, strong = page.extraHeader == null, shortHeader = shortPoints) { formatPoints(it.points) }.takeIf { page.showPoints },
            RankingValueColumn(score, strong = false) { it.score.toString() }.takeIf { page.showScore },
        )
    }
}

/** The background of a row: white on the grey page, or the dark grey of the cards in the dark theme. */
@Composable
private fun rankingRowColor(): Color {
    val scheme = MaterialTheme.colorScheme
    return if (scheme.background.luminance() < 0.5f) scheme.surface else scheme.surfaceContainerLowest
}

@Composable
private fun RankingRowsColumn(page: RankingPage, rows: List<RankingRow>, sizes: RankingRowSizes, modifier: Modifier) {
    val values = rankingValueColumns(page)
    val textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = sizes.fontSize, lineHeight = sizes.fontSize * 1.2f).emphasized().inTextFont()
    val headerStyle = MaterialTheme.typography.labelMedium.copy(fontSize = if (sizes.compact) 11.sp else 13.sp).emphasized()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // Every part of the list has the same columns: they are measured on all its rows.
    // On a wide screen every column has its title (Ernesto, 2026-12-01): a column is as wide as its title too.
    val placeTitle = stringResource(Res.string.ranking_column_place)
    val countryTitle = stringResource(Res.string.country)
    val photoTitle = stringResource(Res.string.photo)
    val fontDp = with(density) { sizes.fontSize.toDp() }
    val photoRoom = sizes.rowHeight * RANKING_ROW_PHOTO_SHARE + if (sizes.compact) 0.dp else MtsTheme.spacing.sm * 2
    val digitsRoom = MtsTheme.spacing.xs
    val lead = remember(page, textStyle, headerStyle, sizes, placeTitle, countryTitle, photoTitle) {
        with(density) {
            fun title(text: String): Dp = if (sizes.compact) 0.dp else measurer.measure(text, headerStyle, maxLines = 1, softWrap = false).size.width.toDp()
            RankingLeadWidths(
                position = maxOf(page.rows.maxOf { measurer.measure(it.position.toString(), textStyle).size.width }.toDp() + digitsRoom, title(placeTitle)),
                flag = maxOf(rankingFlagWidth(fontDp), title(countryTitle)),
                photo = maxOf(photoRoom, title(photoTitle)),
            )
        }
    }
    val valueWidths = remember(page, textStyle, headerStyle, values) {
        values.map { column ->
            val widest = page.rows.maxOf { measurer.measure(column.value(it), textStyle).size.width }
            // On a phone the header takes its short form ("Points", not "Table points"), so the names keep their room.
            val headerText = if (sizes.compact) column.shortHeader else column.header
            val header = measurer.measure(headerText, headerStyle).size.width
            with(density) { maxOf(widest, header).toDp() } + MtsTheme.spacing.sm
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(sizes.gap)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(sizes.headerHeight).padding(horizontal = MtsTheme.spacing.md),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(rankingRowGap(sizes), Alignment.End),
        ) {
            // On a wide screen every column has its title, over the same widths as the rows (Ernesto, 2026-12-01).
            if (!sizes.compact) {
                @Composable
                fun Title(text: String, width: Dp) = Text(
                    text = text,
                    style = headerStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(width),
                )
                Title(placeTitle, lead.position)
                if (page.showCountry) Title(countryTitle, lead.flag)
                if (page.showPhoto) Title(photoTitle, lead.photo)
                Text(
                    text = page.nameHeader,
                    style = headerStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            values.forEachIndexed { index, column ->
                Text(
                    text = if (sizes.compact) column.shortHeader else column.header,
                    style = headerStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.width(valueWidths[index]),
                )
            }
        }
        rows.forEachIndexed { index, row -> RankingCardRow(page, row, sizes, textStyle, lead, values, valueWidths, appearOrder = index) }
    }
}

@Composable
private fun RankingCardRow(
    page: RankingPage,
    row: RankingRow,
    sizes: RankingRowSizes,
    textStyle: TextStyle,
    lead: RankingLeadWidths,
    values: List<RankingValueColumn>,
    valueWidths: List<Dp>,
    /** Its place in the column: the rows slide in one after the other. */
    appearOrder: Int = 0,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val density = LocalDensity.current
    val fontDp = with(density) { sizes.fontSize.toDp() }
    // Each row slides in from a little to the right with an easing, after the one above it (Ernesto, 2026-12-01).
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(ROW_STAGGER_MILLIS * appearOrder)
        appear.animateTo(1f, tween(ROW_SLIDE_MILLIS, easing = FastOutSlowInEasing))
    }
    val slide = with(density) { ROW_SLIDE_DISTANCE.toPx() }
    Row(
        modifier = Modifier
            .graphicsLayer {
                translationX = (1f - appear.value) * slide
                alpha = appear.value
            }
            .fillMaxWidth()
            .height(sizes.rowHeight)
            .background(rankingRowColor(), MaterialTheme.shapes.medium)
            .padding(horizontal = MtsTheme.spacing.md)
            .testTag("ranking_row_${row.key}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(rankingRowGap(sizes)),
    ) {
        Text(row.position.toString(), style = textStyle, color = muted, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.width(lead.position))
        if (page.showCountry) Box(Modifier.width(lead.flag), contentAlignment = Alignment.Center) { CountryFlag(row.country, width = rankingFlagWidth(fontDp)) }
        if (page.showPhoto) {
            // A little more room at both sides of the photo on a wide screen (Ernesto, 2026-12-01).
            Box(Modifier.width(lead.photo), contentAlignment = Alignment.Center) {
                PlayerPhoto(row.photoUrl, row.name, size = sizes.rowHeight * RANKING_ROW_PHOTO_SHARE)
            }
        }
        // The team goes under the name, smaller, on a wide screen, so the name has the whole width
        // (Ernesto, 2026-12-01).
        val team = row.team?.takeIf { !sizes.compact && page.teamHeader != null && it.isNotBlank() }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                text = row.name,
                style = textStyle.copy(textDecoration = if (row.isExcluded) TextDecoration.LineThrough else null),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (team != null) {
                Text(
                    text = team,
                    // Never smaller than 12 sp, so it is read from the back of the room.
                    style = textStyle.copy(fontSize = maxOf(sizes.fontSize.value * 0.62f, 12f).sp, lineHeight = maxOf(sizes.fontSize.value * 0.74f, 14.5f).sp, fontWeight = FontWeight.Medium),
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        values.forEachIndexed { index, column ->
            Text(
                text = column.value(row),
                style = if (column.strong) textStyle else textStyle.emphasized(),
                color = if (column.strong) MaterialTheme.colorScheme.onSurface else muted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.width(valueWidths[index]),
            )
        }
    }
}

/** The room between the columns of a row: more on a wide screen, where the names leave room (Ernesto, 2026-12-01). */
@Composable
private fun rankingRowGap(sizes: RankingRowSizes): Dp = if (sizes.compact) MtsTheme.spacing.sm else MtsTheme.spacing.xl

/** The widths of the place, the flag and the photo of the rows of a list, the same in all of them and their titles. */
private class RankingLeadWidths(val position: Dp, val flag: Dp, val photo: Dp)

/** The width of the flag of a row. */
private fun rankingFlagWidth(fontDp: Dp): Dp = (fontDp * 1.4f).coerceIn(20.dp, 56.dp)

/** The share of the height of a row for its photo. */
private const val RANKING_ROW_PHOTO_SHARE = 0.74f

/** The medal color of [place]: gold, silver or bronze. */
@Composable
private fun medalColor(place: Int): Color = when (place) {
    1 -> MtsTheme.colors.medalGold
    2 -> MtsTheme.colors.medalSilver
    else -> MtsTheme.colors.medalBronze
}

/**
 * The top three of [page] on three steps: the second, the first and the third, each with the photo, the name and its
 * points over a step of its medal color with its number. A place still hidden for the prize giving shows "???", the
 * empty photo and which place it is. [height] is the room of the screen, which sets every size.
 */
@Composable
internal fun RankingPodium(
    page: RankingPage,
    height: Dp,
    width: Dp,
    compact: Boolean,
    modifier: Modifier = Modifier,
    /** On a screen of its own: wider steps, and on a wide screen bigger photos and text (Ernesto, 2026-11-30). */
    alone: Boolean = false,
    /** The size of the names in the list beside it: the podium is never smaller (Ernesto, 2026-12-01). */
    listTextSize: TextUnit = TextUnit.Unspecified,
) {
    val top = page.rows.take(RANKING_PODIUM_PLACES)
    if (top.isEmpty()) return
    val stepWidth = minOf(
        width / 3f,
        when {
            compact -> 240.dp
            alone -> 520.dp
            else -> 300.dp
        },
    )
    val baseColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    Column(modifier.testTag("ranking_podium"), horizontalAlignment = Alignment.CenterHorizontally) {
        // Where the photo (or the name) of each place is, in the podium, for its celebration.
        val anchors = remember { mutableStateMapOf<Int, Rect>() }
        var podiumOrigin by remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.onGloballyPositioned { podiumOrigin = it.positionInRoot() }) {
            top.forEachIndexed { index, row ->
                val place = index + 1
                val anchor = anchors[place]
                // Every place keeps the halo of its medal (Ernesto, 2026-12-01); the one that celebrates gets its flash.
                if (anchor != null) {
                    val celebrates = place == page.celebrate && !row.isMasked
                    key(page.key, place, "halo", celebrates) {
                        RankingCelebration(place, anchor.translate(-podiumOrigin), Modifier.matchParentSize(), behind = true, steady = !celebrates)
                    }
                }
            }
            Row(verticalAlignment = Alignment.Bottom) {
                listOf(1, 0, 2).mapNotNull { index -> top.getOrNull(index)?.let { index + 1 to it } }.forEach { (place, row) ->
                    RankingPodiumStep(page, place, row, stepWidth, if (alone && !compact) height * ALONE_STEPS_SHARE else height, compact, big = alone && !compact, listTextSize = listTextSize, onAnchor = { anchors[place] = it })
                }
            }
            // Only one place celebrates, [RankingPage.celebrate]: the best one revealed, or the first in the last round
            // (Ernesto, 2026-11-30).
            top.forEachIndexed { index, row ->
                val place = index + 1
                val anchor = anchors[place]
                if (place == page.celebrate && !row.isMasked && anchor != null) {
                    key(page.key, place) { RankingCelebration(place, anchor.translate(-podiumOrigin), Modifier.matchParentSize()) }
                }
            }
        }
        Box(Modifier.width(stepWidth * 3f + MtsTheme.spacing.xxl).height(8.dp).background(baseColor, MaterialTheme.shapes.extraSmall))
    }
}

@Composable
private fun RankingPodiumStep(
    page: RankingPage,
    place: Int,
    row: RankingRow,
    width: Dp,
    height: Dp,
    compact: Boolean,
    big: Boolean,
    listTextSize: TextUnit,
    onAnchor: (Rect) -> Unit,
) {
    val grow = if (big) PODIUM_ALONE_SCALE else 1f
    val medal = medalColor(place)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val density = LocalDensity.current
    fun Dp.asSp(): TextUnit = with(density) { this@asSp.toSp() }
    val blockHeight = height * grow * when (place) {
        1 -> if (compact) 0.36f else 0.30f
        2 -> if (compact) 0.26f else 0.22f
        else -> if (compact) 0.19f else 0.16f
    }
    // Bigger photos beside a list on a wide screen (Ernesto, 2026-12-01). Alone they are already bigger, by [grow].
    // Each place a little smaller than the one above it: the third under the second (Ernesto, 2026-12-01).
    val photoShare = when {
        compact -> floatArrayOf(0.24f, 0.19f, 0.165f)
        big -> floatArrayOf(0.17f, 0.135f, 0.12f)
        else -> floatArrayOf(0.22f, 0.175f, 0.155f)
    }[place - 1]
    val photoSize = height * grow * photoShare
    // The names, teams and numbers of the podium are bigger than those of the list beside it (Ernesto, 2026-12-01).
    val listSize = if (listTextSize.isSp) listTextSize.value else 0f
    // The name of the first a little bigger, of the third a little smaller (Ernesto, 2026-12-01).
    val placeScale = floatArrayOf(1.12f, 1f, 0.9f)[place - 1]
    val nameSize = (maxOf((height * grow * if (compact) 0.05f else 0.034f).asSp().value, listSize * 1.15f) * placeScale).sp
    // The numbers stay where they were, under the name, a little smaller than it (Ernesto, 2026-12-01).
    val valueSize = maxOf((height * grow * if (compact) 0.06f else 0.038f).asSp().value, listSize * 0.95f).sp
    val labelSize = maxOf((height * grow * if (compact) 0.028f else 0.014f).asSp().value, 9f, listSize * 0.5f).sp
    val teamSize = maxOf(labelSize.value * 1.25f, listSize * 0.8f).sp
    val ring = (photoSize * 0.05f).coerceAtLeast(2.dp)
    // One room between every part of a place, from the size of its name, so it grows with the screen: trophy, photo,
    // name, team, numbers and step, each the same distance apart (Ernesto, 2026-12-01).
    val unit = with(density) { nameSize.toDp() }.coerceAtLeast(20.dp)
    val gap = unit * 0.675f
    val trophyGap = gap
    val photoGap = gap
    val teamGap = gap
    val valuesGap = gap
    val stepGap = gap
    val placeLabel = stringResource(
        when (place) {
            1 -> Res.string.podium_place_1
            2 -> Res.string.podium_place_2
            else -> Res.string.podium_place_3
        },
    )
    val nameStyle = MaterialTheme.typography.titleLarge.copy(fontSize = nameSize, lineHeight = nameSize * 1.15f, fontWeight = FontWeight.ExtraBold).inTextFont()
    val nameText = if (row.isMasked) "???" else row.name
    val team = row.team?.takeIf { !row.isMasked && !compact && page.teamHeader != null && it.isNotBlank() }
    // The line under the name: the team (none on a phone). A hidden place shows only "???": its step already says which
    // place it is (Ernesto, 2026-12-01).
    val secondLine = team != null
    // A place takes the same room hidden and revealed, so the steps do not tell how long a hidden name is: room for a
    // name of two lines and the line under it. What a place does not use goes over its trophy, so the trophy, the
    // photo, the name, the team and the numbers keep together (Ernesto, 2026-12-01).
    val measurer = rememberTextMeasurer()
    val namePadding = MtsTheme.spacing.xs
    val underLine = with(density) { (maxOf(labelSize.value * 1.4f, teamSize.value) * 1.5f).sp.toDp() }
    val spare = remember(nameText, nameStyle, width, secondLine, teamGap, underLine) {
        with(density) {
            val textWidth = (width - namePadding * 2).roundToPx().coerceAtLeast(1)
            val lines = measurer.measure(nameText, nameStyle, maxLines = 2, constraints = Constraints(maxWidth = textWidth)).lineCount
            nameStyle.lineHeight.toDp() * (2 - lines).toFloat() + if (secondLine) 0.dp else teamGap + underLine
        }
    }
    Column(
        modifier = Modifier.width(width).testTag("ranking_podium_$place"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(spare))
        val showFlag = page.showCountry && !row.isMasked
        if (page.showPhoto) {
            // A trophy in the colour of the medal over the photo, apart from it (Ernesto, 2026-11-30).
            Icon(
                Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = medal,
                modifier = Modifier.size(photoSize * 0.42f).testTag("ranking_podium_trophy_$place"),
            )
            Spacer(Modifier.height(trophyGap))
            Box(Modifier.size(photoSize)) {
                Box(
                    modifier = Modifier.fillMaxSize().onGloballyPositioned { onAnchor(it.boundsInRoot()) }.border(ring, medal, CircleShape).padding(ring * 1.6f),
                    contentAlignment = Alignment.Center,
                ) {
                    if (row.isMasked) {
                        // A hidden place shows the empty photo, so the photo does not tell the name.
                        Box(
                            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("?", style = TextStyle(fontSize = (photoSize * 0.4f).asSp(), fontWeight = FontWeight.Bold), color = muted)
                        }
                    } else {
                        PlayerPhoto(row.photoUrl, row.name, size = photoSize - ring * 3.2f)
                    }
                }
                // The flag is a badge on the lower right of the photo, so the name below stays in the middle.
                if (showFlag) RankingFlagBadge(row.country, width = photoSize * 0.36f, modifier = Modifier.align(Alignment.BottomEnd))
            }
            Spacer(Modifier.height(photoGap))
        } else if (page.showCountry) {
            // Without photos the flag goes over the name, and a hidden place keeps its room.
            RankingFlagBadge(row.country, width = (nameSize.value * 1.6f).dp, modifier = Modifier.alpha(if (showFlag) 1f else 0f))
            Spacer(Modifier.height(photoGap))
        }
        Text(
            text = nameText,
            style = nameStyle.copy(textDecoration = if (row.isExcluded) TextDecoration.LineThrough else null),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(horizontal = namePadding)
                .then(if (page.showPhoto) Modifier else Modifier.onGloballyPositioned { onAnchor(it.boundsInRoot()) }),
        )
        if (team != null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(top = teamGap).height(underLine)) {
                Text(team, style = MaterialTheme.typography.bodyMedium.copy(fontSize = teamSize), color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        RankingPodiumValues(page, row, valueSize, labelSize, compact, Modifier.padding(top = valuesGap).alpha(if (row.isMasked) 0f else 1f))
        Spacer(Modifier.height(stepGap))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(blockHeight)
                .background(
                    brush = Brush.verticalGradient(listOf(lerp(medal, Color.White, 0.22f), medal, lerp(medal, Color.Black, 0.18f))),
                    shape = MaterialTheme.shapes.medium.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize),
                ),
            contentAlignment = Alignment.Center,
        ) {
            // The place with its ordinal, as 1º, 2º, 3º in Spanish (Ernesto, 2026-12-01): the number in the font of the
            // titles, the ending smaller and up, in the font of the text, which has every letter.
            val number = place.toString()
            val numberSize = (blockHeight * 0.5f).asSp()
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = number,
                    style = TextStyle(fontFamily = GangOfThreeFontFamily(), fontSize = numberSize),
                    color = MtsTheme.colors.onMedal,
                )
                Text(
                    text = placeLabel.removePrefix(number),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = numberSize * 0.42f, lineHeight = numberSize * 0.5f, fontWeight = FontWeight.ExtraBold).inTextFont(),
                    color = MtsTheme.colors.onMedal,
                    // The 1 of this font leaves room at its right that the 2 and the 3 do not: the ending moves into it,
                    // so it sits as close to every number (Ernesto, 2026-12-01).
                    modifier = Modifier
                        .offset(x = with(density) { (numberSize * if (place == 1) -0.16f else 0f).toDp() })
                        .padding(top = with(density) { (numberSize * 0.12f).toDp() }),
                )
            }
        }
    }
}

/**
 * Its one child in the middle of the first [span] of the height, but never out of the box: a tall podium beside a short
 * list goes down as far as it needs.
 */
@Composable
private fun CenteredOver(span: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeable = measurables.first().measure(loose)
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val y = ((span.roundToPx() - placeable.height) / 2).coerceIn(0, (height - placeable.height).coerceAtLeast(0))
        layout(width, height) { placeable.place((width - placeable.width) / 2, y) }
    }
}

/**
 * The [title] in the middle of [bandHeight] and the [extras] right under it: the extras never move the title, which
 * stays in line with the logos beside it whether they show or not.
 */
@Composable
private fun TitleOverExtras(bandHeight: Dp, modifier: Modifier = Modifier, title: @Composable () -> Unit, extras: @Composable () -> Unit) {
    Layout(contents = listOf(title, extras), modifier = modifier) { (titleMeasurables, extrasMeasurables), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val titlePlaceable = titleMeasurables.first().measure(loose)
        val extrasPlaceable = extrasMeasurables.firstOrNull()?.measure(loose)
        val extrasHeight = extrasPlaceable?.height ?: 0
        // Room for the extras under the title, and as much over it, so the title stays in the middle.
        val height = maxOf(bandHeight.roundToPx(), titlePlaceable.height + extrasHeight * 2)
        val width = maxOf(titlePlaceable.width, extrasPlaceable?.width ?: 0)
        val titleTop = (height - titlePlaceable.height) / 2
        layout(width, height) {
            titlePlaceable.place((width - titlePlaceable.width) / 2, titleTop)
            extrasPlaceable?.place((width - extrasPlaceable.width) / 2, titleTop + titlePlaceable.height)
        }
    }
}

/** The width of the line of the countdown under the title of a wide screen. */
internal val RANKING_COUNTDOWN_LINE_WIDTH = 160.dp

/** Alone on a wide screen, the share of the height its sizes come from: the numbers on the steps need the rest. */
private const val ALONE_STEPS_SHARE = 0.85f

/** How much bigger the photos and the text of a podium on a screen of its own are. */
private const val PODIUM_ALONE_SCALE = 1.4f

/** The flag of a place on the podium as a badge on its photo. */
@Composable
private fun RankingFlagBadge(country: String, width: Dp, modifier: Modifier = Modifier) {
    // Only the flag, with round corners: no ring around it (Ernesto, 2026-11-30).
    Box(modifier) { CountryFlag(country, width = width, modifier = Modifier.clip(MaterialTheme.shapes.extraSmall)) }
}

/** The numbers of a place on the podium, at most two: the hand points or chicken hands, the table points, the score. */
@Composable
private fun RankingPodiumValues(page: RankingPage, row: RankingRow, valueSize: TextUnit, labelSize: TextUnit, compact: Boolean, modifier: Modifier = Modifier) {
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
private val MIN_ROW_HEIGHT = 40.dp
private val MAX_ROW_HEIGHT = 76.dp

/**
 * The projected ranking sizes its text to the screen, not to the font size of the device: a bigger font of the system
 * would push the rows out of their parts.
 */
@Composable
internal fun RankingFixedFontScale(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f), content = content)
}
