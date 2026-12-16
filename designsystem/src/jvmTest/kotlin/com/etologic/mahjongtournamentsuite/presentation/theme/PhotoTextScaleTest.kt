package com.etologic.mahjongtournamentsuite.presentation.theme

import kotlin.test.Test
import kotlin.test.assertEquals

/** A photo beside a name grows with the letters up to 150 % (Ernesto, 15-dic-2026). */
class PhotoTextScaleTest {
    @Test
    fun withTheNormalLettersThePhotoKeepsItsSize() {
        assertEquals(1f, photoTextScale(1f))
    }

    @Test
    fun thePhotoGrowsWithTheLetters() {
        assertEquals(1.3f, photoTextScale(1.3f))
    }

    @Test
    fun atTwiceTheLettersThePhotoStopsAtOneAndAHalf() {
        assertEquals(MtsMaxGrowthScale, photoTextScale(2f))
    }

    @Test
    fun smallerLettersNeverShrinkThePhoto() {
        assertEquals(1f, photoTextScale(0.85f))
    }
}
