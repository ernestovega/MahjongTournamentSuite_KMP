package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlinx.datetime.LocalDate
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.list_status_finished
import mahjongtournamentsuite.adminapp.generated.resources.list_status_in_progress
import mahjongtournamentsuite.adminapp.generated.resources.list_status_upcoming
import mahjongtournamentsuite.adminapp.generated.resources.reg_state_open
import org.jetbrains.compose.resources.StringResource

/**
 * Where a tournament is, for the tournament list of the management app: the list said the options of each tournament
 * but not whether it was in play, taking registrations or over (UX review, 5-dic-2026). The order is the order of the
 * list: what is in play first.
 */
internal enum class TournamentListStatus(val label: StringResource) {
    IN_PROGRESS(Res.string.list_status_in_progress),
    REGISTRATION(Res.string.reg_state_open),
    UPCOMING(Res.string.list_status_upcoming),
    FINISHED(Res.string.list_status_finished),
}

/** The status from the completed mark, the registrations and the dates. Null when the tournament has no dates. */
internal fun Tournament.listStatus(today: LocalDate): TournamentListStatus? {
    if (isCompleted) return TournamentListStatus.FINISHED
    if (inRegistration) return TournamentListStatus.REGISTRATION
    val start = eventStartDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val end = eventEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: start
    return when {
        start == null -> null
        today < start -> TournamentListStatus.UPCOMING
        end != null && today > end -> TournamentListStatus.FINISHED
        else -> TournamentListStatus.IN_PROGRESS
    }
}

/** The color of a status, as in the player app: pink in play, blue ahead, green over. */
@Composable
internal fun TournamentListStatus.color(): Color = when (this) {
    TournamentListStatus.IN_PROGRESS -> MaterialTheme.colorScheme.tertiary
    TournamentListStatus.REGISTRATION, TournamentListStatus.UPCOMING -> MtsTheme.colors.info
    TournamentListStatus.FINISHED -> MaterialTheme.colorScheme.primary
}

/**
 * The tournaments that match the search ([query], in the name, short name and city) and the chosen [statuses] (none
 * chosen: all), in play first, then the next ones from the soonest, then the finished ones from the latest.
 */
internal fun List<Tournament>.forAdminList(query: String, statuses: Set<TournamentListStatus>, today: LocalDate): List<Tournament> {
    val words = query.trim().lowercase().split(' ').filter { it.isNotEmpty() }
    val statusOf = associate { it.id to it.listStatus(today) }
    fun matches(tournament: Tournament): Boolean {
        if (statuses.isNotEmpty() && statusOf[tournament.id] !in statuses) return false
        val text = listOf(tournament.name, tournament.shortName, tournament.hostCity).joinToString(" ").lowercase()
        return words.all { it in text }
    }
    fun group(tournament: Tournament): Int = when (statusOf[tournament.id]) {
        TournamentListStatus.IN_PROGRESS -> 0
        TournamentListStatus.REGISTRATION, TournamentListStatus.UPCOMING -> 1
        TournamentListStatus.FINISHED -> 2
        null -> 3
    }
    return filter(::matches).sortedWith(
        compareBy<Tournament> { group(it) }
            // Ahead: the soonest first. Over: the latest first.
            .thenBy { if (group(it) == 1) it.eventStartDate.orEmpty() else "" }
            .thenByDescending { if (group(it) != 1) it.eventStartDate.orEmpty() else "" }
            .thenBy { it.name.lowercase() },
    )
}
