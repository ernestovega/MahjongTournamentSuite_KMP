package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerFlag
import com.etologic.mahjongtournamentsuite.presentation.components.ScrollableColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.SelectMenu
import com.etologic.mahjongtournamentsuite.presentation.components.SelectOption
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.rememberSelectMenuState
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.ranking_after_round
import mahjongtournamentsuite.playerapp.generated.resources.ranking_close
import mahjongtournamentsuite.playerapp.generated.resources.ranking_now
import mahjongtournamentsuite.playerapp.generated.resources.ranking_share_title
import mahjongtournamentsuite.playerapp.generated.resources.round_n
import mahjongtournamentsuite.playerapp.generated.resources.summary_share
import mahjongtournamentsuite.playerapp.generated.resources.summary_share_error
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton

/** The test tags of the ranking by round and of its sharing. */
internal const val RANKING_ROUND_BUTTON_TAG = "ranking-round"
internal const val RANKING_SHARE_BUTTON_TAG = "ranking-share"
internal const val RANKING_SHARE_DIALOG_TAG = "ranking-share-dialog"
internal const val RANKING_SHARE_IMAGE_TAG = "ranking-share-image"

/**
 * The button that chooses which ranking the tab shows: the one of now, or the one at the end of a past round, like it
 * was then. [rounds] are the rounds with a ranking, the first one first. Null is now.
 */
@Composable
internal fun RankingRoundButton(rounds: List<Int>, selected: Int?, onSelect: (Int?) -> Unit, modifier: Modifier = Modifier) {
    val menu = rememberSelectMenuState()
    // The newest round goes first, right under "Now": it is the one people look back to most.
    val options = listOf(SelectOption<Int>(NOW, stringResource(Res.string.ranking_now))) +
        rounds.reversed().map { SelectOption(it, stringResource(Res.string.ranking_after_round, it)) }
    Box(modifier) {
        OutlinedButton(
            onClick = menu::open,
            // As high as the search box and the share button beside it, and growing with the letters (Ernesto, 10-dic-2026).
            modifier = Modifier.heightIn(min = RankingControlHeight).testTag(RANKING_ROUND_BUTTON_TAG),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 12.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
        ) {
            ButtonText(
                if (selected == null) stringResource(Res.string.ranking_now) else stringResource(Res.string.round_n, selected),
                maxLines = 1,
            )
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, Modifier.size(24.dp.withTextScale()))
        }
        SelectMenu(menu, options, selected ?: NOW, { onSelect(it.takeIf { round -> round != NOW }) })
    }
}

/** The key of "Now" in the menu of the rounds. A round is never 0. */
private const val NOW = 0

/** The Share button of the ranking. On a phone only its icon, else with its text. */
@Composable
internal fun RankingShareButton(showLabel: Boolean, onClick: () -> Unit) {
    val title = stringResource(Res.string.summary_share)
    // The icon grows with the letters, as the magnifier of the search does, and the button is as high as the others of
    // its row (Ernesto, 10-dic-2026).
    TextButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = RankingControlHeight).testTag(RANKING_SHARE_BUTTON_TAG),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Icon(Icons.Default.Share, contentDescription = if (showLabel) null else title, Modifier.size(20.dp.withTextScale()))
        if (showLabel) {
            Spacer(Modifier.width(MtsTheme.spacing.sm))
            ButtonText(title, maxLines = 1)
        }
    }
}

/** One line of a shared ranking: the place, the player or team, and its numbers. */
@Immutable
internal data class SharedRankingLine(
    val position: Int,
    val name: String,
    /** The flag of a player. Null for a team. */
    val country: String?,
    /** The main number, as the list shows it: the table points, the chicken hands or the points of the best hand. */
    val main: String,
    /** The second number, the score, when the ranking has one. */
    val second: String?,
    val mine: Boolean,
    val excluded: Boolean = false,
)

/**
 * A preview of the ranking as the image that is shared, with a Share button. The image has all the lines, also the
 * ones that the dialog shows only when scrolled. [subtitle] says which ranking it is, like "After round 3".
 */
