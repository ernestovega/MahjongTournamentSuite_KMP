package com.etologic.mahjongtournamentsuite.player

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppDownloadsTest {
    @Test
    fun findsTheSystemOfTheBrowser() {
        assertEquals(AppPlatform.ANDROID, appPlatformOfUserAgent("Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36"))
        assertEquals(AppPlatform.IOS, appPlatformOfUserAgent("Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 Version/18.1 Mobile/15E148 Safari/604.1"))
        assertEquals(AppPlatform.MACOS, appPlatformOfUserAgent("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 Version/18.1 Safari/605.1.15"))
        assertEquals(AppPlatform.WINDOWS, appPlatformOfUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0 Safari/537.36"))
        assertEquals(AppPlatform.LINUX, appPlatformOfUserAgent("Mozilla/5.0 (X11; Linux x86_64) Gecko/20100101 Firefox/133.0"))
        assertNull(appPlatformOfUserAgent("Mozilla/5.0 (X11; CrOS x86_64 14541.0.0) AppleWebKit/537.36 Chrome/131.0 Safari/537.36"))
        assertNull(appPlatformOfUserAgent("curl/8.5.0"), "an agent of no known system")
    }

    @Test
    fun anIpadThatSaysItIsAMacIsAnIpad() {
        val ipad = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 Version/18.1 Safari/605.1.15"
        assertEquals(AppPlatform.IOS, appPlatformOfUserAgent(ipad, touchPoints = 5))
    }

    @Test
    fun theSystemOfTheBrowserComesFirst() {
        assertEquals(
            listOf(AppPlatform.WINDOWS, AppPlatform.ANDROID, AppPlatform.IOS, AppPlatform.MACOS, AppPlatform.LINUX),
            appsInOrder(AppPlatform.WINDOWS),
        )
        assertEquals(AppPlatform.entries, appsInOrder(null))
    }

    @Test
    fun theDesktopLinksPointToTheFixedNamesOfTheLatestRelease() {
        assertTrue(AppDownloads.url(AppPlatform.MACOS)!!.endsWith("/releases/latest/download/MTS-macos-arm64.dmg"))
        assertTrue(AppDownloads.url(AppPlatform.WINDOWS)!!.endsWith("/releases/latest/download/MTS-windows-x64.msi"))
        assertTrue(AppDownloads.url(AppPlatform.LINUX)!!.endsWith("/releases/latest/download/mts_amd64.deb"))
    }

    @Test
    fun everySystemHasItsLinkOnceItIsPublished() {
        AppPlatform.entries.forEach { platform ->
            val url = AppDownloads.url(platform)
            when (platform) {
                AppPlatform.ANDROID -> assertEquals(AppDownloads.android, url)
                AppPlatform.IOS -> assertEquals(AppDownloads.ios, url)
                else -> assertEquals(AppDownloads.desktop, url != null)
            }
        }
        assertTrue(AppDownloads.anyAvailable, "the Android app is in Google Play")
    }

    @Test
    fun theNoticeOfTheAppsClosesForThisVisitOrForever() {
        var hidden = false
        var hides = 0
        val hide = {
            hides++
            hidden = true
        }
        val apps = WebApps(device = AppPlatform.ANDROID, noticeHidden = { hidden }, hideNotice = hide)
        assertTrue(apps.showsNotice)

        apps.closeNotice(forever = false)
        assertFalse(apps.showsNotice)
        assertEquals(0, hides)

        val again = WebApps(device = null, noticeHidden = { hidden }, hideNotice = hide)
        again.closeNotice(forever = true)
        assertEquals(1, hides)
        assertFalse(WebApps(device = null, noticeHidden = { hidden }, hideNotice = {}).showsNotice, "a hidden notice stays hidden")
    }

    @Test
    fun theNewestTagGivesTheVersion() {
        val json = """[
            {"ref": "refs/tags/desktop-v1.0.99", "object": {"sha": "a"}},
            {"ref": "refs/tags/desktop-v1.0.535"},
            {"ref": "refs/tags/desktop-v1.0.415"},
            {"ref": "refs/tags/desktop-vtest"},
            {"ref": "refs/tags/desktop-v1..2"},
            {"ref": "refs/tags/android-v2.0.0"},
            {"other": 1},
            "text"
        ]"""
        assertEquals("1.0.535", newestTagVersion(json, "desktop-v"))
        assertEquals("2.0.0", newestTagVersion(json, "android-v"))
        assertEquals("1.1", newestTagVersion("""[{"ref":"refs/tags/x1.0.9"},{"ref":"refs/tags/x1.1"}]""", "x"))
        assertEquals("1.0.1", newestTagVersion("""[{"ref":"refs/tags/x1.0"},{"ref":"refs/tags/x1.0.1"}]""", "x"))
        assertNull(newestTagVersion("[]", "desktop-v"))
        assertNull(newestTagVersion("""{"message": "Not Found"}""", "desktop-v"), "an error of GitHub")
        assertNull(newestTagVersion("not json", "desktop-v"))
        assertNull(newestTagVersion(null, "desktop-v"), "a failed request")
    }

    @Test
    fun theDesktopVersionGoesToTheThreeComputers() {
        val versions = publishedVersions(
            androidTags = """[{"ref": "refs/tags/android-v1.0.540"}]""",
            desktopTags = """[{"ref": "refs/tags/desktop-v1.0.535"}]""",
        )
        assertEquals(
            mapOf(
                AppPlatform.ANDROID to "1.0.540",
                AppPlatform.MACOS to "1.0.535",
                AppPlatform.WINDOWS to "1.0.535",
                AppPlatform.LINUX to "1.0.535",
            ),
            versions,
        )
        assertEquals(mapOf(AppPlatform.ANDROID to "1.0.540"), publishedVersions("""[{"ref": "refs/tags/android-v1.0.540"}]""", null))
        assertEquals(emptyMap(), publishedVersions(null, null))
    }

    @Test
    fun theVersionsLoadOnceAndAFailureLeavesThemOut() = runTest {
        var loads = 0
        val apps = WebApps(AppPlatform.ANDROID, { false }, {}, loadVersions = {
            loads++
            mapOf(AppPlatform.ANDROID to "1.0.540")
        })
        assertEquals(emptyMap(), apps.versions)
        apps.loadVersionsOnce()
        apps.loadVersionsOnce()
        assertEquals(1, loads)
        assertEquals(mapOf(AppPlatform.ANDROID to "1.0.540"), apps.versions)

        val failing = WebApps(null, { false }, {}, loadVersions = { error("offline") })
        failing.loadVersionsOnce()
        assertEquals(emptyMap(), failing.versions)
        assertEquals(emptyMap(), WebApps(null, { false }, {}).also { it.loadVersionsOnce() }.versions, "no loader, no versions")
    }

    /** The notice puts the other apps two per row: the Macs keep theirs, the others pair up, the last alone. */
    @Test
    fun theTilesOfTheNoticeGoTwoPerRow() {
        // A Mac browser: Android, iPhone, Windows, Linux.
        assertEquals(listOf(listOf("a", "i"), listOf("w", "l")), appTileRows(listOf(listOf("a"), listOf("i"), listOf("w"), listOf("l"))))
        // A Windows browser: Android, iPhone, the two Macs, Linux alone.
        assertEquals(
            listOf(listOf("a", "i"), listOf("m1", "m2"), listOf("l")),
            appTileRows(listOf(listOf("a"), listOf("i"), listOf("m1", "m2"), listOf("l"))),
        )
        // An Android browser: the Macs keep their row and iPhone waits for Windows.
        assertEquals(
            listOf(listOf("m1", "m2"), listOf("i", "w"), listOf("l")),
            appTileRows(listOf(listOf("i"), listOf("m1", "m2"), listOf("w"), listOf("l"))),
        )
        assertEquals(emptyList(), appTileRows(emptyList<List<String>>()))
    }

    /** The line over the other apps knows if their first row starts with a version or with the border of a tile. */
    @Test
    fun theFirstRowUnderTheLineStartsWithAVersionWhenItHasOne() {
        val all = mapOf(AppPlatform.ANDROID to "1", AppPlatform.MACOS to "2", AppPlatform.WINDOWS to "2", AppPlatform.LINUX to "2")
        // An Android browser, two per row: the Macs come first (iPhone waits for Windows) and have their version.
        assertTrue(firstTilesHaveVersion(AppPlatform.ANDROID, all, "intel", twoPerRow = true))
        // One per row: iPhone first, which is not out and has no version.
        assertEquals(AppDownloads.ios == null, !firstTilesHaveVersion(AppPlatform.ANDROID, all, "intel", twoPerRow = false))
        // Without the versions every row starts with a border.
        assertTrue(!firstTilesHaveVersion(AppPlatform.MACOS, emptyMap(), "intel", twoPerRow = true))
        assertTrue(firstTilesHaveVersion(AppPlatform.MACOS, all, "intel", twoPerRow = true))
    }

    /** The notice shows each version once, with the apps that have it. */
    @Test
    fun theVersionsGoOnceWithTheirApps() {
        val desktop = listOf(AppPlatform.MACOS, AppPlatform.WINDOWS, AppPlatform.LINUX)
        assertEquals(
            listOf("1.0.725" to listOf(AppPlatform.ANDROID), "1.0.692" to desktop),
            versionGroups(desktop.associateWith { "1.0.692" } + (AppPlatform.ANDROID to "1.0.725")),
        )
        assertEquals(listOf("1.0.7" to listOf(AppPlatform.ANDROID) + desktop), versionGroups((desktop + AppPlatform.ANDROID).associateWith { "1.0.7" }))
        assertEquals(emptyList(), versionGroups(emptyMap()))
    }
}
