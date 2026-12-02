@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * A whole tournament run from the admin app, from the form to the final ranking.
 *
 * The organizer creates the tournament with the form, assigns a player, starts every round on the Timer, follows the
 * tables that the players fill in on their own phones, writes the last hand of a table in the table editor, and shows
 * the ranking. The phones of the 16 players are played through the API of the local backend.
 */
class TournamentJourneyTest : AdminE2eTest() {
    private lateinit var players: List<JourneyApi.Player>
    private val bySlot get() = players.withIndex().associate { (index, player) -> index + 1 to player }

    @BeforeTest
    fun preparePlayers() = onlyWithBackend {
        E2eApi.deleteTournamentsNamed(NAME)
        JourneyApi.removePlayers()
        players = JourneyApi.createPlayers(16)
    }

    @AfterTest
    fun removeTournament() = onlyWithBackend {
        E2eApi.deleteTournamentsNamed(NAME)
        JourneyApi.removePlayers()
    }

    // The form, as in CreateTournamentTest.

    private fun createTheTournamentWithTheForm() {
        c.clickButton("New tournament")
        c.waitForText("Creates rounds, tables, and players automatically.")
        c.field("Name").performTextInputText(NAME)
        c.field("Short name").performTextInputText("JOURNEY")
        c.field("Players").performTextReplacementText("16")
        c.field("Rounds").performTextReplacementText("2")
        // The form has no default duration. All its sections are on one page, so no tab opens.
        c.field("Match duration (minutes)").performTextReplacementText("120")
        c.chooseInSelectField("Country", "Spain")
        c.field("City").performTextInputText("Madrid")
        c.field("Venue name").performTextInputText("E2E club")
        c.field("Address").performTextInputText("Calle Mayor 1, Madrid")
        c.field("Contact email").performTextInputText("e2e@example.com")
        c.waitForText("Round 2")
        val today = todayDdMmYyyy()
        val dates = c.onAllNodes(hasSetTextAction() and hasText("Date"))
        val times = c.onAllNodes(hasSetTextAction() and hasText("Start"))
        repeat(2) { index ->
            dates[index].performTextReplacement(today)
            times[index].performTextReplacement("${10 + index}:00")
        }
        // A tournament needs a main organizer: the test club of the seed.
        c.chooseInSelectField("Main organizer", "Test Mahjong Club")
        c.clickButton("Create")
        // The app draws the seating, and then it opens the players of the new tournament.
        c.waitForText("Tournament players", timeoutMs = 90_000)
        c.waitForText("Not assigned")
    }

