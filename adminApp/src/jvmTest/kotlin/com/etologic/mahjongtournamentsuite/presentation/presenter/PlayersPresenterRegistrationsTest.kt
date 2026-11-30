package com.etologic.mahjongtournamentsuite.presentation.presenter

import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationUpdate
import com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository
import com.etologic.mahjongtournamentsuite.presentation.screen.FakePlayerAccountRepository
import com.etologic.mahjongtournamentsuite.presentation.screen.FakePlayerRepository
import com.etologic.mahjongtournamentsuite.presentation.screen.FakeTournamentRepository
import kotlinx.coroutines.test.runTest
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** The tournament players screen reads the payments of the registrations and edits the teams through its presenter. */
class PlayersPresenterRegistrationsTest {
    private val list = AdminRegistrations(
        settings = RegistrationSettings(),
        isTeams = false,
        drawPending = false,
        registrations = listOf(AdminRegistration(emaId = "1", name = "Ana", country = "ES", status = RegistrationStatus.CONFIRMED, position = 1)),
        teams = emptyList(),
    )

    private fun registrations(calls: MutableList<Any?>): RegistrationRepository = Proxy.newProxyInstance(
        RegistrationRepository::class.java.classLoader,
        arrayOf(RegistrationRepository::class.java),
    ) { _, method, args ->
        calls += method.name
        when (method.name) {
            "loadAdminList" -> AppResult.Success(list)
            "adminUpdate" -> {
                calls += args[2]
                AppResult.Success(list.registrations.single().copy(paid = (args[2] as RegistrationUpdate).paid == true))
            }
            else -> AppResult.Failure(AppError.Unexpected("unused"))
        }
    } as RegistrationRepository

    private val tournaments = FakeTournamentRepository()
    private val logger = Logger.withTag("test")

    @Test
    fun withRegistrationsItLoadsThemAndMarksAPayment() = runTest {
        val calls = mutableListOf<Any?>()
        val presenter = PlayersPresenter(tournaments, FakePlayerRepository(), FakePlayerAccountRepository(), logger, registrationRepository = registrations(calls))
        assertEquals(list, assertIs<AppResult.Success<AdminRegistrations>>(presenter.loadRegistrations("t1")).value)
        assertEquals(true, assertIs<AppResult.Success<AdminRegistration>>(presenter.setPaid("t1", "1", true)).value.paid)
        assertEquals<List<Any?>>(listOf("loadAdminList", "adminUpdate", RegistrationUpdate(paid = true)), calls)
    }

    @Test
    fun withoutRegistrationsThereIsNothingToLoadOrMark() = runTest {
        val presenter = PlayersPresenter(tournaments, FakePlayerRepository(), FakePlayerAccountRepository(), logger)
        assertNull(presenter.loadRegistrations("t1"))
        assertIs<AppResult.Failure>(presenter.setPaid("t1", "1", true) as AppResult<*>)
    }

    @Test
    fun itSavesTheNameAndThePlayersOfATeam() = runTest {
        tournaments.writesSucceed = true
        val presenter = PlayersPresenter(tournaments, FakePlayerRepository(), FakePlayerAccountRepository(), logger)
        assertIs<AppResult.Success<Unit>>(presenter.updateTeam("t1", 2, "Red", listOf("1", null)))
        assertEquals(listOf("team 2 Red [1, null]"), tournaments.writes)
    }
}
