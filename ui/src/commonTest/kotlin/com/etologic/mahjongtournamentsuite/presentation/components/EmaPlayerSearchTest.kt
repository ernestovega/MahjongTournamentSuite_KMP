package com.etologic.mahjongtournamentsuite.presentation.components

import com.etologic.mahjongtournamentsuite.domain.model.Player
import kotlin.test.Test
import kotlin.test.assertEquals

class EmaPlayerSearchTest {
    private val ana = Player(emaId = "01000001", firstName = "Ána", lastName = "López", country = "ESP")
    private val ben = Player(emaId = "02000002", firstName = "Ben", lastName = "Smith", country = "GBR")
    private val anabel = Player(emaId = "01000003", firstName = "Anabel", lastName = "Smith", country = "ESP")
    private val players = listOf(ana, ben, anabel)

    @Test
    fun anEmptyQuerySuggestsNobody() {
        assertEquals(emptyList(), searchEmaPlayers(players, ""))
        assertEquals(emptyList(), searchEmaPlayers(players, "   "))
    }

    @Test
    fun everyWordMustMatchTheNameOrTheNumberIgnoringCaseAndAccents() {
        assertEquals(listOf(ana, anabel), searchEmaPlayers(players, "ana"))
        assertEquals(listOf(ana), searchEmaPlayers(players, "LOPEZ ana"))
        assertEquals(listOf(anabel), searchEmaPlayers(players, "smith ana"))
        assertEquals(listOf(ben), searchEmaPlayers(players, "02000"))
        assertEquals(emptyList(), searchEmaPlayers(players, "ana 0200"))
    }

    @Test
    fun theSuggestionsStopAtTheLimit() {
        val many = (1..20).map { Player(emaId = "0100" + it.toString().padStart(4, '0'), firstName = "Ana", lastName = "$it") }
        assertEquals(EMA_SEARCH_MAX_SUGGESTIONS, searchEmaPlayers(many, "ana").size)
        assertEquals(3, searchEmaPlayers(many, "ana", limit = 3).size)
    }
}
