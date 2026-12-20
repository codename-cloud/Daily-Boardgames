package com.example.minesweeper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.common.ResetStatsConfirmationDialog
import com.example.common.formatGameTime
import com.example.common.rememberArcadeThemeColors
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
        DifficultyType.BEGINNER to "Beginner",
        DifficultyType.INTERMEDIATE to "Intermediate",
        DifficultyType.EXPERT to "Expert"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = "Minesweeper Statistics",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.primaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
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
                            label = "Games Played",
                            value = currentStats.played.toString(),
                            labelColor = colors.secondaryText,
                            valueColor = colors.primaryText
                        )
                        StatRow(
                            label = "Games Won",
                            value = currentStats.won.toString(),
                            labelColor = colors.secondaryText,
                            valueColor = colors.primaryText
                        )
                        StatRow(
                            label = "Win Rate",
                            value = "${currentStats.winPercentage}%",
                            labelColor = colors.secondaryText,
                            valueColor = colors.primaryText
                        )
                        StatRow(
                            label = "Best Time",
                            value = currentStats.bestTimeSeconds?.let(::formatGameTime) ?: "—",
                            labelColor = colors.secondaryText,
                            valueColor = colors.primaryText
                        )
                        StatRow(
                            label = "Current Streak",
                            value = currentStats.currentStreak.toString(),
                            labelColor = colors.secondaryText,
                            valueColor = colors.primaryText
                        )
                        StatRow(
                            label = "Best Streak",
                            value = currentStats.maxStreak.toString(),
                            labelColor = colors.secondaryText,
                            valueColor = colors.primaryText
                        )
                    }
                }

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
                            text = "Reset Category",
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
                Text("Close")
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
