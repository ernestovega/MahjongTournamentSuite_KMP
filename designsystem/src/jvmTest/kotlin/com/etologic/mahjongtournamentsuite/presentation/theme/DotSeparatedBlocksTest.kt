package com.etologic.mahjongtournamentsuite.presentation.theme

import com.etologic.mahjongtournamentsuite.presentation.components.dotSeparatedBlocks
import kotlin.test.Test
import kotlin.test.assertEquals

/** A line of blocks separated by " · " folds between whole blocks, each keeping its dot at the end (16-dic-2026). */
class DotSeparatedBlocksTest {
    @Test
    fun eachBlockButTheLastKeepsItsDot() {
        assertEquals(listOf("20 players ·", "12 countries"), dotSeparatedBlocks("20 players · 12 countries"))
    }

    @Test
    fun aTextWithoutDotsIsOneBlock() {
        assertEquals(listOf("Super Admin"), dotSeparatedBlocks("Super Admin"))
    }
}
