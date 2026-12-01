package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.domain.model.DEFAULT_MATCH_DURATION_MINUTES
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.PlayerSubstitution
import com.etologic.mahjongtournamentsuite.domain.model.RankingTable
import com.etologic.mahjongtournamentsuite.domain.model.RoundClock
import com.etologic.mahjongtournamentsuite.domain.model.SubstitutionReason
import com.etologic.mahjongtournamentsuite.domain.model.TableHand
import com.etologic.mahjongtournamentsuite.domain.model.TableState
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRankings
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingSnapshot
import kotlinx.serialization.json.Json
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The alerts of the projected Timer: a new best hand of the tournament and every chicken hand (Ernesto, 2026-11-30). */
class TimerHandAlertsTest {
    @BeforeTest
    @AfterTest
    fun forget() = TimerAlertSettings.reset()

    @Test
    fun theFirstLoadOnlyLearnsWhatIsThere() {
        val tracker = TimerHandAlertTracker()
        assertEquals(emptyList(), tracker.seen(snapshot(table(1, 1, hand(1, winner = 1, score = 40, chicken = false), hand(2, winner = 2, score = 8, chicken = true)))))
    }

    @Test
    fun aBestHandShowsOnlyWhenItBeatsTheHighest() {
        val tracker = TimerHandAlertTracker()
        tracker.seen(snapshot(table(1, 1, hand(1, winner = 1, score = 40))))
        assertEquals(emptyList(), tracker.seen(snapshot(table(1, 1, hand(1, winner = 1, score = 40), hand(2, winner = 2, score = 40)))), "a tie does not beat it")
        val alerts = tracker.seen(snapshot(table(1, 1, hand(1, winner = 1, score = 40), hand(2, winner = 2, score = 40), hand(3, winner = 3, score = 64))))
        assertEquals(listOf<TimerHandAlert>(TimerHandAlert.BestHand(playerId = 3, roundId = 1, tableId = 1, handId = 3, handScore = 64)), alerts)
        assertEquals("best-1-1-3-64", alerts.single().id)
        assertEquals(TimerAlertKind.BEST_HAND, alerts.single().kind)
        assertEquals(emptyList(), tracker.seen(snapshot(table(1, 1, hand(3, winner = 3, score = 64)))), "the same hand again says nothing")
    }

    @Test
    fun aHandCorrectedDownLowersTheHighest() {
        val tracker = TimerHandAlertTracker()
        tracker.seen(snapshot(table(1, 1, hand(1, winner = 1, score = 88))))
        tracker.seen(snapshot(table(1, 1, hand(1, winner = 1, score = 30))))
        val alerts = tracker.seen(snapshot(table(1, 1, hand(1, winner = 1, score = 30)), table(1, 2, hand(1, winner = 5, score = 50))))
        assertEquals(50, (alerts.single() as TimerHandAlert.BestHand).handScore)
    }

    @Test
    fun everyNewChickenHandShowsInTheOrderItWasDone() {
        val tracker = TimerHandAlertTracker()
        tracker.seen(snapshot(table(1, 1, hand(1, winner = 1, score = 8, chicken = true))))
        val alerts = tracker.seen(
            snapshot(
                table(1, 1, hand(1, winner = 1, score = 8, chicken = true), hand(2, winner = 2, score = 8, chicken = true, doneAt = 2_000)),
                table(1, 2, hand(1, winner = 6, score = 8, chicken = true, doneAt = 1_000)),
            ),
        )
        assertEquals(listOf("chicken-1-2-1", "chicken-1-1-2"), alerts.map { it.id })
        assertTrue(alerts.all { it.kind == TimerAlertKind.CHICKEN_HAND })
        assertEquals(6, alerts.first().playerId)
    }

    @Test
    fun handsNotDoneWonByASubstituteOrInHiddenRoundsDoNotCount() {
        val tracker = TimerHandAlertTracker()
        val players = listOf(TournamentPlayer(id = 4, name = "", team = 1, substitution = PlayerSubstitution(SubstitutionReason.ILLNESS, fromRound = 2)))
        tracker.seen(snapshot(players = players, tournament = tournament(hiddenFrom = 3)))
        val alerts = tracker.seen(
            snapshot(
                table(1, 1, hand(1, winner = 1, score = 8, chicken = true, done = false), hand(2, winner = 0, score = 10, chicken = true)),
                table(2, 1, hand(1, winner = 4, score = 90, chicken = true)),
                table(3, 1, hand(1, winner = 2, score = 120, chicken = true)),
                table(2, 2, hand(1, winner = -1, score = 0)),
                players = players,
                tournament = tournament(hiddenFrom = 3),
            ),
        )
        assertEquals(listOf("chicken-1-1-2", "best-1-1-2-10"), alerts.map { it.id })
    }

