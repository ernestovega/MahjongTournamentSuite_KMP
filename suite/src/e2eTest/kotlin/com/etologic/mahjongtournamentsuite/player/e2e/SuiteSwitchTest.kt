@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.player.e2e

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import com.etologic.mahjongtournamentsuite.e2e.E2eAccounts
import com.etologic.mahjongtournamentsuite.e2e.E2ePlatform
import com.etologic.mahjongtournamentsuite.e2e.pressBack
import com.etologic.mahjongtournamentsuite.e2e.tap
import com.etologic.mahjongtournamentsuite.e2e.waitForText
import kotlin.test.Test

/**
 * The one app of the suite holds the player part and the admin part. These tests switch between them on a phone.
 * The sign-out in the admin part, which goes back to the player part, is in SignInTest of the admin tests (tablet).
 */
class SuiteSwitchTest : PlayerE2eTest() {
    private companion object {
        /** The Edit button of a tournament: only the admin part has it. */
        const val ADMIN_LIST = "Edit Test - Live ongoing tournament"
    }

    /**
     * Presses Manager app in the first menu of the top bar. The hidden top bar button is also in the tree with the same
     * label: the item of the open menu is the last one. The list can still be loading and close the menu: it opens again.
     */
    private fun openManagerApp() {
        val item = c.onAllNodes(hasText("Manager app") and hasClickAction())
        c.waitUntil(timeoutMillis = 30_000) {
            if (item.fetchSemanticsNodes().isEmpty()) {
                c.clickButton("Menu")
                E2ePlatform.sleep(1_000)
            }
            item.fetchSemanticsNodes().isNotEmpty()
        }
        item.onLast().tap()
    }

    @Test
    fun adminChoosesManagementAfterTheSignIn() = e2e {
        app.launch()
        c.signIn(E2eAccounts.ADMIN)
        c.waitForText("What do you want to open?")
        c.clickButton("Manager app")
        // The admin part opens with the same session, without a second sign-in.
        c.waitForText(ADMIN_LIST)
        c.waitForText("Test - Live ongoing tournament")
    }

    @Test
    fun managementButtonOpensTheAdminPartAndBackReturns() = e2e {
        // The admin plays in no tournament: the list opens on All, where the live tournament can be far down.
        start(E2eAccounts.ADMIN, ready = "Menu")
        // On a phone the buttons at the start of the top bar (Profile, Manager app) are in the first menu.
        openManagerApp()
        c.waitForText(ADMIN_LIST)
        // Back on the first screen of the admin part returns to the player part. The desktop has no back of the system.
        if (!E2ePlatform.hasSystemBack) return@e2e
        c.pressBack()
        c.waitForText("Manager app")
        c.assertNoText(ADMIN_LIST)
    }

    @Test
    fun playerViewButtonReturnsToThePlayerPart() = e2e {
        // The admin plays in no tournament: the list opens on All, where the live tournament can be far down.
        start(E2eAccounts.ADMIN, ready = "Menu")
        // On a phone the buttons at the start of the top bar (Profile, Manager app) are in the first menu.
        openManagerApp()
        c.waitForText(ADMIN_LIST)
        // On a phone the buttons at the start of the top bar are in the first menu.
        c.clickButton("Menu")
        c.clickButton("Player app")
        c.waitForText("Manager app")
        c.assertNoText(ADMIN_LIST)
    }

    @Test
    fun playerHasNoManagementButton() = e2e {
        start(E2eAccounts.PLAYER, ready = "Mine")
        c.assertNoText("Manager app")
    }
}
