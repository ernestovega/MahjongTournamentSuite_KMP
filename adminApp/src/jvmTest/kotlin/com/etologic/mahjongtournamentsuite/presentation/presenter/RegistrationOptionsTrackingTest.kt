package com.etologic.mahjongtournamentsuite.presentation.presenter

import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationOptions
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationOptionsResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.usecase.DrawTournamentScheduleUseCase
import kotlinx.coroutines.test.runTest
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals

/** The analytics of the fee and the extra options: what the organizer did, and the emails about a new option. */
class RegistrationOptionsTrackingTest {
    private class Recorder : Telemetry {
        val actions = mutableListOf<String>()
        override fun event(name: String, params: Map<String, Any>) {
            actions += "${params[TelemetryParam.ACTION]}:${params[TelemetryParam.OUTCOME]}"
        }
        override fun screen(name: String) = Unit
        override fun error(throwable: Throwable, area: String) = Unit
        override fun userProperty(name: String, value: String?) = Unit
        override val requiresConsent = false
        override fun hasConsent() = true
        override fun setConsent(granted: Boolean) = Unit
    }

    private fun presenter(telemetry: Telemetry, answer: AppResult<RegistrationOptionsResult>) = RegistrationsPresenter(
        repository = Proxy.newProxyInstance(RegistrationRepository::class.java.classLoader, arrayOf(RegistrationRepository::class.java)) { _, _, _ -> answer } as RegistrationRepository,
        playerRepository = Proxy.newProxyInstance(PlayerRepository::class.java.classLoader, arrayOf(PlayerRepository::class.java)) { _, _, _ -> error("unused") } as PlayerRepository,
        generateSchedule = DrawTournamentScheduleUseCase(),
        logger = Logger.withTag("test"),
        telemetry = telemetry,
    )

    @Test
    fun aNewOptionThatEmailedThePeopleCountsTheEmailsToo() = runTest {
        val telemetry = Recorder()
        presenter(telemetry, AppResult.Success(RegistrationOptionsResult(RegistrationSettings(), notified = 12)))
            .saveOptions("t1", RegistrationOptions(notify = true), TelemetryAction.REGISTRATION_EXTRA_ADDED)
        assertEquals(listOf("${TelemetryAction.REGISTRATION_EXTRA_ADDED}:ok", "${TelemetryAction.REGISTRATION_EXTRAS_NOTIFIED}:ok"), telemetry.actions)
    }

    @Test
    fun withoutEmailsOnlyTheChangeCounts() = runTest {
        val telemetry = Recorder()
        presenter(telemetry, AppResult.Success(RegistrationOptionsResult(RegistrationSettings(), notified = 0)))
            .saveOptions("t1", RegistrationOptions(feeCents = 5000), TelemetryAction.REGISTRATION_FEE_UPDATED)
        assertEquals(listOf("${TelemetryAction.REGISTRATION_FEE_UPDATED}:ok"), telemetry.actions)
    }

    @Test
    fun aFailedSaveCountsAsFailedAndSendsNoEmails() = runTest {
        val telemetry = Recorder()
        presenter(telemetry, AppResult.Failure(AppError.Network)).saveOptions("t1", RegistrationOptions(), TelemetryAction.REGISTRATION_EXTRA_REMOVED)
        assertEquals(listOf("${TelemetryAction.REGISTRATION_EXTRA_REMOVED}:failed"), telemetry.actions)
    }
}
