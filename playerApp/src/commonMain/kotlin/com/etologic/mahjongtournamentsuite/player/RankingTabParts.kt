package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.BestHandIcon
import com.etologic.mahjongtournamentsuite.presentation.components.BestHandScoreIcon
import com.etologic.mahjongtournamentsuite.presentation.components.BestTableScoreIcon
import com.etologic.mahjongtournamentsuite.presentation.components.ChickenIcon
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsChoiceTabs
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.OwnFill
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhoto
import com.etologic.mahjongtournamentsuite.presentation.components.PodiumStep
import com.etologic.mahjongtournamentsuite.presentation.components.PositionTrophy
import com.etologic.mahjongtournamentsuite.presentation.components.SelectMenu
import com.etologic.mahjongtournamentsuite.presentation.components.SelectOption
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.positionColor
import com.etologic.mahjongtournamentsuite.presentation.components.rememberSelectMenuState
import com.etologic.mahjongtournamentsuite.presentation.navigation.opensInNewTab
import com.etologic.mahjongtournamentsuite.presentation.navigation.screenRouteFor
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedIconButton as IconButton

/**
 * The first three players on a podium (Ernesto, 2026-12-14): the second, the first and the third, each with the trophy,
 * the photo, the flag and the name over a step of the color of the medal with the points and the score under them, like the podium of
 * a finished table. A tap on a place opens the player.
 */
@Composable
internal fun RankingPodium(top: List<RankingRow>, onPlayerClick: (Int) -> Unit) {
    MtsCard(Modifier.fillMaxWidth().entrance().testTag(RANKING_PODIUM_TAG)) {
        Row(
            Modifier.fillMaxWidth().padding(MtsTheme.spacing.md),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
        ) {
            // Second on the left, first in the middle and third on the right, as on a podium.
            listOf(2, 1, 3).forEach { place ->
                val weight = Modifier.weight(if (place == 1) 1.15f else 1f)
                val row = top.getOrNull(place - 1)
                if (row == null) Spacer(weight) else RankingPodiumPlace(row, place, onPlayerClick, weight)
            }
        }
    }
}

