package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.FoodRestrictionsPlaces
import com.etologic.mahjongtournamentsuite.domain.model.MAX_FOOD_RESTRICTIONS_LENGTH
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import com.etologic.mahjongtournamentsuite.presentation.language.LanguageSelector
import com.etologic.mahjongtournamentsuite.presentation.telemetry.ConsentDialog
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalAnalyticsConsent
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsWindowWidth
import com.etologic.mahjongtournamentsuite.presentation.theme.TextSizeSelector
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeSelector
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.asString
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.action_logout
import mahjongtournamentsuite.ui.generated.resources.action_save
import mahjongtournamentsuite.ui.generated.resources.consent_title
import mahjongtournamentsuite.ui.generated.resources.field_email
import mahjongtournamentsuite.ui.generated.resources.photo_public_notice_hide
import mahjongtournamentsuite.ui.generated.resources.photo_public_notice_text
import mahjongtournamentsuite.ui.generated.resources.profile_alias
import mahjongtournamentsuite.ui.generated.resources.profile_alias_info
import mahjongtournamentsuite.ui.generated.resources.profile_delete_account
import mahjongtournamentsuite.ui.generated.resources.profile_delete_account_confirm
import mahjongtournamentsuite.ui.generated.resources.profile_delete_account_message
import mahjongtournamentsuite.ui.generated.resources.profile_delete_account_title
import mahjongtournamentsuite.ui.generated.resources.profile_ema_change
import mahjongtournamentsuite.ui.generated.resources.profile_ema_number
import mahjongtournamentsuite.ui.generated.resources.profile_ema_number_info
import mahjongtournamentsuite.ui.generated.resources.profile_ema_number_none
import mahjongtournamentsuite.ui.generated.resources.profile_food
import mahjongtournamentsuite.ui.generated.resources.profile_food_consent
import mahjongtournamentsuite.ui.generated.resources.profile_food_info
import mahjongtournamentsuite.ui.generated.resources.profile_public_photo
import mahjongtournamentsuite.ui.generated.resources.profile_public_photo_info
import mahjongtournamentsuite.ui.generated.resources.profile_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Longest alias that the server accepts. */
const val MAX_ALIAS_LENGTH = 60

