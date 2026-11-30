package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneIphone
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryAppPlatform
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryAppsAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryAppsSpot
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryLink
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.AppTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogPadding
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.ScrollableColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.components.buttonCaps
import com.etologic.mahjongtournamentsuite.presentation.language.LocalLanguageController
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberOpenLink
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.ic_platform_android
import mahjongtournamentsuite.playerapp.generated.resources.ic_platform_apple
import mahjongtournamentsuite.playerapp.generated.resources.ic_platform_iphone
import mahjongtournamentsuite.playerapp.generated.resources.ic_platform_linux
import mahjongtournamentsuite.playerapp.generated.resources.ic_platform_windows
import mahjongtournamentsuite.playerapp.generated.resources.apps_android_detail
import mahjongtournamentsuite.playerapp.generated.resources.apps_download
import mahjongtournamentsuite.playerapp.generated.resources.apps_go_to_store
import mahjongtournamentsuite.playerapp.generated.resources.apps_ios
import mahjongtournamentsuite.playerapp.generated.resources.apps_ios_detail
import mahjongtournamentsuite.playerapp.generated.resources.apps_linux_detail
import mahjongtournamentsuite.playerapp.generated.resources.apps_mac_detail
import mahjongtournamentsuite.playerapp.generated.resources.apps_mac_intel_detail
import mahjongtournamentsuite.playerapp.generated.resources.apps_notice_close
import mahjongtournamentsuite.playerapp.generated.resources.apps_notice_later
import mahjongtournamentsuite.playerapp.generated.resources.apps_notice_never
import mahjongtournamentsuite.playerapp.generated.resources.apps_notice_title
import mahjongtournamentsuite.playerapp.generated.resources.apps_other_systems
import mahjongtournamentsuite.playerapp.generated.resources.apps_soon
import mahjongtournamentsuite.playerapp.generated.resources.apps_version
import mahjongtournamentsuite.playerapp.generated.resources.apps_title
import mahjongtournamentsuite.playerapp.generated.resources.apps_windows_detail
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The page of the apps, `/download` on the web. */
@Serializable
data object AppsRoute

/** The systems that have an app of MTS. */
enum class AppPlatform {
    ANDROID,
    IOS,
    MACOS,
    WINDOWS,
    LINUX,
}

/**
 * Where each app is downloaded. A null address shows "Coming soon": set it when the app is out (docs/desktop-release.md).
 * The desktop installers keep the same name in every GitHub release, so the link of the latest release finds them.
 */
object AppDownloads {
    private const val LATEST_RELEASE = "https://github.com/ernestovega/MahjongTournamentSuite_KMP/releases/latest/download/"

    /** Google Play: in production since 26-nov-2026. */
    val android: String? = "https://play.google.com/store/apps/details?id=com.etologic.mahjongtournamentsuite"

    /** The App Store. Null until Apple publishes the app. */
    val ios: String? = null

    /** The desktop installers: the release `desktop-v1.0.535` of 28-nov-2026 was the first one. */
    val desktop: Boolean = true

    /**
     * The DMG for Intel Macs. False until a `desktop-v*` release has [MAC_INTEL_FILE]: Publish · Desktop builds it since
     * 29-nov-2026 (desktop 1.0.535 had only Apple silicon).
     */
    val macIntel: Boolean = false

    /** The DMG for Intel Macs, or null while no release has it. */
    val macIntelUrl: String? get() = LATEST_RELEASE.takeIf { desktop && macIntel }?.plus(MAC_INTEL_FILE)

    fun url(platform: AppPlatform): String? = when (platform) {
        AppPlatform.ANDROID -> android
        AppPlatform.IOS -> ios
        AppPlatform.MACOS -> LATEST_RELEASE.takeIf { desktop }?.plus(MAC_FILE)
        AppPlatform.WINDOWS -> LATEST_RELEASE.takeIf { desktop }?.plus(WINDOWS_FILE)
        AppPlatform.LINUX -> LATEST_RELEASE.takeIf { desktop }?.plus(LINUX_FILE)
    }

