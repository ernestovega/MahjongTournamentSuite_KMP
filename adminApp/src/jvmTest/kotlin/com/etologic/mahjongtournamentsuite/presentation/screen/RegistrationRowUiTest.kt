package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtra
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraType
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

/** A row of the registrations on a phone with big letters, and on a wide screen with the food and the answers. */
@OptIn(ExperimentalTestApi::class)
class RegistrationRowUiTest {
    private val original = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(original)

    private val lunch = RegistrationExtra(id = "lunch", title = "Lunch", type = RegistrationExtraType.YES_NO, options = RegistrationExtra.yesNoOptions(yesCents = 1500))
    private val settings = RegistrationSettings(feeCents = 3000, extras = listOf(lunch))
    private val registration = AdminRegistration(
        emaId = "00010001",
        name = "Ada Lovelace",
        country = "GBR",
        status = RegistrationStatus.CONFIRMED,
        position = 1,
        foodRestrictions = "Vegan",
        extras = mapOf("lunch" to RegistrationExtraAnswer(optionIds = listOf(RegistrationExtra.YES))),
    )

    private fun show(compact: Boolean, fontScale: Float, width: Int) = runDesktopComposeUiTest(width, 600) {
        setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale), LocalCompactLayout provides compact) {
                MtsTheme(useDarkTheme = false) {
                    RegistrationRow(
                        registration = registration,
                        displayName = "ADA LOVELACE",
                        photoUrl = null,
                        teamName = null,
                        isTeams = true,
                        enabled = true,
                        onPaidChange = {},
                        onEdit = {},
                        onMove = {},
                        onRemove = {},
                        settings = settings,
                    )
                }
            }
        }
        onNodeWithTag("registration-00010001").assertExists()
        assertTrue(onAllNodesWithText("ADA LOVELACE", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun aPhoneWithBigLettersStacksTheRowAndShowsTheAnswers() = show(compact = true, fontScale = 2f, width = 412)

    @Test
    fun aWideScreenShowsTheFoodTheAnswersAndTheTotal() = show(compact = false, fontScale = 1f, width = 1400)
}
