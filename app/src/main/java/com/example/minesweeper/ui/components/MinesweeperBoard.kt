package com.example.minesweeper.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.common.GameBoardTheme
import com.example.common.rememberGameBoardThemeColors
import com.example.minesweeper.model.Cell
import com.example.ui.theme.ColorblindAlertDark
import com.example.ui.theme.ColorblindAlertLight
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun MinesweeperBoard(
    board: List<List<Cell>>,
    fillScreen: Boolean,
    isOledMode: Boolean = false,
    dimSatisfiedNumbers: Boolean = true,
    overFlagWarning: Boolean = true,
    highlightNeighbors: Boolean = true,
    onCellClick: (row: Int, col: Int) -> Unit,
    onCellLongClick: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier,
    zoomScale: Float = 1f,
    onZoomScaleChange: (Float) -> Unit = {},
    boardTheme: GameBoardTheme = GameBoardTheme.DEFAULT
) {
    if (board.isEmpty()) return
    val rows = board.size
    val cols = board[0].size

    val latestZoomScale by rememberUpdatedState(zoomScale)
    val latestOnZoomScaleChange by rememberUpdatedState(onZoomScaleChange)
    val latestBoard by rememberUpdatedState(board)
    val latestHighlightNeighbors by rememberUpdatedState(highlightNeighbors)

    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode
    val themeColors = if (boardTheme != GameBoardTheme.DEFAULT) {
        rememberGameBoardThemeColors(boardTheme, isOledMode)
    } else {
        null
    }
    // Sharper grid lines and perimeter border in OLED mode so uncovered areas stay distinct from screen black
    val gridBorderColor = when {
        themeColors != null -> themeColors.borderColor
        effectiveOled -> Color(0xFF2B384B)
        isDark -> Color(0xFF1E293B)
        else -> Color(0xFF94A3B8)
    }
    val outerBorderColor = when {
        themeColors != null -> themeColors.majorBorderColor
        effectiveOled -> Color(0xFF475569)
        isDark -> Color(0xFF334155)
        else -> Color(0xFF94A3B8)
    }
    val density = LocalDensity.current
    val viewConfiguration = LocalViewConfiguration.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("minesweeper_board"),
        contentAlignment = Alignment.Center
    ) {
        val totalWidthPx = constraints.maxWidth
        val totalHeightPx = constraints.maxHeight
        if (totalWidthPx <= 0 || totalHeightPx <= 0) return@BoxWithConstraints

        // Cells are exact integer-pixel squares so cols * side and rows * side match the board perimeter with 0px drift
        val baseCellPx = minOf(totalWidthPx / cols, totalHeightPx / rows).coerceAtLeast(1)
        val effectiveZoom = zoomScale.coerceIn(1f, 2.5f)
        val zoomedCellPx = (baseCellPx * effectiveZoom).roundToInt().coerceAtLeast(1)

        val totalGridWidthPx = zoomedCellPx * cols
        val totalGridHeightPx = zoomedCellPx * rows
        val viewportWidthPx = minOf(totalGridWidthPx, totalWidthPx)
        val viewportHeightPx = minOf(totalGridHeightPx, totalHeightPx)

        val zoomedCellSide = with(density) { zoomedCellPx.toDp() }
        val totalGridWidth = with(density) { totalGridWidthPx.toDp() }
        val totalGridHeight = with(density) { totalGridHeightPx.toDp() }
        val viewportWidth = with(density) { viewportWidthPx.toDp() }
        val viewportHeight = with(density) { viewportHeightPx.toDp() }
        val gridLineStrokePx = with(density) { 1.dp.toPx() }.roundToInt().coerceAtLeast(1).toFloat()
        val outerBorderStrokePx = with(density) { (if (effectiveOled || isDark) 1.5.dp else 1.dp).toPx() }.coerceAtLeast(1f)

        val maxScrollX = (totalGridWidthPx - viewportWidthPx).coerceAtLeast(0).toFloat()
        val maxScrollY = (totalGridHeightPx - viewportHeightPx).coerceAtLeast(0).toFloat()

        val latestMaxScrollX by rememberUpdatedState(maxScrollX)
        val latestMaxScrollY by rememberUpdatedState(maxScrollY)
        val latestZoomedCellPx by rememberUpdatedState(zoomedCellPx)

        var scrollX by remember(rows, cols) { mutableFloatStateOf(0f) }
        var scrollY by remember(rows, cols) { mutableFloatStateOf(0f) }
        var pressedHighlightCell by remember(rows, cols) { mutableStateOf<Pair<Int, Int>?>(null) }
        var suppressNextRevealTap by remember(rows, cols) { mutableStateOf<Pair<Int, Int>?>(null) }

        LaunchedEffect(highlightNeighbors) {
            if (!highlightNeighbors) {
                pressedHighlightCell = null
                suppressNextRevealTap = null
            }
        }

        LaunchedEffect(suppressNextRevealTap) {
            if (suppressNextRevealTap != null) {
                delay(120L)
                suppressNextRevealTap = null
            }
        }

        LaunchedEffect(effectiveZoom, maxScrollX, maxScrollY) {
            if (effectiveZoom <= 1.001f) {
                scrollX = 0f
                scrollY = 0f
            } else {
                scrollX = scrollX.coerceIn(0f, maxScrollX)
                scrollY = scrollY.coerceIn(0f, maxScrollY)
            }
        }

        Box(
            modifier = Modifier
                .size(width = viewportWidth, height = viewportHeight)
                .clipToBounds()
                .drawWithContent {
                    drawContent()
                    val halfStroke = outerBorderStrokePx / 2f
                    drawRect(
                        color = outerBorderColor,
                        topLeft = Offset(halfStroke, halfStroke),
                        size = Size(size.width - outerBorderStrokePx, size.height - outerBorderStrokePx),
                        style = Stroke(width = outerBorderStrokePx)
                    )
                }
                .pointerInput(rows, cols, baseCellPx) {
                    val touchSlop = viewConfiguration.touchSlop
                    val holdThresholdMs = viewConfiguration.longPressTimeoutMillis.coerceAtLeast(350L)
                    coroutineScope {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            val downPos = down.position
                            var panActive = false
                            var pinchActive = false
                            var didActivateHoldHighlight = false

                            val candidateHighlightCoord = if (latestHighlightNeighbors) {
                                val cellSidePx = latestZoomedCellPx.coerceAtLeast(1)
                                val hitCol = ((downPos.x + scrollX) / cellSidePx).toInt()
                                val hitRow = ((downPos.y + scrollY) / cellSidePx).toInt()
                                val touchedCell = latestBoard.getOrNull(hitRow)?.getOrNull(hitCol)
                                if (touchedCell != null && touchedCell.isRevealed && touchedCell.adjacentMines > 0) {
                                    hitRow to hitCol
                                } else {
                                    null
                                }
                            } else {
                                null
                            }

                            var highlightJob: Job? = if (candidateHighlightCoord != null) {
                                launch {
                                    delay(holdThresholdMs)
                                    if (latestHighlightNeighbors) {
                                        didActivateHoldHighlight = true
                                        pressedHighlightCell = candidateHighlightCoord
                                    }
                                }
                            } else {
                                null
                            }

                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) {
                                    highlightJob?.cancel()
                                    highlightJob = null
                                    val activeHighlight = pressedHighlightCell
                                    if (didActivateHoldHighlight &&
                                        activeHighlight != null &&
                                        !panActive &&
                                        !pinchActive
                                    ) {
                                        suppressNextRevealTap = activeHighlight
                                    }
                                    pressedHighlightCell = null
                                    if (pinchActive || panActive) {
                                        event.changes.forEach { it.consume() }
                                    }
                                    break
                                }

                                if (pressed.size >= 2) {
                                    pinchActive = true
                                    highlightJob?.cancel()
                                    highlightJob = null
                                    pressedHighlightCell = null
                                    val zoomChange = event.calculateZoom()
                                    val panDelta = event.calculatePan()
                                    val centroid = event.calculateCentroid(useCurrent = false)

                                    val oldZoom = latestZoomScale.coerceIn(1f, 2.5f)
                                    val newZoom = (oldZoom * zoomChange).coerceIn(1f, 2.5f)
                                    val scaleRatio = if (oldZoom > 0f) newZoom / oldZoom else 1f
                                    val newCellPx = (baseCellPx * newZoom).roundToInt().coerceAtLeast(1)
                                    val newGridW = (newCellPx * cols).toFloat()
                                    val newGridH = (newCellPx * rows).toFloat()
                                    val vpW = this@pointerInput.size.width.toFloat()
                                    val vpH = this@pointerInput.size.height.toFloat()
                                    val maxSX = (newGridW - vpW).coerceAtLeast(0f)
                                    val maxSY = (newGridH - vpH).coerceAtLeast(0f)

                                    if (newZoom <= 1.001f) {
                                        scrollX = 0f
                                        scrollY = 0f
                                    } else {
                                        val focusX = scrollX + centroid.x
                                        val focusY = scrollY + centroid.y
                                        scrollX = (focusX * scaleRatio - centroid.x - panDelta.x).coerceIn(0f, maxSX)
                                        scrollY = (focusY * scaleRatio - centroid.y - panDelta.y).coerceIn(0f, maxSY)
                                    }
                                    if (abs(newZoom - oldZoom) > 0.0005f) {
                                        latestOnZoomScaleChange(newZoom)
                                    }
                                    event.changes.forEach { it.consume() }
                                    continue
                                }

                                val primary = pressed.firstOrNull { it.id == down.id } ?: pressed.first()
                                val dist = hypot(
                                    (primary.position.x - downPos.x).toDouble(),
                                    (primary.position.y - downPos.y).toDouble()
                                ).toFloat()
                                if (dist > touchSlop) {
                                    highlightJob?.cancel()
                                    highlightJob = null
                                    pressedHighlightCell = null
                                }
                                if (!pinchActive && (latestMaxScrollX > 0f || latestMaxScrollY > 0f)) {
                                    if (!panActive && dist > touchSlop) {
                                        panActive = true
                                    }
                                    if (panActive) {
                                        val delta = primary.positionChange()
                                        scrollX = (scrollX - delta.x).coerceIn(0f, latestMaxScrollX)
                                        scrollY = (scrollY - delta.y).coerceIn(0f, latestMaxScrollY)
                                        primary.consume()
                                    }
                                } else if (pinchActive) {
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.TopStart
        ) {
            Box(
                modifier = Modifier
                    .wrapContentWidth(Alignment.Start, unbounded = true)
                    .wrapContentHeight(Alignment.Top, unbounded = true)
                    .size(width = totalGridWidth, height = totalGridHeight)
                    .graphicsLayer {
                        translationX = -scrollX
                        translationY = -scrollY
                    }
            ) {
                val activeCenter = if (highlightNeighbors) pressedHighlightCell else null
                Column(modifier = Modifier.fillMaxSize()) {
                    for (r in 0 until rows) {
                        Row {
                            for (c in 0 until cols) {
                                val cell = board[r][c]
                                val adjacentFlags = if (cell.isRevealed && cell.adjacentMines > 0) {
                                    countAdjacentFlags(board, r, c, rows, cols)
                                } else {
                                    0
                                }
                                val isSatisfied = dimSatisfiedNumbers &&
                                    cell.isRevealed &&
                                    cell.adjacentMines > 0 &&
                                    adjacentFlags == cell.adjacentMines
                                val isOverFlagged = overFlagWarning &&
                                    cell.isRevealed &&
                                    cell.adjacentMines > 0 &&
                                    adjacentFlags > cell.adjacentMines
                                val isHighlightCenter = activeCenter != null &&
                                    activeCenter.first == r &&
                                    activeCenter.second == c
                                val isHighlightedNeighbor = activeCenter != null &&
                                    !isHighlightCenter &&
                                    abs(r - activeCenter.first) <= 1 &&
                                    abs(c - activeCenter.second) <= 1

                                CellView(
                                    cell = cell,
                                    side = zoomedCellSide,
                                    isOledMode = isOledMode,
                                    boardTheme = boardTheme,
                                    isSatisfied = isSatisfied,
                                    isOverFlagged = isOverFlagged,
                                    isHighlightCenter = isHighlightCenter,
                                    isHighlightedNeighbor = isHighlightedNeighbor,
                                    onClick = {
                                        val coord = r to c
                                        if (suppressNextRevealTap == coord) {
                                            suppressNextRevealTap = null
                                        } else {
                                            onCellClick(r, c)
                                        }
                                    },
                                    onLongClick = if (highlightNeighbors && cell.isRevealed) {
                                        null
                                    } else {
                                        { onCellLongClick(r, c) }
                                    }
                                )
                            }
                        }
                    }
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stepPx = zoomedCellPx.toFloat()
                    for (c in 1 until cols) {
                        val x = c * stepPx
                        drawLine(
                            color = gridBorderColor,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = gridLineStrokePx
                        )
                    }
                    for (r in 1 until rows) {
                        val y = r * stepPx
                        drawLine(
                            color = gridBorderColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = gridLineStrokePx
                        )
                    }
                }
            }
        }

        if (effectiveZoom > 1.02f) {
            val resetZoomCd = stringResource(R.string.cd_reset_board_zoom)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(48.dp)
                    .clickable(role = Role.Button) {
                        latestOnZoomScaleChange(1f)
                    }
                    .semantics { contentDescription = resetZoomCd }
                    .testTag("minesweeper_zoom_reset_chip"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            (if (effectiveOled) Color(0xFF171717) else if (isDark) Color(0xFF1E293B) else Color.White)
                                .copy(alpha = 0.92f)
                        )
                        .border(1.dp, Color(0xFF2563EB).copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = Color(0xFF3B82F6),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private fun countAdjacentFlags(
    board: List<List<Cell>>,
    row: Int,
    col: Int,
    rows: Int,
    cols: Int
): Int {
    var count = 0
    for (dr in -1..1) {
        for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val nr = row + dr
            val nc = col + dc
            if (nr in 0 until rows && nc in 0 until cols && board[nr][nc].isFlagged) {
                count++
            }
        }
    }
    return count
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CellView(
    cell: Cell,
    side: Dp,
    isOledMode: Boolean = false,
    boardTheme: GameBoardTheme = GameBoardTheme.DEFAULT,
    isSatisfied: Boolean = false,
    isOverFlagged: Boolean = false,
    isHighlightCenter: Boolean = false,
    isHighlightedNeighbor: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?
) {
    val isDark = LocalIsDarkTheme.current
    val colorblindMode = LocalColorblindMode.current
    val effectiveOled = isDark && isOledMode
    val alertColor = if (colorblindMode) {
        if (isDark) ColorblindAlertDark else ColorblindAlertLight
    } else {
        Color(0xFFEF4444)
    }
    val themeColors = if (boardTheme != GameBoardTheme.DEFAULT) {
        rememberGameBoardThemeColors(boardTheme, isOledMode)
    } else {
        null
    }

    // In OLED mode, give revealed cells an ultra-deep charcoal surface (#0A0E17) so empty regions
    // remain distinct from pure-black screen margins while staying OLED-friendly.
    val baseBg = when {
        cell.isExploded -> alertColor
        cell.isRevealed -> when {
            themeColors != null -> themeColors.surfaceBackground
            effectiveOled -> Color(0xFF0A0E17)
            isDark -> Color(0xFF1E293B)
            else -> Color(0xFFE2E8F0)
        }
        else -> when {
            themeColors != null -> themeColors.coveredCellBackground
            isDark -> Color(0xFF334155)
            else -> Color(0xFFCBD5E1)
        }
    }
    val backgroundColor = when {
        isOverFlagged -> when {
            colorblindMode && isDark -> Color(0xFF422111)
            colorblindMode -> Color(0xFFFFEDD5)
            isDark -> Color(0xFF3B151E)
            else -> Color(0xFFFEE2E2)
        }
        isHighlightedNeighbor && !cell.isRevealed && !cell.isFlagged ->
            if (isDark) Color(0xFF284878) else Color(0xFF93C5FD)
        isHighlightedNeighbor && cell.isFlagged ->
            if (isDark) Color(0xFF4B3726) else Color(0xFFFDE68A)
        else -> baseBg
    }

    // Calculate font size responsive to cell dimension
    val fontSizeSp = (side.value * 0.58f).coerceIn(10f, 30f).sp

    Box(
        modifier = Modifier
            .size(side)
            .testTag("cell_${cell.row}_${cell.col}")
            .background(backgroundColor)
            .then(
                when {
                    isOverFlagged -> Modifier.border(
                        if (colorblindMode) 1.6.dp else 1.2.dp,
                        alertColor.copy(alpha = if (isDark) 0.85f else 0.78f)
                    )
                    isHighlightCenter -> Modifier.border(
                        1.5.dp,
                        Color(0xFF3B82F6).copy(alpha = 0.9f)
                    )
                    isHighlightedNeighbor -> Modifier.border(
                        1.2.dp,
                        Color(0xFF60A5FA).copy(alpha = if (isDark) 0.75f else 0.85f)
                    )
                    else -> Modifier
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            cell.isFlagged -> {
                if (cell.isFalseFlag) {
                    MinesweeperFalseFlagIcon(
                        modifier = Modifier.size(side * 0.68f),
                        color = alertColor
                    )
                } else {
                    MinesweeperFlagIcon(
                        modifier = Modifier.size(side * 0.62f),
                        color = alertColor
                    )
                }
            }
            cell.isRevealed && cell.isMine -> {
                val mineColor = when {
                    cell.isExploded -> Color(0xFF111827)
                    isDark -> Color(0xFFE2E8F0)
                    else -> Color(0xFF1E293B)
                }
                MinesweeperMineIcon(
                    modifier = Modifier.size(side * 0.66f),
                    color = mineColor,
                    glintColor = if (cell.isExploded) Color.White.copy(alpha = 0.72f) else if (isDark) Color(0xFF0F172A).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.75f)
                )
            }
            cell.isRevealed && cell.adjacentMines > 0 -> {
                val baseNumberColor = getNumberColor(cell.adjacentMines, isDark, colorblindMode)
                val numberColor = when {
                    isOverFlagged -> if (colorblindMode) alertColor else if (isDark) Color(0xFFFB7185) else Color(0xFFDC2626)
                    isSatisfied -> lerp(
                        start = baseNumberColor,
                        stop = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                        fraction = 0.58f
                    ).copy(
                        alpha = when {
                            effectiveOled -> 0.34f
                            isDark -> 0.32f
                            else -> 0.36f
                        }
                    )
                    else -> baseNumberColor
                }
                Text(
                    text = cell.adjacentMines.toString(),
                    color = numberColor,
                    fontSize = fontSizeSp,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = if (isSatisfied && !isOverFlagged) FontWeight.Normal else FontWeight.Bold
                )
            }
        }
        if (colorblindMode && isOverFlagged) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(1.dp)
                    .size((side * 0.28f).coerceIn(7.dp, 11.dp))
                    .clip(CircleShape)
                    .background(alertColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "!",
                    color = Color.White,
                    fontSize = (side.value * 0.20f).coerceIn(5.5f, 8.5f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = (side.value * 0.20f).coerceIn(5.5f, 8.5f).sp
                )
            }
        }
    }
}

private fun getNumberColor(count: Int, isDark: Boolean, colorblindMode: Boolean): Color {
    if (colorblindMode) {
        return when (count) {
            1 -> if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8) // Strong Blue
            2 -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0369A1) // Sky / Deep Cyan
            3 -> if (isDark) Color(0xFFFB923C) else Color(0xFFC2410C) // Bright Orange / Burnt Orange
            4 -> if (isDark) Color(0xFFC084FC) else Color(0xFF6D28D9) // Violet
            5 -> if (isDark) Color(0xFFFACC15) else Color(0xFF854D0E) // Yellow / Dark Ochre
            6 -> if (isDark) Color(0xFFF472B6) else Color(0xFF9D174D) // Magenta / Rose
            7 -> if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A) // High-contrast Slate
            8 -> if (isDark) Color(0xFF94A3B8) else Color(0xFF475569) // Neutral Gray
            else -> Color.Gray
        }
    }
    return when (count) {
        1 -> if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB) // Blue
        2 -> if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A) // Green
        3 -> if (isDark) Color(0xFFF87171) else Color(0xFFDC2626) // Red
        4 -> if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED) // Purple
        5 -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706) // Amber/Maroon
        6 -> if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488) // Teal
        7 -> if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B) // Dark/Light Slate
        8 -> if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B) // Gray
        else -> Color.Gray
    }
}

