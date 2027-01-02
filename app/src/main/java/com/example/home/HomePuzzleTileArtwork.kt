package com.example.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.common.GameBoardTheme
import com.example.minesweeper.ui.components.MinesweeperFlagIcon
import com.example.ui.theme.ColorblindCorrectOrange
import com.example.ui.theme.ColorblindPresentBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.OutfitFontFamily

private enum class MinePreviewCell {
    HIDDEN,
    EMPTY,
    ONE,
    TWO,
    FLAG
}

@Composable
internal fun MinesweeperTilePreview(
    tileH: Dp,
    boardTheme: GameBoardTheme = GameBoardTheme.DEFAULT,
    dimSatisfiedNumbers: Boolean = true
) {
    val cellSize = tileH * 0.27f
    val isCustom = boardTheme != GameBoardTheme.DEFAULT
    val gridBorderColor = if (isCustom) boardTheme.darkBorder else Color(0xFF1E293B)
    val coveredColor = if (isCustom) boardTheme.darkCoveredBg else Color(0xFF334155)
    val revealedColor = if (isCustom) boardTheme.darkSurfaceBg else Color(0xFF1E293B)
    val outerBorder = (cellSize * 0.07f).coerceIn(0.6.dp, 1.dp)
    val density = LocalDensity.current
    val digitSp = with(density) { (cellSize * 0.58f).toSp() }

    val grid = listOf(
        listOf(MinePreviewCell.HIDDEN, MinePreviewCell.ONE, MinePreviewCell.EMPTY, MinePreviewCell.ONE, MinePreviewCell.HIDDEN),
        listOf(MinePreviewCell.HIDDEN, MinePreviewCell.TWO, MinePreviewCell.ONE, MinePreviewCell.TWO, MinePreviewCell.FLAG),
        listOf(MinePreviewCell.EMPTY, MinePreviewCell.ONE, MinePreviewCell.FLAG, MinePreviewCell.TWO, MinePreviewCell.HIDDEN)
    )

    fun isCellSatisfied(r: Int, c: Int, targetCount: Int): Boolean {
        if (!dimSatisfiedNumbers) return false
        var adjacentFlags = 0
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = r + dr
                val nc = c + dc
                if (nr in grid.indices && nc in grid[nr].indices && grid[nr][nc] == MinePreviewCell.FLAG) {
                    adjacentFlags++
                }
            }
        }
        return adjacentFlags == targetCount
    }

    fun numberColor(base: Color, satisfied: Boolean): Color {
        if (!satisfied) return base
        return lerp(
            start = base,
            stop = Color(0xFF64748B),
            fraction = 0.58f
        ).copy(alpha = 0.34f)
    }

    Column(
        modifier = Modifier
            .border(outerBorder, gridBorderColor, RectangleShape)
            .background(if (isCustom) boardTheme.darkScreenBg else Color(0xFF0F172A))
    ) {
        grid.forEachIndexed { r, row ->
            Row {
                row.forEachIndexed { c, cell ->
                    val isCovered = cell == MinePreviewCell.HIDDEN || cell == MinePreviewCell.FLAG
                    Box(
                        modifier = Modifier
                            .size(cellSize)
                            .background(if (isCovered) coveredColor else revealedColor)
                            .border(0.5.dp, gridBorderColor, RectangleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        when (cell) {
                            MinePreviewCell.ONE -> {
                                val satisfied = isCellSatisfied(r, c, 1)
                                Text(
                                    text = "1",
                                    style = centeredTileTextStyle(
                                        digitSp,
                                        FontFamily.SansSerif,
                                        if (satisfied) FontWeight.Normal else FontWeight.Bold
                                    ),
                                    color = numberColor(Color(0xFF60A5FA), satisfied)
                                )
                            }
                            MinePreviewCell.TWO -> {
                                val satisfied = isCellSatisfied(r, c, 2)
                                val baseTwo = if (LocalColorblindMode.current) Color(0xFF38BDF8) else Color(0xFF4ADE80)
                                Text(
                                    text = "2",
                                    style = centeredTileTextStyle(
                                        digitSp,
                                        FontFamily.SansSerif,
                                        if (satisfied) FontWeight.Normal else FontWeight.Bold
                                    ),
                                    color = numberColor(baseTwo, satisfied)
                                )
                            }
                            MinePreviewCell.FLAG -> MinesweeperFlagIcon(
                                modifier = Modifier.size(cellSize * 0.64f)
                            )
                            MinePreviewCell.HIDDEN,
                            MinePreviewCell.EMPTY -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SudokuTilePreview(
    tileH: Dp,
    boardTheme: GameBoardTheme = GameBoardTheme.DEFAULT
) {
    val gridSize = tileH * 0.80f
    val corner = (gridSize * 0.10f).coerceAtLeast(3.dp)
    val majorBorderWidth = (gridSize * 0.025f).coerceIn(0.9.dp, 1.5.dp)
    val density = LocalDensity.current
    val digitSp = with(density) { (gridSize * 0.19f).toSp() }
    val isCustom = boardTheme != GameBoardTheme.DEFAULT
    val surfaceBg = if (isCustom) boardTheme.darkSurfaceBg else Color(0xFF1E293B)
    val peerBg = if (isCustom) boardTheme.darkPeerBg else Color(0xFF283548)
    val selectedBg = (if (isCustom) boardTheme.darkSolidAccent else Color(0xFF1D4ED8)).copy(alpha = 0.45f)
    val minorBorder = if (isCustom) boardTheme.darkBorder else Color(0xFF475569)
    val majorBorder = if (isCustom) boardTheme.darkMajorBorder else Color(0xFF94A3B8)
    val userInk = if (isCustom) boardTheme.darkInkAccent else Color(0xFF60A5FA)

    val digits = listOf(
        listOf("5", "", "3"),
        listOf("", "9", "7"),
        listOf("8", "", "2")
    )

    Column(
        modifier = Modifier
            .size(gridSize)
            .clip(RoundedCornerShape(corner))
            .background(surfaceBg)
            .border(majorBorderWidth, majorBorder, RoundedCornerShape(corner))
    ) {
        for (r in 0 until 3) {
            Row(modifier = Modifier.weight(1f)) {
                for (c in 0 until 3) {
                    val isSelected = r == 1 && c == 1
                    val isPeer = r == 1 || c == 1
                    val isUserEntry = (r == 0 && c == 2) || (r == 2 && c == 2)
                    val cellBg = when {
                        isSelected -> selectedBg
                        isPeer -> peerBg
                        else -> surfaceBg
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(cellBg)
                            .border(0.5.dp, minorBorder),
                        contentAlignment = Alignment.Center
                    ) {
                        val value = digits[r][c]
                        if (value.isNotEmpty()) {
                            Text(
                                text = value,
                                style = centeredTileTextStyle(digitSp, FontFamily.SansSerif, FontWeight.Bold),
                                color = if (isUserEntry) userInk else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class GuessTileState {
    ABSENT,
    PRESENT,
    CORRECT
}

@Composable
internal fun WordGuessTilePreview(tileH: Dp) {
    val tileSize = tileH * 0.23f
    val gap = (tileSize * 0.16f).coerceAtLeast(1.dp)
    val corner = (tileSize * 0.20f).coerceAtLeast(2.dp)
    val density = LocalDensity.current
    val letterSp = with(density) { (tileSize * 0.56f).toSp() }

    val rows = listOf(
        listOf(
            'F' to GuessTileState.ABSENT,
            'A' to GuessTileState.PRESENT,
            'V' to GuessTileState.ABSENT,
            'O' to GuessTileState.ABSENT,
            'R' to GuessTileState.PRESENT
        ),
        listOf(
            'B' to GuessTileState.ABSENT,
            'R' to GuessTileState.CORRECT,
            'A' to GuessTileState.PRESENT,
            'I' to GuessTileState.ABSENT,
            'N' to GuessTileState.ABSENT
        ),
        listOf(
            'G' to GuessTileState.CORRECT,
            'R' to GuessTileState.CORRECT,
            'E' to GuessTileState.CORRECT,
            'A' to GuessTileState.CORRECT,
            'T' to GuessTileState.CORRECT
        )
    )

    val colorblindMode = LocalColorblindMode.current
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { (ch, state) ->
                    val bg = when (state) {
                        GuessTileState.ABSENT -> Color(0xFF334155)
                        GuessTileState.PRESENT -> if (colorblindMode) ColorblindPresentBlue else Color(0xFFCA8A04)
                        GuessTileState.CORRECT -> if (colorblindMode) ColorblindCorrectOrange else Color(0xFF16A34A)
                    }
                    Box(
                        modifier = Modifier
                            .size(tileSize)
                            .clip(RoundedCornerShape(corner))
                            .background(bg)
                            .border(0.5.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(corner)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ch.toString(),
                            style = centeredTileTextStyle(letterSp, OutfitFontFamily, FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun WordConnectTilePreview(
    tileW: Dp,
    tileH: Dp,
    boardTheme: GameBoardTheme = GameBoardTheme.DEFAULT
) {
    val density = LocalDensity.current
    val cellSize = tileH * 0.165f
    val gap = (cellSize * 0.14f).coerceAtLeast(0.8.dp)
    val corner = (cellSize * 0.22f).coerceAtLeast(1.6.dp)
    val cellBorder = (cellSize * 0.08f).coerceIn(0.5.dp, 0.8.dp)
    val letterSp = with(density) { (cellSize * 0.58f).toSp() }
    val wheelSize = tileH * 0.56f
    val wheelBorder = (wheelSize * 0.045f).coerceIn(0.8.dp, 1.5.dp)
    val wheelLetterSp = with(density) { (wheelSize * 0.19f).toSp() }
    val isCustom = boardTheme != GameBoardTheme.DEFAULT
    val accentBg = if (isCustom) boardTheme.darkSolidAccent else Color(0xFF0284C7)
    val accentHighlight = if (isCustom) boardTheme.darkInkAccent else Color(0xFF38BDF8)
    val emptyBg = if (isCustom) boardTheme.darkSurfaceBg else Color(0xFF1E293B)
    val emptyBorder = if (isCustom) boardTheme.darkBorder else Color(0xFF334155)

    Row(
        horizontalArrangement = Arrangement.spacedBy(tileW * 0.05f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Mini intersecting crossword using only wheel letters (P, L, A, Y): P L A Y + L A P
        val crossRows: List<List<Char?>> = listOf(
            listOf('P', 'L', 'A', 'Y'),
            listOf(null, 'A', null, null),
            listOf(null, 'P', null, null)
        )
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            crossRows.forEachIndexed { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { ch ->
                        if (ch == null) {
                            Spacer(modifier = Modifier.size(cellSize))
                        } else {
                            val isFilled = r == 0 || r == 1
                            Box(
                                modifier = Modifier
                                    .size(cellSize)
                                    .clip(RoundedCornerShape(corner))
                                    .background(if (isFilled) accentBg else emptyBg)
                                    .border(
                                        cellBorder,
                                        if (isFilled) accentHighlight else emptyBorder,
                                        RoundedCornerShape(corner)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isFilled) ch.toString() else "",
                                    style = centeredTileTextStyle(letterSp, OutfitFontFamily, FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // Letter wheel matching WordConnectScreen CircularLetterWheel
        val nodeSize = wheelSize * 0.30f
        Box(
            modifier = Modifier
                .size(wheelSize)
                .clip(CircleShape)
                .background(emptyBg.copy(alpha = 0.92f))
                .border(wheelBorder, emptyBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = (size.width * 0.085f).coerceAtLeast(1.dp.toPx())
                val top = Offset(size.width * 0.50f, size.height * 0.24f)
                val right = Offset(size.width * 0.76f, size.height * 0.50f)
                val bottom = Offset(size.width * 0.50f, size.height * 0.76f)
                val left = Offset(size.width * 0.24f, size.height * 0.50f)
                val pathColor = accentBg.copy(alpha = 0.72f)
                drawLine(pathColor, left, top, strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(pathColor, top, right, strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(pathColor, right, bottom, strokeWidth = stroke, cap = StrokeCap.Round)
            }

            val wheelLetters = listOf(
                Triple(Alignment.TopCenter, "L", true),
                Triple(Alignment.CenterEnd, "A", true),
                Triple(Alignment.BottomCenter, "Y", true),
                Triple(Alignment.CenterStart, "P", true)
            )
            wheelLetters.forEach { (align, letter, active) ->
                Box(
                    modifier = Modifier
                        .align(align)
                        .padding((wheelSize * 0.08f).coerceAtLeast(1.dp))
                        .size(nodeSize)
                        .clip(CircleShape)
                        .background(if (active) accentBg else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter,
                        style = centeredTileTextStyle(wheelLetterSp, OutfitFontFamily, FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
internal fun NonogramTilePreview(
    tileH: Dp,
    boardTheme: GameBoardTheme = GameBoardTheme.DEFAULT
) {
    val cellSize = tileH * 0.132f
    val colGutterH = cellSize * 1.15f
    val rowGutterW = cellSize * 2.20f
    val majorBorderWidth = (cellSize * 0.14f).coerceIn(0.8.dp, 1.5.dp)
    val density = LocalDensity.current
    val clueSp = with(density) { (cellSize * 0.58f).toSp() }

    val rowClues = listOf("1 1", "5", "5", "3", "1")
    val colClues = listOf("2", "4", "4", "4", "2")
    val pattern = listOf(
        listOf(0, 1, 0, 1, 0),
        listOf(1, 1, 1, 1, 1),
        listOf(1, 1, 1, 1, 1),
        listOf(0, 1, 1, 1, 0),
        listOf(2, 0, 1, 0, 2) // 2 = crossed cell
    )
    val isCustom = boardTheme != GameBoardTheme.DEFAULT
    val minorLineColor = if (isCustom) boardTheme.darkBorder else Color(0xFF334155)
    val majorLineColor = if (isCustom) boardTheme.darkMajorBorder else Color(0xFF94A3B8)
    val headerEvenBg = if (isCustom) boardTheme.darkHudBg else Color(0xFF172133)
    val headerOddBg = if (isCustom) boardTheme.darkSurfaceAltBg else Color(0xFF1E293B)
    val boardBg = if (isCustom) boardTheme.darkSurfaceBg else Color(0xFF1E293B)
    val fillColor = if (isCustom) boardTheme.darkSolidAccent else Color(0xFF10B981)

    Column(
        horizontalAlignment = Alignment.End
    ) {
        // Top column clues matching NonogramBoardView
        Row(
            modifier = Modifier
                .border(0.6.dp, minorLineColor, RectangleShape)
                .background(headerEvenBg)
        ) {
            colClues.forEachIndexed { idx, clue ->
                Box(
                    modifier = Modifier
                        .size(width = cellSize, height = colGutterH)
                        .background(if (idx % 2 == 1) headerOddBg else headerEvenBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = clue,
                        style = centeredTileTextStyle(clueSp, JetBrainsMonoFontFamily, FontWeight.Bold),
                        color = Color(0xFFF8FAFC),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(1.dp))

        Row(verticalAlignment = Alignment.Top) {
            // Row clues column
            Column(
                modifier = Modifier
                    .border(0.6.dp, minorLineColor, RectangleShape)
                    .background(headerEvenBg)
            ) {
                rowClues.forEachIndexed { r, clue ->
                    Box(
                        modifier = Modifier
                            .size(width = rowGutterW, height = cellSize)
                            .background(if (r % 2 == 1) headerOddBg else headerEvenBg)
                            .padding(end = (cellSize * 0.22f).coerceAtLeast(1.2.dp)),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = clue,
                            style = centeredTileTextStyle(
                                clueSp,
                                JetBrainsMonoFontFamily,
                                FontWeight.Bold,
                                textAlign = TextAlign.End
                            ),
                            color = Color(0xFFF8FAFC),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(1.dp))

            // 5x5 Nonogram board matching NonogramBoardView Canvas style
            Box(
                modifier = Modifier
                    .size(cellSize * 5)
                    .background(boardBg)
                    .border(majorBorderWidth, majorLineColor, RectangleShape)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cellPx = size.width / 5f
                    val fillInset = (cellPx * 0.06f).coerceAtLeast(0.5.dp.toPx())
                    val crossInset = cellPx * 0.28f
                    val crossStroke = (cellPx * 0.11f).coerceIn(0.8.dp.toPx(), 2.2.dp.toPx())

                    for (r in 0 until 5) {
                        for (c in 0 until 5) {
                            val left = c * cellPx
                            val top = r * cellPx
                            when (pattern[r][c]) {
                                1 -> drawRect(
                                    color = fillColor,
                                    topLeft = Offset(left + fillInset, top + fillInset),
                                    size = Size(cellPx - fillInset * 2f, cellPx - fillInset * 2f)
                                )
                                2 -> {
                                    drawLine(
                                        color = Color(0xFF64748B),
                                        start = Offset(left + crossInset, top + crossInset),
                                        end = Offset(left + cellPx - crossInset, top + cellPx - crossInset),
                                        strokeWidth = crossStroke,
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = Color(0xFF64748B),
                                        start = Offset(left + cellPx - crossInset, top + crossInset),
                                        end = Offset(left + crossInset, top + cellPx - crossInset),
                                        strokeWidth = crossStroke,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }

                    val minorStroke = 0.6.dp.toPx()
                    for (i in 1 until 5) {
                        val pos = i * cellPx
                        drawLine(
                            color = minorLineColor,
                            start = Offset(pos, 0f),
                            end = Offset(pos, size.height),
                            strokeWidth = minorStroke
                        )
                        drawLine(
                            color = minorLineColor,
                            start = Offset(0f, pos),
                            end = Offset(size.width, pos),
                            strokeWidth = minorStroke
                        )
                    }
                }
            }
        }
    }
}