/** A player on the podium of the ranking and the step under them. A tie keeps the trophy and the color of its place. */
@Composable
private fun RankingPodiumPlace(row: RankingRow, place: Int, onPlayerClick: (Int) -> Unit, modifier: Modifier) {
    val first = place == 1
    val medal = if (row.position == 1) MtsTheme.colors.firstPlaceHighlight else positionColor(row.position.coerceIn(1, 3))
    val photo = (if (first) 72.dp else 56.dp) * (1f + (LocalDensity.current.fontScale.coerceAtLeast(1f) - 1f) / 2f)
    val playerId = row.playerId
    Column(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .then(if (playerId != null) Modifier.opensInNewTab(onPlayerClick.screenRouteFor(playerId)).clickable { onPlayerClick(playerId) } else Modifier)
            .testTag("$RANKING_PODIUM_TAG-$place"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The own place is filled with the green of the own tile, with white text (Ernesto, 23-dic-2026).
        OwnFill(row.mine, Modifier.fillMaxWidth().padding(horizontal = MtsTheme.spacing.xs, vertical = MtsTheme.spacing.sm)) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs),
            ) {
                PositionTrophy(row.position.coerceIn(1, 3), size = if (first) 36.dp else 28.dp)
                // The photo in a ring of the color of the medal, with the flag as a badge on its lower right.
                Box(Modifier.size(photo)) {
                    Box(Modifier.fillMaxSize().border(3.dp, medal, CircleShape).padding(5.dp), contentAlignment = Alignment.Center) {
                        PlayerPhoto(row.photoUrl, row.title, size = photo - 10.dp)
                    }
                    row.country?.let { country ->
                        Box(Modifier.align(Alignment.BottomEnd)) {
                            CountryFlag(country, width = 20.dp.withTextScale(), modifier = Modifier.clip(MaterialTheme.shapes.extraSmall))
                        }
                    }
                }
                // A long name takes two lines on the narrow places of a phone, and never breaks inside a word.
                NameText(
                    row.title,
                    style = (if (first) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium).inTextFont()
                        .copy(textDecoration = if (row.excluded) TextDecoration.LineThrough else null),
                    textAlign = TextAlign.Center,
                )
                row.team?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (row.mine) LocalContentColor.current else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                row.subtitle?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = if (row.mine) LocalContentColor.current else MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center) }
            }
        }
        PodiumStep(place, positionColor(row.position.coerceIn(1, 3)), Modifier.padding(top = MtsTheme.spacing.xs)) {
            // The points are as big as the place is high, never cut nor made smaller.
            Text(
                row.chip,
                Modifier.padding(horizontal = MtsTheme.spacing.xxs),
                style = when (place) {
                    // A little bigger than on a table, with the score under them (Ernesto, 2026-12-14).
                    1 -> MaterialTheme.typography.headlineLarge
                    2 -> MaterialTheme.typography.headlineSmall
                    else -> MaterialTheme.typography.titleLarge
                    // With big letters the three grow together, the first as a title (Ernesto, 2026-12-15).
                }.inTextFont().emphasized().holdingTitle(alongWith = MaterialTheme.typography.headlineLarge),
                textAlign = TextAlign.Center,
            )
            // The score under the points, smaller, on the step too (Ernesto, 2026-12-14).
            row.score?.let {
                Text(
                    it,
                    Modifier.padding(horizontal = MtsTheme.spacing.xxs),
                    style = MaterialTheme.typography.bodyLarge.inTextFont().emphasized(),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** From this text scale (200 %) on, the score of a ranking line goes under its points. */
internal const val RANKING_STACKED_TEXT_SCALE = 2f

/** The search box of the ranking. */
const val RANKING_SEARCH_TAG = "ranking-search"

/** The test tag of the arrow that shows the previous ranking. */
const val RANKING_PREVIOUS_TAG = "ranking-previous"

/** The test tag of the arrow that shows the next ranking. */
const val RANKING_NEXT_TAG = "ranking-next"

/** The test tag of the name of the ranking, which opens the list of the rankings. */
const val RANKING_KIND_CHOICE_TAG = "ranking-kind-choice"

/** The test tag of the tab of [kind] in the tabs of the rankings of a big screen. */
internal fun rankingKindTabTag(kind: RankingKind): String = "ranking-kind-tab-${kind.name.lowercase()}"

/** The test tag of the notice of the ranking before the first hand, above the players. */
const val RANKING_BEFORE_START_TAG = "ranking-before-start"

/**
 * The choice of the ranking. On a phone, the arrows of [RankingKindStepper]; on a bigger screen every ranking is a tab,
 * in a row of tabs under the others, so any of them is one tap away (Ernesto, 18-dic-2026: «quiero ahorrar 1 click»).
 */
@Composable
internal fun RankingKindChoice(kinds: List<RankingKind>, selected: RankingKind, onSelect: (RankingKind) -> Unit) {
    if (MtsTheme.windowWidth.isCompact) {
        RankingKindStepper(kinds, selected, onSelect, Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp))
    } else {
        RankingKindTabs(kinds, selected, onSelect)
    }
}

/**
 * Every ranking as a tab with its icon and its short name, in the color of the top bar like the tabs of the rounds above
 * it. The short names keep every tab in sight on the column of a desktop; the tabs scroll sideways when they do not fit.
 */
@Composable
private fun RankingKindTabs(kinds: List<RankingKind>, selected: RankingKind, onSelect: (RankingKind) -> Unit) {
    MtsChoiceTabs(
        items = kinds,
        selected = selected,
        onSelect = onSelect,
        label = { stringResource(it.short) },
        tag = ::rankingKindTabTag,
        leading = { RankingKindIcon(it, Modifier.size(18.dp.withTextScale()), tint = LocalContentColor.current) },
    )
}

/**
 * The choice of the ranking: its name, big, between two arrows, with one dot for each ranking under the name. Only one
 * ranking shows at a time, so it reads as one choice, and it takes one line (Ernesto, 9-dic-2026: no chips). The
 * arrows go round: after the last ranking comes the first one. A swipe on the list does the same. A tap on the name
 * opens the list of all the rankings, each with its icon (Ernesto, 12-dic-2026).
 */
@Composable
internal fun RankingKindStepper(kinds: List<RankingKind>, selected: RankingKind, onSelect: (RankingKind) -> Unit, modifier: Modifier = Modifier) {
    val index = kinds.indexOf(selected).coerceAtLeast(0)
    val previous = kinds[(index - 1 + kinds.size) % kinds.size]
    val next = kinds[(index + 1) % kinds.size]
    val colors = MaterialTheme.colorScheme
    val menu = rememberSelectMenuState()
    val options = kinds.map { kind ->
        SelectOption(kind, stringResource(kind.title), leadingIcon = { RankingKindIcon(kind, Modifier.size(20.dp.withTextScale())) })
    }
    MtsCard(modifier.fillMaxWidth(), style = MtsCardStyle.Flat) {
        Row(Modifier.fillMaxWidth().padding(MtsTheme.spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onSelect(previous) }, modifier = Modifier.testTag(RANKING_PREVIOUS_TAG)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(previous.title), tint = MtsTheme.colors.link)
            }
            Box(Modifier.weight(1f)) {
                Column(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(role = Role.DropdownList, onClick = menu::open)
                        .testTag(RANKING_KIND_CHOICE_TAG).semantics(mergeDescendants = true) {}.padding(vertical = MtsTheme.spacing.xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
                ) {
                    RankingKindTitle(selected)
                    // One dot for each ranking, the shown one in green: how many there are and where this one is.
                    Row(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                        kinds.forEach { kind ->
                            Box(
                                Modifier.size(7.dp.withTextScale()).clip(CircleShape)
                                    .background(if (kind == selected) MtsTheme.colors.link else colors.outlineVariant),
                            )
                        }
                    }
                }
                SelectMenu(menu, options, selected, onSelect)
            }
            IconButton(onClick = { onSelect(next) }, modifier = Modifier.testTag(RANKING_NEXT_TAG)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(next.title), tint = MtsTheme.colors.link)
            }
        }
    }
}

