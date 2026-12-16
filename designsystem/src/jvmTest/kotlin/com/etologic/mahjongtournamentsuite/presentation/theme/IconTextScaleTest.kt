package com.etologic.mahjongtournamentsuite.presentation.theme

import kotlin.test.Test
import kotlin.test.assertEquals

/** An icon beside a text grows with the letters up to 150 %, like the photos and the checkboxes (Ernesto, 16-dic-2026). */
class IconTextScaleTest {
    @Test
    fun withTheNormalLettersTheIconKeepsItsSize() {
        assertEquals(1f, iconTextScale(1f))
    }

    @Test
    fun theIconGrowsWithTheLetters() {
        assertEquals(1.3f, iconTextScale(1.3f))
    }

    @Test
    fun atTwiceTheLettersTheIconStopsAtOneAndAHalf() {
        assertEquals(MtsMaxGrowthScale, iconTextScale(2f))
    }

    @Test
    fun smallerLettersNeverShrinkTheIcon() {
        assertEquals(1f, iconTextScale(0.85f))
    }
}
