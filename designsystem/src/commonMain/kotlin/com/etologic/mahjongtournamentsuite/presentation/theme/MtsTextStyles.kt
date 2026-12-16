package com.etologic.mahjongtournamentsuite.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

/**
 * The one weight of a text that stands out in the suite: bold. A name, a total, a small title or a label that must be
 * seen first uses [emphasized], never its own `fontWeight`, so every text that stands out looks the same and a change of
 * weight is made here once (Ernesto, 2026-12-05). `TextStyleConventionTest` (ui) fails on a `fontWeight =` outside the
 * design system.
 */
val MtsEmphasizedWeight: FontWeight = FontWeight.Bold

/** This style in the [MtsEmphasizedWeight], for a text that stands out: `MaterialTheme.typography.titleSmall.emphasized()`. */
fun TextStyle.emphasized(): TextStyle = copy(fontWeight = MtsEmphasizedWeight)

/** This style emphasized only when [emphasized] is true, for a line that stands out only in one state (the own row, the winner). */
fun TextStyle.emphasizedIf(emphasized: Boolean): TextStyle = if (emphasized) emphasized() else this

/** Code, ids and stack traces: the small body text in a font of equal widths. */
val MtsTypography.code: TextStyle
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)

/**
 * The smallest text of the suite: the word above the number of a chip (the round of a table strip, "TABLE"). Only in
 * chips of a fixed size; any other small text is `labelSmall`.
 */
val MtsTypography.chipCaption: TextStyle
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp)

/** The number of a chip of a fixed size (a table of a round): the large body text, with tight lines. */
val MtsTypography.chipNumber: TextStyle
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.typography.bodyLarge.copy(lineHeight = 18.sp)

/**
 * The word on a corner ribbon (the mark of the own tournaments): spaced capitals in the heaviest weight. It grows with the
 * system text only up to 1.2 times, see `MtsCornerRibbon`.
 */
val MtsTypography.ribbon: TextStyle
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.sp, fontWeight = FontWeight.Black)

/**
 * The headline of a big card (the status and the name of a tournament): 20 sp on a trimmed 24 dp line, so a status
 * text is as tall as a tag beside it. Like every title, it grows with the letters only a little ([holdingTitle]).
 */
val MtsTypography.cardHeadline: TextStyle
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.typography.titleMedium.copy(
        fontSize = 20.sp,
        lineHeight = 24.sp,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
    ).holdingTitle()

/** The name of the suite, a brand: the title font in every language (Gang of Three), the display size on tight lines. */
val MtsTypography.brandTitle: TextStyle
    @Composable
    get() = MaterialTheme.typography.displaySmall.copy(fontFamily = TitleFontFamily("en"), lineHeight = 40.sp)