/**
 * The profile of the signed-in user. The user can change the alias and the photo.
 * The email and the EMA number are shown only. Admins set them. A super admin changes the own EMA number here too, with
 * [emaEditor] (Ernesto, 2026-12-14): a pencil beside it opens [ProfileEmaDialog].
 * [onSaveAlias] saves the new alias. After a save, [onSaved] gets the new profile and the dialog closes.
 * The alias is private and the photo is public: an info icon on each says so. [onSetPublicPhoto] hides the photo.
 * [onSavePhoto] and [onRemovePhoto] save the own photo. After a save, [onSaved] gets the new profile and the dialog stays open.
 * [onSaveFood] saves the private food restrictions, with Save, together with the alias.
 * The title is centered. The app version from [LocalAppVersion] sits faint in the top left corner.
 * The account actions (the anonymous analytics, logout, delete the account under it) are red buttons under the form.
 * "Anonymous analytics" shows again the screen of the first start, when the app asks for them ([LocalAnalyticsConsent]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileDialog(
    profile: UserProfile,
    onSaveAlias: suspend (String) -> AppResult<UserProfile>,
    onSavePhoto: suspend (contentType: String, bytes: ByteArray) -> AppResult<UserProfile>,
    onRemovePhoto: suspend () -> AppResult<UserProfile>,
    onSaved: (UserProfile) -> Unit,
    onDismiss: () -> Unit,
    onSignOut: (() -> Unit)? = null,
    /** Deletes the own account, after a confirmation. Without it the dialog has no delete button. */
    onDeleteAccount: (suspend () -> AppResult<Unit>)? = null,
    /** Runs after the account was deleted. The session has ended. */
    onAccountDeleted: () -> Unit = {},
    /**
     * Shows or hides the photo of the person in public places. Without it, or for an account without an EMA number
     * (its photo is never public), the dialog has no switch. After a save, [onSaved] gets the new profile.
     */
    onSetPublicPhoto: (suspend (Boolean) -> AppResult<UserProfile>)? = null,
    /**
     * True shows the EMA number also when the account has none, as a faint "No EMA number" (the player app, Ernesto
     * 2026-12-01). False hides the field for an account without one (the admin app).
     */
    alwaysShowEmaNumber: Boolean = false,
    /**
     * Saves the food restrictions of the profile, with the consent of the person (Ernesto, 2026-12-02), and in the
     * registrations of the tournaments that the person picks. The registrations start with them. Without it, the dialog
     * has no field for them.
     */
    onSaveFood: (suspend (food: String, consent: Boolean, tournaments: List<String>) -> AppResult<UserProfile>)? = null,
    /**
     * Where the food restrictions of the person are. When its registrations in tournaments that go on have others, a
     * change asks which ones change too ([FoodScopeDialog]). Null, or a failure to read them, asks nothing.
     */
    loadFoodPlaces: (suspend () -> FoodRestrictionsPlaces?)? = null,
    /** Only for a super admin: lets the person change the own EMA number. The field then shows also without one. */
    emaEditor: ProfileEmaEditor? = null,
) {
    val scope = rememberCoroutineScope()
    var alias by remember(profile.uid) { mutableStateOf(profile.alias) }
    var food by remember(profile.uid) { mutableStateOf(profile.foodRestrictions) }
    // The saved text had the consent already.
    var foodConsent by remember(profile.uid) { mutableStateOf(profile.foodRestrictions.isNotBlank()) }
    var photoProfile by remember(profile.uid) { mutableStateOf(profile) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    var savingVisibility by remember { mutableStateOf(false) }
    var visibilityError by remember { mutableStateOf<UiText?>(null) }
    // The question of the registrations that change too, and its answer, which the next save uses.
    var foodQuestion by remember { mutableStateOf<FoodScopeQuestion?>(null) }
    var askedTournaments by remember { mutableStateOf<List<String>?>(null) }
    val trimmedAlias = alias.trim()
    val aliasChanged = trimmedAlias.isNotEmpty() && trimmedAlias != profile.alias.trim()
    val foodChanged = onSaveFood != null && food.trim() != profile.foodRestrictions.trim()
    val canSave = !saving && (aliasChanged || foodChanged) && trimmedAlias.isNotEmpty() && (!foodChanged || food.isBlank() || foodConsent)

    // The function reads the state when it runs. A callback that captured older values could save a stale alias.
    fun save() {
        val newAlias = alias.trim()
        val newFood = food.trim()
        val saveAlias = newAlias.isNotEmpty() && newAlias != profile.alias.trim()
        val saveFood = onSaveFood != null && newFood != profile.foodRestrictions.trim()
        if (saving || newAlias.isEmpty() || !(saveAlias || saveFood) || (saveFood && newFood.isNotEmpty() && !foodConsent)) return
        saving = true
        error = null
        scope.launch {
            val tournaments = if (saveFood && askedTournaments == null) {
                val question = loadFoodPlaces?.invoke()?.let { FoodScopeQuestion.of(it, newFood, null) }
                if (question != null) {
                    // The dialog asks, and its Save comes back here with the answer.
                    foodQuestion = question
                    saving = false
                    return@launch
                }
                emptyList()
            } else {
                askedTournaments.orEmpty()
            }
            askedTournaments = null
            var saved: UserProfile? = null
            var failure: UiText? = null
            if (saveAlias) {
                when (val result = onSaveAlias(newAlias)) {
                    is AppResult.Success -> saved = result.value
                    is AppResult.Failure -> failure = result.error.toUiText()
                }
            }
            if (failure == null && saveFood) {
                when (val result = onSaveFood(newFood, foodConsent, tournaments)) {
                    is AppResult.Success -> saved = result.value
                    is AppResult.Failure -> failure = result.error.toUiText()
                }
            }
            saved?.let(onSaved)
            if (failure == null) onDismiss() else error = failure
            saving = false
        }
    }

    suspend fun savePhoto(call: suspend () -> AppResult<UserProfile>): UiText? = when (val result = call()) {
        is AppResult.Success -> {
            photoProfile = result.value
            onSaved(result.value)
            null
        }

        is AppResult.Failure -> result.error.toUiText()
    }

    fun setPublicPhoto(visible: Boolean) {
        val call = onSetPublicPhoto ?: return
        if (savingVisibility) return
        savingVisibility = true
        visibilityError = null
        scope.launch {
            savePhoto { call(visible) }?.let { visibilityError = it }
            savingVisibility = false
        }
    }

    var askingAnalytics by remember { mutableStateOf(false) }
    LocalAnalyticsConsent.current?.let { consent ->
        if (askingAnalytics) {
            ConsentDialog(
                onAnswer = {
                    consent.onChange(it)
                    askingAnalytics = false
                },
                onDismiss = { askingAnalytics = false },
            )
        }
    }

    var confirmingDelete by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<UiText?>(null) }
    if (confirmingDelete && onDeleteAccount != null) {
        DeleteOwnAccountDialog(
            deleting = saving,
            error = deleteError,
            onDismiss = {
                confirmingDelete = false
                deleteError = null
            },
            onConfirm = {
                saving = true
                deleteError = null
                scope.launch {
                    when (val result = onDeleteAccount()) {
                        is AppResult.Success -> {
                            saving = false
                            onDismiss()
                            onAccountDeleted()
                        }
                        is AppResult.Failure -> {
                            deleteError = result.error.toUiText()
                            saving = false
                        }
                    }
                }
            },
        )
        return
    }

    var changingEma by remember { mutableStateOf(false) }
    if (changingEma && emaEditor != null) {
        ProfileEmaDialog(
            editor = emaEditor,
            current = profile.emaId?.trim()?.takeIf { it.isNotEmpty() },
            onSaved = {
                photoProfile = it
                onSaved(it)
            },
            onDismiss = { changingEma = false },
        )
        return
    }

    foodQuestion?.let { question ->
        FoodScopeDialog(
            question = question,
            inRegistration = false,
            onConfirm = {
                foodQuestion = null
                askedTournaments = it.tournaments
                save()
            },
            onDismiss = { foodQuestion = null },
        )
        return
    }

    TrackedDialog("Profile") {
        AlertDialog(
            textScrolls = true,
            modifier = Modifier.appFocusGroup(),
            onDismissRequest = { if (!saving) onDismiss() },
            // The title is centered, like in the other dialogs. The version of the running app sits faint in the top left corner.
            title = {
                // A cross in the top right corner closes the dialog. It takes the place of a Close button, which made
                // the dialog taller on a phone (Ernesto, 2026-11-26).
                ClosableDialogTitle(onClose = onDismiss, enabled = !saving) {
                    Box(Modifier.fillMaxWidth()) {
                        MtsDialogTitle(stringResource(Res.string.profile_title))
                        // Out of the margin that the title keeps for the cross, in the corner of the dialog.
                        AppVersionLabel(Modifier.align(Alignment.TopStart).offset(x = (-52).dp, y = (-16).dp))
                    }
                }
            },
            text = {
                // It scrolls when the window is not tall enough, so no field is cut.
                Column(
                    modifier = Modifier.fillMaxWidth().dialogVerticalScroll().padding(bottom = MtsDialogPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // The photo is small. The EMA number, a short field, sits beside it.
                    // The preferences come first, under the title: the theme and the language. A line with room above and
                    // below keeps them apart from the profile.
                    ThemeSelector(Modifier.padding(bottom = MtsTheme.spacing.md))
                    // Only in the player app, which offers the size of its text (UX review for older players, 5-dic-2026).
                    TextSizeSelector(Modifier.padding(bottom = MtsTheme.spacing.md))
                    LanguageSelector(Modifier.fillMaxWidth())
                    MtsSectionDivider(Modifier.padding(vertical = MtsTheme.spacing.lg))
                    // The photo sits beside the EMA number and the alias, centered on them. On a phone it is small. On a bigger
                    // window there is room, so it is as tall as both fields.
                    // With big letters the fields need the whole width (the EMA number never breaks in two lines, its
                    // label neither), so the photo goes above them, and the line above keeps the same room on both sides.
                    val compact = MtsTheme.windowWidth == MtsWindowWidth.Compact
                    val photo: @Composable () -> Unit = {
                        PhotoEditor(
                            photoUrl = photoProfile.photoUrl,
                            hasOwnPhoto = photoProfile.hasOwnPhoto,
                            name = profile.alias.ifBlank { profile.email },
                            onUpload = { contentType, bytes -> savePhoto { onSavePhoto(contentType, bytes) } },
                            onRemove = { savePhoto { onRemovePhoto() } },
                            photoSize = if (compact) 80.dp else 128.dp,
                            editBadge = true,
                            // The person accepts that the photo is public before choosing it. With the switch below, the
                            // notice also says how to hide it.
                            uploadNotice = stringResource(Res.string.photo_public_notice_text) +
                                if (onSetPublicPhoto != null && profile.emaId != null) "\n\n" + stringResource(Res.string.photo_public_notice_hide) else "",
                        )
                    }
                    val stacked = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE
                    PhotoBesideFields(stacked, if (compact) 12.dp else 16.dp, photo) { fieldsModifier ->
                        Column(fieldsModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Read only: an admin sets the EMA number. Without one, the player app says so faintly.
                            // A super admin gets a pencil that changes it.
                            val emaId = profile.emaId?.trim()?.takeIf { it.isNotEmpty() }
                            if (emaId != null || alwaysShowEmaNumber || emaEditor != null) {
                                // A tap copies the EMA number (Ernesto, 2026-12-01). Nothing to copy without one.
                                val emaInteraction = remember { MutableInteractionSource() }
                                if (emaId != null) {
                                    val copyEma by rememberUpdatedState(rememberCopyAction(emaId, CopiedValue.EMA_NUMBER))
                                    LaunchedEffect(emaInteraction) {
                                        emaInteraction.interactions.collect { if (it is PressInteraction.Release) copyEma() }
                                    }
                                }
                                OutlinedTextField(
                                    value = emaId ?: stringResource(Res.string.profile_ema_number_none),
                                    onValueChange = {},
                                    label = { Text(stringResource(Res.string.profile_ema_number)) },
                                    trailingIcon = {
                                        if (emaEditor != null) {
                                            FocusedIconButton(
                                                onClick = { changingEma = true },
                                                enabled = !saving,
                                                buttonModifier = Modifier.testTag(PROFILE_EMA_CHANGE_TAG),
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = stringResource(Res.string.profile_ema_change))
                                            }
                                        } else {
                                            InfoIcon(stringResource(Res.string.profile_ema_number_info))
                                        }
                                    },
                                    readOnly = true,
                                    // Not one line: «No EMA number» did not fit beside the photo with the icon.
                                    textStyle = if (emaId == null) {
                                        LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        LocalTextStyle.current
                                    },
                                    interactionSource = emaInteraction,
                                    modifier = Modifier.fillMaxWidth().testTag("profile-ema-number"),
                                )
                            }
                            OutlinedTextField(
                                value = alias,
                                onValueChange = {
                                    alias = it.take(MAX_ALIAS_LENGTH)
                                    error = null
                                },
                                label = { Text(stringResource(Res.string.profile_alias)) },
                                // The alias is private. The tooltip says who sees it and what it is for.
                                trailingIcon = { InfoIcon(stringResource(Res.string.profile_alias_info)) },
                                supportingText = error?.let { message -> { Text(message.asString()) } },
                                isError = error != null,
                                singleLine = true,
                                enabled = !saving,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    // Only the photo of an EMA player shows in public places, so only an account with an EMA number
                    // chooses. The tooltip says where the photo shows and which one.
                    if (onSetPublicPhoto != null && profile.emaId != null) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            MtsSwitchRow(
                                checked = photoProfile.publicPhoto,
                                onCheckedChange = { setPublicPhoto(it) },
                                enabled = !saving && !savingVisibility,
                                gap = 12.dp,
                                modifier = Modifier.weight(1f, fill = false),
                            ) {
                                Text(stringResource(Res.string.profile_public_photo), Modifier.weight(1f, fill = false).padding(end = 12.dp))
                            }
                            InfoIcon(stringResource(Res.string.profile_public_photo_info))
                        }
                        visibilityError?.let {
                            Text(it.asString(), Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        }
                    }
                    OutlinedTextField(
                        value = profile.email,
                        onValueChange = {},
                        label = { Text(stringResource(Res.string.field_email)) },
                        readOnly = true,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    // Private. The registrations start with them, and a change in a registration comes back here.
                    if (onSaveFood != null) {
                        OutlinedTextField(
                            value = food,
                            onValueChange = {
                                food = it.take(MAX_FOOD_RESTRICTIONS_LENGTH)
                                error = null
                            },
                            label = { Text(stringResource(Res.string.profile_food)) },
                            trailingIcon = { InfoIcon(stringResource(Res.string.profile_food_info)) },
                            enabled = !saving,
                            modifier = Modifier.fillMaxWidth().testTag(PROFILE_FOOD_TAG).tabMovesFocus(),
                        )
                        if (food.isNotBlank() && food.trim() != profile.foodRestrictions.trim()) {
                            MtsCheckboxRow(
                                text = stringResource(Res.string.profile_food_consent),
                                checked = foodConsent,
                                onCheckedChange = { foodConsent = it },
                                enabled = !saving,
                                modifier = Modifier.fillMaxWidth().testTag(PROFILE_FOOD_CONSENT_TAG),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    // Save belongs to the alias, so it comes right after the fields. The cross of the title closes the dialog.
                    // It has as much room above as below, where the line of the account actions has its own padding
                    // (Ernesto, 2026-11-26).
                    MtsDialogButtons(Modifier.padding(top = MtsTheme.spacing.sm)) {
                        // While it saves, the button keeps its color with a spinner; save() ignores another press (busy-confirm-buttons).
                        val savingProfile = saving && !confirmingDelete
                        FocusedButton(enabled = canSave || savingProfile, onClick = { save() }) {
                            BusyButtonText(stringResource(Res.string.action_save), busy = savingProfile)
                        }
                    }
                    // The actions on the account, apart from the form: all of them are secondary destructive buttons.
                    // The anonymous analytics are one of them, not a switch in the form (Ernesto, 2026-11-27): the button opens
                    // the same screen as the first start, where the user accepts or declines again.
                    val analyticsConsent = LocalAnalyticsConsent.current
                    if (onSignOut != null || onDeleteAccount != null || analyticsConsent != null) {
                        // The same room above and below the line, more than between the fields (Ernesto, 14-dic-2026:
                        // always symmetric, as the eye sees it). A text button keeps an empty band above its text, so
                        // the line gets as much more room above when one comes first; the filled Logout alone does not.
                        val textButtonFirst = analyticsConsent != null || onSignOut == null
                        MtsSectionDivider(
                            Modifier.padding(top = MtsTheme.spacing.sm + if (textButtonFirst) TextButtonEmptyBand else 0.dp, bottom = MtsTheme.spacing.sm),
                        )
                        AccountActions {
                            // The anonymous analytics first, as red text without a border; then Logout, red and filled; and
                            // Delete my account right under Logout, as red text (Ernesto, 16-dic-2026).
                            if (analyticsConsent != null) {
                                DestructiveButton(
                                    Res.string.consent_title,
                                    !saving,
                                    filled = false,
                                    modifier = Modifier.testTag(PROFILE_ANALYTICS_TAG),
                                ) { askingAnalytics = true }
                            }
                            onSignOut?.let {
                                // A text button looks shorter than its height, so the filled one needs more room to look evenly spaced.
                                if (analyticsConsent != null) Spacer(Modifier.height(MtsTheme.spacing.sm))
                                DestructiveButton(Res.string.action_logout, !saving, filled = true, onClick = it)
                            }
                            if (onDeleteAccount != null) {
                                if (onSignOut != null) Spacer(Modifier.height(MtsTheme.spacing.sm))
                                DestructiveButton(Res.string.profile_delete_account, !saving, filled = false) { confirmingDelete = true }
                            }
                        }
                    }
                }
            },
            // Save sits under the fields it belongs to, inside the content.
            // No buttons under the content: its scroll reaches the bottom edge of the dialog (Ernesto, 2026-12-06).
            confirmButton = ButtonsInContent,
        )
    }
}

/** The empty band a text button keeps between its edge and its text: (48 dp of touch target - 20 dp of text) / 2, minus 1 dp so a first line with accented capitals (Í) still looks centred. */
private val TextButtonEmptyBand = 13.dp

/** The room above and below the text inside a text button of the account. */
private val TextButtonPadding = 8.dp

/** An info icon that shows [text] in a tooltip. The text is also what a screen reader says. */
@Composable
private fun InfoIcon(text: String) {
    AppTooltipBox(text) {
        Icon(Icons.Outlined.Info, contentDescription = text, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The account buttons, one under the other: as wide as the dialog on a phone, all as wide as the longest on a bigger window. */
@Composable
private fun AccountActions(content: @Composable () -> Unit) {
    val compact = MtsTheme.windowWidth == MtsWindowWidth.Compact
    Column(
        if (compact) Modifier.fillMaxWidth() else Modifier.width(IntrinsicSize.Max),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) { content() }
}

/** A red button of the account: filled for the usual action (logout), only text for the special ones. */
@Composable
private fun DestructiveButton(
    text: StringResource,
    enabled: Boolean,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    if (filled) {
        FocusedButton(
            enabled = enabled,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            buttonModifier = Modifier.fillMaxWidth(),
            colors = MtsButtons.destructiveColors(),
        ) { ButtonText(stringResource(text), textAlign = TextAlign.Center) }
    } else {
        // A low text button: these rare actions take little height.
        FocusedTextButton(
            enabled = enabled,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            buttonModifier = modifier.fillMaxWidth().heightIn(min = 32.dp),
            // Some room above and below the text too: a text in two lines (big letters) still keeps a band around it,
            // so the separator above the first one stays centred.
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = TextButtonPadding),
            colors = MtsButtons.destructiveTextColors(),
        ) { ButtonText(stringResource(text), textAlign = TextAlign.Center) }
    }
}

/** Asks before the own account is deleted. Cancel has the focus, so Enter never deletes by mistake. */
@Composable
private fun DeleteOwnAccountDialog(
    deleting: Boolean,
    error: UiText?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val deleteFocus = remember { FocusRequester() }
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancelFocus.requestFocus() }
    TrackedDialog("DeleteOwnAccount") {
        AlertDialog(
            modifier = Modifier.appFocusGroup(),
            onDismissRequest = { if (!deleting) onDismiss() },
            title = { ClosableDialogTitle(stringResource(Res.string.profile_delete_account_title), onClose = onDismiss, enabled = !deleting, focusRequester = cancelFocus) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MtsDialogText(stringResource(Res.string.profile_delete_account_message))
                    error?.let { Text(it.asString(), Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
                }
            },
            confirmButton = {
                MtsDialogButtons {
                    FocusedButton(
                        onClick = { if (!deleting) onConfirm() },
                        focusRequester = deleteFocus,
                        buttonModifier = Modifier.focusLoop(cancelFocus, cancelFocus),
                        colors = MtsButtons.destructiveColors(),
                    ) { BusyButtonText(stringResource(Res.string.profile_delete_account_confirm), busy = deleting) }
                }
            },
        )
    }
}

/** The switch of the anonymous analytics in the profile. */
const val PROFILE_ANALYTICS_TAG = "profile-analytics"

/** The field of the food restrictions in the profile, and its consent. */
const val PROFILE_FOOD_TAG = "profile-food"
const val PROFILE_FOOD_CONSENT_TAG = "profile-food-consent"

/** The photo beside the fields of the profile, centred on them, or above them when [stacked]. */
@Composable
private fun PhotoBesideFields(stacked: Boolean, spacing: Dp, photo: @Composable () -> Unit, fields: @Composable (Modifier) -> Unit) {
    if (stacked) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm), horizontalAlignment = Alignment.CenterHorizontally) {
            photo()
            fields(Modifier.fillMaxWidth())
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing), verticalAlignment = Alignment.CenterVertically) {
            photo()
            fields(Modifier.weight(1f))
        }
    }
}
