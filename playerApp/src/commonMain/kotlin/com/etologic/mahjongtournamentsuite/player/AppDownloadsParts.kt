package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryAppsAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryAppsSpot
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryLink
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.CopiedValue
import com.etologic.mahjongtournamentsuite.presentation.components.CopyableText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSectionDivider
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.language.LocalLanguageController
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberOpenLink
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.apps_title
import mahjongtournamentsuite.playerapp.generated.resources.apps_version
import org.jetbrains.compose.resources.stringResource

/**
 * The apps. The one of the device of the browser goes first and big ([FeaturedApp]); the others follow, one per row,
 * under a line. Without a known device every app is a row.
 */
@Composable
internal fun AppList(
    device: AppPlatform?,
    /** The DMG for Intel Macs: [AppDownloads.macIntelUrl]. Tests pass their own. */
    macIntelUrl: String? = AppDownloads.macIntelUrl,
) {
    val link = rememberOpenLink(TelemetryLink.APP_DOWNLOAD)
    val telemetry = LocalTelemetry.current

    // Which app and where its button was: one event per download (Ernesto, 29-nov-2026).
    fun open(spot: String): (String) -> Unit = { url ->
        link(url)
        appDownloadKind(url, macIntelUrl)?.let { kind ->
            telemetry.event(
                TelemetryEvent.APPS,
                mapOf(TelemetryParam.ACTION to TelemetryAppsAction.DOWNLOAD, TelemetryParam.KIND to kind, TelemetryParam.SCOPE to spot),
            )
        }
    }
    val apps = LocalWebApps.current
    LaunchedEffect(apps) { apps?.loadVersionsOnce() }
    // In the notice the versions do not go over the buttons (Ernesto, 15-dic-2026): one for all goes under its title
    // ([AppVersionsUnderTitle]); different ones go under the name of each app ([LocalVersionsAsSubtitle]).
    val published = apps?.versions.orEmpty()
    val compactNotice = LocalCompactApps.current
    val asSubtitle = compactNotice && versionGroups(published).size > 1
    val versions = if (compactNotice && !asSubtitle) emptyMap() else published
    CompositionLocalProvider(LocalVersionsAsSubtitle provides asSubtitle) { AppListContent(device, versions, macIntelUrl, ::open) }
}

@Composable
private fun AppListContent(device: AppPlatform?, versions: Map<AppPlatform, String>, macIntelUrl: String?, open: (String) -> (String) -> Unit) {
    Column {
        if (device != null) {
            FeaturedApp(device, versions[device], macIntelUrl, onOpen = open(TelemetryAppsSpot.FEATURED))
            // The others follow under the line, with no heading (Ernesto, 1-dec-2026).
            // The same space above and below the line, as the eye sees it (Ernesto, 14-dic-2026: a bit more above).
            // Measured on the screenshots (SeparatorAudit): on the page the button above ends with its fill and the first
            // tile under starts with its version, a text with room over its letters, so the line gets xs more above; in
            // the notice the button keeps an empty band under its fill, so the line gets xs more below when the first
            // tile under starts with its border, and lg on each side when it starts with its version.
            val compact = LocalCompactApps.current
            val overButtons = if (LocalVersionsAsSubtitle.current) emptyMap() else versions
            val versionUnder = firstTilesHaveVersion(device, overButtons, macIntelUrl, twoPerRow = compact && LocalAppsInTwoColumns.current)
            // With big letters the version keeps even more room over its letters, so the line gets 6 dp more above, and
            // the empty band under the button is no longer wider than the room over the border of a tile.
            val bigLetters = bigLetters()
            MtsSectionDivider(
                Modifier.padding(
                    top = MtsTheme.spacing.lg + (if (compact) 0.dp else MtsTheme.spacing.xs) + if (versionUnder && bigLetters) MtsTheme.spacing.sm - 2.dp else 0.dp,
                    bottom = MtsTheme.spacing.lg + if (compact && !versionUnder && !bigLetters) MtsTheme.spacing.xs else 0.dp,
                ),
            )
        }
        val openOther = open(TelemetryAppsSpot.OTHER)
        var macChoice by remember { mutableStateOf(false) }
        AppTiles(appsInOrder(device).filter { it != device }, versions, macIntelUrl, onOpen = openOther, onMac = { macChoice = true })
        if (macChoice) {
            MacDownloadDialog(
                macIntelUrl,
                onOpen = { url ->
                    macChoice = false
                    openOther(url)
                },
                onClose = { macChoice = false },
            )
        }
    }
}

