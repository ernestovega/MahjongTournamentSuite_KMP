package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.etologic.mahjongtournamentsuite.presentation.navigation.OpenScreen
import com.etologic.mahjongtournamentsuite.presentation.navigation.opensInNewTabFor
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale

/**
 * The kinds of card of the suite. Every card of both apps is an [MtsCard] of one of these, so a change to the look of the
 * cards (a theme, a decoration) is made here once (Ernesto, 2026-12-05).
 */
enum class MtsCardStyle {
    /** A card on the screen background, with its shadow: a section, a tournament, a player of a list. White in light mode. */
    Raised,

    /** The same card without the shadow, for a card inside a dialog, a sheet or another card. */
    Flat,

    /** A lighter box inside a card or a dialog, to group a few lines: the settings of a panel, a summary. No shadow. */
    Inset,

    /** A box with a thin border and no shadow, on the color of the dialog or the card around it: a list inside a dialog. */
    Outlined,

    /** The rows of a reference list on the screen background (combinations, penalties): the color of the page, no shadow. */
    Plain,

    /**
     * A small grey box inside a card, for one figure or one record: a figure with its label, a change of the activity, an
     * error report. It is see-through, so it looks the same on a white card and on a grey page.
     */
    Tile,
}

/**
 * The color of the card around, [Color.Unspecified] on the page. A tile inside another card (a raised card or a
 * statistics card) keeps its color and its edge, and gets a thin grey border ([MtsCardDefaults.tileBorder]): with the
 * same color as the card around it, its face merged with it and only the bottom of its tile showed, in light and dark
 * mode (Ernesto, 2026-12-14, Clock and What the players can do in Round control). [MtsCard] and the statistics card set
 * it for their content, so every nested card of both apps follows it.
 */
val LocalMtsCardColor = staticCompositionLocalOf { Color.Unspecified }

/** Marks [content] as drawn inside a card of [color], for a card that is not an [MtsCard]. See [LocalMtsCardColor]. */
@Composable
fun InsideMtsCard(color: Color, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalMtsCardColor provides color, content = content)
}

/** The values of the cards, in one place. */
object MtsCardDefaults {
    /** The shape of every card: the medium corners. A focus ring or a clip around a card uses it too. */
    val shape: Shape
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.shapes.medium

    /**
     * The space under a [MtsCardStyle.Raised] card for the edge of the mahjong tile ([tileEdge]): the body and the green
     * back show under the face of the card, and a little gap is left before the next one.
     */
    val TileEdgeHeight: Dp = 18.dp

    /** How far the body of the tile and the green back show under the face of the card. */
    internal val TileBodyDepth: Dp = 10.dp
    internal val TileBackDepth: Dp = 15.dp

    /** The same for a small tile ([tileEdge] with `small`), such as a player on a table. */
    val SmallTileEdgeHeight: Dp = 12.dp
    internal val SmallTileBodyDepth: Dp = 5.dp
    internal val SmallTileBackDepth: Dp = 10.dp

    /** How thick the green border of a marked card is: thick enough to find it at a glance (Ernesto, 15-dic-2026). */
    val OwnBorderWidth: Dp = 3.dp

    /**
     * A thick green border, [OwnBorderWidth] of the primary green, for a card marked for another reason than being the
     * user's (the player on the projected ranking). The user's own card is never framed: it is filled with
     * [ownContainerColor] and [ownContentColor] (Ernesto, 23-dic-2026).
     */
    @Composable
    @ReadOnlyComposable
    fun ownBorder(): BorderStroke = BorderStroke(OwnBorderWidth, MaterialTheme.colorScheme.primary)

    /**
     * The face of the user's own tile (the seat, the player, the team, the place on a podium): the green of a selected
     * item, with [ownContentColor] text and icons, everywhere in the app (Ernesto, 23-dic-2026).
     */
    @Composable
    @ReadOnlyComposable
    fun ownContainerColor(): Color = MtsTheme.colors.selection

