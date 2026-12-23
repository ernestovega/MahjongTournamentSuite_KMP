package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.AuthSession
import com.etologic.mahjongtournamentsuite.domain.model.DrawAssignment
import com.etologic.mahjongtournamentsuite.domain.model.FoodRegistration
import com.etologic.mahjongtournamentsuite.domain.model.FoodRestrictionsPlaces
import com.etologic.mahjongtournamentsuite.domain.model.NewRegistration
import com.etologic.mahjongtournamentsuite.domain.model.NoEmaRegistrationRequest
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.PublicRegistration
import com.etologic.mahjongtournamentsuite.domain.model.RegisterRequest
import com.etologic.mahjongtournamentsuite.domain.model.RegisterResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationAccount
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationErrorCode
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationImport
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationOptions
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationOptionsResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationPhase
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationTeam
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationUpdate
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.domain.model.TournamentVenue
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository
import com.etologic.mahjongtournamentsuite.presentation.components.DIALOG_CLOSE_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.FOOD_SCOPE_ONLY_HERE_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.FOOD_SCOPE_PROFILE_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.FOOD_SCOPE_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.FOOD_SCOPE_TOURNAMENT_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.SELECT_SEARCH_TAG
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlinx.coroutines.runBlocking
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

private val openSettings = RegistrationSettings(status = RegistrationPhase.OPEN, maxPlayers = null, closesOn = "2027-01-31", slug = "mo-2027", confirmed = 2, waiting = 0)

private val teamsTournament = Tournament(id = "t", name = "Madrid Open", isTeams = true, numPlayers = 0, numRounds = 7, drawPending = true, registration = openSettings)

private val teamsList = TournamentRegistrations(
    settings = openSettings,
    isTeams = true,
    registrations = listOf(
        PublicRegistration("10990001", "ANA LOPEZ", "ES", RegistrationStatus.CONFIRMED, 1, teamId = "dragons"),
        PublicRegistration("10990002", "BEA RUIZ", "IT", RegistrationStatus.CONFIRMED, 2, teamId = "dragons"),
    ),
    teams = listOf(RegistrationTeam("dragons", "Dragons", listOf("10990001", "10990002"))),
)

private val member = OwnRegistration("10990001", "ANA LOPEZ", "ES", RegistrationStatus.CONFIRMED, 1, teamId = "dragons", email = "ana@x.es", foodRestrictions = "Celiac", sharedEmail = true)

/** The registrations of the server, with every call written down. [failing] answers the changes with a lost connection. */
private class RecordingRegistrations(
    var own: OwnRegistration? = null,
    var list: AppResult<TournamentRegistrations> = AppResult.Success(teamsList),
    private val failing: Boolean = false,
    private val registerAnswer: RegisterResult = RegisterResult(RegistrationStatus.WAITING, 3, "da***@example.com", "token"),
    private val accountAnswer: RegistrationAccount = RegistrationAccount(hasAccount = false),
    private val refusal: RegistrationErrorCode? = null,
) : RegistrationRepository {
    val calls = mutableListOf<String>()

    private fun change(call: String): AppResult<OwnRegistration> {
        calls += call
        return if (failing) AppResult.Failure(AppError.Network) else AppResult.Success(own!!)
    }

    override suspend fun loadPublicList(tournamentId: String) = list
    override suspend fun resolveLink(slug: String): AppResult<String> {
        calls += "resolve:$slug"
        return AppResult.Success("from-$slug")
    }
    override suspend fun loadAccount(tournamentId: String, emaId: String): AppResult<RegistrationAccount> {
        calls += "account:$emaId"
        return AppResult.Success(accountAnswer)
    }
    override suspend fun register(tournamentId: String, request: RegisterRequest): AppResult<RegisterResult> {
        calls += "register:${request.emaId}:${request.foodRestrictions}" + if (request.saveFoodToProfile) "" else ":only-here"
        return when {
            refusal != null -> AppResult.Failure(AppError.Registration(refusal, emptyList()))
            failing -> AppResult.Failure(AppError.Network)
            else -> AppResult.Success(registerAnswer)
        }
    }
    override suspend fun confirm(tournamentId: String, token: String): AppResult<OwnRegistration> {
        calls += "confirm:$token"
        return if (token == "bad") AppResult.Failure(AppError.Network) else AppResult.Success(member)
    }
    override suspend fun loadOwn(tournamentId: String): AppResult<OwnRegistration?> = AppResult.Success(own)
    override suspend fun updateOwn(tournamentId: String, foodRestrictions: String, consent: Boolean, extras: Map<String, RegistrationExtraAnswer>?, saveFoodToProfile: Boolean) = change(if (extras == null) "food:$foodRestrictions:$consent" + (if (saveFoodToProfile) "" else ":only-here") else "extras:${extras.entries.joinToString { "${it.key}=${it.value.optionIds.joinToString("+")}${it.value.text}" }}")
    override suspend fun cancelOwn(tournamentId: String): AppResult<Unit> {
        calls += "cancel"
        return if (failing) AppResult.Failure(AppError.Network) else AppResult.Success(Unit)
    }
    override suspend fun setTeam(tournamentId: String, name: String) = change("team:$name")
    override suspend fun leaveTeam(tournamentId: String) = change("leave")
    override suspend fun registerWithoutEma(tournamentId: String, request: NoEmaRegistrationRequest): AppResult<RegisterResult> {
        calls += "no-ema:${request.name}:${request.country}:${request.email}"
        return if (failing) AppResult.Failure(AppError.Network) else AppResult.Success(registerAnswer)
    }
    override suspend fun setOwnEmaNumber(tournamentId: String, emaId: String): AppResult<OwnRegistration> {
        own = own?.copy(emaId = emaId, emaPending = false)
        return change("ema:$emaId")
    }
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
        players: List<TournamentPlayer>,
        tables: List<TournamentTable>,
        assignments: List<DrawAssignment>,
    ): AppResult<Tournament> = error("admin")
}

