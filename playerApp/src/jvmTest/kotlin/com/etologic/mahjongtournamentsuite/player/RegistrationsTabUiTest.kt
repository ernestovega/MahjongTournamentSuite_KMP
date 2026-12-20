package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.AuthSession
import com.etologic.mahjongtournamentsuite.domain.model.DrawAssignment
import com.etologic.mahjongtournamentsuite.domain.model.NewRegistration
import com.etologic.mahjongtournamentsuite.domain.model.NoEmaRegistrationRequest
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.PublicRegistration
import com.etologic.mahjongtournamentsuite.domain.model.RegisterRequest
import com.etologic.mahjongtournamentsuite.domain.model.RegisterResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationAccount
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtra
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraOption
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraType
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationImport
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationOptions
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationOptionsResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationPhase
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationTeam
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationUpdate
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRankings
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.BUSY_BUTTON_PROGRESS_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.LocalPullToRefreshEnabled
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedScreen
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlinx.coroutines.CompletableDeferred
import org.koin.compose.KoinApplication
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import java.lang.reflect.Proxy
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val settings = RegistrationSettings(status = RegistrationPhase.OPEN, maxPlayers = 2, closesOn = "2027-01-31", slug = "mo-2027", confirmed = 2, waiting = 1)

private val tournament = Tournament(
    id = "t",
    name = "Madrid Open",
    isTeams = true,
    numPlayers = 0,
    numRounds = 7,
    drawPending = true,
    registration = settings,
)

private val publicList = TournamentRegistrations(
    settings = settings,
    isTeams = true,
    registrations = listOf(
        PublicRegistration("10990001", "ANA LOPEZ", "ES", RegistrationStatus.CONFIRMED, 1, teamId = "dragons"),
        PublicRegistration("10990002", "BEA RUIZ", "IT", RegistrationStatus.CONFIRMED, 2),
        PublicRegistration("10990003", "CARLA GIL", "FR", RegistrationStatus.WAITING, 1),
    ),
    teams = listOf(RegistrationTeam("dragons", "Dragons", "10990001", listOf("10990001"))),
)

/** The registrations of the server in memory. It records the calls of the person. */
private class FakeRegistrations(var own: OwnRegistration? = null, var list: TournamentRegistrations = publicList) : RegistrationRepository {
    val registered = mutableListOf<RegisterRequest>()
    var cancelled = 0

    /** When set, the cancel waits for it: the server is slow. */
    var cancelGate: CompletableDeferred<Unit>? = null

    /** When set, the reads of the list wait for it. */
    var listGate: CompletableDeferred<Unit>? = null
    var listReads = 0

    override suspend fun loadPublicList(tournamentId: String): AppResult<TournamentRegistrations> {
        listReads++
        listGate?.await()
        return AppResult.Success(list)
    }
    override suspend fun resolveLink(slug: String) = AppResult.Success("t")
    override suspend fun loadAccount(tournamentId: String, emaId: String) = AppResult.Success(RegistrationAccount(hasAccount = false))
    override suspend fun register(tournamentId: String, request: RegisterRequest): AppResult<RegisterResult> {
        registered += request
        return AppResult.Success(RegisterResult(RegistrationStatus.PENDING, null, "da***@example.com", null))
    }
    override suspend fun confirm(tournamentId: String, token: String) = AppResult.Success(own!!)
    override suspend fun loadOwn(tournamentId: String): AppResult<OwnRegistration?> = AppResult.Success(own)
    override suspend fun updateOwn(tournamentId: String, foodRestrictions: String, consent: Boolean, extras: Map<String, RegistrationExtraAnswer>?, saveFoodToProfile: Boolean) = AppResult.Success(own!!.copy(foodRestrictions = foodRestrictions, extras = extras ?: own!!.extras).also { own = it })
    override suspend fun cancelOwn(tournamentId: String): AppResult<Unit> {
        cancelGate?.await()
        cancelled++
        own = null
        return AppResult.Success(Unit)
    }
    override suspend fun createTeam(tournamentId: String, name: String) = AppResult.Success(own!!)
    override suspend fun renameTeam(tournamentId: String, name: String) = AppResult.Success(own!!)
    override suspend fun leaveTeam(tournamentId: String) = AppResult.Success(own!!)
    override suspend fun addTeamMember(tournamentId: String, emaId: String) = AppResult.Success(own!!)
    override suspend fun removeTeamMember(tournamentId: String, emaId: String) = AppResult.Success(own!!)
    override suspend fun registerWithoutEma(tournamentId: String, request: NoEmaRegistrationRequest): AppResult<RegisterResult> = AppResult.Success(RegisterResult(RegistrationStatus.CONFIRMED, null, "", null))
    override suspend fun setOwnEmaNumber(tournamentId: String, emaId: String) = AppResult.Success(own!!)
    override suspend fun loadAdminList(tournamentId: String): AppResult<AdminRegistrations> = error("admin")
    override suspend fun adminAdd(tournamentId: String, registration: NewRegistration): AppResult<AdminRegistration> = error("admin")
    override suspend fun adminUpdate(tournamentId: String, emaId: String, update: RegistrationUpdate): AppResult<AdminRegistration> = error("admin")
    override suspend fun adminRemove(tournamentId: String, emaId: String, notify: Boolean): AppResult<Unit> = error("admin")
    override suspend fun updateSettings(tournamentId: String, settings: RegistrationSettings): AppResult<RegistrationSettings> = error("admin")
    override suspend fun updateOptions(tournamentId: String, options: RegistrationOptions): AppResult<RegistrationOptionsResult> = error("admin")
    override suspend fun previewImport(tournamentId: String, fileName: String, bytes: ByteArray): AppResult<RegistrationImport> = error("admin")
    override suspend fun applyImport(tournamentId: String, fileName: String, bytes: ByteArray): AppResult<RegistrationImport> = error("admin")
    override suspend fun makeDraw(
        tournamentId: String,
        numTries: Long,
        players: List<com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer>,
        tables: List<com.etologic.mahjongtournamentsuite.domain.model.TournamentTable>,
        assignments: List<DrawAssignment>,
    ): AppResult<Tournament> = error("admin")
}

