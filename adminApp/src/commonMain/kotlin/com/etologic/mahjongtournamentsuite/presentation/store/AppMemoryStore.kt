package com.etologic.mahjongtournamentsuite.presentation.store

import com.etologic.mahjongtournamentsuite.domain.model.AccountRequest
import com.etologic.mahjongtournamentsuite.domain.model.AdminStatus
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class AppMemoryStore {
    val profile = MutableStateFlow<UserProfile?>(null)
    val adminStatus = MutableStateFlow<AdminStatus?>(null)
    val tournaments = MutableStateFlow<List<Tournament>>(emptyList())
    val players = MutableStateFlow<List<Player>>(emptyList())

    /**
     * The last organizations and account requests that the Users screen read (null before the first read). They are not
     * cached by the repositories, so they show at once from here when the screen opens again.
     */
    val organizations = MutableStateFlow<List<Organization>?>(null)
    val accountRequests = MutableStateFlow<List<AccountRequest>?>(null)

    val tournamentPlayers = MutableStateFlow<Map<String, List<TournamentPlayer>>>(emptyMap())

    /** Signing out forgets what the account read, so the next account on this device does not see it. */
    fun clear() {
        profile.value = null
        adminStatus.value = null
        tournaments.value = emptyList()
        players.value = emptyList()
        organizations.value = null
        accountRequests.value = null
        tournamentPlayers.value = emptyMap()
    }

    fun upsertTournaments(items: List<Tournament>) {
        tournaments.value = items
    }

    fun upsertBasePlayers(items: List<Player>) {
        players.value = items
    }

    fun addTournament(item: Tournament) {
        tournaments.update { current ->
            val existingIndex = current.indexOfFirst { it.id == item.id }
            if (existingIndex >= 0) {
                current.toMutableList().also { it[existingIndex] = item }
            } else {
                current + item
            }
        }
    }

    fun renameTournament(tournamentId: String, name: String) {
        tournaments.update { current ->
            current.map { tournament ->
                if (tournament.id == tournamentId) tournament.copy(name = name) else tournament
            }
        }
    }

    fun updateTournament(item: Tournament) {
        tournaments.update { current ->
            current.map { tournament -> if (tournament.id == item.id) item else tournament }
        }
    }

    fun removeTournament(tournamentId: String) {
        tournaments.update { current -> current.filterNot { it.id == tournamentId } }
        tournamentPlayers.update { it - tournamentId }
    }

    fun upsertPlayers(
        tournamentId: String,
        players: List<TournamentPlayer>,
    ) {
        tournamentPlayers.update { it + (tournamentId to players) }
    }
}