    /** True when at least one app can be downloaded. Until then the web does not show the notice of the apps. */
    val anyAvailable: Boolean get() = AppPlatform.entries.any { url(it) != null }

    // The names of the files in the release. .github/workflows/desktop.yml gives them.
    const val MAC_FILE = "MTS-macos-arm64.dmg"
    const val MAC_INTEL_FILE = "MTS-macos-x64.dmg"
    const val WINDOWS_FILE = "MTS-windows-x64.msi"
    const val LINUX_FILE = "mts_amd64.deb"

    /**
     * The tags of the published versions: `Publish · Desktop` tags `desktop-v<version>` with its release, and the
     * Google Play job of `Deploy · Production` tags `android-v<version>` once the app is on Google Play.
     */
    const val DESKTOP_TAG = "desktop-v"
    const val ANDROID_TAG = "android-v"

    /** The tags of the repository that start with a prefix, read without a token (GitHub allows it from browsers). */
    fun tagsUrl(prefix: String): String = "https://api.github.com/repos/ernestovega/MahjongTournamentSuite_KMP/git/matching-refs/tags/$prefix"
}

/**
 * The newest version in an answer of the GitHub API `git/matching-refs/tags/<prefix>`, such as `1.0.535` for the tag
 * `desktop-v1.0.535`. Null when the answer has no tag with a version of numbers.
 */
internal fun newestTagVersion(json: String?, prefix: String): String? = runCatching { Json.parseToJsonElement(json.orEmpty()).jsonArray }
    .getOrNull()
    .orEmpty()
    .mapNotNull { ((it as? JsonObject)?.get("ref") as? JsonPrimitive)?.contentOrNull?.removePrefix("refs/tags/") }
    .filter { it.startsWith(prefix) }
    .map { it.removePrefix(prefix) }
    .filter { version -> version.split('.').all { part -> part.isNotEmpty() && part.all(Char::isDigit) } }
    .maxWithOrNull(::compareVersions)

private fun compareVersions(a: String, b: String): Int {
    val left = a.split('.').map { it.toInt() }
    val right = b.split('.').map { it.toInt() }
    for (i in 0 until maxOf(left.size, right.size)) {
        val diff = left.getOrElse(i) { 0 }.compareTo(right.getOrElse(i) { 0 })
        if (diff != 0) return diff
    }
    return 0
}

/** The published version of each app, from the answers of [AppDownloads.tagsUrl] for the Android and desktop tags. */
internal fun publishedVersions(androidTags: String?, desktopTags: String?): Map<AppPlatform, String> = buildMap {
    newestTagVersion(androidTags, AppDownloads.ANDROID_TAG)?.let { put(AppPlatform.ANDROID, it) }
    newestTagVersion(desktopTags, AppDownloads.DESKTOP_TAG)?.let { version ->
        listOf(AppPlatform.MACOS, AppPlatform.WINDOWS, AppPlatform.LINUX).forEach { put(it, version) }
    }
}

/**
 * The web tells the player app about the apps: the system of the browser, and whether the person hid the notice of the
 * apps. Only the web has it ([LocalWebApps]): the apps themselves do not offer the apps.
 */
