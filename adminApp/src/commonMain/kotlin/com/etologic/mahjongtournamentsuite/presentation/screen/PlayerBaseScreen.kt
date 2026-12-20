package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Country
import com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerDeleteOutcome
import com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerDeleteResult
import com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerTournaments
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.domain.repository.showCachedThenCheck
import com.etologic.mahjongtournamentsuite.presentation.components.AdminSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppEmptyState
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.EmaCountryDropdown
import com.etologic.mahjongtournamentsuite.presentation.components.FilterGroup
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollTabs
import com.etologic.mahjongtournamentsuite.presentation.components.LazyColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.LoadMissingSession
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.LocalHideOnScroll
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDotSeparatedText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTextField
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.ShowTabsAtTop
import com.etologic.mahjongtournamentsuite.presentation.components.TopBarPrimaryButton
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormDialog
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormSection
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormSectionStatus
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentOptionSwitch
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
import com.etologic.mahjongtournamentsuite.presentation.platform.SelectedImage
import com.etologic.mahjongtournamentsuite.presentation.platform.rememberImagePicker
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerBasePresenter
import com.etologic.mahjongtournamentsuite.presentation.store.AppMemoryStore
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.normalizeSearchText
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.all_countries
import mahjongtournamentsuite.adminapp.generated.resources.choose_a_player_in_the_list
import mahjongtournamentsuite.adminapp.generated.resources.clear
import mahjongtournamentsuite.adminapp.generated.resources.country
import mahjongtournamentsuite.adminapp.generated.resources.create
import mahjongtournamentsuite.adminapp.generated.resources.edit_player
import mahjongtournamentsuite.adminapp.generated.resources.ema_number
import mahjongtournamentsuite.adminapp.generated.resources.filter_by_code
import mahjongtournamentsuite.adminapp.generated.resources.filter_deactivated
import mahjongtournamentsuite.adminapp.generated.resources.filter_with_photo
import mahjongtournamentsuite.adminapp.generated.resources.filters
import mahjongtournamentsuite.adminapp.generated.resources.first_name
import mahjongtournamentsuite.adminapp.generated.resources.last_name
import mahjongtournamentsuite.adminapp.generated.resources.name
import mahjongtournamentsuite.adminapp.generated.resources.new_player
import mahjongtournamentsuite.adminapp.generated.resources.no_country
import mahjongtournamentsuite.adminapp.generated.resources.no_ema_players_match
import mahjongtournamentsuite.adminapp.generated.resources.no_matches
import mahjongtournamentsuite.adminapp.generated.resources.no_player_selected
import mahjongtournamentsuite.adminapp.generated.resources.photo
import mahjongtournamentsuite.adminapp.generated.resources.player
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
import mahjongtournamentsuite.adminapp.generated.resources.players
import mahjongtournamentsuite.adminapp.generated.resources.remove_country_filter
import mahjongtournamentsuite.adminapp.generated.resources.save
import mahjongtournamentsuite.adminapp.generated.resources.search
import mahjongtournamentsuite.adminapp.generated.resources.status
import mahjongtournamentsuite.adminapp.generated.resources.top_bar_ema_players
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedExtendedFloatingActionButton as ExtendedFloatingActionButton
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
    // Only the deactivated players.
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
    val filteredPlayers = remember(players, searchQuery, selectedCountryCodes, withPhotoOnly, disabledOnly) {
        val query = normalizeSearchText(searchQuery.trim())
        players.filter {
            val matchesSearch = query.isEmpty() ||
                normalizeSearchText(it.emaId).contains(query) ||
                normalizeSearchText(it.displayName).contains(query)
            val matchesCountry = selectedCountryCodes.isEmpty() ||
                it.country.trim().uppercase() in selectedCountryCodes
            val matchesStatus = !disabledOnly || it.disabled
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
                // Only a deactivated player has a status to change. Turning it off reactivates the player.
                if (selected.disabled) {
                    add(
                        TournamentFormSection(
                            key = PLAYER_SECTION_STATUS,
                            title = stringResource(Res.string.status),
                            icon = Icons.Default.Block,
                        ) {
                            TournamentOptionSwitch(
                                label = stringResource(Res.string.player_disabled),
                                description = stringResource(Res.string.player_disabled_description),
                                checked = disabled,
                                enabled = canDelete && !saving,
                                onCheckedChange = { disabled = it },
                            )
                        },
                    )
                }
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
                    selected = disabledOnly,
                    onClick = { disabledOnly = !disabledOnly },
                    label = { Text(stringResource(Res.string.filter_deactivated) + " ($disabledCount)") },
                    leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, Modifier.size(18.dp.withTextScale())) },
                )
            }
        }
    }
    val countrySearch: @Composable () -> Unit = {
        FilterGroup(stringResource(Res.string.country)) {
            OutlinedTextField(
                value = countryQuery,
                onValueChange = { countryQuery = it },
                placeholder = { Text(stringResource(Res.string.search)) },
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
                // The cross of the title closes it, with no Done button (Ernesto, 2026-12-15).
                title = { ClosableDialogTitle(stringResource(Res.string.filters), onClose = { showFiltersDialog = false }) },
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
                            TextButton(
                                onClick = {
                                    selectedCountryCodes = emptySet()
                                    withPhotoOnly = false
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
        primaryAction = if (canCreate && !LocalCompactLayout.current) {
            {
                TopBarPrimaryButton(
                    label = stringResource(Res.string.new_player),
                    icon = Icons.Default.PersonAdd,
                    onClick = ::openNewPlayerDialog,
                )
            }
        } else {
            null
        },
        floatingActionButton = if (canCreate && LocalCompactLayout.current) {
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
                    // On a phone the New player floating button sits under the list, so it covers no row.
                    contentPadding = if (compact) {
                        PaddingValues(start = 12.dp, top = 8.dp, end = 12.dp, bottom = if (canCreate && selected == null) FabClearance else 16.dp)
                    } else {
                        // The side columns reach the bottom (Ernesto, 2026-12-19): only the lists keep room under the New player button.
                        PaddingValues(start = 24.dp, top = 16.dp, end = 24.dp, bottom = 24.dp)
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
                            modifier = modifier,
                            fieldModifier = Modifier.focusRequester(searchFocusRequester),
                        )
                    }
                    // How many players the list shows, then the selected ones and, at the end of the line, their delete.
                    val selectionBar: @Composable () -> Unit = {
                        if (!canDelete) {
                            MtsDotSeparatedText(summary, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            )
                        }
                    }
                    val list: @Composable (Modifier) -> Unit = { modifier ->
                        LazyColumnWithScrollbar(
                            state = playersListState,
                            modifier = modifier.hideOnScroll(hideOnScroll),
                            scrollbar = MtsScrollbar.Overlay,
                        ) {
                            // A search or a filter that matches nobody: the same empty state as the player app (UX
                            // review, 5-dic-2026).
                            if (groupedEntries.isEmpty() && players.isNotEmpty()) {
                                item(key = "empty") {
                                    AppEmptyState(Icons.Default.Search, stringResource(Res.string.no_matches), stringResource(Res.string.no_ema_players_match), compact = true)
                                }
                            }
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
                            MtsCard(modifier) {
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
                                    CountryFiltersButton(
                                        countries = selectedCountryCodes.map { countryLabel(it) }.sorted(),
                                        otherFilters = listOf(withPhotoOnly, disabledOnly).count { it },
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
                            MtsCard(modifier = Modifier.width(FiltersPanelWidth).fillMaxHeight()) {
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