private val extras = listOf(
    RegistrationExtra("lunch", "Lunch on Saturday and Sunday", type = RegistrationExtraType.YES_NO, options = RegistrationExtra.yesNoOptions(noCents = -1500), defaultOptionIds = listOf("yes")),
    RegistrationExtra("dinner", "Gala dinner", type = RegistrationExtraType.YES_NO, options = RegistrationExtra.yesNoOptions(yesCents = 3500)),
    RegistrationExtra(
        "menu",
        "Menu of the dinner",
        type = RegistrationExtraType.ONE,
        options = listOf(RegistrationExtraOption("meat", "Meat"), RegistrationExtraOption("fish", "Fish")),
        required = true,
        dependsOn = "dinner",
    ),
)

private val paidSettings = settings.copy(feeCents = 6000, extras = extras)

/** A tournament with a fee and extra options that starts far in the future, so every option is still open. */
private val paidTournament = tournament.copy(eventStartDate = "2099-04-24", registration = paidSettings)

private val paidList = publicList.copy(settings = paidSettings)

/** A guest: no session. */
private val guest: AuthRepository = Proxy.newProxyInstance(AuthRepository::class.java.classLoader, arrayOf(AuthRepository::class.java)) { _, method, _ ->
    when (method.name) {
        "currentSession" -> null
        else -> error("Unexpected call ${method.name}")
    }
} as AuthRepository

/** A signed-in account without an EMA number. */
private val withoutEma: AuthRepository = Proxy.newProxyInstance(AuthRepository::class.java.classLoader, arrayOf(AuthRepository::class.java)) { _, method, _ ->
    when (method.name) {
        "currentSession" -> AuthSession("u1", "id", "r")
        "getMe" -> AppResult.Success(UserProfile("u1", "dani@x.es", emaId = null))
        else -> error("Unexpected call ${method.name}")
    }
} as AuthRepository

private val registry: PlayerRepository = Proxy.newProxyInstance(PlayerRepository::class.java.classLoader, arrayOf(PlayerRepository::class.java)) { _, method, _ ->
    when (method.name) {
        "listPlayers" -> AppResult.Success(listOf(Player("10990004", "Dani", "Sol", "ES"), Player("10990005", "Eva", "Mar", "PT")))
        else -> error("Unexpected call ${method.name}")
    }
} as PlayerRepository

/** The Players tab of a tournament that takes registrations: the public list, the registration and the own registration. */
@OptIn(ExperimentalTestApi::class)
class RegistrationsTabUiTest {
    private val original = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun cleanUp() {
        Locale.setDefault(original)
        stopKoin()
    }

    private fun androidx.compose.ui.test.ComposeUiTest.show(repository: FakeRegistrations, shown: Tournament = tournament) = setContent {
        KoinApplication(application = { modules(module { factory { PlayerRegistrationPresenter(repository, guest, registry) } }) }) {
            MtsTheme(useDarkTheme = false) { Column(Modifier.fillMaxSize()) { RegistrationsTab(shown) } }
        }
    }

    @Test
    fun theListShowsThePlacesAndTheWaitingListWithTheTeamsAndNothingPrivate() = runComposeUiTest {
        show(FakeRegistrations())
        waitUntil { onAllNodesWithTextExists("ANA LOPEZ") }
        onNodeWithText("Registrations are open").assertIsDisplayed()
        // The summary says in words what each value means.
        onNodeWithText("Anyone with an EMA number can register.").assertIsDisplayed()
        onNodeWithText("2 of 2 places taken").assertIsDisplayed()
        onNodeWithText("1 on the waiting list").assertIsDisplayed()
        onNodeWithText("Do you want to play?").assertIsDisplayed()
        onNodeWithTag("registration-team-missing").assertDoesNotExist()
        onNodeWithText("With a place (2)").assertIsDisplayed()
        onNodeWithText("Waiting list (1)").assertIsDisplayed()
        onNodeWithText("EMA 10990001 · Dragons").assertIsDisplayed()
        // A person of a tournament with teams who has none yet.
        onNodeWithText("EMA 10990002 · No team yet").assertIsDisplayed()
        onNodeWithText("CARLA GIL").assertIsDisplayed()
        onNodeWithTag("registration-register").assertIsDisplayed()
        onNodeWithText("I have no EMA number").assertIsDisplayed()
    }

