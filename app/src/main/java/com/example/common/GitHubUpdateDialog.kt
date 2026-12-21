package com.example.common

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import java.io.File

@Composable
fun GitHubUpdateDialog(
    isOledMode: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val settings by AppSettingsStore.settings.collectAsStateWithLifecycle()
    val updateState by GitHubUpdateManager.uiState.collectAsStateWithLifecycle()
    val colors = rememberArcadeThemeColors(isOledMode)

    val configuredRepo = settings.githubRepo
    var browserLaunchError by remember { mutableStateOf<String?>(null) }
    var installError by remember { mutableStateOf<String?>(null) }
    var backupStatusMessage by remember { mutableStateOf<String?>(null) }
    var backupStatusIsError by remember { mutableStateOf(false) }
    var canInstallUnknownApps by remember {
        mutableStateOf(GitHubUpdateManager.canInstallPackages(context))
    }
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val result = BackupRestoreManager.exportToUri(context, uri)
            backupStatusMessage = result.message
            backupStatusIsError = !result.success
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canInstallUnknownApps = GitHubUpdateManager.canInstallPackages(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2563EB).copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = Color(0xFF60A5FA),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "GitHub Updates",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = colors.primaryText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("github_update_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = GitHubUpdateManager.currentVersionSummary(),
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("Installed Build") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = colors.primaryText,
                        disabledBorderColor = colors.cardBorder,
                        disabledLabelColor = colors.secondaryText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("installed_build_field")
                )

                Button(
                    onClick = {
                        browserLaunchError = null
                        GitHubUpdateManager.checkForUpdates(configuredRepo, context)
                    },
                    enabled = configuredRepo.isNotBlank() && updateState.status !is GitHubCheckStatus.Checking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("check_github_updates_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(18.dp)
                    )
                    Text(
                        text = if (updateState.status is GitHubCheckStatus.Checking) {
                            "Checking GitHub..."
                        } else {
                            "Check for Updates"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }

                when (val status = updateState.status) {
                    is GitHubCheckStatus.Idle -> {
                        UpdateStatusCard(
                            isOledMode = isOledMode,
                            colors = colors,
                            borderColor = colors.cardBorder
                        ) {
                            Text(
                                text = if (configuredRepo.isNotBlank()) {
                                    "Linked to $configuredRepo on GitHub. Tap Check for Updates to check for newer releases or workflow builds."
                                } else {
                                    "Install an APK built from GitHub Actions or Releases to link this app automatically to its repository."
                                },
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = colors.secondaryText
                            )
                        }
                    }

                    is GitHubCheckStatus.Checking -> {
                        UpdateStatusCard(
                            isOledMode = isOledMode,
                            colors = colors,
                            borderColor = Color(0xFF3B82F6).copy(alpha = 0.5f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Checking GitHub releases & workflow builds...",
                                    fontSize = 12.5.sp,
                                    color = colors.primaryText
                                )
                            }
                        }
                    }

                    is GitHubCheckStatus.UpToDate -> {
                        UpdateStatusCard(
                            isOledMode = isOledMode,
                            colors = colors,
                            borderColor = Color(0xFF16A34A).copy(alpha = 0.6f)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF22C55E),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "You're up to date!",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = colors.primaryText
                                        )
                                        Text(
                                            text = "Latest on ${status.repo}: ${status.latestLabel}",
                                            fontSize = 12.sp,
                                            color = colors.secondaryText
                                        )
                                    }
                                }

                                val upToDateEntries = status.changelogEntries.ifEmpty {
                                    status.changelogItems.map { ChangelogEntry(it) }
                                }
                                if (upToDateEntries.isNotEmpty()) {
                                    ChangelogListSection(
                                        heading = "Latest Build Changes",
                                        items = upToDateEntries,
                                        colors = colors,
                                        isOledMode = isOledMode
                                    )
                                }
                            }
                        }
                    }

                    is GitHubCheckStatus.UpdateAvailable -> {
                        val build = status.build
                        UpdateStatusCard(
                            isOledMode = isOledMode,
                            colors = colors,
                            borderColor = Color(0xFF2563EB)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudDownload,
                                        contentDescription = null,
                                        tint = Color(0xFF60A5FA),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = if (build.source == GitHubBuildInfo.Source.RELEASE) {
                                                "New Release Available: ${build.tagOrVersion}"
                                            } else {
                                                "New Build Available: ${build.tagOrVersion}"
                                            },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = colors.primaryText
                                        )
                                        val meta = listOfNotNull(
                                            build.runNumber?.let { "Build #$it" },
                                            build.commitSha?.takeIf { it.isNotBlank() }?.let { "commit $it" }
                                        ).joinToString(" • ")
                                        if (meta.isNotBlank()) {
                                            Text(
                                                text = meta,
                                                fontSize = 11.5.sp,
                                                color = colors.secondaryText
                                            )
                                        }
                                    }
                                }

                                val versionChangelogs = build.releaseChangelogs.ifEmpty {
                                    val fallbackEntries = build.changelogEntries.ifEmpty {
                                        build.changelogItems.map { ChangelogEntry(it) }.ifEmpty {
                                            build.notes.takeIf { it.isNotBlank() }
                                                ?.let { listOf(ChangelogEntry(it)) }
                                                .orEmpty()
                                        }
                                    }
                                    if (fallbackEntries.isEmpty()) {
                                        emptyList()
                                    } else {
                                        listOf(
                                            VersionChangelog(
                                                versionLabel = build.tagOrVersion,
                                                title = build.title,
                                                entries = fallbackEntries
                                            )
                                        )
                                    }
                                }
                                if (versionChangelogs.isNotEmpty()) {
                                    MultiVersionChangelogSection(
                                        heading = "What's New",
                                        changelogs = versionChangelogs,
                                        colors = colors,
                                        isOledMode = isOledMode
                                    )
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                val downloadState = updateState.downloadState
                                val directApkUrl = build.apkDownloadUrl
                                val fallbackBrowserUrl = directApkUrl ?: build.browserUrl

                                if (directApkUrl != null) {
                                    when (downloadState) {
                                        is ApkDownloadState.Downloading -> {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(colors.cardBackground.copy(alpha = 0.7f))
                                                    .border(1.dp, colors.cardBorder, RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                                                    .testTag("github_update_download_progress"),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                val progressText = if (downloadState.progressPercent != null && downloadState.totalBytes > 0L) {
                                                    "Downloading ${downloadState.progressPercent}% (${formatApkByteSize(downloadState.downloadedBytes)} / ${formatApkByteSize(downloadState.totalBytes)})"
                                                } else {
                                                    "Downloading ${formatApkByteSize(downloadState.downloadedBytes)}..."
                                                }
                                                Text(
                                                    text = progressText,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.primaryText
                                                )
                                                if (downloadState.progressPercent != null) {
                                                    LinearProgressIndicator(
                                                        progress = { downloadState.progressPercent / 100f },
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(6.dp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                    )
                                                } else {
                                                    LinearProgressIndicator(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(6.dp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                    )
                                                }
                                                TextButton(
                                                    onClick = { GitHubUpdateManager.cancelDownload() },
                                                    modifier = Modifier
                                                        .align(Alignment.End)
                                                        .testTag("cancel_github_download_button")
                                                ) {
                                                    Text("Cancel")
                                                }
                                            }
                                        }

                                        is ApkDownloadState.ReadyToInstall -> {
                                            if (!canInstallUnknownApps) {
                                                Text(
                                                    text = "Update downloaded (${formatApkByteSize(downloadState.fileSizeBytes)}). Allow \"Install unknown apps\" once to install it directly.",
                                                    fontSize = 12.sp,
                                                    lineHeight = 16.sp,
                                                    color = colors.secondaryText
                                                )
                                                Button(
                                                    onClick = {
                                                        installError = null
                                                        if (!GitHubUpdateManager.openUnknownSourcesSettings(context)) {
                                                            installError = "Could not open install permission settings."
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = Color(0xFF2563EB)
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("allow_unknown_apps_button"),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        text = "Allow App Installs",
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    text = "Ready to install ${downloadState.versionLabel} (${formatApkByteSize(downloadState.fileSizeBytes)}).",
                                                    fontSize = 12.sp,
                                                    color = colors.secondaryText
                                                )
                                                Button(
                                                    onClick = {
                                                        installError = null
                                                        when (val res = GitHubUpdateManager.launchApkInstaller(context, File(downloadState.apkPath))) {
                                                            ApkInstallResult.Launched -> Unit
                                                            ApkInstallResult.NeedsPermission -> {
                                                                canInstallUnknownApps = false
                                                            }
                                                            ApkInstallResult.MissingFile -> {
                                                                installError = "Downloaded file is missing. Tap Download again."
                                                                GitHubUpdateManager.downloadUpdate(context, build) { autoRes ->
                                                                    if (autoRes is ApkInstallResult.NeedsPermission) {
                                                                        canInstallUnknownApps = false
                                                                    } else if (autoRes is ApkInstallResult.Failed) {
                                                                        installError = autoRes.message
                                                                    }
                                                                }
                                                            }
                                                            is ApkInstallResult.Failed -> {
                                                                installError = res.message
                                                            }
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = Color(0xFF16A34A)
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("install_github_update_button"),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.InstallMobile,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier
                                                            .padding(end = 6.dp)
                                                            .size(18.dp)
                                                    )
                                                    Text(
                                                        text = "Install Update",
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }

                                        is ApkDownloadState.Idle,
                                        is ApkDownloadState.Error -> {
                                            if (downloadState is ApkDownloadState.Error) {
                                                Text(
                                                    text = downloadState.message,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    browserLaunchError = null
                                                    installError = null
                                                    GitHubUpdateManager.downloadUpdate(context, build) { res ->
                                                        when (res) {
                                                            ApkInstallResult.Launched -> Unit
                                                            ApkInstallResult.NeedsPermission -> {
                                                                canInstallUnknownApps = false
                                                            }
                                                            ApkInstallResult.MissingFile -> {
                                                                installError = "Downloaded APK could not be found."
                                                            }
                                                            is ApkInstallResult.Failed -> {
                                                                installError = res.message
                                                            }
                                                        }
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(0xFF16A34A)
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("download_install_github_update_button"),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CloudDownload,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier
                                                        .padding(end = 6.dp)
                                                        .size(18.dp)
                                                )
                                                Text(
                                                    text = if (downloadState is ApkDownloadState.Error) {
                                                        "Retry Download & Install"
                                                    } else {
                                                        "Download & Install Update"
                                                    },
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    installError?.let { err ->
                                        Text(
                                            text = err,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                val opened = GitHubUpdateManager.openExternalUrl(context, fallbackBrowserUrl)
                                                if (!opened) {
                                                    browserLaunchError = "No browser app found to open $fallbackBrowserUrl"
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("open_github_update_button"),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .padding(end = 6.dp)
                                                    .size(16.dp)
                                            )
                                            Text(
                                                text = "Download APK in Browser",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val opened = GitHubUpdateManager.openExternalUrl(context, build.browserUrl)
                                                if (!opened) {
                                                    browserLaunchError = "No browser app found to open ${build.browserUrl}"
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("view_github_release_button"),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Description,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .padding(end = 6.dp)
                                                    .size(16.dp)
                                            )
                                            Text(
                                                text = "View Release Notes on GitHub",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            val opened = GitHubUpdateManager.openExternalUrl(context, fallbackBrowserUrl)
                                            if (!opened) {
                                                browserLaunchError = "No browser app found to open $fallbackBrowserUrl"
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF16A34A)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("open_github_update_button"),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier
                                                .padding(end = 6.dp)
                                                .size(16.dp)
                                        )
                                        Text(
                                            text = if (build.source == GitHubBuildInfo.Source.RELEASE) {
                                                "Open Release on GitHub"
                                            } else {
                                                "Open Workflow Run on GitHub"
                                            },
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        backupStatusMessage = null
                                        exportBackupLauncher.launch(BackupRestoreManager.suggestedFileName())
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("pre_update_backup_button"),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Save,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .size(16.dp)
                                    )
                                    Text(
                                        text = "Back Up Streaks & Stats",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                backupStatusMessage?.let { msg ->
                                    Text(
                                        text = msg,
                                        fontSize = 11.5.sp,
                                        color = if (backupStatusIsError) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            Color(0xFF22C55E)
                                        },
                                        modifier = Modifier.testTag("pre_update_backup_status")
                                    )
                                }

                                TextButton(
                                    onClick = {
                                        installError = null
                                        GitHubUpdateManager.ignoreUpdate(context, build)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ignore_github_update_button")
                                ) {
                                    Text(
                                        text = "Ignore This Update",
                                        color = colors.secondaryText,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    is GitHubCheckStatus.Error -> {
                        UpdateStatusCard(
                            isOledMode = isOledMode,
                            colors = colors,
                            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = status.message,
                                    fontSize = 12.5.sp,
                                    color = colors.primaryText
                                )
                            }
                        }
                    }
                }

                browserLaunchError?.let { err ->
                    Text(
                        text = err,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Text(
                    text = "Downloads release APKs directly from GitHub into app cache and launches Android's installer. Updated APKs must use the same signing key as this install.",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = colors.secondaryText
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_github_update_dialog")
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun ChangelogListSection(
    heading: String,
    items: List<ChangelogEntry>,
    colors: ArcadeThemeColors,
    isOledMode: Boolean
) {
    MultiVersionChangelogSection(
        heading = heading,
        changelogs = listOf(VersionChangelog(versionLabel = "", title = "", entries = items)),
        colors = colors,
        isOledMode = isOledMode
    )
}

@Composable
private fun MultiVersionChangelogSection(
    heading: String,
    changelogs: List<VersionChangelog>,
    colors: ArcadeThemeColors,
    isOledMode: Boolean
) {
    val showVersionHeaders = changelogs.size > 1
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isOledMode) Color(0xFF121826) else colors.cardBackground.copy(alpha = 0.7f))
            .border(1.dp, colors.cardBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("github_update_changelog"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = heading,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = colors.primaryText
            )
            if (showVersionHeaders) {
                Text(
                    text = "${changelogs.size} releases",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = Color(0xFF60A5FA)
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 260.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            changelogs.forEachIndexed { index, release ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (showVersionHeaders && release.versionLabel.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF2563EB).copy(alpha = if (index == 0) 0.24f else 0.14f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = release.versionLabel,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    color = Color(0xFF60A5FA)
                                )
                            }
                            if (index == 0) {
                                Text(
                                    text = "Newest",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF22C55E)
                                )
                            }
                        }
                    }
                    release.entries.forEach { entry ->
                        val isSubBullet = entry.indentLevel > 0
                        Row(
                            modifier = Modifier.padding(start = if (isSubBullet) 16.dp else 0.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = if (isSubBullet) "◦" else "•",
                                fontSize = if (isSubBullet) 11.5.sp else 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSubBullet) Color(0xFF60A5FA).copy(alpha = 0.75f) else Color(0xFF60A5FA)
                            )
                            Text(
                                text = entry.text,
                                fontSize = if (isSubBullet) 11.5.sp else 12.sp,
                                lineHeight = if (isSubBullet) 16.5.sp else 17.sp,
                                color = if (isSubBullet) colors.secondaryText else colors.primaryText.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
                if (index < changelogs.lastIndex) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = colors.cardBorder.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateStatusCard(
    isOledMode: Boolean,
    colors: ArcadeThemeColors,
    borderColor: Color,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isOledMode) Color(0xFF0A0D14) else colors.screenBackground.copy(alpha = 0.7f))
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        content()
    }
}
