package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.LARGE_TEXT_SCALE
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerFlag
import com.etologic.mahjongtournamentsuite.presentation.components.SeatWind
import com.etologic.mahjongtournamentsuite.presentation.components.WindWithName
import com.etologic.mahjongtournamentsuite.presentation.components.playerNumber
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont

/** The least height of a choice: a big target for a finger (UX review for older players, 5-dic-2026). */
val ChoiceMinHeight = 56.dp

/**
 * A player to choose in a dialog of the table (who won, who discarded, who is penalized, who sits where). One common
 * button for all of them (Ernesto, 5-dic-2026: "unify every component you can"):
 * - the number of the player, big, at the start,
 * - the whole name in up to two lines, a word never cut, so two players of the same first name can be told apart,
 * - under it, small, the wind of the player now (with its name) and the flag.
 * The whole button is one target of at least [ChoiceMinHeight].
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
    val number: @Composable (Color) -> Unit = { ink ->
        Text(
            playerNumber(slot),
            style = MaterialTheme.typography.titleMedium.inTextFont().emphasized(),
            color = if (selected) ink else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val windAndFlag: @Composable (Color) -> Unit = { ink ->
        wind?.let { WindWithName(it, color = ink.copy(alpha = 0.8f)) }
        PlayerFlag(country, width = 22.dp)
    }
    ChoiceSurface(selected, modifier, onClick) { ink ->
        if (LocalDensity.current.fontScale >= LARGE_TEXT_SCALE) {
            // With a big text the number, the wind and the flag go on a line above, so the name has the whole width
            // and its words never break.
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                    number(ink)
                    windAndFlag(ink)
                }
                NameText(name, style = MaterialTheme.typography.titleMedium.inTextFont(), color = ink)
            }
        } else {
            number(ink)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                NameText(name, style = MaterialTheme.typography.titleMedium.inTextFont(), color = ink)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                    windAndFlag(ink)
                }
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
            Modifier.padding(horizontal = MtsTheme.spacing.lg, vertical = MtsTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
        ) { content(ink) }
    }
}
