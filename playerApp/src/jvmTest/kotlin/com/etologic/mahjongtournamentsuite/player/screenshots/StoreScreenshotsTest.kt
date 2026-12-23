package com.etologic.mahjongtournamentsuite.player.screenshots

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.HandPreview
import com.etologic.mahjongtournamentsuite.domain.model.HandProposal
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.PenaltyEntry
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.RoundClock
import com.etologic.mahjongtournamentsuite.domain.model.RoundClocks
import com.etologic.mahjongtournamentsuite.domain.model.TableHand
import com.etologic.mahjongtournamentsuite.domain.model.TableState
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerHandRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository
import com.etologic.mahjongtournamentsuite.player.MainTab
import com.etologic.mahjongtournamentsuite.player.PLAYER_CHOICE_TAG
import com.etologic.mahjongtournamentsuite.player.RESULTS_SHARE_DIALOG_TAG
import com.etologic.mahjongtournamentsuite.player.SHARE_RESULTS_FAB_TAG
import com.etologic.mahjongtournamentsuite.player.TableScreen
import com.etologic.mahjongtournamentsuite.player.TournamentPlayerRoute
import com.etologic.mahjongtournamentsuite.player.TournamentPlayerScreen
import com.etologic.mahjongtournamentsuite.player.TournamentScreen
import com.etologic.mahjongtournamentsuite.player.TournamentsScreen
import com.etologic.mahjongtournamentsuite.presentation.components.RoundView
import com.etologic.mahjongtournamentsuite.presentation.components.roundViewTag
import com.etologic.mahjongtournamentsuite.presentation.theme.GangOfThreeFontFamily
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData.ONGOING
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData.UPCOMING
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotRegistrationRepository
import com.etologic.mahjongtournamentsuite.screenshots.otherLanguages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.core.module.Module
import java.awt.image.BufferedImage
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.math.roundToInt
import kotlin.test.Test

