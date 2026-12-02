package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.SideEffect
import com.etologic.mahjongtournamentsuite.domain.repository.showCachedThenCheck
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Country
import com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerDeleteOutcome
import com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerDeleteResult
import com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerTournaments
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.presentation.components.AdminSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppEmptyState
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableDivider
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableRow
import com.etologic.mahjongtournamentsuite.presentation.components.EmaCountryDropdown
import com.etologic.mahjongtournamentsuite.presentation.components.FilterGroup
import com.etologic.mahjongtournamentsuite.presentation.components.FocusHighlightContainer
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollTabs
import com.etologic.mahjongtournamentsuite.presentation.components.LazyColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.LoadMissingSession
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.LocalHideOnScroll
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTextField
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.ProfilePhoto
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.ShowTabsAtTop
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormDialog
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormSection
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormSectionStatus
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentOptionSwitch
import com.etologic.mahjongtournamentsuite.presentation.components.activateOnEnter
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.components.hideOnScroll
import com.etologic.mahjongtournamentsuite.presentation.components.rememberCountryNames
import com.etologic.mahjongtournamentsuite.presentation.components.rememberHideOnScrollState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentLazyListState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.rememberTournamentFormState
import com.etologic.mahjongtournamentsuite.presentation.components.requestFocusIfAttached
import com.etologic.mahjongtournamentsuite.presentation.components.toDigitsInput
import com.etologic.mahjongtournamentsuite.presentation.components.verticalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.platform.SelectedImage
import com.etologic.mahjongtournamentsuite.presentation.platform.rememberImagePicker
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerBasePresenter
import com.etologic.mahjongtournamentsuite.presentation.store.AppMemoryStore
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.normalizeSearchText
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.all_countries
import mahjongtournamentsuite.adminapp.generated.resources.choose_a_player_in_the_list
import mahjongtournamentsuite.adminapp.generated.resources.clear
import mahjongtournamentsuite.adminapp.generated.resources.close
import mahjongtournamentsuite.adminapp.generated.resources.country
import mahjongtournamentsuite.adminapp.generated.resources.create
import mahjongtournamentsuite.adminapp.generated.resources.done
import mahjongtournamentsuite.adminapp.generated.resources.edit
import mahjongtournamentsuite.adminapp.generated.resources.edit_player
import mahjongtournamentsuite.adminapp.generated.resources.ema_number
import mahjongtournamentsuite.adminapp.generated.resources.filter_by_code
import mahjongtournamentsuite.adminapp.generated.resources.filter_deactivated
import mahjongtournamentsuite.adminapp.generated.resources.filter_hidden
import mahjongtournamentsuite.adminapp.generated.resources.filter_with_photo
import mahjongtournamentsuite.adminapp.generated.resources.filters
import mahjongtournamentsuite.adminapp.generated.resources.first_name
import mahjongtournamentsuite.adminapp.generated.resources.hide_player
import mahjongtournamentsuite.adminapp.generated.resources.last_name
import mahjongtournamentsuite.adminapp.generated.resources.name
import mahjongtournamentsuite.adminapp.generated.resources.new_player
import mahjongtournamentsuite.adminapp.generated.resources.no_country
import mahjongtournamentsuite.adminapp.generated.resources.no_player_photo
import mahjongtournamentsuite.adminapp.generated.resources.no_player_selected
import mahjongtournamentsuite.adminapp.generated.resources.only_admins_can_edit_the_player
import mahjongtournamentsuite.adminapp.generated.resources.photo
import mahjongtournamentsuite.adminapp.generated.resources.photo_choose
import mahjongtournamentsuite.adminapp.generated.resources.photo_choose_new
import mahjongtournamentsuite.adminapp.generated.resources.photo_error_size
import mahjongtournamentsuite.adminapp.generated.resources.photo_error_type
import mahjongtournamentsuite.adminapp.generated.resources.photo_of
import mahjongtournamentsuite.adminapp.generated.resources.player
import mahjongtournamentsuite.adminapp.generated.resources.player_active
import mahjongtournamentsuite.adminapp.generated.resources.player_base_countries
import mahjongtournamentsuite.adminapp.generated.resources.player_base_players
import mahjongtournamentsuite.adminapp.generated.resources.player_disabled
import mahjongtournamentsuite.adminapp.generated.resources.player_disabled_description
import mahjongtournamentsuite.adminapp.generated.resources.player_error_country
import mahjongtournamentsuite.adminapp.generated.resources.player_error_ema_digits
import mahjongtournamentsuite.adminapp.generated.resources.player_error_ema_exists
import mahjongtournamentsuite.adminapp.generated.resources.player_error_ema_required
import mahjongtournamentsuite.adminapp.generated.resources.player_error_first_name
import mahjongtournamentsuite.adminapp.generated.resources.player_error_last_name
import mahjongtournamentsuite.adminapp.generated.resources.player_error_required_fields
import mahjongtournamentsuite.adminapp.generated.resources.player_hidden
import mahjongtournamentsuite.adminapp.generated.resources.player_hidden_from_public
import mahjongtournamentsuite.adminapp.generated.resources.player_hidden_from_public_description
import mahjongtournamentsuite.adminapp.generated.resources.player_public
import mahjongtournamentsuite.adminapp.generated.resources.player_visible
import mahjongtournamentsuite.adminapp.generated.resources.players
import mahjongtournamentsuite.adminapp.generated.resources.reactivate_player
import mahjongtournamentsuite.adminapp.generated.resources.remove_country_filter
import mahjongtournamentsuite.adminapp.generated.resources.save
import mahjongtournamentsuite.adminapp.generated.resources.search_country
import mahjongtournamentsuite.adminapp.generated.resources.show_player
import mahjongtournamentsuite.adminapp.generated.resources.status
import mahjongtournamentsuite.adminapp.generated.resources.top_bar_ema_players
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedExtendedFloatingActionButton as ExtendedFloatingActionButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton as IconButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton as TextButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsFilterChip as FilterChip

