package com.etologic.mahjongtournamentsuite.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WinnerPointsTest {
    private fun hand(winner: String, loser: String, value: String) = TableHand(
        handId = 1,
        playerWinnerId = winner,
        playerLooserId = loser,
        handScore = value,
        isChickenHand = false,
        isDone = true,
        playerEastPenalty = "",
        playerSouthPenalty = "",
        playerWestPenalty = "",
        playerNorthPenalty = "",
    )

    @Test
    fun aDiscardPaysTheValuePlusEightAndTheOthersEight() {
        assertEquals(48, hand("1", "2", "24").winnerPoints)
        assertFalse(hand("1", "2", "24").isSelfDraw)
    }

    @Test
    fun aSelfDrawIsPaidByTheThree() {
        assertEquals(96, hand("1", "", "24").winnerPoints)
        assertEquals(96, hand("1", " - ", "24").winnerPoints)
        assertTrue(hand("1", "-", "24").isSelfDraw)
    }

    @Test
    fun aHandWithoutWinnerOrValueHasNoPoints() {
        assertNull(hand("", "", "").winnerPoints)
        assertNull(hand(" ", "2", "24").winnerPoints)
        assertNull(hand("1", "2", "x").winnerPoints)
    }
}
