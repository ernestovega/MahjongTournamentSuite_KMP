package com.etologic.mahjongtournamentsuite.presentation.components

import com.etologic.mahjongtournamentsuite.domain.model.FoodRegistration
import com.etologic.mahjongtournamentsuite.domain.model.FoodRestrictionsPlaces
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FoodScopeQuestionTest {
    private val here = FoodRegistration("here", "Here", "Vegan")
    private val other = FoodRegistration("other", "Other", "Vegan")

    @Test
    fun aRegistrationAsksAboutTheProfileOnlyWhenTheProfileSaysSomethingElse() {
        assertEquals(FoodScopeQuestion(true, emptyList()), FoodScopeQuestion.of(FoodRestrictionsPlaces("Vegan", listOf(here)), " Nuts ", "here"))
        // An empty profile takes them without asking: the first registration fills it.
        assertNull(FoodScopeQuestion.of(FoodRestrictionsPlaces("", listOf(here)), "Nuts", "here"))
        assertNull(FoodScopeQuestion.of(FoodRestrictionsPlaces("Nuts", emptyList()), "Nuts", "here"))
    }

    @Test
    fun theOtherRegistrationsThatSaySomethingElseAreOffered() {
        val places = FoodRestrictionsPlaces("Nuts", listOf(here, other, FoodRegistration("same", "Same", "Nuts")))
        assertEquals(FoodScopeQuestion(false, listOf(other)), FoodScopeQuestion.of(places, "Nuts", "here"))
        // From the profile the profile changes always, and every registration may change.
        assertEquals(FoodScopeQuestion(false, listOf(here, other)), FoodScopeQuestion.of(places, "Nuts", null))
        assertNull(FoodScopeQuestion.of(FoodRestrictionsPlaces("Vegan", listOf(here)), "Vegan", null))
    }
}
