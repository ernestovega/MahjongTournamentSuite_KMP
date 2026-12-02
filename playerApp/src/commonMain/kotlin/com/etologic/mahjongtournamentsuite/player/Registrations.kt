package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.BorderStroke
import org.jetbrains.compose.resources.StringResource
import com.etologic.mahjongtournamentsuite.presentation.platform.SelectedImage
import com.etologic.mahjongtournamentsuite.presentation.components.normalizedFlagCountryCode
import com.etologic.mahjongtournamentsuite.presentation.components.PhotoEditor
import com.etologic.mahjongtournamentsuite.presentation.components.CountrySelectField
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Badge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.MAX_FOOD_RESTRICTIONS_LENGTH
import com.etologic.mahjongtournamentsuite.domain.model.MAX_REGISTRATION_TEAM_NAME_LENGTH
import com.etologic.mahjongtournamentsuite.domain.model.MY_TABLE_PATH_WORD
import com.etologic.mahjongtournamentsuite.domain.model.NoEmaRegistrationRequest
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationPhoto
import com.etologic.mahjongtournamentsuite.domain.model.sameCountryAs
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.PublicRegistration
import com.etologic.mahjongtournamentsuite.domain.model.REGISTRATION_TEAM_SIZE
import com.etologic.mahjongtournamentsuite.domain.model.RegisterRequest
import com.etologic.mahjongtournamentsuite.domain.model.RegisterResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationAccount
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationErrorCode
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtras
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository
import com.etologic.mahjongtournamentsuite.domain.telemetry.NoTelemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryLink
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryRegistrationAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.track
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppLoadingCompact
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.EmaPlayerSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.PickedEmaPlayerRow
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhoto
import com.etologic.mahjongtournamentsuite.presentation.components.ProvidePullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.PullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasForm
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasSummary
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasTotal
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationFieldTitle
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.money
import com.etologic.mahjongtournamentsuite.presentation.components.scrollIndicators
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberOpenLink
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.asString
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedDate
import com.etologic.mahjongtournamentsuite.presentation.util.normalizeSearchText
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_choose_country
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_same_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_same
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_other_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_other
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_other_deadline
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_other_deadline_open
import mahjongtournamentsuite.playerapp.generated.resources.preg_national_id
import mahjongtournamentsuite.playerapp.generated.resources.preg_address
import mahjongtournamentsuite.playerapp.generated.resources.preg_postal_code
import mahjongtournamentsuite.playerapp.generated.resources.preg_phone
import mahjongtournamentsuite.playerapp.generated.resources.preg_photo_optional
import mahjongtournamentsuite.playerapp.generated.resources.preg_private_details
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_ema_same
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_ema_other
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_number_have
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_number_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_number_info
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_number_field
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_number_saved
import mahjongtournamentsuite.playerapp.generated.resources.preg_done_ema_pending
import mahjongtournamentsuite.playerapp.generated.resources.action_cancel
import mahjongtournamentsuite.playerapp.generated.resources.preg_add_member
import mahjongtournamentsuite.playerapp.generated.resources.preg_add_member_hint
import mahjongtournamentsuite.playerapp.generated.resources.preg_account_without_ema
import mahjongtournamentsuite.playerapp.generated.resources.preg_cancel
import mahjongtournamentsuite.playerapp.generated.resources.preg_cancel_confirm
import mahjongtournamentsuite.playerapp.generated.resources.preg_cancel_message
import mahjongtournamentsuite.playerapp.generated.resources.preg_cancel_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_captain
import mahjongtournamentsuite.playerapp.generated.resources.preg_close
import mahjongtournamentsuite.playerapp.generated.resources.preg_closed
import mahjongtournamentsuite.playerapp.generated.resources.preg_closed_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_closes_label
import mahjongtournamentsuite.playerapp.generated.resources.preg_closes_until
import mahjongtournamentsuite.playerapp.generated.resources.preg_confirm
import mahjongtournamentsuite.playerapp.generated.resources.preg_consent
import mahjongtournamentsuite.playerapp.generated.resources.preg_contact_organization
import mahjongtournamentsuite.playerapp.generated.resources.preg_create_team
import mahjongtournamentsuite.playerapp.generated.resources.preg_done_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_done_place
import mahjongtournamentsuite.playerapp.generated.resources.preg_done_waiting
import mahjongtournamentsuite.playerapp.generated.resources.preg_edit
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema
import mahjongtournamentsuite.playerapp.generated.resources.preg_email
import mahjongtournamentsuite.playerapp.generated.resources.preg_email_account
import mahjongtournamentsuite.playerapp.generated.resources.preg_email_hint
import mahjongtournamentsuite.playerapp.generated.resources.preg_empty
import mahjongtournamentsuite.playerapp.generated.resources.preg_extras_until
import mahjongtournamentsuite.playerapp.generated.resources.preg_fee_label
import mahjongtournamentsuite.playerapp.generated.resources.preg_food
import mahjongtournamentsuite.playerapp.generated.resources.preg_food_hint
import mahjongtournamentsuite.playerapp.generated.resources.preg_food_hint_profile
import mahjongtournamentsuite.playerapp.generated.resources.preg_has_account
import mahjongtournamentsuite.playerapp.generated.resources.preg_has_account_forgot
import mahjongtournamentsuite.playerapp.generated.resources.preg_has_account_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_join_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_join_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_leave_team
import mahjongtournamentsuite.playerapp.generated.resources.preg_manage
import mahjongtournamentsuite.playerapp.generated.resources.preg_manage_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_me
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_place
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_waiting
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_waiting_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_name
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_country
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_info
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_matches
import mahjongtournamentsuite.playerapp.generated.resources.preg_open
import mahjongtournamentsuite.playerapp.generated.resources.preg_open_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_own_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_pick_hint
import mahjongtournamentsuite.playerapp.generated.resources.preg_places
import mahjongtournamentsuite.playerapp.generated.resources.preg_places_label
import mahjongtournamentsuite.playerapp.generated.resources.preg_places_value
import mahjongtournamentsuite.playerapp.generated.resources.preg_places_value_no_limit
import mahjongtournamentsuite.playerapp.generated.resources.preg_register
import mahjongtournamentsuite.playerapp.generated.resources.preg_register_check
import mahjongtournamentsuite.playerapp.generated.resources.preg_register_info
import mahjongtournamentsuite.playerapp.generated.resources.preg_register_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_remove_member
import mahjongtournamentsuite.playerapp.generated.resources.preg_rename_team
import mahjongtournamentsuite.playerapp.generated.resources.preg_save
import mahjongtournamentsuite.playerapp.generated.resources.preg_search_ema
import mahjongtournamentsuite.playerapp.generated.resources.preg_shared_email_note
import mahjongtournamentsuite.playerapp.generated.resources.preg_sign_in
import mahjongtournamentsuite.playerapp.generated.resources.preg_status_label
import mahjongtournamentsuite.playerapp.generated.resources.preg_status_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_team
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_info
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_missing_action
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_missing_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_missing_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_name
import mahjongtournamentsuite.playerapp.generated.resources.preg_title_confirmed
import mahjongtournamentsuite.playerapp.generated.resources.preg_title_waiting
import mahjongtournamentsuite.playerapp.generated.resources.preg_waiting_none
import mahjongtournamentsuite.playerapp.generated.resources.preg_waiting_value
import mahjongtournamentsuite.playerapp.generated.resources.preg_without_team
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedIconButton as IconButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton

/**
 * A link of the web that opens a tournament: `/<slug>` (the public link, the registrations before the draw) or
 * `/registration?t=<tournament>&k=<token>` (the link of the emails, which also confirms the email).
 * The old links `/inscripcion/<slug>` and `/inscripcion/gestionar?t=&k=` still work.
 * The QR of a tournament adds `/my-table`: `/<slug>/my-table`, or `/t/<id>/my-table` for a tournament without a
 * public link. With [myTable] the app opens My tables and the table of the player in play or next. See docs/table-qr.md.
 */
data class RegistrationLink(
    val slug: String? = null,
    val tournamentId: String? = null,
    val token: String? = null,
    val myTable: Boolean = false,
)

/**
 * The first segments of the addresses of the site that are not the link of a tournament. The backend refuses them as
 * link names too (RESERVED_SLUGS of registrationSettings.ts).
 */
private val SitePaths = setOf("admin", "api", "api-docs", "version", "privacy", "support", "green-book", "t")

private val SlugPattern = Regex("^[a-z0-9-]{3,40}$")

/** The last segment of the QR link of a tournament. `mesa` also works, for a link typed by hand. */
private val MyTableWords = setOf(MY_TABLE_PATH_WORD, "mesa")

/**
 * The QR link of a tournament, from the segments of its path: `<slug>/my-table` or `t/<id>/my-table`. The first links
 * had a table number, `<slug>/table/<n>`: they open the same, without the number.
 */
