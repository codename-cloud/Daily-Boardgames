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
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

object GitHubUpdateManager {
    private const val UPDATES_SUBDIR = "updates"
    private const val UPDATE_APK_FILENAME = "update.apk"
    private const val UPDATE_PART_FILENAME = "update.apk.part"
    private const val MAX_APK_BYTES = 150L * 1024L * 1024L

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
    private var activeCheckJob: Job? = null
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
        activeCheckJob?.cancel()
        cancelDownload()
        _uiState.update {
            it.copy(
                status = GitHubCheckStatus.Checking,
                lastCheckedRepo = normalized,
                downloadState = ApkDownloadState.Idle
            )
        }

        val checkJob = scope.launch {
            val result = withContext(Dispatchers.IO) {
                fetchCheckResult(normalized)
            }
            if (!isActive) return@launch
            if (result is GitHubCheckStatus.UpToDate && appContext != null) {
                withContext(Dispatchers.IO) {
                    clearCachedUpdates(appContext)
                }
            }
            if (!isActive) return@launch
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
        activeCheckJob = checkJob
        checkJob.invokeOnCompletion {
            if (activeCheckJob === checkJob) {
                activeCheckJob = null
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

        val job = scope.launch {
            val result = withContext(Dispatchers.IO) {
                performApkDownload(appContext, url, build.tagOrVersion)
            }
            if (!isActive) return@launch
            _uiState.update { it.copy(downloadState = result) }
            if (result is ApkDownloadState.ReadyToInstall && onReadyToInstall != null) {
                val installResult = launchApkInstaller(appContext, File(result.apkPath))
                onReadyToInstall(installResult)
            }
        }
        activeDownloadJob = job
        job.invokeOnCompletion {
            if (activeDownloadJob === job) {
                activeDownloadJob = null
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

            val call = downloadClient.newCall(request)
            val cancelHandle = kotlin.coroutines.coroutineContext[Job]?.invokeOnCompletion { cause ->
                if (cause is CancellationException) {
                    call.cancel()
                }
            }
            try {
                call.execute().use { response ->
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
                    if (totalBytes > MAX_APK_BYTES) {
                        return ApkDownloadState.Error("Update file is too large to download safely.")
                    }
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
                                downloaded += read
                                if (downloaded > MAX_APK_BYTES) {
                                    partFile.delete()
                                    return ApkDownloadState.Error("Update file is too large to download safely.")
                                }
                                output.write(buffer, 0, read)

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
                    verifyDownloadedApkCompatibility(context, partFile)?.let { errorMessage ->
                        partFile.delete()
                        return ApkDownloadState.Error(errorMessage)
                    }
                    if (apkFile.exists()) apkFile.delete()
                    if (!partFile.renameTo(apkFile)) {
                        partFile.copyTo(apkFile, overwrite = true)
                        partFile.delete()
                    }
                    ApkDownloadState.ReadyToInstall(
                        apkPath = apkFile.absolutePath,
                        versionLabel = versionLabel,
                        fileSizeBytes = apkFile.length()
                    )
                }
            } finally {
                cancelHandle?.dispose()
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
        }.getOrNull() ?: return "Could not verify the installed app signature."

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
        if (installedCerts.isEmpty() || archiveCerts.isEmpty()) {
            return "Could not verify APK signing certificates."
        }
        if (installedCerts != archiveCerts) {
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

    private suspend fun fetchCheckResult(repo: String): GitHubCheckStatus {
        return try {
            val releases = fetchReleases(repo)
            val builds = if (releases.isNotEmpty()) {
                val workflowRuns = try {
                    fetchWorkflowRuns(repo)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    emptyList()
                }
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
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            GitHubCheckStatus.Error(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not reach GitHub. Check your network connection."
            )
        }
    }

    private suspend fun fetchReleases(repo: String): List<GitHubBuildInfo> {
        val request = Request.Builder()
            .url("https://api.github.com/repos/$repo/releases?per_page=100")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "DailyBoardgames-Android/${BuildConfig.VERSION_NAME}")
            .build()

        val call = client.newCall(request)
        val cancelHandle = kotlin.coroutines.coroutineContext[Job]?.invokeOnCompletion { cause ->
            if (cause is CancellationException) {
                call.cancel()
            }
        }
        return try {
            call.execute().use { response ->
                if (response.code == 404) return emptyList()
                if (!response.isSuccessful) {
                    throw IllegalStateException("GitHub API error (${response.code}) checking releases.")
                }
                val body = response.body?.string().orEmpty()
                GitHubApiParser.parseSortedReleases(repo, body)
            }
        } finally {
            cancelHandle?.dispose()
        }
    }

    private suspend fun fetchWorkflowRuns(repo: String): List<GitHubBuildInfo> {
        val request = Request.Builder()
            .url("https://api.github.com/repos/$repo/actions/runs?status=completed&per_page=30")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "DailyBoardgames-Android/${BuildConfig.VERSION_NAME}")
            .build()

        val call = client.newCall(request)
        val cancelHandle = kotlin.coroutines.coroutineContext[Job]?.invokeOnCompletion { cause ->
            if (cause is CancellationException) {
                call.cancel()
            }
        }
        return try {
            call.execute().use { response ->
                if (response.code == 404) return emptyList()
                if (!response.isSuccessful) {
                    throw IllegalStateException("GitHub API error (${response.code}) checking workflow builds.")
                }
                val body = response.body?.string().orEmpty()
                GitHubApiParser.parseSuccessfulWorkflowRuns(repo, body)
            }
        } finally {
            cancelHandle?.dispose()
        }
    }

    fun openExternalUrl(context: Context, url: String): Boolean {
        val uri = runCatching { Uri.parse(url.trim()) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrBlank()) {
            return false
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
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
