package com.example.nonogram

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.ResetStatsConfirmationDialog
import com.example.common.ResolvedBoardThemeColors
import com.example.common.formatGameTime
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily

@Composable
internal fun NonogramFillIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(15.dp)
            .background(tint)
    )
}

@Composable
internal fun NonogramCrossIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(15.dp)) {
        val stroke = 2.4.dp.toPx()
        val inset = stroke / 2f
        drawLine(
            color = tint,
            start = Offset(inset, inset),
            end = Offset(size.width - inset, size.height - inset),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(size.width - inset, inset),
            end = Offset(inset, size.height - inset),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun NonogramToolToggleButton(
    label: String,
    iconContent: @Composable (Color) -> Unit,
    selected: Boolean,
    selectedBg: Color,
    isDark: Boolean,
    isOledMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    boardThemeColors: ResolvedBoardThemeColors? = null
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val effectiveOled = isDark && isOledMode
    val bg = when {
        selected -> selectedBg
        boardThemeColors != null -> boardThemeColors.surfaceBackground
        effectiveOled -> Color(0xFF1D222B)
        isDark -> Color(0xFF1E293B)
        else -> Color.White
    }
    val border = when {
        selected -> selectedBg
        boardThemeColors != null -> boardThemeColors.borderColor
        effectiveOled -> Color(0xFF334155)
        isDark -> Color(0xFF475569)
        else -> Color(0xFF94A3B8)
    }
    val contentColor = if (selected) Color.White else colors.primaryText
    val shape = CircleShape

    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.5.dp, border, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        iconContent(contentColor)
        Text(
            text = label,
            color = contentColor,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.5.sp
        )
    }
}

@Composable
internal fun NonogramSecondaryActionButton(
    label: String,
    isOledMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    accentColor: Color? = null,
    boardThemeColors: ResolvedBoardThemeColors? = null
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode
    val colors = rememberArcadeThemeColors(isOledMode)
    val bg = when {
        !enabled -> colors.pillInactiveBg.copy(alpha = 0.45f)
        selected -> accentColor ?: colors.pillActiveBg
        boardThemeColors != null -> boardThemeColors.surfaceBackground
        effectiveOled -> Color(0xFF1D222B)
        isDark -> Color(0xFF1E293B)
        else -> Color.White
    }
    val border = when {
        !enabled -> Color.Transparent
        selected -> accentColor ?: colors.pillActiveBg
        boardThemeColors != null -> boardThemeColors.borderColor
        effectiveOled -> Color(0xFF334155)
        isDark -> Color(0xFF475569)
        else -> Color(0xFF94A3B8)
    }
    val textColor = when {
        !enabled -> colors.pillInactiveText.copy(alpha = 0.4f)
        selected -> Color.White
        else -> colors.primaryText
    }
    val shape = CircleShape

    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.5.dp, border, shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            color = textColor,
            fontFamily = OutfitFontFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
internal fun NonogramStatsDialog(
    stats: Map<NonogramDifficulty, NonogramStats>,
    initialDifficulty: NonogramDifficulty = NonogramDifficulty.EASY,
    isOledMode: Boolean,
    onReset: (NonogramDifficulty) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    var selectedTab by remember(initialDifficulty) { mutableStateOf(initialDifficulty) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val current = stats[selectedTab] ?: NonogramStats()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = stringResource(R.string.stats_dialog_title, stringResource(R.string.game_title_nonogram)),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.primaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                TabRow(
                    selectedTabIndex = NonogramDifficulty.entries.indexOf(selectedTab),
                    containerColor = Color.Transparent
                ) {
                    NonogramDifficulty.entries.forEach { diff ->
                        Tab(
                            selected = selectedTab == diff,
                            onClick = { selectedTab = diff }
                        ) {
                            Text(
                                text = diff.shortLabel,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == diff) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == diff) colors.primaryText else colors.secondaryText,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isOledMode) Color(0xFF1A1A1A) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NonogramStatRow(stringResource(R.string.stats_puzzles_played), current.played.toString(), colors.secondaryText, colors.primaryText)
                        NonogramStatRow(stringResource(R.string.stats_puzzles_solved), current.won.toString(), colors.secondaryText, colors.primaryText)
                        NonogramStatRow(stringResource(R.string.stats_win_rate), "${current.winPercentage}%", colors.secondaryText, colors.primaryText)
                        NonogramStatRow(stringResource(R.string.stats_best_time), current.bestTimeSeconds?.let(::formatGameTime) ?: "—", colors.secondaryText, colors.primaryText)
                        NonogramStatRow(stringResource(R.string.stats_current_streak), current.currentStreak.toString(), colors.secondaryText, colors.primaryText)
                        NonogramStatRow(stringResource(R.string.stats_best_streak), current.maxStreak.toString(), colors.secondaryText, colors.primaryText)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                com.example.common.DailyChallengeCalendarCard(
                    game = com.example.home.GameDestination.NONOGRAM,
                    variantKeys = setOf(selectedTab.name),
                    isOledMode = isOledMode
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.testTag("reset_stats_button")
                    ) {
                        Text(stringResource(R.string.action_reset_category), color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_stats_button")
            ) {
                Text(stringResource(R.string.action_close))
            }
        }
    )

    if (showResetConfirm) {
        ResetStatsConfirmationDialog(
            categoryLabel = selectedTab.shortLabel,
            isOledMode = isOledMode,
            onConfirm = {
                showResetConfirm = false
                onReset(selectedTab)
            },
            onDismiss = { showResetConfirm = false }
        )
    }
}

@Composable
private fun NonogramStatRow(label: String, value: String, labelColor: Color, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = labelColor)
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}
