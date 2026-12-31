package com.example.wordguess

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.ResetStatsConfirmationDialog
import com.example.common.ShareResultActionRow
import com.example.common.formatGameTime
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.wordconnect.WordDefinitionCard
import com.example.wordconnect.WordDefinitionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun WordGuessDefinitionCard(
    word: String,
    accentColor: Color,
    isOledMode: Boolean,
    showHeaderWord: Boolean
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext ?: context }
    val colors = rememberArcadeThemeColors(isOledMode)
    val initialDefinition = remember(word) { WordDefinitionRepository.lookupCached(word) }
    var definition by remember(word) { mutableStateOf(initialDefinition) }
    var isLoaded by remember(word) { mutableStateOf(initialDefinition != null) }

    LaunchedEffect(word) {
        if (!isLoaded) {
            definition = withContext(Dispatchers.IO) {
                WordDefinitionRepository.lookup(appContext, word)
            }
            isLoaded = true
        }
    }

    if (isLoaded) {
        WordDefinitionCard(
            word = word,
            definition = definition,
            accentColor = accentColor,
            bgColor = colors.pillInactiveBg.copy(alpha = 0.72f),
            titleColor = colors.primaryText,
            bodyColor = colors.secondaryText,
            showHeaderWord = showHeaderWord
        )
    }
}