/**
 * The name of the shown ranking, centered on the card, with its icon just before its longest line and centered in height
 * (Ernesto, 10-dic-2026): the icon never moves the name off the center, and it stays next to it also when the name
 * takes two lines with big letters. A down arrow just after the longest line says that a tap opens the list of the
 * rankings (Ernesto, 12-dic-2026), the same arrow as the other menu choices.
 */
@Composable
private fun RankingKindTitle(kind: RankingKind) {
    val title = stringResource(kind.title)
    val layout = remember { arrayOfNulls<TextLayoutResult>(1) }
    val gap = MtsTheme.spacing.sm
    Layout(
        content = {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium.emphasized(),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                onTextLayout = { layout[0] = it },
            )
            RankingKindIcon(kind, Modifier.size(20.dp.withTextScale()).clearAndSetSemantics {})
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, Modifier.size(24.dp.withTextScale()), tint = MtsTheme.colors.link)
        },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val iconPlaceable = measurables[1].measure(Constraints())
        val arrowPlaceable = measurables[2].measure(Constraints())
        val side = maxOf(iconPlaceable.width, arrowPlaceable.width) + gap.roundToPx()
        val width = constraints.maxWidth
        // The same room on both sides, so the name stays in the middle of the card.
        val text = measurables[0].measure(Constraints(maxWidth = (width - 2 * side).coerceAtLeast(0)))
        val result = layout[0]
        val longest = if (result == null) {
            text.width.toFloat()
        } else {
            (0 until result.lineCount).maxOf { result.getLineRight(it) - result.getLineLeft(it) }
        }
        val height = maxOf(text.height, iconPlaceable.height, arrowPlaceable.height)
        layout(width, height) {
            val textX = (width - text.width) / 2
            text.place(textX, (height - text.height) / 2)
            val lineStart = textX + ((text.width - longest) / 2).toInt()
            val lineEnd = lineStart + longest.toInt()
            iconPlaceable.place(lineStart - gap.roundToPx() - iconPlaceable.width, (height - iconPlaceable.height) / 2)
            arrowPlaceable.place(lineEnd + gap.roundToPx() / 2, (height - arrowPlaceable.height) / 2)
        }
    }
}

/** The icon of a ranking, in color (Ernesto, 10-dic-2026): the colored chicken, the gold of the first place and the wooden table (12-dic). */
@Composable
private fun RankingKindIcon(kind: RankingKind, modifier: Modifier, tint: Color = MtsTheme.colors.link) {
    when (kind) {
        // [tint] is for the icons of one color: the others keep their own colors.
        RankingKind.PLAYERS -> Icon(Icons.Default.People, contentDescription = null, modifier, tint = tint)
        RankingKind.TEAMS -> Icon(Icons.Default.Groups, contentDescription = null, modifier, tint = tint)
        RankingKind.CHICKEN -> ChickenIcon(modifier = modifier)
        RankingKind.BEST -> BestHandIcon(place = 1, modifier = modifier, contentDescription = null)
        RankingKind.TABLE_SCORE -> BestTableScoreIcon(modifier = modifier, contentDescription = null, wood = true)
        RankingKind.HAND_SCORE -> BestHandScoreIcon(place = 1, modifier = modifier, contentDescription = null)
    }
}

/** How far a finger goes sideways on the ranking list to change the ranking. */
private val SwipeDistance = 64.dp

/** A sideways swipe on the list calls [onSwipe]: to the left the next ranking (1), to the right the previous one (-1). */
internal fun Modifier.rankingSwipe(onSwipe: ((Int) -> Unit)?): Modifier = if (onSwipe == null) {
    this
} else {
    pointerInput(onSwipe) {
        var dragged = 0f
        detectHorizontalDragGestures(
            onDragStart = { dragged = 0f },
            onDragEnd = {
                val limit = SwipeDistance.toPx()
                when {
                    dragged <= -limit -> onSwipe(1)
                    dragged >= limit -> onSwipe(-1)
                }
            },
        ) { _, amount -> dragged += amount }
    }
}
