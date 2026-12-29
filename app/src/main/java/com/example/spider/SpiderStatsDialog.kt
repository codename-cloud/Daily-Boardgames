package com.example.spider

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
import com.example.ui.theme.LocalIsDarkTheme

@Composable
internal fun SpiderStatsDialog(
    stats: Map<SpiderSuitMode, SpiderStats>,
    initialMode: SpiderSuitMode,
    isOledMode: Boolean,
    onReset: (SpiderSuitMode) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val effectiveOled = LocalIsDarkTheme.current && isOledMode
    var selectedTab by remember { mutableStateOf(initialMode) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val current = stats[selectedTab] ?: SpiderStats()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = stringResource(R.string.spider_stats_title),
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
                    .testTag("spider_stats_dialog")
            ) {
                TabRow(
                    selectedTabIndex = SpiderSuitMode.entries.indexOf(selectedTab).coerceAtLeast(0),
                    containerColor = Color.Transparent
                ) {
                    SpiderSuitMode.entries.forEach { mode ->
                        val isSelected = selectedTab == mode
                        Tab(
                            selected = isSelected,
                            onClick = { selectedTab = mode }
                        ) {
                            Text(
                                text = mode.label,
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
                        containerColor = if (effectiveOled) {
                            Color(0xFF1A1A1A)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpiderStatLine(stringResource(R.string.stats_games_played), current.played.toString(), colors.secondaryText, colors.primaryText)
                        SpiderStatLine(stringResource(R.string.stats_games_won), current.won.toString(), colors.secondaryText, colors.primaryText)
                        SpiderStatLine(stringResource(R.string.stats_win_rate), "${current.winPercentage}%", colors.secondaryText, colors.primaryText)
                        SpiderStatLine(stringResource(R.string.stats_best_time), current.bestTimeSeconds?.let(::formatGameTime) ?: "—", colors.secondaryText, colors.primaryText)
                        SpiderStatLine(stringResource(R.string.stats_fewest_moves), current.bestMoves?.toString() ?: "—", colors.secondaryText, colors.primaryText)
                        SpiderStatLine(stringResource(R.string.stats_current_streak), current.currentStreak.toString(), colors.secondaryText, colors.primaryText)
                        SpiderStatLine(stringResource(R.string.stats_best_streak), current.maxStreak.toString(), colors.secondaryText, colors.primaryText)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                DailyChallengeCalendarCard(
                    game = GameDestination.SPIDER_SOLITAIRE,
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
            categoryLabel = selectedTab.label,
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
private fun SpiderStatLine(label: String, value: String, labelColor: Color, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = labelColor)
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}
