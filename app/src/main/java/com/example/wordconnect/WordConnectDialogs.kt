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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.ResetStatsConfirmationDialog
import com.example.common.formatGameTime
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.common.AppIcons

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
    var selectedWord by remember(bonusWords) { mutableStateOf<String?>(null) }
    val selectedDefinition = remember(selectedWord) {
        selectedWord?.let { WordDefinitionRepository.lookup(context, it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = stringResource(R.string.tutorial_wc_bonus_words),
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
                    text = stringResource(R.string.wc_bonus_dialog_desc, WordConnectEngine.BONUS_WORDS_PER_HINT),
                    fontSize = 13.sp,
                    color = colors.secondaryText
                )

                if (bonusWords.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colors.pillInactiveBg.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.wc_bonus_empty),
                            fontSize = 13.sp,
                            color = colors.secondaryText,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.wc_bonus_tap_hint),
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
                                        onClickLabel = stringResource(R.string.wc_define_word_label, word)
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
                Text(stringResource(R.string.action_close))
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
                    imageVector = AppIcons.MenuBook,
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
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
fun WordDefinitionCard(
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
                    text = stringResource(R.string.wc_no_definition),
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
    isOledMode: Boolean,
    accentColor: Color = WordConnectAccent,
    onReset: (WordConnectDifficulty) -> Unit,
    onOpenPuzzlePicker: (WordConnectDifficulty) -> Unit = {},
    onDismiss: () -> Unit
) {
    val statDifficulties = WordConnectDifficulty.FIXED_SIZES
    val initialTab = if (currentDifficulty == WordConnectDifficulty.RANDOM || !statDifficulties.contains(currentDifficulty)) {
        WordConnectDifficulty.fromWordLength(activeWheelLetterCount)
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
                text = stringResource(R.string.stats_dialog_title, stringResource(R.string.game_title_word_connect)),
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
                    StatColumn(stringResource(R.string.wc_stats_puzzles), stats.puzzlesSolved.toString(), colors.primaryText, colors.secondaryText)
                    StatColumn(stringResource(R.string.wc_stats_words), stats.wordsFoundTotal.toString(), colors.primaryText, colors.secondaryText)
                    StatColumn(stringResource(R.string.wc_stats_bonus), stats.bonusWordsTotal.toString(), colors.primaryText, colors.secondaryText)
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
                                text = stringResource(R.string.wc_stats_current_puzzle),
                                fontSize = 14.sp,
                                color = colors.secondaryText
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = stringResource(R.string.wc_cd_choose_puzzle)
                                    ) {
                                        onOpenPuzzlePicker(selectedTab)
                                    }
                                    .testTag("wordconnect_stats_choose_puzzle_button"),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(accentColor.copy(alpha = 0.14f))
                                        .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(15.dp))
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "#${stats.currentPuzzleNumber}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = colors.primaryText
                                    )
                                    Text(
                                        text = stringResource(R.string.wc_stats_choose_puzzle),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentColor
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.stats_best_time),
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

                com.example.common.DailyChallengeCalendarCard(
                    game = com.example.home.GameDestination.WORD_CONNECT,
                    variantKeys = setOf(selectedTab.name),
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
                        Text(
                            stringResource(R.string.wc_reset_mode_stats, selectedTab.label),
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

@Composable
internal fun WordConnectSkipConfirmDialog(
    puzzleNumber: Int,
    wheelLetterCount: Int,
    isRandomMode: Boolean,
    isDailyChallenge: Boolean,
    isOledMode: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val title = when {
        isDailyChallenge -> stringResource(R.string.wc_skip_confirm_daily_title)
        isRandomMode -> stringResource(R.string.wc_skip_confirm_title_random, wheelLetterCount, puzzleNumber)
        else -> stringResource(R.string.wc_skip_confirm_title, puzzleNumber)
    }
    val message = if (isDailyChallenge) {
        stringResource(R.string.wc_skip_confirm_daily_message)
    } else {
        stringResource(R.string.wc_skip_confirm_message, puzzleNumber + 1)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = title,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = colors.primaryText
            )
        },
        text = {
            Text(
                text = message,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = colors.secondaryText,
                modifier = Modifier.testTag("wordconnect_skip_confirm_dialog")
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("wordconnect_skip_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("wordconnect_skip_confirm_button")
            ) {
                Text(stringResource(R.string.action_skip), fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
internal fun WordConnectPuzzlePickerDialog(
    statsByMode: Map<WordConnectDifficulty, WordConnectStats>,
    savedPuzzlesByMode: Map<WordConnectDifficulty, Set<Int>> = emptyMap(),
    initialSize: WordConnectDifficulty,
    isOledMode: Boolean,
    accentColor: Color = WordConnectAccent,
    onSelectPuzzle: (WordConnectDifficulty, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val safeInitialSize = if (initialSize in WordConnectDifficulty.FIXED_SIZES) {
        initialSize
    } else {
        WordConnectDifficulty.FOUR_LETTERS
    }
    var selectedSize by remember(safeInitialSize) { mutableStateOf(safeInitialSize) }
    val sizeStats = statsByMode[selectedSize] ?: WordConnectStats()
    val savedNumbers = savedPuzzlesByMode[selectedSize].orEmpty()
    val currentNumber = sizeStats.currentPuzzleNumber.coerceAtLeast(1)
    val highestNumber = sizeStats.highestPuzzleNumber.coerceAtLeast(currentNumber)
    var selectedNumber by remember(selectedSize, currentNumber) { mutableIntStateOf(currentNumber) }

    val seedCount = WordConnectEngine.seedCountFor(selectedSize)
    val maxGridNumber = maxOf(seedCount, highestNumber, selectedNumber)
    val puzzleNumbers = remember(maxGridNumber) { (1..maxGridNumber).toList() }
    val gridState = rememberLazyGridState()

    LaunchedEffect(selectedSize, selectedNumber) {
        val targetIndex = (selectedNumber - 1).coerceIn(0, puzzleNumbers.lastIndex)
        val visible = gridState.layoutInfo.visibleItemsInfo.any { it.index == targetIndex }
        if (!visible) {
            gridState.scrollToItem((targetIndex - 4).coerceAtLeast(0))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.wc_choose_puzzle_title),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = colors.primaryText
                )
                Text(
                    text = stringResource(R.string.wc_choose_puzzle_subtitle),
                    fontSize = 12.5.sp,
                    color = colors.secondaryText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wordconnect_puzzle_picker_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WordConnectDifficulty.FIXED_SIZES.forEach { diff ->
                        val letterCount = when (diff) {
                            WordConnectDifficulty.FOUR_LETTERS -> 4
                            WordConnectDifficulty.FIVE_LETTERS -> 5
                            WordConnectDifficulty.SIX_LETTERS -> 6
                            WordConnectDifficulty.SEVEN_LETTERS -> 7
                            WordConnectDifficulty.EIGHT_LETTERS -> 8
                            WordConnectDifficulty.RANDOM -> 4
                        }
                        val isSelected = selectedSize == diff
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(role = Role.Tab) { selectedSize = diff }
                                .testTag("puzzle_picker_size_${diff.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSelected) accentColor else colors.pillInactiveBg)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) accentColor else colors.cardBorder,
                                        shape = RoundedCornerShape(16.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.wc_choose_puzzle_short_size, letterCount),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = if (isSelected) Color.White else colors.pillInactiveText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (currentNumber > 1 || highestNumber > currentNumber) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (currentNumber > 1) {
                            val prev = currentNumber - 1
                            val isPrevSelected = selectedNumber == prev
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(role = Role.Button) { selectedNumber = prev }
                                    .testTag("puzzle_picker_previous_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isPrevSelected) accentColor.copy(alpha = 0.22f)
                                            else colors.pillInactiveBg.copy(alpha = 0.75f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isPrevSelected) accentColor else colors.cardBorder,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.wc_choose_puzzle_previous, prev),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isPrevSelected) accentColor else colors.primaryText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (highestNumber > currentNumber) {
                            val isLatestSelected = selectedNumber == highestNumber
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(role = Role.Button) { selectedNumber = highestNumber }
                                    .testTag("puzzle_picker_latest_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isLatestSelected) accentColor.copy(alpha = 0.22f)
                                            else colors.pillInactiveBg.copy(alpha = 0.75f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isLatestSelected) accentColor else colors.cardBorder,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.wc_choose_puzzle_latest, highestNumber),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isLatestSelected) accentColor else colors.primaryText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 48.dp),
                    state = gridState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(puzzleNumbers, key = { it }) { num ->
                        val isSelected = num == selectedNumber
                        val isCurrent = num == currentNumber
                        val isSaved = num in savedNumbers
                        val isReached = num <= highestNumber
                        val cellBg = when {
                            isSelected -> accentColor
                            isCurrent -> accentColor.copy(alpha = 0.14f)
                            isReached -> colors.pillInactiveBg
                            else -> colors.pillInactiveBg.copy(alpha = 0.45f)
                        }
                        val cellBorder = when {
                            isSelected -> accentColor
                            isCurrent -> accentColor.copy(alpha = 0.65f)
                            else -> colors.cardBorder
                        }
                        val textColor = when {
                            isSelected -> Color.White
                            isReached -> colors.primaryText
                            else -> colors.secondaryText
                        }

                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(cellBg)
                                .border(
                                    width = if (isSelected || isCurrent) 1.5.dp else 1.dp,
                                    color = cellBorder,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable(role = Role.Button) { selectedNumber = num }
                                .testTag("puzzle_picker_cell_$num"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = num.toString(),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = if (isSelected || isCurrent) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                color = textColor
                            )
                            if (isSaved) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(5.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color.White else accentColor)
                                        .testTag("puzzle_picker_saved_dot_$num")
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val decLabel = stringResource(R.string.wc_choose_puzzle_dec_cd)
                    val incLabel = stringResource(R.string.wc_choose_puzzle_inc_cd)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .semantics { contentDescription = decLabel }
                            .clickable(
                                enabled = selectedNumber > 1,
                                role = Role.Button
                            ) {
                                if (selectedNumber > 1) selectedNumber -= 1
                            }
                            .testTag("puzzle_picker_dec_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.pillInactiveBg)
                                .border(1.dp, colors.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "−",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = if (selectedNumber > 1) colors.primaryText else colors.secondaryText.copy(alpha = 0.4f)
                            )
                        }
                    }

                    Text(
                        text = "${selectedSize.label} · #$selectedNumber",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = colors.primaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .semantics { contentDescription = incLabel }
                            .clickable(role = Role.Button) { selectedNumber += 1 }
                            .testTag("puzzle_picker_inc_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.pillInactiveBg)
                                .border(1.dp, colors.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = colors.primaryText
                            )
                        }
                    }
                }

                if (savedNumbers.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.wc_choose_puzzle_saved_legend),
                        fontSize = 11.5.sp,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("puzzle_picker_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = { onSelectPuzzle(selectedSize, selectedNumber) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("puzzle_picker_confirm_button")
            ) {
                Text(
                    text = stringResource(R.string.wc_choose_puzzle_play, selectedNumber),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
