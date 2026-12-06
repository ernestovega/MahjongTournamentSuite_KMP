package com.etologic.mahjongtournamentsuite.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/**
 * This size grown with the text: an icon, a wind or a flag beside a text is drawn [Dp] × the user's font scale, so it
 * looks as big next to the text at 200 % as at 100 % (Ernesto, 2026-12-06). Never below the size given: a smaller
 * font scale keeps the icon readable. Big standalone pictures (logos, empty states) keep their own size.
 */
@Composable
@ReadOnlyComposable
fun Dp.withTextScale(): Dp = this * LocalDensity.current.fontScale.coerceAtLeast(1f)