    /** The organizer assigns slot 1 with the EMA player picker. */
    private fun assignTheFirstSlotWithThePicker(player: JourneyApi.Player) {
        c.clickButton("Assign")
        c.waitForText("ASSIGN EMA PLAYER TO PLAYER 1")
        // The shared search of the EMA registry, as in every EMA number field (Ernesto, 2026-12-02).
        c.onNodeWithTag("assign-ema-search").performTextInput(player.emaId)
        val row = hasClickAction() and hasText(player.emaId, substring = true) and !hasSetTextAction()
        c.waitUntil(timeoutMillis = 10_000) { c.onAllNodes(row).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(row).onLast().performClick()
        c.waitForNoText("ASSIGN EMA PLAYER TO PLAYER 1")
        c.waitForText(player.lastName, substring = true)
    }

    /** Back from the players to the tournament. */
    private fun backToTheTournament() {
        c.clickButton("Back")
        c.waitForTournamentScreenOr(PROFILE_BUTTON)
        if (!c.isTournamentScreen()) c.openTournament(NAME)
        c.waitForTournamentScreen()
    }

    /** Play on the Timer of the tournament. The Timer opens in its own window, which the test closes again. */
    private fun startRoundOnTheTimer(tournamentId: String, round: Int) {
        // On the desktop and the web the clock runs from Timer Control: a tab for each round.
        if (c.isOnScreen("Timer Control")) {
            c.clickButton("Timer Control")
            c.waitForText("Timer control")
            if (round > 1) {
                c.goToRound(round - 1)
                c.settle()
                if (c.isOnScreen("Pause timer")) {
                    c.clickButton("Pause timer")
                    c.waitForNoText("Pause timer")
                }
            }
            c.goToRound(round)
            c.clickButton("Start")
            c.waitForText("Pause timer")
            check(JourneyApi.hasClock(tournamentId, round)) { "Round $round has no clock on the server" }
            c.clickButton("Back")
            c.waitForTournamentScreen()
            return
        }
        c.clickButton("Timer")
        c.waitForAnyText("Start timer", "Pause timer")
        // The Timer opens on the round in play, and it hides the round arrows while its clock runs.
        // The organizer pauses the previous round first, and then moves to the next round.
        val deadline = currentTimeMillis() + 30_000
        while (true) {
            c.settle()
            if (c.isOnScreen("Round $round") && c.isOnScreen("Start timer")) break
            check(currentTimeMillis() < deadline) { "The Timer did not reach round $round" }
            when {
                c.isOnScreen("Pause timer") -> {
                    c.clickButton("Pause timer")
                    c.waitForText("Start timer")
                }
                c.isOnScreen("Increase round") -> c.clickButton("Increase round")
            }
        }
        // The rounds are planned for 10:00 and 11:00 today. After that time the Timer says that the round should have
        // started ("Press Start when the gong sounds"), before it "Strike the gong when the round starts".
        c.waitForText("the gong", substring = true)
        c.clickButton("Start timer")
        c.waitForText("Pause timer")
        check(JourneyApi.hasClock(tournamentId, round)) { "Round $round has no clock on the server" }
        c.pressBack()
        c.waitForNoText("Pause timer")
        c.waitForTournamentScreen()
    }

    /** Writes the last hand of the table in the editor: [winner] wins with 8 from the discard of [loser]. */
    private fun writeTheLastHandInTheEditor(winner: Int, loser: Int) {
        // Hand 16 is the open hand: a button for each seat, tagged with the id of its player. Opened here if it is folded.
        if (c.onAllNodes(hasTestTag("hand-16-score"), useUnmergedTree = true).fetchSemanticsNodes().isEmpty()) {
            c.onNode(hasTestTag("hand-16-toggle"), useUnmergedTree = true).performScrollTo().performClick()
            c.waitUntil(timeoutMillis = 5_000) { c.onAllNodes(hasTestTag("hand-16-score"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        }
        c.onNode(hasTestTag("hand-16-winner-$winner"), useUnmergedTree = true).performScrollTo().performClick()
        c.onNode(hasTestTag("hand-16-loser-$loser"), useUnmergedTree = true).performScrollTo().performClick()
        c.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("hand-16-score")), useUnmergedTree = true).performTextInput("8")
        // Only the Done box of hand 16. With every hand done the server closes the table: no "Completed" switch. By its
        // click action: a touch at its centre can land on the sticky header of the table.
        c.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState) and hasAnyAncestor(hasTestTag("hand-16-done")), useUnmergedTree = true)
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        c.clickButton("Save")
        c.waitForText("16 of 16 hands done.")
        closeTableNotices()
    }

    /** The editor tells when the phones change a table. The test closes that notice, as the organizer would. */
    private fun closeTableNotices() {
        c.settle()
        while (c.isOnScreen("Table updated") || c.isOnScreen("Tables updated")) {
            c.clickButton("OK")
            c.settle()
        }
    }

    /** The server saves in the background of the screen. This waits until it reports [completed], up to 30 s. */
    private fun waitForTournamentCompleted(tournamentId: String, tables: List<JourneyApi.DrawTable>, completed: Boolean) {
        val deadline = currentTimeMillis() + 30_000
        while (JourneyApi.tournament(tournamentId).getBoolean("isCompleted") != completed) {
            if (currentTimeMillis() > deadline) {
                val states = tables.joinToString { table ->
                    val data = JourneyApi.table(tournamentId, table)
                    "R${table.roundId}T${table.tableId}=${data.optBoolean("isCompleted")}/v${data.optInt("version")}"
                }
                error("The tournament is ${if (completed) "not " else ""}completed. Tables: $states")
            }
            E2ePlatform.sleep(500)
        }
    }

