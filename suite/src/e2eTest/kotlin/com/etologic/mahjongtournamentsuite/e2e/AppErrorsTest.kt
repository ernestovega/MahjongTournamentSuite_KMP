@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The App errors screen of the Super Admin: the problems that the apps report, grouped, with their filters and the
 * details of one problem. The test sends its own reports to the local backend and empties the log before and after.
 */
class AppErrorsTest : AdminE2eTest() {
    @BeforeTest
    fun twoProblems() = onlyWithBackend {
        E2eApi.clearErrors()
        E2eApi.reportError("admin", "desktop", "crash", "IllegalStateException", "The admin broke")
        E2eApi.reportError("player", "android", "handled", "IOException", "The player lost the network")
    }

    @AfterTest
    fun emptyTheLog() = onlyWithBackend { E2eApi.clearErrors() }

    private fun openErrors() {
        start(E2eAccounts.ADMIN)
        c.clickButton("DEV")
        c.clickButton("App errors")
        c.waitForText("IllegalStateException", substring = true)
    }

    @Test
    fun theLogShowsEveryProblem() = e2e {
        openErrors()
        c.waitForText("IOException", substring = true)
        c.waitForText("2 of 2 problems")
        listOf("Problems", "Occurrences", "Crashes", "Last error").forEach { c.waitForText(it) }
    }

    /** Opens the page of the filters, presses [chips] and shows the [shown] problems that match. */
    private fun filter(vararg chips: String, shown: Int) {
        // With filters on, the button says how many: "Filters 1".
        c.onAllNodes(androidx.compose.ui.test.hasText("Filters", substring = true) and androidx.compose.ui.test.hasClickAction()).onFirst().performClick()
        c.waitForText("Show", substring = true)
        // The rows behind the page have the same words: the chips are the last ones.
        chips.forEach { c.clickLastButton(it) }
        c.clickButton("Show $shown")
        c.waitForText("$shown of 2 problems")
    }

    @Test
    fun theFiltersOfAppPlatformAndTypeNarrowTheList() = e2e {
        openErrors()
        filter("Player app", shown = 1)
        c.waitForNoText("IllegalStateException", substring = true)
        c.waitForText("IOException", substring = true)
        filter("All apps", "Desktop", shown = 1)
        c.waitForNoText("IOException", substring = true)
        c.waitForText("IllegalStateException", substring = true)
        filter("All platforms", "Handled", shown = 1)
        c.waitForText("IOException", substring = true)
        filter("Crash", shown = 1)
        c.waitForText("IllegalStateException", substring = true)
    }

    @Test
    fun filtersThatMatchNothingSaySo() = e2e {
        openErrors()
        filter("Web", shown = 0)
        c.waitForText("No problem matches these filters.")
    }

    @Test
    fun theOrderAndThePeriodKeepTheProblems() = e2e {
        openErrors()
        filter("Most frequent", "Last 24 hours", "Production only", shown = 2)
        c.waitForText("IllegalStateException", substring = true)
        c.waitForText("IOException", substring = true)
    }

    @Test
    fun theSearchFindsAProblemByItsMessage() = e2e {
        openErrors()
        c.field("Search").performTextInputText("admin broke")
        c.waitForText("1 of 2 problems")
        c.waitForNoText("IOException", substring = true)
    }

    @Test
    fun aProblemOpensItsStackTraceAndReports() = e2e {
        openErrors()
        c.clickButton("IllegalStateException")
        c.waitForText("Stack trace")
        c.waitForText("Newest reports")
        c.waitForText("e2e.Frame.one", substring = true)
        c.clickButton("Copy stack trace")
        c.clickButton("Close")
        c.waitForNoText("Stack trace")
    }

    @Test
    fun reloadReadsTheNewReports() = e2e {
        openErrors()
        E2eApi.reportError("admin", "web", "crash", "NullPointerException", "A new one")
        c.clickButton("Reload")
        c.waitForText("NullPointerException", substring = true)
    }
}
