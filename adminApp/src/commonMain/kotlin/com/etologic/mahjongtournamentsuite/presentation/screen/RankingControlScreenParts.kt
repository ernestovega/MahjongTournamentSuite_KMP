package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryRankingControlAction
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.EmaLogo
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.InfoTip
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSwitchRow
import com.etologic.mahjongtournamentsuite.presentation.components.OrganizationLogo
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.co_organizer_logo_on_screen
import mahjongtournamentsuite.adminapp.generated.resources.ema_logo_on_screen
import mahjongtournamentsuite.adminapp.generated.resources.organizer_logo_on_screen
import mahjongtournamentsuite.adminapp.generated.resources.podium_place_1
import mahjongtournamentsuite.adminapp.generated.resources.podium_place_2
import mahjongtournamentsuite.adminapp.generated.resources.podium_place_3
import mahjongtournamentsuite.adminapp.generated.resources.podium_place_revealed
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_auto_rows
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_auto_rows_help
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_display
import mahjongtournamentsuite.adminapp.generated.resources.ranking_podium_full_screen
import mahjongtournamentsuite.adminapp.generated.resources.ranking_podium_none
import mahjongtournamentsuite.adminapp.generated.resources.ranking_podium_with_list
import mahjongtournamentsuite.adminapp.generated.resources.ranking_rows_per_screen
import mahjongtournamentsuite.adminapp.generated.resources.ranking_seconds_per_page
import mahjongtournamentsuite.adminapp.generated.resources.reveal_place
import mahjongtournamentsuite.adminapp.generated.resources.seconds_short
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSegmentedButton as SegmentedButton

/** How a list shows its podium (Ernesto, 2026-11-30): alone on its first screen, beside its rows, or not at all. */
@Composable
internal fun PodiumModeButtons(pageKey: String, selected: RankingPodiumMode, onSelect: (RankingPodiumMode) -> Unit) {
    val modes = RankingPodiumMode.entries
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        modes.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                modifier = Modifier.fillMaxHeight().testTag("ranking_control_podium_${pageKey}_${mode.name.lowercase()}"),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                icon = {},
                label = {
                    Text(
                        stringResource(
                            when (mode) {
                                RankingPodiumMode.FULL_SCREEN -> Res.string.ranking_podium_full_screen
                                RankingPodiumMode.WITH_LIST -> Res.string.ranking_podium_with_list
                                RankingPodiumMode.NONE -> Res.string.ranking_podium_none
                            },
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

/**
 * A place of the podium of a list: revealed (a check, that hides it again when pressed), the next to reveal (a button),
 * or later (off).
 */
@Composable
internal fun PodiumPlaceButton(
    place: Int,
    revealed: Boolean,
    next: Boolean,
    onReveal: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(
        when (place) {
            3 -> Res.string.podium_place_3
            2 -> Res.string.podium_place_2
            else -> Res.string.podium_place_1
        },
    )
    val padding = PaddingValues(horizontal = MtsTheme.spacing.md, vertical = MtsTheme.spacing.xs)
    when {
        revealed -> {
            val description = stringResource(Res.string.podium_place_revealed, label)
            // Pressed, it hides that place again, and the better ones revealed after it (Ernesto, 2026-11-29).
            Surface(
                onClick = onHide,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = MtsTheme.shapes.pill,
                modifier = modifier.height(40.dp).semantics(mergeDescendants = true) { contentDescription = description },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs),
                    modifier = Modifier.padding(padding),
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp.withTextScale()))
                    // In capitals, like the buttons beside it.
                    Text(label.uppercase(), style = MaterialTheme.typography.labelLarge.emphasized(), maxLines = 1)
                }
            }
        }
        next -> FocusedButton(onClick = onReveal, buttonModifier = modifier, contentPadding = padding) {
            ButtonText(stringResource(Res.string.reveal_place, label))
        }
        else -> FocusedOutlinedButton(onClick = {}, enabled = false, buttonModifier = modifier, contentPadding = padding) {
            ButtonText(label)
        }
    }
}

