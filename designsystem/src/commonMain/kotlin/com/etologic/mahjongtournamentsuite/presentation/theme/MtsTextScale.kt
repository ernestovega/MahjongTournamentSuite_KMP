package com.etologic.mahjongtournamentsuite.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import kotlin.math.max

/** From this system text scale on, the screens make room for the big letters: a name on its own line, controls under it. */
const val MtsLargeTextScale = 1.3f

/** True when the user's letters are big ([MtsLargeTextScale] or more). */
@Composable
@ReadOnlyComposable
fun bigLetters(): Boolean = LocalDensity.current.fontScale >= MtsLargeTextScale

/**
 * This size of an icon, a wind, a flag or a trophy beside a text grown with the letters, up to [MtsMaxGrowthScale]: it
 * looks as big next to the text at 150 % as at 100 % (Ernesto, 2026-12-06), and from there it stops, so at 200 % it does
 * not look bigger than the text it goes with (Ernesto, 16-dic-2026: "estos iconos son demasiado grandes"). Never below
 * the size given. Big standalone pictures (logos, empty states) keep their own size. A room that holds a text (the width
 * of a column, a cell, a tape with a word) uses [roomForText] instead: it grows as much as the letters.
 */
@Composable
@ReadOnlyComposable
fun Dp.withTextScale(): Dp = this * iconTextScale(LocalDensity.current.fontScale)

/** How much an icon beside a text grows at [fontScale]: as the letters, up to [MtsMaxGrowthScale], never smaller. */
internal fun iconTextScale(fontScale: Float): Float = fontScale.coerceIn(1f, MtsMaxGrowthScale)

/**
 * This room for a text (the width of a column or a cell, the height of a tape with a word) grown as much as the
 * letters, so its text is never cut. Never below the size given. Not for icons: those use [withTextScale].
 */
@Composable
@ReadOnlyComposable
fun Dp.roomForText(): Dp = this * LocalDensity.current.fontScale.coerceAtLeast(1f)

/**
 * The most that a control (checkbox, radio button), a photo beside a name or an icon beside a text grows with the
 * letters: 150 %, so it does not look tiny beside a text at 200 % and the text keeps its room (Ernesto, 14-dic, 15-dic
 * and 16-dic-2026).
 */
const val MtsMaxGrowthScale = 1.5f

/**
 * This size of a photo beside a name (a row of a list) grown with the letters, up to [MtsMaxGrowthScale], so the face is
 * seen as well as the name (Ernesto, 15-dic-2026). Never below the size given. Big photos (a detail, a form, a
 * projection) keep their own size.
 */
@Composable
@ReadOnlyComposable
fun Dp.photoWithTextScale(): Dp = this * photoTextScale(LocalDensity.current.fontScale)

/** How much a photo beside a name grows at [fontScale]: as the letters, up to [MtsMaxGrowthScale], never smaller. */
internal fun photoTextScale(fontScale: Float): Float = iconTextScale(fontScale)

/**
 * A big number, already at least twice the size of the body text, does not grow with the letters until the body text
 * reaches it: at 200 % it stays as it is (Ernesto, 2026-12-11). A smaller style grows as usual.
 */
@Composable
@ReadOnlyComposable
fun TextStyle.holdingBigText(): TextStyle = heldAt(LocalDensity.current.fontScale, MaterialTheme.typography.bodyMedium.fontSize)

/**
 * A title (of a dialog) grows with the letters only once the body text reaches its size: at 200 % "SUBSTITUTION" broke
 * in the middle in the brand font of the titles (UX review 13-dic-2026). It stays a quarter bigger than the body text.
 */
@Composable
@ReadOnlyComposable
fun TextStyle.holdingTitle(): TextStyle = heldAt(LocalDensity.current.fontScale, MaterialTheme.typography.bodyMedium.fontSize, fromRatio = 1f, aboveBody = TITLE_ABOVE_BODY)

/**
 * This style grown like [largest] held as a title: the sizes of a podium (1st, 2nd, 3rd) keep their order with big
 * letters, the biggest at the size of a title (Ernesto, 15-dic-2026).
 */
@Composable
@ReadOnlyComposable
fun TextStyle.holdingTitle(alongWith: TextStyle): TextStyle = scaledLike(largest = alongWith, held = alongWith.holdingTitle())

/** This style scaled by the change from [largest] to [held]. */
internal fun TextStyle.scaledLike(largest: TextStyle, held: TextStyle): TextStyle {
    if (!fontSize.isSp || !largest.fontSize.isSp || held.fontSize == largest.fontSize) return this
    val factor = held.fontSize.value / largest.fontSize.value
    return copy(fontSize = fontSize * factor, lineHeight = if (lineHeight.isSp) lineHeight * factor else lineHeight)
}

/** A held title stays this much bigger than the body text: the capitals of the brand font look smaller than they are. */
internal const val TITLE_ABOVE_BODY = 1.25f

/**
 * [holdingBigText] at [fontScale], for a body text of [body], for a style at least [fromRatio] times the body; past
 * that it grows to [aboveBody] times the body text.
 */
internal fun TextStyle.heldAt(fontScale: Float, body: TextUnit, fromRatio: Float = 2f, aboveBody: Float = 1f): TextStyle {
    val size = fontSize.value
    if (fontScale <= 1f || !fontSize.isSp || size < fromRatio * body.value) return this
    val factor = max(size, body.value * fontScale * aboveBody) / size / fontScale
    return copy(fontSize = fontSize * factor, lineHeight = if (lineHeight.isSp) lineHeight * factor else lineHeight)
}
