package com.etologic.mahjongtournamentsuite.presentation.language

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.language_label
import org.jetbrains.compose.resources.stringResource
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A projection reads its texts in its own language while the app keeps its own (Ernesto, 2026-11-29). It reaches an
 * internal part of Compose resources, so this test also tells when an update of the library breaks it.
 */
@OptIn(ExperimentalTestApi::class)
class ResourceLanguageTest {
    private val start = Locale.getDefault()

    @AfterTest
    fun restore() = Locale.setDefault(start)

    @Test
    fun aSubtreeShowsItsTextsInItsOwnLanguage() = runComposeUiTest {
        Locale.setDefault(Locale.ENGLISH)
        var projection by mutableStateOf(AppLanguage.Spanish)
        setContent {
            Column {
                Text("app: " + stringResource(Res.string.language_label))
                ProvideResourceLanguage(projection) { Text("projection: " + stringResource(Res.string.language_label)) }
            }
        }
        waitForIdle()
        assertEquals(1, onAllNodesWithText("app: Language").fetchSemanticsNodes().size)
        assertEquals(1, onAllNodesWithText("projection: Idioma").fetchSemanticsNodes().size)

        projection = AppLanguage.English
        waitForIdle()
        assertEquals(1, onAllNodesWithText("projection: Language").fetchSemanticsNodes().size)
    }
}
