package com.etologic.mahjongtournamentsuite.presentation.util

import com.etologic.mahjongtournamentsuite.presentation.util.TeamNames.areSimilarTeamNames
import com.etologic.mahjongtournamentsuite.presentation.util.TeamNames.teamNameKey
import com.etologic.mahjongtournamentsuite.presentation.util.TeamNames.teamNameSuggestions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TeamNamesTest {
    @Test
    fun theSameNameWithOtherCapitalsAccentsSpacesOrSignsHasTheSameKey() {
        assertEquals(teamNameKey("Red Dragons"), teamNameKey("  réd-DRAGONS! "))
    }

    @Test
    fun namesWithAnArticleMoreOrAFewTyposAreSimilar() {
        assertTrue(areSimilarTeamNames("Los Dragones Rojos", "dragones rojos"))
        assertTrue(areSimilarTeamNames("Dragones Rojos", "Dragones Rjos"))
        assertTrue(areSimilarTeamNames("The Red Dragons", "Red Dragon"))
        assertFalse(areSimilarTeamNames("Red Dragons", "Blue Winds"))
        assertFalse(areSimilarTeamNames("Ases", "Osos"))
    }

    @Test
    fun suggestsTheTeamsThatLookLikeWhatThePersonWrites() {
        val teams = listOf("Red Dragons", "Los Dragones Rojos", "Blue Winds", "Viento del Este")
        assertEquals(listOf("Los Dragones Rojos", "Red Dragons"), teamNameSuggestions("drag", teams))
        assertEquals(listOf("Red Dragons"), teamNameSuggestions("red dragos", teams))
        assertEquals(listOf("Viento del Este"), teamNameSuggestions("el viento", teams))
        assertEquals(listOf("Blue Winds"), teamNameSuggestions("winds", teams))
        assertEquals(emptyList(), teamNameSuggestions(" ", teams))
    }
}
