package com.etologic.mahjongtournamentsuite.presentation.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The design tokens of the suite. Material 3 stays the base for color, typography and shapes. These tokens add
 * what Material does not have: a spacing scale, adaptive layout values, the colors of the domain (gain, medals,
 * levels...) and a few text roles. Read them through [MtsTheme], like MaterialTheme:
 *
 *     Modifier.padding(MtsTheme.layout.cardPadding)
 *     Text(score, style = MtsTheme.typography.score, color = MtsTheme.colors.gain)
 *
 * Phase 0 of the design system: the values are the ones the screens use today, so adopting a token changes no pixel.
 * Proposal and migration plan: docs/design-system.md.
 */

/** The spacing scale. Use it for padding and for the gaps between items. Sizes of things (icons, widths) are not spacing. */
@Immutable
object MtsSpacing {
    val none: Dp = 0.dp
    val xxs: Dp = 2.dp
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
    val xxxl: Dp = 48.dp
}

/**
 * The width classes of the window. Compact ends at 600 dp, like in Material. Medium ends at 900 dp (840 in Material),
 * the width under which the adaptive top bar already uses the three-dots menu.
 */
enum class MtsWindowWidth {
    /** Under 600 dp: phones in portrait. */
    Compact,

    /** From 600 dp to 899 dp: phones in landscape, small tablets, narrow browser windows. */
    Medium,

    /** From 900 dp: desktop, tablets in landscape, wide browser windows. */
    Expanded,
    ;

    val isCompact: Boolean get() = this == Compact

    companion object {
        const val MEDIUM_MIN_DP = 600
        const val EXPANDED_MIN_DP = 900

        fun fromWidth(width: Dp): MtsWindowWidth = when {
            width.value < MEDIUM_MIN_DP -> Compact
            width.value < EXPANDED_MIN_DP -> Medium
            else -> Expanded
        }
    }
}

/** The layout values that change with the width of the window. */
@Immutable
data class MtsLayout(
    /** The space between the content and the left and right edges of the screen. */
    val screenGutter: Dp,
    /** The padding inside a card. */
    val cardPadding: Dp,
    /** The space between the cards of a list. */
    val listGap: Dp,
    /** The space between the sections of a screen. */
    val sectionGap: Dp,
) {
    companion object {
        fun forWidth(width: MtsWindowWidth): MtsLayout = when (width) {
            MtsWindowWidth.Compact -> MtsLayout(screenGutter = 12.dp, cardPadding = 12.dp, listGap = 8.dp, sectionGap = 12.dp)
            MtsWindowWidth.Medium, MtsWindowWidth.Expanded ->
                MtsLayout(screenGutter = 24.dp, cardPadding = 16.dp, listGap = 8.dp, sectionGap = 16.dp)
        }
    }
}

/** The maximum widths of the content. They replace the many `widthIn(max = ...)` values of the screens. */
@Immutable
object MtsContentWidth {
    /** Forms and dialogs. */
    val form: Dp = 520.dp

    /** Text and detail screens. */
    val reading: Dp = 720.dp

    /** The default of [com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn]. */
    val screen: Dp = 900.dp

    /** Wide tables. */
    val wide: Dp = 1200.dp
}

/** The background, border and content colors of a level medal. */
@Immutable
data class MtsLevelColors(val fill: Color, val rim: Color, val content: Color)

/**
 * The colors of the ways a hand ends, in the rings, the legends and the lines of the stats. Solid colors, dark enough
 * for white text on every sector of a ring (Ernesto, 2026-12-11: all the numbers of a chart white, none black), and the
 * same in both themes. In each family the way by discard is the lightest and the way by self-draw darker. Ernesto chose
 * on 2026-12-12 the greens of the tournament ring: discard the brand green, self-draw the dark green that the old
 * dark theme had (227252), drawn the green grey 6F8078.
 */
@Immutable
data class MtsOutcomeColors(
    val won: Color,
    val wonByDiscard: Color,
    val wonBySelfDraw: Color,
    val lost: Color,
    val lostByDealIn: Color,
    val lostToSelfDraw: Color,
    /** The hands that the player neither won nor lost: a third player won them, or they were drawn. */
    val neutral: Color,
    val neutralOtherWin: Color,
    val neutralDrawn: Color,
) {
    /** All the colors, for the tests and the catalog. */
    val all: List<Color> get() = listOf(won, wonByDiscard, wonBySelfDraw, lost, lostByDealIn, lostToSelfDraw, neutral, neutralOtherWin, neutralDrawn)
}