    @Test
    fun theSearchFiltersByNameNumberOrTeam() = runComposeUiTest {
        show(FakeRegistrations())
        waitUntil { onAllNodesWithTextExists("ANA LOPEZ") }
        onNodeWithText("Search").performTextInput("dragons")
        onNodeWithText("ANA LOPEZ").assertIsDisplayed()
        onNodeWithText("BEA RUIZ").assertDoesNotExist()
        onNodeWithText("CARLA GIL").assertDoesNotExist()
    }

    @Test
    fun aGuestPicksItsEmaNumberWritesAnEmailAndGetsTheLinkToConfirm() = runComposeUiTest {
        val repository = FakeRegistrations()
        show(repository)
        waitUntil { onAllNodesWithTextExists("ANA LOPEZ") }
        onNodeWithTag("registration-register").scrollToAndClick()
        waitUntil { onAllNodesWithTagExists("registration-ema-search") }
        onNodeWithTag("registration-submit").assertIsNotEnabled()
        onNodeWithTag("registration-ema-search").performTextInput("dani")
        waitUntil { onAllNodesWithTextExists("DANI SOL") }
        onNodeWithText("DANI SOL").scrollToAndClick()
        onNode(hasTestTag("registration-email") and hasSetTextAction()).performTextInput("dani@example.com")
        // Food restrictions need the consent.
        onNode(hasTestTag("registration-food") and hasSetTextAction()).performTextInput("Celiac")
        onNodeWithTag("registration-submit").assertIsNotEnabled()
        onNodeWithTag("registration-consent").scrollToAndClick()
        onNodeWithTag("registration-submit").assertIsEnabled().scrollToAndClick()
        waitUntil { repository.registered.isNotEmpty() }
        assertEquals(RegisterRequest("10990004", "dani@example.com", "Celiac", consent = true), repository.registered.single())
        waitUntil { onAllNodesWithTextExists("We sent a link to da***@example.com.", substring = true) }
    }

    @Test
    fun aRegisteredPersonSeesItsPlaceAndCancelsWithAConfirmation() = runComposeUiTest {
        val repository = FakeRegistrations(own = OwnRegistration("10990002", "BEA RUIZ", "IT", RegistrationStatus.CONFIRMED, 2))
        show(repository)
        waitUntil { onAllNodesWithTextExists("You have place 2") }
        onNodeWithText("BEA RUIZ (you)").assertIsDisplayed()
        // The team is still missing in a tournament with teams.
        onNodeWithTag("registration-team-missing").assertIsDisplayed()
        onNodeWithText("Your team is missing").assertIsDisplayed()
        onNodeWithTag("registration-register").assertDoesNotExist()
        onNodeWithTag("registration-manage").scrollToAndClick()
        waitUntil { onAllNodesWithTagExists("registration-cancel") }
        onNodeWithText("Create the team").assertIsDisplayed()
        onNodeWithTag("registration-cancel").scrollToAndClick()
        waitUntil { onAllNodesWithTextExists("Cancel your registration?") }
        onNodeWithText("Cancel registration").scrollToAndClick()
        waitUntil { repository.cancelled == 1 }
        waitUntil { onAllNodesWithTagExists("registration-register") }
    }

    @Test
    fun theFormStaysBehindTheConfirmationWhileTheCancelRunsAndBothCloseTogether() = runComposeUiTest {
        // Ernesto, 13-dic: after confirming, "My registration" opened again with its animation and blinked.
        val gate = CompletableDeferred<Unit>()
        val repository = FakeRegistrations(own = OwnRegistration("10990002", "BEA RUIZ", "IT", RegistrationStatus.CONFIRMED, 2)).apply { cancelGate = gate }
        show(repository)
        waitUntil { onAllNodesWithTextExists("You have place 2") }
        onNodeWithTag("registration-manage").scrollToAndClick()
        waitUntil { onAllNodesWithTagExists("registration-cancel") }
        onNodeWithTag("registration-cancel").scrollToAndClick()
        waitUntil { onAllNodesWithTextExists("Cancel your registration?") }
        // The form is still there, behind the confirmation.
        onNodeWithTag("registration-save").assertExists()
        onNodeWithTag("registration-cancel-confirm").performClick()
        // While the server answers, the confirmation stays, busy, and the form stays behind it: nothing opens again.
        waitUntil { onAllNodesWithTagExists("registration-cancelling") }
        onNodeWithText("Cancel your registration?").assertIsDisplayed()
        // The button keeps its color with a spinner, and another press does nothing (busy-confirm-buttons).
        onNodeWithTag(BUSY_BUTTON_PROGRESS_TAG, useUnmergedTree = true).assertExists()
        onNodeWithTag("registration-cancel-confirm").performClick()
        onNodeWithTag("registration-save").assertExists()
        gate.complete(Unit)
        waitUntil { repository.cancelled == 1 }
        waitUntil { !onAllNodesWithTextExists("Cancel your registration?") }
        onNodeWithTag("registration-save").assertDoesNotExist()
        onNodeWithTag("registration-cancel").assertDoesNotExist()
        waitUntil { onAllNodesWithTagExists("registration-register") }
        assertEquals(1, repository.cancelled)
    }