/**
 * The screenshots of the Google Play listing (docs/play-store/README.md): each screen inside a frame with a caption,
 * in every language, for phones (1080 × 1920) and tablets (1920 × 1080). They are written straight into
 * `docs/play-store/<phone|tablet>/<language>/`, replacing the ones there. It runs only when asked:
 *
 * `MTS_STORE_SCREENSHOTS=1 ./gradlew :playerApp:jvmTest --tests '*StoreScreenshotsTest*' --rerun --no-configuration-cache`
 *
 * (`--rerun`: Gradle does not see the variables, so without it a test run that passed counts as up to date.
 * `--no-configuration-cache`: a reused configuration cache keeps the variables of the run that stored it.)
 *
 * `MTS_STORE_LANGUAGES=en,es` and `MTS_STORE_FORMS=phone` make only those. The App Store ones (iPhone 6.9"
 * 1320 × 2868 and iPad 13" 2064 × 2752, in `docs/app-store/<iphone|ipad>/<language>/`) are made only when asked:
 * `MTS_STORE_FORMS=iphone,ipad`.
 *
 * Record on Linux, like the other screenshots: macOS draws the texts a little differently.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class StoreScreenshotsTest {
    /** A store device: the image size in pixels, the density of the screen inside, and where the frame puts things. */
    private enum class Form(
        val dir: String,
        val widthPx: Int,
        val heightPx: Int,
        val density: Float,
        val captionHeight: Dp,
        val captionSize: TextUnit,
        val cardWidth: Dp,
        val cardHeight: Dp,
        val store: String = "play-store",
        val wide: Boolean = false,
    ) {
        // The caption takes little room, so the screen under it is as big as it can (Ernesto, 23-dic-2026).

        // 432 × 864 dp: a phone screen of 412 × 752 dp under the caption. 1:2, the tallest Play takes, and 412 dp wide, an
        // ordinary Android phone, so the preview of the results to share fits whole, with no sideways scroll.
        Phone("phone", 1080, 2160, 2.5f, 96.dp, 26.sp, 412.dp, 752.dp),

        // 1280 × 720 dp: a big tablet or Chromebook screen of 1030 × 604 dp under the caption.
        Tablet("tablet", 1920, 1080, 1.5f, 88.dp, 36.sp, 1030.dp, 604.dp, wide = true),

        // App Store, iPhone 6.9": 440 × 956 dp, a phone screen of 412 × 822 dp under the caption.
        IPhone("iphone", 1320, 2868, 3f, 108.dp, 28.sp, 412.dp, 822.dp, store = "app-store"),

        // App Store, iPad 13": 1032 × 1376 dp, a tablet screen of 940 × 1234 dp under the caption.
        IPad("ipad", 2064, 2752, 2f, 116.dp, 40.sp, 940.dp, 1234.dp, store = "app-store", wide = true),
        ;

        val frameWidth get() = (widthPx / density).dp
        val frameHeight get() = (heightPx / density).dp

        fun px(dp: Dp) = (dp.value * density).roundToInt()
    }

    /** One screenshot: its number and name in the file name, the caption of each language, the screen and its wait. */
    private class Shot(
        val number: Int,
        val name: String,
        val captions: Map<String, String>,
        val tablet: Boolean = true,
        /** On phones, four screens in one image, two by two (Ernesto, 23-dic-2026), in place of the screen of the shot. */
        val mosaic: List<Pane> = emptyList(),
        val modules: () -> List<Module> = { storeModules() },
        val ready: ComposeUiTest.() -> Unit,
        val content: @Composable (NavHostController) -> Unit,
    )

    /**
     * One screen of a [Shot.mosaic]: the screen of the shot or [content], once [ready] (that of the shot when null). With
     * [top] the page is drawn whole and the screen is cut from it, starting at the pixel that [top] gives; without it the
     * screen is drawn at its own size, so a dialog stays inside it.
     */
    private class Pane(
        val ready: (ComposeUiTest.() -> Unit)? = null,
        val top: (ComposeUiTest.(BufferedImage, Form) -> Int)? = null,
        val content: (@Composable (NavHostController) -> Unit)? = null,
    )

    /** Every language, or only those of `MTS_STORE_LANGUAGES` (for example `en,es`). */
    private val languages = (listOf("en") + otherLanguages).filter { language ->
        System.getenv("MTS_STORE_LANGUAGES")?.split(',')?.map(String::trim)?.contains(language) ?: true
    }

    /** The forms of Google Play, or those of `MTS_STORE_FORMS` (`phone`, `tablet`, `iphone`, `ipad`). */
    private val forms = Form.entries.filter { form ->
        System.getenv("MTS_STORE_FORMS")?.split(',')?.contains(form.dir) ?: (form.store == "play-store")
    }

    private val shots = listOf(
        Shot(
            1,
            "tournaments",
            captions(
                en = "Follow every tournament",
                es = "Sigue todos los torneos",
                fr = "Suivez tous les tournois",
                it = "Segui tutti i tornei",
                de = "Verfolge jedes Turnier",
                sv = "Följ alla turneringar",
                nl = "Volg elk toernooi",
                ru = "Следите за всеми турнирами",
            ),
            ready = {
                openStartTab("tournaments_tab_all")
                waitForPhoto()
            },
        ) { nav -> TournamentsScreen(nav) },
        Shot(
            2,
            "registrations",
            captions(
                en = "Register for tournaments",
                es = "Inscríbete en los torneos",
                fr = "Inscrivez-vous aux tournois",
                it = "Iscriviti ai tornei",
                de = "Melde dich für Turniere an",
                sv = "Anmäl dig till turneringar",
                nl = "Schrijf je in voor toernooien",
                ru = "Регистрируйтесь на турниры",
            ),
            // No waiting list, so no row of filter chips: the list of players starts on screen (Ernesto, 23-dic-2026).
            modules = {
                storeModules(
                    tournaments = StoreTournamentRepository(compactRegistrations = true),
                    registrations = ScreenshotRegistrationRepository(
                        own = OwnRegistration("04010001", "LUCÍA MARTÍN", "ES", RegistrationStatus.CONFIRMED, 1, teamId = "t-red"),
                        waitingList = false,
                    ),
                )
            },
            ready = { waitForText("LUCÍA MARTÍN", substring = true) },
        ) { nav -> TournamentScreen(nav, UPCOMING, registrations = true) },
        Shot(
            3,
            "my-tables",
            captions(
                en = "Your tables, round by round",
                es = "Tus mesas, ronda a ronda",
                fr = "Vos tables, manche par manche",
                it = "I tuoi tavoli, turno per turno",
                de = "Deine Tische, Runde für Runde",
                sv = "Dina bord, rond för rond",
                nl = "Je tafels, ronde per ronde",
                ru = "Ваши столы по раундам",
            ),
            // Down to «My results», so its table of rounds and the chart of the place under it show whole.
            ready = {
                openTab(MainTab.ME)
                waitForText("LUCÍA MARTÍN", substring = true)
                val results = playerText("summary_my_results")
                waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(results, ignoreCase = true).fetchSemanticsNodes().isNotEmpty() }
                scrollPage(nodeTop(results) - topOfPage() - 28.dp)
            },
        ) { nav -> TournamentScreen(nav, ONGOING) },
        Shot(
            4,
            "table-in-play",
            captions(
                en = "Enter the hands at your table",
                es = "Anota las manos en tu mesa",
                fr = "Notez les mains à votre table",
                it = "Segna le mani al tuo tavolo",
                de = "Trage die Hände am Tisch ein",
                sv = "För in händerna vid bordet",
                nl = "Noteer de handen aan je tafel",
                ru = "Записывайте раздачи за столом",
            ),
            ready = { tableReady() },
            // The seats, the short list of hands, the detailed one and the check of a win by discard before it is saved.
            mosaic = listOf(
                Pane(),
                Pane(top = { _, form -> textTop(playerText("stat_hands"), form) }),
                Pane(
                    ready = {
                        tableReady()
                        onAllNodesWithText(playerText("table_details")).onFirst().performScrollTo().performClick()
                        waitForIdle()
                    },
                    top = { _, form -> textTop(playerText("stat_hands"), form) },
                ),
                Pane(
                    ready = {
                        tableReady()
                        tap("entry_add_win")
                        choose(2)
                        waitForText(playerText("entry_self_draw"))
                        choose(0)
                        waitForText(playerText("entry_hand_score"))
                        onAllNodes(hasSetTextAction()).onFirst().performTextInput("24")
                        tap("entry_review")
                        waitForText(playerText("entry_confirm_save"))
                    },
                ),
            ),
        ) { nav -> TableScreen(nav, ONGOING, roundId = IN_PLAY, tableId = 1) },
        Shot(
            5,
            "tournament-ranking",
            captions(
                en = "Live rankings",
                es = "Clasificaciones en directo",
                fr = "Classements en direct",
                it = "Classifiche in diretta",
                de = "Live-Ranglisten",
                sv = "Ranking live",
                nl = "Live klassementen",
                ru = "Рейтинги в реальном времени",
            ),
            // A little down, so the round selector and the search fold away and more of the list shows under the podium.
            ready = {
                openTab(MainTab.RANKING)
                waitForIdle()
                scrollPage(212.dp)
            },
        ) { nav -> TournamentScreen(nav, ONGOING) },
        Shot(
            6,
            "my-results",
            captions(
                en = "Share your results",
                es = "Comparte tus resultados",
                fr = "Partagez vos résultats",
                it = "Condividi i tuoi risultati",
                de = "Teile deine Ergebnisse",
                sv = "Dela dina resultat",
                nl = "Deel je resultaten",
                ru = "Делитесь результатами",
            ),
            // The caption speaks of sharing: the shot shows the preview of the image to share, from "Share my results".
            ready = {
                waitForText("EMA 04010001", substring = true)
                waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(SHARE_RESULTS_FAB_TAG).fetchSemanticsNodes().isNotEmpty() }
                onNodeWithTag(SHARE_RESULTS_FAB_TAG).performClick()
                waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(RESULTS_SHARE_DIALOG_TAG).fetchSemanticsNodes().isNotEmpty() }
                waitForIdle()
            },
        ) { nav -> TournamentPlayerScreen(nav, TournamentPlayerRoute(ONGOING, slotId = 1)) },
        Shot(
            7,
            "statistics",
            captions(
                en = "Your skills and your hands",
                es = "Tus habilidades y tus manos",
                fr = "Vos compétences et vos mains",
                it = "Le tue abilità e le tue mani",
                de = "Deine Fähigkeiten und Hände",
                sv = "Dina färdigheter och händer",
                nl = "Je vaardigheden en handen",
                ru = "Ваши навыки и раздачи",
            ),
            ready = {
                openStartTab(null)
                clickTab(playerText("stats_title"))
                waitForText(uiText("stats_skills"), substring = true)
            },
            mosaic = listOf(
                Pane(top = { _, _ -> 0 }),
                Pane(top = { image, form -> cardTop(image, uiText("stats_totals"), form) }),
                Pane(top = { image, form -> cardTop(image, uiText("stats_places"), form) }),
                if (System.getenv("MTS_STORE_STATS") == "evolution") {
                    // The charts of each skill round by round, in the statistics of the tournament.
                    Pane(
                        ready = { waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(roundViewTag(RoundView.SKILLS)).fetchSemanticsNodes().isNotEmpty() } },
                        top = { _, form -> onAllNodesWithTag(roundViewTag(RoundView.SKILLS)).onFirst().fetchSemanticsNode().boundsInRoot.top.roundToInt() - form.px(8.dp) },
                        content = { nav -> TournamentPlayerScreen(nav, TournamentPlayerRoute(ONGOING, slotId = 1)) },
                    )
                } else {
                    Pane(top = { image, form -> cardTop(image, uiText("stats_records"), form) })
                },
            ),
        ) { nav -> TournamentsScreen(nav) },
        Shot(
            8,
            "tournament-info",
            captions(
                en = "Schedule, venue and directions",
                es = "Horario, sede y cómo llegar",
                fr = "Horaires, lieu et itinéraire",
                it = "Orari, sede e indicazioni",
                de = "Zeitplan, Ort und Anfahrt",
                sv = "Schema, plats och väg dit",
                nl = "Schema, locatie en route",
                ru = "Расписание, место и маршрут",
            ),
            // The venue at the top of the screen, so the schedule under it shows as much as it can.
            ready = {
                openTab(MainTab.INFO)
                val venue = playerText("info_venue")
                waitForText(venue)
                onAllNodesWithText(venue).onFirst().performScrollTo()
                waitForIdle()
                scrollPage(nodeTop(venue) - topOfPage() - 24.dp)
            },
        ) { nav -> TournamentScreen(nav, ONGOING) },
    )

    @Test
    fun storeScreenshots() {
        if (System.getenv("MTS_STORE_SCREENSHOTS") != "1") return
        val failures = mutableListOf<String>()
        Dispatchers.setMain(Dispatchers.Unconfined)
        val locale = Locale.getDefault()
        ScreenshotData.playLongerOngoing(ROUNDS, IN_PLAY) { record(failures) }
        Locale.setDefault(locale)
        Dispatchers.resetMain()
        if (failures.isNotEmpty()) throw AssertionError("${failures.size} store screenshot(s) failed:\n" + failures.joinToString("\n"))
    }

    private fun record(failures: MutableList<String>) {
        for (form in forms) {
            for (language in languages) {
                val dir = File("../docs/${form.store}/${form.dir}/$language").apply { mkdirs() }
                dir.listFiles { f -> f.extension == "png" }?.forEach(File::delete)
                Locale.setDefault(Locale.forLanguageTag(language))
                val chosen = shots.filter { !form.wide || it.tablet }
                check(form.store != "play-store" || chosen.size <= PLAY_MAX) { "Google Play takes at most $PLAY_MAX images: ${chosen.size}" }
                for (shot in chosen) {
                    val file = File(dir, "${shot.number}-${shot.name}.png")
                    try {
                        val image = if (shot.mosaic.isNotEmpty() && !form.wide) mosaicShot(form, shot, language, file) else frameShot(form, shot, language, file)
                        ImageIO.write(image, "png", file)
                    } catch (e: Throwable) {
                        failures += "${form.dir}/$language/${file.name}: ${e.message}"
                    }
                }
            }
        }
    }

    /**
     * The screen of [shot] inside the frame, with its caption. The screen is drawn alone first, at the size of the card,
     * so a dialog stays inside the card instead of covering the caption.
     */
    private fun frameShot(form: Form, shot: Shot, language: String, file: File): BufferedImage {
        val page = page(form, shot, shot.content, shot.ready, file, form.cardHeight)
        return capture(form.widthPx, form.heightPx) {
            StoreFrame(form, shot.captions.getValue(language)) { Image(BitmapPainter(page), null, Modifier.fillMaxSize()) }
        }
    }

    /**
     * A [Shot.mosaic]: four screens in one image, two by two under the caption, each a phone screen made smaller to fit its
     * cell. A [Pane] with a top is cut from its page drawn whole; one without is drawn at the size of the screen.
     */
    private fun mosaicShot(form: Form, shot: Shot, language: String, file: File): BufferedImage {
        val gap = 12.dp
        val cellWidth = (form.frameWidth - MosaicMargin * 2 - gap) / 2
        val cellHeight = (form.frameHeight - form.captionHeight - MosaicMargin - gap) / 2
        // A screen as wide as the card of the other shots, with the shape of a cell.
        val screenHeight = form.cardWidth * (cellHeight / cellWidth)
        val screens = shot.mosaic.map { pane -> paneScreen(form, shot, pane, file, screenHeight) }
        return capture(form.widthPx, form.heightPx) {
            StoreFrame(form, shot.captions.getValue(language), card = false) { }
            CompositionLocalProvider(LocalDensity provides Density(form.density)) {
                Column(
                    Modifier.fillMaxSize().padding(top = form.captionHeight, start = MosaicMargin, end = MosaicMargin, bottom = MosaicMargin),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    screens.chunked(2).forEach { row ->
                        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                            row.forEach { screen ->
                                val shape = RoundedCornerShape(16.dp)
                                Box(Modifier.weight(1f).fillMaxHeight().shadow(12.dp, shape).clip(shape)) {
                                    Image(BitmapPainter(screen, filterQuality = FilterQuality.High), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /** The screen of one [pane], [height] tall: cut from its page drawn whole, or drawn at that size. */
    private fun paneScreen(form: Form, shot: Shot, pane: Pane, file: File, height: Dp): ImageBitmap {
        val content = pane.content ?: shot.content
        val ready = pane.ready ?: shot.ready
        val top = pane.top ?: return page(form, shot, content, ready, file, height)
        var start = 0
        val page = page(form, shot, content, ready, file, MosaicPageHeight) { image -> start = top(image, form) }
        val whole = page.toAwtImage()
        val screen = form.px(height)
        // Near the end of the page the screen ends with it, as a scroll would.
        val y = start.coerceIn(0, (contentBottom(whole) - screen).coerceAtLeast(0))
        return whole.getSubimage(0, y, whole.width, screen.coerceAtMost(whole.height - y)).toComposeImageBitmap()
    }

    /** Where the card with the title [title] starts, with a little of the page above it. */
    private fun ComposeUiTest.cardTop(image: BufferedImage, title: String, form: Form): Int =
        cardTop(image, nodeTopPx(title), form.px(MosaicCardInset))

    /** A little above the text [text]: where a screen that starts with it is cut. */
    private fun ComposeUiTest.textTop(text: String, form: Form): Int = nodeTopPx(text) - form.px(16.dp)

    private fun ComposeUiTest.nodeTopPx(text: String): Int =
        onAllNodesWithText(text, ignoreCase = true).onFirst().fetchSemanticsNode().boundsInRoot.top.roundToInt()

    /** Where the card around the title at [titleTop] starts: going up from the title, inside the card's left edge, the first row of the page. */
    private fun cardTop(image: BufferedImage, titleTop: Int, inset: Int): Int {
        val page = image.getRGB(1, titleTop)
        var y = titleTop
        while (y > 0 && image.getRGB(inset, y) != page) y--
        return (y - inset).coerceAtLeast(0)
    }

    /** The last row with content: under it the page is empty to the bottom of the window. */
    private fun contentBottom(image: BufferedImage): Int {
        val empty = image.getRGB(image.width / 2, image.height - 1)
        var y = image.height - 1
        while (y > 0 && (0 until image.width step 4).all { image.getRGB(it, y) == empty }) y--
        return y + 1
    }

    /** The screen [content] of [shot] alone, as wide as the card of [form] and [height] tall, once it is [ready]. */
    private fun page(
        form: Form,
        shot: Shot,
        content: @Composable (NavHostController) -> Unit,
        ready: ComposeUiTest.() -> Unit,
        file: File,
        height: Dp,
        measure: ComposeUiTest.(BufferedImage) -> Unit = {},
    ): ImageBitmap {
        var page: ImageBitmap? = null
        runDesktopComposeUiTest(form.px(form.cardWidth), form.px(height)) {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(form.density)) {
                    PlayerFrame(shot.modules, dark = false, content = content)
                }
            }
            val image = readyImage(ready, form, file)
            measure(image)
            page = image.toComposeImageBitmap()
        }
        return page!!
    }

    /** The image of [content] in a window of [width] × [height] pixels. */
    private fun capture(width: Int, height: Int, content: @Composable () -> Unit): BufferedImage {
        var image: BufferedImage? = null
        runDesktopComposeUiTest(width, height) {
            setContent(content)
            waitForIdle()
            image = onAllNodes(isRoot()).onFirst().captureToImage().toAwtImage()
        }
        return image!!
    }

    /** Waits for [shot] and takes the image of the window; a screen that never got ready goes to build/, so it shows why. */
    private fun ComposeUiTest.readyImage(ready: ComposeUiTest.() -> Unit, form: Form, file: File): BufferedImage {
        waitForIdle()
        val notReady = runCatching { ready() }.exceptionOrNull()
        waitForIdle()
        val image = onAllNodes(isRoot()).onFirst().captureToImage().toAwtImage()
        if (notReady != null) {
            val target = File("build/outputs/store-not-ready/${form.dir}-${file.parentFile.name}-${file.name}").apply { parentFile.mkdirs() }
            ImageIO.write(image, "png", target)
            throw AssertionError("Not ready, see playerApp/${target.path}: ${notReady.message}", notReady)
        }
        return image
    }

    /** The green frame: the caption on top and the screen in a rounded card under it (no card when [card] is false). */
    @Composable
    private fun StoreFrame(form: Form, caption: String, card: Boolean = true, screen: @Composable () -> Unit) {
        CompositionLocalProvider(LocalDensity provides Density(form.density)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(StoreGreen, StoreGreenDark))),
            ) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(form.captionHeight).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                        Text(
                            caption.uppercase(),
                            color = Color.White,
                            fontFamily = GangOfThreeFontFamily(),
                            fontWeight = FontWeight.Normal,
                            fontSize = form.captionSize,
                            lineHeight = form.captionSize * 1.1f,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                    if (card) {
                        val shape = RoundedCornerShape(24.dp)
                        Box(
                            Modifier
                                .size(form.cardWidth, form.cardHeight)
                                .shadow(16.dp, shape)
                                .clip(shape),
                        ) { screen() }
                    }
                }
            }
        }
    }

    /** Opens a main tab of the tournament ([MainTab]) by its title in the language of the screenshot. */
    private fun ComposeUiTest.openTab(tab: Int) {
        waitForText("Madrid Open 2026", substring = true)
        val title = playerText(MainTab.title(tab).key)
        waitForText(title)
        onAllNodesWithText(title).onFirst().performClick()
        waitForIdle()
    }

    /** Waits for the start screen with the marks of the own tournaments, then opens the tab [key] (none when null). */
    private fun ComposeUiTest.openStartTab(key: String?) {
        // The mark is a corner ribbon now: it draws its text and says it only as a content description.
        val mark = playerText("tournament_mark_plays")
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithContentDescription(mark, ignoreCase = true).fetchSemanticsNodes().isNotEmpty() }
        if (key == null) return
        clickTab(playerText(key))
    }

    /** Clicks the tab [title]: tabs show it in uppercase (UI rule of 2026-11), so the match ignores the case. */
    private fun ComposeUiTest.clickTab(title: String) {
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(title, ignoreCase = true).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithText(title, ignoreCase = true).onFirst().performClick()
        waitForIdle()
    }

    /** The photo of the top bar loads from its file off the UI thread: a moment for it, then the frame that shows it. */
    private fun ComposeUiTest.waitForPhoto() {
        Thread.sleep(1_500)
        waitForIdle()
    }

    /** The table of Lucía in the round in play, with its buttons to enter hands. */
    private fun ComposeUiTest.tableReady() {
        waitForText("LUCÍA MARTÍN", substring = true)
        val addWin = playerText("entry_add_win")
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(addWin, substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Taps the button with the text [key] of the player app, bringing it into view first when it is in a list or a dialog. */
    private fun ComposeUiTest.tap(key: String) {
        val text = playerText(key)
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(text, ignoreCase = true).fetchSemanticsNodes().isNotEmpty() }
        val node = onAllNodesWithText(text, ignoreCase = true).onFirst()
        runCatching { node.performScrollTo() }
        node.performClick()
        waitForIdle()
    }

    /** Chooses the player [index] of a step of the hand entry. */
    private fun ComposeUiTest.choose(index: Int) {
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(PLAYER_CHOICE_TAG).fetchSemanticsNodes().size > index }
        onAllNodesWithTag(PLAYER_CHOICE_TAG)[index].performScrollTo().performClick()
        waitForIdle()
    }

    /** The page that scrolls up and down: the biggest node that scrolls vertically. */
    private fun ComposeUiTest.pageNode() = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
        .fetchSemanticsNodes().maxBy { it.boundsInRoot.height }

    /** Scrolls the page down by [by], as a finger would. */
    private fun ComposeUiTest.scrollPage(by: Dp) {
        val page = pageNode()
        val px = with(Density(density.density)) { by.toPx() }
        runOnIdle { page.config[SemanticsActions.ScrollBy].action?.invoke(0f, px) }
        waitForIdle()
    }

    /** The top of the page that scrolls, in dp. */
    private fun ComposeUiTest.topOfPage(): Dp = (pageNode().boundsInRoot.top / density.density).dp

    /** The top of the first node with the text [text], in dp. */
    private fun ComposeUiTest.nodeTop(text: String): Dp = (nodeTopPx(text) / density.density).dp

    private companion object {
        val StoreGreen = Color(0xFF00934A)
        val StoreGreenDark = Color(0xFF00783C)

        /** The space around the screens of a mosaic. */
        val MosaicMargin = 16.dp

        /** Where the card's left edge is checked, inside it: the cards of a page start 16 dp from its sides. */
        val MosaicCardInset = 24.dp

        /** The page of a mosaic is drawn this tall, so it is whole. */
        val MosaicPageHeight = 4800.dp

        /** The rounds of the tournament in play and the one in play: enough for the charts of the rounds (Ernesto, 23-dic-2026). */
        const val ROUNDS = 7
        const val IN_PLAY = 6

        /** The most images Google Play takes for a form. */
        const val PLAY_MAX = 8

        fun captions(en: String, es: String, fr: String, it: String, de: String, sv: String, nl: String, ru: String) = mapOf("en" to en, "es" to es, "fr" to fr, "it" to it, "de" to de, "sv" to sv, "nl" to nl, "ru" to ru)
    }
}

