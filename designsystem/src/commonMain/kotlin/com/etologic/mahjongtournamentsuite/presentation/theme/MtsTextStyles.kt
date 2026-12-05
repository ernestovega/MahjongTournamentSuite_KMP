package com.etologic.mahjongtournamentsuite.presentation.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight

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