    /**
     * The phones play a round: every table writes its 16 hands, except the table of slot 1, which stops at hand 15 for
     * the organizer. Slot 1 wins every hand of its table. The other tables only draw.
     */
    private fun phonesPlayTheRound(tournamentId: String, tables: List<JourneyApi.DrawTable>, round: Int): JourneyApi.DrawTable {
        val roundTables = tables.filter { it.roundId == round }
        val ofSlotOne = roundTables.first { 1 in it.playerIds }
        roundTables.filter { it != ofSlotOne }.forEach { JourneyApi.playTable(tournamentId, it, bySlot) }
        JourneyApi.playTable(tournamentId, ofSlotOne, bySlot, hands = 15, winner = 1)
        return ofSlotOne
    }

    @Test
    fun anOrganizerRunsAWholeTournamentFromTheFormToTheRanking() = e2e {
        start(E2eAccounts.ADMIN, ready = "New tournament")
        createTheTournamentWithTheForm()
        val tournamentId = JourneyApi.tournamentId(NAME)
        val tables = JourneyApi.tables(tournamentId)
        check(tables.size == 8) { "The draw has ${tables.size} tables" }

        // Slot 1 with the picker, the other 15 slots as an import would do.
        assignTheFirstSlotWithThePicker(players[0])
        (2..16).forEach { JourneyApi.assign(tournamentId, it, players[it - 1].emaId) }
        backToTheTournament()
        c.waitForText("Round 1")

        // Round 1: Play on the Timer, and the players fill the tables on their phones.
        startRoundOnTheTimer(tournamentId, 1)
        val firstTable = phonesPlayTheRound(tournamentId, tables, 1)
        val drawTable = tables.first { it.roundId == 1 && it != firstTable }
        // The editor follows the phones: a table that the players finished shows all its hands.
        c.selectTable(drawTable.tableId)
        c.waitForText("16 of 16 hands done.", timeoutMs = 60_000)
        // The table of slot 1 waits for its last hand, which the organizer writes.
        c.selectTable(firstTable.tableId)
        c.waitForText("15 of 16 hands done.", timeoutMs = 60_000)
        writeTheLastHandInTheEditor(winner = 1, loser = firstTable.playerIds.first { it != 1 })
        val tableDeadline = currentTimeMillis() + 30_000
        while (!JourneyApi.table(tournamentId, firstTable).getBoolean("isCompleted")) {
            check(currentTimeMillis() < tableDeadline) { "The last hand of the editor did not complete table ${firstTable.tableId}" }
            E2ePlatform.sleep(500)
        }
        waitForTournamentCompleted(tournamentId, tables, completed = false)

        // Round 2: the same, and the last hand of the organizer finishes the tournament.
        startRoundOnTheTimer(tournamentId, 2)
        val lastTable = phonesPlayTheRound(tournamentId, tables, 2)
        c.goToRound(2)
        c.selectTable(lastTable.tableId)
        c.waitForText("15 of 16 hands done.", timeoutMs = 60_000)
        writeTheLastHandInTheEditor(winner = 1, loser = lastTable.playerIds.first { it != 1 })
        waitForTournamentCompleted(tournamentId, tables, completed = true)

        // Slot 1 won every hand of its tables. The ranking of the finished tournament opens, with its podium hidden.
        check(JourneyApi.finalRank(tournamentId, players[0].emaId) == 1) { "Slot 1 is not first in the final ranking" }
        // On the desktop and the web it opens Ranking Control.
        if (c.isOnScreen("Ranking Control")) {
            c.clickButton("Ranking Control")
            c.waitForText("Projected ranking control")
        } else {
            c.clickButton("Ranking")
            c.waitForText("Start automatic paging")
        }
    }

    private companion object {
        const val NAME = "E2E journey admin"
    }
}
