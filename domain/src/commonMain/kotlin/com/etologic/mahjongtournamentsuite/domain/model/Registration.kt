package com.etologic.mahjongtournamentsuite.domain.model

/**
 * The registrations of a tournament, before its draw. See docs/registrations.md.
 * A tournament with registrations has no players and no draw ([Tournament.drawPending]) until the organizer closes
 * them and makes the draw with the confirmed people.
 */
enum class RegistrationPhase { OPEN, CLOSED }

data class RegistrationSettings(
    val status: RegistrationPhase = RegistrationPhase.OPEN,
    /** The number of places. Null: no limit. Who registers when they are full goes to the waiting list. */
    val maxPlayers: Int? = null,
    /** The last day to register (yyyy-MM-dd, inclusive), a local date of the venue. Null: the organizer closes them. */
    val closesOn: String? = null,
    /** The name of the public link, `/<slug>`, such as `/6thmmc`. */
    val slug: String = "",
    /** Registrations with a place. */
    val confirmed: Int = 0,
    /** Registrations on the waiting list. */
    val waiting: Int = 0,
    /** The fee of the registration, in cents. Informative: nobody pays in the app. Null: the tournament shows none. */
    val feeCents: Long? = null,
    val currency: String = DEFAULT_REGISTRATION_CURRENCY,
    /** The extra options of the form, such as the lunch or the dinner. See [RegistrationExtras]. */
    val extras: List<RegistrationExtra> = emptyList(),
) {
    val isOpen: Boolean get() = status == RegistrationPhase.OPEN
    val isFull: Boolean get() = maxPlayers != null && confirmed >= maxPlayers
}

enum class RegistrationStatus {
    /** The person must open the link of the email. Nobody else sees it. */
    PENDING,

    /** The person has a place. */
    CONFIRMED,

    /** The person is on the waiting list. */
    WAITING,
}

enum class RegistrationSource { SELF, ADMIN, IMPORT }

/** One person of the public list: no email, no payment, no food restrictions. */
data class PublicRegistration(
    val emaId: String,
    val name: String,
    val country: String,
    val status: RegistrationStatus,
    /** 1, 2, 3... in its list: the places or the waiting list. */
    val position: Int,
    val teamId: String? = null,
    /** The photo of the account of the person, or else the one of its EMA player. Public. */
    val photoUrl: String? = null,
)

data class RegistrationTeam(
    val id: String,
    val name: String,
    val captainEmaId: String,
    /** The EMA numbers of the members. */
    val members: List<String>,
)

data class TournamentRegistrations(
    val settings: RegistrationSettings,
    val isTeams: Boolean,
    val registrations: List<PublicRegistration>,
    val teams: List<RegistrationTeam>,
) {
    val confirmed: List<PublicRegistration> get() = registrations.filter { it.status == RegistrationStatus.CONFIRMED }
    val waiting: List<PublicRegistration> get() = registrations.filter { it.status == RegistrationStatus.WAITING }
    fun teamOf(registration: PublicRegistration): RegistrationTeam? = teams.firstOrNull { it.id == registration.teamId }
}

/** One person as the organizers see it. */
data class AdminRegistration(
    val emaId: String,
    val name: String,
    val country: String,
    val status: RegistrationStatus,
    val position: Int,
    val teamId: String? = null,
    /** The photo of the account of the person, or else the one of its EMA player. */
    val photoUrl: String? = null,
    val email: String = "",
    val paid: Boolean = false,
    /** Private: only the organizers and the person see it. */
    val foodRestrictions: String = "",
    val source: RegistrationSource = RegistrationSource.SELF,
    /** ISO time of the registration. Only the organizers see it. */
    val registeredAt: String = "",
    val hasAccount: Boolean = false,
    /** Another person of the list has the same email. One account cannot share an email. */
    val sharedEmail: Boolean = false,
    /**
     * What the import found wrong in the row of the file (INVALID_EMA, DUPLICATE_EMA, EMA_NOT_FOUND, INVALID_EMAIL).
     * The organizer fixes it in the list. Without a valid EMA number [emaId] is `row-<line>` and [fileEmaId] keeps
     * the text of the file.
     */
    val problems: List<String> = emptyList(),
    val fileEmaId: String? = null,
    /** The answers to the extra options of the tournament, by the id of the option. Private. */
    val extras: Map<String, RegistrationExtraAnswer> = emptyMap(),
) {
    /** The person has no EMA number to play with yet: the draw waits until the organizer picks the right one. */
    val hasEmaProblem: Boolean get() = problems.any { it in EMA_PROBLEMS }

    /** The EMA number to show: the one of the file when the row of the import has none. */
    val shownEmaId: String get() = fileEmaId ?: emaId

    companion object {
        val EMA_PROBLEMS = setOf("INVALID_EMA", "DUPLICATE_EMA", "EMA_NOT_FOUND")
    }
}

data class AdminRegistrations(
    val settings: RegistrationSettings,
    val isTeams: Boolean,
    val drawPending: Boolean,
    /** The public link of the registrations, for the organizers to share. */
    val publicLink: String = "",
    val registrations: List<AdminRegistration>,
    val teams: List<RegistrationTeam>,
) {
    fun teamOf(registration: AdminRegistration): RegistrationTeam? = teams.firstOrNull { it.id == registration.teamId }

    /**
     * Who takes the place of [registration] when it leaves: the first of the waiting list, as the server does
     * (docs/registrations.md, "Waiting list"). Null when the person has no place, the tournament has no number of
     * places, or nobody waits.
     */
    fun takesThePlaceOf(registration: AdminRegistration): AdminRegistration? {
        if (registration.status != RegistrationStatus.CONFIRMED) return null
        val places = settings.maxPlayers ?: return null
        val placed = registrations.count { it.status == RegistrationStatus.CONFIRMED }
        if (placed - 1 >= places) return null
        return registrations.filter { it.status == RegistrationStatus.WAITING }.minByOrNull { it.position }
    }
}

