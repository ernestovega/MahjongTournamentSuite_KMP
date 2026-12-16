package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.telemetry.NoTelemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEmaPick
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedScreen
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

private class PickRecorder : Telemetry by NoTelemetry {
    val picks = mutableListOf<Map<String, Any>>()

    override fun event(name: String, params: Map<String, Any>) {
        if (name == TelemetryEvent.EMA_PLAYER_PICKED) picks += params
    }
}

/** The shared EMA search counts each pick, by a tap or by Enter, with the open screen (Ernesto, 2026-12-02). */
@OptIn(ExperimentalTestApi::class)
class EmaPlayerSearchTrackingUiTest {
    private val telemetry = PickRecorder()
    private val ana = Player(emaId = "10990001", firstName = "Ana", lastName = "López", country = "ES")
    private val picked = mutableListOf<String>()

    private fun androidx.compose.ui.test.ComposeUiTest.show(query: String) = setContent {
        CompositionLocalProvider(LocalTelemetry provides telemetry) {
            MtsTheme(useDarkTheme = false) {
                TrackedScreen("Registrations") {
                    EmaPlayerSearchField(query = query, onQueryChange = {}, players = listOf(ana), onPick = { picked += it.emaId }, noMatchesText = "Nobody")
                }
            }
        }
    }

    @Test
    fun aTapOnASuggestionCountsSuggestion() = runComposeUiTest {
        show("ana")
        onNodeWithTag("ema-suggestion-10990001").performClick()

        assertEquals(listOf("10990001"), picked)
        assertEquals(listOf(mapOf<String, Any>(TelemetryParam.KIND to TelemetryEmaPick.SUGGESTION, TelemetryParam.SCREEN to "Registrations")), telemetry.picks)
    }

    @Test
    fun enterCountsEnter() = runComposeUiTest {
        show("lopez")
        onNodeWithTag("ema-search").requestFocus()
        onNodeWithTag("ema-search").performKeyInput { pressKey(Key.Enter) }

        assertEquals(listOf("10990001"), picked)
        assertEquals(listOf<Any?>(TelemetryEmaPick.ENTER), telemetry.picks.map { it[TelemetryParam.KIND] })
    }
}
