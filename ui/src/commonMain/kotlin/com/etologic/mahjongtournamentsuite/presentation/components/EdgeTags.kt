package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont

/**
 * The height of an [EdgeTag]: one line of its text and a little air. It follows the user's font, so a tag never cuts
 * its number or its flag at 200 %.
 */
@Composable
@ReadOnlyComposable
fun edgeTagHeight(): Dp = with(LocalDensity.current) { MaterialTheme.typography.labelLarge.lineHeight.toDp() } + MtsTheme.spacing.xs

/**
 * A card with small tags pinned on its top edge, half above and half on the card, like the label of a folder: the
 * number of the player, the wind and the flag go there and the content keeps the whole width for the name (Ernesto,
 * 2026-12-06: "the flag and the wind can go on the edges of the card, so they don't take space from the name").
 *
 * [card] gets the inset at its top that the tags cover: it puts its first line below it.
 */
@Composable
fun EdgeTagged(
    modifier: Modifier = Modifier,
    startTags: (@Composable RowScope.() -> Unit)? = null,
    endTags: (@Composable RowScope.() -> Unit)? = null,
    card: @Composable (topInset: Dp) -> Unit,
) {
    val half = edgeTagHeight() / 2
    Box(modifier) {
        Box(Modifier.padding(top = half)) { card(half) }
        Row(
            Modifier.matchParentSize().padding(horizontal = MtsTheme.spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) { startTags?.invoke(this) }
            Row(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) { endTags?.invoke(this) }
        }
    }
}

/**
 * One tag on the edge of an [EdgeTagged] card: a pill with a number, a wind or a flag. [highlighted] fills it with the
 * primary color, for a chosen card or the own player. [muted] gives it the quiet look of a [MtsCardStyle.Tile] card in a
 * dialog (no border, the grey face of the tile, soft text that is not bold), for a card that is already set and takes no
 * press, such as a seat already picked in the seats dialog (Ernesto, 2026-12-15).
 */
@Composable
fun EdgeTag(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    muted: Boolean = false,
    gap: Dp = MtsTheme.spacing.xs,
    content: @Composable RowScope.(ink: Color) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val fill = when {
        highlighted -> colors.primary
        // The tile is see-through: on the color of a dialog it gives this face, which the tag needs solid, as it sits
        // half on the card and half on the dialog.
        muted -> MtsCardDefaults.containerColor(MtsCardStyle.Tile).compositeOver(AlertDialogDefaults.containerColor)
        else -> colors.surfaceContainerHighest
    }
    val ink = when {
        highlighted -> colors.onPrimary
        muted -> colors.onSurfaceVariant
        else -> colors.onSurface
    }
    val edge = when {
        highlighted -> colors.primary
        muted -> null
        else -> colors.outlineVariant
    }
    val text = MaterialTheme.typography.labelLarge.inTextFont()
    Row(
        modifier
            .height(edgeTagHeight())
            .clip(CircleShape)
            .background(fill)
            .then(if (edge != null) Modifier.border(1.dp, edge, CircleShape) else Modifier)
            .padding(horizontal = MtsTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        CompositionLocalProvider(LocalContentColor provides ink) {
            ProvideTextStyle(if (muted) text else text.emphasized()) { content(ink) }
        }
    }
}

/**
 * The number of a player in the tournament and its flag on one [EdgeTag], as "#011 🇪🇸", with a bit more air between
 * them (Ernesto, 2026-12-09). The flag goes only with a country.
 */
@Composable
fun NumberAndFlagEdgeTag(number: Int?, country: String?, highlighted: Boolean = false, muted: Boolean = false) {
    if (number == null && country == null) return
    EdgeTag(highlighted = highlighted, muted = muted, gap = MtsTheme.spacing.sm) {
        number?.let { Text(playerNumber(it), maxLines = 1, softWrap = false) }
        country?.let { CountryFlag(code = it, width = 18.dp) }
    }
}

/** The wind of a player now on an [EdgeTag], as big as the text around it. */
@Composable
fun WindEdgeTag(wind: SeatWind, highlighted: Boolean = false) {
    EdgeTag(highlighted = highlighted) { ink -> WindIcon(wind, size = 16.dp, tint = ink) }
}