    @Test
    fun theOwnRowLeavesTheListAtOnceAfterTheCancelAndTheListIsReadAgain() = runComposeUiTest {
        // Ernesto, 13-dic: the own row stayed in the list until a reload of the page.
        val repository = FakeRegistrations(own = OwnRegistration("10990002", "BEA RUIZ", "IT", RegistrationStatus.CONFIRMED, 2))
        show(repository)
        waitUntil { onAllNodesWithTextExists("BEA RUIZ (you)") }
        val readsBefore = repository.listReads
        // The next read of the list is slow: the row must leave before it answers.
        val listGate = CompletableDeferred<Unit>()
        repository.listGate = listGate
        onNodeWithTag("registration-manage").scrollToAndClick()
        waitUntil { onAllNodesWithTagExists("registration-cancel") }
        onNodeWithTag("registration-cancel").scrollToAndClick()
        onNodeWithTag("registration-cancel-confirm").performClick()
        waitUntil { repository.cancelled == 1 }
        waitUntil { repository.listReads > readsBefore }
        waitUntil { !onAllNodesWithTextExists("BEA RUIZ", substring = true) }
        onNodeWithText("ANA LOPEZ").assertIsDisplayed()
        // The server answers without the row: it stays out.
        repository.list = publicList.copy(registrations = publicList.registrations.filterNot { it.emaId == "10990002" })
        listGate.complete(Unit)
        waitForIdle()
        onNodeWithText("BEA RUIZ", substring = true).assertDoesNotExist()
        onNodeWithTag("registration-register").assertIsDisplayed()
    }

    @Test
    fun aPendingRegistrationAsksToConfirmTheEmailWithoutEdit() = runComposeUiTest {
        show(FakeRegistrations(own = OwnRegistration("10990002", "BEA RUIZ", "IT", RegistrationStatus.PENDING, 0)))
        waitUntil { onAllNodesWithTextExists("Confirm your email") }
        onNodeWithText("Open the link of the email we sent you to confirm your registration.").assertIsDisplayed()
        onNodeWithTag("registration-manage").assertDoesNotExist()
        onNodeWithTag("registration-register").assertDoesNotExist()
    }

    @Test
    fun aPersonOnTheWaitingListReadsWhatHappensWhenAPlaceFreesUp() = runComposeUiTest {
        show(FakeRegistrations(own = OwnRegistration("10990003", "CARLA GIL", "FR", RegistrationStatus.WAITING, 1)))
        waitUntil { onAllNodesWithTextExists("When a place frees up", substring = true) }
        onNodeWithTag("registration-manage").assertIsDisplayed()
    }

    @Test
    fun theRegistrationWithoutAnEmaNumberAsksTheExtraOptionsToo() = runComposeUiTest {
        show(FakeRegistrations(list = paidList), paidTournament)
        waitUntil { onAllNodesWithTagExists("registration-no-ema") }
        onNodeWithTag("registration-no-ema").scrollToAndClick()
        waitUntil { onAllNodesWithTagExists("no-ema-name") }
        waitUntil { onAllNodesWithTextExists("Gala dinner", substring = true) }
    }

    @Test
    fun theWarningOfTheMissingTeamOpensTheRegistrationToSetUpTheTeam() = runComposeUiTest {
        show(FakeRegistrations(own = OwnRegistration("10990002", "BEA RUIZ", "IT", RegistrationStatus.CONFIRMED, 2)))
        waitUntil { onAllNodesWithTagExists("registration-set-up-team") }
        onNodeWithTag("registration-set-up-team").scrollToAndClick()
        waitUntil { onAllNodesWithTextExists("Create the team") }
    }

    @Test
    fun theOwnLineHasThePencilOfMyRegistration() = runComposeUiTest {
        show(FakeRegistrations(own = OwnRegistration("10990001", "ANA LOPEZ", "ES", RegistrationStatus.CONFIRMED, 1, teamId = "dragons")))
        waitUntil { onAllNodesWithTagExists("registration-line-edit") }
        onNodeWithTag("registration-line-edit").scrollToAndClick()
        waitUntil { onAllNodesWithTagExists("registration-cancel") }
    }

    @Test
    fun aPersonOnTheWaitingListSeesItsNumberAndNoWarningWithItsTeam() = runComposeUiTest {
        show(FakeRegistrations(own = OwnRegistration("10990003", "CARLA GIL", "FR", RegistrationStatus.WAITING, 1, teamId = "dragons")))
        waitUntil { onAllNodesWithTextExists("You are number 1 on the waiting list") }
        // A free place goes to the waiting list by itself (docs/registrations.md, "Waiting list").
        onNodeWithText("When a place frees up, it goes to the first of the list at once, and you get an email.").assertIsDisplayed()
        onNodeWithTag("registration-team-missing").assertDoesNotExist()
        onNodeWithTag("registration-manage").assertIsDisplayed()
    }

