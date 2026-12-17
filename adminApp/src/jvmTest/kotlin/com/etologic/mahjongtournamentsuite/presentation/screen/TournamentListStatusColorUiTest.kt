package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The colors of the statuses of the list of tournaments, as in the player app: pink in play, blue ahead, green over. */
@OptIn(ExperimentalTestApi::class)
class TournamentListStatusColorUiTest {
    @Test
    fun aTournamentInPlayIsPinkAndAFinishedOneGreen() = runComposeUiTest {
        val colors = mutableMapOf<TournamentListStatus, Color>()
        var tertiary = Color.Unspecified
        var primary = Color.Unspecified
        setContent {
            MtsTheme(useDarkTheme = false) {
                tertiary = MaterialTheme.colorScheme.tertiary
                primary = MaterialTheme.colorScheme.primary
                TournamentListStatus.entries.forEach { colors[it] = it.color() }
            }
        }
        waitForIdle()
        assertEquals(tertiary, colors[TournamentListStatus.IN_PROGRESS])
        assertEquals(primary, colors[TournamentListStatus.FINISHED])
        assertEquals(colors[TournamentListStatus.UPCOMING], colors[TournamentListStatus.REGISTRATION])
    }
}