private fun myTableLinkOf(parts: List<String>): RegistrationLink? {
    val withNumber = parts.size >= 3 && parts[parts.size - 2].lowercase() in setOf("table", "mesa") && parts.last().toIntOrNull() != null
    val tournamentParts = when {
        withNumber -> parts.dropLast(2)
        parts.last().lowercase() in MyTableWords -> parts.dropLast(1)
        else -> return null
    }
    return when {
        tournamentParts.size == 2 && tournamentParts[0] == "t" && tournamentParts[1].isNotBlank() ->
            RegistrationLink(tournamentId = tournamentParts[1], myTable = true)
        tournamentParts.size == 1 && tournamentParts[0] !in SitePaths ->
            tournamentParts[0].lowercase().takeIf { SlugPattern.matches(it) }?.let { RegistrationLink(slug = it, myTable = true) }
        else -> null
    }
}

/**
 * The registration link of an address of the web, or null. [path] is the path without the query, such as `/6thmmc`,
 * and [query] the decoded parameters of the address.
 */
fun registrationLinkOf(path: String, query: Map<String, String>): RegistrationLink? {
    val parts = path.trim('/').split('/').filter { it.isNotEmpty() }
    if (parts.size >= 2) myTableLinkOf(parts)?.let { return it }
    val manage = (parts.size == 1 && parts[0] == "registration") || (parts.size == 2 && parts[0] == "inscripcion" && parts[1] == "gestionar")
    if (manage) {
        val tournamentId = query["t"]?.takeIf { it.isNotBlank() } ?: return null
        return RegistrationLink(tournamentId = tournamentId, token = query["k"]?.takeIf { it.isNotBlank() })
    }
    val slug = when {
        parts.size == 2 && parts[0] == "inscripcion" -> parts[1]
        parts.size == 1 && parts[0] !in SitePaths -> parts[0]
        else -> return null
    }.lowercase()
    return if (SlugPattern.matches(slug)) RegistrationLink(slug = slug) else null
}

/** The registrations of the player app. Every change counts the `registration` event. See docs/registrations.md. */
class PlayerRegistrationPresenter(
    private val repository: RegistrationRepository,
    private val authRepository: AuthRepository,
    private val playerRepository: PlayerRepository,
    private val telemetry: Telemetry = NoTelemetry,
) {
    private fun <T> AppResult<T>.counted(action: String) = track(telemetry, TelemetryEvent.REGISTRATION, mapOf(TelemetryParam.ACTION to action))

    suspend fun loadList(tournamentId: String): AppResult<TournamentRegistrations> = repository.loadPublicList(tournamentId)

    suspend fun loadOwn(tournamentId: String): AppResult<OwnRegistration?> = repository.loadOwn(tournamentId)

    /** The person in front of the registration: a guest, or an account with or without an EMA number. */
    suspend fun accountEma(): AccountEma {
        if (authRepository.currentSession() == null) return AccountEma.GUEST
        val profile = (authRepository.getMe(RefreshMode.IF_CHANGED) as? AppResult.Success)?.value ?: return AccountEma.GUEST
        return if (profile.emaId?.isNotBlank() == true) AccountEma.WITH_EMA else AccountEma.WITHOUT_EMA
    }

    /** The EMA player of the signed-in account, or null without an account or without an EMA number. */
    suspend fun loadMe(registry: List<Player>): Player? {
        if (authRepository.currentSession() == null) return null
        val emaId = (authRepository.getMe(RefreshMode.IF_CHANGED) as? AppResult.Success)?.value?.emaId?.takeIf { it.isNotBlank() } ?: return null
        return registry.firstOrNull { it.emaId == emaId } ?: Player(emaId, "", "")
    }

    /** The email of the signed-in account, which the registration shows to the person among its data. */
    suspend fun loadMyEmail(): String? {
        if (authRepository.currentSession() == null) return null
        return (authRepository.getMe(RefreshMode.IF_CHANGED) as? AppResult.Success)?.value?.email?.takeIf { it.isNotBlank() }
    }

    /** Whether an account owns [emaId], and for the own account its saved food restrictions. See [RegistrationAccount]. */
    suspend fun loadAccount(tournamentId: String, emaId: String): AppResult<RegistrationAccount> = repository.loadAccount(tournamentId, emaId)

    suspend fun loadRegistry(): AppResult<List<Player>> = playerRepository.listPlayers(RefreshMode.IF_CHANGED)

    suspend fun resolveLink(link: RegistrationLink): AppResult<String> {
        val tournamentId = link.tournamentId
        val token = link.token
        if (tournamentId != null && token != null) {
            return when (val result = repository.confirm(tournamentId, token).counted(TelemetryRegistrationAction.CONFIRMED)) {
                is AppResult.Success -> AppResult.Success(tournamentId)
                is AppResult.Failure -> result
            }
        }
        // The QR of a table of a tournament without a public link names the tournament.
        if (tournamentId != null && link.slug == null) return AppResult.Success(tournamentId)
        return repository.resolveLink(link.slug.orEmpty())
    }

    suspend fun register(tournamentId: String, request: RegisterRequest): AppResult<RegisterResult> = repository.register(tournamentId, request).counted(TelemetryRegistrationAction.REGISTERED)

    /**
     * Saves the food restrictions and, when they come, the answers to the extra options. A save that changes the
     * answers counts as [TelemetryRegistrationAction.EXTRAS_UPDATED], one with only the food as FOOD_UPDATED.
     */
    suspend fun saveOwn(tournamentId: String, food: String, consent: Boolean, extras: Map<String, RegistrationExtraAnswer>? = null): AppResult<OwnRegistration> = repository.updateOwn(tournamentId, food, consent, extras)
        .counted(if (extras != null) TelemetryRegistrationAction.EXTRAS_UPDATED else TelemetryRegistrationAction.FOOD_UPDATED)

    suspend fun cancel(tournamentId: String): AppResult<Unit> = repository.cancelOwn(tournamentId).counted(TelemetryRegistrationAction.CANCELLED)

    suspend fun createTeam(tournamentId: String, name: String): AppResult<OwnRegistration> = repository.createTeam(tournamentId, name).counted(TelemetryRegistrationAction.TEAM_CREATED)

    suspend fun renameTeam(tournamentId: String, name: String): AppResult<OwnRegistration> = repository.renameTeam(tournamentId, name).counted(TelemetryRegistrationAction.TEAM_RENAMED)

    suspend fun leaveTeam(tournamentId: String): AppResult<OwnRegistration> = repository.leaveTeam(tournamentId).counted(TelemetryRegistrationAction.TEAM_LEFT)

    suspend fun addMember(tournamentId: String, emaId: String): AppResult<OwnRegistration> = repository.addTeamMember(tournamentId, emaId).counted(TelemetryRegistrationAction.TEAM_MEMBER_ADDED)

    suspend fun removeMember(tournamentId: String, emaId: String): AppResult<OwnRegistration> = repository.removeTeamMember(tournamentId, emaId).counted(TelemetryRegistrationAction.TEAM_MEMBER_REMOVED)

    suspend fun registerWithoutEma(tournamentId: String, request: NoEmaRegistrationRequest): AppResult<RegisterResult> = repository.registerWithoutEma(tournamentId, request).counted(TelemetryRegistrationAction.NO_EMA_REGISTERED)

    /** The form asked to sign in, because the EMA number has an account, and the person pressed Sign in. */
    fun signInAsked() = telemetry.event(TelemetryEvent.REGISTRATION, mapOf(TelemetryParam.ACTION to TelemetryRegistrationAction.SIGN_IN_ASKED))

    suspend fun setOwnEmaNumber(tournamentId: String, emaId: String): AppResult<OwnRegistration> = repository.setOwnEmaNumber(tournamentId, emaId).counted(TelemetryRegistrationAction.EMA_NUMBER_SENT)

    /**
     * The food restrictions of the profile of the signed-in account, fresh from the server: a registration without an
     * EMA number starts with them. Null without an account.
     */
    suspend fun profileFood(): String? {
        if (authRepository.currentSession() == null) return null
        return (authRepository.getMe(RefreshMode.FORCE) as? AppResult.Success)?.value?.foodRestrictions
    }

    /** True with an account signed in: what the person writes in a registration goes to its profile too. */
    suspend fun signedIn(): Boolean = authRepository.currentSession() != null

    /** The email of the signed-in account, which a registration without an EMA number uses. Null without an account. */
    suspend fun accountEmail(): String? {
        if (authRepository.currentSession() == null) return null
        return (authRepository.getMe(RefreshMode.IF_CHANGED) as? AppResult.Success)?.value?.email?.takeIf { it.isNotBlank() }
    }
}

/**
 * Who registers. An account without an EMA number registers only through "I have no EMA number": its EMA number, if
 * it has one, is set by the organization in the account, never picked in the form (Ernesto, 2-dic).
 */