/**
 * An account: with [emaId] it is the account of an EMA player. Without [signedIn] there is no session. [food] is the
 * food restrictions of its profile.
 */
private fun account(
    signedIn: Boolean,
    emaId: String? = null,
    food: String = "",
    others: List<FoodRegistration> = emptyList(),
    copies: MutableList<String> = mutableListOf(),
): AuthRepository = Proxy.newProxyInstance(AuthRepository::class.java.classLoader, arrayOf(AuthRepository::class.java)) { _, method, args ->
    when (method.name) {
        "currentSession" -> if (signedIn) AuthSession("u1", "id", "r") else null
        "getMe" -> AppResult.Success(UserProfile("u1", "dani@x.es", emaId = emaId, foodRestrictions = food))
        "foodRestrictionsPlaces" -> AppResult.Success(FoodRestrictionsPlaces(food, others))
        "setFoodRestrictions" -> {
            copies += "${args[0]}:${args[2]}:${args[3]}"
            AppResult.Success(UserProfile("u1", "dani@x.es"))
        }
        else -> error("Unexpected call ${method.name}")
    }
} as AuthRepository

private val emaRegistry: PlayerRepository = Proxy.newProxyInstance(PlayerRepository::class.java.classLoader, arrayOf(PlayerRepository::class.java)) { _, method, _ ->
    when (method.name) {
        "listPlayers" -> AppResult.Success(listOf(Player("10990004", "Dani", "Sol", "ES")))
        else -> error("Unexpected call ${method.name}")
    }
} as PlayerRepository

/** What a registered person changes in the own registration, the message without an EMA number, and the links of registrations. */
@OptIn(ExperimentalTestApi::class)
class RegistrationActionsUiTest {
    private val original = Locale.getDefault()

    @BeforeTest
    fun english() {
        Locale.setDefault(Locale.ENGLISH)
        stopKoin()
    }

    @AfterTest
    fun cleanUp() {
        Locale.setDefault(original)
        stopKoin()
    }

    private fun ComposeUiTest.show(repository: RecordingRegistrations, auth: AuthRepository = account(signedIn = false), shown: Tournament = teamsTournament) = setContent {
        KoinApplication(application = { modules(module { factory { PlayerRegistrationPresenter(repository, auth, emaRegistry) } }) }) {
            MtsTheme(useDarkTheme = false) { Column(Modifier.fillMaxSize()) { RegistrationsTab(shown) } }
        }
    }