/** The modules of the store screenshots: the tournaments of [StoreTournamentRepository] and hands that preview. */
private fun storeModules(
    tournaments: StoreTournamentRepository = StoreTournamentRepository(),
    registrations: RegistrationRepository = ScreenshotRegistrationRepository(),
): List<Module> = playerModules(
    account = ScreenshotData.playerAccount.copy(photoUrl = STORE_PROFILE_PHOTO),
    tournaments = tournaments,
    registrations = registrations,
    hands = StoreHandRepository(),
)

/**
 * The photo of the account in the top bar, blurred, so the button shows a real photo and not the empty one (Ernesto,
 * 23-dic-2026: a photo of his own).
 */
private val STORE_PROFILE_PHOTO: String = File("src/jvmTest/resources/store/profile-photo.jpg").absoluteFile.toURI().toString()

/**
 * The tournaments of an account that plays now in [ONGOING], in [ScreenshotData.ongoingRounds] rounds: the round in
 * play started 37 minutes ago on the clock, so its table is in play with the time left and the buttons to enter hands.
 * With [compactRegistrations] [UPCOMING] has no organizer, no last day and no waiting list, so the list of players
 * starts higher on its screen.
 */
private class StoreTournamentRepository(private val compactRegistrations: Boolean = false) : MineTournamentRepository() {
    override val tournaments: List<Tournament>
        get() = super.tournaments.map { tournament ->
            when (tournament.id) {
                ONGOING -> tournament.copy(numRounds = ScreenshotData.ongoingRounds, roundSchedules = ScreenshotData.schedule("2026-05-16", ScreenshotData.ongoingRounds))
                UPCOMING -> if (compactRegistrations) {
                    tournament.copy(organizerIds = emptyList(), organizers = emptyList(), registration = tournament.registration?.copy(closesOn = null, waiting = 0))
                } else {
                    tournament
                }
                else -> tournament
            }
        }

