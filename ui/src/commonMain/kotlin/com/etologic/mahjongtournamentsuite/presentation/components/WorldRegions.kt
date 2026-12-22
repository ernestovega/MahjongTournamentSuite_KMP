package com.etologic.mahjongtournamentsuite.presentation.components

import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.icon_globe
import mahjongtournamentsuite.ui.generated.resources.icon_globe_americas
import mahjongtournamentsuite.ui.generated.resources.icon_globe_asia_australia
import mahjongtournamentsuite.ui.generated.resources.icon_globe_europe_africa
import mahjongtournamentsuite.ui.generated.resources.region_africa
import mahjongtournamentsuite.ui.generated.resources.region_america
import mahjongtournamentsuite.ui.generated.resources.region_asia
import mahjongtournamentsuite.ui.generated.resources.region_europe
import mahjongtournamentsuite.ui.generated.resources.region_oceania
import mahjongtournamentsuite.ui.generated.resources.region_world
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/**
 * A place bigger than a country: the whole world or a continent. Only an organization can have one instead of a
 * country, as the EMA (Europe) or the World Mahjong Organization (World) (Ernesto, 2026-12-22). Players and the host
 * country of a tournament keep real countries. The code is a whole word, so it never matches a country code.
 */
data class WorldRegion(val code: String, val name: StringResource, val icon: DrawableResource)

/** The world first, then the continents, each with the Twemoji globe that shows it. */
val WorldRegions: List<WorldRegion> = listOf(
    WorldRegion("WORLD", Res.string.region_world, Res.drawable.icon_globe),
    WorldRegion("AFRICA", Res.string.region_africa, Res.drawable.icon_globe_europe_africa),
    WorldRegion("AMERICA", Res.string.region_america, Res.drawable.icon_globe_americas),
    WorldRegion("ASIA", Res.string.region_asia, Res.drawable.icon_globe_asia_australia),
    WorldRegion("EUROPE", Res.string.region_europe, Res.drawable.icon_globe_europe_africa),
    WorldRegion("OCEANIA", Res.string.region_oceania, Res.drawable.icon_globe_asia_australia),
)

/** The region of a code (WORLD, EUROPE...), or null when the code is a country or nothing. */
fun worldRegionOf(code: String?): WorldRegion? {
    val normalized = code?.trim()?.uppercase() ?: return null
    return WorldRegions.firstOrNull { it.code == normalized }
}

/** True when the code is the world or a continent and not a country. */
fun isWorldRegionCode(code: String?): Boolean = worldRegionOf(code) != null
