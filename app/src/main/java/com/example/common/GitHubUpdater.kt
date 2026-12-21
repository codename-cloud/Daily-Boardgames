package com.example.common

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.URI
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ChangelogEntry(
    val text: String,
    val indentLevel: Int = 0
)

data class VersionChangelog(
    val versionLabel: String,
    val title: String,
    val entries: List<ChangelogEntry>
)

data class GitHubBuildInfo(
    val repo: String,
    val source: Source,
    val title: String,
    val tagOrVersion: String,
    val runNumber: Long?,
    val commitSha: String?,
    val versionCode: Int?,
    val notes: String,
    val changelogItems: List<String> = emptyList(),
    val changelogEntries: List<ChangelogEntry> = changelogItems.map { ChangelogEntry(it) },
    val releaseChangelogs: List<VersionChangelog> = emptyList(),
    val publishedAt: String,
    val browserUrl: String,
    val apkDownloadUrl: String?
) {
    enum class Source {
        RELEASE,
        WORKFLOW_RUN
    }
}

sealed interface GitHubCheckStatus {
    data object Idle : GitHubCheckStatus
    data object Checking : GitHubCheckStatus
    data class UpToDate(
        val repo: String,
        val latestLabel: String,
        val changelogItems: List<String> = emptyList(),
        val changelogEntries: List<ChangelogEntry> = changelogItems.map { ChangelogEntry(it) }
    ) : GitHubCheckStatus

    data class UpdateAvailable(
        val build: GitHubBuildInfo
    ) : GitHubCheckStatus

    data class Error(
        val message: String
    ) : GitHubCheckStatus
}

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(
        val progressPercent: Int?,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : ApkDownloadState

    data class ReadyToInstall(
        val apkPath: String,
        val versionLabel: String,
        val fileSizeBytes: Long
    ) : ApkDownloadState

    data class Error(
        val message: String
    ) : ApkDownloadState
}

sealed interface ApkInstallResult {
    data object Launched : ApkInstallResult
    data object NeedsPermission : ApkInstallResult
    data object MissingFile : ApkInstallResult
    data class Failed(val message: String) : ApkInstallResult
}

data class GitHubUpdateUiState(
    val status: GitHubCheckStatus = GitHubCheckStatus.Idle,
    val lastCheckedRepo: String = "",
    val downloadState: ApkDownloadState = ApkDownloadState.Idle
) {
    val availableUpdate: GitHubBuildInfo?
        get() = (status as? GitHubCheckStatus.UpdateAvailable)?.build
}

internal fun isTrustedApkDownloadUrl(rawUrl: String): Boolean {
    val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
    if (!uri.scheme.equals("https", ignoreCase = true)) return false
    val host = uri.host?.lowercase(Locale.US) ?: return false
    return host == "github.com" ||
        host == "api.github.com" ||
        host.endsWith(".githubusercontent.com")
}

internal fun formatApkByteSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.1f MB", mb)
    } else {
        val kb = (bytes / 1024.0).coerceAtLeast(1.0)
        String.format(Locale.US, "%.0f KB", kb)
    }
}

internal data class GitHubReleaseDto(
    @Json(name = "tag_name") val tagName: String? = null,
    val name: String? = null,
    val body: String? = null,
    @Json(name = "html_url") val htmlUrl: String? = null,
    @Json(name = "published_at") val publishedAt: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubReleaseAssetDto> = emptyList()
)

internal data class GitHubReleaseAssetDto(
    val name: String? = null,
    @Json(name = "browser_download_url") val browserDownloadUrl: String? = null
)

internal data class GitHubWorkflowRunsResponseDto(
    @Json(name = "workflow_runs") val workflowRuns: List<GitHubWorkflowRunDto> = emptyList()
)

internal data class GitHubHeadCommitDto(
    val message: String? = null
)

