package com.etologic.mahjongtournamentsuite.presentation.screenshots

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.RoundClock
import com.etologic.mahjongtournamentsuite.domain.model.RoundClockAction
import com.etologic.mahjongtournamentsuite.domain.model.RoundClocks
import com.etologic.mahjongtournamentsuite.presentation.screen.TimerAlertSettings
import com.etologic.mahjongtournamentsuite.presentation.screen.TimerDisplayLink
import com.etologic.mahjongtournamentsuite.presentation.screen.TimerStandaloneScreen
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData.ONGOING
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotTournamentRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

/** TEMPORARY: the frames of the GIF of the gong (Ernesto, 2026-12-01). Not for develop. */
@OptIn(ExperimentalTestApi::class)
class GongGifFrames {
    private class Repo(val now: () -> Long) : ScreenshotTournamentRepository() {
        var clocks = emptyList<RoundClock>()
        override suspend fun getRoundClocks(tournamentId: String): AppResult<RoundClocks> = AppResult.Success(RoundClocks(clocks, serverNowMs = now()))
        override suspend fun updateRoundClock(tournamentId: String, roundId: Int, action: RoundClockAction): AppResult<RoundClocks> {
            if (action is RoundClockAction.Start) clocks = listOf(RoundClock(roundId, now()))
            return AppResult.Success(RoundClocks(clocks, serverNowMs = now()))
        }
    }

    @Test
    fun desktopLight() = record("desktop-light", 1280, 720, dark = false, mouse = true)

    @Test
    fun desktopDark() = record("desktop-dark", 1280, 720, dark = true, mouse = true)

    @Test
    fun phoneLight() = record("phone-light", 412, 860, dark = false, mouse = false)

    private fun record(name: String, width: Int, height: Int, dark: Boolean, mouse: Boolean) {
        Dispatchers.setMain(Dispatchers.Unconfined)
        try {
            runDesktopComposeUiTest(width, height) {
                val base = 1_779_000_000_000L
                val repo = Repo { base + mainClock.currentTime }
                TimerDisplayLink.reset()
                TimerAlertSettings.reset()
                setContent {
                    AdminFrame({ adminModules(tournaments = repo) }, dark) {
                        TimerStandaloneScreen(ONGOING, initialRound = 3, deviceNowMs = { base + mainClock.currentTime }, separateControls = mouse)
                    }
                }
                waitForIdle()
                Thread.sleep(1_500)
                waitForIdle()
                mainClock.autoAdvance = false
                val dir = File("screenshots/gong-gif/$name").apply { mkdirs() }
                var frame = 0
                fun shot() {
                    mainClock.advanceTimeBy(40)
                    val image = onAllNodes(isRoot()).onFirst().captureToImage().toAwtImage()
                    ImageIO.write(image, "png", File(dir, "frame-%03d.png".format(frame++)))
                }
                repeat(6) { shot() }
                val target = Offset(width * 0.47f, height * 0.5f)
                if (mouse) {
                    val start = Offset(width * 0.9f, height * 0.85f)
                    onAllNodes(isRoot()).onFirst().performMouseInput { moveTo(start) }
                    for (i in 1..22) {
                        val t = i / 22f
                        val eased = 1 - (1 - t) * (1 - t)
                        onAllNodes(isRoot()).onFirst().performMouseInput { moveTo(start + (target - start) * eased) }
                        shot()
                    }
                    repeat(6) { shot() }
                    onAllNodes(isRoot()).onFirst().performMouseInput {
                        press()
                        release()
                    }
                } else {
                    repeat(10) { shot() }
                    onAllNodes(isRoot()).onFirst().performTouchInput {
                        down(target)
                        up()
                    }
                }
                repeat(95) { shot() }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }
}
