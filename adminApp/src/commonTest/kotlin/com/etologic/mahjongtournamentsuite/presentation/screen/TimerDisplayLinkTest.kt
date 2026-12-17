package com.etologic.mahjongtournamentsuite.presentation.screen

import kotlinx.serialization.json.Json
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The link between Timer control and its projections (Ernesto, 2026-11-30). */
class TimerDisplayLinkTest {
    private val json = Json

    @BeforeTest
    @AfterTest
    fun forget() = TimerDisplayLink.reset()

    @Test
    fun theTimerWithoutATournamentHasAKeyOfItsOwn() {
        assertEquals("t1", timerKey("t1"))
        assertEquals(INDEPENDENT_TIMER_KEY, timerKey(null))
    }

    @Test
    fun theControlCountsTheProjectionsThatOpenAndClose() {
        assertFalse(TimerDisplayLink.projectionOpen("t1"))
        TimerDisplayLink.opened("t1", "a")
        TimerDisplayLink.opened("t1", "b")
        assertTrue(TimerDisplayLink.projectionOpen("t1"))
        assertFalse(TimerDisplayLink.projectionOpen("t2"))
        TimerDisplayLink.closed("t1", "a")
        assertTrue(TimerDisplayLink.projectionOpen("t1"), "one projection is still open")
        TimerDisplayLink.closed("t1", "b")
        assertFalse(TimerDisplayLink.projectionOpen("t1"))
    }

    @Test
    fun theProjectionsTakeWhatTheControlSets() {
        assertNull(TimerDisplayLink.control("t1"))
        TimerDisplayLink.updateControl("t1") { it.copy(roundId = 2, dark = true) }
        TimerDisplayLink.updateControl("t1") { it.copy(showEmaLogo = false) }
        assertEquals(TimerDisplayControl(roundId = 2, dark = true, showEmaLogo = false), TimerDisplayLink.control("t1"))
    }

    @Test
    fun anotherTabTellsItsControlAndItsProjections() {
        val control = TimerDisplayControl(roundId = 3, clocks = listOf(SharedRoundClock(3, 1_000)), serverOffsetMs = 20)
        TimerDisplayLink.receive(json.encodeToString(TimerDisplayMessage("t1", control = control)))
        TimerDisplayLink.receive(json.encodeToString(TimerDisplayMessage("t1", open = true, projectionId = "p")))
        assertEquals(control, TimerDisplayLink.control("t1"))
        assertTrue(TimerDisplayLink.projectionOpen("t1"))

        TimerDisplayLink.receive(json.encodeToString(TimerDisplayMessage("t1", closed = true, projectionId = "p")))
        assertFalse(TimerDisplayLink.projectionOpen("t1"))
    }

    @Test
    fun betweenTabsAHelloForgetsTheProjectionsOfOtherTabsButNotItsOwn() {
        TimerDisplayLink.receive(json.encodeToString(TimerDisplayMessage("t1", open = true, projectionId = "other")))
        TimerDisplayLink.hello("t1", betweenTabs = true)
        assertFalse(TimerDisplayLink.projectionOpen("t1"), "a tab that closed without saying so no longer counts")

        TimerDisplayLink.opened("t1", "mine")
        TimerDisplayLink.hello("t1", betweenTabs = true)
        assertTrue(TimerDisplayLink.projectionOpen("t1"))
    }

    @Test
    fun aHelloOfAnotherWindowIsAnsweredWithoutLosingWhatThisOneHolds() {
        TimerDisplayLink.updateControl("t1") { it.copy(roundId = 2) }
        TimerDisplayLink.opened("t1", "mine")
        TimerDisplayLink.receive(json.encodeToString(TimerDisplayMessage("t1", hello = true)))
        assertEquals(2, TimerDisplayLink.control("t1")?.roundId)
        assertTrue(TimerDisplayLink.projectionOpen("t1"))
    }

    @Test
    fun aCoOrganizerLogoHidesAndShowsAgain() {
        val hidden = TimerDisplayControl().withCoOrganizerLogo("org-b", show = false)
        assertEquals(setOf("org-b"), hidden.hiddenCoOrganizerLogos)
        assertEquals(emptySet(), hidden.withCoOrganizerLogo("org-b", show = true).hiddenCoOrganizerLogos)
    }

    @Test
    fun theMessagesOfTheRankingAreNotTakenForTheTimer() {
        TimerDisplayLink.receive("""{"tournamentId":"t1","hello":true}""")
        TimerDisplayLink.receive("not json")
        assertNull(TimerDisplayLink.control("t1"))
        assertFalse(TimerDisplayLink.projectionOpen("t1"))
    }

    @Test
    fun aClockTravelsBetweenTheWindowsAsItIs() {
        val clock = SharedRoundClock(roundId = 2, startedAtMs = 10, pausedAtMs = 20, pausedMs = 3, adjustMs = -4)
        assertEquals(clock, clock.toRoundClock().shared())
    }
}