internal data class GitHubWorkflowRunDto(
    val id: Long? = null,
    val name: String? = null,
    @Json(name = "run_number") val runNumber: Long? = null,
    @Json(name = "head_sha") val headSha: String? = null,
    @Json(name = "head_commit") val headCommit: GitHubHeadCommitDto? = null,
    val status: String? = null,
    val conclusion: String? = null,
    @Json(name = "html_url") val htmlUrl: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

internal fun formatStructuredChangelog(
    rawText: String?,
    isCommitMessage: Boolean = false
): List<ChangelogEntry> {
    if (rawText.isNullOrBlank()) return emptyList()
    val entries = mutableListOf<ChangelogEntry>()
    val seen = mutableSetOf<String>()
    val conventionalRegex = Regex(
        """^(feat|feature|fix|bugfix|perf|refactor|style|ui)(?:\([^)]+\))?:\s*(.+)$""",
        RegexOption.IGNORE_CASE
    )
    val otherPrefixRegex = Regex("""^([a-zA-Z]+)(?:\([^)]+\))?:\s+(.+)$""")
    val bulletRegex = Regex("""^\s*[-*•]\s+(.+)$""")

    fun formatLineText(content: String): Pair<String, Boolean>? {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("#") || trimmed == "---" || trimmed == "***") return null

        val lower = trimmed.lowercase()
        if (lower.startsWith("co-authored-by:") ||
            lower.startsWith("signed-off-by:") ||
            lower.startsWith("change-id:") ||
            lower.startsWith("merge pull request ") ||
            lower.startsWith("merge branch ") ||
            lower.startsWith("automated apk build from workflow run") ||
            Regex("""^build #\d+\s*[•·-]\s*commit\s+[0-9a-f]+$""").matches(lower)
        ) {
            return null
        }

        val convMatch = conventionalRegex.matchEntire(trimmed)
        if (convMatch != null) {
            val kind = convMatch.groupValues[1].lowercase()
            val rest = convMatch.groupValues[2].trim().replaceFirstChar { it.uppercaseChar() }
            val prefix = when (kind) {
                "feat", "feature" -> "New: "
                "fix", "bugfix" -> "Fixed: "
                "perf", "refactor", "style", "ui" -> "Improved: "
                else -> ""
            }
            return "$prefix$rest" to true
        }

        val otherMatch = otherPrefixRegex.matchEntire(trimmed)
        if (otherMatch != null) {
            val rest = otherMatch.groupValues[2].trim().replaceFirstChar { it.uppercaseChar() }
            return rest to false
        }

        return trimmed.replaceFirstChar { it.uppercaseChar() } to false
    }

    var seenCommitSubject = false
    var openBodyParagraph = false

    for (rawLine in rawText.lines()) {
        val leadingWhitespaceCount = rawLine.takeWhile { it == ' ' || it == '\t' }
            .sumOf { if (it == '\t') 4 else 1 }
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed == "---" || trimmed == "***") {
            openBodyParagraph = false
            continue
        }

        val bulletMatch = bulletRegex.matchEntire(rawLine)
        val isBullet = bulletMatch != null
        val content = if (bulletMatch != null) bulletMatch.groupValues[1].trim() else trimmed

        val (formatted, isConventional) = formatLineText(content) ?: run {
            openBodyParagraph = false
            continue
        }

        if (isCommitMessage) {
            if (!seenCommitSubject) {
                if (seen.add(formatted.lowercase())) {
                    entries.add(ChangelogEntry(text = formatted, indentLevel = 0))
                    seenCommitSubject = true
                }
                openBodyParagraph = false
            } else if (isConventional) {
                if (seen.add(formatted.lowercase())) {
                    entries.add(ChangelogEntry(text = formatted, indentLevel = 0))
                }
                openBodyParagraph = false
            } else if (!isBullet && openBodyParagraph && entries.isNotEmpty() && entries.last().indentLevel > 0) {
                val prev = entries.removeAt(entries.lastIndex)
                val merged = "${prev.text} $content"
                seen.remove(prev.text.lowercase())
                seen.add(merged.lowercase())
                entries.add(prev.copy(text = merged))
            } else {
                if (seen.add(formatted.lowercase())) {
                    entries.add(ChangelogEntry(text = formatted, indentLevel = 1))
                    openBodyParagraph = !isBullet
                }
            }
        } else {
            val indentLevel = if (leadingWhitespaceCount >= 2 && entries.isNotEmpty()) 1 else 0
            if (seen.add(formatted.lowercase())) {
                entries.add(ChangelogEntry(text = formatted, indentLevel = indentLevel))
            }
        }

        if (entries.size >= 16) break
    }
    return entries
}

internal fun formatFriendlyChangelog(rawText: String?): List<String> =
    formatStructuredChangelog(rawText, isCommitMessage = false).map { it.text }

internal fun normalizeGithubRepo(raw: String): String? {
    var trimmed = raw.trim()
    if (trimmed.isEmpty()) return null

    trimmed = trimmed
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
    if (trimmed.startsWith("github.com/", ignoreCase = true)) {
        trimmed = trimmed.substring("github.com/".length)
    }
    trimmed = trimmed.trim('/').removeSuffix(".git")
    val segments = trimmed.split('/').filter { it.isNotBlank() }
    if (segments.size < 2) return null

    val candidate = "${segments[0]}/${segments[1]}"
    val validPattern = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
    return if (validPattern.matches(candidate)) candidate else null
}

internal fun parseBuildRunNumber(text: String?): Long? {
    if (text.isNullOrBlank()) return null
    val buildTagMatch = Regex("""(?:build[-_\s#]*|#)([0-9]+)""", RegexOption.IGNORE_CASE).find(text)
    if (buildTagMatch != null) {
        return buildTagMatch.groupValues[1].toLongOrNull()
    }
    val v3Match = Regex("""v3\.0\.([0-9]+)""", RegexOption.IGNORE_CASE).find(text)
    if (v3Match != null) {
        return v3Match.groupValues[1].toLongOrNull()
    }
    val v2Match = Regex("""v2\.([0-9]+)""", RegexOption.IGNORE_CASE).find(text)
    if (v2Match != null) {
        return v2Match.groupValues[1].toLongOrNull()
    }
    return null
}