    private fun ComposeUiTest.waitFor(text: String) = waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.readTheFederationNotice(vararg texts: String) {
        onNodeWithText("Ask your federation for your EMA number").assertExists()
        assertTrue(onAllNodes(hasText(texts.first(), substring = true)).fetchSemanticsNodes().isEmpty())
        onNodeWithTag("no-ema-federation-more").performScrollTo().performClick()
        texts.forEach { waitFor(it) }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText(texts.first(), substring = true)).fetchSemanticsNodes().isEmpty() }
    }

    private fun ComposeUiTest.waitForTag(tag: String) = waitUntil(timeoutMillis = 5_000) { onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.click(text: String, scroll: Boolean = false) {
        // A button low in a dialog that scrolls: a click out of the dialog would close it.
        val node = onNode(hasClickAction() and hasText(text) and !hasSetTextAction())
        if (scroll) node.performScrollTo()
        node.scrollToAndClick()
        waitForIdle()
    }

    /** A button of the dialog that asks where a change of the food restrictions goes, never the one of the form under it. */
    private fun ComposeUiTest.dialogButton(text: String) = onNode(hasText(text) and hasClickAction() and hasAnyAncestor(hasTestTag(FOOD_SCOPE_TAG)))

    private fun ComposeUiTest.field(label: String) = onNode(hasSetTextAction() and hasText(label, substring = true))

    @Test
    fun aMemberSavesTheFoodPicksAnotherTeamFromTheSuggestionsAndLeaves() = runComposeUiTest {
        // Teams have no captain (Ernesto, 2026-12-23): each person writes its team, helped by the teams of the tournament.
        val teams = teamsList.teams + listOf(
            RegistrationTeam("tigers", "Tigers", listOf("10990003")),
            RegistrationTeam("full", "Full House", listOf("10990004", "10990005", "10990006", "10990007")),
        )
        val repository = RecordingRegistrations(own = member, list = AppResult.Success(teamsList.copy(teams = teams)))
        show(repository)
        waitForTag("registration-manage")
        onNodeWithTag("registration-manage").scrollToAndClick()
        waitForTag("registration-shared-email")
        waitFor("BEA RUIZ")
        onNode(hasTestTag("registration-food") and hasSetTextAction()).performTextReplacement("Vegan")
        click("Save")
        // A typo still finds the team, with how many people it has.
        onNodeWithTag("registration-team-name").performScrollTo().performTextReplacement("tigrs")
        waitForTag("registration-team-suggestion")
        onNode(hasTestTag("registration-team-suggestion") and hasText("1/4")).performScrollTo().performClick()
        click("Join Tigers", scroll = true)
        // A full team says so, and cannot be chosen.
        onNodeWithTag("registration-team-name").performScrollTo().performTextReplacement("full house")
        waitForTag("registration-team-full")
        onNodeWithTag("registration-team-set").assertDoesNotExist()
        onNodeWithTag("registration-team-name").performTextReplacement("Full")
        onNode(hasTestTag("registration-team-suggestion") and hasText("Complete")).assertIsNotEnabled()
        click("Leave the team", scroll = true)
        waitUntil(timeoutMillis = 5_000) { repository.calls.size == 3 }
        assertEquals(listOf("food:Vegan:true", "team:Tigers", "leave"), repository.calls)
        onNode(hasText("Back") or hasContentDescription("Back")).performClick()
    }

    @Test
    fun aSignedInPersonWhoChangesItsFoodChoosesOnlyThisTournamentAndTheOtherRegistrations() = runComposeUiTest {
        val repository = RecordingRegistrations(own = member)
        val copies = mutableListOf<String>()
        val others = listOf(FoodRegistration("t", "Madrid Open", "Celiac"), FoodRegistration("t2", "Paris Cup", "Celiac"), FoodRegistration("t3", "Rome Cup", "Vegan"))
        show(repository, auth = account(signedIn = true, emaId = "10990001", food = "Celiac", others = others, copies = copies))
        waitForTag("registration-manage")
        onNodeWithTag("registration-manage").scrollToAndClick()
        waitFor("ANA LOPEZ")
        onNode(hasTestTag("registration-food") and hasSetTextAction()).performTextReplacement("Vegan")
        click("Save")
        waitForTag(FOOD_SCOPE_TAG)
        // This tournament is not among the others, and Rome says Vegan already.
        onNodeWithTag("$FOOD_SCOPE_TOURNAMENT_TAG-t").assertDoesNotExist()
        onNodeWithTag("$FOOD_SCOPE_TOURNAMENT_TAG-t3").assertDoesNotExist()
        // Save waits for the choice.
        dialogButton("Save").assertIsNotEnabled()
        onNodeWithTag(FOOD_SCOPE_ONLY_HERE_TAG).performClick()
        onNodeWithTag("$FOOD_SCOPE_TOURNAMENT_TAG-t2").performScrollTo().performClick()
        dialogButton("Save").performScrollTo().performClick()
        waitUntil(timeoutMillis = 5_000) { copies.isNotEmpty() }
        assertEquals(listOf("food:Vegan:true:only-here"), repository.calls)
        assertEquals(listOf("Vegan:false:[t2]"), copies)
    }

    @Test
    fun aSignedInPlayerWhoGoesBackFromTheQuestionSavesNothing() = runComposeUiTest {
        val repository = RecordingRegistrations(own = member)
        show(repository, auth = account(signedIn = true, emaId = "10990001", food = "Celiac"))
        waitForTag("registration-manage")
        onNodeWithTag("registration-manage").scrollToAndClick()
        waitFor("ANA LOPEZ")
        onNode(hasTestTag("registration-food") and hasSetTextAction()).performTextReplacement("Vegan")
        click("Save")
        waitForTag(FOOD_SCOPE_TAG)
        onNodeWithTag(FOOD_SCOPE_PROFILE_TAG).performClick()
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        waitForIdle()
        onNodeWithTag(FOOD_SCOPE_TAG).assertDoesNotExist()
        assertEquals(emptyList(), repository.calls)
        // The form is there again: the person saves, and now it keeps them in its profile too. A button ignores a second
        // press within 500 ms of the real time.
        Thread.sleep(600)
        click("Save")
        waitForTag(FOOD_SCOPE_TAG)
        onNodeWithTag(FOOD_SCOPE_PROFILE_TAG).performClick()
        dialogButton("Save").performScrollTo().performClick()
        waitUntil(timeoutMillis = 5_000) { repository.calls.isNotEmpty() }
        assertEquals(listOf("food:Vegan:true"), repository.calls)
    }

    @Test
    fun aRegistrationToConfirmAsksToOpenTheEmail() = runComposeUiTest {
        show(
            RecordingRegistrations(own = OwnRegistration("10990002", "BEA RUIZ", "IT", RegistrationStatus.PENDING, 2)),
            shown = teamsTournament.copy(registration = openSettings.copy(waiting = 2, closesOn = null)),
        )
        waitFor("Confirm your email")
        waitFor("Open the link of the email")
    }

    @Test
    fun aPersonWithoutATeamCreatesOneAndALostConnectionSaysSo() = runComposeUiTest {
        val repository = RecordingRegistrations(own = OwnRegistration("10990003", "CARLA GIL", "FR", RegistrationStatus.CONFIRMED, 3), failing = true)
        show(repository)
        waitForTag("registration-manage")
        onNodeWithTag("registration-manage").scrollToAndClick()
        field("Team name").performScrollTo().performTextInput("Tigers")
        click("Create the team", scroll = true)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        assertEquals(listOf("team:Tigers"), repository.calls)
    }

    /** Opens the dialog of a registration without an EMA number, writes the name and picks the country found by [search]. */
    private fun ComposeUiTest.startWithoutEma(name: String, search: String, country: String) {
        // An account without an EMA number registers without it from the main button; a guest finds
        // "I have no EMA number" inside the form (Ernesto, 22-dic-2026).
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasTestTag("registration-no-ema-action") or hasTestTag("registration-register")).fetchSemanticsNodes().isNotEmpty() }
        if (onAllNodesWithTag("registration-no-ema-action").fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag("registration-no-ema-action").performClick()
        } else {
            onNodeWithTag("registration-register").performClick()
            waitForTag("registration-no-ema")
            onNodeWithTag("registration-no-ema").performScrollTo().performClick()
        }
        waitForTag("no-ema-name")
        waitForTag("no-ema-federation")
        onNodeWithTag("no-ema-name").performTextInput(name)
        onNodeWithTag("no-ema-country").performScrollTo().performClick()
        waitForTag(SELECT_SEARCH_TAG)
        onNodeWithTag(SELECT_SEARCH_TAG).performTextInput(search)
        waitForIdle()
        onNode(hasText(country) and hasClickAction() and !hasSetTextAction()).performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.type(tag: String, text: String) = onNodeWithTag(tag).performScrollTo().performTextInput(text)

    @Test
    fun aPersonWithoutAnEmaNumberReadsThatItAsksItsFederationAndGivesNoPrivateDetails() = runComposeUiTest {
        val repository = RecordingRegistrations()
        show(repository, shown = teamsTournament.copy(hostCountry = "ES"))
        startWithoutEma("Zoe Fern", "spain", "Spain")
        // The form shows the title of the notice; its text opens from READ MORE (Ernesto, 23-dic-2026).
        readTheFederationNotice("Write to your federation yourself, privately", "the organization will decide whether you keep your place")
        listOf("no-ema-national-id", "no-ema-address", "no-ema-postal-code", "no-ema-phone", "no-ema-photo").forEach {
            assertEquals(0, onAllNodes(hasTestTag(it)).fetchSemanticsNodes().size, it)
        }
        type("no-ema-email", " zoe@x.es ")
        onNodeWithTag("no-ema-submit").scrollToAndClick()
        waitFor("You are number 3 on the waiting list")
        waitFor("Your EMA number is pending")
        assertEquals(listOf("no-ema:Zoe Fern:ESP:zoe@x.es"), repository.calls)
    }

    @Test
    fun aPersonFromAnotherCountryReadsTheSameAndGetsTheLinkByEmail() = runComposeUiTest {
        val repository = RecordingRegistrations(registerAnswer = RegisterResult(RegistrationStatus.PENDING, null, "zo***@x.fr", "token"))
        show(repository, shown = teamsTournament.copy(hostCountry = "ES"))
        startWithoutEma("Zoe Fern", "france", "France")
        readTheFederationNotice("Write to your federation yourself, privately")
        type("no-ema-email", "zoe@x.fr")
        onNodeWithTag("no-ema-submit").scrollToAndClick()
        waitFor("zo***@x.fr")
        assertEquals(listOf("no-ema:Zoe Fern:FRA:zoe@x.fr"), repository.calls)
    }

    @Test
    fun anAccountWithoutAnEmaNumberOnlyHasIHaveNoEmaNumberAndTheContact() = runComposeUiTest {
        show(
            RecordingRegistrations(list = AppResult.Success(teamsList.copy(registrations = emptyList(), teams = emptyList()))),
            auth = account(signedIn = true),
            shown = teamsTournament.copy(venue = TournamentVenue(contactEmail = "org@x.es")),
        )
        waitFor("Your account has no EMA number.")
        waitFor("ask the organization to add it to your account")
        onNodeWithTag("registration-register").assertDoesNotExist()
        // "I have no EMA number" is the pink button of the page; the contact goes under the state.
        onNodeWithTag("registration-no-ema-action").assertExists()
        onNodeWithTag("registration-contact-organization").assertExists()
    }

    @Test
    fun aSignedInPersonWithoutAnEmaNumberUsesTheEmailOfTheAccount() = runComposeUiTest {
        val open = openSettings.copy(closesOn = null)
        val repository = RecordingRegistrations(
            list = AppResult.Success(teamsList.copy(settings = open)),
            registerAnswer = RegisterResult(RegistrationStatus.CONFIRMED, 4, "da***@x.es", null),
        )
        show(repository, auth = account(signedIn = true), shown = teamsTournament.copy(hostCountry = "ES", registration = open))
        startWithoutEma("Dani Sol", "france", "France")
        readTheFederationNotice("when the registrations close, the organization will decide")
        onNodeWithTag("no-ema-email").assertTextContains("dani@x.es", substring = true)
        assertInfoTip("The email of your account", substring = true)
        onNodeWithTag("no-ema-submit").scrollToAndClick()
        waitFor("with place 4")
        assertEquals(listOf("no-ema:Dani Sol:FRA:dani@x.es"), repository.calls)
    }

    @Test
    fun theRegistrationWithoutEmaIsAScreenWithSectionsAndLeavesAtOnceWhenNothingWasWritten() = runComposeUiTest {
        val open = openSettings.copy(closesOn = null)
        show(RecordingRegistrations(list = AppResult.Success(teamsList.copy(settings = open))), shown = teamsTournament.copy(hostCountry = "ES", registration = open))
        // A guest finds "I have no EMA number" inside the registration form.
        waitForTag("registration-register")
        onNodeWithTag("registration-register").performClick()
        waitForTag("registration-no-ema")
        onNodeWithTag("registration-no-ema").performScrollTo().performClick()
        waitForTag("no-ema-name")
        // Its fields in sections, like the forms of a new tournament (Ernesto, 23-dic-2026: the dialog was too tight).
        onNodeWithTag("formSection_$REGISTRATION_SECTION_PERSON").assertExists()
        onNodeWithTag("formSection_$REGISTRATION_SECTION_FOOD").assertExists()
        // Register waits, greyed out, until the form is complete.
        onNodeWithTag("no-ema-submit").assertIsNotEnabled()
        // Nothing written: the back leaves with no question.
        onNode(hasText("Back") or hasContentDescription("Back")).performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag("no-ema-name").fetchSemanticsNodes().isEmpty() }
        assertTrue(onAllNodes(hasText("You have unsaved changes", substring = true)).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun aSignedInPersonWithoutAnEmaNumberStartsWithTheFoodOfItsProfile() = runComposeUiTest {
        val open = openSettings.copy(closesOn = null)
        show(
            RecordingRegistrations(list = AppResult.Success(teamsList.copy(settings = open))),
            auth = account(signedIn = true, food = "Lactose free"),
            shown = teamsTournament.copy(hostCountry = "ES", registration = open),
        )
        startWithoutEma("Dani Sol", "france", "France")
        waitFor("Lactose free")
        onNode(hasTestTag("registration-food") and hasSetTextAction()).assertTextContains("Lactose free")
        // The consent came with the profile, and the field says that the profile keeps a change.
        onNodeWithTag("registration-consent").assertIsOn()
        assertInfoTip("if you change it, you choose where it is saved", substring = true)
    }

    @Test
    fun aRegistrationWithoutEmaThatIsNotSentShowsTheErrorAndCanBeCancelled() = runComposeUiTest {
        val repository = RecordingRegistrations(failing = true)
        show(repository)
        startWithoutEma("Zoe Fern", "france", "France")
        type("no-ema-email", "zoe@x.es")
        onNodeWithTag("no-ema-submit").scrollToAndClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        // The form is a screen: its back asks first whether to keep what was written.
        onNode(hasText("Back") or hasContentDescription("Back")).performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("You have unsaved changes", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Discard", ignoreCase = true).performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag("no-ema-name").fetchSemanticsNodes().isEmpty() }
        assertEquals(1, repository.calls.size)
    }

    @Test
    fun aPersonWithoutAnEmaNumberWritesTheNumberThatItGot() = runComposeUiTest {
        val pending = OwnRegistration("noema-abcdef0123456789", "ZOE FERN", "FRA", RegistrationStatus.CONFIRMED, 3, emaPending = true)
        val repository = RecordingRegistrations(own = pending)
        show(repository)
        waitForTag("registration-ema-pending")
        waitFor("Ask your federation for your EMA registration privately")
        onNodeWithTag("registration-ema-number").scrollToAndClick()
        waitForTag("registration-ema-number-field")
        // The same EMA search as the registration: the number is picked from the EMA players, not typed.
        onNodeWithTag("registration-ema-number-save").assertIsNotEnabled()
        onNodeWithTag("registration-ema-number-field").performTextInput("sol dani")
        waitForTag("ema-suggestion-10990004")
        onNodeWithTag("ema-suggestion-10990004").scrollToAndClick()
        waitForTag("ema-picked")
        onNodeWithTag("registration-ema-number-save").scrollToAndClick()
        waitFor("Your EMA number is saved")
        assertEquals(listOf("ema:10990004"), repository.calls)
    }

    @Test
    fun aPendingRegistrationNotConfirmedYetHasNothingToWrite() = runComposeUiTest {
        val single = teamsTournament.copy(isTeams = false)
        val pending = OwnRegistration("noema-abcdef0123456789", "ZOE FERN", "ESP", RegistrationStatus.PENDING, 3, emaPending = true)
        show(RecordingRegistrations(own = pending), shown = single)
        waitForTag("registration-ema-pending")
        assertEquals(0, onAllNodes(hasTestTag("registration-ema-number")).fetchSemanticsNodes().size)
    }

    @Test
    fun aNumberThatIsNotSavedShowsTheError() = runComposeUiTest {
        val pending = OwnRegistration("noema-abcdef0123456789", "ZOE FERN", "FRA", RegistrationStatus.CONFIRMED, 3, emaPending = true)
        val repository = RecordingRegistrations(own = pending, failing = true)
        show(repository)
        waitForTag("registration-ema-number")
        onNodeWithTag("registration-ema-number").scrollToAndClick()
        waitForTag("registration-ema-number-field")
        onNodeWithTag("registration-ema-number-field").performTextInput("10990004")
        waitForTag("ema-suggestion-10990004")
        onNodeWithTag("ema-suggestion-10990004").scrollToAndClick()
        onNodeWithTag("registration-ema-number-save").scrollToAndClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        // Another person can be picked instead, and Cancel closes the dialog.
        onNodeWithTag("registration-ema-number-change").scrollToAndClick()
        waitForTag("registration-ema-number-field")
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        assertEquals(listOf("ema:10990004"), repository.calls)
    }

    @Test
    fun aSignedInPlayerSeesItsDataWithItsSavedFoodAndOnlyConfirms() = runComposeUiTest {
        val repository = RecordingRegistrations(
            list = AppResult.Success(teamsList.copy(registrations = emptyList(), teams = emptyList())),
            accountAnswer = RegistrationAccount(hasAccount = true, foodRestrictions = "Celiac"),
        )
        show(repository, auth = account(signedIn = true, emaId = "10990004"))
        waitFor("Nobody has registered yet.")
        waitForIdle()
        onNodeWithTag("registration-register").scrollToAndClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag("registration-own-data").fetchSemanticsNodes().isNotEmpty() }
        // The account has an EMA number: "I have no EMA number" does not apply.
        onNodeWithTag("registration-no-ema").assertDoesNotExist()
        // Its data: the name, the EMA number and the email of the account, and the saved food with its consent.
        onNodeWithTag("registration-own-data").assertExists()
        waitFor("DANI SOL")
        waitFor("EMA 10990004")
        waitFor("dani@x.es")
        onNode(hasTestTag("registration-food") and hasSetTextAction()).assertTextContains("Celiac")
        onNodeWithTag("registration-email").assertDoesNotExist()
        onNodeWithTag("registration-ema-search").assertDoesNotExist()
        // One press is enough.
        onNodeWithTag("registration-submit").assertTextContains("CONFIRM", ignoreCase = true).scrollToAndClick()
        waitFor("You are number 3 on the waiting list")
        assertEquals(listOf("account:10990004", "register:10990004:Celiac"), repository.calls)
    }

    @Test
    fun aSignedInPlayerWhoChangesItsSavedFoodKeepsItOnlyForThisTournament() = runComposeUiTest {
        val repository = RecordingRegistrations(
            list = AppResult.Success(teamsList.copy(registrations = emptyList(), teams = emptyList())),
            accountAnswer = RegistrationAccount(hasAccount = true, foodRestrictions = "Celiac"),
        )
        show(repository, auth = account(signedIn = true, emaId = "10990004", food = "Celiac"))
        waitFor("Nobody has registered yet.")
        onNodeWithTag("registration-register").scrollToAndClick()
        waitFor("DANI SOL")
        onNode(hasTestTag("registration-food") and hasSetTextAction()).performTextReplacement("Celiac, no pork")
        onNodeWithTag("registration-submit").scrollToAndClick()
        waitForTag(FOOD_SCOPE_TAG)
        onNodeWithTag(FOOD_SCOPE_ONLY_HERE_TAG).performClick()
        dialogButton("Save").performScrollTo().performClick()
        waitFor("You are number 3 on the waiting list")
        assertEquals(listOf("account:10990004", "register:10990004:Celiac, no pork:only-here"), repository.calls)
    }

    @Test
    fun aGuestWhoPicksAnEmaNumberWithAnAccountIsAskedToSignInAndNothingOfTheAccountShows() = runComposeUiTest {
        val repository = RecordingRegistrations(
            list = AppResult.Success(teamsList.copy(registrations = emptyList(), teams = emptyList())),
            accountAnswer = RegistrationAccount(hasAccount = true),
        )
        var signIns = 0
        setContent {
            KoinApplication(application = { modules(module { factory { PlayerRegistrationPresenter(repository, account(signedIn = false), emaRegistry) } }) }) {
                MtsTheme(useDarkTheme = false) {
                    Column(Modifier.fillMaxSize()) { RegistrationsTab(teamsTournament.copy(venue = TournamentVenue(contactEmail = "org@x.es")), onSignIn = { signIns++ }) }
                }
            }
        }
        waitFor("Nobody has registered yet.")
        onNodeWithTag("registration-register").scrollToAndClick()
        waitForTag("registration-ema-search")
        onNodeWithTag("registration-ema-search").performTextInput("dani")
        waitFor("DANI SOL")
        click("DANI SOL")
        waitForTag("registration-sign-in-needed")
        waitFor("DANI SOL already has an account in the app")
        waitFor("change the password, or contact the organization")
        onNodeWithTag("registration-contact").assertExists()
        // No email of the account, and no form to fill in.
        assertTrue(onAllNodes(hasText("@", substring = true)).fetchSemanticsNodes().isEmpty())
        onNodeWithTag("registration-email").assertDoesNotExist()
        onNodeWithTag("registration-food").assertDoesNotExist()
        onNodeWithTag("registration-submit").assertIsNotEnabled()
        onNodeWithTag("registration-sign-in").scrollToAndClick()
        waitUntil { signIns == 1 }
        // The dialog closes on the way to the sign-in.
        onNodeWithTag("registration-sign-in-needed").assertDoesNotExist()
        assertEquals(listOf("account:10990004"), repository.calls)
    }

    @Test
    fun aGuestPicksAnEmaNumberWithoutAccountAndFillsInTheForm() = runComposeUiTest {
        val repository = RecordingRegistrations(list = AppResult.Success(teamsList.copy(registrations = emptyList(), teams = emptyList())))
        show(repository)
        waitFor("Nobody has registered yet.")
        // "I have no EMA number" is not on the page: only in the form, for a guest.
        onNodeWithTag("registration-no-ema").assertDoesNotExist()
        onNodeWithTag("registration-register").scrollToAndClick()
        waitForTag("registration-ema-search")
        onNodeWithTag("registration-no-ema").assertExists()
        onNodeWithTag("registration-ema-search").performTextInput("dani")
        waitFor("DANI SOL")
        click("DANI SOL")
        waitForTag("registration-email")
        onNodeWithTag("registration-sign-in-needed").assertDoesNotExist()
        onNodeWithTag("registration-submit").assertTextContains("REGISTER", ignoreCase = true)
        // Cancelling the pick and picking again asks the server again.
        onNodeWithTag("registration-unpick").scrollToAndClick()
        // The search keeps its text, so the same person shows again.
        waitForTag("registration-ema-search")
        waitFor("DANI SOL")
        click("DANI SOL")
        waitUntil { repository.calls == listOf("account:10990004", "account:10990004") }
    }

    @Test
    fun anAccountThatTheServerFindsOnRegisteringAlsoAsksToSignIn() = runComposeUiTest {
        val repository = RecordingRegistrations(list = AppResult.Success(teamsList.copy(registrations = emptyList(), teams = emptyList())), refusal = RegistrationErrorCode.SIGN_IN_REQUIRED)
        show(repository)
        waitFor("Nobody has registered yet.")
        onNodeWithTag("registration-register").scrollToAndClick()
        waitForTag("registration-ema-search")
        onNodeWithTag("registration-ema-search").performTextInput("dani")
        waitFor("DANI SOL")
        click("DANI SOL")
        waitForTag("registration-email")
        onNode(hasTestTag("registration-email") and hasSetTextAction()).performTextInput("dani@example.com")
        onNodeWithTag("registration-submit").scrollToAndClick()
        // No error dialog: the form asks to sign in.
        waitForTag("registration-sign-in-needed")
        onNodeWithText("OK").assertDoesNotExist()
        onNodeWithTag("registration-contact").assertDoesNotExist()
        assertEquals(listOf("account:10990004", "register:10990004:"), repository.calls)
    }

    @Test
    fun aRegistrationWithAPlaceSaysWhichOne() = runComposeUiTest {
        val repository = RecordingRegistrations(registerAnswer = RegisterResult(RegistrationStatus.CONFIRMED, 4, "da***@x.es", null))
        show(repository, auth = account(signedIn = true, emaId = "10990009"))
        waitFor("ANA LOPEZ")
        field("Search").performTextInput("nobody")
        waitFor("Nobody matches the search.")
        onNodeWithTag("registration-register").scrollToAndClick()
        waitFor("EMA 10990009")
        onNodeWithTag("registration-submit").scrollToAndClick()
        waitFor("with place 4")
    }

    @Test
    fun aRegistrationThatIsNotSentShowsTheError() = runComposeUiTest {
        val repository = RecordingRegistrations(list = AppResult.Success(teamsList.copy(registrations = emptyList(), teams = emptyList())), failing = true)
        show(repository, auth = account(signedIn = true, emaId = "10990004"))
        waitFor("Nobody has registered yet.")
        onNodeWithTag("registration-register").scrollToAndClick()
        waitFor("EMA 10990004")
        onNodeWithTag("registration-submit").scrollToAndClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        assertEquals(listOf("account:10990004", "register:10990004:"), repository.calls)
    }

    @Test
    fun aCancelThatIsNotSentShowsTheError() = runComposeUiTest {
        val repository = RecordingRegistrations(own = member, failing = true)
        show(repository)
        waitForTag("registration-manage")
        onNodeWithTag("registration-manage").scrollToAndClick()
        waitFor("Cancel my registration")
        click("Cancel my registration")
        waitFor("Cancel your registration?")
        click("Cancel registration")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        assertEquals(listOf("cancel"), repository.calls)
    }

    @Test
    fun aListThatDoesNotLoadShowsTheError() = runComposeUiTest {
        show(RecordingRegistrations(list = AppResult.Failure(AppError.Network)))
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
    }

    @Test
    fun theLinksOfTheEmailsConfirmAndTheOthersFindTheTournament() = runBlocking {
        val repository = RecordingRegistrations()
        val presenter = PlayerRegistrationPresenter(repository, account(signedIn = true, emaId = " "), emaRegistry)
        assertEquals(AppResult.Success("t1"), presenter.resolveLink(RegistrationLink(tournamentId = "t1", token = "good")))
        assertEquals(AppResult.Failure(AppError.Network), presenter.resolveLink(RegistrationLink(tournamentId = "t1", token = "bad")))
        assertEquals(AppResult.Success("t2"), presenter.resolveLink(RegistrationLink(tournamentId = "t2", myTable = true)))
        assertEquals(AppResult.Success("from-mo-2027"), presenter.resolveLink(RegistrationLink(slug = "mo-2027")))
        assertEquals(listOf("confirm:good", "confirm:bad", "resolve:mo-2027"), repository.calls)
        // An account without an EMA number registers by picking itself.
        assertNull(presenter.loadMe(emptyList()))
        assertNull(PlayerRegistrationPresenter(repository, account(signedIn = false), emaRegistry).loadMe(emptyList()))
        assertEquals(Player("10990007", "", ""), PlayerRegistrationPresenter(repository, account(signedIn = true, emaId = "10990007"), emaRegistry).loadMe(emptyList()))
        // The email of the account shows only to the account itself.
        assertEquals("dani@x.es", presenter.loadMyEmail())
        assertNull(PlayerRegistrationPresenter(repository, account(signedIn = false), emaRegistry).loadMyEmail())
        // Who registers: a guest, an account with an EMA number, or one without.
        assertEquals(AccountEma.GUEST, PlayerRegistrationPresenter(repository, account(signedIn = false), emaRegistry).accountEma())
        assertEquals(AccountEma.WITH_EMA, PlayerRegistrationPresenter(repository, account(signedIn = true, emaId = "10990007"), emaRegistry).accountEma())
        assertEquals(AccountEma.WITHOUT_EMA, presenter.accountEma())
    }

    @Test
    fun aCopyOfTheFoodThatFailsGivesTheError() = runBlocking {
        val refusing: AuthRepository = Proxy.newProxyInstance(AuthRepository::class.java.classLoader, arrayOf(AuthRepository::class.java)) { _, method, _ ->
            when (method.name) {
                "setFoodRestrictions" -> AppResult.Failure(AppError.Network)
                else -> error("Unexpected call ${method.name}")
            }
        } as AuthRepository
        val presenter = PlayerRegistrationPresenter(RecordingRegistrations(), refusing, emaRegistry)
        assertEquals(AppResult.Failure(AppError.Network), presenter.copyFood("Celiac", consent = true, tournaments = listOf("t2")))
        assertEquals(AppResult.Success(Unit), presenter.copyFood("Celiac", consent = true, tournaments = emptyList()))
    }

    @Test
    fun theOldQrOfATableAndTheEmailLinkWithoutTournamentAreRead() {
        assertEquals(RegistrationLink(slug = "mo-2027", myTable = true), registrationLinkOf("/mo-2027/table/3", emptyMap()))
        assertEquals(RegistrationLink(tournamentId = "abc", myTable = true), registrationLinkOf("/t/abc/mesa/2", emptyMap()))
        assertNull(registrationLinkOf("/inscripcion/gestionar", mapOf("t" to " ")))
        assertEquals(SiteLink.Tournament("abc"), siteLinkOf("/", mapOf("tournament" to "abc")))
        assertEquals(SiteLink.Home, siteLinkOf("/", mapOf("tournament" to " ")))
    }
}
