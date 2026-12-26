package com.example.common

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.wordguess.LetterEvaluation
import com.example.wordguess.WordGuessEngine
import com.example.wordguess.WordGuessGameState

object ShareResultUtils {
    fun buildWordGuessShareText(
        game: WordGuessGameState,
        colorblindMode: Boolean,
        timerSeconds: Int? = null
    ): String {
        val modeLabel = when {
            game.isHurdleMode -> "Hurdle R${game.hurdleRound}/${WordGuessEngine.HURDLE_ROUNDS}"
            game.isHardMode -> "Hard"
            else -> "Standard"
        }
        val scoreLabel = if (game.isWon) {
            "${game.guessesUsed}/${WordGuessEngine.MAX_GUESSES}"
        } else {
            "X/${WordGuessEngine.MAX_GUESSES}"
        }
        val timeSuffix = if (timerSeconds != null && game.isWon) {
            " • ${formatGameTime(timerSeconds)}"
        } else {
            ""
        }
        val correctSquare = if (colorblindMode) "\uD83D\uDFE7" else "\uD83D\uDFE9" // 🟧 / 🟩
        val presentSquare = if (colorblindMode) "\uD83D\uDFE6" else "\uD83D\uDFE8" // 🟦 / 🟨
        val absentSquare = "\u2B1B" // ⬛

        val submittedRows = game.rows.filter { it.isSubmitted }
        val gridLines = submittedRows.map { row ->
            buildString {
                row.tiles.forEach { tile ->
                    append(
                        when (tile.evaluation) {
                            LetterEvaluation.CORRECT -> correctSquare
                            LetterEvaluation.PRESENT -> presentSquare
                            else -> absentSquare
                        }
                    )
                }
            }
        }

        return buildString {
            append("Word Guess ($modeLabel) $scoreLabel$timeSuffix")
            if (gridLines.isNotEmpty()) {
                append('\n')
                append('\n')
                append(gridLines.joinToString("\n"))
            }
        }
    }

    fun buildDailySweepShareText(
        completedCount: Int,
        totalCount: Int,
        sweepStreak: Int,
        completedTitles: List<String>,
        allCompleted: Boolean
    ): String {
        val header = if (allCompleted) {
            "Daily Boardgames — Daily Sweep! ($completedCount/$totalCount)"
        } else {
            "Daily Boardgames — $completedCount/$totalCount completed today"
        }
        val squares = buildString {
            repeat(completedCount.coerceAtLeast(0)) { append("\uD83D\uDFE9") }
            repeat((totalCount - completedCount).coerceAtLeast(0)) { append("\u2B1C") }
        }
        return buildString {
            append(header)
            if (squares.isNotEmpty()) {
                append('\n')
                append(squares)
            }
            if (sweepStreak > 0) {
                append('\n')
                append("\uD83D\uDD25 ${sweepStreak}d Sweep Streak")
            }
            if (completedTitles.isNotEmpty()) {
                append('\n')
                append("Done: ${completedTitles.joinToString(", ")}")
            }
        }
    }

    fun shareText(context: Context, text: String, chooserTitle: String = "Share result") {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, text)
            type = "text/plain"
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(chooser)
        } catch (_: Exception) {
            copyTextToClipboard(context, chooserTitle, text)
        }
    }

    fun copyTextToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun ShareResultActionRow(
    shareText: String,
    clipboardLabel: String,
    modifier: Modifier = Modifier,
    shareTag: String = "share_result_button",
    copyTag: String = "copy_result_button"
) {
    val context = LocalContext.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = {
                ShareResultUtils.shareText(context, shareText, clipboardLabel)
            },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(shareTag)
        ) {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.action_share),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        OutlinedButton(
            onClick = {
                ShareResultUtils.copyTextToClipboard(context, clipboardLabel, shareText)
            },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(copyTag)
        ) {
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.action_copy),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
