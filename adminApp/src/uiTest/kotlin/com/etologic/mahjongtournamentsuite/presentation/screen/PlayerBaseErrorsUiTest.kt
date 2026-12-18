package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onParent
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.AdminStatus
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerDeleteResult
import com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerTournaments
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.repository.AdminRepository
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerAccountRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.presentation.components.DIALOG_CLOSE_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.LocalPressTimeSource
import com.etologic.mahjongtournamentsuite.presentation.components.TOURNAMENT_FORM_SAVE_TAG
import com.etologic.mahjongtournamentsuite.presentation.platform.LocalPickedImageForTests
import com.etologic.mahjongtournamentsuite.presentation.platform.SelectedImage
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerBasePresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.TournamentsPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.UsersPresenter
import com.etologic.mahjongtournamentsuite.presentation.store.AppMemoryStore
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import org.koin.compose.KoinContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/** An EMA registry whose writes fail with a lost connection, after the first [loadsBeforeFailing] reads of the list. */
private class FailingRegistry(private val players: List<Player>, private val loadsBeforeFailing: Int = Int.MAX_VALUE) : PlayerRepository {
    val calls = mutableListOf<String>()
    private var loads = 0
    override suspend fun listPlayers(refreshMode: RefreshMode): AppResult<List<Player>> = if (loads++ < loadsBeforeFailing) AppResult.Success(players) else AppResult.Failure(AppError.Network)
    override suspend fun createPlayer(player: Player): AppResult<Player> {
        calls += "create:${player.emaId}"
        return AppResult.Failure(AppError.Network)
    }
    override suspend fun updatePlayer(previousEmaId: String, player: Player): AppResult<Unit> {
        calls += "update:${player.emaId}"
        return AppResult.Failure(AppError.Network)
    }
    override suspend fun updatePlayerPhoto(emaId: String, contentType: String, bytes: ByteArray): AppResult<Player> = AppResult.Failure(AppError.Network)
    override suspend fun tournamentsOfEmaPlayers(emaIds: List<String>): AppResult<List<EmaPlayerTournaments>> = AppResult.Failure(AppError.Network)
    override suspend fun deleteEmaPlayers(emaIds: List<String>): AppResult<List<EmaPlayerDeleteResult>> = AppResult.Failure(AppError.Network)
}

/** A registry where the players save and their photos do not. */
private class PhotoFailingRegistry(private val players: List<Player>) : PlayerRepository by FailingRegistry(players) {
    val calls = mutableListOf<String>()
    override suspend fun createPlayer(player: Player): AppResult<Player> {
        calls += "create:${player.emaId}"
        return AppResult.Success(player)
    }
    override suspend fun updatePlayer(previousEmaId: String, player: Player): AppResult<Unit> {
        calls += "update:${player.emaId}"
        return AppResult.Success(Unit)
    }
    override suspend fun updatePlayerPhoto(emaId: String, contentType: String, bytes: ByteArray): AppResult<Player> {
        calls += "photo:$emaId"
        return AppResult.Failure(AppError.Network)
    }
}

/** A registry where the players and their photos save. */
private class PhotoSavingRegistry(players: List<Player>) : PlayerRepository by PhotoFailingRegistry(players) {
    val calls = mutableListOf<String>()
    override suspend fun createPlayer(player: Player): AppResult<Player> {
        calls += "create:${player.emaId}"
        return AppResult.Success(player)
    }
    override suspend fun updatePlayer(previousEmaId: String, player: Player): AppResult<Unit> {
        calls += "update:${player.emaId}"
        return AppResult.Success(Unit)
    }
    override suspend fun updatePlayerPhoto(emaId: String, contentType: String, bytes: ByteArray): AppResult<Player> {
        calls += "photo:$emaId"
        return AppResult.Success(Player(emaId = emaId, firstName = "Saved", lastName = "Photo", country = "GBR", photoUrl = "https://photos.test/$emaId.png"))
    }
}

/** A registry where the check before a delete works and the delete itself fails. */
private class DeleteFailingRegistry(players: List<Player>) : PlayerRepository by FailingRegistry(players) {
    override suspend fun tournamentsOfEmaPlayers(emaIds: List<String>): AppResult<List<EmaPlayerTournaments>> = AppResult.Success(emptyList())
}