internal fun parseFooterBuildRunNumber(body: String?): Long? {
    if (body.isNullOrBlank()) return null
    val buildMatch = Regex("""\bbuild\s*#\s*([0-9]+)\b""", RegexOption.IGNORE_CASE)
        .findAll(body)
        .lastOrNull()
    return buildMatch?.groupValues?.get(1)?.toLongOrNull()
}

private fun extractVersionParts(version: String): List<Int> =
    Regex("""\d+""").findAll(version).mapNotNull { it.value.toIntOrNull() }.toList()

internal fun compareVersionStrings(remote: String, local: String): Int {
    val remoteParts = extractVersionParts(remote)
    val localParts = extractVersionParts(local)
    if (remoteParts.isEmpty() || localParts.isEmpty()) return 0
    val maxLen = maxOf(remoteParts.size, localParts.size)
    for (i in 0 until maxLen) {
        val r = remoteParts.getOrElse(i) { 0 }
        val l = localParts.getOrElse(i) { 0 }
        if (r != l) return r.compareTo(l)
    }
    return 0
}

internal fun parseIsoTimestampMillis(raw: String?): Long? {
    val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val match = Regex(
        """^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2}):(\d{2})(?:\.(\d+))?(Z|[+-]\d{2}:?\d{2})?$""",
        RegexOption.IGNORE_CASE
    ).matchEntire(text) ?: return null

    val year = match.groupValues[1].toIntOrNull() ?: return null
    val month = match.groupValues[2].toIntOrNull() ?: return null
    val day = match.groupValues[3].toIntOrNull() ?: return null
    val hour = match.groupValues[4].toIntOrNull() ?: return null
    val minute = match.groupValues[5].toIntOrNull() ?: return null
    val second = match.groupValues[6].toIntOrNull() ?: return null
    val fracStr = match.groupValues[7]
    val millis = if (fracStr.isEmpty()) {
        0
    } else {
        fracStr.padEnd(3, '0').take(3).toIntOrNull() ?: 0
    }
    val tz = match.groupValues[8]
    val offsetMinutes = when {
        tz.isEmpty() || tz.equals("Z", ignoreCase = true) -> 0
        else -> {
            val sign = if (tz.startsWith("-")) -1 else 1
            val digits = tz.drop(1).replace(":", "")
            val offH = digits.take(2).toIntOrNull() ?: return null
            val offM = digits.drop(2).take(2).toIntOrNull() ?: 0
            sign * (offH * 60 + offM)
        }
    }

    val cal = java.util.GregorianCalendar(java.util.TimeZone.getTimeZone("UTC")).apply {
        isLenient = false
        clear()
        set(year, month - 1, day, hour, minute, second)
        set(java.util.Calendar.MILLISECOND, millis)
    }
    return runCatching { cal.timeInMillis - offsetMinutes * 60_000L }.getOrNull()
}

internal fun compareIsoTimestamps(a: String?, b: String?): Int {
    val aMs = parseIsoTimestampMillis(a)
    val bMs = parseIsoTimestampMillis(b)
    return when {
        aMs != null && bMs != null -> aMs.compareTo(bMs)
        aMs != null -> 1
        bMs != null -> -1
        else -> a.orEmpty().compareTo(b.orEmpty())
    }
}

internal fun isRemoteBuildNewer(
    remote: GitHubBuildInfo,
    localVersionCode: Int,
    localVersionName: String,
    localRunNumber: Int = BuildConfig.CI_RUN_NUMBER,
    localCommitSha: String = BuildConfig.CI_COMMIT_SHA,
    localBuildTimestamp: String = "",
    ignoredBeforeTimestamp: String = "",
    ignoredTagOrVersion: String = ""
): Boolean {
    if (ignoredTagOrVersion.isNotBlank() &&
        remote.tagOrVersion.equals(ignoredTagOrVersion, ignoreCase = true)
    ) {
        return false
    }

    val remoteEpoch = parseIsoTimestampMillis(remote.publishedAt)
    val ignoredEpoch = parseIsoTimestampMillis(ignoredBeforeTimestamp)
    if (remoteEpoch != null && ignoredEpoch != null && remoteEpoch <= ignoredEpoch) {
        return false
    }

    if (localRunNumber > 0 && remote.runNumber != null && remote.runNumber == localRunNumber.toLong()) {
        return false
    }
    if (remote.runNumber == null &&
        localVersionName.isNotBlank() &&
        compareVersionStrings(remote.tagOrVersion, localVersionName) == 0
    ) {
        return false
    }

    val localBuildEpoch = parseIsoTimestampMillis(localBuildTimestamp)
    if (remoteEpoch != null && localBuildEpoch != null && remoteEpoch <= localBuildEpoch) {
        return false
    }

    if (remote.source == GitHubBuildInfo.Source.WORKFLOW_RUN) {
        if (localRunNumber > 0 && remote.runNumber != null) {
            return remote.runNumber > localRunNumber.toLong()
        }
        val remoteCode = remote.versionCode
        if (remoteCode != null && remoteCode != localVersionCode) {
            return remoteCode > localVersionCode
        }
        return false
    }

    val remoteParts = extractVersionParts(remote.tagOrVersion)
    val localParts = extractVersionParts(localVersionName)
    if (remoteParts.isNotEmpty() && localParts.isNotEmpty()) {
        val majorCmp = remoteParts[0].compareTo(localParts[0])
        if (majorCmp != 0) return majorCmp > 0
    }

    if (localRunNumber > 0 && remote.runNumber != null) {
        return remote.runNumber > localRunNumber.toLong()
    }

    if (remoteParts.isNotEmpty() && localParts.isNotEmpty()) {
        val cmp = compareVersionStrings(remote.tagOrVersion, localVersionName)
        if (cmp != 0) return cmp > 0
    }

    val remoteCode = remote.versionCode
    if (remoteCode != null && remoteCode != localVersionCode) {
        return remoteCode > localVersionCode
    }

    if (localCommitSha.isNotBlank() &&
        !remote.commitSha.isNullOrBlank() &&
        !localCommitSha.startsWith(remote.commitSha, ignoreCase = true) &&
        !remote.commitSha.startsWith(localCommitSha, ignoreCase = true) &&
        remote.runNumber != null &&
        localRunNumber > 0
    ) {
        return remote.runNumber >= localRunNumber.toLong()
    }

    return false
}