class WebApps(
    /** The system of the browser, which the page of the apps shows first. Null when it is not known. */
    val device: AppPlatform?,
    private val noticeHidden: () -> Boolean,
    private val hideNotice: () -> Unit,
    /** Reads the published version of each app ([publishedVersions]). An app that it leaves out shows no version. */
    private val loadVersions: suspend () -> Map<AppPlatform, String> = { emptyMap() },
) {
    /** True after the notice closed in this page load: it shows again on the next visit. */
    private var closedThisLoad by mutableStateOf(false)

    /** The published version of each app. Empty until [loadVersionsOnce] reads them. */
    var versions: Map<AppPlatform, String> by mutableStateOf(emptyMap())
        private set

    private var versionsRequested = false

    /** Reads the versions the first time that the apps show in this page load. A failure leaves the versions out. */
    suspend fun loadVersionsOnce() {
        if (versionsRequested) return
        versionsRequested = true
        versions = runCatching { loadVersions() }.getOrDefault(emptyMap())
    }

    val showsNotice: Boolean get() = !closedThisLoad && AppDownloads.anyAvailable && !noticeHidden()

    /**
     * True while the dialog of the apps that "Get the app" opens shows (Ernesto, 30-nov-2026): the button of the More
     * menu and of the sign-in opens the dialog, never the page, which only `/download` opens.
     */
    var dialogOpen: Boolean by mutableStateOf(false)
        private set

    fun openDialog() {
        dialogOpen = true
    }

    fun closeDialog() {
        dialogOpen = false
    }

    fun closeNotice(forever: Boolean) {
        closedThisLoad = true
        if (forever) hideNotice()
    }
}

/** The apps of the web. Null in the apps. */
val LocalWebApps = staticCompositionLocalOf<WebApps?> { null }

/** The word of `apps` for the app behind [url], or null for an address that is none of them. */
internal fun appDownloadKind(url: String, macIntelUrl: String?): String? = when (url) {
    macIntelUrl -> TelemetryAppPlatform.MAC_INTEL
    else -> AppPlatform.entries.firstOrNull { AppDownloads.url(it) == url }?.let {
        when (it) {
            AppPlatform.ANDROID -> TelemetryAppPlatform.ANDROID
            AppPlatform.IOS -> TelemetryAppPlatform.IOS
            AppPlatform.MACOS -> TelemetryAppPlatform.MAC
            AppPlatform.WINDOWS -> TelemetryAppPlatform.WINDOWS
            AppPlatform.LINUX -> TelemetryAppPlatform.LINUX
        }
    }
}

/** The order of the page: the system of the browser first. */
internal fun appsInOrder(device: AppPlatform?): List<AppPlatform> = AppPlatform.entries.sortedBy { if (it == device) -1 else it.ordinal }

/**
 * The system of a browser from its user agent. iPadOS says it is a Mac, so a Mac with a touch screen is an iPad.
 */
fun appPlatformOfUserAgent(userAgent: String, touchPoints: Int = 0): AppPlatform? {
    val agent = userAgent.lowercase()
    return when {
        "android" in agent -> AppPlatform.ANDROID
        "iphone" in agent || "ipad" in agent || "ipod" in agent -> AppPlatform.IOS
        "macintosh" in agent || "mac os x" in agent -> if (touchPoints > 1) AppPlatform.IOS else AppPlatform.MACOS
        "windows" in agent -> AppPlatform.WINDOWS
        "cros" in agent -> null
        "linux" in agent -> AppPlatform.LINUX
        else -> null
    }
}

/** The logo of each system (Ernesto, 29-nov-2026): an iPhone for iPhone and iPad (30-nov), Apple for Mac, Tux for Linux. */
private val AppPlatform.icon: DrawableResource
    get() = when (this) {
        AppPlatform.ANDROID -> Res.drawable.ic_platform_android
        AppPlatform.IOS -> Res.drawable.ic_platform_iphone
        AppPlatform.MACOS -> Res.drawable.ic_platform_apple
        AppPlatform.WINDOWS -> Res.drawable.ic_platform_windows
        AppPlatform.LINUX -> Res.drawable.ic_platform_linux
    }

/** The names of the systems are brands: the same in every language, except iPhone and iPad. */
@Composable
private fun AppPlatform.title(): String = when (this) {
    AppPlatform.ANDROID -> "Android"
    AppPlatform.IOS -> stringResource(Res.string.apps_ios)
    AppPlatform.MACOS -> "Mac"
    AppPlatform.WINDOWS -> "Windows"
    AppPlatform.LINUX -> "Linux"
}

private val AppPlatform.detail: StringResource
    get() = when (this) {
        AppPlatform.ANDROID -> Res.string.apps_android_detail
        AppPlatform.IOS -> Res.string.apps_ios_detail
        AppPlatform.MACOS -> Res.string.apps_mac_detail
        AppPlatform.WINDOWS -> Res.string.apps_windows_detail
        AppPlatform.LINUX -> Res.string.apps_linux_detail
    }

