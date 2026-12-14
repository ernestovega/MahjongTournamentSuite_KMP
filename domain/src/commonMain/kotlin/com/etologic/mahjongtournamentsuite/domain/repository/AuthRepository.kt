package com.etologic.mahjongtournamentsuite.domain.repository

import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.AuthSession
import com.etologic.mahjongtournamentsuite.domain.model.FoodRestrictionsPlaces
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import com.etologic.mahjongtournamentsuite.domain.model.SavedCredentials

interface AuthRepository {
    suspend fun currentSession(): AuthSession?

    suspend fun signIn(
        email: String,
        password: String,
    ): AppResult<AuthSession>

    suspend fun requestPasswordReset(email: String): AppResult<Unit>

    suspend fun savedCredentials(): SavedCredentials?

    suspend fun clearSavedCredentials()

    suspend fun refreshSession(): AppResult<AuthSession>

    suspend fun signOut()

    suspend fun getMe(refreshMode: RefreshMode = RefreshMode.IF_CHANGED): AppResult<UserProfile>

    /** Changes the alias of the signed-in account. Returns the profile with the new alias. */
    suspend fun updateAlias(alias: String): AppResult<UserProfile>

    /** Sets the own photo of the signed-in account. Returns the profile with the new photo. */
    suspend fun updatePhoto(contentType: String, bytes: ByteArray): AppResult<UserProfile>

    /** Removes the own photo. The photo of the EMA player of the account is the photo again. */
    suspend fun removePhoto(): AppResult<UserProfile>

    /** Shows or hides the photo of the signed-in person in rankings, statistics and registrations. */
    suspend fun setPublicPhoto(visible: Boolean): AppResult<UserProfile>

    /** Changes the EMA number of the signed-in account. Only a super admin may (the server checks). */
    suspend fun updateOwnEmaId(emaId: String): AppResult<UserProfile>

    /**
     * The food restrictions of the profile of the signed-in account, and of each of its registrations in a tournament
     * that has not ended: when the person changes them, it picks where.
     */
    suspend fun foodRestrictionsPlaces(): AppResult<FoodRestrictionsPlaces>

    /**
     * Changes the food restrictions of the signed-in account: in its profile when [profile] is true (the next
     * registration starts with them), and in its registrations of the [tournaments]. A text needs the [consent] of the
     * person, because it can tell about health. An empty text removes them.
     */
    suspend fun setFoodRestrictions(foodRestrictions: String, consent: Boolean, profile: Boolean, tournaments: List<String>): AppResult<UserProfile>

    /**
     * Deletes the signed-in account for good: the sign-in, the email, the alias and the own photo. The EMA player and
     * the results stay. On success the session ends on this device.
     */
    suspend fun deleteAccount(): AppResult<Unit>
}
