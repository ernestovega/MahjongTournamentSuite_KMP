package com.etologic.mahjongtournamentsuite.presentation.platform

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.RankingApp
import com.etologic.mahjongtournamentsuite.StandaloneWindows
import com.etologic.mahjongtournamentsuite.TableQrApp
import com.etologic.mahjongtournamentsuite.TimerApp

actual fun openTimer(
    navController: NavHostController,
    tournamentId: String?,
    initialRound: Int,
) {
    externalScreenForTests?.let { show -> return show { TimerApp(tournamentId = tournamentId, initialRound = initialRound) } }
    StandaloneWindows.openTimer(tournamentId, initialRound)
}

actual fun openRankings(
    navController: NavHostController,
    tournamentId: String,
) {
    externalScreenForTests?.let { show -> return show { RankingApp(tournamentId) } }
    StandaloneWindows.openRankings(
        tournamentId = tournamentId,
    )
}

actual fun openTableQrWindow(tournamentName: String, link: String, logoUrl: String?, organizerName: String, organizerColor: String, dark: Boolean) {
    externalScreenForTests?.let { show -> return show { TableQrApp(tournamentName, link, logoUrl, organizerName, organizerColor, dark = dark) } }
    StandaloneWindows.openTableQr(tournamentName, link, logoUrl, organizerName, organizerColor, dark)
}

/**
 * The end-to-end tests of the desktop (suite/src/e2eTest, run by `:suite:jvmTest` with a local backend) show the timer,
 * the rankings and the QR here, inside the app under test, as on iOS: a Compose test has no windows. The app never sets it.
 */
var externalScreenForTests: ((@Composable () -> Unit) -> Unit)? = null
