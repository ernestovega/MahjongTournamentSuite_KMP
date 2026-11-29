package com.etologic.mahjongtournamentsuite.presentation.platform

import androidx.navigation.NavHostController
import kotlinx.browser.window

actual fun openTimer(
    navController: NavHostController,
    tournamentId: String?,
    initialRound: Int,
) {
    val tournament = tournamentId?.let { "&tournamentId=$it" }.orEmpty()
    window.open("${window.location.pathname}?standalone=timer$tournament&initialRound=$initialRound", "_blank")
}

actual fun openRankings(
    navController: NavHostController,
    tournamentId: String,
) {
    window.open(
        "${window.location.pathname}?standalone=rankings&tournamentId=$tournamentId",
        "_blank",
    )
}

private external fun encodeURIComponent(value: String): String

actual fun openTableQrWindow(tournamentName: String, link: String, logoUrl: String?, organizerName: String, organizerColor: String, dark: Boolean) {
    val logo = logoUrl?.let { "&logo=${encodeURIComponent(it)}" }.orEmpty()
    window.open(
        "${window.location.pathname}?standalone=table-qr&name=${encodeURIComponent(tournamentName)}&link=${encodeURIComponent(link)}$logo" +
            "&organizer=${encodeURIComponent(organizerName)}&color=${encodeURIComponent(organizerColor)}" +
            if (dark) "&dark=1" else "",
        "_blank",
    )
}
