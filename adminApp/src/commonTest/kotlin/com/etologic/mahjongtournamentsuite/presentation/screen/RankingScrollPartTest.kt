package com.etologic.mahjongtournamentsuite.presentation.screen

import kotlin.test.Test
import kotlin.test.assertEquals

class RankingScrollPartTest {
    @Test
    fun aShortListTakesOnePart() {
        assertEquals(1, rankingPartCount(rows = 2, firstRows = 10, perPart = 20))
        assertEquals(1, rankingPartCount(rows = 13, firstRows = 10, perPart = 20))
        assertEquals(3 until 13, rankingPartRows(rows = 13, part = 0, firstRows = 10, perPart = 20))
        assertEquals(IntRange.EMPTY.count(), rankingPartRows(rows = 2, part = 0, firstRows = 10, perPart = 20).count())
    }

    @Test
    fun theFirstPartHasThePodiumAndTheOthersTwoColumns() {
        // 58 players, 10 beside the podium, 24 in each other part: 4-13, 14-37, 38-58.
        assertEquals(3, rankingPartCount(rows = 58, firstRows = 10, perPart = 24))
        assertEquals(3 until 13, rankingPartRows(rows = 58, part = 0, firstRows = 10, perPart = 24))
        assertEquals(13 until 37, rankingPartRows(rows = 58, part = 1, firstRows = 10, perPart = 24))
        assertEquals(37 until 58, rankingPartRows(rows = 58, part = 2, firstRows = 10, perPart = 24))
    }

    @Test
    fun noRoomBesideThePodiumStillPagesEveryRow() {
        assertEquals(3, rankingPartCount(rows = 23, firstRows = 0, perPart = 10))
        assertEquals(IntRange.EMPTY.count(), rankingPartRows(rows = 23, part = 0, firstRows = 0, perPart = 0).count())
        assertEquals(13 until 23, rankingPartRows(rows = 23, part = 2, firstRows = 0, perPart = 10))
    }

    @Test
    fun theCarouselPutsTheListOnScreenInTheMiddleWithTheOthersBesideIt() {
        // Four lists, the second on screen: the first on the left, the third on the right, the fourth out of sight.
        assertEquals(listOf(-1, 0, 1, 2), (0 until 4).map { rankingCarouselSlot(it, current = 1, count = 4) })
        // The first on screen: the last list is the one on its left.
        assertEquals(listOf(0, 1, 2, -1), (0 until 4).map { rankingCarouselSlot(it, current = 0, count = 4) })
        assertEquals(listOf(0, 1), (0 until 2).map { rankingCarouselSlot(it, current = 0, count = 2) })
        assertEquals(0, rankingCarouselSlot(0, current = 0, count = 0))
    }

    @Test
    fun eachStepOfTheControlIsANewRequest() {
        val back = RankingDisplayControl().step(-1)
        assertEquals(-1, back.stepBy)
        assertEquals(1, back.stepRequest)
        val on = back.step(1)
        assertEquals(1, on.stepBy)
        assertEquals(2, on.stepRequest)
    }
}