/** The colors of the domain, which the Material color scheme has no role for. */
@Immutable
data class MtsColors(
    /**
     * The green of the brand as text or a thin icon (text buttons, links, small marks): darker in light mode and lighter
     * in dark mode, so it reads at 4.5:1 on the cards. Fills (filled buttons, bars, tabs) keep the brand green, primary.
     */
    val link: Color,
    /** A positive score or the winner of a hand, as text: the green of [link], 4.5:1 on the cards (Ernesto, 2026-11-25). */
    val gain: Color,
    /** A table whose scores add up. */
    val scoreOk: Color,
    /** A table whose scores do not add up yet. */
    val scoreWarning: Color,
    /** A value that an import changes. */
    val changed: Color,
    /** Something the user should check. */
    val warning: Color,
    /** The background of a notice that warns, like the hidden results of Round control (Ernesto, 2026-11-27), and its text. */
    val warningContainer: Color,
    val onWarningContainer: Color,
    /** Neutral information, like an upcoming tournament. */
    val info: Color,
    val onInfo: Color,
    /** The hands won by self-pick, and the draws. A discard uses the error color. */
    val selfPick: Color,
    val draw: Color,
    val medalGold: Color,
    val medalSilver: Color,
    val medalBronze: Color,
    /** Text and icons on the medal colors. */
    val onMedal: Color,
    /** The background of the first place in a ranking. */
    val firstPlaceHighlight: Color,
    /** The fill of the header: the top bar and the tabs under it. The same green in both apps. */
    val header: Color,
    /** Text and icons on the header (top bar, tabs). */
    val onHeader: Color,
    val onHeaderMuted: Color,
    /**
     * The fill of the selected item of a list, such as my row in a table, and of the filled buttons, with white text on
     * it: the button green in the light theme, the darker green of the top bar in the dark one (Ernesto, 2026-12-04/05).
     */
    val selection: Color,
    /**
     * The name of the suite over the logo of the sign-in screen: the darkest grey of the palette.
     * In the dark theme it is white, like the logo, because the grey would not show on the dark background.
     */
    val brandTitle: Color,
    /**
     * The body of the mahjong tile under a raised card: ivory in the light theme. In the dark theme almost black:
     * darker than the card and the page, so the edge of the tile reads at rest (Ernesto, 2026-12-13: with the color of
     * the card the edge only showed on hover; 2026-12-14: darker, not the lighter grey). [Color.Unspecified] takes the
     * color of the card.
     */
    val tileBody: Color,
    /** The green back of the mahjong tile under a raised card. */
    val tileBack: Color,
    /**
     * The face of a statistics card. In the dark theme darker than the page, so the edge of its tile shows (Ernesto,
     * 2026-12-15, a little lighter than a raised card). [Color.Unspecified] keeps the grey of the light theme.
     */
    val statCard: Color = Color.Unspecified,
    /**
     * The felt of a mahjong table: the table items of the Player are a table seen from above (Ernesto, 2026-12-12). A
     * darker green than the app in the light theme; in the dark one a lighter green, so the dark tiles stand out on it.
     */
    val tableFelt: Color,
    /** The wooden rim and the legs of a table ([tableFelt]). */
    val tableWood: Color,
    /** The back of the small tiles on the felt: a lighter green than [tableFelt], so the edge of each tile shows on it. */
    val tableTileBack: Color,
    /**
     * The corner ribbon of a tournament where the user is registered. In the dark theme a darker blue than [info], so the
     * white text reads on it (Ernesto, 2026-12-08).
     */
    val ribbonRegistered: Color,
    /**
     * The corner ribbon of a tournament that the user played. [Color.Unspecified] in the light theme: the ribbon takes the
     * secondary color. In the dark theme the green of the top bar, for the same contrast as [ribbonRegistered].
     */
    val ribbonPlayed: Color,
    /** The player levels, from the lowest to the highest. `ui` maps a `PlayerLevel` to them with `level()`. */
    val levels: List<MtsLevelColors>,
    /** The ways a hand ends, in the charts of the stats. */
    val outcomes: MtsOutcomeColors = HandOutcomeColors,
    /**
     * The players of a team in the charts of its stats, such as the stacked bars of By round: four hues of the palette
     * (the brand green, the blue of [info], the gold of the medals and the purple of the expert level), so each player
     * reads apart from the others at a glance (Ernesto, 2026-12-15: four shades of green were too alike). No red: it
     * would read as a loss. The blue is the same in both themes (Ernesto, 2026-12-15: a lighter blue did not work beside
     * the green); in the dark theme the purple is lighter, so it stands out on the dark card.
     */
    val teamMembers: List<Color> = TeamMemberColorsLight,
) {

    /** The color of a position at a table: the medals, and the error red for the fourth. */
    fun position(position: Int, error: Color): Color = when (position) {
        1 -> medalGold
        2 -> medalSilver
        3 -> medalBronze
        else -> error
    }
}

