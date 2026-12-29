package com.example.minesweeper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.OutfitFontFamily
import com.example.common.DailyChallengeCalendarCard
import com.example.common.ResetStatsConfirmationDialog
import com.example.common.formatGameTime
import com.example.common.rememberArcadeThemeColors
import com.example.home.GameDestination
import com.example.minesweeper.data.DifficultyStats
import com.example.minesweeper.model.DifficultyType
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun StatsDialog(
    stats: Map<DifficultyType, DifficultyStats>,
    initialDifficulty: DifficultyType = DifficultyType.BEGINNER,
    isOledMode: Boolean = false,
    onResetStats: (DifficultyType) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val effectiveOledMode = LocalIsDarkTheme.current && isOledMode
    var selectedTab by remember(initialDifficulty) { mutableStateOf(initialDifficulty) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val currentStats = stats[selectedTab] ?: DifficultyStats()

    val tabs = listOf(
        DifficultyType.BEGINNER to stringResource(R.string.minesweeper_diff_beginner),
        DifficultyType.INTERMEDIATE to stringResource(R.string.minesweeper_diff_intermediate),
        DifficultyType.EXPERT to stringResource(R.string.minesweeper_diff_expert)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = stringResource(R.string.stats_dialog_title, stringResource(R.string.game_title_minesweeper)),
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
                    .testTag("stats_dialog")
            ) {
                TabRow(
                    selectedTabIndex = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0),
                    containerColor = Color.Transparent
                ) {
                    for (tab in tabs) {
                        val isSelected = selectedTab == tab.first
                        Tab(
                            selected = isSelected,
                            onClick = { selectedTab = tab.first }
                        ) {
                            Text(
                                text = tab.second,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) colors.primaryText else colors.secondaryText,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (effectiveOledMode) {
                            Color(0xFF1A1A1A)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatRow(
                            label = stringResource(R.string.stats_games_played),
                            value = currentStats.played.toString(),
                            labelColor = colors.secondaryText,
                            valueColor = colors.primaryText
                        )
                        StatRow(
                            label = stringResource(R.string.stats_games_won),
                            value = currentStats.won.toString(),
                            labelColor = colors.secondaryText,
                            valueColor = colors.primaryText
                        )
                        StatRow(
                            label = stringResource(R.string.stats_win_rate),
                            value = "${currentStats.winPercentage}%",
                            labelColor = colors.secondaryText,
                            valueColor = colors.primaryText
                        )
                        StatRow(
                            label = stringResource(R.string.stats_best_time),
                            value = currentStats.bestTimeSeconds?.let(::formatGameTime) ?: "—",
                            labelColor = colors.secondaryText,
                            valueColor = colors.primaryText
                        )
                        StatRow(
                            label = stringResource(R.string.stats_current_streak),
                            value = currentStats.currentStreak.toString(),
                            labelColor = colors.secondaryText,
                            valueColor = colors.primaryText
                        )
                        StatRow(
                            label = stringResource(R.string.stats_best_streak),
                            value = currentStats.maxStreak.toString(),
                            labelColor = colors.secondaryText,
                            valueColor = colors.primaryText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                DailyChallengeCalendarCard(
                    game = GameDestination.MINESWEEPER,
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
                        Text(
                            text = stringResource(R.string.action_reset_category),
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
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
        val categoryName = tabs.firstOrNull { it.first == selectedTab }?.second
        ResetStatsConfirmationDialog(
            categoryLabel = categoryName,
            isOledMode = isOledMode,
            onConfirm = {
                showResetConfirm = false
                onResetStats(selectedTab)
            },
            onDismiss = { showResetConfirm = false }
        )
    }
}

@Composable
private fun StatRow(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = labelColor
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}
