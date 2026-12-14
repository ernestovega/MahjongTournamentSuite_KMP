package com.etologic.mahjongtournamentsuite.presentation

import kotlinx.serialization.Serializable

@Serializable
data object SplashRoute

@Serializable
data object SignInRoute

/** The "Need help?" form of the sign-in. [email] is the email that the sign-in had, to fill the form. */
@Serializable
data class SupportRoute(val email: String = "")

@Serializable
data object TournamentsRoute

@Serializable
data object PlayerBaseRoute

/** The clubs and federations that organize the tournaments. Every staff account opens it from the tournaments. */
@Serializable
data object OrganizationsRoute

/**
 * [openPlayers] opens the players over the tournament as soon as the tournament shows: a new tournament, or one with
 * open slots, opens on its players. Opening both screens at once would leave the tournament without a lifecycle, and the
 * navigation library fails when it removes a screen like that (when the app closes).
 */
@Serializable
data class TournamentRoute(
    val tournamentId: String,
    val openPlayers: Boolean = false,
)

/** The registrations of a tournament before its draw. See docs/registrations.md. */
@Serializable
data class RegistrationsRoute(
    val tournamentId: String,
)

/**
 * The change of the number of players of a tournament (docs/player-count-change.md): before the first hand, or during
 * the tournament, when people leave. [started] is true when the screen that opens it already knows that a table has
 * data; the screen reads the tables again anyway.
 */
@Serializable
data class PlayerCountRoute(
    val tournamentId: String,
    val started: Boolean = false,
)

/**
 * [editUid] opens the edit form of that account at once (the players screen). [openUid] opens only its details (the
 * page of an organization).
 */
@Serializable
data class UsersRoute(
    val editUid: String? = null,
    val openUid: String? = null,
)

/** The standard roles and the custom ones. Only super admins open it, from the accounts screen. */
@Serializable
data object RolesRoute

@Serializable
data class PlayersRoute(
    val tournamentId: String,
)

@Serializable
data class TeamsRoute(
    val tournamentId: String,
)

/**
 * The statistics screen. [scope] is the name of a `StatisticsScope`. The other values give its context.
 * [emaId] preselects the person of the "all tournaments" scope.
 */
@Serializable
data class StatisticsRoute(
    val scope: String,
    val tournamentId: String? = null,
    val roundId: Int? = null,
    val tableId: Int? = null,
    val slotId: Int? = null,
    val emaId: String? = null,
)

/** The error log of the apps. Only administrators can open it. */
@Serializable
data object ErrorsRoute

/**
 * Who wrote what and when in the database. Only administrators can open it.
 * [tournamentId] opens it with the tournament filter on that tournament; null shows all tournaments.
 */
/**
 * Round control of a tournament, the plan B of the Timer. [round] is the round it opens at: the round in play, or the
 * next one to play.
 */
@Serializable
data class RoundControlRoute(val tournamentId: String, val round: Int = 1)

/**
 * Runs the projected Timer from the main window (Ernesto, 2026-11-30): the room sees only the clock. [tournamentId] null
 * is the Timer without a tournament. [round] is the round it opens at.
 */
@Serializable
data class TimerControlRoute(val tournamentId: String? = null, val round: Int = 1)

/** Runs the projected ranking of a tournament from the main window: the room sees only the ranking. */
@Serializable
data class RankingControlRoute(val tournamentId: String)

/** Runs the projected QR of a tournament: its theme, its language and its windows (Ernesto, 2026-11-30). */
@Serializable
data class TableQrControlRoute(val tournamentId: String)

@Serializable
data class ActivityRoute(val tournamentId: String? = null)

/** The catalog of the design system. It is in no menu: administrators open it from their profile. */
@Serializable
data object DesignSystemRoute