@Composable
internal fun WordGuessHurdleWordsRecap(
    words: List<String>,
    solvedCount: Int,
    failedRound: Int?,
    accentColor: Color,
    isOledMode: Boolean,
    modifier: Modifier = Modifier
) {
    val normalizedWords = remember(words) {
        words.map { it.trim().uppercase() }.filter { it.isNotEmpty() }
    }
    if (normalizedWords.isEmpty()) return

    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext ?: context }
    val colors = rememberArcadeThemeColors(isOledMode)
    val correctColor = resolveCorrectTileColor(LocalColorblindMode.current)
    val errorColor = MaterialTheme.colorScheme.error

    val initialDefinitions = remember(normalizedWords) {
        normalizedWords.associateWith { WordDefinitionRepository.lookupCached(it) }
    }
    var definitions by remember(normalizedWords) { mutableStateOf(initialDefinitions) }
    var isLoaded by remember(normalizedWords) {
        mutableStateOf(initialDefinitions.values.all { it != null })
    }

    LaunchedEffect(normalizedWords) {
        if (!isLoaded) {
            val loaded = withContext(Dispatchers.IO) {
                normalizedWords.associateWith { word ->
                    initialDefinitions[word] ?: WordDefinitionRepository.lookup(appContext, word)
                }
            }
            definitions = loaded
            isLoaded = true
        }
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colors.pillInactiveBg.copy(alpha = 0.72f)),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .testTag("hurdle_words_recap")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.wg_hurdle_all_words_title).uppercase(),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.8.sp,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            )
            HorizontalDivider(color = colors.primaryText.copy(alpha = 0.08f))
            normalizedWords.forEachIndexed { index, word ->
                val roundNumber = index + 1
                val definition = definitions[word]
                val statusLabel: String?
                val statusColor: Color?
                if (failedRound != null) {
                    when {
                        index < solvedCount -> {
                            statusLabel = stringResource(R.string.wg_hurdle_status_solved)
                            statusColor = correctColor
                        }
                        roundNumber == failedRound -> {
                            statusLabel = stringResource(R.string.wg_hurdle_status_missed)
                            statusColor = errorColor
                        }
                        else -> {
                            statusLabel = stringResource(R.string.wg_hurdle_status_unreached)
                            statusColor = colors.secondaryText
                        }
                    }
                } else {
                    statusLabel = null
                    statusColor = null
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    (statusColor ?: accentColor).copy(alpha = 0.16f)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.wg_hurdle_round_short, roundNumber),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = statusColor ?: accentColor
                            )
                        }
                        Text(
                            text = word,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = colors.primaryText
                        )
                        if (definition != null) {
                            Text(
                                text = definition.expandedPartOfSpeech,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                color = colors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        if (statusLabel != null && statusColor != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(statusColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = statusLabel,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp,
                                    color = statusColor
                                )
                            }
                        }
                    }
                    when {
                        definition != null -> {
                            if (definition.derivedFrom != null) {
                                Text(
                                    text = definition.derivedFrom,
                                    fontSize = 11.sp,
                                    fontStyle = FontStyle.Italic,
                                    color = colors.secondaryText
                                )
                            }
                            Text(
                                text = definition.definition,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = colors.primaryText
                            )
                        }
                        isLoaded -> {
                            Text(
                                text = stringResource(R.string.wc_no_definition),
                                fontSize = 12.5.sp,
                                fontStyle = FontStyle.Italic,
                                color = colors.secondaryText
                            )
                        }
                    }
                }
                if (index < normalizedWords.lastIndex) {
                    HorizontalDivider(
                        color = colors.primaryText.copy(alpha = 0.08f),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun WordGuessLossDialog(
    targetWord: String,
    hurdleRound: Int?,
    solvedWords: List<String>,
    hurdleTargetWords: List<String> = emptyList(),
    isOledMode: Boolean,
    accentColor: Color = Color(0xFFF43F5E),
    shareText: String? = null,
    isDailyChallenge: Boolean = false,
    isAnswerRevealed: Boolean = true,
    totalDailyGuesses: Int? = null,
    dailyAttemptNumber: Int = 1,
    onRevealAnswer: () -> Unit = {},
    onRetryDaily: () -> Unit = {},
    onPlayAgain: () -> Unit,
    onBackToHome: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val correctColor = resolveCorrectTileColor(LocalColorblindMode.current)
    val showAnswer = !isDailyChallenge || isAnswerRevealed
    val showHurdleRecap = showAnswer && hurdleRound != null && hurdleTargetWords.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = if (hurdleRound != null) {
                    stringResource(R.string.wg_loss_title_hurdle, hurdleRound, WordGuessEngine.HURDLE_ROUNDS)
                } else {
                    stringResource(R.string.wg_loss_title_standard)
                },
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.primaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("wordguess_loss_dialog"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showAnswer) {
                    Text(
                        text = stringResource(R.string.wg_loss_mystery_word),
                        fontSize = 14.sp,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        targetWord.forEach { ch ->
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(correctColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ch.toString(),
                                    color = Color.White,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                )
                            }
                        }
                    }
                    if (showHurdleRecap) {
                        WordGuessHurdleWordsRecap(
                            words = hurdleTargetWords,
                            solvedCount = solvedWords.size,
                            failedRound = hurdleRound,
                            accentColor = accentColor,
                            isOledMode = isOledMode
                        )
                    } else {
                        WordGuessDefinitionCard(
                            word = targetWord,
                            accentColor = accentColor,
                            isOledMode = isOledMode,
                            showHeaderWord = false
                        )
                    }
                } else {
                    Surface(
                        color = colors.pillInactiveBg.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = stringResource(R.string.wg_loss_daily_hidden_title),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primaryText,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.wg_loss_daily_hidden_note),
                                fontSize = 12.sp,
                                color = colors.secondaryText,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )
                            OutlinedButton(
                                onClick = onRevealAnswer,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("loss_reveal_answer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.wg_loss_action_reveal_answer),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                if (solvedWords.isNotEmpty() && !showHurdleRecap) {
                    Text(
                        text = stringResource(R.string.wg_loss_solved_prefix, solvedWords.joinToString(" → ")),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center
                    )
                }
                if (isDailyChallenge && dailyAttemptNumber > 1) {
                    val summaryText = if (hurdleRound == null && totalDailyGuesses != null) {
                        stringResource(
                            R.string.wg_loss_daily_retry_summary,
                            totalDailyGuesses,
                            dailyAttemptNumber
                        )
                    } else {
                        stringResource(R.string.wg_loss_hurdle_retry_summary, dailyAttemptNumber)
                    }
                    Text(
                        text = summaryText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("loss_daily_retry_summary")
                    )
                }
                if (!shareText.isNullOrBlank()) {
                    ShareResultActionRow(
                        shareText = shareText,
                        clipboardLabel = stringResource(R.string.wg_share_clipboard_label),
                        shareTag = "wordguess_loss_share_button",
                        copyTag = "wordguess_loss_copy_button",
                        collapsible = true,
                        isOledMode = isOledMode
                    )
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onBackToHome,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("loss_home_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_games),
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Button(
                    onClick = if (!showAnswer) onRetryDaily else onPlayAgain,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(if (!showAnswer) "loss_retry_daily_button" else "loss_play_again_button")
                ) {
                    Text(
                        text = stringResource(
                            if (!showAnswer) R.string.wg_loss_action_retry_daily
                            else R.string.action_play_again
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        },
        dismissButton = null
    )
}

@Composable
internal fun WordGuessStatsDialog(
    stats: Map<WordGuessMode, WordGuessStats>,
    activeMode: WordGuessMode,
    highlightedGuess: Int?,
    isOledMode: Boolean,
    onReset: (WordGuessMode) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val correctColor = resolveCorrectTileColor(LocalColorblindMode.current)
    val effectiveOled = LocalIsDarkTheme.current && isOledMode
    var selectedTab by remember(activeMode) { mutableStateOf(activeMode) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val current = stats[selectedTab] ?: WordGuessStats()
    val maxDist = (current.guessDistribution.maxOrNull() ?: 0).coerceAtLeast(1)
    val cardContainer = if (effectiveOled) {
        Color(0xFF1A1A1A)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = stringResource(R.string.stats_dialog_title, stringResource(R.string.game_title_word_guess)),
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
                    .testTag("wordguess_stats_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TabRow(
                    selectedTabIndex = WordGuessMode.entries.indexOf(selectedTab).coerceAtLeast(0),
                    containerColor = Color.Transparent
                ) {
                    WordGuessMode.entries.forEach { mode ->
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
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SummaryStatBox(stringResource(R.string.stats_played), current.played.toString(), colors.primaryText, colors.secondaryText)
                    SummaryStatBox(stringResource(R.string.stats_win_pct), "${current.winPercentage}%", colors.primaryText, colors.secondaryText)
                    SummaryStatBox(stringResource(R.string.stats_streak), current.currentStreak.toString(), colors.primaryText, colors.secondaryText)
                    SummaryStatBox(stringResource(R.string.wg_stats_best_short), current.maxStreak.toString(), colors.primaryText, colors.secondaryText)
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = cardContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.wg_stats_guess_distribution),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = colors.primaryText
                        )
                        current.guessDistribution.forEachIndexed { idx, count ->
                            val guessNum = idx + 1
                            val isHighlighted = selectedTab == activeMode && highlightedGuess == guessNum
                            val barFraction = if (count == 0) 0.08f else (count.toFloat() / maxDist.toFloat()).coerceIn(0.12f, 1f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = guessNum.toString(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = colors.primaryText,
                                    modifier = Modifier.width(14.dp)
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(barFraction)
                                            .height(20.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (isHighlighted) correctColor
                                                else if (count > 0) Color(0xFF64748B)
                                                else colors.pillInactiveBg
                                            )
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Text(
                                            text = count.toString(),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = if (count > 0 || isHighlighted) Color.White else colors.secondaryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = cardContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.stats_best_time),
                            fontSize = 14.sp,
                            color = colors.secondaryText
                        )
                        Text(
                            text = current.bestTimeSeconds?.let(::formatGameTime) ?: "—",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText
                        )
                    }
                }

                val calendarVariants = if (selectedTab == WordGuessMode.HURDLE) {
                    setOf(WordGuessMode.HURDLE.name)
                } else {
                    setOf(WordGuessMode.STANDARD.name, WordGuessMode.HARD.name)
                }
                com.example.common.DailyChallengeCalendarCard(
                    game = com.example.home.GameDestination.WORD_GUESS,
                    variantKeys = calendarVariants,
                    isOledMode = isOledMode
                )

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
private fun SummaryStatBox(
    label: String,
    value: String,
    valueColor: Color,
    labelColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            color = valueColor
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = labelColor
        )
    }
}
