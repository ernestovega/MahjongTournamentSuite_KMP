package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.EdgeTagged
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.NumberAndFlagEdgeTag
import com.etologic.mahjongtournamentsuite.presentation.components.SeatWind
import com.etologic.mahjongtournamentsuite.presentation.components.WindEdgeTag
import com.etologic.mahjongtournamentsuite.presentation.components.WindIcon
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont

/** The least height of a choice: a big target for a finger (UX review for older players, 5-dic-2026). */
val ChoiceMinHeight = 56.dp

/**
 * A player to choose in a dialog of the table (who won, who discarded, who is penalized, who sits where). One common
 * button for all of them (Ernesto, 5-dic-2026: "unify every component you can"):
 * - the whole name with the whole width of the card, in up to two lines with an ellipsis at the end of the second, so
 *   two players of the same first name can be told apart,
 * - the wind of the player now (left), the number and the flag (right) as tags pinned on the top edge of the card
 *   ([EdgeTagged]), so they take no space from the name (Ernesto, 2026-12-06).
 * The whole card is one target of at least [ChoiceMinHeight].
 */
@Composable
internal fun PlayerChoiceButton(
    slot: Int,
    name: String,
    country: String?,
    selected: Boolean,
    modifier: Modifier = Modifier,
    wind: SeatWind? = null,
    onClick: () -> Unit,
) {
    EdgeTagged(
        modifier = Modifier.fillMaxWidth(),
        // The number with the flag on the left and the wind on the right (Ernesto, 2026-12-09); the tags keep their own
        // color when the card is chosen, only the card turns green (Ernesto, 2026-12-06).
        startTags = { NumberAndFlagEdgeTag(slot, country) },
        endTags = wind?.let { { WindEdgeTag(it) } },
    ) { topInset ->
        // The modifier (and so the test tag) goes on the card that is pressed, not on the frame with the tags.
        ChoiceSurface(selected, modifier, onClick, topInset = topInset) { ink ->
            NameText(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium.inTextFont(), color = ink)
        }
    }
}

/** The test tag of the seat cards of the seats dialog, `seat-card-<index of the wind>`. */
const val SEAT_CARD_TAG = "seat-card"

/**
 * A seat already set in the seats dialog, below the players to choose: the same card as [PlayerChoiceButton], with the
 * number and the flag on its top edge, but it is no button: no border, a soft grey face, a muted tag, the wind in green
 * before the name and a smaller name, so it is clear at a glance which players are still to choose (Ernesto, 2026-12-15).
 */
@Composable
internal fun SeatedPlayerCard(
    wind: SeatWind,
    slot: Int,
    name: String,
    country: String?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    EdgeTagged(
        modifier = modifier.fillMaxWidth().testTag("$SEAT_CARD_TAG-${wind.ordinal}"),
        startTags = { NumberAndFlagEdgeTag(slot, country, muted = true) },
    ) { topInset ->
        MtsCard(modifier = Modifier.fillMaxWidth(), style = MtsCardStyle.Tile) {
            Row(
                Modifier.padding(
                    start = MtsTheme.spacing.lg,
                    end = MtsTheme.spacing.lg,
                    top = MtsTheme.spacing.sm + topInset,
                    bottom = MtsTheme.spacing.sm,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
            ) {
                // The wind scales with the font (WindIcon), so it keeps its place next to a big name.
                WindIcon(wind, size = 24.dp, tint = colors.primary)
                NameText(
                    name,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge.inTextFont(),
                    color = colors.onSurfaceVariant,
                    emphasized = false,
                )
            }
        }
    }
}

/**
 * A choice of a dialog of the table that is not a player, such as a self-draw: an icon and a word, with the size and the
 * look of [PlayerChoiceButton].
 */
@Composable
internal fun ChoiceButton(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    ChoiceSurface(selected, modifier, onClick) {
        icon()
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium.inTextFont().emphasized(), color = color)
    }
}

/** The frame of a choice: a card with a thin edge, green and thicker when it is [selected]. */
@Composable
private fun ChoiceSurface(
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    /** The part of the top of the card under the tags of an [EdgeTagged] card: the content starts below it. */
    topInset: Dp = 0.dp,
    content: @Composable androidx.compose.foundation.layout.RowScope.(ink: Color) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    MtsCard(
        modifier = modifier.fillMaxWidth().heightIn(min = ChoiceMinHeight),
        style = MtsCardStyle.Outlined,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant),
        containerColor = if (selected) colors.primaryContainer else colors.surface,
        onClick = onClick,
    ) {
        val ink = if (selected) colors.onPrimaryContainer else colors.onSurface
        Row(
            Modifier.padding(
                start = MtsTheme.spacing.lg,
                end = MtsTheme.spacing.lg,
                top = MtsTheme.spacing.md + topInset,
                bottom = MtsTheme.spacing.md,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
        ) { content(ink) }
    }
}