    /** The white of the text and the icons on [ownContainerColor]. */
    @Composable
    @ReadOnlyComposable
    fun ownContentColor(): Color = MaterialTheme.colorScheme.onPrimary

    /** A thin border of [color], for a card that carries the color of its state (a registration, a sign-in notice). */
    fun accentBorder(color: Color): BorderStroke = BorderStroke(1.dp, color)

    /** The border of a [MtsCardStyle.Outlined] card. */
    @Composable
    @ReadOnlyComposable
    fun outlinedBorder(): BorderStroke = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

    @Composable
    @ReadOnlyComposable
    fun containerColor(style: MtsCardStyle): Color = when (style) {
        MtsCardStyle.Raised, MtsCardStyle.Flat -> MaterialTheme.colorScheme.surfaceContainerHigh
        MtsCardStyle.Inset -> MaterialTheme.colorScheme.surfaceContainerLow
        MtsCardStyle.Outlined -> MaterialTheme.colorScheme.surfaceContainerLowest
        MtsCardStyle.Plain -> MaterialTheme.colorScheme.surface
        MtsCardStyle.Tile -> subCardColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    }

    /**
     * The face of a statistics card: [com.etologic.mahjongtournamentsuite.presentation.theme.MtsColors.statCard] in the
     * dark theme, darker than the page so the edge of its tile shows (Ernesto, 2026-12-15); in light the white of every
     * tile card, never grey (Ernesto, 2026-12-15).
     */
    @Composable
    @ReadOnlyComposable
    fun statCardColor(): Color = MtsTheme.colors.statCard.takeOrElse { containerColor(MtsCardStyle.Raised) }

    /**
     * A box inside a card (a figure with its label, a [MtsCardStyle.Tile]): [light] in light mode, and in dark mode a
     * see-through black, darker than the card around it like the card is darker than the page (Ernesto, 2026-12-15).
     */
    @Composable
    @ReadOnlyComposable
    fun subCardColor(light: Color): Color = if (isDark()) Color.Black.copy(alpha = SubCardDarkAlpha) else light

    private const val SubCardDarkAlpha = 0.2f

