package com.example.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minesweeper.ui.components.MinesweeperFlagIcon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily

@Composable
internal fun TutorialWheelButtonPreview(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    badgeText: String? = null,
    accent: Color = Color(0xFF0284C7),
    isDark: Boolean,
    isOledMode: Boolean
) {
    val effectiveOled = isDark && isOledMode
    val bg = when {
        effectiveOled -> Color(0xFF141821)
        isDark -> Color(0xFF1E293B)
        else -> Color.White
    }
    val borderColor = when {
        effectiveOled -> Color(0xFF2D3748)
        isDark -> Color(0xFF334155)
        else -> Color(0xFFCBD5E1)
    }
    val iconTint = if (isDark) Color.White else Color(0xFF1E293B)
    val labelColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier.size(54.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .border(1.5.dp, borderColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (badgeText != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent)
                        .border(1.dp, if (isDark) Color(0xFF0F172A) else Color.White, RoundedCornerShape(10.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = labelColor
        )
    }
}

@Composable
internal fun MiniCrosswordCell(
    letter: String,
    filled: Boolean,
    accent: Color,
    isDark: Boolean,
    isOledMode: Boolean
) {
    val effectiveOled = isDark && isOledMode
    val tileBg = when {
        filled -> accent
        effectiveOled -> Color(0xFF141821)
        isDark -> Color(0xFF1E293B)
        else -> Color.White.copy(alpha = 0.92f)
    }
    val tileBorder = when {
        filled -> accent
        effectiveOled -> Color(0xFF334155)
        isDark -> Color(0xFF475569)
        else -> Color(0xFF94A3B8)
    }
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(tileBg)
            .border(1.25.dp, tileBorder, RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (filled) {
            Text(
                text = letter,
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            )
        }
    }
}

internal enum class MiniWordGuessEval {
    TYPED,
    CORRECT,
    PRESENT,
    ABSENT
}

@Composable
internal fun MiniWordGuessRow(
    letters: List<Pair<Char, MiniWordGuessEval>>,
    isOledMode: Boolean,
    isDark: Boolean
) {
    val effectiveOled = isDark && isOledMode
    val absentBg = when {
        effectiveOled -> Color(0xFF1F242D)
        isDark -> Color(0xFF334155)
        else -> Color(0xFF64748B)
    }
    val emptyBg = when {
        effectiveOled -> Color(0xFF0A0A0A)
        isDark -> Color(0xFF0F172A)
        else -> Color(0xFFF8FAFC)
    }

    val colorblindMode = com.example.ui.theme.LocalColorblindMode.current
    val correctColor = if (colorblindMode) com.example.ui.theme.ColorblindCorrectOrange else Color(0xFF16A34A)
    val presentColor = if (colorblindMode) com.example.ui.theme.ColorblindPresentBlue else Color(0xFFCA8A04)
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        letters.forEach { (ch, eval) ->
            val bg = when (eval) {
                MiniWordGuessEval.CORRECT -> correctColor
                MiniWordGuessEval.PRESENT -> presentColor
                MiniWordGuessEval.ABSENT -> absentBg
                MiniWordGuessEval.TYPED -> emptyBg
            }
            val borderColor = when (eval) {
                MiniWordGuessEval.CORRECT -> correctColor
                MiniWordGuessEval.PRESENT -> presentColor
                MiniWordGuessEval.ABSENT -> if (effectiveOled) Color(0xFF334155) else absentBg
                MiniWordGuessEval.TYPED -> if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
            }
            val borderWidth = if (eval == MiniWordGuessEval.TYPED) 2.dp else 1.5.dp
            val textColor = when (eval) {
                MiniWordGuessEval.CORRECT,
                MiniWordGuessEval.PRESENT,
                MiniWordGuessEval.ABSENT -> Color.White
                MiniWordGuessEval.TYPED -> if (isDark) Color.White else Color(0xFF0F172A)
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .border(borderWidth, borderColor, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ch.toString(),
                    color = textColor,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

internal enum class MiniMineCell {
    COVERED,
    REVEALED_EMPTY,
    NUMBER_1,
    NUMBER_2,
    FLAG
}

@Composable
internal fun MiniMinesGrid(
    cells: List<List<MiniMineCell>>,
    cellSize: androidx.compose.ui.unit.Dp = 28.dp,
    highlightCenter: Boolean = false,
    highlightNeighbors: Boolean = false,
    isOledMode: Boolean,
    isDark: Boolean
) {
    val effectiveOled = isDark && isOledMode
    val outerBorderColor = when {
        effectiveOled -> Color(0xFF475569)
        isDark -> Color(0xFF334155)
        else -> Color(0xFF94A3B8)
    }
    Column(
        modifier = Modifier.border(1.5.dp, outerBorderColor, RectangleShape)
    ) {
        cells.forEachIndexed { r, row ->
            Row {
                row.forEachIndexed { c, cell ->
                    val isCenter = r == 1 && c == 1
                    MiniMineTile(
                        cell = cell,
                        cellSize = cellSize,
                        isHighlightCenter = highlightCenter && isCenter,
                        isHighlightedNeighbor = highlightNeighbors && !isCenter,
                        isOledMode = isOledMode,
                        isDark = isDark
                    )
                }
            }
        }
    }
}

@Composable
internal fun MiniMineTile(
    cell: MiniMineCell,
    cellSize: androidx.compose.ui.unit.Dp = 28.dp,
    isHighlightCenter: Boolean = false,
    isHighlightedNeighbor: Boolean = false,
    isOledMode: Boolean,
    isDark: Boolean,
    standalone: Boolean = false
) {
    val effectiveOled = isDark && isOledMode
    val isRevealed = cell == MiniMineCell.REVEALED_EMPTY ||
        cell == MiniMineCell.NUMBER_1 ||
        cell == MiniMineCell.NUMBER_2
    val baseBg = when {
        isRevealed -> if (effectiveOled) Color(0xFF0A0E17) else if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
        else -> if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
    }
    val bg = when {
        isHighlightedNeighbor && cell == MiniMineCell.FLAG ->
            if (isDark) Color(0xFF4B3726) else Color(0xFFFDE68A)
        isHighlightedNeighbor && !isRevealed ->
            if (isDark) Color(0xFF284878) else Color(0xFF93C5FD)
        else -> baseBg
    }
    val gridBorderColor = when {
        effectiveOled -> Color(0xFF2B384B)
        isDark -> Color(0xFF1E293B)
        else -> Color(0xFF94A3B8)
    }
    val outerBorderColor = when {
        effectiveOled -> Color(0xFF475569)
        isDark -> Color(0xFF334155)
        else -> Color(0xFF94A3B8)
    }
    val borderColor = when {
        isHighlightCenter -> Color(0xFF3B82F6).copy(alpha = 0.9f)
        isHighlightedNeighbor -> Color(0xFF60A5FA).copy(alpha = if (isDark) 0.75f else 0.85f)
        standalone -> outerBorderColor
        else -> gridBorderColor
    }
    val borderWidth = when {
        isHighlightCenter -> 1.5.dp
        isHighlightedNeighbor -> 1.2.dp
        standalone -> 1.5.dp
        else -> 0.5.dp
    }
    val colorblindMode = com.example.ui.theme.LocalColorblindMode.current
    val textColor = when (cell) {
        MiniMineCell.NUMBER_1 -> if (isDark) Color(0xFF60A5FA) else if (colorblindMode) Color(0xFF1D4ED8) else Color(0xFF2563EB)
        MiniMineCell.NUMBER_2 -> when {
            colorblindMode && isDark -> Color(0xFF38BDF8)
            colorblindMode -> Color(0xFF0369A1)
            isDark -> Color(0xFF4ADE80)
            else -> Color(0xFF16A34A)
        }
        else -> Color.White
    }
    val label = when (cell) {
        MiniMineCell.NUMBER_1 -> "1"
        MiniMineCell.NUMBER_2 -> "2"
        else -> ""
    }
    Box(
        modifier = Modifier
            .size(cellSize)
            .background(bg)
            .border(width = borderWidth, color = borderColor, shape = RectangleShape),
        contentAlignment = Alignment.Center
    ) {
        if (cell == MiniMineCell.FLAG) {
            MinesweeperFlagIcon(modifier = Modifier.size(cellSize * 0.62f))
        } else if (label.isNotEmpty()) {
            Text(
                text = label,
                color = textColor,
                fontSize = (cellSize.value * 0.58f).sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
internal fun MiniSudokuBox(
    values: List<List<String>>,
    selectedCoord: Pair<Int, Int>,
    highlightBox: Boolean,
    isOledMode: Boolean,
    isDark: Boolean
) {
    val thinLineColor = if (isDark) Color(0xFF475569) else Color(0xFF94A3B8)
    val thickLineColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF334155)
    val boardShape = RoundedCornerShape(6.dp)

    Column(
        modifier = Modifier
            .clip(boardShape)
            .border(2.dp, thickLineColor, boardShape)
    ) {
        values.forEachIndexed { r, row ->
            Row {
                row.forEachIndexed { c, value ->
                    val isSelected = selectedCoord == (r to c)
                    val bg = when {
                        isSelected -> if (isDark) Color(0xFF1D4ED8).copy(alpha = 0.45f) else Color(0xFF93C5FD)
                        highlightBox -> if (isDark) Color(0xFF283548) else Color(0xFFDFE7F1)
                        else -> if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)
                    }
                    val isPlayerEntry = (r == 1 && c == 2) || (r == 2 && c == 1)
                    val textColor = when {
                        isPlayerEntry -> if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
                        isDark -> Color.White
                        else -> Color(0xFF0F172A)
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(bg)
                            .border(0.8.dp, thinLineColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = value,
                            color = textColor,
                            fontSize = 14.sp,
                            fontWeight = if (isPlayerEntry) FontWeight.Bold else FontWeight.ExtraBold,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MiniNonogramRow(
    clue: String,
    cells: List<Boolean>,
    crossAt: Set<Int>,
    clueDimmed: Boolean,
    accent: Color,
    isDark: Boolean,
    isOledMode: Boolean
) {
    val effectiveOled = isDark && isOledMode
    val clueHeaderBg = when {
        effectiveOled -> Color(0xFF0A0D12)
        isDark -> Color(0xFF172133)
        else -> Color(0xFFF1F5F9)
    }
    val clueActiveText = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val clueSatisfiedText = if (isDark) Color(0xFF475569) else Color(0xFF94A3B8)
    val cellBaseBg = when {
        effectiveOled -> Color(0xFF0B0E14)
        isDark -> Color(0xFF1E293B)
        else -> Color(0xFFF8FAFC)
    }
    val fillBlockColor = if (isDark) Color(0xFF10B981) else Color(0xFF059669)
    val crossStrokeColor = Color(0xFF64748B)
    val minorLineColor = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(30.dp)
                .background(clueHeaderBg)
                .border(1.dp, minorLineColor, RectangleShape)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = clue,
                color = if (clueDimmed) clueSatisfiedText else clueActiveText,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                softWrap = false
            )
        }
        Row(
            modifier = Modifier.border(1.dp, minorLineColor, RectangleShape)
        ) {
            cells.forEachIndexed { idx, filled ->
                val isCross = idx in crossAt
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(cellBaseBg)
                        .border(0.6.dp, minorLineColor, RectangleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (filled) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                                .background(fillBlockColor)
                        )
                    } else if (isCross) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val inset = size.width * 0.28f
                            val stroke = (size.width * 0.10f).coerceIn(1.5.dp.toPx(), 3.dp.toPx())
                            drawLine(
                                color = crossStrokeColor,
                                start = Offset(inset, inset),
                                end = Offset(size.width - inset, size.height - inset),
                                strokeWidth = stroke,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = crossStrokeColor,
                                start = Offset(size.width - inset, inset),
                                end = Offset(inset, size.height - inset),
                                strokeWidth = stroke,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }
    }
}
