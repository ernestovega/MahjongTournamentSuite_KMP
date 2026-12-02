package com.etologic.mahjongtournamentsuite.player

import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository
import com.etologic.mahjongtournamentsuite.domain.telemetry.NoTelemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryRegistrationAction
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals

/** The form asks to sign in when the EMA number has an account (Ernesto, 2026-12-01): pressing Sign in is counted. */
class RegistrationSignInTrackingTest {
    private class Recorder : Telemetry by NoTelemetry {
        val events = mutableListOf<Pair<String, Map<String, Any>>>()
        override fun event(name: String, params: Map<String, Any>) {
            events += name to params
        }
    }

    private inline fun <reified T : Any> unused(): T = Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ -> error("unused: ${method.name}") } as T

    @Test
    fun signInFromTheFormCountsSignInAsked() {
        val telemetry = Recorder()
        val presenter = PlayerRegistrationPresenter(repository = unused<RegistrationRepository>(), authRepository = unused<AuthRepository>(), playerRepository = unused<PlayerRepository>(), telemetry = telemetry)

        presenter.signInAsked()

        assertEquals(
            listOf(TelemetryEvent.REGISTRATION to mapOf<String, Any>(TelemetryParam.ACTION to TelemetryRegistrationAction.SIGN_IN_ASKED)),
            telemetry.events,
        )
    }
}
