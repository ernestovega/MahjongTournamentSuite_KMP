package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryAppPlatform
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryAppsAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryAppsSpot
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryLink
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.AppTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.CopiedValue
import com.etologic.mahjongtournamentsuite.presentation.components.CopyableText
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogPadding
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSectionDivider
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.ScrollableColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.language.LocalLanguageController
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberOpenLink
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.apps_download
import mahjongtournamentsuite.playerapp.generated.resources.apps_go_to_store
import mahjongtournamentsuite.playerapp.generated.resources.apps_mac_detail
import mahjongtournamentsuite.playerapp.generated.resources.apps_mac_intel_detail
import mahjongtournamentsuite.playerapp.generated.resources.apps_notice_later
import mahjongtournamentsuite.playerapp.generated.resources.apps_notice_never
import mahjongtournamentsuite.playerapp.generated.resources.apps_notice_title
import mahjongtournamentsuite.playerapp.generated.resources.apps_soon
import mahjongtournamentsuite.playerapp.generated.resources.apps_title
import mahjongtournamentsuite.playerapp.generated.resources.apps_version
import mahjongtournamentsuite.playerapp.generated.resources.ic_platform_android
import mahjongtournamentsuite.playerapp.generated.resources.ic_platform_apple
import mahjongtournamentsuite.playerapp.generated.resources.ic_platform_iphone
import mahjongtournamentsuite.playerapp.generated.resources.ic_platform_linux
import mahjongtournamentsuite.playerapp.generated.resources.ic_platform_windows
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
     * The DMG for Intel Macs: Publish · Desktop builds it since 29-nov-2026, and every release since desktop 1.0.686
     * (13-dic-2026) has it (1.0.535 had only Apple silicon).
     */
    val macIntel: Boolean = true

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

/** The names of the systems are brands: the same in every language. */
private fun AppPlatform.title(): String = when (this) {
    AppPlatform.ANDROID -> "Android"
    // «iOS», not «iPhone and iPad», so it fits in one line (Ernesto, 15-dic-2026).
    AppPlatform.IOS -> "iOS"
    AppPlatform.MACOS -> "Mac"
    AppPlatform.WINDOWS -> "Windows"
    AppPlatform.LINUX -> "Linux"
}

/**
 * The line under the name of an app: only the Mac has one, Apple Silicon (and Intel for its second download), to tell
 * them apart. The others show only their name (Ernesto, 15-dic-2026: simpler).
 */
private val AppPlatform.detail: StringResource?
    get() = if (this == AppPlatform.MACOS) Res.string.apps_mac_detail else null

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
private class AppOption(val detail: String?, url: String?, val buttonText: String, version: String?) {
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
    val main = AppOption(detail?.let { stringResource(it) }, url, buttonText(), version)
    if (this != AppPlatform.MACOS) return listOf(main)
    return listOf(main, AppOption(stringResource(Res.string.apps_mac_intel_detail), macIntelUrl, buttonText(), version))
}

/** The big button of an app at the top: filled, or a disabled "Coming soon". */
@Composable
private fun FeaturedButton(
    option: AppOption,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier.widthIn(min = 220.dp).heightIn(min = 52.dp),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
) {
    val url = option.url
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AppVersion(option)
        if (url == null) {
            ComingSoon()
        } else {
            DebouncedButton(onClick = { onOpen(url) }, modifier = modifier, contentPadding = contentPadding) { ButtonText(option.buttonText) }
        }
    }
}

