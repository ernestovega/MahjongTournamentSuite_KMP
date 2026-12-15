package com.etologic.mahjongtournamentsuite.presentation.theme

import androidx.compose.material3.Typography
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** A big number, already twice the size of the body text, does not grow with the letters (Ernesto, 2026-12-11). */
class HoldingBigTextTest {
    private val base = Typography()
    private val body = base.bodyMedium.fontSize

    @Test
    fun withTheNormalLettersNothingChanges() {
        assertSame(base.headlineMedium, base.headlineMedium.heldAt(1f, body))
    }

    @Test
    fun atTwiceTheLettersABigNumberKeepsItsSize() {
        // 28 sp is twice the body text (14 sp): it shows at 28 sp, not 56.
        assertEquals(base.headlineMedium.fontSize.value, base.headlineMedium.heldAt(2f, body).fontSize.value * 2f, 0.01f)
    }

    @Test
    fun aSmallerStyleGrowsAsUsual() {
        assertSame(base.titleLarge, base.titleLarge.heldAt(2f, body))
    }

    @Test
    fun pastTwiceTheLettersABigNumberGrowsWithTheBodyText() {
        // The body text shows at 42 sp: a 28 sp number shows at 42 sp too, not at 84 sp.
        assertEquals(body.value * 3f, base.headlineMedium.heldAt(3f, body).fontSize.value * 3f, 0.01f)
    }

    @Test
    fun aDialogTitleAtTwiceTheLettersShowsAQuarterBiggerThanTheBodyText() {
        // A 24 sp title (headlineSmall) at 200 %: the body text shows at 28 sp, the title at 35 sp, not at 48 sp.
        assertEquals(body.value * 2f * TITLE_ABOVE_BODY, base.headlineSmall.heldAt(2f, body, fromRatio = 1f, aboveBody = TITLE_ABOVE_BODY).fontSize.value * 2f, 0.01f)
    }

    @Test
    fun aDialogTitleAtOneAndAHalfGrowsLess() {
        // At 150 % the body text shows at 21 sp, and a quarter more is 26 sp: the title shows at 26 sp, not at 36 sp.
        assertEquals(body.value * 1.5f * TITLE_ABOVE_BODY, base.headlineSmall.heldAt(1.5f, body, fromRatio = 1f, aboveBody = TITLE_ABOVE_BODY).fontSize.value * 1.5f, 0.01f)
    }

    @Test
    fun aPodiumKeepsTheOrderOfItsSizes() {
        // The 1st step at 32 sp (headlineLarge) is held to 35 sp at 200 %: the 3rd, at 22 sp, shrinks by the same amount.
        val largest = base.headlineLarge
        val held = largest.heldAt(2f, body, fromRatio = 1f, aboveBody = TITLE_ABOVE_BODY)
        val third = base.titleLarge.scaledLike(largest, held)
        assertEquals(base.titleLarge.fontSize.value * held.fontSize.value / largest.fontSize.value, third.fontSize.value, 0.01f)
        assert(third.fontSize.value < held.fontSize.value)
    }

    @Test
    fun aPodiumWithTheNormalLettersStaysAsItIs() {
        assertSame(base.titleLarge, base.titleLarge.scaledLike(base.headlineLarge, base.headlineLarge))
    }
}
