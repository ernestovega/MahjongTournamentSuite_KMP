package com.etologic.mahjongtournamentsuite.domain.model

/**
 * Where the food restrictions of a person are: its profile, which the next registration starts with, and each of its
 * registrations in a tournament that has not ended, which the organizer of that tournament reads. When the person
 * changes them it picks where (Ernesto, 2026-12-02).
 */
data class FoodRestrictionsPlaces(
    val foodRestrictions: String,
    val registrations: List<FoodRegistration>,
)

/** A registration of the person, with the food restrictions it keeps for its tournament. */
data class FoodRegistration(
    val tournamentId: String,
    val tournamentName: String,
    val foodRestrictions: String,
)
