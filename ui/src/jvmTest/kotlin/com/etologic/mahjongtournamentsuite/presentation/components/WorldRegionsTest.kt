package com.etologic.mahjongtournamentsuite.presentation.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The world and the continents of the organizations never pass for a country or for a guest. */
class WorldRegionsTest {

    @Test
    fun theRegionsAreTheWorldAndTheContinents() {
        assertEquals(listOf("WORLD", "AFRICA", "AMERICA", "ASIA", "EUROPE", "OCEANIA"), WorldRegions.map { it.code })
    }

    @Test
    fun aRegionCodeIsNoCountryCode() {
        val countryCodes = WorldCountries.flatMap { listOf(it.code, it.emaCode) }.toSet() + threeLetterCountryCodeToIso2.keys
        WorldRegions.forEach { region ->
            assertFalse(region.code in countryCodes, region.code)
            assertNull(normalizedFlagCountryCode(region.code), region.code)
            assertFalse(isGuestCountryCode(region.code), region.code)
        }
    }

    @Test
    fun aRegionIsFoundByItsCodeInAnyCase() {
        assertEquals("EUROPE", worldRegionOf(" europe ")?.code)
        assertTrue(isWorldRegionCode("World"))
        assertFalse(isWorldRegionCode("ES"))
        assertFalse(isWorldRegionCode("EU"))
        assertFalse(isWorldRegionCode(""))
        assertFalse(isWorldRegionCode(null))
    }
}