    @Test
    fun closedRegistrationsHaveNoButtonToRegister() = runComposeUiTest {
        val closed = settings.copy(status = RegistrationPhase.CLOSED)
        show(FakeRegistrations(list = publicList.copy(settings = closed)), tournament.copy(registration = closed))
        waitUntil { onAllNodesWithTextExists("ANA LOPEZ") }
        onNodeWithText("Registrations are closed").assertIsDisplayed()
        onNodeWithTag("registration-own").assertDoesNotExist()
        onNodeWithTag("registration-register").assertDoesNotExist()
        onNodeWithText("I have no EMA number").assertDoesNotExist()
    }

    @Test
    fun aTournamentInRegistrationShowsOnlyPlayersAndInfo() {
        assertEquals(listOf(MainTab.INFO, MainTab.PLAYERS), MainTab.visible(plays = true, inRegistration = true))
        assertTrue(MainTab.TABLES in MainTab.visible(plays = false))
        assertTrue(tournament.inRegistration)
    }

    @Test
    fun theSummaryShowsTheFee() = runComposeUiTest {
        show(FakeRegistrations(list = paidList), paidTournament)
        waitUntil { onAllNodesWithTagExists("registration-fee") }
        onNodeWithText("Fee").assertIsDisplayed()
        onNodeWithTag("registration-fee").assertTextContains("60 €")
    }

    @Test
    fun theRegistrationAsksTheExtraOptionsWithTheirTotalAndARequiredQuestionBlocksIt() = runComposeUiTest {
        val repository = FakeRegistrations(list = paidList)
        show(repository, paidTournament)
        waitUntil { onAllNodesWithTagExists("registration-register") }
        onNodeWithTag("registration-register").scrollToAndClick()
        waitUntil { onAllNodesWithTagExists("extra-lunch") }
        // Lunch starts marked: the total is the fee.
        assertTotal("extras-form-total", "60 €")
        onNodeWithTag("extra-menu").assertDoesNotExist()
        onNodeWithTag("extra-dinner-yes").scrollToAndClick()
        // The menu of the dinner shows with the yes and it is required.
        waitUntil { onAllNodesWithTagExists("extra-menu") }
        assertTotal("extras-form-total", "95 €")
        onNodeWithTag("extra-lunch-no").scrollToAndClick()
        assertTotal("extras-form-total", "80 €")
        onNodeWithTag("registration-ema-search").performTextInput("dani")
        waitUntil { onAllNodesWithTextExists("DANI SOL") }
        onNodeWithText("DANI SOL").scrollToAndClick()
        onNode(hasTestTag("registration-email") and hasSetTextAction()).performTextInput("dani@example.com")
        onNodeWithTag("registration-submit").assertIsNotEnabled()
        onNodeWithTag("extra-menu-fish").scrollToAndClick()
        onNodeWithTag("registration-submit").assertIsEnabled().scrollToAndClick()
        waitUntil { repository.registered.isNotEmpty() }
        assertEquals(
            mapOf(
                "lunch" to RegistrationExtraAnswer(listOf("no")),
                "dinner" to RegistrationExtraAnswer(listOf("yes")),
                "menu" to RegistrationExtraAnswer(listOf("fish")),
            ),
            repository.registered.single().extras,
        )
    }

    @Test
    fun theOwnRegistrationShowsWhatThePersonPaysAndSavesItsNewAnswers() = runComposeUiTest {
        val own = OwnRegistration("10990002", "BEA RUIZ", "IT", RegistrationStatus.CONFIRMED, 2, teamId = "dragons", extras = mapOf("lunch" to RegistrationExtraAnswer(listOf("yes"))))
        val repository = FakeRegistrations(own = own, list = paidList)
        show(repository, paidTournament)
        waitUntil { onAllNodesWithTagExists("registration-own-extras") }
        assertTotal("extras-total", "60 €")
        onNodeWithText("Lunch on Saturday and Sunday").assertIsDisplayed()
        onNodeWithText("You can change your options until", substring = true).assertIsDisplayed()
        onNodeWithTag("registration-manage").scrollToAndClick()
        waitUntil { onAllNodesWithTagExists("extra-dinner") }
        // Nothing changed yet: nothing to save.
        onNodeWithTag("registration-save").assertIsNotEnabled()
        onNodeWithTag("extra-lunch-no").scrollToAndClick()
        onNodeWithTag("registration-save").assertIsEnabled().scrollToAndClick()
        waitUntil { repository.own?.extras?.get("lunch")?.optionIds == listOf("no") }
    }

