package com.example.sudoku

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.GameBoardTheme
import com.example.common.ResetStatsConfirmationDialog
import com.example.common.ResolvedBoardThemeColors
import com.example.common.formatGameTime
import com.example.common.rememberArcadeThemeColors
import com.example.common.rememberGameBoardThemeColors
import com.example.ui.theme.ColorblindAlertDark
import com.example.ui.theme.ColorblindAlertLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.OutfitFontFamily

@Composable
internal fun SudokuBoardView(
    board: List<List<SudokuCell>>,
    selectedCell: Pair<Int, Int>?,
    completionBurst: SudokuCompletionBurst?,
    isDark: Boolean,
    isOledMode: Boolean = false,
    boardTheme: GameBoardTheme = GameBoardTheme.DEFAULT,
    onCellClick: (Int, Int) -> Unit
) {
    val colorblindMode = LocalColorblindMode.current
    val errorColor = if (colorblindMode) {
        if (isDark) ColorblindAlertDark else ColorblindAlertLight
    } else {
        Color(0xFFEF4444)
    }
    val themeColors = if (boardTheme != GameBoardTheme.DEFAULT) {
        rememberGameBoardThemeColors(boardTheme, isOledMode)
    } else {
        null
    }
    val selectedValue = selectedCell?.let { (r, c) -> board[r][c].value } ?: 0
    val thinLineColor = themeColors?.borderColor
        ?: if (isDark) Color(0xFF475569) else Color(0xFF94A3B8)
    val thickLineColor = themeColors?.majorBorderColor
        ?: if (isDark) Color(0xFF94A3B8) else Color(0xFF334155)
    val boardShape = RoundedCornerShape(10.dp)
    val completionGlowColor = when {
        boardTheme == GameBoardTheme.SAGE -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
        isDark -> Color(0xFF34D399)
        else -> Color(0xFF10B981)
    }
    val completionProgress = remember { Animatable(0f) }

    LaunchedEffect(completionBurst?.id) {
        if (completionBurst == null || !completionBurst.hasAny) {
            completionProgress.snapTo(0f)
        } else {
            completionProgress.snapTo(0f)
            completionProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = LinearEasing)
            )
            completionProgress.snapTo(0f)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sudoku_board"),
        contentAlignment = Alignment.Center
    ) {
        val boardSide = minOf(maxWidth, maxHeight)

        Box(
            modifier = Modifier
                .size(boardSide)
                .clip(boardShape)
                .background(
                    themeColors?.screenBackground
                        ?: if (isDark) Color(0xFF0F172A) else Color(0xFFE2E8F0)
                )
                .drawWithContent {
                    drawContent()
                    val cellPx = size.width / 9f
                    for (i in 1 until 9) {
                        val pos = cellPx * i
                        val isThick = i % 3 == 0
                        val stroke = if (isThick) 2.dp.toPx() else 0.8.dp.toPx()
                        val color = if (isThick) thickLineColor else thinLineColor
                        drawLine(color = color, start = Offset(pos, 0f), end = Offset(pos, size.height), strokeWidth = stroke)
                        drawLine(color = color, start = Offset(0f, pos), end = Offset(size.width, pos), strokeWidth = stroke)
                    }
                }
                .border(2.dp, thickLineColor, boardShape)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until 9) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        for (c in 0 until 9) {
                            val cell = board[r][c]
                            val isSelected = selectedCell == (r to c)
                            val isPeer = selectedCell != null && !isSelected && (
                                selectedCell.first == r ||
                                    selectedCell.second == c ||
                                    (selectedCell.first / 3 == r / 3 && selectedCell.second / 3 == c / 3)
                                )
                            val isSameDigit = selectedValue != 0 && cell.value == selectedValue && !isSelected
                            val isAltBox = ((r / 3) + (c / 3)) % 2 == 1

                            val cellBg = when {
                                isSelected -> if (themeColors != null) {
                                    themeColors.solidAccent.copy(alpha = if (isDark) 0.42f else 0.30f)
                                } else {
                                    if (isDark) Color(0xFF1D4ED8).copy(alpha = 0.45f) else Color(0xFF93C5FD)
                                }
                                cell.isError -> errorColor.copy(alpha = if (colorblindMode) 0.30f else 0.28f)
                                isSameDigit -> if (themeColors != null) {
                                    themeColors.solidAccent.copy(alpha = if (isDark) 0.24f else 0.16f)
                                } else {
                                    if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.5f) else Color(0xFFBFDBFE)
                                }
                                isPeer -> themeColors?.peerHighlightBackground
                                    ?: if (isDark) Color(0xFF283548) else Color(0xFFDFE7F1)
                                isAltBox -> themeColors?.surfaceAltBackground
                                    ?: if (isDark) Color(0xFF253042) else Color(0xFFE9EFF6)
                                else -> themeColors?.surfaceBackground
                                    ?: if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)
                            }

                            val textColor = when {
                                cell.isError -> errorColor
                                cell.isGiven -> if (isDark) Color.White else Color(0xFF0F172A)
                                else -> themeColors?.inkAccent
                                    ?: if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
                            }

                            val density = LocalDensity.current
                            val cellSide = boardSide / 9f
                            val subCellSide = (cellSide - 3.dp) / 3f
                            val digitFontSize = (cellSide.value * 0.54f).coerceIn(13f, 26f).sp
                            val noteTextDp = (subCellSide * 0.78f).coerceIn(7.dp, 12.dp)
                            val noteFontSize = with(density) { noteTextDp.toSp() }

                            val progress = completionProgress.value
                            val isInCompletionWave = progress > 0f && completionBurst?.containsCell(r, c) == true
                            val wavePulse = if (isInCompletionWave && completionBurst != null) {
                                val dr = (r - completionBurst.originRow).toFloat()
                                val dc = (c - completionBurst.originCol).toFloat()
                                val normalizedDist = (kotlin.math.hypot(dr, dc) / 8.5f).coerceIn(0f, 1f)
                                val start = normalizedDist * 0.42f
                                val localT = ((progress - start) / 0.58f).coerceIn(0f, 1f)
                                kotlin.math.sin(localT * kotlin.math.PI).toFloat().coerceIn(0f, 1f)
                            } else {
                                0f
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(cellBg)
                                    .drawBehind {
                                        if (wavePulse > 0f) {
                                            val maxAlpha = if (isDark) 0.34f else 0.28f
                                            drawRect(completionGlowColor.copy(alpha = maxAlpha * wavePulse))
                                        }
                                    }
                                    .clickable { onCellClick(r, c) }
                                    .testTag("sudoku_cell_${r}_${c}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (colorblindMode && cell.isError) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(1.5.dp)
                                            .size((cellSide * 0.25f).coerceIn(7.dp, 11.dp))
                                            .clip(CircleShape)
                                            .background(errorColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "!",
                                            color = Color.White,
                                            fontSize = (cellSide.value * 0.18f).coerceIn(5.5f, 8.sp.value).sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            lineHeight = (cellSide.value * 0.18f).coerceIn(5.5f, 8.sp.value).sp
                                        )
                                    }
                                }
                                if (cell.value != 0) {
                                    Text(
                                        text = cell.value.toString(),
                                        color = textColor,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = if (cell.isGiven) FontWeight.ExtraBold else FontWeight.Bold,
                                        fontSize = digitFontSize,
                                        textAlign = TextAlign.Center,
                                        modifier = if (wavePulse > 0f) {
                                            Modifier.graphicsLayer {
                                                val scale = 1f + 0.14f * wavePulse
                                                scaleX = scale
                                                scaleY = scale
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                                } else if (cell.notes.isNotEmpty()) {
                                    val noteColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(1.5.dp)
                                    ) {
                                        for (nr in 0 until 3) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f)
                                            ) {
                                                for (nc in 0 until 3) {
                                                    val n = nr * 3 + nc + 1
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (n in cell.notes) {
                                                            Text(
                                                                text = n.toString(),
                                                                color = noteColor,
                                                                style = TextStyle(
                                                                    fontSize = noteFontSize,
                                                                    lineHeight = noteFontSize,
                                                                    fontFamily = JetBrainsMonoFontFamily,
                                                                    fontWeight = FontWeight.Medium,
                                                                    textAlign = TextAlign.Center,
                                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                                    lineHeightStyle = LineHeightStyle(
                                                                        alignment = LineHeightStyle.Alignment.Center,
                                                                        trim = LineHeightStyle.Trim.Both
                                                                    )
                                                                ),
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                modifier = Modifier.wrapContentSize(unbounded = true)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SudokuStatsDialog(
    stats: Map<SudokuDifficulty, SudokuStats>,
    initialDifficulty: SudokuDifficulty = SudokuDifficulty.EASY,
    isOledMode: Boolean,
    onReset: (SudokuDifficulty) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    var selectedTab by remember(initialDifficulty) { mutableStateOf(initialDifficulty) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val current = stats[selectedTab] ?: SudokuStats()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = stringResource(R.string.stats_dialog_title, stringResource(R.string.game_title_sudoku)),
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
            ) {
                TabRow(
                    selectedTabIndex = SudokuDifficulty.entries.indexOf(selectedTab),
                    containerColor = Color.Transparent
                ) {
                    SudokuDifficulty.entries.forEach { diff ->
                        Tab(
                            selected = selectedTab == diff,
                            onClick = { selectedTab = diff }
                        ) {
                            Text(
                                text = diff.shortLabel,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == diff) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == diff) colors.primaryText else colors.secondaryText,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isOledMode) Color(0xFF1A1A1A) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SudokuStatRow(stringResource(R.string.stats_games_played), current.played.toString(), colors.secondaryText, colors.primaryText)
                        SudokuStatRow(stringResource(R.string.stats_games_solved), current.won.toString(), colors.secondaryText, colors.primaryText)
                        SudokuStatRow(stringResource(R.string.stats_win_rate), "${current.winPercentage}%", colors.secondaryText, colors.primaryText)
                        SudokuStatRow(stringResource(R.string.stats_best_time), current.bestTimeSeconds?.let(::formatGameTime) ?: "—", colors.secondaryText, colors.primaryText)
                        SudokuStatRow(stringResource(R.string.stats_current_streak), current.currentStreak.toString(), colors.secondaryText, colors.primaryText)
                        SudokuStatRow(stringResource(R.string.stats_best_streak), current.maxStreak.toString(), colors.secondaryText, colors.primaryText)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                com.example.common.DailyChallengeCalendarCard(
                    game = com.example.home.GameDestination.SUDOKU,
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
private fun SudokuStatRow(label: String, value: String, labelColor: Color, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = labelColor)
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
internal fun SudokuActionButton(
    label: String,
    selected: Boolean,
    isDark: Boolean,
    isOledMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    boardThemeColors: ResolvedBoardThemeColors? = null,
    testTag: String? = null
) {
    val effectiveOled = isDark && isOledMode
    val colors = rememberArcadeThemeColors(isOledMode)
    val accentBg = boardThemeColors?.solidAccent ?: colors.pillActiveBg
    val surfaceBg = when {
        boardThemeColors != null -> boardThemeColors.surfaceBackground
        effectiveOled -> Color(0xFF1D222B)
        isDark -> Color(0xFF1E293B)
        else -> Color.White
    }
    val surfaceBorder = when {
        boardThemeColors != null -> boardThemeColors.borderColor
        effectiveOled -> Color(0xFF334155)
        isDark -> Color(0xFF475569)
        else -> Color(0xFF94A3B8)
    }
    val bg = when {
        !enabled -> surfaceBg.copy(alpha = 0.45f)
        selected -> accentBg
        else -> surfaceBg
    }
    val border = when {
        !enabled -> surfaceBorder.copy(alpha = 0.3f)
        selected -> accentBg
        else -> surfaceBorder
    }
    val textColor = when {
        !enabled -> colors.pillInactiveText.copy(alpha = 0.4f)
        selected -> Color.White
        else -> colors.primaryText
    }
    val shape = CircleShape

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(shape)
            .background(bg)
            .border(1.5.dp, border, shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontFamily = OutfitFontFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