internal fun buildPendingUpdateInfo(
    builds: List<GitHubBuildInfo>,
    localVersionCode: Int,
    localVersionName: String,
    localRunNumber: Int = BuildConfig.CI_RUN_NUMBER,
    localCommitSha: String = BuildConfig.CI_COMMIT_SHA,
    localBuildTimestamp: String = "",
    ignoredBeforeTimestamp: String = "",
    ignoredTagOrVersion: String = ""
): GitHubBuildInfo? {
    val latest = builds.firstOrNull() ?: return null
    if (!isRemoteBuildNewer(
            remote = latest,
            localVersionCode = localVersionCode,
            localVersionName = localVersionName,
            localRunNumber = localRunNumber,
            localCommitSha = localCommitSha,
            localBuildTimestamp = localBuildTimestamp,
            ignoredBeforeTimestamp = ignoredBeforeTimestamp,
            ignoredTagOrVersion = ignoredTagOrVersion
        )
    ) {
        return null
    }

    val localBuildEpoch = parseIsoTimestampMillis(localBuildTimestamp)
    val ignoredEpoch = parseIsoTimestampMillis(ignoredBeforeTimestamp)
    val newerBuilds = mutableListOf<GitHubBuildInfo>()

    for (build in builds) {
        if (ignoredTagOrVersion.isNotBlank() &&
            build.tagOrVersion.equals(ignoredTagOrVersion, ignoreCase = true)
        ) {
            break
        }
        val buildEpoch = parseIsoTimestampMillis(build.publishedAt)
        if (buildEpoch != null && ignoredEpoch != null && buildEpoch <= ignoredEpoch) {
            break
        }
        if (buildEpoch != null && localBuildEpoch != null && buildEpoch <= localBuildEpoch) {
            break
        }
        val matchesInstalled = (localRunNumber > 0 && build.runNumber == localRunNumber.toLong()) ||
            (build.runNumber == null &&
                localVersionName.isNotBlank() &&
                compareVersionStrings(build.tagOrVersion, localVersionName) == 0)
        if (matchesInstalled) {
            break
        }

        // Stop if walking chronologically backward crosses a version-scheme reset
        // (e.g., 3.0.55 -> 3.0.54 -> older v11.x releases with higher numbers).
        val prevNewer = newerBuilds.lastOrNull()
        if (prevNewer != null &&
            compareVersionStrings(build.tagOrVersion, prevNewer.tagOrVersion) > 0
        ) {
            break
        }

        if (isRemoteBuildNewer(
                remote = build,
                localVersionCode = localVersionCode,
                localVersionName = localVersionName,
                localRunNumber = localRunNumber,
                localCommitSha = localCommitSha,
                localBuildTimestamp = localBuildTimestamp,
                ignoredBeforeTimestamp = ignoredBeforeTimestamp,
                ignoredTagOrVersion = ignoredTagOrVersion
            )
        ) {
            newerBuilds.add(build)
        }
    }

    val effectiveBuilds = newerBuilds.ifEmpty { listOf(latest) }
    val combinedChangelogs = effectiveBuilds.mapNotNull { build ->
        val entries = build.changelogEntries.ifEmpty {
            build.notes.takeIf { it.isNotBlank() }?.let { listOf(ChangelogEntry(it)) }.orEmpty()
        }
        if (entries.isEmpty()) {
            null
        } else {
            VersionChangelog(
                versionLabel = build.tagOrVersion,
                title = build.title,
                entries = entries
            )
        }
    }

    return latest.copy(releaseChangelogs = combinedChangelogs)
}

