package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.MY_TABLE_PATH_WORD
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import org.koin.compose.koinInject

/**
 * A link of the web that opens a tournament: `/<slug>` (the public link, the registrations before the draw) or
 * `/registration?t=<tournament>&k=<token>` (the link of the emails, which also confirms the email).
 * The old links `/inscripcion/<slug>` and `/inscripcion/gestionar?t=&k=` still work.
 * The QR of a tournament adds `/my-table`: `/<slug>/my-table`, or `/t/<id>/my-table` for a tournament without a
 * public link. With [myTable] the app opens My tables and the table of the player in play or next. See docs/table-qr.md.
 */
data class RegistrationLink(
    val slug: String? = null,
    val tournamentId: String? = null,
    val token: String? = null,
    val myTable: Boolean = false,
)

/**
 * The first segments of the addresses of the site that are not the link of a tournament. The backend refuses them as
 * link names too (RESERVED_SLUGS of registrationSettings.ts).
 */
private val SitePaths = setOf("admin", "api", "api-docs", "version", "privacy", "support", "green-book", "t")

private val SlugPattern = Regex("^[a-z0-9-]{3,40}$")

/** The last segment of the QR link of a tournament. `mesa` also works, for a link typed by hand. */
private val MyTableWords = setOf(MY_TABLE_PATH_WORD, "mesa")

/**
 * The QR link of a tournament, from the segments of its path: `<slug>/my-table` or `t/<id>/my-table`. The first links
 * had a table number, `<slug>/table/<n>`: they open the same, without the number.
 */
private fun myTableLinkOf(parts: List<String>): RegistrationLink? {
    val withNumber = parts.size >= 3 && parts[parts.size - 2].lowercase() in setOf("table", "mesa") && parts.last().toIntOrNull() != null
    val tournamentParts = when {
        withNumber -> parts.dropLast(2)
        parts.last().lowercase() in MyTableWords -> parts.dropLast(1)
        else -> return null
    }
    return when {
        tournamentParts.size == 2 && tournamentParts[0] == "t" && tournamentParts[1].isNotBlank() ->
            RegistrationLink(tournamentId = tournamentParts[1], myTable = true)
        tournamentParts.size == 1 && tournamentParts[0] !in SitePaths ->
            tournamentParts[0].lowercase().takeIf { SlugPattern.matches(it) }?.let { RegistrationLink(slug = it, myTable = true) }
        else -> null
    }
}

/**
 * The registration link of an address of the web, or null. [path] is the path without the query, such as `/6thmmc`,
 * and [query] the decoded parameters of the address.
 */
fun registrationLinkOf(path: String, query: Map<String, String>): RegistrationLink? {
    val parts = path.trim('/').split('/').filter { it.isNotEmpty() }
    if (parts.size >= 2) myTableLinkOf(parts)?.let { return it }
    val manage = (parts.size == 1 && parts[0] == "registration") || (parts.size == 2 && parts[0] == "inscripcion" && parts[1] == "gestionar")
    if (manage) {
        val tournamentId = query["t"]?.takeIf { it.isNotBlank() } ?: return null
        return RegistrationLink(tournamentId = tournamentId, token = query["k"]?.takeIf { it.isNotBlank() })
    }
    val slug = when {
        parts.size == 2 && parts[0] == "inscripcion" -> parts[1]
        parts.size == 1 && parts[0] !in SitePaths -> parts[0]
        else -> return null
    }.lowercase()
    return if (SlugPattern.matches(slug)) RegistrationLink(slug = slug) else null
}

/** Opens a registration link of the web after the splash: it confirms the email of a link of the emails. */
@Composable
internal fun rememberRegistrationLinkOpener(navController: NavHostController): suspend (RegistrationLink) -> Unit {
    val presenter = koinInject<PlayerRegistrationPresenter>()
    val tables = koinInject<TableQrLinkPresenter>()
    return { link ->
        val tournamentId = when (val result = presenter.resolveLink(link)) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> link.tournamentId
        }
        if (tournamentId != null) {
            // A registration link opens the registrations, not Info, which became the first tab (navigation review,
            // 9-dic-2026). After the draw the tournament has no registrations tab and opens on its first tab.
            navController.navigate(TournamentRoute(tournamentId, myTables = link.myTable, registrations = !link.myTable))
            // The QR of the tournament opens the table of the player over My tables, so Back shows them.
            if (link.myTable) tables.find(tournamentId)?.let { navController.navigate(it) }
        }
    }
}

/**
 * What an address of the site opens in the Android app, which takes every address of mts.mahjongmadrid.com (App Links,
 * docs/table-qr.md). The web keeps one address while the player moves around, so these are its only entry addresses.
 */
sealed interface SiteLink {
    /** `/`: the tournaments. */
    data object Home : SiteLink

    /** `/admin/...`: the management part. */
    data object Admin : SiteLink

    /** `/support`: the support form over the tournaments. */
    data object Support : SiteLink

    /** `/t/<id>` or `/?tournament=<id>`: that tournament, like a shared link of the web. */
    data class Tournament(val tournamentId: String) : SiteLink

    /** `/<slug>`, `/registration?...`, `/<slug>/my-table`...: see [registrationLinkOf]. */
    data class Registration(val link: RegistrationLink) : SiteLink

    /** A page that is not the app (the privacy policy, the Green Book, the version, the API docs): the browser opens it. */
    data object Browser : SiteLink
}

/** The [SiteLink] of an address of the site. [path] is the path without the query, [query] its decoded parameters. */
fun siteLinkOf(path: String, query: Map<String, String>): SiteLink {
    val parts = path.trim('/').split('/').filter { it.isNotEmpty() }
    registrationLinkOf(path, query)?.let { return SiteLink.Registration(it) }
    return when {
        parts.isEmpty() -> query["tournament"]?.takeIf { it.isNotBlank() }?.let { SiteLink.Tournament(it) } ?: SiteLink.Home
        parts[0] == "admin" -> SiteLink.Admin
        parts.size == 1 && parts[0] == "support" -> SiteLink.Support
        parts.size == 2 && parts[0] == "t" -> SiteLink.Tournament(parts[1])
        else -> SiteLink.Browser
    }
}