/**
 * True when a tile of the first row under the line has its version over it: the row starts with that text, not with the
 * border of a tile: the first two apps with [twoPerRow] ([AppTiles] in the notice), else the first one.
 */
internal fun firstTilesHaveVersion(device: AppPlatform?, versions: Map<AppPlatform, String>, macIntelUrl: String?, twoPerRow: Boolean): Boolean = appsInOrder(device)
    .filter { it != device }
    .take(if (twoPerRow) 2 else 1)
    .any { platform ->
        val url = AppDownloads.url(platform) ?: macIntelUrl.takeIf { platform == AppPlatform.MACOS }
        versions[platform] != null && url != null
    }

/**
 * The page of the apps: only the address `/download` opens it (the admin app links to it). "Get the app" of the More
 * menu and of the sign-in opens the dialog of the apps instead (Ernesto, 30-nov-2026). It has no back arrow (Ernesto,
 * 29-nov-2026): the back of the browser or of the system leaves it.
 */
@Composable
fun AppsScreen() {
    val device = LocalWebApps.current?.device
    AppScaffold(
        title = stringResource(Res.string.apps_title),
        autoFocusFirst = false,
    ) {
        ScreenColumn(
            maxWidth = 640.dp,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            scrollable = true,
        ) {
            SectionCard {
                AppList(device)
            }
        }
    }
}

/** The option of the More menu that opens the dialog of the apps. Only the web shows it. */
@Composable
fun AppsTopBarButton() {
    val apps = LocalWebApps.current ?: return
    AppTopBarButton(
        text = stringResource(Res.string.apps_title),
        icon = Icons.Default.PhoneIphone,
        onClick = apps::openDialog,
    )
}

/** The dialog of the apps that "Get the app" opens, over every screen. Its cross closes it; it has no "Don't show again". */
@Composable
fun AppsDialog() {
    val apps = LocalWebApps.current ?: return
    if (!apps.dialogOpen) return
    AppsNoticeDialog(device = apps.device, requested = true, onClose = { apps.closeDialog() })
}

/**
 * The notice of the apps on the list of tournaments of the web: the apps, their links, and where to find them later.
 * Its cross hides it until the next visit, "Don't show again" for good. It waits for the notice of the AI translations.
 */
@Composable
fun AppsNotice() {
    val apps = LocalWebApps.current ?: return
    if (LocalLanguageController.current.showAiNotice || !apps.showsNotice) return
    AppsNoticeDialog(device = apps.device, onClose = apps::closeNotice)
}

/**
 * The published version under the title of the notice of the apps when every app has the same one, once and not over
 * every button (Ernesto, 15-dic-2026). With different ones each button has its own under its name
 * ([LocalVersionsAsSubtitle]). A tap copies the version. Nothing while they are not known.
 */
@Composable
internal fun AppVersionsUnderTitle(versions: Map<AppPlatform, String>) {
    val version = versionGroups(versions).singleOrNull()?.first ?: return
    CopyableText(
        text = stringResource(Res.string.apps_version, version),
        value = version,
        kind = CopiedValue.APP_VERSION,
        modifier = Modifier.padding(top = MtsTheme.spacing.xs),
        style = MaterialTheme.typography.labelSmall.copy(textAlign = TextAlign.Center),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * The version of an app under its name, short ("v1.0.725") so it fits in half a row of a phone: in the notice when the
 * apps have different ones.
 */
internal fun versionShort(version: String): String = "v$version"

/** [versionShort] under the name of the app of the device in the notice. A tap copies it. */
@Composable
internal fun VersionSubtitle(version: String) {
    CopyableText(
        text = versionShort(version),
        value = version,
        kind = CopiedValue.APP_VERSION,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** The different versions of the apps, each with its apps in the order of [AppPlatform]. */
internal fun versionGroups(versions: Map<AppPlatform, String>): List<Pair<String, List<AppPlatform>>> = AppPlatform.entries
    .filter { versions[it] != null }
    .groupBy { versions.getValue(it) }
    .map { (version, platforms) -> version to platforms }
