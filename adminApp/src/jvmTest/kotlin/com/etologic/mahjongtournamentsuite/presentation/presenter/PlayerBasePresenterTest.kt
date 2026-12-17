package com.etologic.mahjongtournamentsuite.presentation.presenter

import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerDeleteFailure
import com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerDeleteOutcome
import com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerDeleteResult
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.presentation.screen.FakeTournamentRepository
import kotlinx.coroutines.test.runTest
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** A delete of many EMA players goes in requests of 50: one that fails after others went through does not hide them. */
class PlayerBasePresenterTest {
    private fun players(failFromRequest: Int, requests: MutableList<List<String>>): PlayerRepository = Proxy.newProxyInstance(
        PlayerRepository::class.java.classLoader,
        arrayOf(PlayerRepository::class.java),
    ) { _, method, args ->
        if (method.name != "deleteEmaPlayers") return@newProxyInstance AppResult.Failure(AppError.Unexpected("unused"))
        @Suppress("UNCHECKED_CAST")
        val chunk = args[0] as List<String>
        requests += chunk
        if (requests.size >= failFromRequest) {
            AppResult.Failure(AppError.Network)
        } else {
            AppResult.Success(chunk.map { EmaPlayerDeleteResult(it, EmaPlayerDeleteOutcome.DELETED) })
        }
    } as PlayerRepository

    private val ids = (1..60).map { "1000%04d".format(it) }

    @Test
    fun aRequestThatFailsAfterAnotherShowsItsPlayersAsFailed() = runTest {
        val requests = mutableListOf<List<String>>()
        val result = PlayerBasePresenter(players(failFromRequest = 2, requests), FakeTournamentRepository()).deleteEmaPlayers(ids)
        val results = assertIs<AppResult.Success<List<EmaPlayerDeleteResult>>>(result).value
        assertEquals(listOf(50, 10), requests.map { it.size })
        assertEquals(50, results.count { it.outcome == EmaPlayerDeleteOutcome.DELETED })
        assertEquals(List(10) { EmaPlayerDeleteFailure.UNKNOWN }, results.filter { it.outcome == EmaPlayerDeleteOutcome.FAILED }.map { it.reason })
    }

    @Test
    fun aFirstRequestThatFailsGivesTheError() = runTest {
        val result = PlayerBasePresenter(players(failFromRequest = 1, mutableListOf()), FakeTournamentRepository()).deleteEmaPlayers(ids)
        assertEquals(AppError.Network, assertIs<AppResult.Failure>(result).error)
    }
}