    private fun clocks(): RoundClocks {
        val now = System.currentTimeMillis()
        val inPlay = ScreenshotData.ongoingRoundInPlay
        return RoundClocks(
            clocks = (1..inPlay).map { round ->
                RoundClock(round, startedAtMs = if (round == inPlay) now - 37 * 60_000L else now - (inPlay - round + 1) * 2 * 3_600_000L)
            },
            serverNowMs = now,
        )
    }

    // The first read of a screen comes from the cache, without the fresh clocks: the listed tournament has them too.
    override suspend fun listTournaments(refreshMode: RefreshMode): AppResult<List<Tournament>> = AppResult.Success(tournaments.map { if (it.id == ONGOING) it.copy(roundClocks = clocks().clocks) else it })

    override suspend fun getRoundClocks(tournamentId: String): AppResult<RoundClocks> = AppResult.Success(clocks())

    override suspend fun getTableWithHands(tournamentId: String, roundId: Int, tableId: Int, refreshMode: RefreshMode) = AppResult.Success(inPlay(ScreenshotData.table(tournamentId, roundId, tableId)))

    override suspend fun getRoundTablesWithHands(tournamentId: String, roundId: Int, refreshMode: RefreshMode) = AppResult.Success((1..4).map { inPlay(ScreenshotData.table(tournamentId, roundId, it)) })

