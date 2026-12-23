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
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.RoundClock
import com.etologic.mahjongtournamentsuite.domain.model.RoundClocks
import com.etologic.mahjongtournamentsuite.domain.model.TableHand
import com.etologic.mahjongtournamentsuite.domain.model.TableState
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.player.MainTab
import com.etologic.mahjongtournamentsuite.player.RESULTS_SHARE_DIALOG_TAG
import com.etologic.mahjongtournamentsuite.player.SHARE_RESULTS_FAB_TAG
import com.etologic.mahjongtournamentsuite.player.TableScreen
import com.etologic.mahjongtournamentsuite.player.TournamentPlayerRoute
import com.etologic.mahjongtournamentsuite.player.TournamentPlayerScreen
import com.etologic.mahjongtournamentsuite.player.TournamentScreen
import com.etologic.mahjongtournamentsuite.player.TournamentsScreen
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
        // 432 × 864 dp: a phone screen of 400 × 720 dp under the caption. 1:2, the tallest Play takes, and 400 dp wide, so
        // the preview of the results to share fits whole (Ernesto, 22-dic-2026).
        Phone("phone", 1080, 2160, 2.5f, 128.dp, 26.sp, 400.dp, 720.dp),

        // 1280 × 720 dp: a big tablet or Chromebook screen of 1030 × 580 dp under the caption.
        Tablet("tablet", 1920, 1080, 1.5f, 112.dp, 36.sp, 1030.dp, 580.dp, wide = true),

        // App Store, iPhone 6.9": 440 × 956 dp, a phone screen of 400 × 790 dp under the caption.
        IPhone("iphone", 1320, 2868, 3f, 140.dp, 28.sp, 400.dp, 790.dp, store = "app-store"),

        // App Store, iPad 13": 1032 × 1376 dp, a tablet screen of 940 × 1200 dp under the caption.
        IPad("ipad", 2064, 2752, 2f, 150.dp, 40.sp, 940.dp, 1200.dp, store = "app-store", wide = true),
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
        /**
         * On phones, four screens of a long page in one image, two by two (Ernesto, 23-dic-2026): the top of the page, then
         * one screen from each card whose title has these `ui` string keys.
         */
        val mosaic: List<String> = emptyList(),
        val modules: () -> List<Module> = { playerModules(tournaments = StoreTournamentRepository()) },
        val ready: ComposeUiTest.() -> Unit,
        val content: @Composable (NavHostController) -> Unit,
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
            ready = { openStartTab("tournaments_tab_all") },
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
            modules = {
                playerModules(
                    tournaments = StoreTournamentRepository(),
                    registrations = ScreenshotRegistrationRepository(
                        own = OwnRegistration("04010001", "LUCÍA MARTÍN", "ES", RegistrationStatus.CONFIRMED, 1, teamId = "t-red"),
                    ),
                )
            },
            // The status card and the own place push the list under the fold: wait for the places line, which is on screen.
            ready = { waitForText("14", substring = true) },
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
            ready = {
                openTab(MainTab.ME)
                waitForText("LUCÍA MARTÍN", substring = true)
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
            ready = {
                waitForText("LUCÍA MARTÍN", substring = true)
                val addWin = playerText("entry_add_win")
                waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(addWin, substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty() }
            },
        ) { nav -> TableScreen(nav, ONGOING, roundId = 3, tableId = 1) },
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
            ready = { openTab(MainTab.RANKING) },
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
            mosaic = listOf("stats_totals", "stats_places", "rivals_title"),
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
            ready = {
                openTab(MainTab.INFO)
                // Scrolls down to the schedule, so the venue card above it is whole on screen.
                val schedule = playerText("info_schedule")
                waitForText(schedule)
                onAllNodesWithText(schedule).onFirst().performScrollTo()
                waitForIdle()
            },
        ) { nav -> TournamentScreen(nav, ONGOING) },
    )

    @Test
    fun storeScreenshots() {
        if (System.getenv("MTS_STORE_SCREENSHOTS") != "1") return
        val failures = mutableListOf<String>()
        Dispatchers.setMain(Dispatchers.Unconfined)
        val locale = Locale.getDefault()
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
        Locale.setDefault(locale)
        Dispatchers.resetMain()
        if (failures.isNotEmpty()) throw AssertionError("${failures.size} store screenshot(s) failed:\n" + failures.joinToString("\n"))
    }

    /**
     * The screen of [shot] inside the frame, with its caption. The screen is drawn alone first, at the size of the card,
     * so a dialog stays inside the card instead of covering the caption.
     */
    private fun frameShot(form: Form, shot: Shot, language: String, file: File): BufferedImage {
        val page = page(form, shot, file, form.cardHeight)
        return capture(form.widthPx, form.heightPx) {
            StoreFrame(form, shot.captions.getValue(language)) { Image(BitmapPainter(page), null, Modifier.fillMaxSize()) }
        }
    }

    /**
     * A [Shot.mosaic]: four screens of the page in one image, two by two under the caption, each a phone screen made
     * smaller to fit its cell. The page is drawn once, as tall as it is, and each screen is cut from it: the first from the
     * top, the others from just above the card of each title.
     */
    private fun mosaicShot(form: Form, shot: Shot, language: String, file: File): BufferedImage {
        val gap = 12.dp
        val cellWidth = (form.frameWidth - MosaicMargin * 2 - gap) / 2
        val cellHeight = (form.frameHeight - form.captionHeight - MosaicMargin - gap) / 2
        // A screen as wide as the card of the other shots, with the shape of a cell.
        val screen = IntSize(form.px(form.cardWidth), form.px(form.cardWidth * (cellHeight / cellWidth)))
        var tops = listOf(0)
        val page = page(form, shot, file, MosaicPageHeight) { image ->
            tops = tops + shot.mosaic.map { key ->
                val title = onAllNodesWithText(uiText(key), ignoreCase = true).onFirst().fetchSemanticsNode().boundsInRoot.top.roundToInt()
                cardTop(image, title, form.px(MosaicCardInset))
            }
        }
        val bottom = contentBottom(page.toAwtImage())
        return capture(form.widthPx, form.heightPx) {
            StoreFrame(form, shot.captions.getValue(language), card = false) { }
            CompositionLocalProvider(LocalDensity provides Density(form.density)) {
                Column(
                    Modifier.fillMaxSize().padding(top = form.captionHeight, start = MosaicMargin, end = MosaicMargin, bottom = MosaicMargin),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    tops.chunked(2).forEach { row ->
                        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                            row.forEach { top ->
                                val y = top.coerceAtMost((bottom - screen.height).coerceAtLeast(0))
                                val shape = RoundedCornerShape(16.dp)
                                Box(Modifier.weight(1f).fillMaxHeight().shadow(12.dp, shape).clip(shape)) {
                                    Image(
                                        BitmapPainter(page, IntOffset(0, y), IntSize(screen.width, screen.height.coerceAtMost(page.height - y)), FilterQuality.High),
                                        null,
                                        Modifier.fillMaxSize(),
                                        contentScale = ContentScale.FillBounds,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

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

    /** The screen of [shot] alone, as wide as the card of [form] and [height] tall, once it is ready. */
    private fun page(form: Form, shot: Shot, file: File, height: Dp, measure: ComposeUiTest.(BufferedImage) -> Unit = {}): ImageBitmap {
        var page: ImageBitmap? = null
        runDesktopComposeUiTest(form.px(form.cardWidth), form.px(height)) {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(form.density)) {
                    PlayerFrame(shot.modules, dark = false, content = shot.content)
                }
            }
            val image = readyImage(shot, form, file)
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
    private fun ComposeUiTest.readyImage(shot: Shot, form: Form, file: File): BufferedImage {
        waitForIdle()
        val notReady = runCatching { shot.ready(this) }.exceptionOrNull()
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

    private companion object {
        val StoreGreen = Color(0xFF00934A)
        val StoreGreenDark = Color(0xFF00783C)

        /** The space around the screens of a mosaic. */
        val MosaicMargin = 16.dp

        /** Where the card's left edge is checked, inside it: the cards of a page start 16 dp from its sides. */
        val MosaicCardInset = 24.dp

        /** The page of a mosaic is drawn this tall, so it is whole. */
        val MosaicPageHeight = 4800.dp

        /** The most images Google Play takes for a form. */
        const val PLAY_MAX = 8

        fun captions(en: String, es: String, fr: String, it: String, de: String, sv: String, nl: String, ru: String) = mapOf("en" to en, "es" to es, "fr" to fr, "it" to it, "de" to de, "sv" to sv, "nl" to nl, "ru" to ru)
    }
}

/**
 * The tournaments of an account that plays now in [ONGOING]: round 3 started 37 minutes ago on the clock, so its
 * table is in play with the time left and the buttons to enter hands.
 */
private class StoreTournamentRepository : MineTournamentRepository() {
    private fun clocks(): RoundClocks {
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        return RoundClocks(
            clocks = listOf(
                RoundClock(1, startedAtMs = now - 6 * hour),
                RoundClock(2, startedAtMs = now - 4 * hour),
                RoundClock(3, startedAtMs = now - 37 * 60_000L),
            ),
            serverNowMs = now,
        )
    }

    // The first read of a screen comes from the cache, without the fresh clocks: the listed tournament has them too.
    override suspend fun listTournaments(refreshMode: RefreshMode): AppResult<List<Tournament>> = AppResult.Success(tournaments.map { if (it.id == ONGOING) it.copy(roundClocks = clocks().clocks) else it })

    override suspend fun getRoundClocks(tournamentId: String): AppResult<RoundClocks> = AppResult.Success(clocks())

    // A table in play has its 16 hands, the ones not played yet empty and not done.
    private fun inPlay(table: Pair<TableState, List<TableHand>>): Pair<TableState, List<TableHand>> {
        val (state, hands) = table
        if (state.isCompleted) return table
        val empty = (hands.size + 1..16).map { TableHand(it, "", "", "", false, false, "", "", "", "") }
        return state to hands + empty
    }

    override suspend fun getTableWithHands(tournamentId: String, roundId: Int, tableId: Int, refreshMode: RefreshMode) = AppResult.Success(inPlay(ScreenshotData.table(tournamentId, roundId, tableId)))

    override suspend fun getRoundTablesWithHands(tournamentId: String, roundId: Int, refreshMode: RefreshMode) = AppResult.Success((1..4).map { inPlay(ScreenshotData.table(tournamentId, roundId, it)) })

    override suspend fun getAllTablesWithHands(tournamentId: String, refreshMode: RefreshMode) = AppResult.Success((1..4).flatMap { round -> (1..4).map { inPlay(ScreenshotData.table(tournamentId, round, it)) } })
}
