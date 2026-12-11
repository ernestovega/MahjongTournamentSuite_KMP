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
}