internal object GitHubApiParser {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val releaseAdapter = moshi.adapter(GitHubReleaseDto::class.java)
    private val releaseListAdapter = moshi.adapter<List<GitHubReleaseDto>>(
        Types.newParameterizedType(List::class.java, GitHubReleaseDto::class.java)
    )
    private val workflowRunsAdapter = moshi.adapter(GitHubWorkflowRunsResponseDto::class.java)

    private fun toBuildInfo(repo: String, dto: GitHubReleaseDto): GitHubBuildInfo? {
        if (dto.draft) return null
        val tag = dto.tagName?.takeIf { it.isNotBlank() } ?: return null
        val htmlUrl = dto.htmlUrl?.takeIf { it.isNotBlank() } ?: return null
        val apkUrl = dto.assets.firstOrNull {
            it.name?.endsWith(".apk", ignoreCase = true) == true &&
                !it.browserDownloadUrl.isNullOrBlank()
        }?.browserDownloadUrl

        val tagVersionMatch = Regex("""^v(\d+\.\d+(?:\.\d+)?)(?:-b\d+)?$""", RegexOption.IGNORE_CASE).find(tag.trim())
        val nameVersionMatch = dto.name?.let {
            Regex("""\bv(\d+\.\d+(?:\.\d+)?)\b""", RegexOption.IGNORE_CASE).find(it)
        }
        val bodyText = dto.body?.trim().orEmpty()
        val parsedRunNumber = parseBuildRunNumber(tag)
            ?: parseBuildRunNumber(dto.name)
            ?: parseFooterBuildRunNumber(bodyText)
        val tagOrVersion = when {
            tagVersionMatch != null -> "v${tagVersionMatch.groupValues[1]}"
            nameVersionMatch != null -> "v${nameVersionMatch.groupValues[1]}"
            parsedRunNumber != null && tag.startsWith("build-", ignoreCase = true) -> "v3.0.$parsedRunNumber"
            else -> tag
        }

        val versionParts = extractVersionParts(tagOrVersion)
        val derivedVersionCode = when {
            parsedRunNumber != null && tagOrVersion.startsWith("v2.", ignoreCase = true) ->
                (2L + parsedRunNumber).toInt()
            parsedRunNumber != null -> (30000L + parsedRunNumber).toInt()
            versionParts.size >= 3 ->
                versionParts[0] * 10000 + versionParts[1] * 100 + versionParts[2]
            else -> null
        }
        val changelogEntries = formatStructuredChangelog(bodyText, isCommitMessage = false)
        val title = dto.name?.takeIf { it.isNotBlank() } ?: tagOrVersion

        return GitHubBuildInfo(
            repo = repo,
            source = GitHubBuildInfo.Source.RELEASE,
            title = title,
            tagOrVersion = tagOrVersion,
            runNumber = parsedRunNumber,
            commitSha = null,
            versionCode = derivedVersionCode,
            notes = bodyText,
            changelogItems = changelogEntries.map { it.text },
            changelogEntries = changelogEntries,
            releaseChangelogs = if (changelogEntries.isNotEmpty()) {
                listOf(VersionChangelog(versionLabel = tagOrVersion, title = title, entries = changelogEntries))
            } else {
                emptyList()
            },
            publishedAt = dto.publishedAt.orEmpty(),
            browserUrl = htmlUrl,
            apkDownloadUrl = apkUrl
        )
    }

    fun parseRelease(repo: String, json: String): GitHubBuildInfo? {
        val dto = releaseAdapter.fromJson(json) ?: return null
        return toBuildInfo(repo, dto)
    }

    fun parseReleases(repo: String, json: String): List<GitHubReleaseDto> =
        releaseListAdapter.fromJson(json).orEmpty()

    fun parseSortedReleases(repo: String, json: String): List<GitHubBuildInfo> {
        val dtos = parseReleases(repo, json).filter { !it.draft }
        if (dtos.isEmpty()) return emptyList()
        val preferredDtos = dtos.filter { !it.prerelease }.ifEmpty { dtos }
        return preferredDtos
            .mapNotNull { toBuildInfo(repo, it) }
            .sortedWith { a, b ->
                val timeCmp = compareIsoTimestamps(b.publishedAt, a.publishedAt)
                if (timeCmp != 0) {
                    timeCmp
                } else {
                    val runCmp = (b.runNumber ?: -1L).compareTo(a.runNumber ?: -1L)
                    if (runCmp != 0) runCmp else compareVersionStrings(b.tagOrVersion, a.tagOrVersion)
                }
            }
    }

