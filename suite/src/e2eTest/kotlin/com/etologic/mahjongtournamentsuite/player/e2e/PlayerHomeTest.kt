@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.player.e2e

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import com.etologic.mahjongtournamentsuite.e2e.E2eAccounts
import com.etologic.mahjongtournamentsuite.e2e.E2ePlatform
import com.etologic.mahjongtournamentsuite.e2e.pressBack
import com.etologic.mahjongtournamentsuite.e2e.waitForAnyText
import com.etologic.mahjongtournamentsuite.e2e.waitForNoText
import com.etologic.mahjongtournamentsuite.e2e.waitForText
import kotlin.test.Test

class PlayerHomeTest : PlayerE2eTest() {
    private fun home(email: String) = start(email, ready = "Mine")

    @Test
    fun tournamentCardShowsTheStateAndNotTheVenue() = e2e {
        home(E2eAccounts.PLAYER)
        c.scrollListTo("Test - Live ongoing tournament")
        c.waitForText("In progress")
        // The card shows the status, the name, the dates and the flag (2026-12-09). The address, the directions and
        // the contact are in the Info tab.
        c.assertNoText("Eskalerria - Calle Cipriano Sancho 36, Madrid")
        c.assertNoText("Contact")
    }

    /**
     * The back leaves the app only from the first tab of the start screen, My tournaments for a signed-in player
     * (2026-12-09: no In play tab). From Stats or All it opens My tournaments (Ernesto 27-nov). A back that left the
     * app would fail pressBack.
     */
    @Test
    fun backFromAnotherTabOpensTheFirstTabAndStaysInTheApp() = e2e {
        if (!E2ePlatform.hasSystemBack) return@e2e
        home(E2eAccounts.PLAYER)
        val myTournamentsSelected = hasText("Mine", ignoreCase = true) and isSelected()
        c.waitUntil(timeoutMillis = 10_000) { c.onAllNodes(myTournamentsSelected).fetchSemanticsNodes().isNotEmpty() }
        c.clickButton("Stats")
        // The statistics of the player: their skills first.
        c.waitForText("Win rate")
        // The "Go to my table" reminder of the round in play would take the back: it closes with Later.
        c.closeTableReminder()
        c.pressBack()
        c.waitUntil(timeoutMillis = 10_000) { c.onAllNodes(myTournamentsSelected).fetchSemanticsNodes().isNotEmpty() }
        c.scrollListTo("Test - Live ongoing tournament")

        c.clickButton("All")
        c.waitUntil(timeoutMillis = 10_000) { c.onAllNodes(myTournamentsSelected).fetchSemanticsNodes().isEmpty() }
        c.closeTableReminder()
        c.pressBack()
        c.waitUntil(timeoutMillis = 10_000) { c.onAllNodes(myTournamentsSelected).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun infoTabHasLinkToTheMap() = e2e {
        home(E2eAccounts.PLAYER)
        c.openTournament("Test - Live ongoing tournament", tab = "Info")
        c.waitForText("Open directions in Google Maps")
    }

    /**
     * The places of the player are lines at the top right of the card: the number and the icon of the stat, here the
     * ranking. A tap shows the details in a tooltip (checked by the screenshot test tournament-standings-tooltip). This
     * player has a live table, and a tap here can end on that table, so the test does not tap.
     */
    @Test
    fun cardShowsThePlayerPlace() = e2e {
        home(E2eAccounts.PLAYER)
        c.waitForText("Show the details")
        c.waitForText("Ranking")
    }

    /** The schedule of a tournament is in its Info tab; the card does not show it any more (2026-12-09). */
    @Test
    fun infoTabShowsTheSchedule() = e2e {
        home(E2eAccounts.PLAYER)
        c.openTournament("Test - Live ongoing tournament", tab = "Info")
        c.waitForText("Schedule")
    }

    /**
     * Every tournament is public, so the list shows them all. The My tournaments tab has none for an account that does
     * not play in any, and says so.
     */
    @Test
    fun playerWithoutTournamentsSeesAMessage() = e2e {
        home(E2eAccounts.STRANGER)
        // The filters fold away when the list scrolls, so the test does not scroll to a tournament first.
        c.clickButton("Mine")
        c.waitForText("You have no tournaments yet")
        c.waitForNoText("Test - Live ongoing tournament")
    }

    /** The My tournaments tab lists the tournaments the player plays (2026-12-09). */
    @Test
    fun myTournamentsTabListsTheOwnTournaments() = e2e {
        home(E2eAccounts.PLAYER)
        c.clickButton("Mine")
        c.scrollListTo("Test - Live ongoing tournament")
        c.assertNoText("You have no tournaments yet")
    }

    /** A tournament that the player plays opens on Me, with the own table; any other opens on Info (2026-12-09). */
    @Test
    fun aTournamentThePlayerPlaysOpensOnMe() = e2e {
        home(E2eAccounts.PLAYER)
        c.openTournament("Test - Live ongoing tournament")
        c.waitUntil(timeoutMillis = 10_000) { c.onAllNodes(selectedTab("Me")).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun aTournamentThePlayerDoesNotPlayOpensOnInfo() = e2e {
        home(E2eAccounts.STRANGER)
        c.openTournament("Test - Live ongoing tournament")
        c.waitUntil(timeoutMillis = 10_000) { c.onAllNodes(selectedTab("Info")).fetchSemanticsNodes().isNotEmpty() }
        c.waitForText("Schedule")
    }

    private fun selectedTab(name: String) = hasText(name, ignoreCase = true) and isSelected()

    @Test
    fun seatedPlayerSeesTheTournament() = e2e {
        home(E2eAccounts.SEATED)
        c.scrollListTo("Test - Live ongoing tournament")
    }

    @Test
    fun waitingPlayerSeesTheTournament() = e2e {
        home(E2eAccounts.WAITING)
        c.scrollListTo("Test - Live ongoing tournament")
    }

    @Test
    fun playerWithAFinishedTableSeesTheTournament() = e2e {
        home(E2eAccounts.DONE)
        c.scrollListTo("Test - Live ongoing tournament")
    }

    @Test
    fun playerDoesNotSeeOtherTournaments() = e2e {
        home(E2eAccounts.PLAYER)
        // Mine has the tournaments of the player: the one in play and the team one that the player played.
        c.scrollListTo("Test - Live ongoing tournament")
        c.assertNoText("Test - Minimum 16 players")
    }

    /** The theme is chosen in the profile, which opens from the Profile button of the top bar. */
    @Test
    fun themeChoiceInTheProfileChangesTheTheme() = e2e {
        home(E2eAccounts.PLAYER)
        c.clickButton("Profile")
        c.waitForText("Theme")
        // The theme buttons show their name next to the icon. Dark first, so the test does not depend on the theme that
        // the device had.
        val dark = hasText("Dark") and hasClickAction()
        val light = hasText("Light") and hasClickAction()
        c.waitUntil(timeoutMillis = 5_000) { c.onAllNodes(light).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(dark).onLast().performClick()
        c.onAllNodes(dark).onLast().assertIsSelected()
        c.onAllNodes(light).onLast().assertIsNotSelected()
        c.onAllNodes(light).onLast().performClick()
        c.onAllNodes(light).onLast().assertIsSelected()
        c.onAllNodes(dark).onLast().assertIsNotSelected()
    }

    /**
     * The Logout button is in the profile. The public tournament list stays on screen, without the data of the
     * account, and the top bar shows the Sign in button again, which opens the sign-in form.
     */
    @Test
    fun signOutReturnsToSignIn() = e2e {
        home(E2eAccounts.PLAYER)
        // The ribbon of an own tournament (20-nov, a ribbon since 2026-12-09): Playing while it is in play, Played once it
        // ends. It draws the word in capitals; screen readers get it as it is written.
        c.waitForAnyText("Playing", "Played")
        c.clickButton("Profile")
        c.clickButton("Logout")
        c.waitForText("Do you want to sign out?")
        c.clickButton("Yes, sign out")
        c.waitForText("Sign in")
        c.waitForNoText("Profile")
        c.waitForNoText("Mine")
        c.waitForNoText("Playing")
        c.waitForNoText("Played")
        c.scrollListTo("Test - Live ongoing tournament")
        c.openSignIn()
        c.waitForText("Password")
    }

    @Test
    fun statisticsShortcutOpensPlayerStatistics() = e2e {
        home(E2eAccounts.PLAYER)
        c.clickButton("Stats")
        c.waitForText("Stats")
    }
}
