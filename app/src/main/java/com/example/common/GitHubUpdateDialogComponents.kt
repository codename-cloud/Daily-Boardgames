package com.example.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily

@Composable
internal fun ChangelogListSection(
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
internal fun MultiVersionChangelogSection(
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
                    text = stringResource(R.string.update_releases_count, changelogs.size),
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
                                    text = stringResource(R.string.update_newest_badge),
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
internal fun UpdateStatusCard(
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
