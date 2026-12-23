package com.example.wordconnect

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.common.ResetStatsConfirmationDialog
import com.example.common.formatGameTime
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WordConnectBonusWordsDialog(
    bonusWords: List<String>,
    progressTowardHint: Int,
    isOledMode: Boolean,
    accentColor: Color = WordConnectAccent,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = rememberArcadeThemeColors(isOledMode)
    val progressRatio = (progressTowardHint.toFloat() / WordConnectEngine.BONUS_WORDS_PER_HINT.toFloat())
        .coerceIn(0f, 1f)
    var selectedWord by remember(bonusWords) { mutableStateOf<String?>(null) }
    val selectedDefinition = remember(selectedWord) {
        selectedWord?.let { WordDefinitionRepository.lookup(context, it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = "Bonus Words",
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
                    .testTag("wordconnect_bonus_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Valid extra words earn hints for this puzzle! Find ${WordConnectEngine.BONUS_WORDS_PER_HINT} bonus words for +1 Hint.",
                    fontSize = 13.sp,
                    color = colors.secondaryText
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Next Hint Progress",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = colors.primaryText
                        )
                        Text(
                            text = "$progressTowardHint / ${WordConnectEngine.BONUS_WORDS_PER_HINT}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = accentColor
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        color = accentColor,
                        trackColor = colors.pillInactiveBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                if (bonusWords.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colors.pillInactiveBg.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No bonus words found in this puzzle yet. Swipe or tap extra 3+ letter words from the wheel!",
                            fontSize = 13.sp,
                            color = colors.secondaryText,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Tap any word to view its offline definition.",
                        fontSize = 12.sp,
                        color = colors.secondaryText
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        bonusWords.sorted().forEach { word ->
                            val isSelected = selectedWord == word
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) accentColor else accentColor.copy(alpha = 0.16f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) accentColor else accentColor.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = "Define $word"
                                    ) {
                                        selectedWord = if (isSelected) null else word
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("bonus_word_chip_$word"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = word,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isSelected) Color.White else colors.primaryText
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = selectedWord != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        selectedWord?.let { word ->
                            WordDefinitionCard(
                                word = word,
                                definition = selectedDefinition,
                                accentColor = accentColor,
                                bgColor = colors.pillInactiveBg.copy(alpha = 0.72f),
                                titleColor = colors.primaryText,
                                bodyColor = colors.secondaryText
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WordDefinitionDialog(
    words: List<String>,
    isOledMode: Boolean,
    accentColor: Color = WordConnectAccent,
    onDismiss: () -> Unit
) {
    if (words.isEmpty()) return
    val context = LocalContext.current
    val colors = rememberArcadeThemeColors(isOledMode)
    var selectedWord by remember(words) { mutableStateOf(words.first()) }
    val definition = remember(selectedWord) {
        WordDefinitionRepository.lookup(context, selectedWord)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = selectedWord,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    color = colors.primaryText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wordconnect_definition_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (words.size > 1) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        words.forEach { word ->
                            val isSelected = selectedWord == word
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .defaultMinSize(minHeight = 36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) accentColor else colors.pillInactiveBg)
                                    .clickable(role = Role.Button) { selectedWord = word }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("definition_word_tab_$word"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = word,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isSelected) Color.White else colors.primaryText
                                )
                            }
                        }
                    }
                }

                WordDefinitionCard(
                    word = selectedWord,
                    definition = definition,
                    accentColor = accentColor,
                    bgColor = colors.pillInactiveBg.copy(alpha = 0.72f),
                    titleColor = colors.primaryText,
                    bodyColor = colors.secondaryText,
                    showHeaderWord = false
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_definition_button")
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun WordDefinitionCard(
    word: String,
    definition: WordDefinition?,
    accentColor: Color,
    bgColor: Color,
    titleColor: Color,
    bodyColor: Color,
    showHeaderWord: Boolean = true
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentColor.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
            .testTag("word_definition_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showHeaderWord || definition != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showHeaderWord) {
                        Text(
                            text = word,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = titleColor
                        )
                    }
                    if (definition != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(accentColor.copy(alpha = 0.16f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = definition.expandedPartOfSpeech,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                color = accentColor
                            )
                        }
                    }
                }
            }
            if (definition != null) {
                if (definition.derivedFrom != null) {
                    Text(
                        text = definition.derivedFrom,
                        fontSize = 11.5.sp,
                        fontStyle = FontStyle.Italic,
                        color = bodyColor
                    )
                }
                Text(
                    text = definition.definition,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = titleColor
                )
            } else {
                Text(
                    text = "No offline definition available for this word.",
                    fontSize = 13.sp,
                    fontStyle = FontStyle.Italic,
                    color = bodyColor
                )
            }
        }
    }
}

@Composable
internal fun WordConnectStatsDialog(
    statsByMode: Map<WordConnectDifficulty, WordConnectStats>,
    currentDifficulty: WordConnectDifficulty,
    activeWheelLetterCount: Int,
    hintsRemaining: Int,
    unlimitedHints: Boolean,
    isOledMode: Boolean,
    onReset: (WordConnectDifficulty) -> Unit,
    onDismiss: () -> Unit
) {
    val statDifficulties = listOf(
        WordConnectDifficulty.FOUR_LETTERS,
        WordConnectDifficulty.FIVE_LETTERS,
        WordConnectDifficulty.SIX_LETTERS,
        WordConnectDifficulty.SEVEN_LETTERS,
        WordConnectDifficulty.EIGHT_LETTERS
    )
    val initialTab = if (currentDifficulty == WordConnectDifficulty.PROGRESSIVE || !statDifficulties.contains(currentDifficulty)) {
        when (activeWheelLetterCount) {
            4 -> WordConnectDifficulty.FOUR_LETTERS
            5 -> WordConnectDifficulty.FIVE_LETTERS
            6 -> WordConnectDifficulty.SIX_LETTERS
            7 -> WordConnectDifficulty.SEVEN_LETTERS
            8 -> WordConnectDifficulty.EIGHT_LETTERS
            else -> WordConnectDifficulty.FOUR_LETTERS
        }
    } else {
        currentDifficulty
    }
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val stats = statsByMode[selectedTab] ?: WordConnectStats()
    val colors = rememberArcadeThemeColors(isOledMode)
    val effectiveOled = LocalIsDarkTheme.current && isOledMode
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
                text = "Word Connect Statistics",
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
                    .testTag("wordconnect_stats_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScrollableTabRow(
                    selectedTabIndex = statDifficulties.indexOf(selectedTab).coerceAtLeast(0),
                    containerColor = Color.Transparent,
                    edgePadding = 0.dp
                ) {
                    statDifficulties.forEach { diff ->
                        val isSelected = selectedTab == diff
                        Tab(
                            selected = isSelected,
                            onClick = { selectedTab = diff }
                        ) {
                            Text(
                                text = diff.label,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) colors.primaryText else colors.secondaryText,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn("Puzzles", stats.puzzlesSolved.toString(), colors.primaryText, colors.secondaryText)
                    StatColumn("Words", stats.wordsFoundTotal.toString(), colors.primaryText, colors.secondaryText)
                    StatColumn("Bonus", stats.bonusWordsTotal.toString(), colors.primaryText, colors.secondaryText)
                    StatColumn(
                        "Hints",
                        if (unlimitedHints) "∞" else hintsRemaining.toString(),
                        colors.primaryText,
                        colors.secondaryText
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = cardContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Current Puzzle",
                                fontSize = 14.sp,
                                color = colors.secondaryText
                            )
                            Text(
                                text = "#${stats.currentPuzzleNumber}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = colors.primaryText
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Best Time",
                                fontSize = 14.sp,
                                color = colors.secondaryText
                            )
                            Text(
                                text = stats.bestTimeSeconds?.let(::formatGameTime) ?: "—",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.primaryText
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.testTag("reset_stats_button")
                    ) {
                        Text("Reset ${selectedTab.label} Stats", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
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
private fun StatColumn(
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