enum class AccountEma { GUEST, WITH_EMA, WITHOUT_EMA }

/** How often the list of registrations is read again while it is on screen. */
private const val REGISTRATIONS_REFRESH_MS = 60_000L

/**
 * The Players tab of a tournament before its draw: the people with a place, the waiting list, the button to register
 * and the own registration. Nothing private shows here: no email, no food restrictions and no registration date.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun RegistrationsTab(tournament: Tournament, onSignIn: () -> Unit = {}) {
    val presenter = koinInject<PlayerRegistrationPresenter>()
    val scope = rememberCoroutineScope()
    var list by remember(tournament.id) { mutableStateOf<TournamentRegistrations?>(null) }
    var own by remember(tournament.id) { mutableStateOf<OwnRegistration?>(null) }
    var error by remember { mutableStateOf<UiText?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var registering by remember { mutableStateOf(false) }
    var managing by remember { mutableStateOf(false) }
    var noEma by remember { mutableStateOf(false) }
    // A signed-in account with an EMA number has no use for "I have no EMA number" (Ernesto, 2-dic).
    var accountEma by remember { mutableStateOf(AccountEma.GUEST) }
    LaunchedEffect(Unit) { accountEma = presenter.accountEma() }
    var emaNumber by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf<UiText?>(null) }
    var query by remember { mutableStateOf("") }

    // Pulling the list down loads it again at once. The indicator stays until the list and the own registration come.
    var pulled by remember { mutableStateOf(false) }
    ProvidePullToRefresh(
        PullToRefresh(pulled) {
            if (!pulled) {
                pulled = true
                reload++
            }
        },
    )
    LaunchedEffect(tournament.id, reload) {
        // A pull starts this again, so the first round of the loop ends the indicator.
        while (true) {
            when (val result = presenter.loadList(tournament.id)) {
                is AppResult.Success -> list = result.value
                is AppResult.Failure -> if (list == null) error = result.error.toUiText()
            }
            (presenter.loadOwn(tournament.id) as? AppResult.Success)?.let { own = it.value }
            pulled = false
            delay(REGISTRATIONS_REFRESH_MS)
        }
    }

    val current = list
    val settings = current?.settings ?: tournament.registration
    val normalized = normalizeSearchText(query.trim())
    val shown = current?.registrations.orEmpty().filter { row ->
        normalized.isEmpty() || normalizeSearchText("${row.name} ${row.emaId} ${row.country} ${current?.teamOf(row)?.name.orEmpty()}").contains(normalized)
    }
    error?.let { AppErrorDialog(it, onDismiss = { error = null }) }
    done?.let { message ->
        TrackedDialog("RegistrationDone") {
            AlertDialog(
                onDismissRequest = { done = null },
                text = { MtsDialogText(message.asString()) },
                confirmButton = { MtsDialogButtons { TextButton(onClick = { done = null }) { ButtonText(stringResource(Res.string.preg_close)) } } },
            )
        }
    }
    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().scrollIndicators(listState, scrollbar = MtsScrollbar.Overlay),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + LocalFabClearance.current),
    ) {
        // One item for the top, so that the list does not keep its place on the summary when the warning shows up.
        item(key = "top") {
            val mine = own
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // The team is missing: a big warning on top, with its button, so it cannot be missed.
                if (current?.isTeams == true && mine != null && mine.teamId == null && mine.status != RegistrationStatus.PENDING) {
                    TeamMissingCard(onSetUp = { managing = true })
                }
                RegistrationSummaryCard(settings)
                if (mine != null || settings?.isOpen == true) {
                    OwnRegistrationCard(
                        own = mine,
                        tournament = tournament,
                        settings = settings,
                        onManage = { managing = true },
                        // An account without an EMA number does not pick one: the organization links it.
                        onRegister = if (accountEma == AccountEma.WITHOUT_EMA) null else ({ registering = true }),
                        onNoEma = if (accountEma == AccountEma.WITH_EMA) null else ({ noEma = true }),
                        onEmaNumber = { emaNumber = true },
                    )
                }
            }
        }
        if (current != null && current.registrations.isNotEmpty()) {
            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(Res.string.preg_search_ema)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (current != null && current.registrations.isEmpty()) {
            item(key = "empty") { Text(stringResource(Res.string.preg_empty), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp)) }
        } else if (current != null && shown.isEmpty()) {
            item(key = "no-match") { Text(stringResource(Res.string.preg_no_matches), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp)) }
        }
        listOf(RegistrationStatus.CONFIRMED, RegistrationStatus.WAITING).forEach { status ->
            val rows = shown.filter { it.status == status }
            if (rows.isNotEmpty()) {
                item(key = "title-$status") {
                    RegistrationSectionTitle(
                        stringResource(if (status == RegistrationStatus.CONFIRMED) Res.string.preg_title_confirmed else Res.string.preg_title_waiting, rows.size),
                        color = if (status == RegistrationStatus.CONFIRMED) MtsTheme.colors.link else MtsTheme.colors.warning,
                    )
                }
                items(rows, key = { "$status-${it.emaId}" }) { row ->
                    ListItemMotion {
                        val isMe = row.emaId == own?.emaId
                        RegistrationLine(
                            row,
                            current?.teamOf(row)?.name,
                            isTeams = current?.isTeams == true,
                            isMe = isMe,
                            onEdit = if (isMe && own?.status != RegistrationStatus.PENDING) ({ managing = true }) else null,
                        )
                    }
                }
            }
        }
    }
    if (registering) {
        RegisterDialog(
            tournament = tournament,
            settings = settings,
            onDone = { result ->
                registering = false
                done = when (result.status) {
                    RegistrationStatus.PENDING -> UiText.of(Res.string.preg_done_pending, result.emailHint)
                    RegistrationStatus.WAITING -> UiText.of(Res.string.preg_done_waiting, result.position ?: 0)
                    RegistrationStatus.CONFIRMED -> UiText.of(Res.string.preg_done_place, result.position ?: 0)
                }
                reload++
            },
            onSignIn = {
                presenter.signInAsked()
                registering = false
                onSignIn()
            },
            onDismiss = { registering = false },
        )
    }
    if (managing) {
        own?.let { mine ->
            ManageRegistrationDialog(
                tournament = tournament,
                settings = settings,
                own = mine,
                list = current,
                onChanged = { changed ->
                    own = changed
                    reload++
                },
                onCancelled = {
                    managing = false
                    own = null
                    reload++
                },
                onDismiss = { managing = false },
            )
        }
    }
    if (noEma) {
        NoEmaRegisterDialog(
            tournament = tournament,
            settings = settings,
            onDone = { result ->
                noEma = false
                val first = when (result.status) {
                    RegistrationStatus.PENDING -> UiText.of(Res.string.preg_done_pending, result.emailHint)
                    RegistrationStatus.WAITING -> UiText.of(Res.string.preg_done_waiting, result.position ?: 0)
                    RegistrationStatus.CONFIRMED -> UiText.of(Res.string.preg_done_place, result.position ?: 0)
                }
                done = UiText.Joined(listOf(first, UiText.of(Res.string.preg_done_ema_pending)), "\n\n")
                reload++
            },
            onDismiss = { noEma = false },
        )
    }
    if (emaNumber) {
        OwnEmaNumberDialog(
            loadRegistry = { (presenter.loadRegistry() as? AppResult.Success)?.value.orEmpty() },
            onSave = { emaId ->
                when (val result = presenter.setOwnEmaNumber(tournament.id, emaId)) {
                    is AppResult.Success -> {
                        emaNumber = false
                        own = result.value
                        done = UiText.of(Res.string.preg_ema_number_saved)
                        reload++
                        null
                    }
                    is AppResult.Failure -> result.error.toUiText()
                }
            },
            onDismiss = { emaNumber = false },
        )
    }
}

/**
 * "12/60 · Waiting list: 3". The waiting list never splits across two lines: on a narrow card the line breaks after the
 * dot, so the label and its number stay together.
 */
@Composable
internal fun registrationPlacesText(confirmed: Int, maxPlayers: Int?, waiting: Int): String = keepWaitingTogether(stringResource(Res.string.preg_places, confirmed, maxPlayers?.toString() ?: "∞", waiting))

/** The spaces after the " · " of [text] turn into no-break spaces. */
internal fun keepWaitingTogether(text: String): String {
    val dot = text.indexOf(" · ")
    if (dot < 0) return text
    val start = dot + 3
    return text.substring(0, start) + text.substring(start).replace(' ', '\u00A0')
}

/** The width under which the rows of the summary put their title over their value, as on a phone. */
private val CompactSummaryWidth = 600.dp

/**
 * What everybody sees of the registrations, as the rows of one card, like the screen of the organizers: status, places
 * and last day. Each row says in words what its value means.
 */