@Composable
fun MinesweeperFlagIcon(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFEF4444)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)
        val ox = (w - s) / 2f
        val oy = (h - s) / 2f

        val poleX = ox + s * 0.27f
        val poleTop = oy + s * 0.14f
        val poleBottom = oy + s * 0.86f
        val poleStroke = (s * 0.115f).coerceAtLeast(1.2.dp.toPx())

        drawLine(
            color = color,
            start = Offset(poleX, poleTop),
            end = Offset(poleX, poleBottom),
            strokeWidth = poleStroke,
            cap = StrokeCap.Round
        )

        val flagPath = Path().apply {
            moveTo(poleX, oy + s * 0.15f)
            lineTo(ox + s * 0.81f, oy + s * 0.15f)
            lineTo(ox + s * 0.63f, oy + s * 0.355f)
            lineTo(ox + s * 0.81f, oy + s * 0.56f)
            lineTo(poleX, oy + s * 0.56f)
            close()
        }
        val cornerStroke = Stroke(
            width = (s * 0.065f).coerceAtLeast(0.8.dp.toPx()),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        drawPath(path = flagPath, color = color, style = Fill)
        drawPath(path = flagPath, color = color, style = cornerStroke)
    }
}

@Composable
fun MinesweeperMineIcon(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF1E293B),
    glintColor: Color = Color.White.copy(alpha = 0.72f)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)
        val cx = w / 2f
        val cy = h / 2f

        val spikeStroke = (s * 0.11f).coerceAtLeast(1.2.dp.toPx())
        val cardinal = s * 0.42f
        val diag = s * 0.30f

        drawLine(color, Offset(cx - cardinal, cy), Offset(cx + cardinal, cy), spikeStroke, StrokeCap.Round)
        drawLine(color, Offset(cx, cy - cardinal), Offset(cx, cy + cardinal), spikeStroke, StrokeCap.Round)
        drawLine(color, Offset(cx - diag, cy - diag), Offset(cx + diag, cy + diag), spikeStroke, StrokeCap.Round)
        drawLine(color, Offset(cx + diag, cy - diag), Offset(cx - diag, cy + diag), spikeStroke, StrokeCap.Round)

        drawCircle(
            color = color,
            radius = s * 0.27f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = glintColor,
            radius = s * 0.068f,
            center = Offset(cx - s * 0.085f, cy - s * 0.085f)
        )
    }
}

@Composable
fun MinesweeperFalseFlagIcon(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFEF4444)
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        MinesweeperFlagIcon(
            modifier = Modifier.fillMaxSize(0.82f),
            color = color.copy(alpha = 0.38f)
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val pad = minOf(w, h) * 0.12f
            val stroke = (minOf(w, h) * 0.15f).coerceAtLeast(1.5.dp.toPx())
            drawLine(color, Offset(pad, pad), Offset(w - pad, h - pad), stroke, StrokeCap.Round)
            drawLine(color, Offset(w - pad, pad), Offset(pad, h - pad), stroke, StrokeCap.Round)
        }
    }
}
