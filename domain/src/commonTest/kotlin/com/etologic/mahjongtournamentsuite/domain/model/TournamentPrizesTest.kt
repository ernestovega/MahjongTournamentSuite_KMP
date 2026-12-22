package com.etologic.mahjongtournamentsuite.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

/** Which prizes a tournament shows: the configured ones whose ranking the tournament still counts (22-dic-2026). */
class TournamentPrizesTest {
    private val base = Tournament(
        id = "t",
        name = "Open",
        isTeams = false,
        numPlayers = 8,
        numRounds = 2,
        countBestHands = false,
        countChickenHands = false,
    )

    @Test
    fun aTournamentThatDoesNotSayShowsNoPrizes() {
        assertEquals(emptyList(), base.awardedPrizes)
        assertEquals(emptyList(), base.copy(prizes = emptyList()).awardedPrizes)
    }

    @Test
    fun theCategoriesFollowTheOptionsOfTheTournamentInTheOrderOfTheRankings() {
        assertEquals(listOf(PrizeCategory.RANKING), base.prizeCategories())
        val all = base.copy(isTeams = true, countBestHands = true, countChickenHands = true, countBestHandScores = true, countBestTableScores = true)
        assertEquals(PrizeCategory.entries, all.prizeCategories())
    }

    @Test
    fun aPrizeOfACategoryThatIsOffNowIsLeftOutAndTheRestKeepTheOrder() {
        val tournament = base.copy(
            countChickenHands = true,
            prizes = listOf(
                TournamentPrize(PrizeCategory.CHICKEN_HANDS, 1),
                TournamentPrize(PrizeCategory.TEAMS, 1),
                TournamentPrize(PrizeCategory.RANKING, 3),
                TournamentPrize(PrizeCategory.BEST_TABLE_SCORES, 0),
            ),
        )
        assertEquals(
            listOf(TournamentPrize(PrizeCategory.RANKING, 3), TournamentPrize(PrizeCategory.CHICKEN_HANDS, 1)),
            tournament.awardedPrizes,
        )
    }

    @Test
    fun theRankingHasMorePlacesThanTheLists() {
        assertEquals(MAX_RANKING_PRIZE_PLACES, PrizeCategory.RANKING.maxPrizePlaces())
        assertEquals(MAX_LIST_PRIZE_PLACES, PrizeCategory.BEST_HANDS.maxPrizePlaces())
    }

    @Test
    fun thePrizeLineGoesUnderTheLastPrizePlaceTiesIncluded() {
        assertEquals(2, prizeCutAfter(listOf(1, 2, 3, 4), 3))
        assertEquals(3, prizeCutAfter(listOf(1, 2, 3, 3, 5), 3))
        assertEquals(null, prizeCutAfter(listOf(1, 2, 3), 3))
        assertEquals(null, prizeCutAfter(listOf(1, 2, 3), null))
        assertEquals(null, prizeCutAfter(listOf(2, 3), 1))
    }

    @Test
    fun thePlacesOfACategoryAreThoseOfItsAwardedPrize() {
        val tournament = base.copy(prizes = listOf(TournamentPrize(PrizeCategory.RANKING, 3), TournamentPrize(PrizeCategory.TEAMS, 1)))
        assertEquals(3, tournament.prizePlacesOf(PrizeCategory.RANKING))
        assertEquals(null, tournament.prizePlacesOf(PrizeCategory.TEAMS))
    }
}
