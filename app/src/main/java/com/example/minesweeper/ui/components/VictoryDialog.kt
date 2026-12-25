package com.example.minesweeper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.common.GameStatus
import com.example.common.formatGameTime
import com.example.common.rememberArcadeThemeColors
import com.example.minesweeper.model.Difficulty
import com.example.ui.theme.ColorblindAlertDark
import com.example.ui.theme.ColorblindAlertLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun GameOverDialog(
    status: GameStatus,
    timerSeconds: Int,
    difficulty: Difficulty,
    isNewBestTime: Boolean,
    isOledMode: Boolean = false,
    showTimer: Boolean = true,
    onPlayAgain: () -> Unit,
    onBackToHome: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isWon = status == GameStatus.WON
    val colors = rememberArcadeThemeColors(isOledMode)
    val isDark = LocalIsDarkTheme.current
    val colorblindMode = LocalColorblindMode.current
    val lossTint = when {
        colorblindMode && isDark -> ColorblindAlertDark
        colorblindMode -> ColorblindAlertLight
        isDark -> Color(0xFFF87171)
        else -> Color(0xFFDC2626)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = if (isWon) Icons.Default.Celebration else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (isWon) Color(0xFFF59E0B) else lossTint,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = if (isWon) "Board Cleared!" else "Game Over",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = colors.primaryText,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("game_over_dialog"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isWon) {
                    Text(
                        text = if (showTimer) {
                            "You cleared the ${difficulty.name} board in ${formatGameTime(timerSeconds)}."
                        } else {
                            "You cleared the ${difficulty.name} board!"
                        },
                        fontSize = 15.sp,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isNewBestTime) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "NEW BEST TIME!",
                                color = Color(0xFF60A5FA),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center
                            )
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (!showTimer) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Best: ${formatGameTime(timerSeconds)}",
                                color = colors.secondaryText,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    Text(
                        text = "You triggered a mine! Tap View Board to inspect the field or try a fresh board.",
                        fontSize = 14.sp,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("play_again_button")
                ) {
                    Text("Play Again", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("view_board_button")
                ) {
                    Text("View Board")
                }
                if (onBackToHome != null) {
                    TextButton(
                        onClick = onBackToHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("game_over_home_button")
                    ) {
                        Text("Back to Games")
                    }
                }
            }
        }
    )
}
