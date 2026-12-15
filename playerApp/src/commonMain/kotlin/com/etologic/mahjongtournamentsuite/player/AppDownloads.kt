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
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import mahjongtournamentsuite.playerapp.generated.resources.Res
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
import mahjongtournamentsuite.playerapp.generated.resources.apps_soon
import mahjongtournamentsuite.playerapp.generated.resources.apps_title
import mahjongtournamentsuite.playerapp.generated.resources.apps_version
import mahjongtournamentsuite.playerapp.generated.resources.apps_windows_detail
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
        option.detail,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

/** True inside the notice of the apps: [FeaturedApp] takes less height there. */
private val LocalCompactApps = staticCompositionLocalOf { false }

/**
 * True when the notice of the apps puts them two per row ([AppTileGrid]) and the Macs side by side: its width has room
 * for two at the size of the text ([TWO_COLUMNS_MIN_WIDTH] each). A phone at 100 % and a computer up to 200 % have it.
 */
private val LocalAppsInTwoColumns = staticCompositionLocalOf { false }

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
    /** True for half a row (the Macs): less padding around the icon and the text, so they fit on a phone. */
    narrow: Boolean = false,
) {
    val url = option.url
    Column(modifier = modifier.entrance(), horizontalAlignment = Alignment.CenterHorizontally) {
        option.version?.let {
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
            // Half a row: tall enough for a name in two lines, so both Macs keep the same height.
            modifier = Modifier.fillMaxWidth().heightIn(min = if (narrow) 72.dp else 0.dp),
            shape = ButtonDefaults.outlinedShape,
            // Like an outlined button: no fill, only the border, fainter while the app is not out.
            colors = CardDefaults.outlinedCardColors(containerColor = Color.Transparent, disabledContainerColor = Color.Transparent),
            border = CardDefaults.outlinedCardBorder(enabled = url != null),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = if (narrow) 72.dp else 0.dp).padding(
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
                    modifier = Modifier.size(28.dp),
                    tint = if (enabled) MaterialTheme.colorScheme.primary else onSurface.copy(alpha = 0.38f),
                )
                Column {
                    Text(platform.title(), style = MaterialTheme.typography.titleMedium)
                    Text(
                        option.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else onSurface.copy(alpha = 0.24f),
                    )
                }
            }
        }
    }
}

/**
 * The other apps, one button per row. The two Macs share theirs (Ernesto, 1-dec-2026). In the notice of the apps they go
 * two per row ([AppTileGrid]), so it fits without a scroll (Ernesto, 15-dic-2026).
 */
@Composable
private fun AppTiles(platforms: List<AppPlatform>, versions: Map<AppPlatform, String>, macIntelUrl: String?, onOpen: (String) -> Unit) {
    if (LocalCompactApps.current && LocalAppsInTwoColumns.current) {
        AppTileGrid(platforms, versions, macIntelUrl, onOpen)
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = MtsTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
    ) {
        platforms.forEach { platform ->
            val options = platform.options(versions[platform], macIntelUrl)
            if (options.size > 1 && bigLetters()) {
                // With big letters half a row breaks "Silicon" in two: the Macs go one under the other (UX review, 14-dic-2026).
                options.forEach { option -> AppTile(platform, option, onOpen) }
            } else if (options.size > 1) {
                // The buttons at the same height, also when only one of them has a version over it.
                Row(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md), verticalAlignment = Alignment.Bottom) {
                    options.forEach { option -> AppTile(platform, option, onOpen, Modifier.weight(1f), narrow = true) }
                }
            } else {
                options.forEach { option -> AppTile(platform, option, onOpen) }
            }
        }
    }
}

/**
 * The other apps of the notice two per row, as the two Macs: half a row each, in their order. The Macs keep their row
 * together; an app left alone at the end takes the whole row. Without room for two they go one per row ([AppTiles]).
 */
@Composable
private fun AppTileGrid(platforms: List<AppPlatform>, versions: Map<AppPlatform, String>, macIntelUrl: String?, onOpen: (String) -> Unit) {
    val rows = appTileRows(platforms.map { platform -> platform.options(versions[platform], macIntelUrl).map { platform to it } })
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = MtsTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
    ) {
        rows.forEach { row ->
            if (row.size == 1) {
                AppTile(row[0].first, row[0].second, onOpen)
            } else {
                // The buttons at the same height, also when only one of them has a version over it.
                Row(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md), verticalAlignment = Alignment.Bottom) {
                    row.forEach { (platform, option) -> AppTile(platform, option, onOpen, Modifier.weight(1f), narrow = true) }
                }
            }
        }
    }
}

/**
 * The rows of [AppTileGrid]: the downloads of an app with more than one (the Macs) share a row; the others pair up in
 * their order, and the last one alone takes a row.
 */