/**
 * The store of an app, or null for an installer that the web downloads. The Mac goes here too once it is on the
 * App Store; for now it is a DMG.
 */
internal val AppPlatform.store: String?
    get() = when (this) {
        AppPlatform.ANDROID -> "Google Play"
        AppPlatform.IOS -> "App Store"
        AppPlatform.MACOS, AppPlatform.WINDOWS, AppPlatform.LINUX -> null
    }

/** "Go to Google Play" for an app of a store, "Download" for an installer. */
@Composable
private fun AppPlatform.buttonText(): String = store?.let { stringResource(Res.string.apps_go_to_store, it) } ?: stringResource(Res.string.apps_download)

/**
 * One download of an app: the line that says which one it is, where its button goes (null: "Coming soon") and, once
 * it is out, its published version, which goes over the button (Ernesto, 30-nov-2026).
 */
private class AppOption(val detail: String, url: String?, val buttonText: String, version: String?) {
    val url: String? = url
    val version: String? = version?.takeIf { url != null }
}

/**
 * The downloads of an app. The Mac has two in its block, each on its own line with its own button (Ernesto,
 * 30-nov-2026): Apple silicon and Intel.
 */
@Composable
private fun AppPlatform.options(version: String?, macIntelUrl: String?): List<AppOption> {
    val url = AppDownloads.url(this)
    val main = AppOption(stringResource(detail), url, buttonText(), version)
    if (this != AppPlatform.MACOS) return listOf(main)
    return listOf(main, AppOption(stringResource(Res.string.apps_mac_intel_detail), macIntelUrl, buttonText(), version))
}

/** The big button of an app at the top: filled, or a disabled "Coming soon". */
@Composable
private fun FeaturedButton(option: AppOption, onOpen: (String) -> Unit, modifier: Modifier = Modifier.widthIn(min = 220.dp).heightIn(min = 52.dp)) {
    val url = option.url
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AppVersion(option)
        if (url == null) {
            ComingSoon(featured = true)
        } else {
            DebouncedButton(onClick = { onOpen(url) }, modifier = modifier) { ButtonText(option.buttonText) }
        }
    }
}

