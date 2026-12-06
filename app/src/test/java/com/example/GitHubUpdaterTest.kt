package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.example.common.AppSettingsStore
import com.example.common.ChangelogEntry
import com.example.common.GitHubApiParser
import com.example.common.GitHubBuildInfo
import com.example.common.VersionChangelog
import com.example.common.buildPendingUpdateInfo
import com.example.common.formatFriendlyChangelog
import com.example.common.formatStructuredChangelog
import com.example.common.isRemoteBuildNewer
import com.example.common.normalizeGithubRepo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GitHubUpdaterTest {

    @Before
    fun setUp() {
        AppSettingsStore.resetForTesting()
    }

    @Test
    fun testNormalizeGithubRepo() {
        assertEquals("kody/daily-boardgames", normalizeGithubRepo("kody/daily-boardgames"))
        assertEquals("kody/daily-boardgames", normalizeGithubRepo("https://github.com/kody/daily-boardgames"))
        assertEquals("kody/daily-boardgames", normalizeGithubRepo("https://github.com/kody/daily-boardgames.git"))
        assertEquals("kody/daily-boardgames", normalizeGithubRepo("github.com/kody/daily-boardgames/releases"))
        assertNull(normalizeGithubRepo(""))
        assertNull(normalizeGithubRepo("only-owner"))
        assertNull(normalizeGithubRepo("invalid repo/name"))
    }

    @Test
    fun testParseSemanticGitHubReleaseAndVersionComparison() {
        val json = """
            {
              "tag_name": "v3.1.0",
              "name": "Daily Boardgames v3.1.0",
              "body": "### What's New in v3.1.0\n- feat(nonogram): add 20x20 expert grid",
              "html_url": "https://github.com/kody/daily-boardgames/releases/tag/v3.1.0",
              "published_at": "2026-12-10T12:00:00Z",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "daily-boardgames.apk",
                  "browser_download_url": "https://github.com/kody/daily-boardgames/releases/download/v3.1.0/daily-boardgames.apk"
                }
              ]
            }
        """.trimIndent()

        val info = GitHubApiParser.parseRelease("kody/daily-boardgames", json)
        assertNotNull(info)
        requireNotNull(info)
        assertEquals(GitHubBuildInfo.Source.RELEASE, info.source)
        assertEquals(30100, info.versionCode)
        assertEquals("v3.1.0", info.tagOrVersion)
        assertEquals(
            "https://github.com/kody/daily-boardgames/releases/download/v3.1.0/daily-boardgames.apk",
            info.apkDownloadUrl
        )

        // Newer than 3.0.0
        assertTrue(
            isRemoteBuildNewer(
                remote = info,
                localVersionCode = 30000,
                localVersionName = "3.0.0"
            )
        )

        // Same version 3.1.0 -> up to date
        assertFalse(
            isRemoteBuildNewer(
                remote = info,
                localVersionCode = 30100,
                localVersionName = "3.1.0"
            )
        )

        // Newer local version 3.2.0 -> not an update
        assertFalse(
            isRemoteBuildNewer(
                remote = info,
                localVersionCode = 30200,
                localVersionName = "3.2.0"
            )
        )
    }

    @Test
    fun testParseSortedReleasesOrdersSemverAboveLegacyReleases() {
        val json = """
            [
              {
                "tag_name": "build-45",
                "name": "Daily Boardgames v2.45 (Build #45)",
                "body": "Legacy build release",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/build-45",
                "published_at": "2026-12-01T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              },
              {
                "tag_name": "v3.0.0",
                "name": "Daily Boardgames v3.0.0",
                "body": "### What's New in v3.0.0\n- Add Nonogram",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/v3.0.0",
                "published_at": "2026-12-06T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              }
            ]
        """.trimIndent()

        val sorted = GitHubApiParser.parseSortedReleases("kody/daily-boardgames", json)
        assertEquals(2, sorted.size)
        assertEquals("v3.0.0", sorted[0].tagOrVersion)
        assertEquals("v2.45", sorted[1].tagOrVersion)

        // Local 3.0.0 should be up to date
        assertNull(
            buildPendingUpdateInfo(
                builds = sorted,
                localVersionCode = 30000,
                localVersionName = "3.0.0"
            )
        )
    }

    @Test
    fun testFormatFriendlyChangelogCleansReleaseAndCommitMarkdown() {
        val releaseNotes = """
            ### What's New in v3.0.0
            - feat(settings): add dark mode toggle
            - fix: prevent OLED in light mode
            - improved landscape layout

            ---
            Build #7 • commit abc1234
        """.trimIndent()

        assertEquals(
            listOf(
                "New: Add dark mode toggle",
                "Fixed: Prevent OLED in light mode",
                "Improved landscape layout"
            ),
            formatFriendlyChangelog(releaseNotes)
        )
    }

    @Test
    fun testFormatStructuredChangelogPreservesIndentedReleaseSubBullets() {
        val releaseNotes = """
            ### What's New in v3.0.0
            - Optimize audio and haptic performance
              - Move SoundManager and HapticManager operations to dedicated background threads to prevent UI stutters.
            - Fix DailyStreakDialog clipping in landscape
        """.trimIndent()

        assertEquals(
            listOf(
                ChangelogEntry("Optimize audio and haptic performance", indentLevel = 0),
                ChangelogEntry(
                    "Move SoundManager and HapticManager operations to dedicated background threads to prevent UI stutters.",
                    indentLevel = 1
                ),
                ChangelogEntry("Fix DailyStreakDialog clipping in landscape", indentLevel = 0)
            ),
            formatStructuredChangelog(releaseNotes, isCommitMessage = false)
        )
    }

    @Test
    fun testBuildPendingUpdateInfoAggregatesChangelogsBetweenInstalledAndLatest() {
        val json = """
            [
              {
                "tag_name": "v3.1.0",
                "name": "Daily Boardgames v3.1.0",
                "body": "### What's New in v3.1.0\n- Indent changelog explanation bullets\n  - Update release notes layout",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/v3.1.0",
                "published_at": "2026-12-10T10:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "daily-boardgames.apk",
                    "browser_download_url": "https://github.com/kody/daily-boardgames/releases/download/v3.1.0/daily-boardgames.apk"
                  }
                ]
              },
              {
                "tag_name": "v3.0.1",
                "name": "Daily Boardgames v3.0.1",
                "body": "### What's New in v3.0.1\n- Optimize audio and haptic performance",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/v3.0.1",
                "published_at": "2026-12-08T09:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              },
              {
                "tag_name": "v3.0.0",
                "name": "Daily Boardgames v3.0.0",
                "body": "### What's New in v3.0.0\n- Initial Nonogram release",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/v3.0.0",
                "published_at": "2026-12-06T08:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              }
            ]
        """.trimIndent()

        val builds = GitHubApiParser.parseSortedReleases("kody/daily-boardgames", json)
        val pending = buildPendingUpdateInfo(
            builds = builds,
            localVersionCode = 30000,
            localVersionName = "3.0.0"
        )

        assertNotNull(pending)
        requireNotNull(pending)
        assertEquals("v3.1.0", pending.tagOrVersion)
        assertEquals(
            listOf(
                VersionChangelog(
                    versionLabel = "v3.1.0",
                    title = "Daily Boardgames v3.1.0",
                    entries = listOf(
                        ChangelogEntry("Indent changelog explanation bullets", indentLevel = 0),
                        ChangelogEntry("Update release notes layout", indentLevel = 1)
                    )
                ),
                VersionChangelog(
                    versionLabel = "v3.0.1",
                    title = "Daily Boardgames v3.0.1",
                    entries = listOf(
                        ChangelogEntry("Optimize audio and haptic performance", indentLevel = 0)
                    )
                )
            ),
            pending.releaseChangelogs
        )
    }

    @Test
    fun testGithubRepoPersistsInAppSettingsStore() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        val saved = AppSettingsStore.setGithubRepo(fakeContext, "https://github.com/kody/daily-boardgames")
        assertEquals("kody/daily-boardgames", saved)
        assertEquals("kody/daily-boardgames", AppSettingsStore.settings.value.githubRepo)

        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertEquals("kody/daily-boardgames", AppSettingsStore.settings.value.githubRepo)
    }

    private class InMemoryPrefsContext : ContextWrapper(null) {
        private val prefsMap = mutableMapOf<String, InMemorySharedPreferences>()

        override fun getApplicationContext(): Context = this

        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
            return prefsMap.getOrPut(name) { InMemorySharedPreferences() }
        }
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            @Suppress("UNCHECKED_CAST") (data[key] as? MutableSet<String>) ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply { if (key != null) pending[key] = values }
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?): SharedPreferences.Editor = apply { if (key != null) pending[key] = null }
            override fun clear(): SharedPreferences.Editor = apply { clearAll = true }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                if (clearAll) data.clear()
                for ((k, v) in pending) {
                    if (v == null) data.remove(k) else data[k] = v
                }
            }
        }
    }
}