    override suspend fun getAllTablesWithHands(tournamentId: String, refreshMode: RefreshMode) = AppResult.Success(ScreenshotData.roundIds(tournamentId).flatMap { round -> (1..4).map { inPlay(ScreenshotData.table(tournamentId, round, it)) } })
}

/** A table in play has its 16 hands, the ones not played yet empty and not done. */
private fun inPlay(table: Pair<TableState, List<TableHand>>): Pair<TableState, List<TableHand>> {
    val (state, hands) = table
    if (state.isCompleted) return table
    val empty = (hands.size + 1..16).map { TableHand(it, "", "", "", false, false, "", "", "", "") }
    return state to hands + empty
}

/**
 * The server's check of a hand before it is saved, for the review of the hand entry: a discard pays the score and 8, the
 * other two 8 each (a self-draw, the score and 8 each). Nothing is saved.
 */
private class StoreHandRepository : PlayerHandRepository {
    private fun <T> no(): AppResult<T> = AppResult.Failure(AppError.Unexpected("Screenshots do not write"))

    override suspend fun previewHand(tournamentId: String, roundId: Int, tableId: Int, proposal: HandProposal): AppResult<HandPreview> {
        val (state, hands) = ScreenshotData.table(tournamentId, roundId, tableId)
        val seats = state.playerIds
        val scores = seats.map { slot ->
            val pays = proposal.score + 8
            when {
                slot == proposal.winnerSlotId -> if (proposal.loserSlotId == null) 3 * pays else pays + 16
                proposal.loserSlotId == null || slot == proposal.loserSlotId -> -pays
                else -> -8
            }
        }
        val before = listOf(state.playerEastScore, state.playerSouthScore, state.playerWestScore, state.playerNorthScore).map { it.toIntOrNull() ?: 0 }
        val after = before.zip(scores) { total, change -> total + change }.map { if (it > 0) "+$it" else "$it" }
        return AppResult.Success(HandPreview(hands.size + 1, seats, scores, after, List(4) { "" }, state.version))
    }

    override suspend fun recordHand(tournamentId: String, roundId: Int, tableId: Int, proposal: HandProposal, expectedVersion: Long): AppResult<HandPreview> = no()
    override suspend fun addPenalties(tournamentId: String, roundId: Int, tableId: Int, penalties: List<PenaltyEntry>, expectedVersion: Long): AppResult<Unit> = no()
    override suspend fun assignSeats(tournamentId: String, roundId: Int, tableId: Int, seats: List<Int>, expectedVersion: Long): AppResult<Unit> = no()
}
