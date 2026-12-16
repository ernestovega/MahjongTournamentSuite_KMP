package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.etologic.mahjongtournamentsuite.domain.telemetry.NoTelemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedScreen
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

private class CopyRecorder : Telemetry by NoTelemetry {
    val copies = mutableListOf<Map<String, Any>>()

    override fun event(name: String, params: Map<String, Any>) {
        if (name == TelemetryEvent.VALUE_COPIED) copies += params
    }
}

/** A tap on a version or an ID copies it and says so in a short notice at the bottom (Ernesto, 2026-12-01). */
@OptIn(ExperimentalTestApi::class)
class CopyOnClickUiTest {
    private val clipboard = mutableListOf<String>()
    private val telemetry = CopyRecorder()

    private fun ComposeUiTest.show(content: @Composable () -> Unit) = setContent {
        CompositionLocalProvider(
            LocalClipboardWriter provides ClipboardWriter { clipboard += it },
            LocalTelemetry provides telemetry,
        ) {
            MtsTheme(useDarkTheme = false) {
                TrackedScreen("Tournament") { content() }
            }
        }
    }

    @Test
    fun aTapCopiesTheValueAndShowsTheNoticeForTwoSeconds() = runComposeUiTest {
        show { CopyableText("Results r123 · checked 15:30:12", kind = CopiedValue.DATA_REVISION, value = "r123") }

        onNodeWithText("Results r123 · checked 15:30:12").performClick()

        assertEquals(listOf("r123"), clipboard)
        onNodeWithTag(CopiedNoticeTag).assertExists()
        onNodeWithText("Copied: r123").assertExists()
        assertEquals(listOf(mapOf<String, Any>(TelemetryParam.KIND to "data_revision", TelemetryParam.SCREEN to "Tournament")), telemetry.copies)

        mainClock.advanceTimeBy(CopiedNoticeDuration.inWholeMilliseconds + 100)
        onNodeWithTag(CopiedNoticeTag).assertDoesNotExist()
    }

    @Test
    fun aSecondTapCopiesAgainAndKeepsTheNoticeTwoMoreSeconds() = runComposeUiTest {
        show { CopyableText("v1.0.414", kind = CopiedValue.APP_VERSION, value = "1.0.414") }
        onNodeWithText("v1.0.414").performClick()
        mainClock.advanceTimeBy(1_500)
        onNodeWithText("v1.0.414").performClick()
        mainClock.advanceTimeBy(1_500)

        onNodeWithText("Copied: 1.0.414").assertExists()
        assertEquals(listOf("1.0.414", "1.0.414"), clipboard)
        mainClock.advanceTimeBy(1_000)
        onNodeWithTag(CopiedNoticeTag).assertDoesNotExist()
    }

    @Test
    fun enterCopiesFromTheKeyboard() = runComposeUiTest {
        show { CopyableText("Report ID: abc-42", kind = CopiedValue.REPORT_ID, value = "abc-42") }
        val node = onNodeWithText("Report ID: abc-42")
        node.requestFocus()
        node.performKeyInput { pressKey(Key.Enter) }

        assertEquals(listOf("abc-42"), clipboard)
        onNodeWithText("Copied: abc-42").assertExists()
    }

    @Test
    fun theClickSaysWhatItDoesForScreenReaders() = runComposeUiTest {
        show { CopyableText("v2.3.4", kind = CopiedValue.APP_VERSION, value = "2.3.4") }
        onNodeWithText("v2.3.4").assertHasClickAction()
            .assert(SemanticsMatcher("click label is Copy") { it.config.getOrElseNullable(SemanticsActions.OnClick) { null }?.label == "Copy" })
    }

    @Test
    fun aBlankValueShowsTheTextWithoutAClick() = runComposeUiTest {
        show { CopyableText("Results · checked 15:30:12", kind = CopiedValue.DATA_REVISION, value = "") }
        onNodeWithText("Results · checked 15:30:12").assertHasNoClickAction().performClick()
        assertEquals(emptyList(), clipboard)
        onNodeWithTag(CopiedNoticeTag).assertDoesNotExist()
    }

    @Test
    fun theNoticeShowsOverADialog() = runComposeUiTest {
        show {
            AlertDialog(onDismissRequest = {}, confirmButton = {}, text = { AppVersionLabelFor("1.0.414") })
        }
        onNodeWithText("v1.0.414").performClick()
        assertEquals(listOf("1.0.414"), clipboard)
        onNodeWithText("Copied: 1.0.414").assertExists()
    }

    @Test
    fun theAppVersionCopiesOnlyTheNumber() = runComposeUiTest {
        show { AppVersionLabelFor("3.1.7") }
        onNodeWithText("v3.1.7").performClick()
        assertEquals(listOf("3.1.7"), clipboard)
        assertEquals("app_version", telemetry.copies.single()[TelemetryParam.KIND])
    }

    @Test
    fun theMenuNoteCopiesItsValue() = runComposeUiTest {
        show { AppTopBarMenuNote("Results r9 · checked 10:00:00", copyValue = "r9") }
        onNodeWithText("Results r9 · checked 10:00:00").performClick()
        assertEquals(listOf("r9"), clipboard)
    }

    @Test
    fun theNoticeGoesCenteredAtTheBottomOfTheWindow() {
        val position = BottomCenterOfWindow(bottomMargin = 50).calculatePosition(
            anchorBounds = IntRect(0, 0, 10, 10),
            windowSize = IntSize(400, 800),
            layoutDirection = LayoutDirection.Ltr,
            popupContentSize = IntSize(200, 40),
        )
        assertEquals(IntOffset(100, 710), position)
        val tooWide = BottomCenterOfWindow(bottomMargin = 50).calculatePosition(
            anchorBounds = IntRect(0, 0, 10, 10),
            windowSize = IntSize(100, 30),
            layoutDirection = LayoutDirection.Ltr,
            popupContentSize = IntSize(200, 40),
        )
        assertEquals(IntOffset(0, 0), tooWide)
    }

    @Composable
    private fun AppVersionLabelFor(version: String) {
        CompositionLocalProvider(LocalAppVersion provides version) { AppVersionLabel() }
    }
}