/** A registry where the saves work and every read of the list after the first one fails. */
private class ReloadFailingRegistry(players: List<Player>) : PlayerRepository by FailingRegistry(players, loadsBeforeFailing = 1) {
    override suspend fun updatePlayer(previousEmaId: String, player: Player): AppResult<Unit> = AppResult.Success(Unit)
}

/** The EMA registry screen tells what is wrong: a missing field, a wrong or taken EMA number, and a failed save. */
@OptIn(ExperimentalTestApi::class)
class PlayerBaseErrorsUiTest {
    // A real clock would drop a second press of the same button within half a second.
    private val clock = TestTimeSource()

    private fun SemanticsNodeInteraction.press() {
        clock += 1.seconds
        performClick()
    }

    private fun SemanticsNodeInteraction.pressAction() {
        clock += 1.seconds
        performSemanticsAction(SemanticsActions.OnClick)
    }

    private val ada = Player(emaId = "00010001", firstName = "Ada", lastName = "Lovelace", country = "GBR")
    private val babbage = Player(emaId = "00010002", firstName = "Charles", lastName = "Babbage", country = "GBR")

    /** What the photo picker of the screen returns next, in place of the file chooser. */
    private var nextImage = SelectedImage("ada.png", "image/png", ByteArray(16))

    private fun ComposeUiTest.show(registry: PlayerRepository, tournaments: TournamentRepository = FakeTournamentRepository(), width: Dp = Dp.Unspecified) {
        setContent {
            val store = remember { AppMemoryStore().also { it.adminStatus.value = AdminStatus("me", GlobalUserRole.SUPER_ADMIN) } }
            val koin = remember {
                koinApplication {
                    modules(
                        module {
                            single { Logger.withTag("ui-test") }
                            single<TournamentRepository> { tournaments }
                            single<AdminRepository> { FakeAdminRepository(GlobalUserRole.SUPER_ADMIN, emptyList()) }
                            single<AuthRepository> { FakeSignedInAuthRepository() }
                            single<PlayerRepository> { registry }
                            single<PlayerAccountRepository> { FakePlayerAccountRepository() }
                            single { store }
                            factory { TournamentsPresenter(get(), get(), get()) }
                            factory { UsersPresenter(get(), get(), get(), get()) }
                            factory { PlayerBasePresenter(get(), get()) }
                        },
                    )
                }.koin
            }
            KoinContext(koin) {
                CompositionLocalProvider(LocalThemeController provides ThemeController(ThemePreference.Light, false, {}), LocalPressTimeSource provides clock, LocalPickedImageForTests provides { nextImage }) {
                    MtsTheme(useDarkTheme = false) {
                        Box(if (width == Dp.Unspecified) Modifier.fillMaxSize() else Modifier.width(width).fillMaxHeight()) { PlayerBaseScreen(rememberNavController()) }
                    }
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.awaitText(text: String) = waitUntil(timeoutMillis = 5_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.selectAda() {
        awaitText("10001")
        onAllNodes(hasText("10001", substring = true) and !hasSetTextAction()).onFirst().press()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Edit") and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
    }

    /** The details are only to read: Edit opens the fields of the player in a dialog. */
    private fun ComposeUiTest.editAda() {
        selectAda()
        onAllNodes(hasText("Edit") and hasClickAction()).onFirst().pressAction()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Ada") and hasSetTextAction() and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun ComposeUiTest.field(label: String) = onAllNodes(hasText(label) and hasSetTextAction()).onLast()

    private fun ComposeUiTest.dialogField(label: String) = onNode(hasText(label) and hasSetTextAction() and hasAnyAncestor(isDialog()))

    /** Waits for the form of a new player, a screen over the list. */
    private fun ComposeUiTest.awaitNewPlayerForm() = waitUntil(timeoutMillis = 5_000) {
        onAllNodes(hasText("EMA number") and hasSetTextAction() and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isNotEmpty()
    }

    /** Waits for a dialog that closes with its cross: the error of a save, a load or a delete. */
    private fun ComposeUiTest.awaitTheError() = waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }

    /** Saves and waits for the error dialog: with this [message], or any when it is null. Then closes it. */
    private fun ComposeUiTest.saveAndExpect(message: String?) {
        // The pink Save floats in the corner of the form while it has changes.
        onNodeWithTag(TOURNAMENT_FORM_SAVE_TAG).pressAction()
        if (message == null) awaitTheError() else awaitText(message)
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().press()
        waitForIdle()
    }

    @Test
    fun theChangesOfAPlayerAreCheckedBeforeTheSaveAndAFailedSaveSaysSo() = runComposeUiTest {
        val registry = FailingRegistry(listOf(ada, babbage))
        show(registry)
        editAda()
        field("First name").performTextReplacement(" ")
        saveAndExpect("First name, last name, and a three-letter EMA country code are required.")
        // Another valid name, not "Ada" again: back to the saved player, the form had no changes and on the iOS simulator
        // the next step never got an idle screen (the test hung for its minute).
        field("First name").performTextReplacement("Augusta")
        // The field keeps only digits, so an empty number is the one that is not valid.
        field("EMA number").performTextReplacement("")
        saveAndExpect("EMA number must contain 1 to 8 digits.")
        field("EMA number").performTextReplacement("10002")
        saveAndExpect("This EMA number already exists.")
        field("EMA number").performTextReplacement("10001")
        saveAndExpect(null)
        assertEquals(listOf("update:00010001"), registry.calls)
    }

    @Test
    fun aNewPlayerNeedsEveryFieldAndAFailedCreateSaysSo() = runComposeUiTest {
        val registry = FailingRegistry(listOf(ada, babbage))
        show(registry)
        awaitText("10001")
        onNodeWithTextClick("New player")
        awaitNewPlayerForm()
        fun add(expected: String?) {
            // Create floats in the corner once the form has something in it.
            onNodeWithTag(TOURNAMENT_FORM_SAVE_TAG).pressAction()
            if (expected == null) awaitTheError() else awaitText(expected)
            onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().press()
            waitForIdle()
        }
        dialogField("First name").performTextReplacement("Grace")
        add("EMA number is required.")
        dialogField("EMA number").performTextReplacement("10001")
        add("This EMA number already exists.")
        dialogField("EMA number").performTextReplacement("99999")
        add("Last name is required.")
        dialogField("Last name").performTextReplacement("Hopper")
        add("Choose a country")
        onNode(hasText("Country") and hasAnyAncestor(isDialog())).press()
        awaitText("No country")
        onAllNodesWithText("No country").onFirst().press()
        waitForIdle()
        add(null)
        assertEquals(listOf("create:00099999"), registry.calls)
    }

    /** A new player that the search hides clears the search, so the list shows the player just made. */
    @Test
    fun aNewPlayerHiddenByTheSearchClearsItToShowThePlayer() = runComposeUiTest {
        val registry = PhotoSavingRegistry(listOf(ada, babbage))
        show(registry)
        awaitText("10001")
        onAllNodes(hasText("Search") and hasSetTextAction()).onFirst().performTextReplacement("Babbage")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("10001", substring = true).fetchSemanticsNodes().isEmpty() }
        onNodeWithTextClick("New player")
        awaitNewPlayerForm()
        dialogField("First name").performTextReplacement("Grace")
        dialogField("Last name").performTextReplacement("Hopper")
        dialogField("EMA number").performTextReplacement("99999")
        onNode(hasText("Country") and hasAnyAncestor(isDialog())).press()
        awaitText("No country")
        onAllNodesWithText("No country").onFirst().press()
        waitForIdle()
        onNodeWithTag(TOURNAMENT_FORM_SAVE_TAG).pressAction()
        awaitText("99999")
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Babbage") and hasSetTextAction()).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun countriesThatDoNotLoadShowTheError() = runComposeUiTest {
        val noCountries = object : TournamentRepository by FakeTournamentRepository() {
            override suspend fun listCountries(refreshMode: RefreshMode): AppResult<List<com.etologic.mahjongtournamentsuite.domain.model.Country>> = AppResult.Failure(AppError.Network)
        }
        show(FailingRegistry(listOf(ada)), noCountries)
        awaitTheError()
    }

    @Test
    fun aListThatDoesNotLoadShowsTheError() = runComposeUiTest {
        show(FailingRegistry(listOf(ada), loadsBeforeFailing = 0))
        awaitTheError()
    }

    private fun ComposeUiTest.pressChip(description: String) {
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasContentDescription(description), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        var chip = onAllNodes(hasContentDescription(description), useUnmergedTree = true).onFirst()
        while (SemanticsActions.OnClick !in chip.fetchSemanticsNode().config) chip = chip.onParent()
        chip.pressAction()
        waitForIdle()
    }

    @Test
    fun theSearchAndTheCountryFilterNarrowTheRegistryAndACancelledSaveKeepsTheChanges() = runComposeUiTest {
        val curie = Player(emaId = "00020001", firstName = "Marie", lastName = "Curie", country = "FRA", photoUrl = "https://photos.test/curie.png")
        val registry = FailingRegistry(listOf(ada, babbage, curie))
        show(registry)
        awaitText("10001")

        onAllNodes(hasText("Search") and hasSetTextAction()).onFirst().performTextReplacement("zzz")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("10001", substring = true).fetchSemanticsNodes().isEmpty() }
        onAllNodesWithContentDescription("Clear search").onFirst().pressAction()
        awaitText("10001")

        pressChip("Filter by France")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("10001", substring = true).fetchSemanticsNodes().isEmpty() }
        pressChip("Remove France country filter")
        // The list keeps its place, so its first row may sit above the rows that the small test window shows.
        onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0)
        awaitText("10001")

        editAda()
        field("First name").performTextReplacement("Augusta")
        // Back with changes asks first; Discard drops them.
        onAllNodes(hasText("Back") or hasContentDescription("Back")).onLast().pressAction()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Discard") and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText("Discard") and hasClickAction()).onLast().pressAction()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Augusta")).fetchSemanticsNodes().isEmpty() }
        assertEquals(emptyList(), registry.calls)
    }

    @Test
    fun theWithPhotoFilterCountsAndShowsOnlyThePlayersWithAPhoto() = runComposeUiTest {
        val curie = Player(emaId = "00020001", firstName = "Marie", lastName = "Curie", country = "FRA", photoUrl = "https://photos.test/curie.png")
        val blank = babbage.copy(photoUrl = " ")
        show(FailingRegistry(listOf(ada, blank, curie)))
        awaitText("10001")
        awaitText("20001")

        // Only Curie has a photo: a blank address is no photo.
        onAllNodes(hasText("With photo (1)") and hasClickAction()).onFirst().press()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("10001", substring = true).fetchSemanticsNodes().isEmpty() }
        awaitText("20001")
        assertEquals(0, onAllNodesWithText("10002", substring = true).fetchSemanticsNodes().size)

        // A second press shows every player again.
        onAllNodes(hasText("With photo (1)") and hasClickAction()).onFirst().press()
        onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(0)
        awaitText("10001")
        awaitText("10002")
    }

    private fun ComposeUiTest.onNodeWithTextClick(text: String) {
        onAllNodes(hasText(text) and hasClickAction()).onFirst().press()
        waitForIdle()
    }

    @Test
    fun aPhotoOfTheWrongTypeIsRefusedAndAPhotoThatDoesNotUploadSaysSo() = runComposeUiTest {
        val registry = PhotoFailingRegistry(listOf(ada, babbage))
        show(registry)
        selectAda()

        nextImage = SelectedImage("ada.bmp", "image/bmp", ByteArray(16))
        pressChip("Choose photo")
        awaitText("Choose a JPEG, PNG, WebP, or GIF image.")
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().press()
        waitForIdle()

        // A photo that is chosen is saved at once.
        nextImage = SelectedImage("ada.png", "image/png", ByteArray(16))
        pressChip("Choose photo")
        awaitText("Network request failed.")
        assertEquals(listOf("update:00010001", "photo:00010001"), registry.calls)
    }

    @Test
    fun aNewPlayerKeepsTheDataWhenItsPhotoDoesNotUpload() = runComposeUiTest {
        val registry = PhotoFailingRegistry(listOf(ada, babbage))
        show(registry)
        awaitText("10001")
        onNodeWithTextClick("New player")
        awaitNewPlayerForm()

        nextImage = SelectedImage("grace.bmp", "image/bmp", ByteArray(16))
        onNode(hasText("Choose photo") and hasClickAction() and hasAnyAncestor(isDialog())).press()
        awaitText("Choose a JPEG, PNG, WebP, or GIF image.")
        if (onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty()) {
            onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().press()
            waitForIdle()
        }
        nextImage = SelectedImage("grace.png", "image/png", ByteArray(16))
        onNode(hasText("Choose photo") and hasClickAction() and hasAnyAncestor(isDialog())).press()
        awaitText("Choose new photo")

        dialogField("EMA number").performTextReplacement("99999")
        dialogField("First name").performTextReplacement("Grace")
        dialogField("Last name").performTextReplacement("Hopper")
        onNode(hasText("Country") and hasAnyAncestor(isDialog())).press()
        awaitText("No country")
        onAllNodesWithText("No country").onFirst().press()
        waitForIdle()
        onNodeWithTag(TOURNAMENT_FORM_SAVE_TAG).pressAction()
        awaitText("Network request failed.")
        assertEquals(listOf("create:00099999", "photo:00099999"), registry.calls)
    }

    @Test
    fun aSavedPlayerWhoseListDoesNotLoadAgainSaysSo() = runComposeUiTest {
        show(ReloadFailingRegistry(listOf(ada, babbage)))
        editAda()
        field("First name").performTextReplacement("Augusta")
        saveAndExpect(null)
    }

    @Test
    fun aDeleteWhoseCheckFailsShowsTheError() = runComposeUiTest {
        show(FailingRegistry(listOf(ada, babbage)))
        awaitText("10001")
        onAllNodes(hasContentDescription("00010001", substring = true) and isToggleable()).onFirst().press()
        waitForIdle()
        onAllNodes(hasText("Delete (1)") and hasClickAction()).onFirst().press()
        awaitTheError()
    }

    @Test
    fun aDeleteThatFailsAfterTheConfirmationShowsTheError() = runComposeUiTest {
        show(DeleteFailingRegistry(listOf(ada, babbage)))
        awaitText("10001")
        onAllNodes(hasContentDescription("00010001", substring = true) and isToggleable()).onFirst().press()
        waitForIdle()
        onAllNodes(hasText("Delete (1)") and hasClickAction()).onFirst().press()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Delete players (1)") and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText("Delete players (1)") and hasClickAction() and hasAnyAncestor(isDialog())).onLast().press()
        awaitTheError()
        awaitText("10001")
    }

    @Test
    fun aPhotoThatUploadsIsSavedWithThePlayer() = runComposeUiTest {
        val registry = PhotoSavingRegistry(listOf(ada, babbage))
        show(registry)
        selectAda()
        nextImage = SelectedImage("ada.png", "image/png", ByteArray(16))
        pressChip("Choose photo")
        waitUntil(timeoutMillis = 5_000) { registry.calls.size == 2 }
        assertEquals(listOf("update:00010001", "photo:00010001"), registry.calls)
    }

    @Test
    fun aNewPlayerWithAPhotoIsCreatedWithIt() = runComposeUiTest {
        val registry = PhotoSavingRegistry(listOf(ada, babbage))
        show(registry)
        awaitText("10001")
        onNodeWithTextClick("New player")
        awaitNewPlayerForm()
        nextImage = SelectedImage("grace.png", "image/png", ByteArray(16))
        onNode(hasText("Choose photo") and hasClickAction() and hasAnyAncestor(isDialog())).press()
        awaitText("Choose new photo")
        dialogField("EMA number").performTextReplacement("99999")
        dialogField("First name").performTextReplacement("Grace")
        dialogField("Last name").performTextReplacement("Hopper")
        onNode(hasText("Country") and hasAnyAncestor(isDialog())).press()
        awaitText("No country")
        onAllNodesWithText("No country").onFirst().press()
        waitForIdle()
        onNodeWithTag(TOURNAMENT_FORM_SAVE_TAG).pressAction()
        waitUntil(timeoutMillis = 5_000) { registry.calls.size == 2 }
        assertEquals(listOf("create:00099999", "photo:00099999"), registry.calls)
    }

    @Test
    fun theFormOfAPlayerRefusesAPhotoOfTheWrongTypeAndKeepsAGoodOneForTheSave() = runComposeUiTest {
        val registry = PhotoSavingRegistry(listOf(ada, babbage))
        show(registry)
        awaitText("10001")
        editAda()
        nextImage = SelectedImage("ada.bmp", "image/bmp", ByteArray(16))
        onNode(hasText("Choose photo") and hasClickAction() and hasAnyAncestor(isDialog())).press()
        awaitText("Choose a JPEG, PNG, WebP, or GIF image.")
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().press()
        waitForIdle()
        nextImage = SelectedImage("ada.png", "image/png", ByteArray(16))
        onNode(hasText("Choose photo") and hasClickAction() and hasAnyAncestor(isDialog())).press()
        // The photo waits for the save of the form.
        awaitText("Choose new photo")
        assertEquals(emptyList(), registry.calls)
    }

    @Test
    fun theCountrySearchNarrowsTheCountriesOfTheFilter() = runComposeUiTest {
        show(FailingRegistry(listOf(ada, babbage, Player(emaId = "00020001", firstName = "Marie", lastName = "Curie", country = "FRA"))))
        awaitText("10001")
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasContentDescription("Filter by France"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText("Search") and hasSetTextAction()).onLast().performTextReplacement("zzz")
        waitForIdle()
        assertEquals(0, onAllNodes(hasContentDescription("Filter by France"), useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    /** A registry that keeps what it saves, so a reload shows the change. */
    private class KeepingRegistry(var players: List<Player>) : PlayerRepository by FailingRegistry(players) {
        val saved = mutableListOf<Player>()
        override suspend fun listPlayers(refreshMode: RefreshMode): AppResult<List<Player>> = AppResult.Success(players)
        override suspend fun updatePlayer(previousEmaId: String, player: Player): AppResult<Unit> {
            saved += player
            players = players.map { if (it.emaId == previousEmaId) player else it }
            return AppResult.Success(Unit)
        }
    }

    @Test
    fun theDeactivatedFilterShowsOnlyThoseTagged() = runComposeUiTest {
        val gone = babbage.copy(disabled = true)
        val curie = Player(emaId = "00020001", firstName = "Marie", lastName = "Curie", country = "FRA")
        show(KeepingRegistry(listOf(ada, gone, curie)))
        awaitText("10001")
        onAllNodes(hasText("Deactivated (1)") and hasClickAction()).onFirst().press()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("10001", substring = true).fetchSemanticsNodes().isEmpty() }
        awaitText("10002")
        assertTrue(onAllNodesWithText("20001", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun aDeactivatedPlayerIsReactivatedFromItsDetailsAndItsFormShowsTheStatus() = runComposeUiTest {
        val gone = babbage.copy(disabled = true)
        val registry = KeepingRegistry(listOf(ada, gone))
        show(registry)
        awaitText("10002")
        onAllNodes(hasText("10002", substring = true) and !hasSetTextAction()).onFirst().press()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Edit") and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        // The form of a deactivated player has its status, which a switch turns off.
        onAllNodes(hasText("Edit") and hasClickAction()).onFirst().pressAction()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(isToggleable() and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText("Back") or hasContentDescription("Back")).onLast().pressAction()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Reactivate") and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText("Reactivate") and hasClickAction()).onFirst().pressAction()
        waitUntil(timeoutMillis = 5_000) { registry.saved.isNotEmpty() }
        assertEquals(listOf(false), registry.saved.map { it.disabled })
    }

    @Test
    fun aNarrowWindowFiltersInADialogAndShowsTheDetailsInPlaceOfTheList() = runComposeUiTest {
        val curie = Player(emaId = "00020001", firstName = "Marie", lastName = "Curie", country = "FRA")
        show(KeepingRegistry(listOf(ada, babbage, curie)), width = 600.dp)
        awaitText("10001")
        onAllNodes(hasText("All countries", substring = true) and hasClickAction()).onFirst().press()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Filters") and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isNotEmpty() }
        pressChip("Filter by France")
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().press()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("10001", substring = true).fetchSemanticsNodes().isEmpty() }
        // Clear in the dialog drops every filter.
        onAllNodes(hasText("France", substring = true) and hasClickAction()).onFirst().press()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Clear") and hasClickAction() and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText("Clear") and hasClickAction() and hasAnyAncestor(isDialog())).onFirst().pressAction()
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().press()
        awaitText("10001")
        // A player takes the place of the list, and its cross brings the list back.
        selectAda()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("20001", substring = true).fetchSemanticsNodes().isEmpty() }
        onAllNodes(hasContentDescription("Close") and hasClickAction()).onFirst().pressAction()
        awaitText("20001")
    }

    @Test
    fun aNarrowWindowCountsTheOtherFiltersOnItsButton() = runComposeUiTest {
        show(KeepingRegistry(listOf(ada, babbage)), width = 600.dp)
        awaitText("10001")
        onAllNodes(hasText("All countries", substring = true) and hasClickAction()).onFirst().press()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Filters") and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText("With photo", substring = true) and hasClickAction() and hasAnyAncestor(isDialog())).onFirst().press()
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().press()
        awaitText("+1")
    }
}