/** Shared player base. All signed-in users can read it. Only admins can change it. */
@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
fun PlayerBaseScreen(navController: NavHostController) {
    val countryNameOf = rememberCountryNames()
    val presenter = koinInject<PlayerBasePresenter>()
    val store = koinInject<AppMemoryStore>()
    val scope = rememberCoroutineScope()
    val players by store.players.collectAsState()
    LoadMissingSession()
    val admin by store.adminStatus.collectAsState()
    // Super admins and club admins add EMA players of any country. Only super admins change or delete them.
    val canCreate = admin?.canCreateEmaPlayers == true
    val canEdit = admin?.canEditEmaPlayers == true
    val canEditEmaNumber = admin?.canEditEmaPlayers == true
    // Super admins select EMA players in the list and delete them in one go. Their accounts are never deleted.
    // A player with data in tournaments is deactivated instead, and the list shows it crossed out.
    val canDelete = admin?.canDeleteEmaPlayers == true
    var checkedEmaIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmDeleteOpen by remember { mutableStateOf(false) }
    var deleteWithData by remember { mutableStateOf<List<EmaPlayerTournaments>>(emptyList()) }
    var deleteResults by remember { mutableStateOf<List<EmaPlayerDeleteResult>?>(null) }
    var deleteResultPlayers by remember { mutableStateOf<List<Player>>(emptyList()) }
    var selectedEmaId by remember { mutableStateOf<String?>(null) }
    var emaId by remember { mutableStateOf("") }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var photoUrl by remember { mutableStateOf("") }
    var hiddenFromPublic by remember { mutableStateOf(false) }
    var disabled by remember { mutableStateOf(false) }
    var pendingPhoto by remember { mutableStateOf<SelectedImage?>(null) }
    var photoUploadRequested by remember { mutableStateOf(false) }
    var showNewPlayerDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showFiltersDialog by remember { mutableStateOf(false) }
    var newEmaId by remember { mutableStateOf("") }
    var newFirstName by remember { mutableStateOf("") }
    var newLastName by remember { mutableStateOf("") }
    // Null until the admin picks a country. An empty code is "No country" (a guest).
    var newCountry by remember { mutableStateOf<String?>(null) }
    var newPhoto by remember { mutableStateOf<SelectedImage?>(null) }
    var newPlayerError by remember { mutableStateOf<UiText?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCountryCodes by remember { mutableStateOf<Set<String>>(emptySet()) }
    // Only the players with a photo, so an admin reviews the photos quickly.
    var withPhotoOnly by remember { mutableStateOf(false) }
    // Only the players hidden from the public, or the deactivated ones. Both on show either.
    var hiddenOnly by remember { mutableStateOf(false) }
    var disabledOnly by remember { mutableStateOf(false) }
    var countryQuery by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    val selected = players.firstOrNull { it.emaId == selectedEmaId }
    val hasPlayerChanges = selected?.let { player ->
        emaId.trim() != player.emaId ||
            firstName.trim() != player.firstName ||
            lastName.trim() != player.lastName ||
            country.trim() != player.country ||
            hiddenFromPublic != player.hiddenFromPublic ||
            disabled != player.disabled ||
            pendingPhoto != null
    } == true
    var countries by remember { mutableStateOf<List<Country>>(emptyList()) }
    val existingPlayerCountryCodes = remember(players, countries) {
        players
            .map { it.country.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sortedBy { code ->
                normalizeSearchText(
                    countries.firstOrNull { it.code.equals(code, ignoreCase = true) }?.name ?: code,
                )
            }
    }
    val filteredPlayers = remember(players, searchQuery, selectedCountryCodes, withPhotoOnly, hiddenOnly, disabledOnly) {
        val query = normalizeSearchText(searchQuery.trim())
        players.filter {
            val matchesSearch = query.isEmpty() ||
                normalizeSearchText(it.emaId).contains(query) ||
                normalizeSearchText(it.displayName).contains(query)
            val matchesCountry = selectedCountryCodes.isEmpty() ||
                it.country.trim().uppercase() in selectedCountryCodes
            val matchesStatus = (!hiddenOnly && !disabledOnly) || (hiddenOnly && it.hiddenFromPublic) || (disabledOnly && it.disabled)
            matchesSearch && matchesCountry && matchesStatus && (!withPhotoOnly || !it.photoUrl.isNullOrBlank())
        }
    }
    val noCountryName = stringResource(Res.string.no_country)
    fun countryLabel(code: String): String = if (code.isEmpty()) {
        noCountryName
    } else {
        countryNameOf(code, countries.firstOrNull { it.code.equals(code, ignoreCase = true) }?.name ?: code)
    }
    // The list goes by country: a title for each country, in the order of their names, and its players under it.
    // The players with no country go last.
    val groupedEntries = filteredPlayers
        .groupBy { it.country.trim().uppercase() }
        .entries
        .sortedWith(compareBy({ it.key.isEmpty() }, { normalizeSearchText(countryLabel(it.key)) }))
        .flatMap { (code, group) ->
            listOf<PlayerBaseEntry>(PlayerBaseEntry.Header(code, group.size)) +
                group.mapIndexed { index, player -> PlayerBaseEntry.Item(player, index == 0, index == group.lastIndex) }
        }
    val orderedPlayers = groupedEntries.filterIsInstance<PlayerBaseEntry.Item>().map { it.player }
    // Only the players that the list shows count. A checked player that a filter hides stays out.
    val chosenEmaIds = filteredPlayers.map { it.emaId }.filter { it in checkedEmaIds }
    val filteredCountryCount = remember(filteredPlayers) {
        filteredPlayers
            .map { it.country.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .distinct()
            .size
    }
    val playerFocusRequesters = remember(orderedPlayers.map { it.emaId }) {
        orderedPlayers.map { FocusRequester() }
    }
    var playerFocusApplied by remember { mutableStateOf(false) }
    var lastFocusedPlayerEmaId by rememberSaveable { mutableStateOf<String?>(null) }
    val playersListState = rememberPersistentLazyListState("players")
    // A player that was just created or saved. The list scrolls to it once it is in the list.
    var scrollToEmaId by remember { mutableStateOf<String?>(null) }
    // Without the details beside the list (a phone, a narrow window), the details take the place of the list, so the
    // screen does not choose the first player by itself. The layout below says whether the details fit beside the list.
    var autoSelect by remember { mutableStateOf(false) }

    fun select(player: Player?) {
        selectedEmaId = player?.emaId
        emaId = player?.emaId.orEmpty()
        firstName = player?.firstName.orEmpty()
        lastName = player?.lastName.orEmpty()
        country = player?.country.orEmpty()
        photoUrl = player?.photoUrl.orEmpty()
        hiddenFromPublic = player?.hiddenFromPublic == true
        disabled = player?.disabled == true
        pendingPhoto = null
    }
    fun upsertPlayerLocally(previousEmaId: String, player: Player) {
        store.upsertBasePlayers(
            (players.filterNot { it.emaId == previousEmaId || it.emaId == player.emaId } + player)
                .sortedWith(compareBy(Player::lastName, Player::firstName, Player::emaId)),
        )
    }
    val imagePicker = rememberImagePicker(
        onImageSelected = { image ->
            val validationError = validatePlayerPhoto(image)
            if (validationError == null) {
                pendingPhoto = image
                photoUploadRequested = true
                error = null
            } else {
                error = validationError
            }
        },
        onError = { error = it },
    )
    val newPlayerImagePicker = rememberImagePicker(
        onImageSelected = { image ->
            val validationError = validatePlayerPhoto(image)
            if (validationError == null) {
                newPhoto = image
                newPlayerError = null
            } else {
                newPlayerError = validationError
            }
        },
        onError = { newPlayerError = it },
    )
    // The photo chosen in the form of the player is saved with the form, not at once as in the details.
    val editPhotoPicker = rememberImagePicker(
        onImageSelected = { image ->
            val validationError = validatePlayerPhoto(image)
            if (validationError == null) {
                pendingPhoto = image
                error = null
            } else {
                error = validationError
            }
        },
        onError = { error = it },
    )
    fun openNewPlayerDialog() {
        newEmaId = ""
        newFirstName = ""
        newLastName = ""
        newCountry = null
        newPhoto = null
        newPlayerError = null
        showNewPlayerDialog = true
    }

    // Before the delete, the server says which chosen players have data in tournaments. Those are deactivated instead.
    fun openDeleteConfirmation() = scope.launch {
        saving = true
        error = null
        when (val result = presenter.tournamentsOfEmaPlayers(chosenEmaIds)) {
            is AppResult.Success -> {
                deleteWithData = result.value
                confirmDeleteOpen = true
            }
            is AppResult.Failure -> error = result.error.toUiText()
        }
        saving = false
    }
    suspend fun loadAll(force: Boolean) {
        when (val result = presenter.loadPlayers(force)) {
            is AppResult.Success -> store.upsertBasePlayers(result.value)
            is AppResult.Failure -> error = result.error.toUiText()
        }
    }

    // The first read shows what the device holds at once, and checks for changes right after.
    fun refresh(force: Boolean = false, first: Boolean = false) = scope.launch {
        loading = true
        if (first) showCachedThenCheck { loadAll(force = false) } else loadAll(force)
        loading = false
    }
    fun save() = scope.launch {
        val currentPlayer = selected ?: return@launch
        if (firstName.isBlank() || lastName.isBlank() || !isValidPlayerCountry(country)) {
            error = UiText.of(Res.string.player_error_required_fields)
            return@launch
        }
        val rawEmaId = emaId.trim()
        if (!rawEmaId.matches(Regex("\\d{1,8}"))) {
            error = UiText.of(Res.string.player_error_ema_digits)
            return@launch
        }
        val normalizedEmaId = rawEmaId.padStart(8, '0')
        if (players.any { it.emaId == normalizedEmaId && it.emaId != currentPlayer.emaId }) {
            error = UiText.of(Res.string.player_error_ema_exists)
            return@launch
        }
        saving = true
        error = null
        val player = Player(
            emaId = normalizedEmaId,
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            country = country.trim().uppercase(),
            photoUrl = currentPlayer.photoUrl,
            hiddenFromPublic = hiddenFromPublic,
            disabled = disabled,
        )
        val savedPlayer = when (val result = presenter.updatePlayer(currentPlayer.emaId, player)) {
            is AppResult.Success -> player
            is AppResult.Failure -> {
                error = result.error.toUiText()
                saving = false
                return@launch
            }
        }
        val finalPlayer = pendingPhoto?.let { photo ->
            when (val result = presenter.updatePlayerPhoto(savedPlayer.emaId, photo.contentType, photo.bytes)) {
                is AppResult.Success -> result.value
                is AppResult.Failure -> {
                    upsertPlayerLocally(currentPlayer.emaId, savedPlayer)
                    select(savedPlayer)
                    error = result.error.toUiText()
                    saving = false
                    return@launch
                }
            }
        } ?: savedPlayer
        upsertPlayerLocally(currentPlayer.emaId, finalPlayer)
        pendingPhoto = null
        showEditDialog = false
        select(finalPlayer)
        scrollToEmaId = finalPlayer.emaId
        when (val result = presenter.loadPlayers(force = true)) {
            is AppResult.Success -> store.upsertBasePlayers(result.value)
            is AppResult.Failure -> error = result.error.toUiText()
        }
        saving = false
    }
    fun createPlayer() = scope.launch {
        val rawEmaId = newEmaId.trim()
        val normalizedEmaId = rawEmaId.padStart(8, '0')
        val normalizedFirstName = newFirstName.trim()
        val normalizedLastName = newLastName.trim()
        val normalizedCountry = newCountry?.trim()?.uppercase()
        newPlayerError = when {
            rawEmaId.isEmpty() -> UiText.of(Res.string.player_error_ema_required)
            !rawEmaId.matches(Regex("\\d{1,8}")) -> UiText.of(Res.string.player_error_ema_digits)
            players.any { it.emaId == normalizedEmaId } -> UiText.of(Res.string.player_error_ema_exists)
            normalizedFirstName.isEmpty() -> UiText.of(Res.string.player_error_first_name)
            normalizedLastName.isEmpty() -> UiText.of(Res.string.player_error_last_name)
            normalizedCountry == null || !isValidPlayerCountry(normalizedCountry) -> UiText.of(Res.string.player_error_country)
            else -> null
        }
        if (newPlayerError != null) return@launch

        saving = true
        val createdPlayer = when (
            val result = presenter.createPlayer(
                Player(
                    emaId = normalizedEmaId,
                    firstName = normalizedFirstName,
                    lastName = normalizedLastName,
                    country = normalizedCountry.orEmpty(),
                ),
            )
        ) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> {
                newPlayerError = result.error.toUiText()
                saving = false
                return@launch
            }
        }
        val finalPlayer = newPhoto?.let { photo ->
            when (val result = presenter.updatePlayerPhoto(createdPlayer.emaId, photo.contentType, photo.bytes)) {
                is AppResult.Success -> result.value
                is AppResult.Failure -> {
                    upsertPlayerLocally(createdPlayer.emaId, createdPlayer)
                    showNewPlayerDialog = false
                    select(createdPlayer)
                    scrollToEmaId = createdPlayer.emaId
                    error = result.error.toUiText()
                    saving = false
                    return@launch
                }
            }
        } ?: createdPlayer
        upsertPlayerLocally(finalPlayer.emaId, finalPlayer)
        showNewPlayerDialog = false
        select(finalPlayer)
        scrollToEmaId = finalPlayer.emaId
        saving = false
    }
    LaunchedEffect(Unit) { refresh(first = true) }
    // A search or a filter that hides the selected player selects the first player of the list (a phone, with no
    // details beside the list, selects nobody). Unsaved changes keep the player, so they are not lost.
    LaunchedEffect(orderedPlayers.map { it.emaId }, loading) {
        val current = selectedEmaId ?: return@LaunchedEffect
        if (loading || scrollToEmaId != null || hasPlayerChanges || showEditDialog) return@LaunchedEffect
        if (orderedPlayers.none { it.emaId == current }) {
            select(orderedPlayers.firstOrNull()?.takeIf { autoSelect })
        }
    }
    // The store gives the new list a frame later, so this runs again when the player arrives.
    LaunchedEffect(scrollToEmaId, groupedEntries) {
        val target = scrollToEmaId ?: return@LaunchedEffect
        val index = groupedEntries.indexOfFirst { it is PlayerBaseEntry.Item && it.player.emaId == target }
        when {
            index >= 0 -> {
                val visible = playersListState.layoutInfo.visibleItemsInfo
                val fullyVisible = visible.size > 2 && index in (visible.first().index + 1) until visible.last().index
                if (!fullyVisible) playersListState.animateScrollToItem(index)
                scrollToEmaId = null
            }
            // A search, a country or the photo filter hides the player: they are cleared, so the list shows it.
            players.any { it.emaId == target } -> {
                searchQuery = ""
                selectedCountryCodes = emptySet()
                withPhotoOnly = false
                hiddenOnly = false
                disabledOnly = false
            }
        }
    }
    LaunchedEffect(existingPlayerCountryCodes) {
        val availableCountryCodes = existingPlayerCountryCodes.toSet()
        val availableSelection = selectedCountryCodes.intersect(availableCountryCodes)
        if (availableSelection != selectedCountryCodes) {
            selectedCountryCodes = availableSelection
        }
    }
    LaunchedEffect(loading, orderedPlayers.map { it.emaId }) {
        if (!playerFocusApplied && !loading) {
            val index = orderedPlayers.indexOfFirst { it.emaId == lastFocusedPlayerEmaId }
                .takeIf { it >= 0 }
                ?: 0
            if (index in playerFocusRequesters.indices) {
                if (selected == null && autoSelect) select(orderedPlayers[index])
                playerFocusRequesters[index].requestFocus()
            } else {
                if (selected == null && autoSelect && players.isNotEmpty()) select(players.first())
                searchFocusRequester.requestFocusIfAttached()
            }
            playerFocusApplied = true
        }
    }
    // The layout says whether the details fit beside the list a frame after the list loads: then the first player shows.
    LaunchedEffect(autoSelect, loading) {
        if (autoSelect && !loading && selected == null) orderedPlayers.firstOrNull()?.let { select(it) }
    }
    LaunchedEffect(Unit) {
        when (val result = presenter.loadCountries()) {
            is AppResult.Success -> countries = result.value
            is AppResult.Failure -> error = result.error.toUiText()
        }
    }
    // A photo chosen in the details is saved at once. One that does not upload is dropped: the admin chooses it again.
    LaunchedEffect(photoUploadRequested) {
        if (photoUploadRequested) {
            photoUploadRequested = false
            save()
        }
    }

    if (showEditDialog && selected != null) {
        val editFocusRequester = remember { FocusRequester() }
        val editFormState = rememberTournamentFormState()

        fun closeEdit() {
            if (saving) return
            showEditDialog = false
            // The fields go back to the saved player, so the details never show a change that was not saved.
            select(selected)
        }

        // A screen with sections, like the organization (Ernesto, 2026-12-02): the photo at the top, then the player and
        // its status. Save floats in the corner while something changed, and leaving with changes asks first.
        TournamentFormDialog(
            trackingName = "EditPlayer",
            title = stringResource(Res.string.edit_player),
            subtitle = selected.displayName,
            onBack = ::closeEdit,
            isLoading = saving,
            state = editFormState,
            header = {
                PlayerFormPhoto(
                    photoUrl = pendingPhoto?.dataUrl ?: selected.photoUrl,
                    playerName = "$firstName $lastName".trim(),
                    hasPhoto = pendingPhoto != null || !selected.photoUrl.isNullOrBlank(),
                    enabled = !saving,
                    onChoose = editPhotoPicker::launch,
                )
            },
            sections = buildList {
                add(
                    TournamentFormSection(
                        key = PLAYER_SECTION_PLAYER,
                        title = stringResource(Res.string.player),
                        icon = Icons.Default.Person,
                        status = if (firstName.isBlank() || lastName.isBlank() || emaId.isBlank()) {
                            TournamentFormSectionStatus.MISSING
                        } else {
                            TournamentFormSectionStatus.DONE
                        },
                    ) {
                        LaunchedEffect(Unit) {
                            withFrameNanos { }
                            editFocusRequester.requestFocusIfAttached()
                        }
                        MtsOutlinedTextField(
                            value = emaId,
                            onValueChange = { emaId = it.toDigitsInput(8) },
                            title = stringResource(Res.string.ema_number),
                            required = true,
                            enabled = canEditEmaNumber && !saving,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            fieldModifier = Modifier.focusRequester(editFocusRequester),
                        )
                        MtsOutlinedTextField(
                            value = firstName,
                            onValueChange = { firstName = it },
                            title = stringResource(Res.string.first_name),
                            required = true,
                            enabled = !saving,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        MtsOutlinedTextField(
                            value = lastName,
                            onValueChange = { lastName = it },
                            title = stringResource(Res.string.last_name),
                            required = true,
                            enabled = !saving,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        EmaCountryDropdown(
                            selectedCode = country,
                            onCountrySelected = { country = it },
                            enabled = !saving,
                            label = stringResource(Res.string.country),
                            allowNoCountry = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                )
                add(
                    TournamentFormSection(
                        key = PLAYER_SECTION_STATUS,
                        title = stringResource(Res.string.status),
                        icon = Icons.Default.Visibility,
                    ) {
                        TournamentOptionSwitch(
                            label = stringResource(Res.string.player_hidden_from_public),
                            description = stringResource(Res.string.player_hidden_from_public_description),
                            checked = hiddenFromPublic,
                            enabled = !saving,
                            onCheckedChange = { hiddenFromPublic = it },
                        )
                        // Only a deactivated player shows it. Turning it off reactivates the player.
                        if (selected.disabled) {
                            TournamentOptionSwitch(
                                label = stringResource(Res.string.player_disabled),
                                description = stringResource(Res.string.player_disabled_description),
                                checked = disabled,
                                enabled = canDelete && !saving,
                                onCheckedChange = { disabled = it },
                            )
                        }
                    },
                )
            },
            hasChanges = hasPlayerChanges,
            saveLabel = stringResource(Res.string.save),
            onSave = { save() },
        )
    }

    if (showNewPlayerDialog) {
        val newEmaFocusRequester = remember { FocusRequester() }
        val newFormState = rememberTournamentFormState()
        val newHasChanges = newEmaId.isNotBlank() || newFirstName.isNotBlank() || newLastName.isNotBlank() || newCountry != null || newPhoto != null

        newPlayerError?.let { AppErrorDialog(it, onDismiss = { newPlayerError = null }) }
        TournamentFormDialog(
            trackingName = "NewPlayer",
            title = stringResource(Res.string.new_player),
            subtitle = null,
            onBack = { if (!saving) showNewPlayerDialog = false },
            isLoading = saving,
            state = newFormState,
            header = {
                PlayerFormPhoto(
                    photoUrl = newPhoto?.dataUrl,
                    playerName = "$newFirstName $newLastName".trim(),
                    hasPhoto = newPhoto != null,
                    enabled = !saving,
                    onChoose = newPlayerImagePicker::launch,
                )
            },
            sections = listOf(
                TournamentFormSection(
                    key = PLAYER_SECTION_PLAYER,
                    title = stringResource(Res.string.player),
                    icon = Icons.Default.Person,
                    status = if (newEmaId.isBlank() || newFirstName.isBlank() || newLastName.isBlank() || newCountry == null) {
                        TournamentFormSectionStatus.MISSING
                    } else {
                        TournamentFormSectionStatus.DONE
                    },
                ) {
                    LaunchedEffect(Unit) {
                        withFrameNanos { }
                        newEmaFocusRequester.requestFocusIfAttached()
                    }
                    MtsOutlinedTextField(
                        value = newEmaId,
                        onValueChange = {
                            newEmaId = it.toDigitsInput(8)
                            newPlayerError = null
                        },
                        title = stringResource(Res.string.ema_number),
                        required = true,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        fieldModifier = Modifier.focusRequester(newEmaFocusRequester),
                    )
                    MtsOutlinedTextField(
                        value = newFirstName,
                        onValueChange = {
                            newFirstName = it
                            newPlayerError = null
                        },
                        title = stringResource(Res.string.first_name),
                        required = true,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    MtsOutlinedTextField(
                        value = newLastName,
                        onValueChange = {
                            newLastName = it
                            newPlayerError = null
                        },
                        title = stringResource(Res.string.last_name),
                        required = true,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    EmaCountryDropdown(
                        selectedCode = newCountry,
                        onCountrySelected = {
                            newCountry = it
                            newPlayerError = null
                        },
                        label = stringResource(Res.string.country),
                        required = true,
                        allowNoCountry = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            ),
            hasChanges = newHasChanges,
            saveLabel = stringResource(Res.string.create),
            onSave = { createPlayer() },
        )
    }

    if (confirmDeleteOpen) {
        val emaIds = chosenEmaIds
        val namesByEmaId = players.associate { it.emaId to "${it.displayName} (${it.emaId})" }
        EmaPlayerDeletesConfirmDialog(
            count = emaIds.size,
            busy = saving,
            withData = deleteWithData.map { player ->
                PlayerWithData(namesByEmaId[player.emaId] ?: player.emaId, player.tournaments.map { it.name })
            },
            onDismiss = { confirmDeleteOpen = false },
            onConfirm = {
                scope.launch {
                    saving = true
                    error = null
                    when (val result = presenter.deleteEmaPlayers(emaIds)) {
                        is AppResult.Success -> {
                            val deleted = result.value.filter { it.outcome == EmaPlayerDeleteOutcome.DELETED }.map { it.emaId }.toSet()
                            val deactivated = result.value.filter { it.outcome == EmaPlayerDeleteOutcome.DISABLED }.map { it.emaId }.toSet()
                            deleteResultPlayers = players
                            deleteResults = result.value
                            checkedEmaIds = checkedEmaIds - deleted - deactivated
                            // The deleted players leave the list at once. The deactivated ones stay, crossed out.
                            store.upsertBasePlayers(
                                players.filterNot { it.emaId in deleted }.map { if (it.emaId in deactivated) it.copy(disabled = true) else it },
                            )
                            when (selectedEmaId) {
                                in deleted -> select(null)
                                in deactivated -> disabled = true
                            }
                        }
                        is AppResult.Failure -> error = result.error.toUiText()
                    }
                    confirmDeleteOpen = false
                    saving = false
                }
            },
        )
    }
    deleteResults?.let { EmaPlayerDeletesResultDialog(it, deleteResultPlayers, onDismiss = { deleteResults = null }) }

    // The filters: the photo, the status and the countries. A wide screen shows them in a panel at the left of the list,
    // a phone in a dialog that its Filters button opens.
    val countryOptions = existingPlayerCountryCodes.map { code ->
        CountryOption(code, countryLabel(code), players.count { it.country.trim().equals(code, ignoreCase = true) })
    }
    val shownCountryOptions = normalizeSearchText(countryQuery.trim()).let { query ->
        if (query.isEmpty()) {
            countryOptions
        } else {
            countryOptions.filter { normalizeSearchText(it.name).contains(query) || normalizeSearchText(it.code).contains(query) }
        }
    }
    val photoCount = players.count { !it.photoUrl.isNullOrBlank() }
    val hiddenCount = players.count { it.hiddenFromPublic }
    val disabledCount = players.count { it.disabled }
    val statusChips: @Composable () -> Unit = {
        FilterGroup(stringResource(Res.string.photo)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = withPhotoOnly,
                    onClick = { withPhotoOnly = !withPhotoOnly },
                    label = { Text(stringResource(Res.string.filter_with_photo) + " ($photoCount)") },
                )
            }
        }
        FilterGroup(stringResource(Res.string.status)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = hiddenOnly,
                    onClick = { hiddenOnly = !hiddenOnly },
                    label = { Text(stringResource(Res.string.filter_hidden) + " ($hiddenCount)") },
                    leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null, Modifier.size(18.dp)) },
                )
                FilterChip(
                    selected = disabledOnly,
                    onClick = { disabledOnly = !disabledOnly },
                    label = { Text(stringResource(Res.string.filter_deactivated) + " ($disabledCount)") },
                    leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, Modifier.size(18.dp)) },
                )
            }
        }
    }
    val countrySearch: @Composable () -> Unit = {
        FilterGroup(stringResource(Res.string.country)) {
            OutlinedTextField(
                value = countryQuery,
                onValueChange = { countryQuery = it },
                placeholder = { Text(stringResource(Res.string.search_country)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    val allCountriesRow: @Composable () -> Unit = {
        CountryFilterRow(
            code = null,
            name = stringResource(Res.string.all_countries),
            count = players.size,
            selected = selectedCountryCodes.isEmpty(),
            description = stringResource(Res.string.all_countries),
            onClick = { selectedCountryCodes = emptySet() },
        )
    }
    val countryRow: @Composable (CountryOption) -> Unit = { option ->
        val isSelected = option.code in selectedCountryCodes
        CountryFilterRow(
            code = option.code,
            name = option.name,
            count = option.count,
            selected = isSelected,
            description = stringResource(if (isSelected) Res.string.remove_country_filter else Res.string.filter_by_code, option.name),
            onClick = {
                selectedCountryCodes = if (isSelected) selectedCountryCodes - option.code else selectedCountryCodes + option.code
            },
        )
    }

    if (showFiltersDialog) {
        TrackedDialog("PlayerBaseFilters") {
            AlertDialog(
                modifier = Modifier.appFocusGroup(),
                onDismissRequest = { showFiltersDialog = false },
                title = { MtsDialogTitle(stringResource(Res.string.filters)) },
                text = {
                    val filtersScrollState = rememberScrollState()
                    Column(
                        modifier = Modifier.fillMaxWidth().dialogVerticalScroll(filtersScrollState),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        statusChips()
                        countrySearch()
                        Column {
                            allCountriesRow()
                            shownCountryOptions.forEach { countryRow(it) }
                        }
                        MtsDialogScrollButtons {
                            Button(onClick = { showFiltersDialog = false }) { ButtonText(stringResource(Res.string.done)) }
                            TextButton(
                                onClick = {
                                    selectedCountryCodes = emptySet()
                                    withPhotoOnly = false
                                    hiddenOnly = false
                                    disabledOnly = false
                                    countryQuery = ""
                                },
                            ) { ButtonText(stringResource(Res.string.clear)) }
                        }
                    }
                },
                confirmButton = ButtonsInContent,
            )
        }
    }

    AppScaffold(
        // Pulling the list down loads it again from the server (Android, iOS and the web on a touch screen).
        pullToRefresh = rememberPullToRefresh { refresh(force = true).join() },
        title = stringResource(Res.string.top_bar_ema_players),
        isLoading = loading || saving,
        showBackgroundLogo = loading && players.isEmpty(),
        contentLoading = loading && players.isEmpty(),
        autoFocusFirst = false,
        onBack = { navController.popBackStack() },
        // Only super admins and club admins add players, with a floating button like New tournament.
        floatingActionButton = if (canCreate) {
            {
                ExtendedFloatingActionButton(onClick = ::openNewPlayerDialog) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                    ButtonText(stringResource(Res.string.new_player), Modifier.padding(start = 12.dp))
                }
            }
        } else {
            null
        },
    ) {
        val compact = LocalCompactLayout.current
        // The search and the selection bar hide when the list scrolls down and show when it scrolls up.
        // Only the list moves them: the filters and the details beside it scroll on their own.
        val hideOnScroll = rememberHideOnScrollState()
        val summary = pluralStringResource(Res.plurals.player_base_players, filteredPlayers.size, filteredPlayers.size) + " · " +
            pluralStringResource(Res.plurals.player_base_countries, filteredCountryCount, filteredCountryCount)
        CompositionLocalProvider(LocalHideOnScroll provides hideOnScroll) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                // As Players and the other lists (Ernesto, 2026-12-02): the filters at the left from a wide window, the details
                // at the right from a wider one. Narrower, the FILTERS button opens the filters, and the details take the place
                // of the list.
                val narrow = compact || maxWidth < SidePanelFiltersMinWidth
                val detailBeside = !compact && maxWidth >= SidePanelDetailMinWidth
                SideEffect { autoSelect = detailBeside }
                ScreenColumn(
                    maxWidth = 1440.dp,
                    // With the New player floating button the panels end above it, so it covers no row.
                    contentPadding = if (compact) {
                        PaddingValues(start = 12.dp, top = 8.dp, end = 12.dp, bottom = if (canCreate && selected == null) FabClearance else 16.dp)
                    } else {
                        PaddingValues(start = 24.dp, top = 16.dp, end = 24.dp, bottom = if (canCreate) FabClearance else 24.dp)
                    },
                    // The gap under the search hides with it (HideOnScrollTabs), so the column adds none.
                    verticalArrangement = Arrangement.Top,
                ) {
                    ShowTabsAtTop(playersListState)
                    error?.let {
                        AppErrorDialog(
                            message = it,
                            onDismiss = { error = null },
                        )
                    }
                    val searchField: @Composable (Modifier) -> Unit = { modifier ->
                        AdminSearchField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            onClear = { searchFocusRequester.requestFocusIfAttached() },
                            modifier = modifier.focusRequester(searchFocusRequester),
                        )
                    }
                    // How many players the list shows, then the selected ones and, at the end of the line, their delete.
                    val selectionBar: @Composable () -> Unit = {
                        if (!canDelete) {
                            Text(summary, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            PlayerSelectionBar(
                                shownCount = filteredPlayers.size,
                                selectedCount = chosenEmaIds.size,
                                busy = saving || loading,
                                onSelectAllShown = { checkedEmaIds = filteredPlayers.map { it.emaId }.toSet() },
                                onClear = { checkedEmaIds = emptySet() },
                                onDelete = { openDeleteConfirmation() },
                                compact = true,
                                summary = summary,
                                actionsAtEnd = !compact,
                            )
                        }
                    }
                    val list: @Composable (Modifier) -> Unit = { modifier ->
                        LazyColumnWithScrollbar(
                            state = playersListState,
                            modifier = modifier.hideOnScroll(hideOnScroll),
                            scrollbar = MtsScrollbar.Overlay,
                        ) {
                            groupedEntries.forEach { entry ->
                                when (entry) {
                                    is PlayerBaseEntry.Header -> stickyHeader(key = "country:${entry.code}") {
                                        CountryGroupHeader(entry.code, countryLabel(entry.code), entry.count)
                                    }
                                    is PlayerBaseEntry.Item -> item(key = entry.player.emaId) {
                                        val player = entry.player
                                        val index = orderedPlayers.indexOf(player)
                                        PlayerGroupRow(
                                            player = player,
                                            first = entry.first,
                                            last = entry.last,
                                            compact = compact,
                                            selected = selectedEmaId == player.emaId && detailBeside,
                                            checkable = canDelete,
                                            checked = player.emaId in checkedEmaIds,
                                            checkEnabled = !saving && !loading,
                                            onCheckedChange = {
                                                checkedEmaIds = if (player.emaId in checkedEmaIds) checkedEmaIds - player.emaId else checkedEmaIds + player.emaId
                                            },
                                            onClick = { select(player) },
                                            modifier = Modifier
                                                .then(if (index in playerFocusRequesters.indices) Modifier.focusRequester(playerFocusRequesters[index]) else Modifier)
                                                .onFocusChanged { if (it.isFocused) lastFocusedPlayerEmaId = player.emaId },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    val details: @Composable (Modifier) -> Unit = { modifier ->
                        val player = selected
                        if (player == null) {
                            Surface(modifier, shape = MaterialTheme.shapes.large, color = panelColor(), shadowElevation = 2.dp) {
                                AppEmptyState(
                                    icon = Icons.Default.PersonSearch,
                                    title = stringResource(Res.string.no_player_selected),
                                    message = stringResource(Res.string.choose_a_player_in_the_list),
                                    compact = true,
                                )
                            }
                        } else {
                            EmaPlayerProfile(
                                player = player,
                                countryName = countryLabel(player.country.trim().uppercase()),
                                canEdit = canEdit,
                                canReactivate = canDelete,
                                busy = saving,
                                onEdit = {
                                    select(player)
                                    showEditDialog = true
                                },
                                onChoosePhoto = imagePicker::launch,
                                onToggleHidden = {
                                    select(player)
                                    hiddenFromPublic = !player.hiddenFromPublic
                                    save()
                                },
                                onReactivate = {
                                    select(player)
                                    disabled = false
                                    save()
                                },
                                onClose = if (!detailBeside) {
                                    { select(null) }
                                } else {
                                    null
                                },
                                modifier = modifier,
                            )
                        }
                    }

                    if (narrow) {
                        // A phone shows the list, and the details instead of the list once a player is chosen.
                        if (selected != null) {
                            details(Modifier.fillMaxWidth().weight(1f))
                        } else {
                            HideOnScrollTabs(spaceBelow = 8.dp) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    searchField(Modifier.fillMaxWidth())
                                    FiltersButton(
                                        countries = selectedCountryCodes.map { countryLabel(it) }.sorted(),
                                        otherFilters = listOf(withPhotoOnly, hiddenOnly, disabledOnly).count { it },
                                        onClick = { showFiltersDialog = true },
                                    )
                                    selectionBar()
                                }
                            }
                            list(Modifier.fillMaxWidth().weight(1f))
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            // The filters: photo and status at the top, then the countries, which scroll on their own.
                            Surface(
                                modifier = Modifier.width(FiltersPanelWidth).fillMaxHeight(),
                                shape = MaterialTheme.shapes.large,
                                color = panelColor(),
                                shadowElevation = 2.dp,
                            ) {
                                Column {
                                    Column(
                                        modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        // With the panel at the left, the search of the list goes on top of the filters (Ernesto, 2026-12-02).
                                        searchField(Modifier.fillMaxWidth())
                                        statusChips()
                                        countrySearch()
                                    }
                                    val countriesListState = rememberLazyListState()
                                    LazyColumnWithScrollbar(
                                        state = countriesListState,
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(bottom = 8.dp),
                                        scrollbar = MtsScrollbar.Overlay,
                                    ) {
                                        item(key = "all") { allCountriesRow() }
                                        items(shownCountryOptions, key = { it.code }) { countryRow(it) }
                                    }
                                }
                            }
                            if (!detailBeside && selected != null) {
                                // Between the two widths the details take the place of the list, as on a phone.
                                details(Modifier.weight(1f).fillMaxHeight())
                            } else {
                                Column(Modifier.weight(1f).fillMaxHeight()) {
                                    HideOnScrollTabs(spaceBelow = 8.dp) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            selectionBar()
                                        }
                                    }
                                    list(Modifier.fillMaxWidth().weight(1f))
                                }
                            }
                            if (detailBeside) details(Modifier.width(DetailsPanelWidth).fillMaxHeight())
                        }
                    }
                }
            }
        }
    }
}

/** A row of the grouped list: the country of a group, or one of its players. */
private sealed interface PlayerBaseEntry {
    data class Header(val code: String, val count: Int) : PlayerBaseEntry

    data class Item(val player: Player, val first: Boolean, val last: Boolean) : PlayerBaseEntry
}

/** A country of the filters panel: its code, its name in the language of the app, and its players in the base. */
private data class CountryOption(val code: String, val name: String, val count: Int)

/** The keys of the sections of the form of an EMA player. */
private const val PLAYER_SECTION_PLAYER = "player"
private const val PLAYER_SECTION_STATUS = "status"
private val PlayerFormPhotoSize = 120.dp

/** The photo at the top of the form of a player, centered, with the button that chooses another one. */
@Composable
private fun PlayerFormPhoto(photoUrl: String?, playerName: String, hasPhoto: Boolean, enabled: Boolean, onChoose: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.lg), horizontalAlignment = Alignment.CenterHorizontally) {
        ProfilePhoto(photoUrl = photoUrl, name = playerName, size = PlayerFormPhotoSize)
        TextButton(enabled = enabled, onClick = onChoose) {
            ButtonText(stringResource(if (hasPhoto) Res.string.photo_choose_new else Res.string.photo_choose))
        }
    }
}

private val FiltersPanelWidth = 288.dp
private val DetailsPanelWidth = 360.dp

/** A country of the filters panel. A tap selects it or takes it out; "All countries" ([code] null) clears them. */
@Composable
private fun CountryFilterRow(code: String?, name: String, count: Int, selected: Boolean, description: String, onClick: () -> Unit) {
    DataTableRow(
        modifier = Modifier.semantics { contentDescription = description },
        onClick = onClick,
        highlighted = selected,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
            if (code == null) {
                Icon(Icons.Default.Public, contentDescription = null, Modifier.size(20.dp))
            } else {
                CountryFlag(code = code, tooltip = false)
            }
        }
        Text(
            name,
            modifier = Modifier.weight(1f),
            fontWeight = if (selected) FontWeight.SemiBold else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(count.toString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The button of a phone that opens the filters: the chosen countries, or All countries, and how many other filters are on. */
@Composable
private fun FiltersButton(countries: List<String>, otherFilters: Int, onClick: () -> Unit) {
    val countriesText = if (countries.isEmpty()) stringResource(Res.string.all_countries) else countries.joinToString(", ")
    // Not a button with a capital text: it reads like a field that shows the chosen countries.
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = panelColor(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.FilterList, contentDescription = null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Text(
                countriesText,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (otherFilters > 0) {
                Text(
                    "+$otherFilters",
                    modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary).padding(horizontal = 8.dp, vertical = 2.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

/** The title of a country in the list. It stays at the top while the list scrolls through its players. */
@Composable
private fun CountryGroupHeader(code: String, name: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CountryFlag(code = code, tooltip = false)
        Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text("· $count", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A player of a country group. The rows of a group make one card: the first rounds its top, the last its bottom. */
@Composable
private fun PlayerGroupRow(
    player: Player,
    first: Boolean,
    last: Boolean,
    compact: Boolean,
    selected: Boolean,
    checkable: Boolean,
    checked: Boolean,
    checkEnabled: Boolean,
    onCheckedChange: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = MaterialTheme.shapes.medium
    val none = CornerSize(0.dp)
    val shape = cardShape.copy(
        topStart = if (first) cardShape.topStart else none,
        topEnd = if (first) cardShape.topEnd else none,
        bottomStart = if (last) cardShape.bottomStart else none,
        bottomEnd = if (last) cardShape.bottomEnd else none,
    )
    Column(Modifier.padding(bottom = if (last) 8.dp else 0.dp).clip(shape).background(panelColor())) {
        DataTableRow(
            modifier = modifier,
            onClick = onClick,
            highlighted = selected,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (checkable) {
                val checkDescription = "${player.displayName} ${player.emaId}"
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onCheckedChange() },
                    enabled = checkEnabled,
                    modifier = Modifier.semantics { contentDescription = checkDescription },
                )
            }
            PlayerPhoto(player, PlayerPhotoSize)
            if (compact) {
                Column(Modifier.weight(1f)) {
                    Text(player.displayName, maxLines = 2, overflow = TextOverflow.Ellipsis, style = player.rowTextStyle(), fontWeight = FontWeight.SemiBold)
                    Text(
                        "EMA ${player.emaId}",
                        style = MaterialTheme.typography.bodySmall.merge(player.rowTextStyle()),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                PlayerStatusTags(player, iconsOnly = true)
            } else {
                Text(
                    player.displayName,
                    modifier = Modifier.weight(1f),
                    style = player.rowTextStyle(),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                PlayerStatusTags(player, iconsOnly = false)
                Text(
                    player.emaId,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = player.rowTextStyle(),
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(PlayerEmaColumnWidth),
                )
            }
        }
        if (!last) DataTableDivider()
    }
}

@Composable
private fun PlayerPhoto(player: Player, size: Dp) {
    if (player.photoUrl.isNullOrBlank()) {
        PlayerPhotoPlaceholder(size)
    } else {
        AsyncImage(
            model = player.photoUrl,
            contentDescription = stringResource(Res.string.photo_of, player.displayName),
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(CircleShape),
        )
    }
}

/** Hidden from the public and Deactivated, as small tags. A phone shows only their icons. */
@Composable
private fun PlayerStatusTags(player: Player, iconsOnly: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (player.hiddenFromPublic) {
            StatusTag(Icons.Default.VisibilityOff, stringResource(Res.string.player_hidden), iconsOnly, MtsTheme.colors.warningContainer, MtsTheme.colors.onWarningContainer)
        }
        if (player.disabled) {
            StatusTag(
                Icons.Default.Block,
                stringResource(Res.string.player_disabled),
                iconsOnly,
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatusTag(icon: ImageVector, text: String, iconOnly: Boolean, container: Color, content: Color) {
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(container)
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .then(if (iconOnly) Modifier.semantics { contentDescription = text } else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
        if (!iconOnly) Text(text, style = MaterialTheme.typography.labelMedium, color = content)
    }
}

/**
 * The details of a player, to read: the photo on a band of the header color, the name and the country, and the EMA
 * number, the public visibility and the status. Edit opens the fields in a dialog. Hide/Show and Reactivate save at once.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmaPlayerProfile(
    player: Player,
    countryName: String,
    canEdit: Boolean,
    canReactivate: Boolean,
    busy: Boolean,
    onEdit: () -> Unit,
    onChoosePhoto: () -> Unit,
    onToggleHidden: () -> Unit,
    onReactivate: () -> Unit,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Surface(modifier, shape = MaterialTheme.shapes.large, color = panelColor(), shadowElevation = 2.dp) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier.fillMaxSize().verticalScrollWithIndicators(scrollState, MtsScrollbar.Overlay),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().height(ProfileBandHeight).background(MtsTheme.colors.header)) {
                if (onClose != null) {
                    IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopStart).padding(4.dp)) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.close), tint = MtsTheme.colors.onHeader)
                    }
                }
                if (canEdit) {
                    TextButton(
                        onClick = onEdit,
                        enabled = !busy,
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = MtsTheme.colors.onHeader),
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, Modifier.size(18.dp))
                        ButtonText(stringResource(Res.string.edit), Modifier.padding(start = 8.dp))
                    }
                }
            }
            Box(Modifier.offset(y = -(ProfilePhotoSize / 2))) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(panelColor())
                        .padding(4.dp),
                ) {
                    PlayerPhoto(player, ProfilePhotoSize)
                }
                if (canEdit) {
                    IconButton(
                        onClick = onChoosePhoto,
                        enabled = !busy,
                        modifier = Modifier.align(Alignment.BottomEnd),
                        buttonModifier = Modifier.size(40.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            Icons.Default.PhotoCamera,
                            contentDescription = stringResource(if (player.photoUrl.isNullOrBlank()) Res.string.photo_choose else Res.string.photo_choose_new),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().offset(y = -(ProfilePhotoSize / 2)).padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    player.displayName,
                    style = MaterialTheme.typography.titleLarge.merge(player.rowTextStyle()),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CountryFlag(code = player.country, tooltip = false)
                    Text(countryName, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(12.dp))
                ProfileFact(stringResource(Res.string.ema_number)) { Text(player.emaId, fontWeight = FontWeight.Medium) }
                ProfileFact(stringResource(Res.string.player_public)) {
                    Text(
                        stringResource(if (player.hiddenFromPublic) Res.string.player_hidden else Res.string.player_visible),
                        fontWeight = FontWeight.Medium,
                        color = if (player.hiddenFromPublic) MtsTheme.colors.warning else MaterialTheme.colorScheme.onSurface,
                    )
                }
                ProfileFact(stringResource(Res.string.status)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier.size(8.dp).clip(CircleShape)
                                .background(if (player.disabled) MaterialTheme.colorScheme.onSurfaceVariant else MtsTheme.colors.gain),
                        )
                        Text(stringResource(if (player.disabled) Res.string.player_disabled else Res.string.player_active), fontWeight = FontWeight.Medium)
                    }
                }
                if (canEdit) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(onClick = onToggleHidden, enabled = !busy) {
                            Icon(if (player.hiddenFromPublic) Icons.Default.Visibility else Icons.Default.VisibilityOff, contentDescription = null, Modifier.size(18.dp))
                            ButtonText(
                                stringResource(if (player.hiddenFromPublic) Res.string.show_player else Res.string.hide_player),
                                Modifier.padding(start = 8.dp),
                            )
                        }
                        if (player.disabled && canReactivate) {
                            OutlinedButton(onClick = onReactivate, enabled = !busy) {
                                Icon(Icons.Default.Restore, contentDescription = null, Modifier.size(18.dp))
                                ButtonText(stringResource(Res.string.reactivate_player), Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                } else {
                    Text(
                        stringResource(Res.string.only_admins_can_edit_the_player),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileFact(label: String, value: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, modifier = Modifier.width(120.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            value()
        }
        DataTableDivider()
    }
}

/** The color of the cards of the app, for the panels and the rows of the groups. */
@Composable
private fun panelColor(): Color = CardDefaults.cardColors().containerColor

private val ProfileBandHeight = 112.dp
private val ProfilePhotoSize = 120.dp

/** A deactivated player is grey and crossed out in the list. */
@Composable
private fun Player.rowTextStyle(): TextStyle = if (disabled) {
    LocalTextStyle.current.copy(
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
        textDecoration = TextDecoration.LineThrough,
    )
} else {
    LocalTextStyle.current
}

internal val PlayerPhotoSize = 40.dp
internal val PlayerPhotoColumnWidth = 48.dp
private val PlayerEmaColumnWidth = 96.dp
private const val MaxPlayerPhotoBytes = 5 * 1024 * 1024
private val SupportedPlayerPhotoTypes = setOf("image/jpeg", "image/png", "image/webp", "image/gif")

@Composable
internal fun PlayerPhotoPlaceholder(size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = stringResource(Res.string.no_player_photo),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(size * 0.62f),
        )
    }
}

@Composable
private fun PlayerPhotoPreview(
    model: Any?,
    playerName: String,
    maxWidth: androidx.compose.ui.unit.Dp,
    maxHeight: androidx.compose.ui.unit.Dp,
    enabled: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val photo: @Composable () -> Unit = {
        if (model == null) {
            PlayerPhotoPlaceholder(160.dp)
        } else {
            AsyncImage(
                model = model,
                contentDescription = stringResource(Res.string.photo_of, playerName),
                contentScale = ContentScale.Fit,
                modifier = Modifier.sizeIn(
                    minWidth = 120.dp,
                    minHeight = 120.dp,
                    maxWidth = maxWidth,
                    maxHeight = maxHeight,
                ),
            )
        }
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        if (onClick == null) {
            photo()
        } else {
            FocusHighlightContainer(
                modifier = Modifier,
                interactionSource = interactionSource,
                lightsUpContent = true,
            ) {
                Box(
                    modifier = Modifier
                        .clickable(
                            enabled = enabled,
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onClick,
                        )
                        .activateOnEnter(enabled = enabled, onClick = onClick),
                ) {
                    photo()
                    if (enabled) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(Res.string.photo_choose_new),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(8.dp)
                                .size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun validatePlayerPhoto(image: SelectedImage): UiText? = when {
    image.contentType !in SupportedPlayerPhotoTypes -> UiText.of(Res.string.photo_error_type)
    image.bytes.size > MaxPlayerPhotoBytes -> UiText.of(Res.string.photo_error_size)
    else -> null
}

/** A player has the three-letter code of the EMA, or an empty code when they have no country (a guest). */
private fun isValidPlayerCountry(code: String): Boolean = code.trim().let { it.isEmpty() || it.matches(Regex("^[A-Za-z]{3}$")) }