    @Test
    fun anOptionPastItsDayShowsItsAnswerWithoutAChange() = runComposeUiTest {
        val started = paidTournament.copy(eventStartDate = "2020-01-01")
        val own = OwnRegistration("10990002", "BEA RUIZ", "IT", RegistrationStatus.CONFIRMED, 2, teamId = "dragons", extras = mapOf("lunch" to RegistrationExtraAnswer(listOf("yes"))))
        show(FakeRegistrations(own = own, list = paidList), started)
        waitUntil { onAllNodesWithTagExists("registration-own-extras") }
        onNodeWithText("You can change your options", substring = true).assertDoesNotExist()
        onNodeWithTag("registration-manage").scrollToAndClick()
        waitUntil { onAllNodesWithTagExists("extra-lunch") }
        onNodeWithTag("extra-lunch-no").assertIsNotEnabled()
        waitUntil { onAllNodesWithTextExists("It can no longer be changed.") }
    }

    @Test
    fun afterTheDrawTheInfoCardShowsTheRegistrationAndEditsItWithoutTeamOrCancel() = runComposeUiTest {
        val own = OwnRegistration("10990002", "BEA RUIZ", "IT", RegistrationStatus.CONFIRMED, 2, extras = mapOf("dinner" to RegistrationExtraAnswer(listOf("yes")), "menu" to RegistrationExtraAnswer(listOf("meat"))))
        val repository = FakeRegistrations(own = own, list = paidList)
        val drawn = paidTournament.copy(drawPending = false)
        setContent {
            KoinApplication(application = { modules(module { factory { PlayerRegistrationPresenter(repository, guest, registry) } }) }) {
                MtsTheme(useDarkTheme = false) { Column(Modifier.fillMaxSize()) { OwnRegistrationInfoCard(drawn) } }
            }
        }
        waitUntil { onAllNodesWithTagExists("registration-own-info") }
        onNodeWithText("Your registration").assertIsDisplayed()
        assertTotal("extras-total", "95 €")
        onNodeWithText("Gala dinner").assertIsDisplayed()
        onNodeWithTag("registration-manage").scrollToAndClick()
        waitUntil { onAllNodesWithTagExists("extra-menu") }
        onNodeWithTag("registration-cancel").assertDoesNotExist()
        onNodeWithText("Create the team").assertDoesNotExist()
        onNodeWithTag("extra-menu-fish").scrollToAndClick()
        onNodeWithTag("registration-save").scrollToAndClick()
        waitUntil { repository.own?.extras?.get("menu")?.optionIds == listOf("fish") }
    }

