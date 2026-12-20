package com.example.minesweeper.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.draw.clip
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
    if (status != GameStatus.WON && status != GameStatus.LOST) return

    val colors = rememberArcadeThemeColors(isOledMode)
    val isWon = status == GameStatus.WON
    val accent = if (isWon) Color(0xFF16A34A) else Color(0xFFEF4444)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isWon) Icons.Default.EmojiEvents else Icons.Default.Warning,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = if (isWon) "Victory!" else "Game Over",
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
                    if (isNewBestTime && showTimer) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "NEW BEST TIME!",
                            color = Color(0xFF60A5FA),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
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
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dismiss_dialog_button")
                    ) {
                        Text("View Board")
                    }
                    Button(
                        onClick = onPlayAgain,
                        modifier = Modifier.testTag("play_again_button")
                    ) {
                        Text("Play Again")
                    }
                }
                if (onBackToHome != null) {
                    TextButton(
                        onClick = onBackToHome,
                        modifier = Modifier.testTag("game_over_home_button")
                    ) {
                        Text("Back to Games")
                    }
                }
            }
        },
        dismissButton = null
    )
}

