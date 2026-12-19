package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtra
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraOption
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraType
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.LocalPressTimeSource
import com.etologic.mahjongtournamentsuite.presentation.scrollToAndClick
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/** The extra options of the registrations in the screen of the organizers: the list with its counts, and the dialog. */
@OptIn(ExperimentalTestApi::class)
class RegistrationExtrasUiTest {
    private val clock = TestTimeSource()
    private val original = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(original)

    private val dinner = RegistrationExtra("dinner", "Gala dinner", type = RegistrationExtraType.YES_NO, options = RegistrationExtra.yesNoOptions(yesCents = 3500))
    private val menu = RegistrationExtra(
        "menu",
        "Menu",
        type = RegistrationExtraType.ONE,
        options = listOf(RegistrationExtraOption("meat", "Meat"), RegistrationExtraOption("fish", "Fish")),
        dependsOn = "dinner",
    )
    private val settings = RegistrationSettings(feeCents = 6000, extras = listOf(dinner, menu))

    private fun person(emaId: String, status: RegistrationStatus, vararg answers: Pair<String, String>) = AdminRegistration(
        emaId = emaId,
        name = "P$emaId",
        country = "ES",
        status = status,
        position = 1,
        extras = answers.associate { (field, option) -> field to RegistrationExtraAnswer(listOf(option)) },
    )

    private fun ComposeUiTest.tapTag(tag: String) {
        clock += 1.seconds
        onNode(hasTestTag(tag)).scrollToAndClick()
        waitForIdle()
    }

