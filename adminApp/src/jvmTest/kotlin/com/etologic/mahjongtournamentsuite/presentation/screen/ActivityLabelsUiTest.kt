package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** An origin or an action that the app does not know yet shows as the server wrote it, not as an empty line. */
@OptIn(ExperimentalTestApi::class)
class ActivityLabelsUiTest {
    @Test
    fun anUnknownOriginAndAnUnknownActionShowAsTheyCame() = runComposeUiTest {
        var origin = ""
        var action = ""
        setContent {
            MtsTheme(useDarkTheme = false) {
                origin = originLabel("import-script")
                action = actionLabel("tournament.archive")
            }
        }
        waitForIdle()
        assertEquals("import-script", origin)
        assertEquals("tournament.archive", action)
    }
}
