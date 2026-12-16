package com.etologic.mahjongtournamentsuite.player

import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.etologic.mahjongtournamentsuite.presentation.navigation.SuiteAppHandoffEffect
import com.etologic.mahjongtournamentsuite.presentation.navigation.holdsList
import com.etologic.mahjongtournamentsuite.presentation.navigation.showTournamentOverList
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteApp
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteAppHandoff
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The button of a tournament in the admin app opens the same tournament in the player app (Ernesto, 2026-12-14). */
@OptIn(ExperimentalTestApi::class)
class SuiteAppHandoffUiTest {
    private lateinit var nav: NavHostController

    @AfterTest
    fun clear() {
        SuiteAppHandoff.take(SuiteApp.PLAYER)
        SuiteAppHandoff.take(SuiteApp.ADMIN)
    }

    private fun androidx.compose.ui.test.ComposeUiTest.show() = setContent {
        nav = rememberNavController()
        NavHost(nav, startDestination = TournamentsRoute) {
            composable<TournamentsRoute> { Text("Tournaments") }
            composable<TournamentRoute> { Text("Tournament " + it.toRoute<TournamentRoute>().tournamentId) }
            composable<CombinationsRoute> { Text("Combinations") }
        }
        SuiteAppHandoffEffect(SuiteApp.PLAYER, nav, ready = { it.holdsList<TournamentsRoute>() }) { id ->
            nav.showTournamentOverList<TournamentsRoute, TournamentRoute>(TournamentRoute(id)) { it.tournamentId }
        }
    }

    private fun tournaments(): List<String> = nav.currentBackStack.value
        .filter { it.destination.hasRoute<TournamentRoute>() }
        .map { it.toRoute<TournamentRoute>().tournamentId }

    @Test
    fun theTournamentOpensOverTheListAndAnotherOneReplacesIt() = runComposeUiTest {
        show()
        waitForIdle()

        SuiteAppHandoff.request(SuiteApp.PLAYER, "t1")
        waitForIdle()
        onNodeWithText("Tournament t1").assertExists()

        SuiteAppHandoff.request(SuiteApp.PLAYER, "t2")
        waitForIdle()
        onNodeWithText("Tournament t2").assertExists()
        assertEquals(listOf("t2"), tournaments())
    }

    @Test
    fun theSameTournamentComesBackWithoutTheScreensOverIt() = runComposeUiTest {
        show()
        waitForIdle()
        runOnIdle {
            nav.navigate(TournamentRoute("t1"))
            nav.navigate(CombinationsRoute)
        }
        waitForIdle()

        SuiteAppHandoff.request(SuiteApp.PLAYER, "t1")
        waitForIdle()
        onNodeWithText("Tournament t1").assertExists()
        assertEquals(listOf("t1"), tournaments())
    }

    @Test
    fun aRequestForTheOtherAppWaits() = runComposeUiTest {
        show()
        waitForIdle()

        SuiteAppHandoff.request(SuiteApp.ADMIN, "t1")
        waitForIdle()
        onNodeWithText("Tournaments").assertExists()
        assertEquals("t1", SuiteAppHandoff.take(SuiteApp.ADMIN))
        assertNull(SuiteAppHandoff.take(SuiteApp.PLAYER))
    }
}