internal fun <T> appTileRows(apps: List<List<T>>): List<List<T>> {
    val rows = mutableListOf<List<T>>()
    var waiting: T? = null
    apps.forEach { downloads ->
        when {
            downloads.size > 1 -> downloads.chunked(2).forEach { rows += it }
            waiting == null -> waiting = downloads.firstOrNull()
            else -> {
                rows += listOf(waiting, downloads.first())
                waiting = null
            }
        }
    }
    waiting?.let { rows += listOf(it) }
    return rows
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
    // In the notice the versions go once under its title ([AppVersionsUnderTitle]), not over every button (Ernesto, 15-dic-2026).
    val versions = if (LocalCompactApps.current) emptyMap() else apps?.versions.orEmpty()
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
            val versionUnder = firstTilesHaveVersion(device, versions, macIntelUrl, twoPerRow = compact && LocalAppsInTwoColumns.current)
            MtsSectionDivider(
                Modifier.padding(
                    top = MtsTheme.spacing.lg + if (compact) 0.dp else MtsTheme.spacing.xs,
                    bottom = MtsTheme.spacing.lg + if (compact && !versionUnder) MtsTheme.spacing.xs else 0.dp,
                ),
            )
        }
        val openOther = open(TelemetryAppsSpot.OTHER)
        AppTiles(appsInOrder(device).filter { it != device }, versions, macIntelUrl, onOpen = openOther)
    }
}

/**
 * True when a tile of the first row under the line has its version over it: the row starts with that text, not with the
 * border of a tile. [twoPerRow] follows [AppTileGrid]; one per row, the first download of the first app.
 */
internal fun firstTilesHaveVersion(device: AppPlatform?, versions: Map<AppPlatform, String>, macIntelUrl: String?, twoPerRow: Boolean): Boolean {
    val others = appsInOrder(device).filter { it != device }.map { platform ->
        val version = versions[platform] != null
        val urls = if (platform == AppPlatform.MACOS) listOf(AppDownloads.url(platform), macIntelUrl) else listOf(AppDownloads.url(platform))
        urls.map { version && it != null }
    }
    val firstRow = if (twoPerRow) appTileRows(others).firstOrNull() else others.firstOrNull()?.take(1)
    return firstRow.orEmpty().any { it }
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
 * The published versions under the title of the notice of the apps, once and not over every button (Ernesto,
 * 15-dic-2026): one line when every app has the same, else one line per version with the apps that have it, such as
 * "Android 1.0.725" and "Mac, Windows, Linux 1.0.692". A tap copies the version. Nothing while they are not known.
 */
@Composable
private fun AppVersionsUnderTitle(versions: Map<AppPlatform, String>) {
    val groups = versionGroups(versions)
    if (groups.isEmpty()) return
    Column(Modifier.padding(top = MtsTheme.spacing.xs), horizontalAlignment = Alignment.CenterHorizontally) {
        groups.forEach { (version, platforms) ->
            val text = if (groups.size == 1) {
                stringResource(Res.string.apps_version, version)
            } else {
                platforms.map { it.title() }.joinToString(", ") + " " + version
            }
            CopyableText(
                text = text,
                value = version,
                kind = CopiedValue.APP_VERSION,
                style = MaterialTheme.typography.labelSmall.copy(textAlign = TextAlign.Center),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The versions of [AppVersionsUnderTitle], each with its apps in the order of [AppPlatform]. */
internal fun versionGroups(versions: Map<AppPlatform, String>): List<Pair<String, List<AppPlatform>>> = AppPlatform.entries.filter { versions[it] != null }.groupBy { versions.getValue(it) }.map { (version, platforms) -> version to platforms }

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
            title = {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    MtsDialogTitle(stringResource(Res.string.apps_notice_title), Modifier.fillMaxWidth())
                    AppVersionsUnderTitle(LocalWebApps.current?.versions.orEmpty())
                }
            },
            text = {
                ScrollableColumnWithScrollbar(
                    inDialog = true,
                    state = rememberScrollState(),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp),
                    verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
                ) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val twoColumns = maxWidth >= TWO_COLUMNS_MIN_WIDTH * 2 * LocalDensity.current.fontScale
                        CompositionLocalProvider(LocalCompactApps provides true, LocalAppsInTwoColumns provides twoColumns) { AppList(device) }
                    }
                    // The buttons scroll with the apps (Ernesto, 29-nov-2026), so the list has the whole dialog.
                    // With only Close, the padding of the dialog goes under it, inside the scroll (Ernesto, 14-dic-2026: it
                    // touched the bottom edge); with "Don't show again", under the text that follows.
                    MtsDialogButtons(Modifier.padding(bottom = if (requested) MtsDialogPadding else 0.dp)) {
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
