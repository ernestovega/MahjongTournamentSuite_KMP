package com.etologic.mahjongtournamentsuite.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import kotlin.math.max

/**
 * This size grown with the text: an icon, a wind or a flag beside a text is drawn [Dp] × the user's font scale, so it
 * looks as big next to the text at 200 % as at 100 % (Ernesto, 2026-12-06). Never below the size given: a smaller
 * font scale keeps the icon readable. Big standalone pictures (logos, empty states) keep their own size.
 */
@Composable
@ReadOnlyComposable
fun Dp.withTextScale(): Dp = this * LocalDensity.current.fontScale.coerceAtLeast(1f)

/**
 * A big number, already at least twice the size of the body text, does not grow with the letters until the body text
 * reaches it: at 200 % it stays as it is (Ernesto, 2026-12-11). A smaller style grows as usual.
 */
@Composable
@ReadOnlyComposable
fun TextStyle.holdingBigText(): TextStyle = heldAt(LocalDensity.current.fontScale, MaterialTheme.typography.bodyMedium.fontSize)

/** [holdingBigText] at [fontScale], for a body text of [body]. */
internal fun TextStyle.heldAt(fontScale: Float, body: TextUnit): TextStyle {
    val size = fontSize.value
    if (fontScale <= 1f || !fontSize.isSp || size < 2 * body.value) return this
    val factor = max(size, body.value * fontScale) / size / fontScale
    return copy(fontSize = fontSize * factor, lineHeight = if (lineHeight.isSp) lineHeight * factor else lineHeight)
}
