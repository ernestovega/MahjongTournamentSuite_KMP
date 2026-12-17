package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.IdCardProofRequest
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRoundSchedule
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.presentation.presenter.IdCardProofPresenter
import com.etologic.mahjongtournamentsuite.presentation.screen.FakeTournamentRepository
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import org.koin.compose.KoinContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The live preview of the ID card in the tournament form: it waits for the last change, shows a progress indicator meanwhile, and says when it fails. */
@OptIn(ExperimentalTestApi::class)
class TournamentIdCardPreviewUiTest {
    private val png: ByteArray = ByteArrayOutputStream().also {
        ImageIO.write(BufferedImage(4, 5, BufferedImage.TYPE_INT_ARGB), "png", it)
    }.toByteArray()

    @Test
    fun onlyTheLastChangeReachesTheServerAndTheImageIsShown() = runComposeUiTest {
        val requests = mutableListOf<IdCardProofRequest>()
        val server: TournamentRepository = object : TournamentRepository by FakeTournamentRepository() {
            override suspend fun generateIdCardProof(request: IdCardProofRequest): AppResult<ByteArray> {
                requests += request
                return AppResult.Success(png)
            }
        }
        val koin = koinApplication { modules(module { single { IdCardProofPresenter(server) } }) }.koin
        var shortName by mutableStateOf("O")
        mainClock.autoAdvance = false
        setContent {
            KoinContext(koin) {
                MtsTheme(useDarkTheme = false) {
                    TournamentIdCardPreview(
                        shortName = shortName,
                        primaryColor = "#123456",
                        year = "2026",
                        associationLogoUrl = null,
                        roundSchedules = listOf(TournamentRoundSchedule(1, "2026-10-01", "10:00")),
                    )
                }
            }
        }
        onNode(hasContentDescription("Creating the ID card preview")).assertExists()
        mainClock.advanceTimeBy(ID_CARD_PREVIEW_DELAY_MILLIS / 2)
        shortName = "OPEN "
        mainClock.advanceTimeBy(ID_CARD_PREVIEW_DELAY_MILLIS + 100)
        mainClock.autoAdvance = true
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasContentDescription("ID card preview")).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(listOf("OPEN"), requests.map { it.shortName })
        assertEquals("#123456", requests.single().primaryColor)
        onNode(hasContentDescription("Creating the ID card preview")).assertDoesNotExist()
    }

    @Test
    fun aFailureIsSaid() = runComposeUiTest {
        val server: TournamentRepository = object : TournamentRepository by FakeTournamentRepository() {
            override suspend fun generateIdCardProof(request: IdCardProofRequest): AppResult<ByteArray> = AppResult.Failure(AppError.Network)
        }
        val koin = koinApplication { modules(module { single { IdCardProofPresenter(server) } }) }.koin
        setContent {
            KoinContext(koin) {
                MtsTheme(useDarkTheme = false) {
                    TournamentIdCardPreview(shortName = "OPEN", primaryColor = "#123456", year = "", associationLogoUrl = null)
                }
            }
        }
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasText("The preview could not be made", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun aFailureAfterAnImageKeepsTheImageAndSaysSoBelow() = runComposeUiTest {
        var fail = false
        val server: TournamentRepository = object : TournamentRepository by FakeTournamentRepository() {
            override suspend fun generateIdCardProof(request: IdCardProofRequest): AppResult<ByteArray> = if (fail) AppResult.Failure(AppError.Network) else AppResult.Success(png)
        }
        val koin = koinApplication { modules(module { single { IdCardProofPresenter(server) } }) }.koin
        var shortName by mutableStateOf("OPEN")
        setContent {
            KoinContext(koin) {
                MtsTheme(useDarkTheme = false) {
                    TournamentIdCardPreview(shortName = shortName, primaryColor = "#123456", year = "2026", associationLogoUrl = null)
                }
            }
        }
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasContentDescription("ID card preview")).fetchSemanticsNodes().isNotEmpty() }
        fail = true
        shortName = "CUP"
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasText("The preview could not be made", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(onAllNodes(hasContentDescription("ID card preview")).fetchSemanticsNodes().isNotEmpty())
    }
}