/**
 * Colors that stay the same in the light and the dark theme, because they go on top of a color that does not change
 * with the theme either.
 */
object MtsFixedColors {
    /** Text on a light fill: almost black. Text on a dark fill is white. */
    val inkOnLight: Color = Color(0xFF1B1B1B)

    /** The black center of the master level medal, a black hole: a black with a touch of blue. */
    val blackHole: Color = Color(0xFF0B0B12)

    /** The yellow and the shade of the palm-up hand emoji (Twemoji) of a win by discard, in its own colors (2026-12-09). */
    val palmUpHandYellow: Color = Color(0xFFFFDC5D)
    val palmUpHandShade: Color = Color(0xFFEF9645)

    /** The wood of the table under the blast of the self-draw icon (icon_self_draw.xml), also the table of the best table scores ranking (Ernesto, 2026-12-12). */
    val iconTableWood: Color = Color(0xFF795548)
}

// The palette of the domain colors, unified by Ernesto on 2026-11-13: the greens are the primary green of the theme,
// the greys are the silver of the medals, and the text on all of them is white.
private val MedalGold = Color(0xFFFFAC33)
private val MedalSilver = Color(0xFF8A99A8)
private val Warning = Color(0xFFB26A00)
internal val ExpertPurple = Color(0xFF8E5CD9)
internal val ExpertPurpleDark = Color(0xFF6538AD)

// Beginner, intermediate, advanced, expert and master.
private val LevelColorsByLevel = listOf(
    MtsLevelColors(MedalSilver, Color(0xFF5F6E7D), Color.White),
    MtsLevelColors(MahjongGreen, MahjongGreenDark, Color.White),
    MtsLevelColors(Color(0xFFF2692E), Color(0xFFB53B10), Color.White),
    MtsLevelColors(ExpertPurple, ExpertPurpleDark, Color.White),
    MtsLevelColors(Color(0xFF15181E), Color.Black, Color.White),
)

private val TeamMemberColorsLight = listOf(MahjongGreen, Color(0xFF1565C0), Color(0xFFE59400), ExpertPurple)
private val TeamMemberColorsDark = listOf(MahjongGreen, Color(0xFF1565C0), MedalGold, Color(0xFFA884E8))

private val HandOutcomeColors = MtsOutcomeColors(
    won = MahjongGreenDarker,
    wonByDiscard = MahjongGreen,
    wonBySelfDraw = Color(0xFF227252),
    lost = Color(0xFFA62B2B),
    lostByDealIn = Color(0xFFFA6868),
    lostToSelfDraw = Color(0xFFD23F3F),
    neutral = Color(0xFF4F5B56),
    neutralOtherWin = Color(0xFF8C9993),
    neutralDrawn = Color(0xFF6F8078),
)