    private fun ComposeUiTest.tap(text: String) {
        clock += 1.seconds
        onAllNodes(hasText(text) and hasClickAction()).onLast().performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    @Test
    fun aQuestionWithManyAnswersSaysSoWithItsPrices() = runComposeUiTest {
        val shirts = RegistrationExtra(
            "shirts",
            "Shirts",
            type = RegistrationExtraType.MANY,
            options = listOf(RegistrationExtraOption("s", "Small", 1000), RegistrationExtraOption("l", "Large")),
        )
        val data = AdminRegistrations(settings.copy(extras = listOf(shirts)), isTeams = false, drawPending = true, registrations = emptyList(), teams = emptyList())
        setContent {
            MtsTheme(useDarkTheme = false) {
                RegistrationExtrasPanel(data, canConfigure = true, busy = false, onAdd = {}, onEdit = {}, onMove = { _, _ -> }, onRemove = {})
            }
        }
        waitForIdle()
        onAllNodes(hasText("Small", substring = true) and hasText("Large", substring = true)).onFirst().assertExists()
    }

    @Test
    fun theListCountsTheAnswersOfThePeopleWithAPlaceOrWaiting() = runComposeUiTest {
        val removed = mutableListOf<String>()
        val moved = mutableListOf<Pair<String, Int>>()
        val data = AdminRegistrations(
            settings,
            isTeams = false,
            drawPending = true,
            registrations = listOf(
                person("1", RegistrationStatus.CONFIRMED, "dinner" to "yes", "menu" to "fish"),
                person("2", RegistrationStatus.WAITING, "dinner" to "no", "menu" to "meat"),
                // A pending email does not count yet.
                person("3", RegistrationStatus.PENDING, "dinner" to "yes"),
            ),
            teams = emptyList(),
        )
        setContent {
            CompositionLocalProvider(LocalPressTimeSource provides clock) {
                MtsTheme(useDarkTheme = false) {
                    RegistrationExtrasPanel(data, canConfigure = true, busy = false, onAdd = {}, onEdit = {}, onMove = { field, by -> moved += field.id to by }, onRemove = { removed += it.id })
                }
            }
        }
        waitForIdle()
        onNode(hasTestTag("registration-extra-counts-dinner")).assertTextContains("Yes 1 · No 1")
        // The menu of a "no" is hidden: only the person who goes to the dinner counts.
        onNode(hasTestTag("registration-extra-counts-menu")).assertTextContains("Meat 0 · Fish 1")

        tapTag("registration-extra-menu-menu")
        tap("Move up")
        assertEquals(listOf("menu" to -1), moved)
        tapTag("registration-extra-menu-dinner")
        tapTag("registration-extra-remove-dinner")
        assertEquals(listOf("dinner"), removed)
    }

    /**
     * What the questions are for is in the tooltip of the title, not on the screen, and without questions there is no
     * empty card; a viewer who cannot add any sees no section at all.
     */
    @Test
    fun withoutQuestionsTheOrganizerReadsWhatTheyAreForInTheTooltip() = runComposeUiTest {
        val data = AdminRegistrations(settings.copy(extras = emptyList()), isTeams = false, drawPending = true, registrations = emptyList(), teams = emptyList())
        var canConfigure by mutableStateOf(true)
        setContent { MtsTheme(useDarkTheme = false) { RegistrationExtrasPanel(data, canConfigure, busy = false, onAdd = {}, onEdit = {}, onMove = { _, _ -> }, onRemove = {}) } }
        val explanation = "Ask what you need when people register"
        onNodeWithText(explanation, substring = true).assertDoesNotExist()
        onNodeWithContentDescription("More information").performTouchInput { down(center) }
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        onNodeWithText(explanation, substring = true).assertExists()
        onNodeWithContentDescription("More information").performTouchInput { up() }
        canConfigure = false
        waitForIdle()
        onNode(hasTestTag("registration-extras")).assertDoesNotExist()
    }

    @Test
    fun aNewYesOrNoQuestionTakesItsPricesAndTellsThePeople() = runComposeUiTest {
        val saved = mutableListOf<Pair<RegistrationExtra, Boolean>>()
        setContent {
            CompositionLocalProvider(LocalPressTimeSource provides clock) {
                MtsTheme(useDarkTheme = false) {
                    RegistrationExtraDialog(null, fields = settings.extras, feeCents = 6000, currency = "EUR", hasPeople = true, onSave = { field, notify -> saved += field to notify }, onDismiss = {})
                }
            }
        }
        waitForIdle()
        onNode(hasTestTag("registration-extra-save")).assertIsNotEnabled()
        onNode(hasTestTag("registration-extra-title") and hasSetTextAction()).performTextReplacement("Lunch")
        onNode(hasTestTag("registration-extra-price-no") and hasSetTextAction()).performTextReplacement("-15")
        onNode(hasTestTag("registration-extra-save")).assertIsEnabled()
        tapTag("registration-extra-save")

        val (field, notify) = saved.single()
        assertEquals("Lunch", field.title)
        assertEquals(RegistrationExtraType.YES_NO, field.type)
        assertEquals(RegistrationExtra.yesNoOptions(noCents = -1500), field.options)
        assertEquals(true, notify, "a new option tells the people already registered, unless the organizer turns it off")
    }

    @Test
    fun aListOfOptionsNeedsTheirNames() = runComposeUiTest {
        val saved = mutableListOf<RegistrationExtra>()
        setContent {
            CompositionLocalProvider(LocalPressTimeSource provides clock) {
                MtsTheme(useDarkTheme = false) {
                    RegistrationExtraDialog(null, fields = emptyList(), feeCents = null, currency = "EUR", hasPeople = false, onSave = { field, _ -> saved += field }, onDismiss = {})
                }
            }
        }
        waitForIdle()
        onNode(hasTestTag("registration-extra-title") and hasSetTextAction()).performTextReplacement("Days of lunch")
        tapTag("registration-extra-type-MANY")
        onNode(hasTestTag("registration-extra-option-0") and hasSetTextAction()).performTextReplacement("Saturday")
        onNode(hasTestTag("registration-extra-save")).assertIsNotEnabled()
        onNode(hasTestTag("registration-extra-option-1") and hasSetTextAction()).performTextReplacement("Sunday")
        onNode(hasTestTag("registration-extra-option-price-1") and hasSetTextAction()).performTextReplacement("12,5")
        tapTag("registration-extra-save")

        val field = saved.single()
        assertEquals(RegistrationExtraType.MANY, field.type)
        assertEquals(listOf("Saturday" to 0L, "Sunday" to 1250L), field.options.map { it.label to it.priceCents })
        assertEquals(2, field.options.map { it.id }.distinct().size)
    }

    @Test
    fun onAPhoneTheTypeIsChosenFromAMenu() = runComposeUiTest {
        val saved = mutableListOf<RegistrationExtra>()
        setContent {
            CompositionLocalProvider(LocalPressTimeSource provides clock, LocalCompactLayout provides true) {
                MtsTheme(useDarkTheme = false) {
                    RegistrationExtraDialog(null, fields = emptyList(), feeCents = null, currency = "EUR", hasPeople = false, onSave = { field, _ -> saved += field }, onDismiss = {})
                }
            }
        }
        waitForIdle()
        onNode(hasTestTag("registration-extra-type-TEXT")).assertDoesNotExist()
        onNode(hasTestTag("registration-extra-title") and hasSetTextAction()).performTextReplacement("Arrival")
        onNode(hasTestTag("registration-extra-type")).scrollToAndClick()
        waitForIdle()
        onNode(hasText("Text") and hasClickAction()).scrollToAndClick()
        waitForIdle()
        tapTag("registration-extra-save")

        assertEquals(RegistrationExtraType.TEXT, saved.single().type)
    }

    @Test
    fun theOrganizerChangesTheAnswersOfAPersonAfterTheDraw() = runComposeUiTest {
        var extras: Map<String, RegistrationExtraAnswer>? = null
        val registration = person("1", RegistrationStatus.CONFIRMED, "dinner" to "no").copy(email = "p1@example.test")
        setContent {
            CompositionLocalProvider(LocalPressTimeSource provides clock) {
                MtsTheme(useDarkTheme = false) {
                    RegistrationEditDialog(
                        title = "Change the registration",
                        registration = registration,
                        registry = emptyList(),
                        isTeams = true,
                        teamName = "Dragons",
                        onSave = { _, _, _, _, _, _, answers -> extras = answers },
                        onDismiss = {},
                        settings = settings,
                        afterDraw = true,
                    )
                }
            }
        }
        waitForIdle()
        // After the draw the team is not there to change.
        assertEquals(0, onAllNodes(hasText("Team (optional)")).fetchSemanticsNodes().size)
        tapTag("extra-dinner-yes")
        tapTag("extra-menu-fish")
        onNode(hasText("95 €")).assertExists()
        tap("Save")
        assertEquals(mapOf("dinner" to RegistrationExtraAnswer(listOf("yes")), "menu" to RegistrationExtraAnswer(listOf("fish"))), extras)
    }
}
