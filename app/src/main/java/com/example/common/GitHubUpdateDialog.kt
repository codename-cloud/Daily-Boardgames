package com.example.common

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
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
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
    var canInstallUnknownApps by remember {
        mutableStateOf(GitHubUpdateManager.canInstallPackages(context))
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
                    text = stringResource(R.string.update_dialog_title),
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isOledMode) Color(0xFF0A0D14) else colors.screenBackground.copy(alpha = 0.7f))
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp))
                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("installed_build_field")
                    ) {
                        Text(
                            text = stringResource(R.string.update_installed_label),
                            fontSize = 10.5.sp,
                            color = colors.secondaryText
                        )
                        Text(
                            text = GitHubUpdateManager.currentVersionSummary(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = {
                            browserLaunchError = null
                            GitHubUpdateManager.checkForUpdates(configuredRepo, context)
                        },
                        enabled = configuredRepo.isNotBlank() && updateState.status !is GitHubCheckStatus.Checking,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("check_github_updates_button"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = if (updateState.status is GitHubCheckStatus.Checking) {
                                stringResource(R.string.update_checking_short)
                            } else {
                                stringResource(R.string.update_check_action)
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }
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
                                    stringResource(R.string.update_idle_linked, configuredRepo)
                                } else {
                                    stringResource(R.string.update_idle_unlinked)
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
                                    text = stringResource(R.string.update_checking_message),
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
                                            text = stringResource(R.string.update_up_to_date_title),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = colors.primaryText
                                        )
                                        Text(
                                            text = stringResource(R.string.update_up_to_date_latest, status.repo, status.latestLabel),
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
                                        heading = stringResource(R.string.update_latest_build_changes),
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
                                                stringResource(R.string.update_new_release, build.tagOrVersion)
                                            } else {
                                                stringResource(R.string.update_new_build, build.tagOrVersion)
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
                                        heading = stringResource(R.string.update_whats_new),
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
                                                    stringResource(
                                                        R.string.update_downloading_pct,
                                                        downloadState.progressPercent,
                                                        formatApkByteSize(downloadState.downloadedBytes),
                                                        formatApkByteSize(downloadState.totalBytes)
                                                    )
                                                } else {
                                                    stringResource(
                                                        R.string.update_downloading_bytes,
                                                        formatApkByteSize(downloadState.downloadedBytes)
                                                    )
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
                                                    Text(stringResource(R.string.action_cancel))
                                                }
                                            }
                                        }

                                        is ApkDownloadState.ReadyToInstall -> {
                                            if (!canInstallUnknownApps) {
                                                Text(
                                                    text = stringResource(
                                                        R.string.update_needs_permission_msg,
                                                        formatApkByteSize(downloadState.fileSizeBytes)
                                                    ),
                                                    fontSize = 12.sp,
                                                    lineHeight = 16.sp,
                                                    color = colors.secondaryText
                                                )
                                                Button(
                                                    onClick = {
                                                        installError = null
                                                        if (!GitHubUpdateManager.openUnknownSourcesSettings(context)) {
                                                            installError = context.getString(R.string.update_permission_error)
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
                                                        text = stringResource(R.string.update_allow_installs),
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    text = stringResource(
                                                        R.string.update_ready_to_install,
                                                        downloadState.versionLabel,
                                                        formatApkByteSize(downloadState.fileSizeBytes)
                                                    ),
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
                                                                installError = context.getString(R.string.update_missing_file_retrying)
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
                                                        text = stringResource(R.string.update_install_action),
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
                                                                installError = context.getString(R.string.update_missing_file)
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
                                                        stringResource(R.string.update_retry_download_install)
                                                    } else {
                                                        stringResource(R.string.update_download_install)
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

                                    val browserCd = stringResource(R.string.update_browser_cd)
                                    val changesCd = stringResource(R.string.update_changes_cd)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                val opened = GitHubUpdateManager.openExternalUrl(context, fallbackBrowserUrl)
                                                if (!opened) {
                                                    browserLaunchError = context.getString(R.string.update_no_browser_error, fallbackBrowserUrl)
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .semantics { contentDescription = browserCd }
                                                .testTag("open_github_update_button"),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .padding(end = 5.dp)
                                                    .size(15.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.update_browser_label),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val opened = GitHubUpdateManager.openExternalUrl(context, build.browserUrl)
                                                if (!opened) {
                                                    browserLaunchError = context.getString(R.string.update_no_browser_error, build.browserUrl)
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .semantics { contentDescription = changesCd }
                                                .testTag("view_github_release_button"),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Description,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .padding(end = 5.dp)
                                                    .size(15.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.update_changes_label),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            val opened = GitHubUpdateManager.openExternalUrl(context, fallbackBrowserUrl)
                                            if (!opened) {
                                                browserLaunchError = context.getString(R.string.update_no_browser_error, fallbackBrowserUrl)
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
                                                stringResource(R.string.update_open_release_github)
                                            } else {
                                                stringResource(R.string.update_open_workflow_github)
                                            },
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                TextButton(
                                    onClick = {
                                        installError = null
                                        GitHubUpdateManager.ignoreUpdate(context, build)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("ignore_github_update_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.update_ignore_action),
                                        color = colors.secondaryText,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp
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
                    text = stringResource(R.string.update_footer_note),
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    color = colors.secondaryText
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_github_update_dialog")
            ) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

