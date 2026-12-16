package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtra
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraOption
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraType
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The form of the extra options of a registration, its summary and its total, shared by both apps. */
@OptIn(ExperimentalTestApi::class)
class RegistrationExtrasFormUiTest {
    private val original = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(original)

    private val lunch = RegistrationExtra("lunch", "Lunch", type = RegistrationExtraType.YES_NO, options = RegistrationExtra.yesNoOptions(noCents = -1500), required = true)
    private val days = RegistrationExtra(
        "days",
        "Days",
        type = RegistrationExtraType.MANY,
        options = listOf(RegistrationExtraOption("sat", "Saturday", 1000), RegistrationExtraOption("sun", "Sunday", 1250)),
        changeUntil = "2099-04-20",
    )
    private val note = RegistrationExtra("note", "Note", description = "Anything to tell us", type = RegistrationExtraType.TEXT)
    private val fields = listOf(lunch, days, note)

    @Test
    fun theAnswersChangeAndTheTotalFollowsThem() = runComposeUiTest {
        var answers by mutableStateOf(mapOf<String, RegistrationExtraAnswer>())
        setContent {
            MtsTheme(useDarkTheme = false) {
                Column {
                    RegistrationExtrasForm(fields, answers, { answers = it }, currency = "EUR")
                    RegistrationExtrasTotal(6000, "EUR", fields, answers)
                }
            }
        }
        onNodeWithText("Required").assertExists()
        onNodeWithText("Anything to tell us").assertExists()
        onNodeWithText("No (−\u00A015\u00A0€)").assertExists()
        onNodeWithTag("extra-lunch-no").performClick()
        onNodeWithTag("extra-days-sun").performClick()
        onNodeWithTag("extra-days-sat").performClick()
        onNode(hasTestTag("extra-note-text") and hasSetTextAction()).performTextInput("Late")
        waitForIdle()
        // The choices keep the order of the options, whatever the order of the taps.
        assertEquals(
            mapOf("lunch" to RegistrationExtraAnswer(listOf("no")), "days" to RegistrationExtraAnswer(listOf("sat", "sun")), "note" to RegistrationExtraAnswer(text = "Late")),
            answers,
        )
        onNode(hasText("67.50 €") and hasAnyAncestor(hasTestTag("extras-form-total"))).assertExists()

        onNodeWithTag("extra-days-sat").performClick()
        waitForIdle()
        assertEquals(listOf("sun"), answers["days"]?.optionIds)
    }

    @Test
    fun aClosedQuestionShowsItsAnswerWithoutAChange() = runComposeUiTest {
        setContent {
            MtsTheme(useDarkTheme = false) {
                RegistrationExtrasForm(fields, mapOf("lunch" to RegistrationExtraAnswer(listOf("yes"))), {}, currency = "EUR", lockedIds = setOf("lunch"))
            }
        }
        onNodeWithTag("extra-lunch-no").assertIsNotEnabled()
        onNodeWithText("It can no longer be changed.").assertExists()
        onNodeWithText("You can change it until", substring = true).assertExists()
    }

    @Test
    fun theSummaryShowsTheFeeThePricesTheAnswersAndTheTotal() = runComposeUiTest {
        setContent {
            MtsTheme(useDarkTheme = false) {
                RegistrationExtrasSummary(
                    feeCents = 6000,
                    currency = "GBP",
                    fields = fields,
                    answers = mapOf("lunch" to RegistrationExtraAnswer(listOf("yes")), "days" to RegistrationExtraAnswer(listOf("sat")), "note" to RegistrationExtraAnswer(text = "Late")),
                )
            }
        }
        onNodeWithText("Registration").assertExists()
        onNodeWithText("£60").assertExists()
        onNodeWithText("Yes").assertExists()
        onNodeWithText("Days").assertExists()
        onNodeWithText("Saturday").assertExists()
        onNodeWithText("+ £10").assertExists()
        onNodeWithText("Late").assertExists()
        onNode(hasText("£70") and hasAnyAncestor(hasTestTag("extras-total"))).assertExists()
    }

    @Test
    fun withoutFeeAndAnswersTheSummaryIsEmpty() = runComposeUiTest {
        setContent { MtsTheme(useDarkTheme = false) { RegistrationExtrasSummary(feeCents = null, currency = "EUR", fields = fields, answers = emptyMap()) } }
        onNodeWithTag("extras-total").assertDoesNotExist()
        onNodeWithText("Registration").assertDoesNotExist()
    }
}