    fun parseSuccessfulWorkflowRuns(repo: String, json: String): List<GitHubBuildInfo> {
        val response = workflowRunsAdapter.fromJson(json) ?: return emptyList()
        return response.workflowRuns
            .filter {
                it.status.equals("completed", ignoreCase = true) &&
                    it.conclusion.equals("success", ignoreCase = true) &&
                    it.runNumber != null &&
                    !it.htmlUrl.isNullOrBlank()
            }
            .sortedByDescending { it.runNumber ?: 0L }
            .map { run ->
                val runNum = run.runNumber!!
                val shortSha = run.headSha?.take(7)
                val commitMsg = run.headCommit?.message?.trim().orEmpty()
                val changelogEntries = formatStructuredChangelog(commitMsg, isCommitMessage = true)
                val tagOrVersion = "Build #$runNum"
                val title = "Build #$runNum"
                GitHubBuildInfo(
                    repo = repo,
                    source = GitHubBuildInfo.Source.WORKFLOW_RUN,
                    title = title,
                    tagOrVersion = tagOrVersion,
                    runNumber = runNum,
                    commitSha = shortSha,
                    versionCode = (30000L + runNum).toInt(),
                    notes = commitMsg,
                    changelogItems = changelogEntries.map { it.text },
                    changelogEntries = changelogEntries,
                    releaseChangelogs = if (changelogEntries.isNotEmpty()) {
                        listOf(VersionChangelog(versionLabel = tagOrVersion, title = title, entries = changelogEntries))
                    } else {
                        emptyList()
                    },
                    publishedAt = run.updatedAt ?: run.createdAt.orEmpty(),
                    browserUrl = run.htmlUrl!!,
                    apkDownloadUrl = null
                )
            }
    }

    fun parseLatestSuccessfulWorkflowRun(repo: String, json: String): GitHubBuildInfo? =
        parseSuccessfulWorkflowRuns(repo, json).firstOrNull()
}

object GitHubUpdateManager {
    private const val UPDATES_SUBDIR = "updates"
    private const val UPDATE_APK_FILENAME = "update.apk"
    private const val UPDATE_PART_FILENAME = "update.apk.part"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()
    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val _uiState = MutableStateFlow(GitHubUpdateUiState())
    val uiState: StateFlow<GitHubUpdateUiState> = _uiState.asStateFlow()

    private var hasAutoCheckedForRepo: String? = null
    private var activeDownloadJob: Job? = null

    fun currentVersionSummary(): String = "v${BuildConfig.VERSION_NAME}"

    fun autoCheckIfNeeded(repoInput: String, context: Context? = null) {
        val normalized = normalizeGithubRepo(repoInput) ?: return
        if (hasAutoCheckedForRepo == normalized) return
        hasAutoCheckedForRepo = normalized
        checkForUpdates(normalized, context)
    }

