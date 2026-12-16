package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.presentation.language.AppLanguage
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The language of each projection: its menu, and the message of another window that changes it. */
@OptIn(ExperimentalTestApi::class)
class ProjectionLanguageMenuUiTest {
    @BeforeTest
    @AfterTest
    fun forget() = ProjectionLanguages.reset()

    @Test
    fun theMenuChangesTheLanguageOfItsProjectionAndCloses() = runComposeUiTest {
        var closed = 0
        setContent { MtsTheme(useDarkTheme = false) { ProjectionLanguageMenu(Projection.RANKING, expanded = true, onDismiss = { closed++ }) } }
        onNodeWithTag("projection_language_ranking_es").performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        assertEquals(AppLanguage.Spanish, ProjectionLanguages.of(Projection.RANKING))
        assertEquals(AppLanguage.English, ProjectionLanguages.of(Projection.TIMER))
        assertEquals(1, closed)
    }

    @Test
    fun anotherWindowChangesTheLanguageAndAWrongMessageChangesNothing() {
        ProjectionLanguages.receive("""{"projectionLanguage":"timer","tag":"es"}""")
        assertEquals(AppLanguage.Spanish, ProjectionLanguages.of(Projection.TIMER))
        ProjectionLanguages.receive("""{"projectionLanguage":"nothing","tag":"en"}""")
        ProjectionLanguages.receive("not a message")
        assertEquals(AppLanguage.Spanish, ProjectionLanguages.of(Projection.TIMER))
        assertEquals(AppLanguage.English, ProjectionLanguages.of(Projection.QR))
    }
}