internal val LightMtsColors = MtsColors(
    link = MahjongGreenDarker,
    gain = MahjongGreenDarker,
    scoreOk = MahjongGreen,
    scoreWarning = Warning,
    changed = MahjongGreenDark,
    warning = Warning,
    // Amber in both themes: dark text reads at more than 7:1 on it.
    warningContainer = Color(0xFFFFB300),
    onWarningContainer = Color(0xFF1F1400),
    info = Color(0xFF1565C0),
    onInfo = Color.White,
    selfPick = MahjongGreen,
    draw = MedalSilver,
    medalGold = MedalGold,
    medalSilver = MedalSilver,
    medalBronze = Warning,
    onMedal = Color.White,
    firstPlaceHighlight = MedalGold,
    header = MahjongGreenDark,
    onHeader = Color.White,
    onHeaderMuted = Color.White.copy(alpha = 0.85f),
    selection = MahjongGreen,
    brandTitle = AppDarkGraySurface,
    tileBody = Color(0xFFF1EBDA),
    tileBack = MahjongGreenDark,
    tableFelt = Color(0xFF0A4A30),
    tableWood = Color(0xFF8A5A33),
    tableTileBack = MahjongGreen,
    ribbonRegistered = Color(0xFF1565C0),
    ribbonPlayed = Color.Unspecified,
    levels = LevelColorsByLevel,
)

/** The same palette; only the colors that follow a container of the dark scheme change. */
internal val DarkMtsColors = LightMtsColors.copy(
    link = MahjongGreenLight,
    gain = MahjongGreenLight,
    changed = MahjongGreenDarker,
    header = MahjongGreenDarker,
    selection = MahjongGreenDarker,
    info = Color(0xFF4D9BFF),
    brandTitle = Color.White,
    tileBody = Color(0xFF141416),
    tileBack = MahjongGreenDark,
    statCard = Color(0xFF323134),
    tableFelt = Color(0xFF0E3F2A),
    tableWood = Color(0xFF4A3220),
    tableTileBack = MahjongGreenDark,
    ribbonRegistered = Color(0xFF1558B0),
    ribbonPlayed = MahjongGreenDarker,
    teamMembers = TeamMemberColorsDark,
)

/** Text roles on top of the Material type scale. */
@Immutable
data class MtsTypography(
    /** Scores in tables and lists: bold, with digits of the same width so the columns line up. */
    val score: TextStyle,
    /** Big scores and clocks. */
    val scoreLarge: TextStyle,
    /** A body text that must stand out. */
    val emphasis: TextStyle,
) {
    companion object {
        fun from(material: Typography): MtsTypography = MtsTypography(
            score = material.bodyMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum", textAlign = TextAlign.End),
            scoreLarge = material.headlineMedium.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
            emphasis = material.bodyMedium.emphasized(),
        )
    }
}

/** The shapes on top of `MaterialTheme.shapes`. */
@Immutable
object MtsShapes {
    /** Chips, badges and pill buttons. */
    val pill: Shape = RoundedCornerShape(percent = 50)

    /** Outlined tags, like the status of a tournament: almost square corners. */
    val tag: Shape = RoundedCornerShape(2.dp)
}

/** The Material shapes, written out so that the scale is visible here. They are the Material defaults. */
internal val MtsMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

internal val LocalMtsColors = staticCompositionLocalOf { LightMtsColors }
internal val LocalMtsTypography = staticCompositionLocalOf<MtsTypography?> { null }

/** True inside the admin app: `MtsTheme(adminApp = true)` sets it. The top bar shows the ADMIN label with it. */
val LocalMtsAdminApp = staticCompositionLocalOf { false }

/** The width class of the window. [MtsTheme] sets it from the size of the window. */
val LocalMtsWindowWidth = staticCompositionLocalOf { MtsWindowWidth.Expanded }

/** The tokens of the suite. See the top of this file. */
object MtsTheme {
    val spacing: MtsSpacing get() = MtsSpacing

    val contentWidth: MtsContentWidth get() = MtsContentWidth

    val shapes: MtsShapes get() = MtsShapes

    val colors: MtsColors
        @Composable @ReadOnlyComposable
        get() = LocalMtsColors.current

    val typography: MtsTypography
        @Composable @ReadOnlyComposable
        get() = LocalMtsTypography.current
            ?: MtsTypography.from(androidx.compose.material3.MaterialTheme.typography)

    val windowWidth: MtsWindowWidth
        @Composable @ReadOnlyComposable
        get() = LocalMtsWindowWidth.current

    val layout: MtsLayout
        @Composable @ReadOnlyComposable
        get() = MtsLayout.forWidth(LocalMtsWindowWidth.current)
}
