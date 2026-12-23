package com.etologic.mahjongtournamentsuite.data.backend.dto

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@Serializable
data class RegistrationSettingsDto(
    val status: String = "OPEN",
    val maxPlayers: Int? = null,
    val closesOn: String? = null,
    val slug: String = "",
    val confirmed: Int = 0,
    val waiting: Int = 0,
    val feeCents: Long? = null,
    val currency: String = "EUR",
    val extras: List<RegistrationExtraDto> = emptyList(),
    val includes: List<String> = emptyList(),
)

@Serializable
data class RegistrationExtraOptionDto(
    val id: String = "",
    val label: String = "",
    val priceCents: Long = 0,
)

@Serializable
data class RegistrationExtraDto(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    // The JSON of the app leaves out the values equal to their default: without this a text question went without its
    // type, and the server refused it.
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault
    val type: String = "TEXT",
    val options: List<RegistrationExtraOptionDto> = emptyList(),
    val defaultOptionIds: List<String> = emptyList(),
    val required: Boolean = false,
    val changeUntil: String? = null,
    val dependsOn: String? = null,
)

@Serializable
data class RegistrationExtraAnswerDto(
    val optionIds: List<String> = emptyList(),
    val text: String = "",
)

@Serializable
data class RegistrationOptionsRequestDto(
    val feeCents: Long? = null,
    val currency: String = "EUR",
    val extras: List<RegistrationExtraDto> = emptyList(),
    // Always sent: without it the server keeps the lines it has, so an emptied list must still go.
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault
    val includes: List<String> = emptyList(),
    val notify: Boolean = false,
)

@Serializable
data class RegistrationOptionsResultDto(
    val settings: RegistrationSettingsDto = RegistrationSettingsDto(),
    val notified: Int = 0,
)

@Serializable
data class PublicRegistrationDto(
    val emaId: String,
    val name: String = "",
    val country: String = "",
    val status: String = "CONFIRMED",
    val position: Int = 0,
    val teamId: String? = null,
    val photoUrl: String? = null,
    val emaPending: Boolean = false,
)

@Serializable
data class RegistrationTeamDto(
    val id: String,
    val name: String = "",
    /** Always empty: teams have no captain since 2026-12-23. The server still sends it for the apps before then. */
    val captainEmaId: String = "",
    val members: List<String> = emptyList(),
)

@Serializable
data class PublicRegistrationsDto(
    val settings: RegistrationSettingsDto = RegistrationSettingsDto(),
    val isTeams: Boolean = false,
    val registrations: List<PublicRegistrationDto> = emptyList(),
    val teams: List<RegistrationTeamDto> = emptyList(),
)

@Serializable
data class AdminRegistrationDto(
    val emaId: String,
    val name: String = "",
    val country: String = "",
    val status: String = "CONFIRMED",
    val position: Int = 0,
    val teamId: String? = null,
    val photoUrl: String? = null,
    val email: String = "",
    val paid: Boolean = false,
    val foodRestrictions: String = "",
    val source: String = "SELF",
    val registeredAt: String = "",
    val hasAccount: Boolean = false,
    val sharedEmail: Boolean = false,
    val problems: List<String> = emptyList(),
    val fileEmaId: String? = null,
    val extras: Map<String, RegistrationExtraAnswerDto> = emptyMap(),
)

@Serializable
data class AdminRegistrationsDto(
    val settings: RegistrationSettingsDto = RegistrationSettingsDto(),
    val isTeams: Boolean = false,
    val drawPending: Boolean = true,
    val publicLink: String = "",
    val registrations: List<AdminRegistrationDto> = emptyList(),
    val teams: List<RegistrationTeamDto> = emptyList(),
    val foodTermsAccepted: Boolean = true,
)

@Serializable
data class OwnRegistrationDto(
    val emaId: String,
    val name: String = "",
    val country: String = "",
    val status: String = "CONFIRMED",
    val position: Int = 0,
    val teamId: String? = null,
    val email: String = "",
    val foodRestrictions: String = "",
    val manageToken: String = "",
    val sharedEmail: Boolean = false,
    val extras: Map<String, RegistrationExtraAnswerDto> = emptyMap(),
    val emaPending: Boolean = false,
)

@Serializable
data class RegisterRequestDto(
    val emaId: String,
    val email: String,
    val foodRestrictions: String,
    val consent: Boolean,
    val language: String? = null,
    val extras: Map<String, RegistrationExtraAnswerDto>? = null,
    /** Left out when true, as old apps do: the profile keeps the food restrictions. */
    val saveToProfile: Boolean = true,
)

@Serializable
data class RegistrationAccountDto(
    val hasAccount: Boolean = false,
    val foodRestrictions: String? = null,
)