@Composable
internal fun RankingShareDialog(
    tournament: String,
    subtitle: String,
    lines: List<SharedRankingLine>,
    pastRound: Boolean,
    onDismiss: () -> Unit,
) {
    val layer = rememberGraphicsLayer()
    var error by remember { mutableStateOf(false) }
    if (error) AppErrorDialog(UiText.of(Res.string.summary_share_error), onDismiss = { error = false })
    val title = stringResource(Res.string.summary_share)
    val share = rememberShareLayer(
        layer = layer,
        fileName = summaryFileName(tournament, subtitle),
        title = title,
        event = TelemetryEvent.RANKING_SHARED,
        onError = { error = true },
        params = mapOf(TelemetryParam.SCOPE to if (pastRound) "round" else "now"),
    )
    val scroll = rememberScrollState()
    val background = MaterialTheme.colorScheme.background
    TrackedDialog("RankingShare") {
        AlertDialog(
            // A custom width: the dialog is a preview of the image, which needs room for the names and the numbers.
            // A phone keeps 16 dp on each side.
            modifier = Modifier.appFocusGroup().padding(16.dp).widthIn(max = 520.dp).fillMaxWidth().testTag(RANKING_SHARE_DIALOG_TAG),
            properties = DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = onDismiss,
            title = { MtsDialogTitle(stringResource(Res.string.ranking_share_title)) },
            text = {
                ScrollableColumnWithScrollbar(scroll, Modifier.fillMaxWidth().heightIn(max = 520.dp), inDialog = true) {
                    // What this box draws becomes the image: the card with a margin of the background of the app.
                    Box(
                        Modifier
                            .testTag(RANKING_SHARE_IMAGE_TAG)
                            .drawWithContent {
                                layer.record { this@drawWithContent.drawContent() }
                                drawLayer(layer)
                            }
                            .background(background)
                            .padding(8.dp),
                    ) {
                        // The image has one design whatever the size of text of the phone that makes it: with big letters
                        // the names had no room left beside the numbers (UX review 12-dic-2026). It is shared to be seen
                        // on other phones, where it can be zoomed.
                        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1f)) {
                            SharedRankingCard(tournament, subtitle, lines)
                        }
                    }
                    MtsDialogScrollButtons {
                        FocusedButton(onClick = share) {
                            Icon(Icons.Default.Share, contentDescription = null, Modifier.size(18.dp.withTextScale()))
                            Spacer(Modifier.width(MtsTheme.spacing.sm))
                            ButtonText(title)
                        }
                        FocusedTextButton(onClick = onDismiss) { ButtonText(stringResource(Res.string.ranking_close)) }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

/** The ranking as a card of its own: the tournament and which ranking it is on top, then one line for each place. */
@Composable
private fun SharedRankingCard(tournament: String, subtitle: String, lines: List<SharedRankingLine>) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = colors.surface, shadowElevation = 2.dp) {
        Column {
            Column(
                Modifier.fillMaxWidth().background(colors.primary).padding(horizontal = MtsTheme.spacing.lg, vertical = MtsTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
            ) {
                Text(tournament, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.titleSmall, color = colors.onPrimary.copy(alpha = 0.85f), maxLines = 1)
            }
            lines.forEachIndexed { index, line ->
                val background = when {
                    // The own line, softly tinted so its numbers stay easy to read.
                    line.mine -> colors.secondaryContainer
                    index % 2 == 1 -> colors.surfaceContainerHigh
                    else -> colors.surface
                }
                Row(
                    // At least 32 dp: with big letters the line grows instead of cutting its names and numbers.
                    Modifier.fillMaxWidth().heightIn(min = 32.dp).background(background).padding(horizontal = MtsTheme.spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
                ) {
                    val number = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                    Text("${line.position}", Modifier.widthIn(min = 28.dp.withTextScale()), style = number, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                    if (line.country != null) PlayerFlag(line.country, width = 20.dp)
                    Text(
                        line.name,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (line.mine) FontWeight.Bold else null,
                        textDecoration = if (line.excluded) TextDecoration.LineThrough else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(line.main, Modifier.widthIn(min = 36.dp.withTextScale()), style = number, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, maxLines = 1)
                    line.second?.let {
                        Text(it, Modifier.widthIn(min = 52.dp.withTextScale()), style = number, color = if (it.startsWith("-")) colors.error else colors.onSurfaceVariant, textAlign = TextAlign.End, maxLines = 1)
                    }
                }
            }
            Text(
                "Mahjong Tournament Suite",
                Modifier.fillMaxWidth().padding(horizontal = MtsTheme.spacing.md, vertical = MtsTheme.spacing.sm),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
        }
    }
}

/** The height of the buttons beside the search of the ranking: the height of the search box. */
private val RankingControlHeight = 48.dp