    fun checkForUpdates(repoInput: String, context: Context? = null) {
        val normalized = normalizeGithubRepo(repoInput)
        if (normalized == null) {
            _uiState.update {
                it.copy(
                    status = GitHubCheckStatus.Error(
                        "Enter a valid GitHub repository (owner/repo) or URL."
                    )
                )
            }
            return
        }

        val appContext = context?.applicationContext
        cancelDownload()
        _uiState.update {
            it.copy(
                status = GitHubCheckStatus.Checking,
                lastCheckedRepo = normalized,
                downloadState = ApkDownloadState.Idle
            )
        }

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                fetchCheckResult(normalized)
            }
            if (result is GitHubCheckStatus.UpToDate && appContext != null) {
                withContext(Dispatchers.IO) {
                    clearCachedUpdates(appContext)
                }
            }
            _uiState.update { current ->
                current.copy(
                    status = result,
                    lastCheckedRepo = normalized,
                    downloadState = if (result is GitHubCheckStatus.UpdateAvailable) {
                        current.downloadState
                    } else {
                        ApkDownloadState.Idle
                    }
                )
            }
        }
    }

    fun ignoreUpdate(context: Context, build: GitHubBuildInfo) {
        cancelDownload()
        clearCachedUpdates(context)
        AppSettingsStore.ignoreGitHubRelease(
            context = context,
            publishedAt = build.publishedAt,
            tagOrVersion = build.tagOrVersion
        )
        _uiState.update {
            it.copy(
                status = GitHubCheckStatus.UpToDate(
                    repo = build.repo,
                    latestLabel = build.tagOrVersion,
                    changelogItems = build.changelogItems,
                    changelogEntries = build.changelogEntries
                ),
                downloadState = ApkDownloadState.Idle
            )
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
    }

    fun openUnknownSourcesSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return try {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun cancelDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        _uiState.update { current ->
            if (current.downloadState is ApkDownloadState.Downloading) {
                current.copy(downloadState = ApkDownloadState.Idle)
            } else {
                current
            }
        }
    }

    fun downloadUpdate(
        context: Context,
        build: GitHubBuildInfo,
        onReadyToInstall: ((ApkInstallResult) -> Unit)? = null
    ) {
        val url = build.apkDownloadUrl?.trim()
        if (url.isNullOrBlank()) {
            _uiState.update {
                it.copy(downloadState = ApkDownloadState.Error("This build has no direct APK download."))
            }
            return
        }
        if (!isTrustedApkDownloadUrl(url)) {
            _uiState.update {
                it.copy(downloadState = ApkDownloadState.Error("Refused untrusted download URL."))
            }
            return
        }

        val appContext = context.applicationContext
        activeDownloadJob?.cancel()
        _uiState.update {
            it.copy(
                downloadState = ApkDownloadState.Downloading(
                    progressPercent = null,
                    downloadedBytes = 0L,
                    totalBytes = -1L
                )
            )
        }

        activeDownloadJob = scope.launch {
            val result = withContext(Dispatchers.IO) {
                performApkDownload(appContext, url, build.tagOrVersion)
            }
            activeDownloadJob = null
            _uiState.update { it.copy(downloadState = result) }
            if (result is ApkDownloadState.ReadyToInstall && onReadyToInstall != null) {
                val installResult = launchApkInstaller(appContext, File(result.apkPath))
                onReadyToInstall(installResult)
            }
        }
    }

    private suspend fun performApkDownload(
        context: Context,
        url: String,
        versionLabel: String
    ): ApkDownloadState {
        val updatesDir = File(context.cacheDir, UPDATES_SUBDIR).apply { mkdirs() }
        val partFile = File(updatesDir, UPDATE_PART_FILENAME)
        val apkFile = File(updatesDir, UPDATE_APK_FILENAME)
        return try {
            clearCachedUpdates(context)
            updatesDir.mkdirs()

            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/octet-stream")
                .header("User-Agent", "DailyBoardgames-Android/${BuildConfig.VERSION_NAME}")
                .build()

            downloadClient.newCall(request).execute().use { response ->
                val finalUrl = response.request.url.toString()
                if (!isTrustedApkDownloadUrl(finalUrl)) {
                    return ApkDownloadState.Error("Refused redirect to an untrusted host.")
                }
                if (!response.isSuccessful) {
                    return ApkDownloadState.Error("Download failed (HTTP ${response.code}).")
                }
                val body = response.body
                    ?: return ApkDownloadState.Error("Download returned an empty response.")
                val totalBytes = body.contentLength()
                var downloaded = 0L
                var lastReportedPercent = -1
                var lastReportedBytes = 0L

                body.byteStream().use { input ->
                    partFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            if (!kotlin.coroutines.coroutineContext.isActive) {
                                throw CancellationException("Download cancelled")
                            }
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val percent = if (totalBytes > 0L) {
                                ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            } else {
                                null
                            }
                            val shouldReport = if (percent != null) {
                                percent != lastReportedPercent
                            } else {
                                downloaded - lastReportedBytes >= 128L * 1024L
                            }
                            if (shouldReport) {
                                if (percent != null) lastReportedPercent = percent
                                lastReportedBytes = downloaded
                                _uiState.update {
                                    it.copy(
                                        downloadState = ApkDownloadState.Downloading(
                                            progressPercent = percent,
                                            downloadedBytes = downloaded,
                                            totalBytes = totalBytes
                                        )
                                    )
                                }
                            }
                        }
                        output.flush()
                    }
                }

                if (downloaded <= 0L) {
                    partFile.delete()
                    return ApkDownloadState.Error("Downloaded file was empty.")
                }
                if (apkFile.exists()) apkFile.delete()
                if (!partFile.renameTo(apkFile)) {
                    partFile.copyTo(apkFile, overwrite = true)
                    partFile.delete()
                }
                verifyDownloadedApkCompatibility(context, apkFile)?.let { errorMessage ->
                    apkFile.delete()
                    return ApkDownloadState.Error(errorMessage)
                }
                ApkDownloadState.ReadyToInstall(
                    apkPath = apkFile.absolutePath,
                    versionLabel = versionLabel,
                    fileSizeBytes = apkFile.length()
                )
            }
        } catch (ce: CancellationException) {
            partFile.delete()
            throw ce
        } catch (e: Exception) {
            partFile.delete()
            ApkDownloadState.Error(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Download failed. Try again or use Browser."
            )
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): ApkInstallResult {
        val updatesDir = File(context.cacheDir, UPDATES_SUBDIR)
        val canonicalAllowedDir = runCatching { updatesDir.canonicalPath }.getOrNull()
        val canonicalTarget = runCatching { apkFile.canonicalPath }.getOrNull()
        if (canonicalAllowedDir == null ||
            canonicalTarget == null ||
            !canonicalTarget.startsWith(canonicalAllowedDir + File.separator) ||
            !apkFile.isFile ||
            apkFile.length() <= 0L
        ) {
            return ApkInstallResult.MissingFile
        }

        if (!canInstallPackages(context)) {
            return ApkInstallResult.NeedsPermission
        }

        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(installIntent)
            ApkInstallResult.Launched
        } catch (e: Exception) {
            ApkInstallResult.Failed(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not open Android's package installer."
            )
        }
    }

    private fun verifyDownloadedApkCompatibility(context: Context, apkFile: File): String? {
        val pm = context.packageManager
        val installedInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            }
        }.getOrNull() ?: return null

        val archiveInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNATURES)
            }
        }.getOrNull() ?: return "Downloaded file is not a valid APK."

        if (archiveInfo.packageName != context.packageName) {
            return "Downloaded APK is for a different app (${archiveInfo.packageName})."
        }

        val installedCerts = extractCertSha256Digests(installedInfo)
        val archiveCerts = extractCertSha256Digests(archiveInfo)
        if (installedCerts.isNotEmpty() && archiveCerts.isNotEmpty() && installedCerts != archiveCerts) {
            return "This APK is signed with a different key than the installed app, so Android can't install it as an update."
        }
        return null
    }

    private fun extractCertSha256Digests(packageInfo: PackageInfo): Set<String> {
        val rawSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = packageInfo.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
        } else {
            @Suppress("DEPRECATION")
            packageInfo.signatures
        } ?: return emptySet()

        val digest = MessageDigest.getInstance("SHA-256")
        return rawSignatures.mapNotNull { signature ->
            runCatching {
                digest.reset()
                digest.digest(signature.toByteArray()).joinToString("") { "%02x".format(it) }
            }.getOrNull()
        }.toSet()
    }

    fun clearCachedUpdatesIfIdle(context: Context) {
        val currentDownload = _uiState.value.downloadState
        if (activeDownloadJob?.isActive == true || currentDownload is ApkDownloadState.Downloading) {
            return
        }
        val appContext = context.applicationContext
        scope.launch(Dispatchers.IO) {
            clearCachedUpdates(appContext)
        }
    }

    fun clearCachedUpdates(context: Context) {
        runCatching {
            val updatesDir = File(context.cacheDir, UPDATES_SUBDIR)
            if (updatesDir.exists()) {
                updatesDir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    private fun fetchCheckResult(repo: String): GitHubCheckStatus {
        return try {
            val releases = fetchReleases(repo)
            val builds = if (releases.isNotEmpty()) {
                val workflowRuns = runCatching { fetchWorkflowRuns(repo) }.getOrDefault(emptyList())
                val latestRun = workflowRuns.firstOrNull()
                val latestRelease = releases.first()
                if (latestRun != null &&
                    compareIsoTimestamps(latestRun.publishedAt, latestRelease.publishedAt) > 0 &&
                    (latestRelease.runNumber == null || (latestRun.runNumber ?: 0L) > latestRelease.runNumber)
                ) {
                    listOf(latestRun) + releases
                } else {
                    releases
                }
            } else {
                fetchWorkflowRuns(repo)
            }

            val latestBuild = builds.firstOrNull()
                ?: return GitHubCheckStatus.Error(
                    "No GitHub Releases or successful workflow builds found for $repo."
                )

            val appSettings = AppSettingsStore.settings.value
            val pendingUpdate = buildPendingUpdateInfo(
                builds = builds,
                localVersionCode = BuildConfig.VERSION_CODE,
                localVersionName = BuildConfig.VERSION_NAME,
                localRunNumber = BuildConfig.CI_RUN_NUMBER,
                localCommitSha = BuildConfig.CI_COMMIT_SHA,
                localBuildTimestamp = BuildConfig.CI_BUILD_TIMESTAMP,
                ignoredBeforeTimestamp = appSettings.ignoredReleaseTimestamp,
                ignoredTagOrVersion = appSettings.ignoredReleaseTag
            )

            if (pendingUpdate != null) {
                GitHubCheckStatus.UpdateAvailable(pendingUpdate)
            } else {
                GitHubCheckStatus.UpToDate(
                    repo = repo,
                    latestLabel = latestBuild.tagOrVersion,
                    changelogItems = latestBuild.changelogItems,
                    changelogEntries = latestBuild.changelogEntries
                )
            }
        } catch (e: Exception) {
            GitHubCheckStatus.Error(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not reach GitHub. Check your network connection."
            )
        }
    }

    private fun fetchReleases(repo: String): List<GitHubBuildInfo> {
        val request = Request.Builder()
            .url("https://api.github.com/repos/$repo/releases?per_page=100")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "DailyBoardgames-Android/${BuildConfig.VERSION_NAME}")
            .build()

        client.newCall(request).execute().use { response ->
            if (response.code == 404) return emptyList()
            if (!response.isSuccessful) {
                throw IllegalStateException("GitHub API error (${response.code}) checking releases.")
            }
            val body = response.body?.string().orEmpty()
            return GitHubApiParser.parseSortedReleases(repo, body)
        }
    }

    private fun fetchWorkflowRuns(repo: String): List<GitHubBuildInfo> {
        val request = Request.Builder()
            .url("https://api.github.com/repos/$repo/actions/runs?status=completed&per_page=30")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "DailyBoardgames-Android/${BuildConfig.VERSION_NAME}")
            .build()

        client.newCall(request).execute().use { response ->
            if (response.code == 404) return emptyList()
            if (!response.isSuccessful) {
                throw IllegalStateException("GitHub API error (${response.code}) checking workflow builds.")
            }
            val body = response.body?.string().orEmpty()
            return GitHubApiParser.parseSuccessfulWorkflowRuns(repo, body)
        }
    }

    fun openExternalUrl(context: Context, url: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
