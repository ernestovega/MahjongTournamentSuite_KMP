package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.THEME_OPTIONS_LIST_TAG
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeSelector
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The layouts that change with a big system text (150 % and 200 %), for older players (Ernesto, 2026-12-09): a finished
 * table is one row per place on a phone, and the themes go one below the other when their words do not fit.
 */
@OptIn(ExperimentalTestApi::class)
class LargeTextLayoutsUiTest {
    private val original = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(original)

    private fun finished() = listOf("Ana", "Bea", "Carla", "Dora").mapIndexed { index, name ->
        SeatDisplay(
            name = name,
            score = listOf("40", "10", "-15", "-35")[index],
            points = listOf("4", "2", "1", "0")[index],
            slotId = index + 1,
            country = "ES",
        )
    }

    @Composable
    private fun WithText(fontScale: Float, width: Dp, content: @Composable () -> Unit) {
        MtsTheme(useDarkTheme = false) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                Box(Modifier.width(width)) { content() }
            }
        }
    }

    private fun podiumLayout(fontScale: Float, width: Dp): Pair<Int, Int> {
        var counts = 0 to 0
        runDesktopComposeUiTest {
            setContent {
                WithText(fontScale, width) {
                    TableSeatsView(finished(), handNumber = 16, centerLabel = "", showPoints = true, diffsAvailable = false)
                }
            }
            counts = onAllNodes(hasTestTag(PODIUM_TAG)).fetchSemanticsNodes().size to
                onAllNodes(hasTestTag(PODIUM_ROWS_TAG)).fetchSemanticsNodes().size
            listOf("ANA", "BEA", "CARLA", "DORA").forEach { onAllNodes(hasText(it, ignoreCase = true)).assertCountEquals(1) }
        }
        return counts
    }

    @Test
    fun aFinishedTableIsAPodiumWithTheNormalText() = assertEquals(1 to 0, podiumLayout(fontScale = 1f, width = 400.dp))

    @Test
    fun aFinishedTableIsOneRowPerPlaceOnAPhoneAt150And200() {
        assertEquals(0 to 1, podiumLayout(fontScale = 1.5f, width = 400.dp))
        assertEquals(0 to 1, podiumLayout(fontScale = 2f, width = 400.dp))
    }

    @Test
    fun aWideWindowKeepsThePodiumWithABigText() = assertEquals(1 to 0, podiumLayout(fontScale = 2f, width = 800.dp))

    private fun themeOptionsAsList(fontScale: Float): Pair<Boolean, ThemePreference> {
        var picked = ThemePreference.Light
        var asList = false
        runDesktopComposeUiTest {
            setContent {
                var preference by remember { mutableStateOf(ThemePreference.Light) }
                val controller = ThemeController(preference, false, {}, { chosen ->
                    preference = chosen
                    picked = chosen
                })
                CompositionLocalProvider(LocalThemeController provides controller) {
                    WithText(fontScale, 280.dp) { ThemeSelector() }
                }
            }
            asList = onAllNodes(hasTestTag(THEME_OPTIONS_LIST_TAG)).fetchSemanticsNodes().isNotEmpty()
            onNodeWithText("Dark").performClick()
            waitForIdle()
        }
        return asList to picked
    }

    @Test
    fun theThemesAreButtonsSideBySideWithTheNormalText() = assertEquals(false to ThemePreference.Dark, themeOptionsAsList(1f))

    @Test
    fun theThemesGoOneBelowTheOtherAt200AndStillPickATheme() = assertEquals(true to ThemePreference.Dark, themeOptionsAsList(2f))

    /** The lines of each option of an open menu, for a menu button in a window of [width]. */
    private fun menuLines(fontScale: Float, width: Dp): List<Int> {
        val labels = listOf("Players", "Biggest payouts", "Best table scores")
        var lines = emptyList<Int>()
        // The window of the test has the width, because the menu opens in a popup over the whole window.
        runDesktopComposeUiTest(width = width.value.toInt(), height = 800) {
            setContent {
                WithText(fontScale, width) {
                    val menu = rememberSelectMenuState()
                    LaunchedEffect(Unit) { menu.open() }
                    Box {
                        SelectMenu(menu, labels.map { SelectOption(it, it, leadingIcon = { Box(Modifier.size(20.dp.withTextScale())) }) }, "Players", {})
                    }
                }
            }
            waitForIdle()
            lines = labels.map { label ->
                val results = mutableListOf<TextLayoutResult>()
                onNodeWithText(label).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
                results.single().lineCount
            }
        }
        return lines
    }

    @Test
    fun withTwiceTheLettersAMenuGrowsSoEachOptionTakesOneLine() = assertEquals(listOf(1, 1, 1), menuLines(fontScale = 2f, width = 400.dp))

    @Test
    fun aMenuNeverGrowsPastTheWindowAndThenItsOptionsBreak() = assertTrue(menuLines(fontScale = 2f, width = 200.dp).last() > 1)
}
