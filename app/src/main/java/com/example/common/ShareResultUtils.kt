package com.example.common

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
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
        context: Context,
        game: WordGuessGameState,
        colorblindMode: Boolean,
        timerSeconds: Int? = null,
        dailyDate: String? = null
    ): String {
        val modeLabel = when {
            game.isHurdleMode -> context.getString(
                R.string.share_wg_mode_hurdle,
                game.hurdleRound,
                WordGuessEngine.HURDLE_ROUNDS
            )
            game.isHardMode -> context.getString(R.string.wg_mode_hard)
            else -> context.getString(R.string.wg_mode_standard)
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

        val header = if (dailyDate != null) {
            val shortDate = DailyChallengeSeeds.formatShortDailyDate(dailyDate)
            context.getString(
                R.string.share_wg_daily_header,
                shortDate,
                modeLabel,
                scoreLabel,
                timeSuffix
            )
        } else {
            context.getString(R.string.share_wg_header, modeLabel, scoreLabel, timeSuffix)
        }

        return buildString {
            append(header)
            if (gridLines.isNotEmpty()) {
                append('\n')
                append('\n')
                append(gridLines.joinToString("\n"))
            }
        }
    }

    fun buildDailyChallengeShareText(
        context: Context,
        gameTitle: String,
        modeLabel: String,
        dailyDate: String,
        timerSeconds: Int,
        statDetail: String? = null
    ): String {
        val shortDate = DailyChallengeSeeds.formatShortDailyDate(dailyDate)
        val detailSuffix = if (!statDetail.isNullOrBlank()) " • $statDetail" else ""
        return context.getString(
            R.string.share_daily_challenge_text,
            gameTitle,
            shortDate,
            modeLabel,
            formatGameTime(timerSeconds),
            detailSuffix
        )
    }

    fun buildDailySweepShareText(
        context: Context,
        completedCount: Int,
        totalCount: Int,
        sweepStreak: Int,
        completedTitles: List<String>,
        allCompleted: Boolean
    ): String {
        val header = if (allCompleted) {
            context.getString(R.string.share_daily_sweep_all_done, completedCount, totalCount)
        } else {
            context.getString(R.string.share_daily_sweep_partial, completedCount, totalCount)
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
                append(context.getString(R.string.share_daily_sweep_streak, sweepStreak))
            }
            if (completedTitles.isNotEmpty()) {
                append('\n')
                append(context.getString(R.string.share_daily_sweep_done_list, completedTitles.joinToString(", ")))
            }
        }
    }

    fun shareText(
        context: Context,
        text: String,
        chooserTitle: String = context.getString(R.string.share_result_chooser_title)
    ) {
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
        Toast.makeText(context, context.getString(R.string.share_copied_to_clipboard), Toast.LENGTH_SHORT).show()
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
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = {
                ShareResultUtils.shareText(context, shareText, clipboardLabel)
            },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .weight(1f)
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
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
        OutlinedButton(
            onClick = {
                ShareResultUtils.copyTextToClipboard(context, clipboardLabel, shareText)
            },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .weight(1f)
                .testTag(copyTag)
        ) {
            Icon(
                imageVector = AppIcons.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.action_copy),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