@Composable
internal fun DisplayCard(
    control: RankingDisplayControl,
    status: RankingDisplayStatus?,
    change: ((RankingDisplayControl) -> RankingDisplayControl) -> Unit,
    tournament: Tournament?,
) {
    val maxRows = minOf(MAX_ROWS_PER_SCROLL, maxOf(MIN_ROWS_PER_SCROLL, status?.maxRowsPerScroll ?: MAX_ROWS_PER_SCROLL))
    // With the automatic rows the slider shows the rows of the list on show, and waits (Ernesto, 2026-11-30).
    val rows = (if (control.autoRows) status?.rowsPerScroll ?: control.rowsPerScroll else control.rowsPerScroll).coerceIn(MIN_ROWS_PER_SCROLL, maxRows)
    SectionCard(title = stringResource(Res.string.ranking_control_display)) {
        ExplainedSwitch(
            text = stringResource(Res.string.ranking_control_auto_rows),
            explanation = stringResource(Res.string.ranking_control_auto_rows_help),
            checked = control.autoRows,
            onCheckedChange = { auto -> change { it.copy(autoRows = auto, rowsPerScroll = if (auto) it.rowsPerScroll else rows) } },
            modifier = Modifier.testTag("ranking_control_auto_rows"),
        )
        // Sliders with their value, not steppers (Ernesto, 2026-11-27).
        SliderSetting(
            label = stringResource(Res.string.ranking_rows_per_screen),
            value = rows,
            range = MIN_ROWS_PER_SCROLL..maxRows,
            valueText = { it.toString() },
            onValueChange = { value -> change { it.copy(rowsPerScroll = value) } },
            tag = "ranking_control_rows",
            enabled = !control.autoRows,
        )
        SliderSetting(
            label = stringResource(Res.string.ranking_seconds_per_page),
            value = control.intervalSeconds.coerceIn(MIN_INTERVAL_SECONDS, MAX_INTERVAL_SECONDS),
            range = MIN_INTERVAL_SECONDS..MAX_INTERVAL_SECONDS,
            valueText = { stringResource(Res.string.seconds_short, it) },
            onValueChange = { value -> change { it.copy(intervalSeconds = value) } },
            tag = "ranking_control_seconds",
        )
        RankingLogoSwitches(control, change, tournament)
        // The theme of the projected ranking, not of this screen.
        ProjectionThemeSelector(control.dark) { dark -> change { it.copy(dark = dark) } }
        // The language of the projected ranking, not of this screen (Ernesto, 2026-11-29).
        ProjectionLanguageSelector(Projection.RANKING, Modifier.fillMaxWidth())
    }
}

/**
 * A switch for each logo of the projected ranking, with a small copy of the logo: in the Ranking control, and on
 * Android and iOS in the settings of the ranking itself (Ernesto, 2026-12-01).
 */
@Composable
internal fun RankingLogoSwitches(
    control: RankingDisplayControl,
    change: ((RankingDisplayControl) -> RankingDisplayControl) -> Unit,
    tournament: Tournament?,
) = ProjectionLogoSwitches(
    tournament = tournament,
    showOrganizerLogo = control.showOrganizerLogo,
    onShowOrganizerLogo = { show -> change { it.copy(showOrganizerLogo = show) } },
    hiddenCoOrganizerLogos = control.hiddenCoOrganizerLogos,
    onShowCoOrganizerLogo = { id, show -> change { it.withCoOrganizerLogo(id, show) } },
    showEmaLogo = control.showEmaLogo,
    onShowEmaLogo = { show -> change { it.copy(showEmaLogo = show) } },
    testTagPrefix = "ranking_control",
)