/** The registration of the person who uses the app: by the account, or by the link of the emails. */
data class OwnRegistration(
    val emaId: String,
    val name: String,
    val country: String,
    val status: RegistrationStatus,
    val position: Int,
    val teamId: String? = null,
    val email: String = "",
    val foodRestrictions: String = "",
    /** The token of the links of the emails. The app keeps it to manage the registration without an account. */
    val manageToken: String = "",
    /** Another registration of the tournament has the same email: allowed, but one email has only one account. */
    val sharedEmail: Boolean = false,
    /** The answers to the extra options of the tournament. */
    val extras: Map<String, RegistrationExtraAnswer> = emptyMap(),
)

data class RegisterRequest(
    val emaId: String,
    /** Without an account, the email that gets the link to confirm. */
    val email: String,
    val foodRestrictions: String,
    /** The consent to keep the food restrictions, which can be health data. */
    val consent: Boolean,
    /** The answers to the extra options. */
    val extras: Map<String, RegistrationExtraAnswer> = emptyMap(),
)

data class RegisterResult(
    /** PENDING: the person must open the link of the email. */
    val status: RegistrationStatus,
    val position: Int?,
    /** The email that got the link, partly hidden, for example "er***@gmail.com". */
    val emailHint: String,
    /** Only for a signed-in person. */
    val manageToken: String?,
)

/** A person without an EMA number writes to the organization of the tournament. */
data class NoEmaNumberRequest(
    val name: String,
    val country: String,
    val email: String,
    val message: String,
)

/** What an organizer changes in one registration. Null keeps the value. */
data class RegistrationUpdate(
    val email: String? = null,
    val status: RegistrationStatus? = null,
    val paid: Boolean? = null,
    /** The name of the team. Empty takes the person out of its team. */
    val teamName: String? = null,
    val foodRestrictions: String? = null,
    /** Another EMA number, to fix a row of an import. */
    val newEmaId: String? = null,
    /** All the answers to the extra options. */
    val extras: Map<String, RegistrationExtraAnswer>? = null,
)

data class NewRegistration(
    val emaId: String,
    val email: String = "",
    val status: RegistrationStatus? = null,
    val paid: Boolean = false,
    val foodRestrictions: String = "",
    val teamName: String = "",
    /** False adds the person without an email, for example when the organizer adds people who registered elsewhere. */
    val notify: Boolean = true,
    val extras: Map<String, RegistrationExtraAnswer> = emptyMap(),
)

/** One answer of the old Google Form. */
data class RegistrationImportRow(
    val line: Int,
    val emaId: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val country: String,
    val team: String?,
    val foodRestrictions: String,
    /** The name and the country of the EMA registry, which the app uses instead of the ones of the file. */
    val registryName: String?,
    val registryCountry: String?,
    val sharedEmail: Boolean,
    /** Codes, such as INVALID_EMA or EMA_NOT_FOUND. A row with problems is imported too, marked for the organizer to fix it. */
    val problems: List<String>,
)

data class RegistrationImport(
    val rows: List<RegistrationImportRow>,
    val imported: Int,
    /** How many registrations the list has before the import, which replaces them all. */
    val replaced: Int = 0,
)

/** Who sits in each slot of the draw. */
data class DrawAssignment(val playerId: Int, val emaId: String)

/** Why the server refused an action of the registrations. The app writes the reason in the language of the user. */
enum class RegistrationErrorCode {
    ALREADY_IN_TEAM,
    ALREADY_REGISTERED,
    BAD_ASSIGNMENTS,
    BAD_DRAW,
    BAD_PLAYER_COUNT,
    BAD_REMOVED_SLOTS,
    BAD_WAITING,
    CONSENT_REQUIRED,
    DRAW_MADE,
    DRAW_PENDING,
    EMA_NOT_FOUND,
    EMPTY_FILE,
    EXTRAS_CHANGED,
    EXTRAS_LOCKED,
    EXTRAS_REQUIRED,
    FOOD_TOO_LONG,
    IMPORT_PROBLEMS,
    INCOMPLETE_TEAMS,
    INVALID_CLOSE_DATE,
    INVALID_CURRENCY,
    INVALID_EMAIL,
    INVALID_EXTRAS,
    INVALID_FEE,
    INVALID_MAX_PLAYERS,
    INVALID_NAME,
    INVALID_SLUG,
    INVALID_TEAM_NAME,
    LINK_EXPIRED,
    NOT_IN_TEAM,
    NO_CONTACT,
    NO_EMA_COLUMN,
    NO_EMA_ID,
    NO_REGISTRATIONS,
    NO_ROUNDS_LEFT,
    NO_TEAM,
    NO_TEAMS,
    NOT_WAITING,
    PARTIAL_TEAM,
    PENDING,
    REGISTRATION_CLOSED,
    REGISTRATION_NOT_FOUND,
    REGISTRATION_OPEN,
    ROUND_STARTED,
    SAME_PLAYER_COUNT,
    SLUG_TAKEN,
    TEAM_FULL,
    TEAM_NAME_TAKEN,
    TOO_MANY_ROWS,
    TOURNAMENT_COMPLETED,
    TOURNAMENT_NOT_STARTED,
    TOURNAMENT_STARTED,
    USE_LEAVE,
}

/** The size of a team in a tournament with teams. */
const val REGISTRATION_TEAM_SIZE = 4
const val MAX_FOOD_RESTRICTIONS_LENGTH = 300
const val MAX_REGISTRATION_TEAM_NAME_LENGTH = 40