    @Test
    fun aBestTableScoreShowsWhenAClosedTableBeatsTheHighest() {
        val tracker = TimerHandAlertTracker()
        tracker.seen(snapshot(scoredTable(1, 1, listOf(120, -40, -40, -40))))
        assertEquals(emptyList(), tracker.seen(snapshot(scoredTable(1, 1, listOf(120, -40, -40, -40)), scoredTable(1, 2, listOf(-50, 200, -75, -75), completed = false))), "an open table does not count yet")
        assertEquals(emptyList(), tracker.seen(snapshot(scoredTable(1, 1, listOf(120, -40, -40, -40)), scoredTable(1, 2, listOf(-40, 120, -40, -40)))), "a tie does not beat it")
        val alerts = tracker.seen(snapshot(scoredTable(1, 1, listOf(120, -40, -40, -40)), scoredTable(1, 2, listOf(-50, 200, -75, -75))))
        assertEquals(listOf<TimerHandAlert>(TimerHandAlert.BestTableScore(playerId = 2, roundId = 1, tableId = 2, tableScore = 200)), alerts)
        assertEquals("table-1-2-2-200", alerts.single().id)
        assertEquals(TimerAlertKind.BEST_TABLE_SCORE, alerts.single().kind)
    }

    @Test
    fun theTableScoresOfSubstitutesAndHiddenRoundsDoNotCount() {
        val tracker = TimerHandAlertTracker()
        val players = listOf(TournamentPlayer(id = 1, name = "", team = 1, substitution = PlayerSubstitution(SubstitutionReason.ILLNESS, fromRound = 2)))
        tracker.seen(snapshot(players = players, tournament = tournament(hiddenFrom = 3)))
        val alerts = tracker.seen(
            snapshot(
                scoredTable(2, 1, listOf(300, -100, -100, -100)),
                scoredTable(3, 1, listOf(-100, 400, -150, -150)),
                scoredTable(1, 1, listOf(-10, -10, 50, -30)),
                players = players,
                tournament = tournament(hiddenFrom = 3),
            ),
        )
        assertEquals(listOf("table-1-1-3-50"), alerts.map { it.id })
    }

    @Test
    fun manyAtOnceAllShowInTheOrderTheyHappened() {
        val tracker = TimerHandAlertTracker()
        tracker.seen(snapshot(table(1, 1, hand(1, winner = 1, score = 40))))
        val alerts = tracker.seen(
            snapshot(
                table(1, 1, hand(1, winner = 1, score = 40), *Array(5) { hand(it + 2, winner = 2, score = 8, chicken = true, doneAt = 10L + it * 10) }),
                table(1, 2, hand(1, winner = 5, score = 64, doneAt = 25)),
            ),
        )
        assertEquals(listOf("chicken-1-1-2", "chicken-1-1-3", "best-1-2-1-64", "chicken-1-1-4", "chicken-1-1-5", "chicken-1-1-6"), alerts.map { it.id })
    }

    @Test
    fun aBestHandScoreShowsWhenWhatTheWinnerGotBeatsTheHighest() {
        val tracker = TimerHandAlertTracker()
        // 40 on a discard: 40 + 24 = 64.
        tracker.update(snapshot(table(1, 1, hand(1, winner = 1, score = 40, loser = 2))))
        // 24 by self-draw: (24 + 8) x 3 = 96. A higher hand score but not a higher hand value: only its own alert.
        val selfDraw = tracker.update(snapshot(table(1, 1, hand(1, winner = 1, score = 40, loser = 2), hand(2, winner = 3, score = 24, doneAt = 5))))
        assertEquals(listOf<TimerHandAlert>(TimerHandAlert.BestHandScore(playerId = 3, roundId = 1, tableId = 1, handId = 2, handScore = 96)), selfDraw)
        assertEquals("hand-score-1-1-2-96", selfDraw.single().id)
        assertEquals(TimerAlertKind.BEST_HAND_SCORE, selfDraw.single().kind)
        // 72 on a discard pays 96: a tie, so no hand score alert, but a new best hand value.
        val tie = tracker.update(
            snapshot(table(1, 1, hand(1, winner = 1, score = 40, loser = 2), hand(2, winner = 3, score = 24), hand(3, winner = 4, score = 72, loser = 1))),
        )
        assertEquals(listOf("best-1-1-3-72"), tie.map { it.id })
        // 88 on a discard pays 112: both alerts, the hand value first.
        val both = tracker.update(
            snapshot(table(1, 1, hand(1, winner = 1, score = 40, loser = 2), hand(2, winner = 3, score = 24), hand(3, winner = 4, score = 72, loser = 1), hand(4, winner = 2, score = 88, loser = 1))),
        )
        assertEquals(listOf("best-1-1-4-88", "hand-score-1-1-4-112"), both.map { it.id })
    }