/** The switches of the logos of a projection (ranking or Timer), each one with a small copy of its logo. */
@Composable
internal fun ProjectionLogoSwitches(
    tournament: Tournament?,
    showOrganizerLogo: Boolean,
    onShowOrganizerLogo: (Boolean) -> Unit,
    hiddenCoOrganizerLogos: Set<String>,
    onShowCoOrganizerLogo: (String, Boolean) -> Unit,
    showEmaLogo: Boolean,
    onShowEmaLogo: (Boolean) -> Unit,
    testTagPrefix: String,
) {
    // A small copy of each logo beside its switch, so it is clear which one shows (Ernesto, 2026-11-30).
    // Without a logo of the organizer there is nothing to show, so no switch either (Ernesto, 2026-11-30).
    tournament?.mainOrganizerLogo()?.let { logoUrl ->
        MtsSwitchRow(checked = showOrganizerLogo, onCheckedChange = onShowOrganizerLogo) {
            OrganizationLogo(
                name = tournament.mainOrganizerName(),
                logoUrl = logoUrl,
                primaryColor = tournament.primaryColor,
                size = LOGO_THUMBNAIL_SIZE,
                modifier = Modifier.testTag("${testTagPrefix}_organizer_logo_thumbnail"),
            )
            Text(stringResource(Res.string.organizer_logo_on_screen), style = LocalTextStyle.current.emphasized(), modifier = Modifier.weight(1f))
        }
    }
    // One switch for each co-organizer with a logo (Ernesto, 2026-11-30).
    tournament?.coOrganizersWithLogo()?.forEach { organizer ->
        MtsSwitchRow(
            checked = organizer.id !in hiddenCoOrganizerLogos,
            onCheckedChange = { show -> onShowCoOrganizerLogo(organizer.id, show) },
            modifier = Modifier.testTag("${testTagPrefix}_co_organizer_logo_${organizer.id}"),
        ) {
            OrganizationLogo(organizer, size = LOGO_THUMBNAIL_SIZE)
            Column(Modifier.weight(1f)) {
                Text(organizer.name, style = LocalTextStyle.current.emphasized(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(stringResource(Res.string.co_organizer_logo_on_screen), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    MtsSwitchRow(checked = showEmaLogo, onCheckedChange = onShowEmaLogo) {
        EmaLogo(size = LOGO_THUMBNAIL_SIZE)
        Text(stringResource(Res.string.ema_logo_on_screen), style = LocalTextStyle.current.emphasized(), modifier = Modifier.weight(1f))
    }
}

private const val MAX_INTERVAL_SECONDS = 60

/** The logos beside their switches. */
private val LOGO_THUMBNAIL_SIZE = 40.dp

/** A whole number setting: its name, and a slider with the value over its thumb and the minimum and the maximum at its ends. */
@Composable
private fun SliderSetting(
    label: String,
    value: Int,
    range: IntRange,
    valueText: @Composable (Int) -> String,
    onValueChange: (Int) -> Unit,
    tag: String,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val canMove = enabled && range.last > range.first
    val valueLabel = valueText(value)
    // The chosen value over the thumb, and the minimum and the maximum at the ends (Ernesto, 2026-11-27).
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyLarge.emphasized())
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = MtsTheme.spacing.xl + MtsTheme.spacing.xs)) {
            Text(valueText(range.first), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val trackRange = range.first.toFloat()..range.last.toFloat().coerceAtLeast(range.first + 1f)
            val state = remember(trackRange) { SliderState(value.toFloat(), trackRange = trackRange) }
            state.value = value.toFloat()
            Slider(
                state = state,
                onValueChange = { onValueChange(it.roundToInt().coerceIn(range)) },
                enabled = canMove,
                interactionSource = interactionSource,
                thumb = {
                    Box(contentAlignment = Alignment.Center) {
                        SliderDefaults.Thumb(interactionSource = interactionSource, enabled = canMove)
                        ValueIndicator(valueLabel)
                    }
                },
                modifier = Modifier.weight(1f).padding(horizontal = MtsTheme.spacing.sm).testTag(tag),
            )
            Text(valueText(range.last), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The value over the thumb of a slider. It takes no room, so the thumb keeps its size. */
@Composable
private fun ValueIndicator(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge.emphasized(),
        color = MaterialTheme.colorScheme.onPrimary,
        maxLines = 1,
        modifier = Modifier
            .layout { measurable, _ ->
                val placeable = measurable.measure(Constraints())
                layout(0, 0) { placeable.place(-placeable.width / 2, -placeable.height - 14.dp.roundToPx()) }
            }
            .background(MaterialTheme.colorScheme.primary, MtsTheme.shapes.pill)
            .padding(horizontal = MtsTheme.spacing.sm + MtsTheme.spacing.xxs, vertical = MtsTheme.spacing.xxs),
    )
}

/**
 * The words of `ranking_control` that a change of the control means, one for each control the organizer used. The
 * sliders, the logos and the theme send nothing.
 */
internal fun rankingControlActions(before: RankingDisplayControl, after: RankingDisplayControl, podiumSecret: Boolean): List<String> {
    val actions = mutableListOf<String>()
    val revealedSum = after.revealed.values.sum() - before.revealed.values.sum()
    val revealed = revealedSum != 0
    val roundChanged = after.round != before.round
    when {
        // Another round starts the reveal again: that is part of the change of round.
        roundChanged -> actions += TelemetryRankingControlAction.ROUND_CHANGED
        // A reveal, or a hide again, also stops the paging and goes to its list: that is part of it.
        revealedSum > 0 -> actions += TelemetryRankingControlAction.PLACE_REVEALED
        revealedSum < 0 && after.hiddenTopThree == before.hiddenTopThree -> actions += TelemetryRankingControlAction.PLACE_HIDDEN
        after.pageRequest != before.pageRequest -> actions += TelemetryRankingControlAction.LIST_SHOWN
    }
    if (!revealed && after.playing != before.playing) {
        actions += if (after.playing) TelemetryRankingControlAction.PLAYED else TelemetryRankingControlAction.PAUSED
    }
    // The top three of a list hidden or shown (Ernesto, 2026-11-30): one word for each list that changed.
    (after.hiddenTopThree.keys + before.hiddenTopThree.keys).forEach { key ->
        val hidden = after.hidesTopThree(key, podiumSecret)
        if (hidden != before.hidesTopThree(key, podiumSecret)) {
            actions += if (hidden) TelemetryRankingControlAction.TOP_THREE_HIDDEN else TelemetryRankingControlAction.TOP_THREE_SHOWN
        }
    }
    if (after.showHiddenResults != before.showHiddenResults) {
        actions += if (after.showHiddenResults) TelemetryRankingControlAction.HIDDEN_RESULTS_SHOWN else TelemetryRankingControlAction.HIDDEN_RESULTS_HIDDEN
    }
    // How a list shows its top three, and a step back or on by hand (Ernesto, 2026-11-30).
    if (after.podiumModes != before.podiumModes) actions += TelemetryRankingControlAction.PODIUM_MODE_CHANGED
    if (after.stepRequest != before.stepRequest) actions += TelemetryRankingControlAction.PAGE_STEPPED
    return actions
}

/** A switch with its name and what it does in the info icon after the name (Ernesto, 2026-11-30 and 14-dic-2026). */
@Composable
internal fun ExplainedSwitch(
    text: String,
    explanation: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    // The info icon goes beside the line of the switch, which is one control.
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        MtsSwitchRow(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier.weight(1f), enabled = enabled) {
            Text(text, Modifier.weight(1f), style = LocalTextStyle.current.emphasized())
        }
        InfoTip(explanation, Modifier.padding(start = 4.dp))
    }
}

/** How [dataStatus] joins its parts: "Results r123 · loaded 15:30:12". */
internal const val DATA_STATUS_SEPARATOR = " · "
