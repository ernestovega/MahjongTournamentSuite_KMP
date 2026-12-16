package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The hover of a card that opens something lights up its face only, not one pixel more around it, so the tile does not
 * look like it grows when the mouse goes over it (Ernesto, 2026-12-16). The table of the Player is checked the same way.
 */
@OptIn(ExperimentalTestApi::class)
class MtsCardHoverTest {
    private fun leakedPixels(density: Float, dark: Boolean, table: Boolean = false): Int {
        var leaks = 0
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(density)) {
                    MtsTheme(useDarkTheme = dark) {
                        Box(Modifier.testTag("page").background(MaterialTheme.colorScheme.surface).padding(7.dp)) {
                            if (table) {
                                MtsTableCard(onClick = {}, Modifier.width(161.dp).testTag("card")) { Spacer(Modifier.height(60.dp)) }
                            } else {
                                MtsCard(Modifier.size(width = 161.dp, height = 77.dp).testTag("card"), onClick = {}) {}
                            }
                        }
                    }
                }
            }
            val page = onNodeWithTag("page")
            val idle = page.captureToImage().toPixelMap()
            onNodeWithTag("card").performMouseInput { moveTo(center) }
            waitForIdle()
            val hovered = page.captureToImage().toPixelMap()
            // The hover still shows clearly on the face (on the wooden rim of a table).
            val faceRow = if (table) (9 * density).toInt() + 1 else idle.height / 3
            assertTrue(distance(idle[idle.width / 2, faceRow], hovered[idle.width / 2, faceRow]) >= 20, "density $density, dark $dark: the hover does not show")
            val face = idle[idle.width / 2, faceRow]
            // The flat colors around the face (the page, the body and the back of the tile): those found three pixels in
            // a row down the middle. An antialiased pixel of the edge, partly covered by the face, darkens with it.
            val column = (0 until idle.height).map { idle[idle.width / 2, it] }
            val flat = column.windowed(3).filter { (a, b, c) -> distance(a, b) <= 2 && distance(b, c) <= 2 }.map { it[1] }
                .filter { distance(it, face) >= 40 }
            // Across the straight edges only (a line down the middle and one across the face): the antialiased pixels of a
            // round corner change a little with the face.
            val line = (0 until idle.height).map { idle.width / 2 to it } + (0 until idle.width).map { it to faceRow }
            for ((x, y) in line) {
                val before = idle[x, y]
                // Only the pixels the face does not touch at all: they must stay as they were.
                if (flat.none { distance(it, before) == 0 } || (table && inside(x, y, idle.width, idle.height, density))) continue
                if (distance(before, hovered[x, y]) > 2) leaks++
            }
        }
        return leaks
    }

    /** Inside the rim of the table (7 dp of padding around it, a rim of 6 dp at least). */
    private fun inside(x: Int, y: Int, width: Int, height: Int, density: Float): Boolean {
        val margin = (12 * density).toInt()
        return x in margin until width - margin && y in margin until height - margin
    }

    private fun distance(a: Color, b: Color): Int = ((abs(a.red - b.red) + abs(a.green - b.green) + abs(a.blue - b.blue)) * 255).toInt()

    @Test
    fun theHoverStaysInsideTheFaceOfTheCard() {
        for (dark in listOf(false, true)) {
            for (density in listOf(1f, 1.5f, 2f, 2.625f, 3f)) {
                assertEquals(0, leakedPixels(density, dark), "density $density, dark $dark: the hover goes past the face of the card")
                assertEquals(0, leakedPixels(density, dark, table = true), "density $density, dark $dark: the hover goes past the table")
            }
        }
    }
}