    @Composable
    @ReadOnlyComposable
    private fun isDark(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    /**
     * The border of a tile ([MtsCardStyle.Raised] or a statistics card): none on the page, and the thin border of
     * [outlinedBorder] inside another card, so its face shows against the card around it ([LocalMtsCardColor]).
     */
    @Composable
    @ReadOnlyComposable
    fun tileBorder(): BorderStroke? = if (LocalMtsCardColor.current.isSpecified) outlinedBorder() else null
}

/**
 * A box filled as the user's own tile when [mine] ([MtsCardDefaults.ownContainerColor], white text and icons), for a
 * place that is not a card of its own, such as a place on a podium. Otherwise a plain box.
 */
@Composable
fun OwnFill(mine: Boolean, modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.medium, content: @Composable () -> Unit) {
    if (mine) {
        Box(modifier.background(MtsCardDefaults.ownContainerColor(), shape), propagateMinConstraints = true) {
            CompositionLocalProvider(LocalContentColor provides MtsCardDefaults.ownContentColor()) { content() }
        }
    } else {
        Box(modifier, propagateMinConstraints = true) { content() }
    }
}

@Composable
@ReadOnlyComposable
private fun isDarkSurface(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

/** How much darker than its card the body of a colored tile is. */
private const val TileColoredBodyShade = 0.18f

/**
 * The edge of a mahjong tile under a card, without a shadow (Ernesto, 2026-12-06): the body of the tile (ivory in light
 * mode, almost black in dark mode, see [com.etologic.mahjongtournamentsuite.presentation.theme.MtsColors.tileBody])
 * and the green back. It takes [MtsCardDefaults.TileEdgeHeight] under the card, so the next item does not cover it.
 * A card with a color of its own ([colored], such as the medals and the own line of the ranking) has a body of that
 * color, a bit darker, so the tile keeps its volume (Ernesto, 2026-12-11). The own tile, in the green of a selected
 * item, has a back of the face of a normal tile instead of green (Ernesto, 2026-12-16).
 * A [small] tile, such as a player on a table, has a thinner edge; [back] changes the green of the back where the
 * default one would not show, such as on the felt of a table. [shape] is the one of the card: a pill, such as the
 * hand tag of a table, stands on an edge of its own shape (Ernesto, 2026-12-23).
 */
@Composable
fun Modifier.tileEdge(
    cardColor: Color,
    colored: Boolean = false,
    back: Color = MtsTheme.colors.tileBack,
    small: Boolean = false,
    shape: Shape = MtsCardDefaults.shape,
): Modifier {
    val body = if (colored) lerp(cardColor, Color.Black, TileColoredBodyShade) else MtsTheme.colors.tileBody.takeOrElse { cardColor }
    // The own tile, filled with the green of a selected item, swaps its face and its back: the back has the face of a
    // normal tile, so it stands out (Ernesto, 2026-12-16). In light mode it takes the shaded ivory of the body of a normal
    // tile instead of its white face (Ernesto, 2026-12-23). A [back] given by the caller always wins.
    val defaultBack = MtsTheme.colors.tileBack
    val backColor = if (colored && cardColor == MtsCardDefaults.ownContainerColor() && back == defaultBack) {
        if (isDarkSurface()) MtsCardDefaults.containerColor(MtsCardStyle.Raised) else MtsTheme.colors.tileBody
    } else {
        back
    }
    val edge = if (small) MtsCardDefaults.SmallTileEdgeHeight else MtsCardDefaults.TileEdgeHeight
    val backDepth = if (small) MtsCardDefaults.SmallTileBackDepth else MtsCardDefaults.TileBackDepth
    val bodyDepth = if (small) MtsCardDefaults.SmallTileBodyDepth else MtsCardDefaults.TileBodyDepth
    return this
        .layout { measurable, constraints ->
            val extra = edge.roundToPx()
            val placeable = measurable.measure(constraints.offset(vertical = -extra))
            layout(placeable.width, placeable.height + extra) { placeable.place(0, 0) }
        }
        .drawBehind {
            // The size here is the one of the card: the body and the back are drawn lower, in the room the layout added.
            val face = Size(size.width, size.height)
            val outline = shape.createOutline(face, layoutDirection, this)
            translate(top = backDepth.toPx()) { drawOutline(outline, backColor) }
            translate(top = bodyDepth.toPx()) { drawOutline(outline, body) }
        }
}

/**
 * The card of the suite. Use it instead of the Material `Card`, `OutlinedCard`, `ElevatedCard` or a `Surface` with a
 * shape: `CardConventionTest` fails otherwise.
 *
 * - [style]: what kind of card it is ([MtsCardStyle]).
 * - [border]: only [MtsCardDefaults.ownBorder] or [MtsCardDefaults.accentBorder] (an [MtsCardStyle.Outlined] card has its
 *   own border).
 * - [containerColor]: only for a card that shows a state with a color of the theme (the medals of the ranking, the own
 *   registration, a hand that has just changed). Leave it out otherwise.
 * - [onClick]: the whole card opens something; an [OpenScreen] also opens its screen in a new tab of the browser. While [enabled] is false it keeps its look and takes no clicks.
 */
@Composable
fun MtsCard(
    modifier: Modifier = Modifier,
    style: MtsCardStyle = MtsCardStyle.Raised,
    border: BorderStroke? = null,
    containerColor: Color = MtsCardDefaults.containerColor(style),
    contentColor: Color = contentColorFor(containerColor),
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MtsCardDefaults.shape
    val colors = CardDefaults.cardColors(
        containerColor = containerColor,
        contentColor = contentColor,
        // A card that is busy only stops taking clicks. It keeps its look.
        disabledContainerColor = containerColor,
        disabledContentColor = contentColor,
    )
    // No card has a shadow: a raised card stands on the edge of a mahjong tile instead (Ernesto, 2026-12-06).
    val elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    val cardModifier = if (style == MtsCardStyle.Raised) {
        modifier.tileEdge(containerColor, colored = containerColor != MtsCardDefaults.containerColor(style))
    } else {
        modifier
    }
    val stroke = border ?: when (style) {
        MtsCardStyle.Outlined -> MtsCardDefaults.outlinedBorder()
        MtsCardStyle.Raised -> MtsCardDefaults.tileBorder()
        else -> null
    }
    // A tile inside this card gets a border (LocalMtsCardColor). A plain row is on the page itself.
    val inner: @Composable ColumnScope.() -> Unit = if (style == MtsCardStyle.Plain) {
        content
    } else {
        { CompositionLocalProvider(LocalMtsCardColor provides containerColor) { content() } }
    }
    if (onClick != null) {
        // A card that opens a screen also opens it in a new tab of the browser (wheel or Ctrl+click). Its hover lights up
        // exactly its face (faceClickable), so the tile does not seem to grow by a pixel (Ernesto, 2026-12-16).
        val clickModifier = (if (enabled) cardModifier.opensInNewTabFor(onClick) else cardModifier)
            .faceClickable(shape, contentColor, enabled, interactionSource, onClick)
        Card(modifier = clickModifier, shape = shape, colors = colors, elevation = elevation, border = stroke, content = inner)
    } else {
        Card(modifier = cardModifier, shape = shape, colors = colors, elevation = elevation, border = stroke, content = inner)
    }
}

/** The meaning of an [MtsNotice], which gives its colors. */
enum class MtsNoticeTone {
    /** Neutral information: blue. */
    Info,

    /** A hint or an explanation, on the grey of the containers. */
    Neutral,

    /** Something to watch: amber. */
    Warning,

    /** Something wrong or blocked: red. */
    Error,
}

/** The fill and the text color of each [MtsNoticeTone]. */
@Composable
@ReadOnlyComposable
fun mtsNoticeColors(tone: MtsNoticeTone): Pair<Color, Color> = when (tone) {
    MtsNoticeTone.Info -> MtsTheme.colors.info to MtsTheme.colors.onInfo
    MtsNoticeTone.Neutral -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    MtsNoticeTone.Warning -> MtsTheme.colors.warningContainer to MtsTheme.colors.onWarningContainer
    MtsNoticeTone.Error -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
}

/**
 * A notice in a colored box: an icon, a text and, optionally, a button at the end ([action]). Every notice, banner or
 * warning box of both apps is one, so they all have the same padding, icon and text.
 */
@Composable
fun MtsNotice(
    text: String,
    tone: MtsNoticeTone,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    action: @Composable (RowScope.() -> Unit)? = null,
) {
    MtsNotice(tone = tone, modifier = modifier, icon = icon, action = action) {
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/** An [MtsNotice] with its own [content] instead of a plain text, for a text with styles or more than one line. */
@Composable
fun MtsNotice(
    tone: MtsNoticeTone,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    action: @Composable (RowScope.() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val (container, onContainer) = mtsNoticeColors(tone)
    Surface(
        color = container,
        contentColor = onContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    ) {
        // With big letters the action goes under the text, at its end: beside it, "REVEAL RESULTS" broke in three
        // lines and squeezed the text (UX review 13-dic-2026).
        val actionBelow = action != null && bigLetters()
        Column(
            Modifier.padding(horizontal = MtsTheme.spacing.md, vertical = MtsTheme.spacing.sm),
            horizontalAlignment = Alignment.End,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
            ) {
                if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(MtsNoticeIconSize.withTextScale()))
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, content = content)
                if (!actionBelow) action?.invoke(this)
            }
            if (actionBelow) Row(verticalAlignment = Alignment.CenterVertically) { action(this) }
        }
    }
}

private val MtsNoticeIconSize = 20.dp
