package com.etologic.mahjongtournamentsuite.player

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.LocalTopBarLabels
import com.etologic.mahjongtournamentsuite.presentation.components.ProfileDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ProfileEmaEditor
import com.etologic.mahjongtournamentsuite.presentation.components.ProfileTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.SignOutConfirmDialog
import com.etologic.mahjongtournamentsuite.presentation.components.SuiteAppSwitchButton
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteApp
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalMtsWindowWidth
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.menu_profile
import mahjongtournamentsuite.playerapp.generated.resources.menu_sign_in
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The Exit and Profile buttons and their dialogs. The screen owns the state, so the dialogs stay open
 * when the top bar buttons are inside a three-dots menu that closes.
 */
class AccountActions(
    private val session: PlayerSessionPresenter,
    private val navController: NavHostController,
    private val scope: CoroutineScope,
) {
    private var profile by mutableStateOf<UserProfile?>(null)

    /** The own profile shown on the Profile button: the photo and the name. */
    private var me by mutableStateOf<UserProfile?>(null)
    private var error by mutableStateOf<UiText?>(null)
    private var confirmingSignOut by mutableStateOf(false)

    /** Null until the session is known. Without an account the button opens the sign-in. */
    private var signedIn by mutableStateOf<Boolean?>(null)

    /** True for an admin or an editor, who also gets the button that opens the admin app. */
    private var canManage by mutableStateOf(false)

    private fun openProfile() {
        scope.launch {
            when (val result = session.loadProfile()) {
                is AppResult.Success -> {
                    profile = result.value
                    me = result.value
                }
                is AppResult.Failure -> error = result.error.toUiText()
            }
        }
    }

    /**
     * The Profile button left of the title. The Exit button is inside the profile dialog.
     * Without an account it is the Sign in button: everything can be read without one.
     */
    /** Reads whether there is an account and whether it can open the admin app. */
    suspend fun loadSession() {
        signedIn = session.hasSession()
        canManage = signedIn == true && session.canManage()
        me = if (signedIn == true) session.cachedProfile() else null
    }

    /**
     * The button to the admin app, for admins and editors, apart from [Buttons] so that a tournament keeps it in sight
     * also on a phone (Ernesto, 2026-12-14). With a [tournamentId] the admin app opens that tournament.
     */
    @Composable
    fun AppSwitchButton(tournamentId: String? = null) {
        LaunchedEffect(Unit) { loadSession() }
        if (canManage) SuiteAppSwitchButton(SuiteApp.ADMIN, tournamentId)
    }

    /** The profile, or Sign in without an account, and the button to the admin app unless [withAppSwitch] is false. */
    @Composable
    fun Buttons(withAppSwitch: Boolean = true) {
        LaunchedEffect(Unit) { loadSession() }
        when (signedIn) {
            null -> Unit
            true -> {
                // Like the admin app: the photo and the name, in two lines when it is long, or in one with the EMA number
                // under it when the account has an EMA player. Until the profile loads, the plain button.
                val user = me
                if (user == null) {
                    AppTopBarButton(text = stringResource(Res.string.menu_profile), icon = Icons.Default.Person, onClick = ::openProfile)
                } else {
                    ProfileTopBarButton(
                        profile = user,
                        name = user.alias.trim().ifBlank { user.email.substringBefore("@") },
                        clickLabel = stringResource(Res.string.menu_profile),
                        onClick = ::openProfile,
                        secondLine = user.emaId?.trim()?.takeIf { it.isNotEmpty() },
                        labeledInMenus = false,
                    )
                }
                if (withAppSwitch && canManage) SuiteAppSwitchButton(SuiteApp.ADMIN)
            }
            false -> {
                // From a tablet up the guest reads «Sign in», not only an arrow; on a phone the bar has room for the icon
                // only (UX review, 5-dic-2026).
                val labeled = LocalTopBarLabels.current || !LocalMtsWindowWidth.current.isCompact
                CompositionLocalProvider(LocalTopBarLabels provides labeled) {
                    AppTopBarButton(
                        text = stringResource(Res.string.menu_sign_in),
                        icon = Icons.AutoMirrored.Filled.Login,
                        onClick = { navController.navigate(SignInRoute()) },
                    )
                }
            }
        }
    }

    @Composable
    fun Dialogs() {
        if (confirmingSignOut) {
            SignOutConfirmDialog(
                onConfirm = {
                    confirmingSignOut = false
                    scope.launch {
                        session.signOut()
                        // The same screens stay open, now without the own player. The sign out suspends, and the
                        // navigation must run on the main thread, also in the UI tests.
                        withContext(Dispatchers.Main) { navController.reopen(navController.openRoutes()) }
                    }
                },
                onDismiss = { confirmingSignOut = false },
            )
        }
        profile?.let { current ->
            ProfileDialog(
                profile = current,
                onSaveAlias = session::updateAlias,
                onSavePhoto = session::updatePhoto,
                onRemovePhoto = session::removePhoto,
                onSetPublicPhoto = session::setPublicPhoto,
                onSaveFood = { food, consent, tournaments -> session.setFoodRestrictions(food, consent, tournaments = tournaments) },
                loadFoodPlaces = { (session.foodRestrictionsPlaces() as? AppResult.Success)?.value },
                alwaysShowEmaNumber = true,
                // A super admin changes the own EMA number here too (Ernesto, 2026-12-14). The server refuses a number
                // of another account: the player app does not list the accounts.
                emaEditor = if (GlobalUserRole.SUPER_ADMIN in current.roles) {
                    val registration = koinInject<PlayerRegistrationPresenter>()
                    remember(registration, session) {
                        ProfileEmaEditor(
                            loadPlayers = { (registration.loadRegistry() as? AppResult.Success)?.value.orEmpty() },
                            save = session::updateOwnEmaId,
                        )
                    }
                } else {
                    null
                },
                onSaved = {
                    profile = it
                    me = it
                },
                onDismiss = { profile = null },
                onSignOut = {
                    profile = null
                    confirmingSignOut = true
                },
                onDeleteAccount = session::deleteAccount,
                onAccountDeleted = {
                    profile = null
                    me = null
                    // As after a sign out: the same screens stay open, now without an account.
                    scope.launch { withContext(Dispatchers.Main) { navController.reopen(navController.openRoutes()) } }
                },
            )
        }
        error?.let { AppErrorDialog(message = it, onDismiss = { error = null }) }
    }
}

@Composable
fun rememberAccountActions(navController: NavHostController): AccountActions {
    val session = koinInject<PlayerSessionPresenter>()
    val scope = rememberCoroutineScope()
    val actions = remember(session, navController, scope) { AccountActions(session, navController, scope) }
    // On a phone with a back button the account buttons wait inside the closed three-dots menu. The session is read
    // now, so the menu does not open empty for a moment while it loads.
    LaunchedEffect(actions) { actions.loadSession() }
    return actions
}