@Composable
private fun RegistrationSummaryCard(settings: RegistrationSettings?) {
    Card(Modifier.entrance().fillMaxWidth().testTag("registration-summary"), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compact = maxWidth < CompactSummaryWidth
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                val open = settings?.isOpen == true
                SummaryRow(stringResource(Res.string.preg_status_label), compact) {
                    val color = if (open) MtsTheme.colors.link else MaterialTheme.colorScheme.onSurfaceVariant
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                        Text(
                            stringResource(if (open) Res.string.preg_open else Res.string.preg_closed),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = color,
                        )
                    }
                    SummaryDetail(stringResource(if (open) Res.string.preg_open_detail else Res.string.preg_closed_detail))
                }
                if (settings != null) {
                    HorizontalDivider()
                    SummaryRow(stringResource(Res.string.preg_places_label), compact) {
                        val max = settings.maxPlayers
                        Text(
                            if (max == null) {
                                pluralStringResource(Res.plurals.preg_places_value_no_limit, settings.confirmed, settings.confirmed)
                            } else {
                                stringResource(Res.string.preg_places_value, settings.confirmed, max)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        SummaryDetail(
                            if (settings.waiting == 0) stringResource(Res.string.preg_waiting_none) else stringResource(Res.string.preg_waiting_value, settings.waiting),
                        )
                    }
                    settings.closesOn?.let { closesOn ->
                        HorizontalDivider()
                        SummaryRow(stringResource(Res.string.preg_closes_label), compact) {
                            Text(stringResource(Res.string.preg_closes_until, formatLocalizedDate(closesOn)), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    // The fee is only information: the person pays it to the organization (Ernesto, 29-nov).
                    settings.feeCents?.let { fee ->
                        HorizontalDivider()
                        SummaryRow(stringResource(Res.string.preg_fee_label), compact) {
                            Text(money(fee, settings.currency), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("registration-fee"))
                        }
                    }
                }
            }
        }
    }
}

/** One row of the summary: the title in a column of its own, or over the value on a phone. */
@Composable
private fun SummaryRow(label: String, compact: Boolean, value: @Composable () -> Unit) {
    val title: @Composable (Modifier) -> Unit = { modifier ->
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
    }
    if (compact) {
        Column(Modifier.fillMaxWidth().padding(vertical = MtsTheme.spacing.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            title(Modifier)
            Column(Modifier.fillMaxWidth()) { value() }
        }
    } else {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = MtsTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
            title(Modifier.width(160.dp))
            Column(Modifier.weight(1f)) { value() }
        }
    }
}

@Composable
private fun SummaryDetail(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * The own registration, or the invitation to register: a big line that says where the person is, what it can do, and
 * its buttons.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun OwnRegistrationCard(
    own: OwnRegistration?,
    tournament: Tournament,
    settings: RegistrationSettings?,
    onManage: () -> Unit,
    /** Null for an account without an EMA number: it only registers through [onNoEma]. */
    onRegister: (() -> Unit)?,
    /** Null hides "I have no EMA number": the signed-in account has one. */
    onNoEma: (() -> Unit)?,
    onEmaNumber: () -> Unit,
) {
    // The color of the state: green with a place, amber on the waiting list.
    val accent = if (own?.status == RegistrationStatus.WAITING) MtsTheme.colors.warning else MtsTheme.colors.link
    Card(
        Modifier.entrance().fillMaxWidth().testTag("registration-own"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = if (own == null || own.status == RegistrationStatus.PENDING) null else BorderStroke(1.dp, accent),
    ) {
        // The icon goes in the line of the title, so the lines under it (the options, the total) take the whole width
        // of the card (Ernesto, 29-nov).
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            val (icon, tint) = when (own?.status) {
                RegistrationStatus.CONFIRMED -> Icons.Default.CheckCircle to accent
                RegistrationStatus.WAITING -> Icons.Default.HourglassTop to MtsTheme.colors.warning
                RegistrationStatus.PENDING -> Icons.Default.MarkEmailUnread to MtsTheme.colors.link
                null -> Icons.Default.HowToReg to MtsTheme.colors.link
            }
            // The title, with Edit at its right when there is a registration to change (Ernesto, 24-nov).
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
                Text(
                    when (own?.status) {
                        RegistrationStatus.CONFIRMED -> stringResource(Res.string.preg_mine_place, own.position)
                        RegistrationStatus.WAITING -> stringResource(Res.string.preg_mine_waiting, own.position)
                        RegistrationStatus.PENDING -> stringResource(Res.string.preg_mine_pending)
                        null -> stringResource(Res.string.preg_join_title)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (own == null || own.status == RegistrationStatus.PENDING) MaterialTheme.colorScheme.onSurface else accent,
                    modifier = Modifier.weight(1f).testTag("registration-own-title"),
                )
                if (own != null && own.status != RegistrationStatus.PENDING) {
                    Button(onClick = onManage, modifier = Modifier.testTag("registration-manage")) {
                        Icon(Icons.Default.Edit, contentDescription = null, Modifier.size(18.dp))
                        ButtonText(stringResource(Res.string.preg_edit), Modifier.padding(start = MtsTheme.spacing.sm))
                    }
                }
            }
            // With a place the title and the button say it all (Ernesto, 24-nov): no text under the title.
            when (own?.status) {
                RegistrationStatus.CONFIRMED -> null
                RegistrationStatus.WAITING -> stringResource(Res.string.preg_mine_waiting_detail)
                RegistrationStatus.PENDING -> stringResource(Res.string.preg_status_pending)
                null -> stringResource(if (onRegister == null) Res.string.preg_account_without_ema else Res.string.preg_join_detail)
            }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (own != null && own.emaPending) OwnEmaPending(own, onEmaNumber)
            if (own != null && own.status != RegistrationStatus.PENDING) OwnExtrasLines(own, tournament, settings)
            if (own == null) {
                FlowRow(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onRegister != null) {
                        Button(onClick = onRegister, modifier = Modifier.testTag("registration-register")) {
                            Icon(Icons.Default.HowToReg, contentDescription = null, Modifier.size(18.dp))
                            ButtonText(stringResource(Res.string.preg_register), Modifier.padding(start = 8.dp))
                        }
                        if (onNoEma != null) TextButton(onClick = onNoEma, modifier = Modifier.testTag("registration-no-ema")) { ButtonText(stringResource(Res.string.preg_no_ema)) }
                    } else if (onNoEma != null) {
                        // The only way for an account without an EMA number, so it is the main button.
                        Button(onClick = onNoEma, modifier = Modifier.testTag("registration-no-ema")) { ButtonText(stringResource(Res.string.preg_no_ema)) }
                    }
                    if (onRegister == null && tournament.venue.contactEmail.isNotBlank()) {
                        val openEmail = rememberOpenLink(TelemetryLink.ORGANIZER_EMAIL)
                        TextButton(onClick = { openEmail("mailto:${tournament.venue.contactEmail}") }, modifier = Modifier.testTag("registration-contact")) {
                            ButtonText(stringResource(Res.string.preg_contact_organization))
                        }
                    }
                }
            }
        }
    }
}

/** The team of the person is missing in a tournament with teams: big, in the colors of an error, with its button. */
@Composable
private fun TeamMissingCard(onSetUp: () -> Unit) {
    Card(
        Modifier.entrance().fillMaxWidth().testTag("registration-team-missing"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(32.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                Text(stringResource(Res.string.preg_team_missing_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(stringResource(Res.string.preg_team_missing_detail), style = MaterialTheme.typography.bodyLarge)
                Button(
                    onClick = onSetUp,
                    // The opposite colors of the card, so the button stands out on the red.
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onErrorContainer, contentColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.padding(top = 4.dp).testTag("registration-set-up-team"),
                ) {
                    Icon(Icons.Default.Groups, contentDescription = null, Modifier.size(18.dp))
                    ButtonText(stringResource(Res.string.preg_team_missing_action), Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

/** The title of a list, with the bar of its color, as in the screen of the organizers. */
@Composable
private fun RegistrationSectionTitle(text: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.width(4.dp).height(20.dp).clip(MtsTheme.shapes.tag).background(color))
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

/** Registration photo size: the same as the rows of the ranking and of the screen of the organizers. */
private val RegistrationPhotoSize = 36.dp

@Composable
private fun RegistrationLine(row: PublicRegistration, teamName: String?, isTeams: Boolean, isMe: Boolean, onEdit: (() -> Unit)? = null) {
    val content = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface
    Card(
        Modifier.entrance().fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            contentColor = content,
        ),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = MtsTheme.spacing.md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(row.position.toString(), style = MaterialTheme.typography.titleMedium.inTextFont(), textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 24.dp))
            PlayerPhoto(photoUrl = row.photoUrl, name = row.name, size = RegistrationPhotoSize)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CountryFlag(code = row.country, width = 20.dp)
                    Text(
                        if (isMe) stringResource(Res.string.preg_me, row.name) else row.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val ema = if (row.emaPending) stringResource(Res.string.preg_ema_pending) else stringResource(Res.string.preg_ema, row.emaId)
                val details = listOfNotNull(ema, if (isTeams) teamName ?: stringResource(Res.string.preg_without_team) else null)
                Text(
                    details.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isMe) content else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // The own line has the pencil of My registration.
            if (onEdit != null) {
                IconButton(onClick = onEdit, modifier = Modifier.testTag("registration-line-edit")) {
                    Icon(Icons.Default.Edit, contentDescription = stringResource(Res.string.preg_manage), tint = content)
                }
            }
        }
    }
}

/**
 * The registration.
 * - With an account that has an EMA number the person sees its data (name, EMA number, email, and its saved food
 *   restrictions), changes what it needs, and confirms: nothing to fill in.
 * - Without one, the person picks its EMA number and writes an email, which gets a link to confirm. When an account
 *   owns the picked EMA number, the form asks to sign in instead (Ernesto, 1-dic): the data is in the account, and
 *   nobody registers another person. It never shows anything of that account, such as its email.
 */
@Composable
private fun RegisterDialog(
    tournament: Tournament,
    settings: RegistrationSettings?,
    onDone: (RegisterResult) -> Unit,
    onSignIn: () -> Unit,
    onDismiss: () -> Unit,
) {
    val presenter = koinInject<PlayerRegistrationPresenter>()
    val scope = rememberCoroutineScope()
    var registry by remember { mutableStateOf<List<Player>>(emptyList()) }
    var me by remember { mutableStateOf<Player?>(null) }
    var myEmail by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<Player?>(null) }
    // The EMA numbers that an account owns, as the server told them: the form asks to sign in for them.
    var withAccount by remember { mutableStateOf(emptySet<String>()) }
    var checking by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var food by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }
    val fields = settings?.extras.orEmpty()
    var extras by remember { mutableStateOf(RegistrationExtras.defaults(fields)) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    LaunchedEffect(Unit) {
        val players = (presenter.loadRegistry() as? AppResult.Success)?.value.orEmpty()
        registry = players
        val signedIn = presenter.loadMe(players)
        if (signedIn != null) {
            myEmail = presenter.loadMyEmail()
            // The food restrictions of the profile of the account: the person consented to them already.
            (presenter.loadAccount(tournament.id, signedIn.emaId) as? AppResult.Success)?.value?.foodRestrictions?.takeIf { it.isNotBlank() }?.let {
                food = it
                consent = true
            }
        }
        me = signedIn
        loaded = true
    }
    LaunchedEffect(picked) {
        val chosen = picked ?: return@LaunchedEffect
        if (me != null || chosen.emaId in withAccount) return@LaunchedEffect
        checking = true
        // Without an answer the form goes on: the server refuses the registration all the same.
        (presenter.loadAccount(tournament.id, chosen.emaId) as? AppResult.Success)?.value?.let { if (it.hasAccount) withAccount = withAccount + chosen.emaId }
        checking = false
    }
    error?.let { AppErrorDialog(it, onDismiss = { error = null }) }
    val person = me ?: picked
    val signInNeeded = me == null && picked?.let { it.emaId in withAccount } == true
    TrackedDialog("Register") {
        AlertDialog(
            onDismissRequest = { if (!busy) onDismiss() },
            title = { MtsDialogTitle(stringResource(Res.string.preg_register_title), subtitle = tournament.name) },
            text = {
                Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // The first load shows the logo with a progress. A check or a save shows the bar.
                    if (!loaded) {
                        AppLoadingCompact()
                    } else if (busy || checking) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    val signedInPerson = me
                    if (signedInPerson != null) {
                        MtsDialogText(stringResource(Res.string.preg_register_check))
                        OwnDataCard(signedInPerson, myEmail)
                    } else if (loaded) {
                        val chosen = picked
                        if (chosen == null) Text(stringResource(Res.string.preg_register_info), style = MaterialTheme.typography.bodySmall)
                        if (chosen != null) {
                            PickedEmaPlayerRow(chosen.emaId, chosen) {
                                TextButton(onClick = { picked = null }, enabled = !busy, modifier = Modifier.testTag("registration-unpick")) { ButtonText(stringResource(Res.string.action_cancel)) }
                            }
                        } else {
                            RegistrationFieldTitle(stringResource(Res.string.preg_search_ema))
                            EmaPlayerSearchField(
                                query = query,
                                onQueryChange = { query = it },
                                players = registry,
                                onPick = { picked = it },
                                noMatchesText = stringResource(Res.string.preg_no_matches),
                                placeholder = stringResource(Res.string.preg_pick_hint),
                                fieldTag = "registration-ema-search",
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (chosen != null && signInNeeded) {
                            SignInNeededCard(chosen, tournament.venue.contactEmail)
                        } else {
                            RegistrationFieldTitle(stringResource(Res.string.preg_email))
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it.trim() },
                                supportingText = { Text(stringResource(Res.string.preg_email_hint)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("registration-email"),
                            )
                        }
                    }
                    if (loaded && !signInNeeded) {
                        if (fields.isNotEmpty()) {
                            HorizontalDivider()
                            RegistrationExtrasForm(fields, extras, { extras = it }, settings?.currency.orEmpty(), enabled = !busy)
                        }
                        FoodFields(food, { food = it }, consent, { consent = it }, toProfile = me != null)
                        if (settings != null) RegistrationExtrasTotal(settings.feeCents, settings.currency, fields, extras)
                    }
                    MtsDialogScrollButtons {
                        if (signInNeeded) {
                            Button(onClick = onSignIn, modifier = Modifier.testTag("registration-sign-in")) { ButtonText(stringResource(Res.string.preg_sign_in)) }
                        } else {
                            Button(
                                enabled = !busy &&
                                    !checking &&
                                    person != null &&
                                    (me != null || email.contains('@')) &&
                                    (food.isBlank() || consent) &&
                                    RegistrationExtras.firstMissing(fields, extras) == null,
                                onClick = {
                                    val chosen = person ?: return@Button
                                    busy = true
                                    scope.launch {
                                        when (val result = presenter.register(tournament.id, RegisterRequest(chosen.emaId, email, food, consent, RegistrationExtras.clean(fields, extras)))) {
                                            is AppResult.Success -> onDone(result.value)
                                            is AppResult.Failure -> {
                                                val refusal = result.error as? AppError.Registration
                                                // The account showed up after the check: the form asks to sign in, with no error.
                                                if (refusal?.code == RegistrationErrorCode.SIGN_IN_REQUIRED && me == null) {
                                                    withAccount = withAccount + chosen.emaId
                                                } else {
                                                    error = result.error.toUiText()
                                                }
                                            }
                                        }
                                        busy = false
                                    }
                                },
                                modifier = Modifier.testTag("registration-submit"),
                            ) { ButtonText(stringResource(if (me != null) Res.string.preg_confirm else Res.string.preg_register)) }
                        }
                        TextButton(onClick = onDismiss, enabled = !busy) { ButtonText(stringResource(Res.string.action_cancel)) }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

/** The data of the signed-in person that the registration takes from its account. It changes in the profile. */
@Composable
private fun OwnDataCard(person: Player, email: String?) {
    Card(
        Modifier.fillMaxWidth().testTag("registration-own-data"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (person.country.isNotBlank()) CountryFlag(code = person.country, width = 20.dp)
                Text(person.displayName.ifBlank { person.emaId }, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
            Text(stringResource(Res.string.preg_ema, person.emaId), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // The app font has no @ sign, so the email uses the system font.
            if (!email.isNullOrBlank()) Text(email, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Default, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * The picked EMA number has an account: the person signs in to register. If it does not remember the account, it
 * changes the password from the sign-in screen, or writes to the organization. Nothing of the account shows here.
 */
@Composable
private fun SignInNeededCard(person: Player, contactEmail: String) {
    val openEmail = rememberOpenLink(TelemetryLink.ORGANIZER_EMAIL)
    Card(
        Modifier.fillMaxWidth().testTag("registration-sign-in-needed"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MtsTheme.colors.link),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AccountCircle, contentDescription = null, tint = MtsTheme.colors.link)
                Text(
                    stringResource(Res.string.preg_has_account_title, person.displayName.ifBlank { person.emaId }),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(stringResource(Res.string.preg_has_account), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(Res.string.preg_has_account_forgot), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (contactEmail.isNotBlank()) {
                TextButton(onClick = { openEmail("mailto:$contactEmail") }, modifier = Modifier.testTag("registration-contact")) {
                    Icon(Icons.Default.Email, contentDescription = null, Modifier.size(18.dp))
                    ButtonText(stringResource(Res.string.preg_contact_organization), Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

/**
 * The private field of the food restrictions, with the consent that it needs. Only the organizers see it. With an
 * account ([toProfile]) it says that the profile keeps it for the next registrations (Ernesto, 2026-12-02).
 */
@Composable
private fun FoodFields(food: String, onFood: (String) -> Unit, consent: Boolean, onConsent: (Boolean) -> Unit, toProfile: Boolean = false) {
    RegistrationFieldTitle(stringResource(Res.string.preg_food))
    OutlinedTextField(
        value = food,
        onValueChange = { onFood(it.take(MAX_FOOD_RESTRICTIONS_LENGTH)) },
        supportingText = { Text(stringResource(if (toProfile) Res.string.preg_food_hint_profile else Res.string.preg_food_hint)) },
        modifier = Modifier.fillMaxWidth().testTag("registration-food"),
    )
    if (food.isNotBlank()) {
        MtsCheckboxRow(
            text = stringResource(Res.string.preg_consent),
            checked = consent,
            onCheckedChange = onConsent,
            modifier = Modifier.testTag("registration-consent"),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/**
 * The own registration: the extra options, the food restrictions, the team, and the cancellation. After the draw
 * ([afterDraw]) only the extra options and the food restrictions change: there is no team to set up and no place to
 * leave.
 */
@Composable
internal fun ManageRegistrationDialog(
    tournament: Tournament,
    settings: RegistrationSettings?,
    own: OwnRegistration,
    list: TournamentRegistrations?,
    onChanged: (OwnRegistration) -> Unit,
    onCancelled: () -> Unit,
    onDismiss: () -> Unit,
    afterDraw: Boolean = false,
) {
    val presenter = koinInject<PlayerRegistrationPresenter>()
    val scope = rememberCoroutineScope()
    val tournamentId = tournament.id
    var food by remember(own.emaId) { mutableStateOf(own.foodRestrictions) }
    var consent by remember(own.emaId) { mutableStateOf(own.foodRestrictions.isNotBlank()) }
    var signedIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { signedIn = presenter.signedIn() }
    val fields = settings?.extras.orEmpty()
    var extras by remember(own.emaId, own.extras) { mutableStateOf(own.extras) }
    val locked = lockedExtras(tournament, settings)
    val extrasChanged = RegistrationExtras.clean(fields, extras) != RegistrationExtras.clean(fields, own.extras)
    var teamName by remember(own.teamId) { mutableStateOf(list?.teams?.firstOrNull { it.id == own.teamId }?.name.orEmpty()) }
    var member by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    var confirmCancel by remember { mutableStateOf(false) }
    val team = list?.teams?.firstOrNull { it.id == own.teamId }
    val isCaptain = team?.captainEmaId == own.emaId

    fun run(block: suspend () -> AppResult<OwnRegistration>) = scope.launch {
        busy = true
        when (val result = block()) {
            is AppResult.Success -> onChanged(result.value)
            is AppResult.Failure -> error = result.error.toUiText()
        }
        busy = false
    }
    error?.let { AppErrorDialog(it, onDismiss = { error = null }) }
    if (confirmCancel) {
        TrackedDialog("CancelRegistration") {
            AlertDialog(
                onDismissRequest = { confirmCancel = false },
                title = { MtsDialogTitle(stringResource(Res.string.preg_cancel_title)) },
                text = { MtsDialogText(stringResource(Res.string.preg_cancel_message)) },
                confirmButton = {
                    MtsDialogButtons {
                        Button(
                            colors = MtsButtons.destructiveColors(),
                            onClick = {
                                confirmCancel = false
                                scope.launch {
                                    when (val result = presenter.cancel(tournamentId)) {
                                        is AppResult.Success -> onCancelled()
                                        is AppResult.Failure -> error = result.error.toUiText()
                                    }
                                }
                            },
                        ) { ButtonText(stringResource(Res.string.preg_cancel_confirm)) }
                        TextButton(onClick = { confirmCancel = false }) { ButtonText(stringResource(Res.string.action_cancel)) }
                    }
                },
            )
        }
        return
    }
    TrackedDialog("ManageRegistration") {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { MtsDialogTitle(stringResource(Res.string.preg_manage_title), subtitle = "${own.name} · ${if (own.emaPending) stringResource(Res.string.preg_ema_pending) else own.emaId}") },
            text = {
                Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (own.sharedEmail) {
                        Text(
                            stringResource(Res.string.preg_shared_email_note, own.email),
                            style = MaterialTheme.typography.bodySmall,
                            color = MtsTheme.colors.warning,
                            modifier = Modifier.testTag("registration-shared-email"),
                        )
                        HorizontalDivider()
                    }
                    if (fields.isNotEmpty()) {
                        RegistrationExtrasForm(fields, extras, { extras = it }, settings?.currency.orEmpty(), lockedIds = locked, enabled = !busy)
                    }
                    FoodFields(food, { food = it }, consent, { consent = it }, toProfile = signedIn)
                    if (settings != null) RegistrationExtrasTotal(settings.feeCents, settings.currency, fields, extras)
                    if (!afterDraw && list?.isTeams == true) {
                        HorizontalDivider()
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Groups, contentDescription = null)
                            Text(stringResource(Res.string.preg_team), style = MaterialTheme.typography.titleSmall)
                        }
                        Text(stringResource(Res.string.preg_team_info, REGISTRATION_TEAM_SIZE), style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = teamName,
                            onValueChange = { teamName = it.take(MAX_REGISTRATION_TEAM_NAME_LENGTH) },
                            label = { Text(stringResource(Res.string.preg_team_name)) },
                            singleLine = true,
                            enabled = team == null || isCaptain,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (team == null) {
                            TextButton(enabled = !busy && teamName.isNotBlank(), onClick = { run { presenter.createTeam(tournamentId, teamName) } }) {
                                ButtonText(stringResource(Res.string.preg_create_team))
                            }
                        } else {
                            if (isCaptain && teamName.isNotBlank() && teamName != team.name) {
                                TextButton(enabled = !busy, onClick = { run { presenter.renameTeam(tournamentId, teamName) } }) { ButtonText(stringResource(Res.string.preg_rename_team)) }
                            }
                            team.members.forEach { emaId ->
                                val name = list.registrations.firstOrNull { it.emaId == emaId }?.name ?: emaId
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (emaId == team.captainEmaId) stringResource(Res.string.preg_captain, name) else name,
                                        Modifier.weight(1f),
                                    )
                                    if (isCaptain && emaId != own.emaId) {
                                        TextButton(enabled = !busy, onClick = { run { presenter.removeMember(tournamentId, emaId) } }) {
                                            ButtonText(stringResource(Res.string.preg_remove_member))
                                        }
                                    }
                                }
                            }
                            if (isCaptain && team.members.size < REGISTRATION_TEAM_SIZE) {
                                OutlinedTextField(
                                    value = member,
                                    onValueChange = { member = it.filter(Char::isDigit).take(8) },
                                    label = { Text(stringResource(Res.string.preg_add_member)) },
                                    supportingText = { Text(stringResource(Res.string.preg_add_member_hint)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                TextButton(enabled = !busy && member.length == 8, onClick = {
                                    val emaId = member
                                    member = ""
                                    run { presenter.addMember(tournamentId, emaId) }
                                }) { ButtonText(stringResource(Res.string.preg_add_member)) }
                            }
                            TextButton(enabled = !busy, onClick = { run { presenter.leaveTeam(tournamentId) } }) { ButtonText(stringResource(Res.string.preg_leave_team)) }
                        }
                    }
                    // The buttons go at the end of the form, inside its scroll (Ernesto, 29-nov).
                    MtsDialogScrollButtons {
                        Button(
                            enabled = !busy &&
                                (food.isBlank() || consent) &&
                                (food != own.foodRestrictions || extrasChanged) &&
                                RegistrationExtras.firstMissing(fields, extras) == null,
                            onClick = { run { presenter.saveOwn(tournamentId, food, consent, if (extrasChanged) RegistrationExtras.clean(fields, extras) else null) } },
                            modifier = Modifier.testTag("registration-save"),
                        ) { ButtonText(stringResource(Res.string.preg_save)) }
                        TextButton(onClick = onDismiss) { ButtonText(stringResource(Res.string.preg_close)) }
                        if (!afterDraw) {
                            OutlinedButton(
                                onClick = { confirmCancel = true },
                                colors = MtsButtons.destructiveOutlinedColors(),
                                border = MtsButtons.destructiveBorder(),
                                modifier = Modifier.testTag("registration-cancel"),
                            ) { ButtonText(stringResource(Res.string.preg_cancel)) }
                        }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

/** The local date of the venue today, as yyyy-MM-dd: the day that decides whether an option can still change. */
internal fun venueToday(tournament: Tournament): String = tournament.currentVenueDateTime().date.toString()

/** The extra options that the person can no longer change today. */
internal fun lockedExtras(tournament: Tournament, settings: RegistrationSettings?): Set<String> {
    val today = venueToday(tournament)
    return settings?.extras.orEmpty().filter { RegistrationExtras.isLocked(it, today, tournament.eventStartDate) }.map { it.id }.toSet()
}

/**
 * The last day on which the person can still change one of its options: the latest of their own last days, never
 * past the day before the tournament. Null when everything is closed or there is no day to say.
 */
internal fun lastChangeDay(tournament: Tournament, settings: RegistrationSettings?): String? {
    val dayBefore = tournament.eventStartDate?.let { runCatching { LocalDate.parse(it).minus(1, DateTimeUnit.DAY).toString() }.getOrNull() }
    val locked = lockedExtras(tournament, settings)
    val open = settings?.extras.orEmpty().filter { it.id !in locked }
    if (open.isEmpty()) return null
    val days = open.map { field -> listOfNotNull(field.changeUntil, dayBefore).minOrNull() }
    // An option without any last day keeps the whole sentence out: it has no day to say.
    if (days.any { it == null }) return null
    return days.filterNotNull().maxOrNull()
}

/** The lines of the fee and of the answers, with the total and the last day to change them. Nothing without them. */
@Composable
private fun OwnExtrasLines(own: OwnRegistration, tournament: Tournament, settings: RegistrationSettings?) {
    if (!RegistrationExtras.hasAny(settings) || settings == null) return
    Column(Modifier.fillMaxWidth().testTag("registration-own-extras"), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
        RegistrationExtrasSummary(settings.feeCents, settings.currency, settings.extras, own.extras)
        lastChangeDay(tournament, settings)?.let { day ->
            Text(
                stringResource(Res.string.preg_extras_until, formatLocalizedDate(day)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * After the draw, the own registration in the Info tab: what the person pays and its options, with Edit while an
 * option can still change. Nothing for a tournament without fee and options, or for a person without a registration.
 */
@Composable
internal fun OwnRegistrationInfoCard(tournament: Tournament) {
    val settings = tournament.registration
    if (!RegistrationExtras.hasAny(settings)) return
    val presenter = koinInject<PlayerRegistrationPresenter>()
    var own by remember(tournament.id) { mutableStateOf<OwnRegistration?>(null) }
    var managing by remember { mutableStateOf(false) }
    LaunchedEffect(tournament.id) {
        (presenter.loadOwn(tournament.id) as? AppResult.Success)?.let { own = it.value }
    }
    val mine = own?.takeIf { it.status != RegistrationStatus.PENDING } ?: return
    Card(Modifier.entrance().fillMaxWidth().testTag("registration-own-info"), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                Icon(Icons.Default.HowToReg, contentDescription = null, tint = MtsTheme.colors.link)
                Text(stringResource(Res.string.preg_own_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Button(onClick = { managing = true }, modifier = Modifier.testTag("registration-manage")) {
                    Icon(Icons.Default.Edit, contentDescription = null, Modifier.size(18.dp))
                    ButtonText(stringResource(Res.string.preg_edit), Modifier.padding(start = MtsTheme.spacing.sm))
                }
            }
            OwnExtrasLines(mine, tournament, settings)
        }
    }
    if (managing) {
        ManageRegistrationDialog(
            tournament = tournament,
            settings = settings,
            own = mine,
            list = null,
            onChanged = { own = it },
            onCancelled = { managing = false },
            onDismiss = { managing = false },
            afterDraw = true,
        )
    }
}

/**
 * The EMA number of the own registration is pending: from the country of the tournament the organization asks the
 * federation for it; from another country the person gets it and writes it here ([onEmaNumber]).
 */
@Composable
private fun OwnEmaPending(own: OwnRegistration, onEmaNumber: () -> Unit) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm), modifier = Modifier.testTag("registration-ema-pending")) {
        Icon(Icons.Default.Badge, contentDescription = null, tint = MtsTheme.colors.warning, modifier = Modifier.size(20.dp))
        Text(
            stringResource(if (own.emaSelfManaged) Res.string.preg_mine_ema_other else Res.string.preg_mine_ema_same),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
    }
    if (own.emaSelfManaged && own.status != RegistrationStatus.PENDING) {
        OutlinedButton(onClick = onEmaNumber, modifier = Modifier.testTag("registration-ema-number")) {
            ButtonText(stringResource(Res.string.preg_ema_number_have))
        }
    }
}

/**
 * The person from another country finds the EMA number that its federation gave it, with the same EMA search as
 * the registration. [onSave] gives an error or null.
 */
@Composable
private fun OwnEmaNumberDialog(loadRegistry: suspend () -> List<Player>, onSave: suspend (String) -> UiText?, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var registry by remember { mutableStateOf<List<Player>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<Player?>(null) }
    val emaId = picked?.emaId.orEmpty()
    LaunchedEffect(Unit) { registry = loadRegistry() }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    error?.let { AppErrorDialog(it, onDismiss = { error = null }) }
    TrackedDialog("OwnEmaNumber") {
        AlertDialog(
            onDismissRequest = { if (!busy) onDismiss() },
            title = { MtsDialogTitle(stringResource(Res.string.preg_ema_number_title)) },
            text = {
                Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    MtsDialogText(stringResource(Res.string.preg_ema_number_info))
                    RegistrationFieldTitle(stringResource(Res.string.preg_ema_number_field))
                    val chosen = picked
                    if (chosen == null) {
                        EmaPlayerSearchField(
                            query = query,
                            onQueryChange = { query = it },
                            players = registry,
                            onPick = { picked = it },
                            noMatchesText = stringResource(Res.string.preg_no_matches),
                            placeholder = stringResource(Res.string.preg_pick_hint),
                            enabled = !busy,
                            fieldTag = "registration-ema-number-field",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        PickedEmaPlayerRow(chosen.emaId, chosen) {
                            TextButton(onClick = { picked = null }, enabled = !busy, modifier = Modifier.testTag("registration-ema-number-change")) {
                                ButtonText(stringResource(Res.string.action_cancel))
                            }
                        }
                    }
                    MtsDialogScrollButtons {
                        Button(
                            enabled = !busy && emaId.isNotEmpty(),
                            onClick = {
                                busy = true
                                scope.launch {
                                    error = onSave(emaId)
                                    busy = false
                                }
                            },
                            modifier = Modifier.testTag("registration-ema-number-save"),
                        ) { ButtonText(stringResource(Res.string.preg_save)) }
                        TextButton(onClick = onDismiss, enabled = !busy) { ButtonText(stringResource(Res.string.action_cancel)) }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

/** The details for the EMA registration of a person from the country of the tournament: all of them are needed. */
internal data class EmaDetailsForm(
    val nationalId: String = "",
    val address: String = "",
    val postalCode: String = "",
    val phone: String = "",
) {
    val isComplete: Boolean get() = listOf(nationalId, address, postalCode, phone).all { it.isNotBlank() }
}

/**
 * A person without an EMA number registers with the number pending (Ernesto, 2026-12-01): the same form as a
 * registration, with the name and the country in place of the EMA number. Only the federation of its country registers
 * it at the EMA: from the country of the tournament it gives the details for the federation (national ID, address,
 * postal code, phone and an optional photo); from another country it reads that it gets the number itself, before the
 * close, or loses the place. See docs/registrations.md, "Without an EMA number".
 */
@Composable
private fun NoEmaRegisterDialog(tournament: Tournament, settings: RegistrationSettings?, onDone: (RegisterResult) -> Unit, onDismiss: () -> Unit) {
    val presenter = koinInject<PlayerRegistrationPresenter>()
    val scope = rememberCoroutineScope()
    var accountEmail by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var country by remember { mutableStateOf<String?>(null) }
    var email by remember { mutableStateOf("") }
    var details by remember { mutableStateOf(EmaDetailsForm()) }
    var photo by remember { mutableStateOf<SelectedImage?>(null) }
    var food by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }
    val fields = settings?.extras.orEmpty()
    var extras by remember { mutableStateOf(RegistrationExtras.defaults(fields)) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    LaunchedEffect(Unit) {
        accountEmail = presenter.accountEmail()
        // A signed-in account starts with the food restrictions of its profile: the person consented to them already.
        if (accountEmail != null) {
            presenter.profileFood()?.takeIf { it.isNotBlank() && food.isBlank() }?.let {
                food = it
                consent = true
            }
        }
    }
    error?.let { AppErrorDialog(it, onDismiss = { error = null }) }
    val chosen = country
    val sameCountry = chosen != null && sameCountryAs(chosen, tournament.hostCountry, ::normalizedFlagCountryCode)
    TrackedDialog("NoEmaRegister") {
        AlertDialog(
            onDismissRequest = { if (!busy) onDismiss() },
            title = { MtsDialogTitle(stringResource(Res.string.preg_no_ema_title), subtitle = tournament.name) },
            text = {
                Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(stringResource(Res.string.preg_no_ema_info), style = MaterialTheme.typography.bodySmall)
                    RegistrationFieldTitle(stringResource(Res.string.preg_name))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(80) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("no-ema-name"),
                    )
                    RegistrationFieldTitle(stringResource(Res.string.preg_no_ema_country))
                    CountrySelectField(
                        selectedCode = country,
                        onCountrySelected = { country = it },
                        label = stringResource(Res.string.preg_no_ema_country),
                        required = true,
                        modifier = Modifier.fillMaxWidth().testTag("no-ema-country"),
                    )
                    // With a session the email is the one of the account, already filled in: the server uses it.
                    val ownEmail = accountEmail
                    RegistrationFieldTitle(stringResource(Res.string.preg_email))
                    OutlinedTextField(
                        value = ownEmail ?: email,
                        onValueChange = { if (ownEmail == null) email = it.trim() },
                        readOnly = ownEmail != null,
                        supportingText = { Text(stringResource(if (ownEmail != null) Res.string.preg_email_account else Res.string.preg_email_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth().testTag("no-ema-email"),
                    )
                    when {
                        chosen == null -> Text(stringResource(Res.string.preg_no_ema_choose_country), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        sameCountry -> EmaDetailsFields(details, { details = it }, photo, { photo = it }, name)
                        else -> OtherCountryNotice(settings?.closesOn)
                    }
                    if (fields.isNotEmpty()) {
                        HorizontalDivider()
                        RegistrationExtrasForm(fields, extras, { extras = it }, settings?.currency.orEmpty(), enabled = !busy)
                    }
                    FoodFields(food, { food = it }, consent, { consent = it }, toProfile = accountEmail != null)
                    if (settings != null) RegistrationExtrasTotal(settings.feeCents, settings.currency, fields, extras)
                    MtsDialogScrollButtons {
                        Button(
                            enabled = !busy &&
                                name.trim().length >= 2 &&
                                chosen != null &&
                                (accountEmail != null || email.contains('@')) &&
                                (!sameCountry || details.isComplete) &&
                                (food.isBlank() || consent) &&
                                RegistrationExtras.firstMissing(fields, extras) == null,
                            onClick = {
                                val code = chosen ?: return@Button
                                busy = true
                                scope.launch {
                                    val request = NoEmaRegistrationRequest(
                                        name = name,
                                        country = code,
                                        email = accountEmail ?: email,
                                        foodRestrictions = food,
                                        consent = consent,
                                        extras = RegistrationExtras.clean(fields, extras),
                                        nationalId = if (sameCountry) details.nationalId else "",
                                        address = if (sameCountry) details.address else "",
                                        postalCode = if (sameCountry) details.postalCode else "",
                                        phone = if (sameCountry) details.phone else "",
                                        photo = photo?.takeIf { sameCountry }?.let { RegistrationPhoto(it.contentType, it.bytes) },
                                    )
                                    when (val result = presenter.registerWithoutEma(tournament.id, request)) {
                                        is AppResult.Success -> onDone(result.value)
                                        is AppResult.Failure -> error = result.error.toUiText()
                                    }
                                    busy = false
                                }
                            },
                            modifier = Modifier.testTag("no-ema-submit"),
                        ) { ButtonText(stringResource(Res.string.preg_register)) }
                        TextButton(onClick = onDismiss, enabled = !busy) { ButtonText(stringResource(Res.string.action_cancel)) }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

/** What the federation needs, with what happens next. Only for a person from the country of the tournament. */
@Composable
private fun EmaDetailsFields(
    details: EmaDetailsForm,
    onDetails: (EmaDetailsForm) -> Unit,
    photo: SelectedImage?,
    onPhoto: (SelectedImage?) -> Unit,
    name: String,
) {
    NoEmaNotice(
        title = stringResource(Res.string.preg_no_ema_same_title),
        text = stringResource(Res.string.preg_no_ema_same),
        color = MtsTheme.colors.link,
        modifier = Modifier.testTag("no-ema-same-country"),
    )
    @Composable
    fun field(title: StringResource, value: String, tag: String, keyboard: KeyboardType = KeyboardType.Text, onValue: (String) -> Unit) {
        RegistrationFieldTitle(stringResource(title))
        OutlinedTextField(
            value = value,
            onValueChange = onValue,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            modifier = Modifier.fillMaxWidth().testTag(tag),
        )
    }
    field(Res.string.preg_national_id, details.nationalId, "no-ema-national-id") { onDetails(details.copy(nationalId = it.take(40))) }
    field(Res.string.preg_address, details.address, "no-ema-address") { onDetails(details.copy(address = it.take(200))) }
    field(Res.string.preg_postal_code, details.postalCode, "no-ema-postal-code") { onDetails(details.copy(postalCode = it.take(20))) }
    field(Res.string.preg_phone, details.phone, "no-ema-phone", KeyboardType.Phone) { onDetails(details.copy(phone = it.take(40))) }
    RegistrationFieldTitle(stringResource(Res.string.preg_photo_optional))
    PhotoEditor(
        photoUrl = photo?.dataUrl,
        hasOwnPhoto = photo != null,
        name = name,
        onUpload = { contentType, bytes ->
            onPhoto(SelectedImage("photo", contentType, bytes))
            null
        },
        onRemove = {
            onPhoto(null)
            null
        },
        photoSize = 96.dp,
        showSourceInfo = false,
        modifier = Modifier.fillMaxWidth().testTag("no-ema-photo"),
    )
    Text(stringResource(Res.string.preg_private_details), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** A person from another country: it gets its EMA number itself, before the close, or it loses the place. */
@Composable
private fun OtherCountryNotice(closesOn: String?) {
    val deadline = if (closesOn != null) {
        stringResource(Res.string.preg_no_ema_other_deadline, formatLocalizedDate(closesOn))
    } else {
        stringResource(Res.string.preg_no_ema_other_deadline_open)
    }
    NoEmaNotice(
        title = stringResource(Res.string.preg_no_ema_other_title),
        text = "${stringResource(Res.string.preg_no_ema_other)}\n$deadline",
        color = MtsTheme.colors.warning,
        modifier = Modifier.testTag("no-ema-other-country"),
    )
}

/** A notice of the dialog: a title with an icon in [color], and its text, on a card with a border of that color. */
@Composable
private fun NoEmaNotice(title: String, text: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, color),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                Icon(Icons.Default.Badge, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = color)
            }
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Opens a registration link of the web after the splash: it confirms the email of a link of the emails. */
@Composable
internal fun rememberRegistrationLinkOpener(navController: NavHostController): suspend (RegistrationLink) -> Unit {
    val presenter = koinInject<PlayerRegistrationPresenter>()
    val tables = koinInject<TableQrLinkPresenter>()
    return { link ->
        val tournamentId = when (val result = presenter.resolveLink(link)) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> link.tournamentId
        }
        if (tournamentId != null) {
            navController.navigate(TournamentRoute(tournamentId, myTables = link.myTable))
            // The QR of the tournament opens the table of the player over My tables, so Back shows them.
            if (link.myTable) tables.find(tournamentId)?.let { navController.navigate(it) }
        }
    }
}

/**
 * What an address of the site opens in the Android app, which takes every address of mts.mahjongmadrid.com (App Links,
 * docs/table-qr.md). The web keeps one address while the player moves around, so these are its only entry addresses.
 */
sealed interface SiteLink {
    /** `/`: the tournaments. */
    data object Home : SiteLink

    /** `/admin/...`: the management part. */
    data object Admin : SiteLink

    /** `/support`: the support form over the tournaments. */
    data object Support : SiteLink

    /** `/t/<id>` or `/?tournament=<id>`: that tournament, like a shared link of the web. */
    data class Tournament(val tournamentId: String) : SiteLink

    /** `/<slug>`, `/registration?...`, `/<slug>/my-table`...: see [registrationLinkOf]. */
    data class Registration(val link: RegistrationLink) : SiteLink

    /** A page that is not the app (the privacy policy, the Green Book, the version, the API docs): the browser opens it. */
    data object Browser : SiteLink
}

/** The [SiteLink] of an address of the site. [path] is the path without the query, [query] its decoded parameters. */
fun siteLinkOf(path: String, query: Map<String, String>): SiteLink {
    val parts = path.trim('/').split('/').filter { it.isNotEmpty() }
    registrationLinkOf(path, query)?.let { return SiteLink.Registration(it) }
    return when {
        parts.isEmpty() -> query["tournament"]?.takeIf { it.isNotBlank() }?.let { SiteLink.Tournament(it) } ?: SiteLink.Home
        parts[0] == "admin" -> SiteLink.Admin
        parts.size == 1 && parts[0] == "support" -> SiteLink.Support
        parts.size == 2 && parts[0] == "t" -> SiteLink.Tournament(parts[1])
        else -> SiteLink.Browser
    }
}
