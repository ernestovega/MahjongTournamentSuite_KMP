package com.etologic.mahjongtournamentsuite.presentation.presenter

import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.FoodRestrictionsPlaces
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryProfileAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.track

/** What the profile dialog of both apps changes in the own account. Each change counts in the analytics. */
interface OwnProfileEditing {
    suspend fun updateAlias(alias: String): AppResult<UserProfile>

    suspend fun updatePhoto(contentType: String, bytes: ByteArray): AppResult<UserProfile>

    suspend fun removePhoto(): AppResult<UserProfile>

    /** Only a super admin may change the own EMA number (the server checks). */
    suspend fun updateOwnEmaId(emaId: String): AppResult<UserProfile>

    suspend fun setPublicPhoto(visible: Boolean): AppResult<UserProfile>

    /**
     * The food restrictions of the person: in its profile when [profile] is true (the next registration starts with
     * them) and in its registrations of the [tournaments] it picked.
     */
    suspend fun setFoodRestrictions(food: String, consent: Boolean, profile: Boolean = true, tournaments: List<String> = emptyList()): AppResult<UserProfile>

    /** The food restrictions of the profile and of the registrations of the person in tournaments that go on. */
    suspend fun foodRestrictionsPlaces(): AppResult<FoodRestrictionsPlaces>
}

/** The changes of the own account, the same for the admin app and the player app. */
class OwnProfileActions(private val authRepository: AuthRepository, private val telemetry: Telemetry) : OwnProfileEditing {
    override suspend fun updateAlias(alias: String): AppResult<UserProfile> = authRepository.updateAlias(alias).profileUpdated(telemetry, TelemetryProfileAction.ALIAS)

    override suspend fun updatePhoto(contentType: String, bytes: ByteArray): AppResult<UserProfile> = authRepository.updatePhoto(contentType, bytes)
        .profileUpdated(telemetry, TelemetryProfileAction.PHOTO_UPDATED)

    override suspend fun removePhoto(): AppResult<UserProfile> = authRepository.removePhoto().profileUpdated(telemetry, TelemetryProfileAction.PHOTO_REMOVED)

    override suspend fun updateOwnEmaId(emaId: String): AppResult<UserProfile> = authRepository.updateOwnEmaId(emaId).profileUpdated(telemetry, TelemetryProfileAction.EMA_ID)

    override suspend fun setPublicPhoto(visible: Boolean): AppResult<UserProfile> = authRepository.setPublicPhoto(visible)
        .profileUpdated(telemetry, if (visible) TelemetryProfileAction.PHOTO_SHOWN else TelemetryProfileAction.PHOTO_HIDDEN)

    override suspend fun setFoodRestrictions(food: String, consent: Boolean, profile: Boolean, tournaments: List<String>): AppResult<UserProfile> = authRepository.setFoodRestrictions(food, consent, profile, tournaments)
        .also { if (profile) it.profileUpdated(telemetry, TelemetryProfileAction.FOOD_UPDATED) }
        .also { if (tournaments.isNotEmpty()) it.profileUpdated(telemetry, TelemetryProfileAction.FOOD_COPIED) }

    override suspend fun foodRestrictionsPlaces(): AppResult<FoodRestrictionsPlaces> = authRepository.foodRestrictionsPlaces()
}

/** Counts a change of the own profile ([action]) when it worked. */
fun <T> AppResult<T>.profileUpdated(telemetry: Telemetry, action: String): AppResult<T> = track(telemetry, TelemetryEvent.PROFILE_UPDATED, mapOf(TelemetryParam.ACTION to action))
