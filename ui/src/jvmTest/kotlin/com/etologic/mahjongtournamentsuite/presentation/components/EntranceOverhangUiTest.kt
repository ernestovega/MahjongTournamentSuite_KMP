package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A card that enters with its screen keeps what sticks out of it, such as the ends of the corner ribbon of an own
 * tournament, while it fades in: they used to vanish and come back each time a tab opened (Ernesto, 16-dic-2026).
 */
@OptIn(ExperimentalTestApi::class)
class EntranceOverhangUiTest {
    @Test
    fun theEndsOfTheRibbonShowWhileTheCardFadesIn() = runComposeUiTest {
        mainClock.autoAdvance = false
        var density = 1f
        setContent {
            density = LocalDensity.current.density
            MtsTheme(useDarkTheme = false) {
                Box(Modifier.size(360.dp, 160.dp).background(Color.White).padding(24.dp)) {
                    EntranceScope {
                        Box(Modifier.entrance().fillMaxWidth()) {
                            Box(Modifier.fillMaxWidth().height(100.dp).background(Color.Gray))
                            Box(Modifier.matchParentSize()) { MtsCornerRibbon("Playing", Color.Magenta, Modifier.align(Alignment.TopEnd)) }
                        }
                    }
                }
            }
        }
        // Halfway through the entrance: the card is half faded in.
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(120)
        val image = onRoot().captureToImage().toAwtImage()
        // Just past the right edge of the card, where the lower end of the ribbon folds behind it.
        val x = ((360 - 24 + 3) * density).toInt()
        val pink = (0 until image.height).count { y ->
            val rgb = image.getRGB(x, y)
            val r = rgb shr 16 and 0xFF
            val g = rgb shr 8 and 0xFF
            val b = rgb and 0xFF
            r > 150 && b > 100 && g < 200 && r - g > 40
        }
        assertTrue(pink > 0, "the end of the ribbon past the right edge of the card is gone while the card fades in")
    }
}