    @Test
    fun anAlertNeverCoversTheEndOrAWarningOfTheClock() {
        assertEquals(0, timerAlertWaitMs(null), "a paused clock holds nothing")
        assertEquals(0, timerAlertWaitMs(40 * 60_000L))
        assertEquals(0, timerAlertWaitMs(5 * 60_000L + 30_001), "more than 30 s before")
        assertEquals(34_000, timerAlertWaitMs(5 * 60_000L + 30_000), "until 4 s after the 5 minutes")
        assertEquals(4_000, timerAlertWaitMs(5 * 60_000L))
        assertEquals(1_000, timerAlertWaitMs(5 * 60_000L - 3_000))
        assertEquals(0, timerAlertWaitMs(5 * 60_000L - 4_000))
        assertEquals(14_000, timerAlertWaitMs(10_000), "the end of the time")
        assertEquals(4_000, timerAlertWaitMs(0))
        assertEquals(0, timerAlertWaitMs(-4_000), "the time is over: alerts show again a few seconds after the end")
        assertEquals(0, timerAlertWaitMs(-3_600_000))
        assertEquals(20_000, timerAlertWaitMs(60 * 60_000L + 16_000), "the hour")
        assertEquals(10_000, timerAlertWaitMs(15 * 60_000L + 6_000))
        assertEquals(10_000, timerAlertWaitMs(30 * 60_000L + 6_000))
    }

    @Test
    fun aClockWhoseTimeIsOverHoldsNoAlert() {
        // A finished round stays at 0:00 with its clock running: the alerts must show again (Ernesto, 2026-12-01).
        val clock = RoundClock(roundId = 1, startedAtMs = 0)
        val state = RoundTimerState(tournament = tournament(), roundId = 1, clocks = listOf(clock))
        val end = DEFAULT_MATCH_DURATION_MINUTES * 60_000L
        assertEquals(30_000, state.alertRemainingMs(end - 30_000))
        assertEquals(-60_000, state.alertRemainingMs(end + 60_000))
        assertEquals(0, timerAlertWaitMs(state.alertRemainingMs(end + 60_000)))
        assertEquals(null, state.copy(clocks = listOf(clock.copy(pausedAtMs = 1_000))).alertRemainingMs(end), "a paused clock")
        assertEquals(null, RoundTimerState(tournament = tournament(), roundId = 1).alertRemainingMs(end), "a round not started")
    }

    @Test
    fun theTournamentSaysWhichKindsItCounts() {
        val alert = TimerHandAlert.ChickenHand(1, 1, 1, 1)
        val best = TimerHandAlert.BestHand(1, 1, 1, 1, 40)
        assertTrue(alert.countedBy(snapshot()))
        assertFalse(alert.countedBy(snapshot(tournament = tournament().copy(countChickenHands = false))))
        assertFalse(best.countedBy(snapshot(tournament = tournament().copy(countBestHands = false))))
        val table = TimerHandAlert.BestTableScore(1, 1, 1, 200)
        assertFalse(table.countedBy(snapshot()), "the tournaments do not count them by default")
        assertTrue(table.countedBy(snapshot(tournament = tournament().copy(countBestTableScores = true))))
        val paid = TimerHandAlert.BestHandScore(1, 1, 1, 1, 96)
        assertFalse(paid.countedBy(snapshot()), "the tournaments do not count them by default")
        assertTrue(paid.countedBy(snapshot(tournament = tournament().copy(countBestHandScores = true))))
    }