/** The published version of a download, small, over its button. Nothing while it is not known. */
@Composable
private fun AppVersion(option: AppOption) {
    val version = option.version ?: return
    Text(
        stringResource(Res.string.apps_version, version),
        modifier = Modifier.padding(bottom = MtsTheme.spacing.xs),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** "Coming soon": the button of an app that is not out yet, disabled (Ernesto, 29-nov-2026). */
@Composable
private fun ComingSoon(featured: Boolean = false) {
    val text = stringResource(Res.string.apps_soon)
    if (featured) {
        DebouncedButton(
            onClick = {},
            enabled = false,
            modifier = Modifier.widthIn(min = 220.dp).heightIn(min = 52.dp),
        ) { ButtonText(text) }
    } else {
        // Disabled, but with the border of the other buttons, so it reads as a button (Ernesto, 30-nov-2026).
        DebouncedOutlinedButton(onClick = {}, enabled = false, border = ButtonDefaults.outlinedButtonBorder(enabled = true)) {
            ButtonText(text)
        }
    }
}

/**
 * The app of the device of the browser, first and big: a large icon, the system, the detail, and the main button
 * centered under them.
 */
@Composable
private fun FeaturedApp(platform: AppPlatform, version: String?, macIntelUrl: String?, onOpen: (String) -> Unit) {
    if (LocalCompactApps.current) {
        CompactFeaturedApp(platform, version, macIntelUrl, onOpen)
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = MtsTheme.spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
    ) {
        Icon(painterResource(platform.icon), contentDescription = null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Text(platform.title(), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        platform.options(version, macIntelUrl).forEachIndexed { index, option ->
            Text(
                option.detail,
                modifier = Modifier.padding(top = if (index > 0) MtsTheme.spacing.md else 0.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Box(Modifier.padding(top = MtsTheme.spacing.sm)) { FeaturedButton(option, onOpen) }
        }
    }
}

/**
 * [FeaturedApp] in the notice of the apps, where the height is scarce (Ernesto, 29-nov-2026): the icon beside the
 * system and the detail, and the button centered under them.
 */
@Composable
private fun CompactFeaturedApp(platform: AppPlatform, version: String?, macIntelUrl: String?, onOpen: (String) -> Unit) {
    val options = platform.options(version, macIntelUrl)
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = MtsTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
            Icon(painterResource(platform.icon), contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(platform.title(), style = MaterialTheme.typography.titleLarge)
                // One download: its line beside the icon. More (the Mac): each line over its own button.
                if (options.size == 1) {
                    Text(options[0].detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        options.forEach { option ->
            if (options.size > 1) {
                Text(option.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            FeaturedButton(option, onOpen, Modifier.widthIn(min = 220.dp))
        }
    }
}

/** True inside the notice of the apps: [FeaturedApp] takes less height there. */
private val LocalCompactApps = staticCompositionLocalOf { false }

/**
 * One of the other apps: its icon, the system, where it comes from, and its button (a disabled "Coming soon" while it is not out). The button goes
 * at the right when its text leaves [AppTextMinWidth] for the name of the system, and under the name when it does not:
 * a long button ("HERUNTERLADEN", "ALLER SUR GOOGLE PLAY") cut "Android" and "Windows" in pieces on a phone (29-nov).
 */
@Composable
private fun AppRow(platform: AppPlatform, version: String?, macIntelUrl: String?, onOpen: (String) -> Unit) {
    val options = platform.options(version, macIntelUrl)
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
    val density = LocalDensity.current
    val soon = stringResource(Res.string.apps_soon)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val actionWidth = options.maxOf { option ->
            val actionText = buttonCaps(if (option.url == null) soon else option.buttonText)
            with(density) { measurer.measure(actionText, labelStyle).size.width.toDp() }
        } + AppButtonPadding
        // On a phone every button goes under its text, all alike (Ernesto, 29-nov-2026); on wider windows beside it,
        // unless a long text leaves no room.
        val besideTheName = !MtsTheme.windowWidth.isCompact &&
            maxWidth - AppIconSize - MtsTheme.spacing.md * 2 - actionWidth >= AppTextMinWidth
        val single = options.size == 1
        // The version over the button: at the right with the button beside the name, at the left with it under.
        val action: @Composable (AppOption) -> Unit = { option ->
            val url = option.url
            Column(horizontalAlignment = if (besideTheName) Alignment.End else Alignment.Start) {
                AppVersion(option)
                if (url == null) ComingSoon() else DebouncedOutlinedButton(onClick = { onOpen(url) }) { ButtonText(option.buttonText) }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = MtsTheme.spacing.sm),
            verticalAlignment = if (single) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
        ) {
            Icon(painterResource(platform.icon), contentDescription = null, modifier = Modifier.size(AppIconSize), tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(platform.title(), style = MaterialTheme.typography.titleMedium)
                options.forEachIndexed { index, option ->
                    val detail: @Composable (Modifier) -> Unit = { modifier ->
                        Text(
                            option.detail,
                            modifier = modifier,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    when {
                        // The Mac on a wide window: each download on its own line, its button at the right.
                        !single && besideTheName -> Row(
                            modifier = Modifier.padding(top = if (index > 0) MtsTheme.spacing.sm else 0.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
                        ) {
                            detail(Modifier.weight(1f))
                            action(option)
                        }
                        else -> {
                            detail(Modifier.padding(top = if (index > 0) MtsTheme.spacing.sm else 0.dp))
                            if (!besideTheName) Box(Modifier.padding(top = MtsTheme.spacing.sm)) { action(option) }
                        }
                    }
                }
            }
            if (single && besideTheName) action(options[0])
        }
    }
}

/** The icon of a system in its row of the list of apps. */
private val AppIconSize = 32.dp

/** The padding of an outlined button around its text, both sides together, with a little more for safety. */
private val AppButtonPadding = 56.dp

/** The least width that the name of a system and the line under it need, so that no word is cut in pieces. */
private val AppTextMinWidth = 120.dp

/**
 * The apps. The one of the device of the browser goes first and big ([FeaturedApp]); the others follow, one per row,
 * under "Other systems". Without a known device every app is a row.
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
    val versions = apps?.versions.orEmpty()
    Column {
        if (device != null) {
            FeaturedApp(device, versions[device], macIntelUrl, onOpen = open(TelemetryAppsSpot.FEATURED))
            HorizontalDivider()
            Text(
                stringResource(Res.string.apps_other_systems),
                modifier = Modifier.padding(top = MtsTheme.spacing.md, bottom = MtsTheme.spacing.xs),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val openOther = open(TelemetryAppsSpot.OTHER)
        appsInOrder(device).filter { it != device }.forEachIndexed { index, platform ->
            if (index > 0) HorizontalDivider()
            AppRow(platform, version = versions[platform], macIntelUrl = macIntelUrl, onOpen = openOther)
        }
    }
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

/** The dialog of the apps that "Get the app" opens, over every screen. Close closes it; it has no "Don't show again". */
@Composable
fun AppsDialog() {
    val apps = LocalWebApps.current ?: return
    if (!apps.dialogOpen) return
    AppsNoticeDialog(device = apps.device, requested = true, onClose = { apps.closeDialog() })
}

/**
 * The notice of the apps on the list of tournaments of the web: the apps, their links, and where to find them later.
 * Close hides it until the next visit, "Don't show again" for good. It waits for the notice of the AI translations.
 */
@Composable
fun AppsNotice() {
    val apps = LocalWebApps.current ?: return
    if (LocalLanguageController.current.showAiNotice || !apps.showsNotice) return
    AppsNoticeDialog(device = apps.device, onClose = apps::closeNotice)
}

/**
 * The dialog of [AppsNotice] and of [AppsDialog]. [onClose] gets true for "Don't show again". [requested] is true when
 * "Get the app" opened it: then it has only Close, without "Don't show again" or where to find the apps later.
 */
@Composable
internal fun AppsNoticeDialog(device: AppPlatform?, requested: Boolean = false, onClose: (forever: Boolean) -> Unit) {
    val telemetry = LocalTelemetry.current
    val close = { forever: Boolean ->
        if (!requested) {
            val action = if (forever) TelemetryAppsAction.NOTICE_HIDDEN else TelemetryAppsAction.NOTICE_CLOSED
            telemetry.event(TelemetryEvent.APPS, mapOf(TelemetryParam.ACTION to action))
        }
        onClose(forever)
    }
    TrackedDialog(if (requested) "Apps" else "AppsNotice") {
        AlertDialog(
            onDismissRequest = { close(false) },
            title = { MtsDialogTitle(stringResource(Res.string.apps_notice_title)) },
            text = {
                ScrollableColumnWithScrollbar(
                    inDialog = true,
                    state = rememberScrollState(),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp),
                    verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
                ) {
                    CompositionLocalProvider(LocalCompactApps provides true) { AppList(device) }
                    // The buttons scroll with the apps (Ernesto, 29-nov-2026), so the list has the whole dialog.
                    MtsDialogButtons {
                        DebouncedButton(onClick = { close(false) }) { ButtonText(stringResource(Res.string.apps_notice_close)) }
                        if (!requested) {
                            AppTextButton(onClick = { close(true) }) { ButtonText(stringResource(Res.string.apps_notice_never)) }
                        }
                    }
                    if (!requested) {
                        Text(
                            stringResource(Res.string.apps_notice_later),
                            // The padding of the dialog, inside the scroll: its fading edge reaches the bottom edge.
                            modifier = Modifier.fillMaxWidth().padding(bottom = MtsDialogPadding),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}
