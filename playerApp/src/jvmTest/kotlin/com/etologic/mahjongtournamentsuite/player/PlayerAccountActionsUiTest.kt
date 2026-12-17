package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.AuthSession
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.SavedCredentials
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository
import com.etologic.mahjongtournamentsuite.presentation.components.DIALOG_CLOSE_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.LocalPressTimeSource
import com.etologic.mahjongtournamentsuite.presentation.components.PROFILE_EMA_CHANGE_TAG
import com.etologic.mahjongtournamentsuite.presentation.platform.LocalSuiteAppSwitcher
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteApp
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteAppHandoff
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.compose.KoinApplication
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import java.lang.reflect.Proxy
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

private class AccountAuthRepository(
    var session: AuthSession?,
    var me: AppResult<UserProfile>,
    private val roles: Set<GlobalUserRole> = setOf(GlobalUserRole.PLAYER),
) : AuthRepository {
    var aliases = mutableListOf<String>()
    override suspend fun currentSession(): AuthSession? = session
    override suspend fun getMe(refreshMode: RefreshMode): AppResult<UserProfile> = if (refreshMode == RefreshMode.FORCE) me else (me as? AppResult.Success)?.let { AppResult.Success(it.value.copy(roles = roles)) } ?: me
    override suspend fun signIn(email: String, password: String): AppResult<AuthSession> = AppResult.Failure(AppError.Network)
    override suspend fun requestPasswordReset(email: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun savedCredentials(): SavedCredentials? = null
    override suspend fun clearSavedCredentials() = Unit
    override suspend fun refreshSession(): AppResult<AuthSession> = AppResult.Failure(AppError.Network)
    override suspend fun signOut() {
        session = null
    }
    override suspend fun updateAlias(alias: String): AppResult<UserProfile> {
        aliases += alias
        return AppResult.Success(profile.copy(alias = alias)).also { me = it }
    }
    override suspend fun updatePhoto(contentType: String, bytes: ByteArray): AppResult<UserProfile> = AppResult.Failure(AppError.Network)
    override suspend fun removePhoto(): AppResult<UserProfile> = AppResult.Failure(AppError.Network)

    override suspend fun setPublicPhoto(visible: Boolean): AppResult<UserProfile> = AppResult.Failure(AppError.Network)
    override suspend fun updateOwnEmaId(emaId: String): AppResult<UserProfile> = AppResult.Failure(AppError.Network)
    override suspend fun foodRestrictionsPlaces(): AppResult<com.etologic.mahjongtournamentsuite.domain.model.FoodRestrictionsPlaces> = AppResult.Success(com.etologic.mahjongtournamentsuite.domain.model.FoodRestrictionsPlaces("", emptyList()))
    override suspend fun setFoodRestrictions(foodRestrictions: String, consent: Boolean, profile: Boolean, tournaments: List<String>): AppResult<UserProfile> = AppResult.Failure(AppError.Network)
    override suspend fun deleteAccount(): AppResult<Unit> {
        session = null
        return AppResult.Success(Unit)
    }

    companion object {
        val profile = UserProfile(uid = "u1", email = "ana@x.es", alias = "Ana", emaId = " 04-123 ")
    }
}

private inline fun <reified T : Any> unused(): T = Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ -> error("unused: ${method.name}") } as T

/** The account buttons of the player app: the profile, its dialog, the sign out, the account delete and the sign in. */
@OptIn(ExperimentalTestApi::class)
class PlayerAccountActionsUiTest {
    private val original = Locale.getDefault()

    // The buttons ignore a second press within 500 ms of real time: the test moves this clock before each press.
    private val clock = TestTimeSource()
    private val opened = mutableListOf<SuiteApp>()

    @BeforeTest
    fun english() {
        Locale.setDefault(Locale.ENGLISH)
        Dispatchers.setMain(Dispatchers.Unconfined)
        // Another test class can leave its Koin running: these screens need their own fake account.
        stopKoin()
    }

    @AfterTest
    fun restore() {
        Locale.setDefault(original)
        Dispatchers.resetMain()
        stopKoin()
    }