    /** Info of [shown] before the draw, recording what its registration card asks for. */
    private fun androidx.compose.ui.test.ComposeUiTest.showInfo(repository: FakeRegistrations, shown: Tournament = tournament, requests: MutableList<RegistrationRequest>, fontScale: Float = 1f, auth: AuthRepository = guest) = setContent {
        KoinApplication(application = { modules(module { factory { PlayerRegistrationPresenter(repository, auth, registry) } }) }) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                MtsTheme(useDarkTheme = false) {
                    Column(Modifier.fillMaxSize()) {
                        val view = buildPlayerTournamentView(shown, emptyList(), emptyList(), emptyList(), TournamentRankings(emptyList(), emptyList(), emptyList(), emptyList()), myEmaId = null)
                        TournamentInfoTab(view, onOpenRegistration = { requests += it })
                    }
                }
            }
        }
    }

    @Test
    fun infoInvitesAGuestToRegisterAndSaysThatTheNextOneGoesToTheWaitingList() = runComposeUiTest {
        val requests = mutableListOf<RegistrationRequest>()
        showInfo(FakeRegistrations(), requests = requests)
        waitUntil { onAllNodesWithTagExists(INFO_REGISTRATION_CARD_TAG) }
        onNodeWithText("Do you want to play?").assertIsDisplayed()
        onNodeWithText("2 of 2 places taken").assertIsDisplayed()
        onNodeWithText("All places are taken: you will go on the waiting list.").assertIsDisplayed()
        onNodeWithText("Last day to register:", substring = true).assertIsDisplayed()
        onNodeWithTag(INFO_REGISTRATION_ACTION_TAG).assertTextContains("REGISTER", ignoreCase = true).performClick()
        assertEquals(listOf(RegistrationRequest.REGISTER), requests)
    }

    @Test
    fun infoWithFreePlacesDoesNotTalkAboutTheWaitingList() = runComposeUiTest {
        val free = settings.copy(maxPlayers = 40)
        showInfo(FakeRegistrations(), tournament.copy(registration = free), mutableListOf())
        waitUntil { onAllNodesWithTagExists(INFO_REGISTRATION_CARD_TAG) }
        onNodeWithText("2 of 40 places taken").assertIsDisplayed()
        onNodeWithText("All places are taken", substring = true).assertDoesNotExist()
    }

    @Test
    fun infoWithoutALimitOfPlacesCountsThePeopleRegistered() = runComposeUiTest {
        showInfo(FakeRegistrations(), tournament.copy(registration = settings.copy(maxPlayers = null)), mutableListOf())
        waitUntil { onAllNodesWithTagExists(INFO_REGISTRATION_CARD_TAG) }
        onNodeWithText("2 people registered, with no limit of places").assertIsDisplayed()
        onNodeWithText("All places are taken", substring = true).assertDoesNotExist()
    }

    @Test
    fun infoOffersAnAccountWithoutAnEmaNumberToRegisterWithoutIt() = runComposeUiTest {
        val requests = mutableListOf<RegistrationRequest>()
        showInfo(FakeRegistrations(), requests = requests, auth = withoutEma)
        waitUntil { onAllNodes(hasTestTag(INFO_REGISTRATION_ACTION_TAG) and hasText("I have no EMA number", substring = true, ignoreCase = true)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag(INFO_REGISTRATION_ACTION_TAG).performClick()
        assertEquals(listOf(RegistrationRequest.NO_EMA), requests)
    }

    @Test
    fun infoTellsAPersonWithAPlaceItsPlaceAndOpensMyRegistration() = runComposeUiTest {
        val requests = mutableListOf<RegistrationRequest>()
        showInfo(FakeRegistrations(own = OwnRegistration("10990002", "BEA RUIZ", "IT", RegistrationStatus.CONFIRMED, 2)), requests = requests)
        waitUntil { onAllNodesWithTextExists("You have place 2") }
        onNodeWithText("Do you want to play?").assertDoesNotExist()
        onNodeWithTag(INFO_REGISTRATION_ACTION_TAG).assertTextContains("My registration", ignoreCase = true).performClick()
        assertEquals(listOf(RegistrationRequest.MANAGE), requests)
    }

    @Test
    fun infoTellsAPersonOnTheWaitingListItsNumberAndOpensMyRegistration() = runComposeUiTest {
        val requests = mutableListOf<RegistrationRequest>()
        showInfo(FakeRegistrations(own = OwnRegistration("10990003", "CARLA GIL", "FR", RegistrationStatus.WAITING, 1)), requests = requests)
        waitUntil { onAllNodesWithTextExists("You are number 1 on the waiting list") }
        onNodeWithText("When a place frees up, it goes to the first of the list at once, and you get an email.").assertIsDisplayed()
        onNodeWithTag(INFO_REGISTRATION_ACTION_TAG).performClick()
        assertEquals(listOf(RegistrationRequest.MANAGE), requests)
    }

    @Test
    fun infoAsksAPendingRegistrationToConfirmTheEmailAndShowsTheList() = runComposeUiTest {
        val requests = mutableListOf<RegistrationRequest>()
        showInfo(FakeRegistrations(own = OwnRegistration("10990002", "BEA RUIZ", "IT", RegistrationStatus.PENDING, 0)), requests = requests)
        waitUntil { onAllNodesWithTextExists("Confirm your email") }
        onNodeWithText("Open the link of the email we sent you to confirm your registration.").assertIsDisplayed()
        onNodeWithTag(INFO_REGISTRATION_ACTION_TAG).assertTextContains("See registrations", ignoreCase = true).performClick()
        assertEquals(listOf(RegistrationRequest.LIST), requests)
    }

    @Test
    fun infoSaysWhenTheRegistrationsAreClosedAndShowsTheList() = runComposeUiTest {
        val requests = mutableListOf<RegistrationRequest>()
        val closed = settings.copy(status = RegistrationPhase.CLOSED)
        showInfo(FakeRegistrations(), tournament.copy(registration = closed), requests)
        waitUntil { onAllNodesWithTextExists("Registrations are closed") }
        onNodeWithText("Nobody can register now.", substring = true).assertIsDisplayed()
        onNodeWithText("Do you want to play?").assertDoesNotExist()
        onNodeWithTag(INFO_REGISTRATION_ACTION_TAG).assertTextContains("See registrations", ignoreCase = true).performClick()
        assertEquals(listOf(RegistrationRequest.LIST), requests)
    }

    @Test
    fun infoAfterTheDrawHasNoRegistrationCard() = runComposeUiTest {
        showInfo(FakeRegistrations(), tournament.copy(drawPending = false), mutableListOf())
        waitForIdle()
        onNodeWithTag(INFO_REGISTRATION_CARD_TAG).assertDoesNotExist()
    }

    @Test
    fun theRegistrationCardKeepsItsWholeTextAndButtonWithTheBiggestLetters() = runComposeUiTest {
        showInfo(FakeRegistrations(own = OwnRegistration("10990003", "CARLA GIL", "FR", RegistrationStatus.WAITING, 12)), requests = mutableListOf(), fontScale = 2f)
        waitUntil { onAllNodesWithTextExists("You are number 12 on the waiting list") }
        // The title is complete, in two or more lines, never cut or made smaller.
        onNodeWithText("You are number 12 on the waiting list").assertIsDisplayed()
        onNodeWithTag(INFO_REGISTRATION_ACTION_TAG).assertIsDisplayed()
    }

    @Test
    fun theButtonForEachCaseOfTheRegistration() {
        val waiting = OwnRegistration("1", "A", "ES", RegistrationStatus.WAITING, 1)
        val pending = waiting.copy(status = RegistrationStatus.PENDING)
        assertEquals(RegistrationRequest.MANAGE, registrationCall(waiting, open = false, AccountEma.WITH_EMA))
        assertEquals(RegistrationRequest.LIST, registrationCall(pending, open = true, AccountEma.WITH_EMA))
        assertEquals(RegistrationRequest.LIST, registrationCall(null, open = false, AccountEma.GUEST))
        assertEquals(RegistrationRequest.REGISTER, registrationCall(null, open = true, AccountEma.GUEST))
        assertEquals(RegistrationRequest.REGISTER, registrationCall(null, open = true, AccountEma.WITH_EMA))
        // An account without an EMA number registers only without it (Ernesto, 2-dic).
        assertEquals(RegistrationRequest.NO_EMA, registrationCall(null, open = true, AccountEma.WITHOUT_EMA))
    }

    @Test
    fun theTabOpensTheDialogToRegisterThatInfoAskedForOnce() = runComposeUiTest {
        var handled = 0
        setContent {
            KoinApplication(application = { modules(module { factory { PlayerRegistrationPresenter(FakeRegistrations(), guest, registry) } }) }) {
                MtsTheme(useDarkTheme = false) {
                    Column(Modifier.fillMaxSize()) { RegistrationsTab(tournament, request = RegistrationRequest.REGISTER, onRequestHandled = { handled++ }) }
                }
            }
        }
        waitUntil { onAllNodesWithTagExists("registration-ema-search") }
        assertEquals(1, handled)
    }

    @Test
    fun theTabOpensMyRegistrationThatInfoAskedForWhenItArrives() = runComposeUiTest {
        var handled = 0
        val repository = FakeRegistrations(own = OwnRegistration("10990001", "ANA LOPEZ", "ES", RegistrationStatus.CONFIRMED, 1, teamId = "dragons"))
        setContent {
            KoinApplication(application = { modules(module { factory { PlayerRegistrationPresenter(repository, guest, registry) } }) }) {
                MtsTheme(useDarkTheme = false) {
                    Column(Modifier.fillMaxSize()) { RegistrationsTab(tournament, request = RegistrationRequest.MANAGE, onRequestHandled = { handled++ }) }
                }
            }
        }
        waitUntil { onAllNodesWithTagExists("registration-cancel") }
        assertEquals(1, handled)
    }

    @Test
    fun theTabOpensTheDialogWithoutEmaThatInfoAskedFor() = runComposeUiTest {
        setContent {
            KoinApplication(application = { modules(module { factory { PlayerRegistrationPresenter(FakeRegistrations(), guest, registry) } }) }) {
                MtsTheme(useDarkTheme = false) { Column(Modifier.fillMaxSize()) { RegistrationsTab(tournament, request = RegistrationRequest.NO_EMA) } }
            }
        }
        waitUntil { onAllNodesWithTagExists("no-ema-name") }
    }

    @Test
    fun withoutFeeOrOptionsTheInfoCardIsNotThere() = runComposeUiTest {
        val repository = FakeRegistrations(own = OwnRegistration("10990002", "BEA RUIZ", "IT", RegistrationStatus.CONFIRMED, 2))
        setContent {
            KoinApplication(application = { modules(module { factory { PlayerRegistrationPresenter(repository, guest, registry) } }) }) {
                MtsTheme(useDarkTheme = false) { Column(Modifier.fillMaxSize()) { OwnRegistrationInfoCard(tournament.copy(drawPending = false)) } }
            }
        }
        waitForIdle()
        onNodeWithTag("registration-own-info").assertDoesNotExist()
    }

    @Test
    fun pullingTheListDownReadsItAgain() = runDesktopComposeUiTest(412, 915) {
        val repository = FakeRegistrations()
        setContent {
            KoinApplication(application = { modules(module { factory { PlayerRegistrationPresenter(repository, guest, registry) } }) }) {
                MtsTheme(useDarkTheme = false) {
                    CompositionLocalProvider(LocalPullToRefreshEnabled provides true) {
                        TrackedScreen("registrations") { AppScaffold(title = "Madrid Open") { Column(Modifier.fillMaxSize()) { RegistrationsTab(tournament) } } }
                    }
                }
            }
        }
        waitUntil { onAllNodesWithTextExists("ANA LOPEZ") }
        waitForIdle()
        val before = repository.listReads
        onRoot().performTouchInput {
            down(center.copy(y = 260f))
            repeat(20) { moveBy(Offset(0f, 12f), delayMillis = 16) }
            up()
        }
        waitUntil(timeoutMillis = 10_000) { repository.listReads > before }
    }
}

@OptIn(ExperimentalTestApi::class)
private fun androidx.compose.ui.test.ComposeUiTest.onAllNodesWithTextExists(text: String, substring: Boolean = false) = onAllNodes(androidx.compose.ui.test.hasText(text, substring = substring)).fetchSemanticsNodes().isNotEmpty()

@OptIn(ExperimentalTestApi::class)
private fun androidx.compose.ui.test.ComposeUiTest.onAllNodesWithTagExists(tag: String) = onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

/** The total line of [tag] shows [amount]. */
@OptIn(ExperimentalTestApi::class)
private fun androidx.compose.ui.test.ComposeUiTest.assertTotal(tag: String, amount: String) {
    onNode(androidx.compose.ui.test.hasText(amount) and androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag(tag))).assertExists()
}
