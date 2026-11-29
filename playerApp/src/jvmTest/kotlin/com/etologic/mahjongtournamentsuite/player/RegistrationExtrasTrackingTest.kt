package com.etologic.mahjongtournamentsuite.player

import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryRegistrationAction
import kotlinx.coroutines.test.runTest
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals

/** The analytics of the own registration: a change of the extra options and a change of only the food restrictions. */
class RegistrationExtrasTrackingTest {
    private class Recorder : Telemetry {
        val events = mutableListOf<String>()
        override fun event(name: String, params: Map<String, Any>) {
            events += "$name:${params[TelemetryParam.ACTION]}"
        }
        override fun screen(name: String) = Unit
        override fun error(throwable: Throwable, area: String) = Unit
        override fun userProperty(name: String, value: String?) = Unit
        override val requiresConsent = false
        override fun hasConsent() = true
        override fun setConsent(granted: Boolean) = Unit
    }

    private val sent = mutableListOf<Any?>()

    private fun presenter(telemetry: Telemetry, answer: AppResult<OwnRegistration>) = PlayerRegistrationPresenter(
        repository = Proxy.newProxyInstance(RegistrationRepository::class.java.classLoader, arrayOf(RegistrationRepository::class.java)) { _, method, args ->
            check(method.name == "updateOwn") { method.name }
            sent += args[3]
            answer
        } as RegistrationRepository,
        authRepository = Proxy.newProxyInstance(AuthRepository::class.java.classLoader, arrayOf(AuthRepository::class.java)) { _, _, _ -> error("unused") } as AuthRepository,
        playerRepository = Proxy.newProxyInstance(PlayerRepository::class.java.classLoader, arrayOf(PlayerRepository::class.java)) { _, _, _ -> error("unused") } as PlayerRepository,
        telemetry = telemetry,
    )

    private val own = OwnRegistration("10990001", "ANA", "ES", RegistrationStatus.CONFIRMED, 1)

    @Test
    fun newAnswersCountAsExtrasUpdated() = runTest {
        val telemetry = Recorder()
        val answers = mapOf("lunch" to RegistrationExtraAnswer(listOf("no")))
        presenter(telemetry, AppResult.Success(own)).saveOwn("t1", "", consent = false, extras = answers)
        assertEquals(listOf<Any?>(answers), sent)
        assertEquals(listOf("${TelemetryEvent.REGISTRATION}:${TelemetryRegistrationAction.EXTRAS_UPDATED}"), telemetry.events)
    }

    @Test
    fun onlyTheFoodCountsAsFoodUpdatedAndKeepsTheAnswers() = runTest {
        val telemetry = Recorder()
        presenter(telemetry, AppResult.Success(own)).saveOwn("t1", "Vegan", consent = true)
        assertEquals(listOf<Any?>(null), sent, "no answers sent: the server keeps them")
        assertEquals(listOf("${TelemetryEvent.REGISTRATION}:${TelemetryRegistrationAction.FOOD_UPDATED}"), telemetry.events)
    }

    @Test
    fun aFailedSaveCountsNothing() = runTest {
        val telemetry = Recorder()
        presenter(telemetry, AppResult.Failure(AppError.Network)).saveOwn("t1", "", consent = false, extras = emptyMap())
        assertEquals(emptyList(), telemetry.events)
    }
}
