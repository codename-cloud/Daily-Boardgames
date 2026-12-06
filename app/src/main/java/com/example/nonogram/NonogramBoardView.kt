package com.example.nonogram

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.abs

@Composable
fun NonogramBoardView(
    puzzle: NonogramPuzzle,
    playerGrid: List<List<NonogramCellState>>,
    rowClueTokens: List<List<NonogramClueToken>>,
    colClueTokens: List<List<NonogramClueToken>>,
    highlightedCoord: Pair<Int, Int>?,
    errorFlashCoord: Pair<Int, Int>?,
    isDark: Boolean,
    isOledMode: Boolean,
    isWon: Boolean,
    onBeginStroke: (Int, Int) -> Unit,
    onDragCell: (Int, Int) -> Unit,
    onEndStroke: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestBeginStroke by rememberUpdatedState(onBeginStroke)
    val latestDragCell by rememberUpdatedState(onDragCell)
    val latestEndStroke by rememberUpdatedState(onEndStroke)

    val effectiveOled = isDark && isOledMode
    val size = puzzle.size
    val maxRowClues = (rowClueTokens.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)
    val maxColClues = (colClueTokens.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)

    val clueHeaderBg = when {
        effectiveOled -> Color(0xFF0A0D12)
        isDark -> Color(0xFF172133)
        else -> Color(0xFFF1F5F9)
    }
    val clueHighlightBg = when {
        effectiveOled -> Color(0xFF132620)
        isDark -> Color(0xFF1A3431)
        else -> Color(0xFFD1FAE5)
    }
    val clueAltBg = when {
        effectiveOled -> Color(0xFF11151E)
        isDark -> Color(0xFF1E293B)
        else -> Color(0xFFE8EEF5)
    }
    val clueActiveText = if (isDark || effectiveOled) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val clueSatisfiedText = if (isDark || effectiveOled) Color(0xFF475569) else Color(0xFF94A3B8)

    val cellBaseBg = when {
        effectiveOled -> Color(0xFF0B0E14)
        isDark -> Color(0xFF1E293B)
        else -> Color(0xFFF8FAFC)
    }
    val cellAltBlockBg = when {
        effectiveOled -> Color(0xFF121721)
        isDark -> Color(0xFF253247)
        else -> Color(0xFFEDF2F7)
    }
    val cellCrosshairBg = when {
        effectiveOled -> Color(0xFF142722)
        isDark -> Color(0xFF1B3532)
        else -> Color(0xFFD1FAE5).copy(alpha = 0.6f)
    }
    val fillBlockColor = if (isDark || effectiveOled) Color(0xFF10B981) else Color(0xFF059669)
    val crossStrokeColor = if (isDark || effectiveOled) Color(0xFF64748B) else Color(0xFF64748B)
    val minorLineColor = if (isDark || effectiveOled) Color(0xFF334155) else Color(0xFFCBD5E1)
    val majorLineColor = if (isDark || effectiveOled) Color(0xFF94A3B8) else Color(0xFF475569)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("nonogram_board"),
        contentAlignment = Alignment.Center
    ) {
        val rowSlotUnits = when (size) {
            5 -> 0.30f
            10 -> 0.44f
            else -> 0.56f
        }
        val colSlotUnits = when (size) {
            5 -> 0.28f
            10 -> 0.42f
            else -> 0.52f
        }
        val rowGutterUnits = (maxRowClues * rowSlotUnits + 0.14f).coerceAtLeast(
            when (size) {
                5 -> 0.55f
                10 -> 0.85f
                else -> 1.15f
            }
        )
        val colGutterUnits = (maxColClues * colSlotUnits + 0.10f).coerceAtLeast(
            when (size) {
                5 -> 0.52f
                10 -> 0.80f
                else -> 1.05f
            }
        )

        val rawCellSide = minOf(
            maxWidth / (size + rowGutterUnits),
            maxHeight / (size + colGutterUnits)
        )
        val cellSide: Dp = rawCellSide.coerceAtLeast(12.dp)
        val gridSide: Dp = cellSide * size
        val rowGutterWidth: Dp = (cellSide * rowGutterUnits).coerceAtMost(maxWidth - gridSide)
        val colGutterHeight: Dp = (cellSide * colGutterUnits).coerceAtMost(maxHeight - gridSide)

        val density = LocalDensity.current
        val clueFontSize = with(density) {
            when (size) {
                5 -> (cellSide * 0.28f).coerceIn(11.dp, 15.dp).toSp()
                10 -> (cellSide * 0.39f).coerceIn(9.dp, 13.dp).toSp()
                else -> (cellSide * 0.47f).coerceIn(7.5.dp, 10.5.dp).toSp()
            }
        }

        val clueTextStyle = TextStyle(
            fontSize = clueFontSize,
            lineHeight = clueFontSize,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.Both
            )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Top Row: Empty Corner Spacer + Column Clues
            Row(verticalAlignment = Alignment.Bottom) {
                Spacer(modifier = Modifier.size(width = rowGutterWidth, height = colGutterHeight))

                // Column clues container
                Row(
                    modifier = Modifier
                        .width(gridSide)
                        .height(colGutterHeight)
                        .padding(bottom = 2.dp)
                        .border(1.dp, minorLineColor, RectangleShape)
                ) {
                    for (c in 0 until size) {
                        val isColHighlighted = highlightedCoord?.second == c
                        val bg = when {
                            isColHighlighted -> clueHighlightBg
                            c % 2 == 1 -> clueAltBg
                            else -> clueHeaderBg
                        }
                        val tokens = colClueTokens.getOrElse(c) { emptyList() }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(bg)
                                .drawWithContent {
                                    drawContent()
                                    if (c < size - 1) {
                                        val isMajor = size >= 10 && (c + 1) % 5 == 0
                                        drawLine(
                                            color = if (isMajor) majorLineColor else minorLineColor,
                                            start = Offset(this.size.width, 0f),
                                            end = Offset(this.size.width, this.size.height),
                                            strokeWidth = if (isMajor) 1.8.dp.toPx() else 0.7.dp.toPx()
                                        )
                                    }
                                }
                                .padding(vertical = 1.dp),
                            verticalArrangement = Arrangement.spacedBy(0.5.dp, Alignment.Bottom),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            tokens.forEach { token ->
                                Box(
                                    modifier = Modifier.weight(1f, fill = false),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = token.value.toString(),
                                        style = clueTextStyle,
                                        color = if (token.isSatisfied) clueSatisfiedText else clueActiveText,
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

            // Bottom Row: Row Clues + Interactive N×N Grid
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    modifier = Modifier
                        .width(rowGutterWidth)
                        .height(gridSide)
                        .padding(end = 2.dp)
                        .border(1.dp, minorLineColor, RectangleShape)
                ) {
                    for (r in 0 until size) {
                        val isRowHighlighted = highlightedCoord?.first == r
                        val bg = when {
                            isRowHighlighted -> clueHighlightBg
                            r % 2 == 1 -> clueAltBg
                            else -> clueHeaderBg
                        }
                        val tokens = rowClueTokens.getOrElse(r) { emptyList() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .background(bg)
                                .drawWithContent {
                                    drawContent()
                                    if (r < size - 1) {
                                        val isMajor = size >= 10 && (r + 1) % 5 == 0
                                        drawLine(
                                            color = if (isMajor) majorLineColor else minorLineColor,
                                            start = Offset(0f, this.size.height),
                                            end = Offset(this.size.width, this.size.height),
                                            strokeWidth = if (isMajor) 1.8.dp.toPx() else 0.7.dp.toPx()
                                        )
                                    }
                                }
                                .padding(horizontal = 2.5.dp),
                            horizontalArrangement = Arrangement.spacedBy(
                                space = if (size == 15) 2.dp else 3.dp,
                                alignment = Alignment.End
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            tokens.forEach { token ->
                                Text(
                                    text = token.value.toString(),
                                    style = clueTextStyle,
                                    color = if (token.isSatisfied) clueSatisfiedText else clueActiveText,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.wrapContentSize(unbounded = true)
                                )
                            }
                        }
                    }
                }

                // Interactive N×N Grid
                Box(
                    modifier = Modifier
                        .size(gridSide)
                        .background(cellBaseBg)
                        .border(2.dp, majorLineColor, RectangleShape)
                        .semantics {
                            contentDescription = "Nonogram ${size} by ${size} puzzle grid"
                        }
                        .testTag("nonogram_grid")
                        .pointerInput(puzzle.id, size, isWon) {
                            if (isWon) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val cellPx = this.size.width.toFloat() / size
                                val startCol = (down.position.x / cellPx).toInt().coerceIn(0, size - 1)
                                val startRow = (down.position.y / cellPx).toInt().coerceIn(0, size - 1)

                                val visited = mutableSetOf<Pair<Int, Int>>()
                                visited.add(startRow to startCol)
                                latestBeginStroke(startRow, startCol)
                                down.consume()

                                var prevRow = startRow
                                var prevCol = startCol

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                        ?: break

                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }

                                    val x = change.position.x
                                    val y = change.position.y
                                    if (x in 0f..this.size.width.toFloat() && y in 0f..this.size.height.toFloat()) {
                                        val curCol = (x / cellPx).toInt().coerceIn(0, size - 1)
                                        val curRow = (y / cellPx).toInt().coerceIn(0, size - 1)
                                        if (curRow != prevRow || curCol != prevCol) {
                                            for ((stepR, stepC) in lineCellsBetween(prevRow, prevCol, curRow, curCol)) {
                                                if (visited.add(stepR to stepC)) {
                                                    latestDragCell(stepR, stepC)
                                                }
                                            }
                                            prevRow = curRow
                                            prevCol = curCol
                                        }
                                    }
                                    change.consume()
                                }
                                latestEndStroke()
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cellPx = this.size.width / size
                        val fillInset = (cellPx * 0.06f).coerceAtLeast(0.8.dp.toPx())
                        val crossInset = cellPx * 0.28f
                        val crossStroke = (cellPx * 0.10f).coerceIn(1.5.dp.toPx(), 3.dp.toPx())

                        for (r in 0 until size) {
                            for (c in 0 until size) {
                                val left = c * cellPx
                                val top = r * cellPx
                                val isCrosshair = highlightedCoord != null &&
                                    (highlightedCoord.first == r || highlightedCoord.second == c)
                                val isAltBlock = size >= 10 && (((r / 5) + (c / 5)) % 2 == 1)
                                val isErrorFlash = errorFlashCoord == (r to c)

                                val bg = when {
                                    isErrorFlash -> Color(0xFFEF4444).copy(alpha = 0.45f)
                                    isCrosshair -> cellCrosshairBg
                                    isAltBlock -> cellAltBlockBg
                                    else -> cellBaseBg
                                }
                                drawRect(
                                    color = bg,
                                    topLeft = Offset(left, top),
                                    size = Size(cellPx, cellPx)
                                )

                                when (playerGrid.getOrNull(r)?.getOrNull(c) ?: NonogramCellState.EMPTY) {
                                    NonogramCellState.FILLED -> {
                                        drawRect(
                                            color = fillBlockColor,
                                            topLeft = Offset(left + fillInset, top + fillInset),
                                            size = Size(cellPx - fillInset * 2f, cellPx - fillInset * 2f)
                                        )
                                    }
                                    NonogramCellState.CROSSED -> {
                                        val xColor = if (isErrorFlash) Color(0xFFEF4444) else crossStrokeColor
                                        drawLine(
                                            color = xColor,
                                            start = Offset(left + crossInset, top + crossInset),
                                            end = Offset(left + cellPx - crossInset, top + cellPx - crossInset),
                                            strokeWidth = crossStroke,
                                            cap = StrokeCap.Round
                                        )
                                        drawLine(
                                            color = xColor,
                                            start = Offset(left + cellPx - crossInset, top + crossInset),
                                            end = Offset(left + crossInset, top + cellPx - crossInset),
                                            strokeWidth = crossStroke,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                    NonogramCellState.EMPTY -> Unit
                                }
                            }
                        }

                        // Grid lines: minor first, then major 5×5 subgrid lines
                        val minorStroke = 0.8.dp.toPx()
                        val majorStroke = 2.dp.toPx()
                        for (i in 1 until size) {
                            if (size >= 10 && i % 5 == 0) continue
                            val pos = i * cellPx
                            drawLine(
                                color = minorLineColor,
                                start = Offset(pos, 0f),
                                end = Offset(pos, this.size.height),
                                strokeWidth = minorStroke
                            )
                            drawLine(
                                color = minorLineColor,
                                start = Offset(0f, pos),
                                end = Offset(this.size.width, pos),
                                strokeWidth = minorStroke
                            )
                        }
                        if (size >= 10) {
                            for (i in 5 until size step 5) {
                                val pos = i * cellPx
                                drawLine(
                                    color = majorLineColor,
                                    start = Offset(pos, 0f),
                                    end = Offset(pos, this.size.height),
                                    strokeWidth = majorStroke
                                )
                                drawLine(
                                    color = majorLineColor,
                                    start = Offset(0f, pos),
                                    end = Offset(this.size.width, pos),
                                    strokeWidth = majorStroke
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NonogramMiniPreview(
    solution: List<List<Boolean>>,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val size = solution.size
    if (size == 0) return
    val emptyTile = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)

    Canvas(
        modifier = modifier
            .background(emptyTile)
            .border(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1), RectangleShape)
            .padding(4.dp)
    ) {
        val cellPx = this.size.width / size
        val gap = (cellPx * 0.08f).coerceAtLeast(0.5f)
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (solution[r][c]) {
                    drawRect(
                        color = accentColor,
                        topLeft = Offset(c * cellPx + gap, r * cellPx + gap),
                        size = Size(cellPx - gap * 2f, cellPx - gap * 2f)
                    )
                }
            }
        }
    }
}

private fun lineCellsBetween(r0: Int, c0: Int, r1: Int, c1: Int): List<Pair<Int, Int>> {
    val result = mutableListOf<Pair<Int, Int>>()
    var x0 = c0
    var y0 = r0
    val dx = abs(c1 - c0)
    val dy = -abs(r1 - r0)
    val sx = if (c0 < c1) 1 else -1
    val sy = if (r0 < r1) 1 else -1
    var err = dx + dy

    while (true) {
        result.add(y0 to x0)
        if (x0 == c1 && y0 == r1) break
        val e2 = 2 * err
        if (e2 >= dy) {
            err += dy
            x0 += sx
        }
        if (e2 <= dx) {
            err += dx
            y0 += sy
        }
    }
    return result
}