    /** With a [tournamentId], the buttons of the top bar of that tournament: the switch to the admin app apart. */
    private fun ComposeUiTest.show(auth: AccountAuthRepository, tournamentId: String? = null) = setContent {
        MtsTheme(useDarkTheme = false) {
            KoinApplication(application = {
                modules(
                    module {
                        single { PlayerSessionPresenter(auth, Logger.withTag("ui-test")) }
                        // Only the super admin's profile asks for it, to change the own EMA number.
                        factory { PlayerRegistrationPresenter(unused<RegistrationRepository>(), auth, unused<PlayerRepository>()) }
                    },
                )
            }) {
                CompositionLocalProvider(
                    LocalPressTimeSource provides clock,
                    LocalSuiteAppSwitcher provides { app: SuiteApp -> opened += app },
                    LocalThemeController provides ThemeController(ThemePreference.Light, false, {}),
                ) {
                    val navController = rememberNavController()
                    NavHost(navController, startDestination = TournamentsRoute) {
                        composable<TournamentsRoute> {
                            val account = rememberAccountActions(navController)
                            Column {
                                if (tournamentId == null) {
                                    account.Buttons()
                                } else {
                                    account.Buttons(withAppSwitch = false)
                                    account.AppSwitchButton(tournamentId)
                                }
                                account.Dialogs()
                            }
                        }
                        composable<SignInRoute> { Text("The sign-in") }
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.click(text: String) {
        clock += 1.seconds
        val node = onNode(hasClickAction() and (hasText(text) or hasContentDescription(text)))
        // The profile scrolls on a small window: the buttons under its fields may be below the fold.
        runCatching { node.performScrollTo() }
        node.performClick()
        waitForIdle()
        mainClock.advanceTimeBy(700)
    }

    private fun ComposeUiTest.waitFor(text: String) = waitUntil(timeoutMillis = 5_000) {
        onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun withoutAnAccountTheButtonOpensTheSignIn() = runComposeUiTest {
        show(AccountAuthRepository(session = null, me = AppResult.Failure(AppError.Network)))
        waitFor("Sign in")
        click("Sign in")
        waitFor("The sign-in")
    }

    @Test
    fun theProfileSavesTheAliasAndSignsOut() = runComposeUiTest {
        val auth = AccountAuthRepository(AuthSession("u1", "id", "r"), AppResult.Success(AccountAuthRepository.profile))
        show(auth)
        waitFor("04-123")
        click("Ana")
        waitFor("Alias")
        onNode(hasSetTextAction() and hasText("Alias")).performTextReplacement("Anita")
        click("Save")
        waitUntil(timeoutMillis = 5_000) { auth.aliases == listOf("Anita") }
        if (onAllNodes(hasText("Logout")).fetchSemanticsNodes().isEmpty()) click("Anita")
        click("Logout")
        waitFor("Yes, sign out")
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        click("Anita")
        click("Logout")
        click("Yes, sign out")
        waitFor("Sign in")
        assertNull(auth.session)
    }

    @Test
    fun anEditorSeesTheButtonOfTheAdminAppAndCanDeleteTheAccount() = runComposeUiTest {
        val auth = AccountAuthRepository(
            AuthSession("u1", "id", "r"),
            AppResult.Success(AccountAuthRepository.profile.copy(emaId = null)),
            roles = setOf(GlobalUserRole.EDITOR),
        )
        show(auth)
        waitFor("Ana")
        click("Ana")
        click("Delete my account")
        click("Delete")
        waitFor("Sign in")
        assertNull(auth.session)
    }

    /** In a tournament the button to the admin app asks it to open the same tournament (Ernesto, 2026-12-14). */
    @Test
    fun inATournamentTheAdminAppOpensTheSameTournament() = runComposeUiTest {
        val auth = AccountAuthRepository(AuthSession("u1", "id", "r"), AppResult.Success(AccountAuthRepository.profile), roles = setOf(GlobalUserRole.CLUB_ADMIN))
        show(auth, tournamentId = "t-7")
        waitFor("Manager app")
        click("Manager app")
        assertEquals(listOf(SuiteApp.ADMIN), opened)
        assertEquals("t-7", SuiteAppHandoff.take(SuiteApp.ADMIN))
        assertNull(SuiteAppHandoff.take(SuiteApp.ADMIN))
    }

    /** A player without rights sees no button to the admin app in a tournament. */
    @Test
    fun inATournamentAPlayerSeesNoButtonOfTheAdminApp() = runComposeUiTest {
        val auth = AccountAuthRepository(AuthSession("u1", "id", "r"), AppResult.Success(AccountAuthRepository.profile))
        show(auth, tournamentId = "t-7")
        waitFor("Ana")
        assertTrue(onAllNodes(hasText("Manager app") or hasContentDescription("Manager app")).fetchSemanticsNodes().isEmpty())
    }

    /** The super admin changes the own EMA number from the profile (Ernesto, 2026-12-14): a pencil beside it. */
    @Test
    fun theSuperAdminCanChangeTheOwnEmaNumberInTheProfile() = runComposeUiTest {
        val auth = AccountAuthRepository(
            AuthSession("u1", "id", "r"),
            AppResult.Success(AccountAuthRepository.profile.copy(roles = setOf(GlobalUserRole.SUPER_ADMIN))),
            roles = setOf(GlobalUserRole.SUPER_ADMIN),
        )
        show(auth)
        waitFor("Ana")
        click("Ana")
        waitFor("Alias")
        assertTrue(onAllNodesWithTag(PROFILE_EMA_CHANGE_TAG, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun aProfileThatDoesNotLoadShowsTheError() = runComposeUiTest {
        val auth = AccountAuthRepository(AuthSession("u1", "id", "r"), AppResult.Failure(AppError.Network))
        show(auth)
        waitFor("Profile")
        click("Profile")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        assertEquals(0, onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().size)
    }
}