@Serializable
data class RegisterResultDto(
    val status: String = "PENDING",
    val position: Int? = null,
    val emailHint: String = "",
    val manageToken: String? = null,
)

@Serializable
data class ConfirmRegistrationRequestDto(
    val token: String,
)

@Serializable
data class UpdateOwnRegistrationRequestDto(
    val foodRestrictions: String,
    val consent: Boolean,
    /** Null keeps the answers: the server changes them only when they come. */
    val extras: Map<String, RegistrationExtraAnswerDto>? = null,
    /** Left out when true, as old apps do: the profile keeps the food restrictions. */
    val saveToProfile: Boolean = true,
)

@Serializable
data class RegistrationTeamNameRequestDto(
    val name: String,
)

/** The registration without an EMA number. `register` tells it from the message of the apps before 2026-12. */
@Serializable
data class NoEmaRegistrationRequestDto(
    val name: String,
    val country: String,
    val email: String,
    val foodRestrictions: String,
    val consent: Boolean,
    val extras: Map<String, RegistrationExtraAnswerDto>? = null,
    val register: Boolean,
    /** Left out when true, as old apps do: the profile keeps the food restrictions. */
    val saveToProfile: Boolean = true,
)

@Serializable
data class OwnEmaNumberRequestDto(
    val emaId: String,
)

@Serializable
data class AdminAddRegistrationRequestDto(
    val emaId: String,
    val email: String,
    val status: String? = null,
    val paid: Boolean = false,
    val foodRestrictions: String = "",
    val teamName: String = "",
    val notify: Boolean = true,
    val extras: Map<String, RegistrationExtraAnswerDto>? = null,
)

@Serializable
data class AdminUpdateRegistrationRequestDto(
    val email: String? = null,
    val status: String? = null,
    val paid: Boolean? = null,
    val teamName: String? = null,
    val foodRestrictions: String? = null,
    /** Another EMA number, to fix a row of an import. */
    val newEmaId: String? = null,
    val extras: Map<String, RegistrationExtraAnswerDto>? = null,
)

@Serializable
data class RegistrationSettingsRequestDto(
    val status: String,
    val maxPlayers: Int? = null,
    val closesOn: String? = null,
    val slug: String,
)

@Serializable
data class RegistrationImportRequestDto(
    val fileName: String,
    val dataBase64: String,
    val apply: Boolean,
)

@Serializable
data class RegistrationImportRowDto(
    val line: Int = 0,
    val emaId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val country: String = "",
    val team: String? = null,
    val foodRestrictions: String = "",
    val registryName: String? = null,
    val registryCountry: String? = null,
    val sharedEmail: Boolean = false,
    val problems: List<String> = emptyList(),
)

@Serializable
data class RegistrationImportDto(
    val rows: List<RegistrationImportRowDto> = emptyList(),
    val imported: Int = 0,
    /** How many registrations the list has now: the import replaces them all. */
    val replaced: Int = 0,
)

@Serializable
data class DrawPlayerDto(
    val id: Int,
    val team: Int,
)

@Serializable
data class DrawTableDto(
    val roundId: Int,
    val tableId: Int,
    val playerIds: List<Int>,
)

@Serializable
data class DrawAssignmentDto(
    val playerId: Int,
    val emaId: String,
)

@Serializable
data class MakeDrawRequestDto(
    val numTries: Long,
    val players: List<DrawPlayerDto>,
    val tables: List<DrawTableDto>,
    val assignments: List<DrawAssignmentDto>,
)

/** POST /tournaments/{id}/player-count: the new draw, the slots that leave and the people of the waiting list. */
@Serializable
data class PlayerCountRequestDto(
    val numTries: Long,
    val players: List<DrawPlayerDto>,
    val tables: List<DrawTableDto>,
    val removedSlotIds: List<Int>,
    val waitingEmaIds: List<String>,
    /** During the tournament: the first round drawn again, and [tables] has only the rounds from it on. */
    val fromRound: Int? = null,
    val keepResults: Boolean = true,
    val teamPointsByRound: Boolean = true,
    val sendEmails: Boolean = false,
)

/** The answer of POST /tournaments/{id}/player-count: the tournament, and who got no email (EMA numbers). */
@Serializable
data class PlayerCountResponseDto(
    val tournament: TournamentDto,
    val emails: PlayerCountEmailsDto = PlayerCountEmailsDto(),
)

@Serializable
data class PlayerCountEmailsDto(
    val sent: Int = 0,
    val noEmail: List<String> = emptyList(),
    val failed: List<String> = emptyList(),
)

@Serializable
data class RegistrationLinkDto(
    val tournamentId: String,
)