    @Test
    fun theAlertShowsTheNameTheFlagAndThePhotoOfThePlayer() {
        val players = listOf(TournamentPlayer(id = 7, name = "", team = 1, assignedEmaId = "123"))
        val base = listOf(Player(emaId = "123", firstName = "Ana", lastName = "Ruiz", country = "ES", photoUrl = "https://x/p.jpg"))
        val shown = snapshot(players = players, basePlayers = base).shown(TimerHandAlert.ChickenHand(7, 1, 2, 3))
        assertEquals("ES", shown.country)
        assertEquals("https://x/p.jpg", shown.photoUrl)
        assertTrue(shown.name.orEmpty().contains("ANA"))
        val unknown = snapshot().shown(TimerHandAlert.ChickenHand(9, 1, 2, 3))
        assertEquals(null, unknown.name)
        assertEquals("", unknown.country)
    }

    @Test
    fun theSwitchesAreOnByDefaultAndReachTheOtherTabs() {
        assertTrue(TimerAlertSettings.isOn(TimerAlertKind.BEST_HAND))
        TimerAlertSettings.set(TimerAlertKind.CHICKEN_HAND, false)
        assertFalse(TimerAlertSettings.isOn(TimerAlertKind.CHICKEN_HAND))
        // Back on, as the device had it: the switch is saved.
        TimerAlertSettings.set(TimerAlertKind.CHICKEN_HAND, true)
        TimerAlertSettings.receive(Json.encodeToString(TimerAlertSettingMessage("chickenHand", true)))
        assertTrue(TimerAlertSettings.isOn(TimerAlertKind.CHICKEN_HAND))
        TimerAlertSettings.receive(Json.encodeToString(TimerAlertSettingMessage("bestHand", false)))
        assertFalse(TimerAlertSettings.isOn(TimerAlertKind.BEST_HAND))
        TimerAlertSettings.receive("""{"tournamentId":"t1"}""")
        TimerAlertSettings.receive(Json.encodeToString(TimerAlertSettingMessage("other", false)))
        assertFalse(TimerAlertSettings.isOn(TimerAlertKind.BEST_HAND))
        TimerAlertSettings.reset()
        assertTrue(TimerAlertSettings.isOn(TimerAlertKind.BEST_HAND))
    }

    private fun tournament(hiddenFrom: Int? = null) = Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 8, numRounds = 4, resultsHiddenFromRound = hiddenFrom)

    private fun snapshot(
        vararg tables: RankingTable,
        players: List<TournamentPlayer> = emptyList(),
        basePlayers: List<Player> = emptyList(),
        tournament: Tournament = tournament(),
    ) = RankingSnapshot(
        tournament = tournament,
        rankings = TournamentRankings(emptyList(), emptyList(), emptyList(), emptyList()),
        tournamentPlayers = players,
        basePlayers = basePlayers,
        tournamentTeams = emptyList(),
        isTeams = false,
        rankingTables = tables.toList(),
    )

    private fun table(round: Int, table: Int, vararg hands: TableHand) = scoredTable(round, table, emptyList(), completed = false, hands = hands)

    private fun scoredTable(round: Int, table: Int, scores: List<Int>, completed: Boolean = true, vararg hands: TableHand) = RankingTable(
        table = TableState(
            roundId = round,
            tableId = table,
            playerIds = listOf(1, 2, 3, 4),
            playerEastId = "1",
            playerSouthId = "2",
            playerWestId = "3",
            playerNorthId = "4",
            playerEastScore = scores.getOrNull(0)?.toString().orEmpty(),
            playerSouthScore = scores.getOrNull(1)?.toString().orEmpty(),
            playerWestScore = scores.getOrNull(2)?.toString().orEmpty(),
            playerNorthScore = scores.getOrNull(3)?.toString().orEmpty(),
            isCompleted = completed,
            useTotalsOnly = false,
        ),
        hands = hands.toList(),
    )

    /** The alerts of the tests written before the best hand scores, which every hand with a winner also gives. */
    private fun TimerHandAlertTracker.seen(snapshot: RankingSnapshot) = update(snapshot).filter { it.kind != TimerAlertKind.BEST_HAND_SCORE }

    private fun hand(id: Int, winner: Int, score: Int, chicken: Boolean = false, done: Boolean = true, doneAt: Long? = null, loser: Int? = null) = TableHand(
        handId = id,
        playerWinnerId = if (winner < 0) "" else winner.toString(),
        playerLooserId = loser?.toString().orEmpty(),
        handScore = score.toString(),
        isChickenHand = chicken,
        isDone = done,
        playerEastPenalty = "",
        playerSouthPenalty = "",
        playerWestPenalty = "",
        playerNorthPenalty = "",
        doneAtMs = doneAt,
    )
}
