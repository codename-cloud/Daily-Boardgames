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
import com.example.common.parseBuildRunNumber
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
    fun testParseGitHubReleaseAndVersionComparison() {
        val json = """
            {
              "tag_name": "build-45",
              "name": "Daily Boardgames v3.0.45 (Build #45)",
              "body": "### What's New in Build #45\n- feat(nonogram): add 20x20 expert grid\n\n---\nBuild #45 • commit abc1234",
              "html_url": "https://github.com/kody/daily-boardgames/releases/tag/build-45",
              "published_at": "2026-12-10T12:00:00Z",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "daily-boardgames.apk",
                  "browser_download_url": "https://github.com/kody/daily-boardgames/releases/download/build-45/daily-boardgames.apk"
                }
              ]
            }
        """.trimIndent()

        val info = GitHubApiParser.parseRelease("kody/daily-boardgames", json)
        assertNotNull(info)
        requireNotNull(info)
        assertEquals(GitHubBuildInfo.Source.RELEASE, info.source)
        assertEquals(45L, info.runNumber)
        assertEquals(30045, info.versionCode)
        assertEquals("v3.0.45", info.tagOrVersion)
        assertEquals(
            "https://github.com/kody/daily-boardgames/releases/download/build-45/daily-boardgames.apk",
            info.apkDownloadUrl
        )

        // Newer than Build #40
        assertTrue(
            isRemoteBuildNewer(
                remote = info,
                localVersionCode = 30040,
                localVersionName = "3.0.40",
                localRunNumber = 40
            )
        )

        // Same Build #45 -> up to date
        assertFalse(
            isRemoteBuildNewer(
                remote = info,
                localVersionCode = 30045,
                localVersionName = "3.0.45",
                localRunNumber = 45
            )
        )

        // Newer local Build #48 -> not an update
        assertFalse(
            isRemoteBuildNewer(
                remote = info,
                localVersionCode = 30048,
                localVersionName = "3.0.48",
                localRunNumber = 48
            )
        )
    }

    @Test
    fun testLegacy2xReleaseIsNotNewerThan30xLocalBuild() {
        val json = """
            {
              "tag_name": "build-45",
              "name": "Daily Boardgames v2.45 (Build #45)",
              "body": "Legacy release",
              "html_url": "https://github.com/kody/daily-boardgames/releases/tag/build-45",
              "published_at": "2026-12-01T12:00:00Z",
              "draft": false,
              "prerelease": false,
              "assets": []
            }
        """.trimIndent()

        val legacy = GitHubApiParser.parseRelease("kody/daily-boardgames", json)
        requireNotNull(legacy)
        assertEquals("v2.45", legacy.tagOrVersion)
        assertFalse(
            isRemoteBuildNewer(
                remote = legacy,
                localVersionCode = 30001,
                localVersionName = "3.0.1",
                localRunNumber = 1
            )
        )
    }

    @Test
    fun testParseLatestSuccessfulWorkflowRun() {
        val json = """
            {
              "workflow_runs": [
                {
                  "id": 999,
                  "name": "Build Daily Boardgames APK",
                  "run_number": 52,
                  "head_sha": "deadbeef1234567",
                  "head_commit": {
                    "message": "fix: improve workflow changelog parsing\n- Preserve sub-bullets cleanly"
                  },
                  "status": "completed",
                  "conclusion": "failure",
                  "html_url": "https://github.com/kody/daily-boardgames/actions/runs/999",
                  "updated_at": "2026-12-10T12:05:00Z"
                },
                {
                  "id": 998,
                  "name": "Build Daily Boardgames APK",
                  "run_number": 51,
                  "head_sha": "cafebabe9876543",
                  "head_commit": {
                    "message": "feat(minesweeper): polish flag icon\n- Match tile artwork vector shape"
                  },
                  "status": "completed",
                  "conclusion": "success",
                  "html_url": "https://github.com/kody/daily-boardgames/actions/runs/998",
                  "updated_at": "2026-12-10T12:00:00Z"
                }
              ]
            }
        """.trimIndent()

        val latest = GitHubApiParser.parseLatestSuccessfulWorkflowRun("kody/daily-boardgames", json)
        assertNotNull(latest)
        requireNotNull(latest)
        assertEquals(GitHubBuildInfo.Source.WORKFLOW_RUN, latest.source)
        assertEquals(51L, latest.runNumber)
        assertEquals("cafebab", latest.commitSha)
        assertEquals("Build #51", latest.tagOrVersion)
        assertEquals(30051, latest.versionCode)
        assertEquals(
            listOf(
                ChangelogEntry("New: Polish flag icon", indentLevel = 0),
                ChangelogEntry("Match tile artwork vector shape", indentLevel = 1)
            ),
            latest.changelogEntries
        )
    }

    @Test
    fun testParseSortedReleasesOrdersByVersionAndBuildNumberDescending() {
        val json = """
            [
              {
                "tag_name": "build-45",
                "name": "Daily Boardgames v2.45 (Build #45)",
                "body": "### What's New in Build #45\n- Older release",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/build-45",
                "published_at": "2026-12-01T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              },
              {
                "tag_name": "build-47",
                "name": "Daily Boardgames v3.0.47 (Build #47)",
                "body": "### What's New in Build #47\n- Latest release",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/build-47",
                "published_at": "2026-12-06T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              }
            ]
        """.trimIndent()

        val sorted = GitHubApiParser.parseSortedReleases("kody/daily-boardgames", json)
        assertEquals(2, sorted.size)
        assertEquals("v3.0.47", sorted[0].tagOrVersion)
        assertEquals(47L, sorted[0].runNumber)
        assertEquals("v2.45", sorted[1].tagOrVersion)
        assertEquals(45L, sorted[1].runNumber)

        // Local Build #47 (3.0.47) should be up to date
        assertNull(
            buildPendingUpdateInfo(
                builds = sorted,
                localVersionCode = 30047,
                localVersionName = "3.0.47",
                localRunNumber = 47
            )
        )
    }

    @Test
    fun testFormatFriendlyChangelogCleansReleaseAndCommitMarkdown() {
        val releaseNotes = """
            ### What's New in Build #7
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
            ### What's New in Build #12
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
                "tag_name": "build-47",
                "name": "Daily Boardgames v3.0.47 (Build #47)",
                "body": "### What's New in Build #47\n- Indent changelog explanation bullets\n  - Update release notes layout",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/build-47",
                "published_at": "2026-12-10T10:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "daily-boardgames.apk",
                    "browser_download_url": "https://github.com/kody/daily-boardgames/releases/download/build-47/daily-boardgames.apk"
                  }
                ]
              },
              {
                "tag_name": "build-46",
                "name": "Daily Boardgames v3.0.46 (Build #46)",
                "body": "### What's New in Build #46\n- Optimize audio and haptic performance",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/build-46",
                "published_at": "2026-12-08T09:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              },
              {
                "tag_name": "build-45",
                "name": "Daily Boardgames v3.0.45 (Build #45)",
                "body": "### What's New in Build #45\n- Initial Nonogram release",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/build-45",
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
            localVersionCode = 30045,
            localVersionName = "3.0.45",
            localRunNumber = 45
        )

        assertNotNull(pending)
        requireNotNull(pending)
        assertEquals("v3.0.47", pending.tagOrVersion)
        assertEquals(
            listOf(
                VersionChangelog(
                    versionLabel = "v3.0.47",
                    title = "Daily Boardgames v3.0.47 (Build #47)",
                    entries = listOf(
                        ChangelogEntry("Indent changelog explanation bullets", indentLevel = 0),
                        ChangelogEntry("Update release notes layout", indentLevel = 1)
                    )
                ),
                VersionChangelog(
                    versionLabel = "v3.0.46",
                    title = "Daily Boardgames v3.0.46 (Build #46)",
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

    @Test
    fun testOlderHigherVersionReleasesLikeV11AreIgnoredAfterVersionReset() {
        val json = """
            [
              {
                "tag_name": "build-55",
                "name": "Daily Boardgames v3.0.55 (Build #55)",
                "body": "### What's New in Build #55\n- Add more Nonogram puzzles",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/build-55",
                "published_at": "2026-12-07T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              },
              {
                "tag_name": "build-54",
                "name": "Daily Boardgames v3.0.54 (Build #54)",
                "body": "### What's New in Build #54\n- Reset daily streaks",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/build-54",
                "published_at": "2026-12-07T10:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              },
              {
                "tag_name": "v11.2",
                "name": "Daily Boardgames v11.2",
                "body": "### What's New in v11.2\n- Old v11 change two",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/v11.2",
                "published_at": "2026-12-01T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              },
              {
                "tag_name": "v11.1",
                "name": "Daily Boardgames v11.1",
                "body": "### What's New in v11.1\n- Old v11 change one",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/v11.1",
                "published_at": "2026-11-30T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              }
            ]
        """.trimIndent()

        val sorted = GitHubApiParser.parseSortedReleases("kody/daily-boardgames", json)
        assertEquals(listOf("v3.0.55", "v3.0.54", "v11.2", "v11.1"), sorted.map { it.tagOrVersion })

        // Installed 3.0.55 -> up to date; older v11 releases must NOT trigger an update
        assertNull(
            buildPendingUpdateInfo(
                builds = sorted,
                localVersionCode = 30055,
                localVersionName = "3.0.55",
                localRunNumber = 55
            )
        )

        // Installed 3.0.54 -> only v3.0.55 is pending; v11 changelogs are excluded
        val pendingFrom54 = buildPendingUpdateInfo(
            builds = sorted,
            localVersionCode = 30054,
            localVersionName = "3.0.54",
            localRunNumber = 54
        )
        assertNotNull(pendingFrom54)
        requireNotNull(pendingFrom54)
        assertEquals("v3.0.55", pendingFrom54.tagOrVersion)
        assertEquals(listOf("v3.0.55"), pendingFrom54.releaseChangelogs.map { it.versionLabel })

        // Installed 3.0.0 built AFTER v3.0.55 -> both 3.0.55 and v11 are ignored
        assertNull(
            buildPendingUpdateInfo(
                builds = sorted,
                localVersionCode = 30000,
                localVersionName = "3.0.0",
                localRunNumber = 0,
                localBuildTimestamp = "2026-12-07T14:00:00Z"
            )
        )

        // Installed 3.0.0 built at 11:00Z -> only 3.0.55 (12:00Z) is newer; 3.0.54 (10:00Z) & v11 are ignored
        val pendingFromLocal = buildPendingUpdateInfo(
            builds = sorted,
            localVersionCode = 30000,
            localVersionName = "3.0.0",
            localRunNumber = 0,
            localBuildTimestamp = "2026-12-07T11:00:00Z"
        )
        assertNotNull(pendingFromLocal)
        assertEquals(listOf("v3.0.55"), pendingFromLocal!!.releaseChangelogs.map { it.versionLabel })
    }

    @Test
    fun testIgnoredReleasePersistsAndBlocksPreviousReleasesUntilNewerReleaseArrives() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        AppSettingsStore.ignoreGitHubRelease(
            context = fakeContext,
            publishedAt = "2026-12-07T12:00:00Z",
            tagOrVersion = "v3.0.55"
        )
        assertEquals("2026-12-07T12:00:00Z", AppSettingsStore.settings.value.ignoredReleaseTimestamp)
        assertEquals("v3.0.55", AppSettingsStore.settings.value.ignoredReleaseTag)

        val json = """
            [
              {
                "tag_name": "build-55",
                "name": "Daily Boardgames v3.0.55 (Build #55)",
                "body": "- Build 55",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/build-55",
                "published_at": "2026-12-07T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              },
              {
                "tag_name": "v11.0",
                "name": "Daily Boardgames v11.0",
                "body": "- Old v11",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/v11.0",
                "published_at": "2026-12-01T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              }
            ]
        """.trimIndent()
        val builds = GitHubApiParser.parseSortedReleases("kody/daily-boardgames", json)

        assertNull(
            buildPendingUpdateInfo(
                builds = builds,
                localVersionCode = 30000,
                localVersionName = "3.0.0",
                localRunNumber = 0,
                ignoredBeforeTimestamp = AppSettingsStore.settings.value.ignoredReleaseTimestamp,
                ignoredTagOrVersion = AppSettingsStore.settings.value.ignoredReleaseTag
            )
        )

        val newerBuild = GitHubBuildInfo(
            repo = "kody/daily-boardgames",
            source = GitHubBuildInfo.Source.RELEASE,
            title = "Daily Boardgames v3.0.56 (Build #56)",
            tagOrVersion = "v3.0.56",
            runNumber = 56L,
            commitSha = null,
            versionCode = 30056,
            notes = "- Build 56",
            publishedAt = "2026-12-07T15:00:00Z",
            browserUrl = "https://github.com/kody/daily-boardgames/releases/tag/build-56",
            apkDownloadUrl = null
        )
        val pending = buildPendingUpdateInfo(
            builds = listOf(newerBuild) + builds,
            localVersionCode = 30000,
            localVersionName = "3.0.0",
            localRunNumber = 0,
            ignoredBeforeTimestamp = AppSettingsStore.settings.value.ignoredReleaseTimestamp,
            ignoredTagOrVersion = AppSettingsStore.settings.value.ignoredReleaseTag
        )
        assertNotNull(pending)
        assertEquals("v3.0.56", pending!!.tagOrVersion)
        assertEquals(listOf("v3.0.56"), pending.releaseChangelogs.map { it.versionLabel })
    }

    @Test
    fun testDecoupledSemVerReleasesAndUpgradeFrom30x() {
        val json = """
            [
              {
                "tag_name": "v3.2.0",
                "name": "Daily Boardgames v3.2.0",
                "body": "### What's New in v3.2.0\n- feat: add Compact List Cards toggle\n\n---\nBuild #103 • commit def5678",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/v3.2.0",
                "published_at": "2026-12-13T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "daily-boardgames.apk",
                    "browser_download_url": "https://github.com/kody/daily-boardgames/releases/download/v3.2.0/daily-boardgames.apk"
                  }
                ]
              },
              {
                "tag_name": "v3.1.1",
                "name": "Daily Boardgames v3.1.1",
                "body": "### What's New in v3.1.1\n- fix: darken streak stats box in light theme\n\n---\nBuild #102 • commit bcd2345",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/v3.1.1",
                "published_at": "2026-12-12T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              },
              {
                "tag_name": "v3.1.0",
                "name": "Daily Boardgames v3.1.0",
                "body": "### What's New in v3.1.0\n- feat: switch to decoupled semantic versioning\n\n---\nBuild #101 • commit abc1234",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/v3.1.0",
                "published_at": "2026-12-11T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              },
              {
                "tag_name": "build-99",
                "name": "Daily Boardgames v3.0.99 (Build #99)",
                "body": "### What's New in Build #99\n- polish: previous 3.0 build\n\n---\nBuild #99 • commit 9999999",
                "html_url": "https://github.com/kody/daily-boardgames/releases/tag/build-99",
                "published_at": "2026-12-10T12:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": []
              }
            ]
        """.trimIndent()

        val builds = GitHubApiParser.parseSortedReleases("kody/daily-boardgames", json)
        assertEquals(listOf("v3.2.0", "v3.1.1", "v3.1.0", "v3.0.99"), builds.map { it.tagOrVersion })
        assertEquals(listOf(103L, 102L, 101L, 99L), builds.map { it.runNumber })
        assertEquals(listOf(30103, 30102, 30101, 30099), builds.map { it.versionCode })

        // Transitioning from old 3.0.99 -> picks up v3.1.0, v3.1.1, v3.2.0
        val pendingFrom99 = buildPendingUpdateInfo(
            builds = builds,
            localVersionCode = 30099,
            localVersionName = "3.0.99",
            localRunNumber = 99
        )
        assertNotNull(pendingFrom99)
        assertEquals("v3.2.0", pendingFrom99!!.tagOrVersion)
        assertEquals(listOf("v3.2.0", "v3.1.1", "v3.1.0"), pendingFrom99.releaseChangelogs.map { it.versionLabel })

        // Local 3.0.105 (even with higher localVersionCode=30105 and runNumber=0) still upgrades to v3.1.0
        val v310 = builds.first { it.tagOrVersion == "v3.1.0" }
        assertTrue(
            isRemoteBuildNewer(
                remote = v310,
                localVersionCode = 30105,
                localVersionName = "3.0.105",
                localRunNumber = 0
            )
        )

        // Installed v3.2.0 (run 103) is up to date
        assertNull(
            buildPendingUpdateInfo(
                builds = builds,
                localVersionCode = 30103,
                localVersionName = "3.2.0",
                localRunNumber = 103
            )
        )

        // Workflow run #105 is newer than installed v3.2.0 (run 103)
        val workflowBuild = GitHubBuildInfo(
            repo = "kody/daily-boardgames",
            source = GitHubBuildInfo.Source.WORKFLOW_RUN,
            title = "Build #105",
            tagOrVersion = "Build #105",
            runNumber = 105L,
            commitSha = "1122334",
            versionCode = 30105,
            notes = "fix: tweak padding",
            publishedAt = "2026-12-14T08:00:00Z",
            browserUrl = "https://github.com/kody/daily-boardgames/actions/runs/105",
            apkDownloadUrl = null
        )
        assertTrue(
            isRemoteBuildNewer(
                remote = workflowBuild,
                localVersionCode = 30103,
                localVersionName = "3.2.0",
                localRunNumber = 103
            )
        )
    }

    @Test
    fun testParseBuildRunNumberOnlyExtractsLegacyV30Patch() {
        assertNull(parseBuildRunNumber("Daily Boardgames v3.4.57"))
        assertNull(parseBuildRunNumber("v3.10.12"))
        assertEquals(45L, parseBuildRunNumber("Daily Boardgames v3.0.45 (Build #45)"))
        assertEquals(99L, parseBuildRunNumber("v3.0.99"))
    }

    @Test
    fun testWorkflowRunsFilterOutPullRequestsAndFeatureBranches() {
        val json = """
            {
              "workflow_runs": [
                {
                  "id": 301,
                  "name": "Build APK",
                  "run_number": 301,
                  "head_sha": "aaaaaaa1111111",
                  "head_branch": "main",
                  "event": "pull_request",
                  "status": "completed",
                  "conclusion": "success",
                  "html_url": "https://github.com/kody/daily-boardgames/actions/runs/301",
                  "updated_at": "2026-12-20T12:00:00Z",
                  "head_commit": { "message": "pr build" }
                },
                {
                  "id": 302,
                  "name": "Build APK",
                  "run_number": 302,
                  "head_sha": "bbbbbbb2222222",
                  "head_branch": "feature/experiment",
                  "event": "push",
                  "status": "completed",
                  "conclusion": "success",
                  "html_url": "https://github.com/kody/daily-boardgames/actions/runs/302",
                  "updated_at": "2026-12-20T11:00:00Z",
                  "head_commit": { "message": "feature build" }
                },
                {
                  "id": 303,
                  "name": "Build APK",
                  "run_number": 303,
                  "head_sha": "ccccccc3333333",
                  "head_branch": "main",
                  "event": "push",
                  "status": "completed",
                  "conclusion": "success",
                  "html_url": "https://github.com/kody/daily-boardgames/actions/runs/303",
                  "updated_at": "2026-12-20T10:00:00Z",
                  "head_commit": { "message": "main push build" }
                }
              ]
            }
        """.trimIndent()

        val runs = GitHubApiParser.parseSuccessfulWorkflowRuns("kody/daily-boardgames", json)
        assertEquals(1, runs.size)
        assertEquals(303L, runs.first().runNumber)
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