/** The published version of a download, small, over its button. Nothing while it is not known. */
@Composable
private fun AppVersion(option: AppOption) {
    if (LocalVersionsAsSubtitle.current) return
    val version = option.version ?: return
    // A tap copies the version (Ernesto, 2026-12-01).
    CopyableText(
        text = stringResource(Res.string.apps_version, version),
        value = version,
        kind = CopiedValue.APP_VERSION,
        modifier = Modifier.padding(bottom = MtsTheme.spacing.xs),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** "Coming soon": the big button of an app that is not out yet, disabled (Ernesto, 29-nov-2026). */
@Composable
private fun ComingSoon() {
    DebouncedButton(
        onClick = {},
        enabled = false,
        modifier = Modifier.widthIn(min = 220.dp).heightIn(min = 52.dp),
    ) { ButtonText(stringResource(Res.string.apps_soon)) }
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
        // Bottom sm like the compact one and the tiles: the line under it has the same space above and below.
        modifier = Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.md, bottom = MtsTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
    ) {
        Icon(painterResource(platform.icon), contentDescription = null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Text(platform.title(), style = MaterialTheme.typography.headlineSmall.holdingTitle(), textAlign = TextAlign.Center)
        platform.options(version, macIntelUrl).forEachIndexed { index, option ->
            option.detail?.let {
                Text(
                    it,
                    modifier = Modifier.padding(top = if (index > 0) MtsTheme.spacing.md else 0.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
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
            // Only the name (the Mac has a line over each of its buttons), and its version under it when the apps have
            // different ones.
            Column {
                Text(platform.title(), style = MaterialTheme.typography.titleLarge.holdingTitle())
                if (LocalVersionsAsSubtitle.current) version?.takeIf { AppDownloads.url(platform) != null }?.let { VersionSubtitle(it) }
            }
        }
        if (options.size > 1 && LocalAppsInTwoColumns.current) {
            // The Macs side by side, each line over its own button (Ernesto, 15-dic-2026: the whole notice fits without a
            // scroll on a computer). The buttons at the same height, also when only one of them has a version over it.
            // A button whose text does not fit in half the row (a long language) puts them one under the other.
            HalvesOrStack(Modifier.fillMaxWidth(), spacing = MtsTheme.spacing.md) {
                options.forEach { option ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        OptionDetail(option, Modifier.padding(bottom = MtsTheme.spacing.sm))
                        // Less padding at the sides than a lone button, so "Download" fits side by side on a phone.
                        FeaturedButton(
                            option,
                            onOpen,
                            Modifier.fillMaxWidth(),
                            PaddingValues(horizontal = MtsTheme.spacing.sm, vertical = ButtonDefaults.ContentPadding.calculateTopPadding()),
                        )
                    }
                }
            }
        } else {
            options.forEach { option ->
                if (options.size > 1) OptionDetail(option)
                FeaturedButton(option, onOpen, Modifier.widthIn(min = 220.dp))
            }
        }
    }
}

/**
 * Its children side by side, each the same share of the width and their bottoms in line, while each fits whole in its
 * share; one under the other, as wide as the row, when one does not.
 */
@Composable
private fun HalvesOrStack(modifier: Modifier, spacing: Dp, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val gap = spacing.roundToPx()
        val width = constraints.maxWidth
        val share = (width - gap * (measurables.size - 1)) / measurables.size.coerceAtLeast(1)
        val side = constraints.hasBoundedWidth && measurables.all { it.maxIntrinsicWidth(Constraints.Infinity) <= share }
        if (side) {
            val placeables = measurables.map { it.measure(Constraints.fixedWidth(share)) }
            val height = placeables.maxOf { it.height }
            layout(width, height) {
                placeables.forEachIndexed { index, placeable -> placeable.place(index * (share + gap), height - placeable.height) }
            }
        } else {
            val placeables = measurables.map { it.measure(Constraints(minWidth = width, maxWidth = width)) }
            layout(width, placeables.sumOf { it.height } + gap * (placeables.size - 1)) {
                var y = 0
                placeables.forEach { placeable ->
                    placeable.place(0, y)
                    y += placeable.height + gap
                }
            }
        }
    }
}

/** The line that says which download of an app it is, such as Apple Silicon or Intel, over its button. */
@Composable
private fun OptionDetail(option: AppOption, modifier: Modifier = Modifier) {
    Text(
        option.detail.orEmpty(),
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

/** True inside the notice of the apps: [FeaturedApp] takes less height there. */
private val LocalCompactApps = staticCompositionLocalOf { false }

/**
 * True when the notice of the apps puts them two per row ([AppTiles]) and the Macs side by side: its width has room
 * for two at the size of the text ([TWO_COLUMNS_MIN_WIDTH] each). A phone at 100 % and a computer up to 200 % have it.
 */
private val LocalAppsInTwoColumns = staticCompositionLocalOf { false }

/** True in the notice of the apps when they have different versions: each one goes under the name of its app. */
private val LocalVersionsAsSubtitle = staticCompositionLocalOf { false }

/** The width of one column of [LocalAppsInTwoColumns] at 100 %, which grows with the text. */
private val TWO_COLUMNS_MIN_WIDTH = 120.dp

/**
 * One download of the other apps as a long button across the row (Ernesto, 30-nov-2026): the icon at a side of the
 * system (and the kind of Mac) and where it comes from, centered in it. Its version goes over it; an app that is not
 * out yet only has the button disabled (Ernesto, 1-dec-2026).
 */
@Composable
private fun AppTile(
    platform: AppPlatform,
    option: AppOption,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    /** True for half a row: less padding around the icon and the text, so they fit on a phone. */
    narrow: Boolean = false,
) {
    val url = option.url
    val asSubtitle = LocalVersionsAsSubtitle.current
    Column(modifier = modifier.entrance(), horizontalAlignment = Alignment.CenterHorizontally) {
        option.version?.takeIf { !asSubtitle }?.let {
            CopyableText(
                text = stringResource(Res.string.apps_version, it),
                value = it,
                kind = CopiedValue.APP_VERSION,
                modifier = Modifier.padding(bottom = MtsTheme.spacing.xs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedCard(
            onClick = { url?.let(onOpen) },
            enabled = url != null,
            // Half a row: as tall as the other half, so both buttons of a row match.
            modifier = Modifier.fillMaxWidth().then(if (narrow) Modifier.weight(1f) else Modifier),
            shape = ButtonDefaults.outlinedShape,
            // Like an outlined button: no fill, only the border, fainter while the app is not out.
            colors = CardDefaults.outlinedCardColors(containerColor = Color.Transparent, disabledContainerColor = Color.Transparent),
            border = CardDefaults.outlinedCardBorder(enabled = url != null),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().then(if (narrow) Modifier.fillMaxHeight() else Modifier).padding(
                    horizontal = if (narrow) MtsTheme.spacing.sm else MtsTheme.spacing.lg,
                    vertical = MtsTheme.spacing.sm,
                ),
                horizontalArrangement = Arrangement.spacedBy(if (narrow) MtsTheme.spacing.sm else MtsTheme.spacing.md, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Disabled, everything fades: the store or installer even more than the name (Ernesto, 30-nov-2026).
                val enabled = url != null
                val onSurface = MaterialTheme.colorScheme.onSurface
                Icon(
                    painterResource(platform.icon),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp.withTextScale()),
                    tint = if (enabled) MaterialTheme.colorScheme.primary else onSurface.copy(alpha = 0.38f),
                )
                Column {
                    Text(platform.title(), style = MaterialTheme.typography.titleMedium)
                    // Plain text: the whole card is the button, a tap on the version also downloads.
                    if (asSubtitle) option.version?.let { Text(versionShort(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    option.detail?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else onSurface.copy(alpha = 0.24f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * The tile of an app among the others. The Mac has one tile for both of its downloads, which opens [MacDownloadDialog]
 * to choose Apple Silicon or Intel (Ernesto, 15-dic-2026: four buttons, all alike, with no line under their names).
 */
@Composable
private fun AppPlatform.tileOption(version: String?, macIntelUrl: String?): AppOption {
    val url = AppDownloads.url(this) ?: macIntelUrl.takeIf { this == AppPlatform.MACOS }
    return AppOption(null, url, buttonText(), version)
}

/**
 * The other apps, one button per row. In the notice of the apps they go two per row ([AppTiles]), so it fits without a
 * scroll (Ernesto, 15-dic-2026). [onMac] opens the choice of the Mac.
 */
@Composable
private fun AppTiles(
    platforms: List<AppPlatform>,
    versions: Map<AppPlatform, String>,
    macIntelUrl: String?,
    onOpen: (String) -> Unit,
    onMac: () -> Unit,
) {
    val tiles = platforms.map { platform -> platform to platform.tileOption(versions[platform], macIntelUrl) }
    val open = { platform: AppPlatform -> if (platform == AppPlatform.MACOS) { _: String -> onMac() } else onOpen }
    val twoPerRow = LocalCompactApps.current && LocalAppsInTwoColumns.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = MtsTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
    ) {
        tiles.chunked(if (twoPerRow) 2 else 1).forEach { row ->
            if (row.size == 1) {
                AppTile(row[0].first, row[0].second, open(row[0].first))
            } else {
                // Half a row each, both buttons as tall as the taller one.
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
                    row.forEach { (platform, option) -> AppTile(platform, option, open(platform), Modifier.weight(1f).fillMaxHeight(), narrow = true) }
                }
            }
        }
    }
}

/**
 * The choice of the Mac that its tile opens: Apple Silicon or Intel, each a button that downloads its DMG, and the cross
 * that closes it. A download that is not out yet has its button disabled.
 */
@Composable
private fun MacDownloadDialog(macIntelUrl: String?, onOpen: (String) -> Unit, onClose: () -> Unit) {
    val options = listOf(
        stringResource(Res.string.apps_mac_detail) to AppDownloads.url(AppPlatform.MACOS),
        stringResource(Res.string.apps_mac_intel_detail) to macIntelUrl,
    )
    TrackedDialog("AppsMac") {
        AlertDialog(
            onDismissRequest = onClose,
            title = { ClosableDialogTitle("Mac", onClose = onClose) },
            text = {
                ScrollableColumnWithScrollbar(
                    inDialog = true,
                    state = rememberScrollState(),
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = MtsDialogPadding),
                ) {
                    MtsDialogButtons {
                        options.forEach { (text, url) ->
                            // Both as wide as the big buttons of the apps.
                            DebouncedButton(onClick = { url?.let(onOpen) }, modifier = Modifier.widthIn(min = 220.dp), enabled = url != null) {
                                ButtonText(text)
                            }
                        }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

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
private fun AppVersionsUnderTitle(versions: Map<AppPlatform, String>) {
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
private fun VersionSubtitle(version: String) {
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

/**
 * The dialog of [AppsNotice] and of [AppsDialog]. [onClose] gets true for "Don't show again". [requested] is true when
 * "Get the app" opened it: then it has only its cross, without "Don't show again" or where to find the apps later.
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
            // The cross of the title closes it, with no Close button (Ernesto, 2026-12-15).
            title = {
                Column(Modifier.fillMaxWidth()) {
                    ClosableDialogTitle(onClose = { close(false) }) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            MtsDialogTitle(stringResource(Res.string.apps_notice_title), Modifier.fillMaxWidth())
                            AppVersionsUnderTitle(LocalWebApps.current?.versions.orEmpty())
                        }
                    }
                    // A line with its diamond under the title (Ernesto, 15-dic-2026). The space under it is the gap of the dialog and the top of the
                    // app of the device, whose name sits lower without its version under it, and over it the title ends with
                    // its letters or with the version under it: as SeparatorAudit measures it, these even it out.
                    val published = LocalWebApps.current?.versions.orEmpty()
                    val groups = versionGroups(published).size
                    val nameWithVersion = device != null && groups > 1 && published[device] != null && AppDownloads.url(device) != null
                    val extra = when {
                        groups == 1 -> 0.dp
                        nameWithVersion -> MtsTheme.spacing.xs
                        else -> MtsTheme.spacing.sm
                    }
                    MtsSectionDivider(Modifier.padding(top = MtsTheme.spacing.lg + extra))
                }
            },
            text = {
                ScrollableColumnWithScrollbar(
                    inDialog = true,
                    state = rememberScrollState(),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp),
                    verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
                    // The padding of the dialog goes under the end, inside the scroll: its fading edge reaches the bottom edge.
                    contentPadding = PaddingValues(bottom = MtsDialogPadding),
                ) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val twoColumns = maxWidth >= TWO_COLUMNS_MIN_WIDTH * 2 * LocalDensity.current.fontScale
                        CompositionLocalProvider(LocalCompactApps provides true, LocalAppsInTwoColumns provides twoColumns) { AppList(device) }
                    }
                    // "Don't show again" scrolls with the apps (Ernesto, 29-nov-2026), so the list has the whole dialog.
                    // "Get the app" opens it with no button at all.
                    if (!requested) {
                        MtsDialogButtons {
                            AppTextButton(onClick = { close(true) }) { ButtonText(stringResource(Res.string.apps_notice_never)) }
                        }
                        Text(
                            stringResource(Res.string.apps_notice_later),
                            modifier = Modifier.fillMaxWidth(),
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
