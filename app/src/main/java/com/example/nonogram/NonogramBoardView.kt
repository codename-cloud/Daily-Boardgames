package com.example.nonogram

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.common.GameBoardTheme
import com.example.common.rememberGameBoardThemeColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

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
    modifier: Modifier = Modifier,
    completionBurst: NonogramCompletionBurst? = null,
    dragToFillEnabled: Boolean = false,
    zoomScale: Float = 1f,
    onZoomScaleChange: (Float) -> Unit = {},
    boardTheme: GameBoardTheme = GameBoardTheme.DEFAULT
) {
    val latestBeginStroke by rememberUpdatedState(onBeginStroke)
    val latestDragCell by rememberUpdatedState(onDragCell)
    val latestEndStroke by rememberUpdatedState(onEndStroke)
    val latestDragToFillEnabled by rememberUpdatedState(dragToFillEnabled)
    val latestZoomScale by rememberUpdatedState(zoomScale)
    val latestOnZoomScaleChange by rememberUpdatedState(onZoomScaleChange)

    val effectiveOled = isDark && isOledMode
    val themeColors = if (boardTheme != GameBoardTheme.DEFAULT) {
        rememberGameBoardThemeColors(boardTheme, isOledMode)
    } else {
        null
    }
    val size = puzzle.size
    val maxColClues = (colClueTokens.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)

    val clueHeaderBg = when {
        themeColors != null -> themeColors.hudBackground
        effectiveOled -> Color(0xFF0A0D12)
        isDark -> Color(0xFF172133)
        else -> Color(0xFFF1F5F9)
    }
    val clueHighlightBg = when {
        themeColors != null -> themeColors.solidAccent.copy(alpha = if (isDark || effectiveOled) 0.28f else 0.20f)
        effectiveOled -> Color(0xFF132620)
        isDark -> Color(0xFF1A3431)
        else -> Color(0xFFD1FAE5)
    }
    val clueAltBg = when {
        themeColors != null -> themeColors.surfaceAltBackground
        effectiveOled -> Color(0xFF11151E)
        isDark -> Color(0xFF1E293B)
        else -> Color(0xFFE8EEF5)
    }
    val clueActiveText = if (isDark || effectiveOled) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val clueSatisfiedText = if (isDark || effectiveOled) Color(0xFF7D90A8) else Color(0xFF94A3B8)

    val cellBaseBg = when {
        themeColors != null -> themeColors.surfaceBackground
        effectiveOled -> Color(0xFF0B0E14)
        isDark -> Color(0xFF1E293B)
        else -> Color(0xFFF8FAFC)
    }
    val cellAltBlockBg = when {
        themeColors != null -> themeColors.surfaceAltBackground
        effectiveOled -> Color(0xFF121721)
        isDark -> Color(0xFF253247)
        else -> Color(0xFFEDF2F7)
    }
    val cellCrosshairBg = when {
        themeColors != null -> themeColors.solidAccent.copy(alpha = if (isDark || effectiveOled) 0.20f else 0.14f)
        effectiveOled -> Color(0xFF142722)
        isDark -> Color(0xFF1B3532)
        else -> Color(0xFFD1FAE5).copy(alpha = 0.6f)
    }
    val fillBlockColor = when {
        themeColors != null -> themeColors.solidAccent
        isDark || effectiveOled -> Color(0xFF10B981)
        else -> Color(0xFF059669)
    }
    val crossStrokeColor = Color(0xFF64748B)
    val minorLineColor = themeColors?.borderColor
        ?: if (isDark || effectiveOled) Color(0xFF334155) else Color(0xFFCBD5E1)
    val majorLineColor = themeColors?.majorBorderColor
        ?: if (isDark || effectiveOled) Color(0xFF94A3B8) else Color(0xFF475569)
    val completionGlowColor = when {
        boardTheme == GameBoardTheme.SAGE -> if (isDark || effectiveOled) Color(0xFF38BDF8) else Color(0xFF0284C7)
        themeColors != null -> themeColors.inkAccent
        isDark || effectiveOled -> Color(0xFF34D399)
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
                animationSpec = tween(durationMillis = 520, easing = LinearEasing)
            )
            completionProgress.snapTo(0f)
        }
    }

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val viewConfiguration = LocalViewConfiguration.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("nonogram_board"),
        contentAlignment = Alignment.Center
    ) {
        val estCellSide = minOf(maxWidth / (size + 1.4f), maxHeight / (size + 1.4f))
        val clueFontSize = with(density) {
            when (size) {
                5 -> (estCellSide * 0.28f).coerceIn(11.dp, 15.dp).toSp()
                10 -> (estCellSide * 0.36f).coerceIn(9.5.dp, 13.dp).toSp()
                else -> (estCellSide * 0.45f).coerceIn(8.dp, 10.5.dp).toSp()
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

        val rowTokenGapDp = if (size == 15) 2.dp else 3.dp
        val rowTokenGapPx = with(density) { rowTokenGapDp.toPx() }
        val maxRowTextWidthPx = remember(rowClueTokens, clueTextStyle, rowTokenGapPx) {
            rowClueTokens.maxOfOrNull { row ->
                if (row.isEmpty()) 0f
                else {
                    val tokensWidth = row.sumOf { token ->
                        textMeasurer.measure(token.value.toString(), style = clueTextStyle).size.width
                    }.toFloat()
                    tokensWidth + rowTokenGapPx * (row.size - 1)
                }
            } ?: 0f
        }
        val singleDigitHeightPx = remember(clueTextStyle) {
            textMeasurer.measure("0", style = clueTextStyle).size.height.toFloat()
        }

        val minRowGutter = when (size) {
            5 -> 28.dp
            10 -> 30.dp
            else -> 32.dp
        }
        val minColGutter = when (size) {
            5 -> 28.dp
            10 -> 30.dp
            else -> 32.dp
        }

        val measuredRowGutterWidth = with(density) { maxRowTextWidthPx.toDp() } + 8.dp
        val rowGutterWidth: Dp = measuredRowGutterWidth.coerceIn(
            minRowGutter,
            (maxWidth * 0.28f).coerceAtLeast(minRowGutter)
        )

        val colLineHeightDp = with(density) { singleDigitHeightPx.toDp() }
        val measuredColGutterHeight = colLineHeightDp * maxColClues + 1.5.dp * (maxColClues - 1) + 7.dp
        val colGutterHeight: Dp = measuredColGutterHeight.coerceIn(
            minColGutter,
            (maxHeight * 0.28f).coerceAtLeast(minColGutter)
        )

        val baseCellSide: Dp = minOf(
            (maxWidth - rowGutterWidth) / size,
            (maxHeight - colGutterHeight) / size
        ).coerceAtLeast(12.dp)

        val effectiveZoom = zoomScale.coerceIn(1f, 2.5f)
        val zoomedCellSide: Dp = baseCellSide * effectiveZoom
        val totalGridSide: Dp = zoomedCellSide * size

        val viewportGridWidth: Dp = minOf(
            totalGridSide,
            (maxWidth - rowGutterWidth).coerceAtLeast(baseCellSide)
        )
        val viewportGridHeight: Dp = minOf(
            totalGridSide,
            (maxHeight - colGutterHeight).coerceAtLeast(baseCellSide)
        )

        val totalGridPx = with(density) { totalGridSide.toPx() }
        val vpWidthPx = with(density) { viewportGridWidth.toPx() }
        val vpHeightPx = with(density) { viewportGridHeight.toPx() }
        val maxScrollX = (totalGridPx - vpWidthPx).coerceAtLeast(0f)
        val maxScrollY = (totalGridPx - vpHeightPx).coerceAtLeast(0f)

        val latestMaxScrollX by rememberUpdatedState(maxScrollX)
        val latestMaxScrollY by rememberUpdatedState(maxScrollY)

        var scrollX by remember(puzzle.id) { mutableFloatStateOf(0f) }
        var scrollY by remember(puzzle.id) { mutableFloatStateOf(0f) }
        var prevAppliedZoom by remember(puzzle.id) { mutableFloatStateOf(effectiveZoom) }

        LaunchedEffect(effectiveZoom, maxScrollX, maxScrollY) {
            if (effectiveZoom <= 1.001f) {
                scrollX = 0f
                scrollY = 0f
            } else {
                scrollX = scrollX.coerceIn(0f, maxScrollX)
                scrollY = scrollY.coerceIn(0f, maxScrollY)
            }
            prevAppliedZoom = effectiveZoom
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Top Row: Corner Zoom Reset Chip + Sticky Column Clues
            Row(verticalAlignment = Alignment.Bottom) {
                val resetBoardZoomCd = stringResource(R.string.cd_reset_board_zoom)
                val resetZoomShortCd = stringResource(R.string.nonogram_cd_reset_zoom)
                Box(
                    modifier = Modifier
                        .size(width = rowGutterWidth, height = colGutterHeight)
                        .then(
                            if (effectiveZoom > 1.02f) {
                                Modifier
                                    .clickable(role = Role.Button) {
                                        latestOnZoomScaleChange(1f)
                                    }
                                    .semantics { contentDescription = resetBoardZoomCd }
                                    .testTag("nonogram_zoom_reset_chip")
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (effectiveZoom > 1.02f) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(fillBlockColor.copy(alpha = 0.2f))
                                .border(1.dp, fillBlockColor.copy(alpha = 0.6f), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = resetZoomShortCd,
                                tint = fillBlockColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Sticky Column clues container (scrolls horizontally with the grid)
                Box(
                    modifier = Modifier
                        .width(viewportGridWidth)
                        .height(colGutterHeight)
                        .border(1.dp, minorLineColor, RectangleShape)
                        .clipToBounds()
                        .pointerInput(puzzle.id, maxScrollX) {
                            if (maxScrollX <= 0f) return@pointerInput
                            detectHorizontalDragGestures { change, dragAmount ->
                                change.consume()
                                scrollX = (scrollX - dragAmount).coerceIn(0f, maxScrollX)
                            }
                        },
                    contentAlignment = Alignment.TopStart
                ) {
                    Row(
                        modifier = Modifier
                            .wrapContentWidth(Alignment.Start, unbounded = true)
                            .width(totalGridSide)
                            .fillMaxHeight()
                            .graphicsLayer { translationX = -scrollX }
                    ) {
                        for (c in 0 until size) {
                            val isColHighlighted = highlightedCoord?.second == c
                            val burstProgress = completionProgress.value
                            val colHeaderPulse = if (
                                burstProgress > 0f &&
                                completionBurst != null &&
                                c in completionBurst.completedCols
                            ) {
                                kotlin.math.sin(burstProgress * kotlin.math.PI).toFloat().coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            val bg = when {
                                isColHighlighted -> clueHighlightBg
                                c % 2 == 1 -> clueAltBg
                                else -> clueHeaderBg
                            }
                            val tokens = colClueTokens.getOrElse(c) { emptyList() }
                            Column(
                                modifier = Modifier
                                    .width(zoomedCellSide)
                                    .fillMaxHeight()
                                    .background(bg)
                                    .drawWithContent {
                                        drawContent()
                                        if (colHeaderPulse > 0f) {
                                            val maxAlpha = if (isDark || effectiveOled) 0.34f else 0.26f
                                            drawRect(completionGlowColor.copy(alpha = maxAlpha * colHeaderPulse))
                                        }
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
                                verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.Bottom),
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
            }

            // Bottom Row: Sticky Row Clues + Interactive Viewport Grid
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .width(rowGutterWidth)
                        .height(viewportGridHeight)
                        .border(1.dp, minorLineColor, RectangleShape)
                        .clipToBounds()
                        .pointerInput(puzzle.id, maxScrollY) {
                            if (maxScrollY <= 0f) return@pointerInput
                            detectVerticalDragGestures { change, dragAmount ->
                                change.consume()
                                scrollY = (scrollY - dragAmount).coerceIn(0f, maxScrollY)
                            }
                        },
                    contentAlignment = Alignment.TopStart
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(Alignment.Top, unbounded = true)
                            .height(totalGridSide)
                            .graphicsLayer { translationY = -scrollY }
                    ) {
                        for (r in 0 until size) {
                            val isRowHighlighted = highlightedCoord?.first == r
                            val burstProgress = completionProgress.value
                            val rowHeaderPulse = if (
                                burstProgress > 0f &&
                                completionBurst != null &&
                                r in completionBurst.completedRows
                            ) {
                                kotlin.math.sin(burstProgress * kotlin.math.PI).toFloat().coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            val bg = when {
                                isRowHighlighted -> clueHighlightBg
                                r % 2 == 1 -> clueAltBg
                                else -> clueHeaderBg
                            }
                            val tokens = rowClueTokens.getOrElse(r) { emptyList() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(zoomedCellSide)
                                    .background(bg)
                                    .drawWithContent {
                                        drawContent()
                                        if (rowHeaderPulse > 0f) {
                                            val maxAlpha = if (isDark || effectiveOled) 0.34f else 0.26f
                                            drawRect(completionGlowColor.copy(alpha = maxAlpha * rowHeaderPulse))
                                        }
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
                                    .padding(horizontal = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(
                                    space = rowTokenGapDp,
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
                }

                // Interactive N×N Grid Viewport (supports 1-finger stroke & 2-finger pan when zoomed)
                val gridCd = stringResource(R.string.nonogram_cd_grid, size, size)
                Box(
                    modifier = Modifier
                        .size(width = viewportGridWidth, height = viewportGridHeight)
                        .background(cellBaseBg)
                        .clipToBounds()
                        .border(1.dp, minorLineColor, RectangleShape)
                        .semantics {
                            contentDescription = gridCd
                        }
                        .testTag("nonogram_grid")
                        .pointerInput(puzzle.id, size, isWon, baseCellSide, viewportGridWidth, viewportGridHeight) {
                            val touchSlop = viewConfiguration.touchSlop
                            val baseCellPx = with(density) { baseCellSide.toPx() }
                            val vpW = this.size.width.toFloat()
                            val vpH = this.size.height.toFloat()
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downPos = down.position
                                var strokeStarted = false
                                var cancelledTapByDrag = false
                                var isSingleFingerPanning = false
                                var prevPanPos = downPos
                                var hadMultiTouch = false
                                val visited = mutableSetOf<Pair<Int, Int>>()
                                var prevRow = -1
                                var prevCol = -1

                                fun coordForViewportPosition(pos: Offset): Pair<Int, Int> {
                                    val cellPx = baseCellPx * latestZoomScale.coerceIn(1f, 2.5f)
                                    val col = ((pos.x + scrollX) / cellPx).toInt().coerceIn(0, size - 1)
                                    val row = ((pos.y + scrollY) / cellPx).toInt().coerceIn(0, size - 1)
                                    return row to col
                                }

                                fun startStrokeIfNeeded() {
                                    if (isWon || strokeStarted || hadMultiTouch) return
                                    val (startRow, startCol) = coordForViewportPosition(downPos)
                                    strokeStarted = true
                                    visited.add(startRow to startCol)
                                    prevRow = startRow
                                    prevCol = startCol
                                    latestBeginStroke(startRow, startCol)
                                }

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressedChanges = event.changes.filter { it.pressed }

                                    if (pressedChanges.size >= 2 && !strokeStarted) {
                                        hadMultiTouch = true
                                        val zoomChange = event.calculateZoom()
                                        val panDelta = event.calculatePan()
                                        val centroid = event.calculateCentroid(useCurrent = false)

                                        val oldZoom = latestZoomScale.coerceIn(1f, 2.5f)
                                        val newZoom = (oldZoom * zoomChange).coerceIn(1f, 2.5f)
                                        val scaleRatio = if (oldZoom > 0f) newZoom / oldZoom else 1f
                                        val newGridPx = baseCellPx * newZoom * size
                                        val maxSX = (newGridPx - vpW).coerceAtLeast(0f)
                                        val maxSY = (newGridPx - vpH).coerceAtLeast(0f)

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

                                    val primary = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                        ?: break

                                    if (!primary.pressed) {
                                        primary.consume()
                                        if (!isWon && !hadMultiTouch && !cancelledTapByDrag && !isSingleFingerPanning) {
                                            if (!strokeStarted) {
                                                startStrokeIfNeeded()
                                            }
                                            latestEndStroke()
                                        }
                                        break
                                    }

                                    if (!isWon && !hadMultiTouch) {
                                        val movedDist = hypot(
                                            (primary.position.x - downPos.x).toDouble(),
                                            (primary.position.y - downPos.y).toDouble()
                                        ).toFloat()

                                        if (latestDragToFillEnabled) {
                                            if (!strokeStarted && movedDist > touchSlop * 0.6f) {
                                                startStrokeIfNeeded()
                                            }

                                            if (strokeStarted) {
                                                val x = primary.position.x
                                                val y = primary.position.y
                                                if (x in 0f..vpW && y in 0f..vpH) {
                                                    val (curRow, curCol) = coordForViewportPosition(primary.position)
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
                                            }
                                        } else if (movedDist > touchSlop) {
                                            cancelledTapByDrag = true
                                            if (latestMaxScrollX > 0f || latestMaxScrollY > 0f) {
                                                if (!isSingleFingerPanning) {
                                                    isSingleFingerPanning = true
                                                    prevPanPos = primary.position
                                                } else {
                                                    val deltaX = primary.position.x - prevPanPos.x
                                                    val deltaY = primary.position.y - prevPanPos.y
                                                    prevPanPos = primary.position
                                                    scrollX = (scrollX - deltaX).coerceIn(0f, latestMaxScrollX)
                                                    scrollY = (scrollY - deltaY).coerceIn(0f, latestMaxScrollY)
                                                }
                                            }
                                        }
                                        primary.consume()
                                    } else if (hadMultiTouch) {
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        clipRect {
                            translate(left = -scrollX, top = -scrollY) {
                                val cellPx = with(density) { zoomedCellSide.toPx() }
                                val fullGridPx = cellPx * size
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

                                        val burstProgress = completionProgress.value
                                        if (burstProgress > 0f && completionBurst?.containsCell(r, c) == true) {
                                            val maxDist = (size - 1).coerceAtLeast(1).toFloat()
                                            val dr = (r - completionBurst.originRow).toFloat()
                                            val dc = (c - completionBurst.originCol).toFloat()
                                            val normalizedDist = (hypot(dr, dc) / maxDist).coerceIn(0f, 1f)
                                            val start = normalizedDist * 0.38f
                                            val localT = ((burstProgress - start) / 0.62f).coerceIn(0f, 1f)
                                            val wavePulse = kotlin.math.sin(localT * kotlin.math.PI).toFloat().coerceIn(0f, 1f)
                                            if (wavePulse > 0f) {
                                                val maxAlpha = if (isDark || effectiveOled) 0.42f else 0.34f
                                                drawRect(
                                                    color = completionGlowColor.copy(alpha = maxAlpha * wavePulse),
                                                    topLeft = Offset(left, top),
                                                    size = Size(cellPx, cellPx)
                                                )
                                            }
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
                                        end = Offset(pos, fullGridPx),
                                        strokeWidth = minorStroke
                                    )
                                    drawLine(
                                        color = minorLineColor,
                                        start = Offset(0f, pos),
                                        end = Offset(fullGridPx, pos),
                                        strokeWidth = minorStroke
                                    )
                                }
                                if (size >= 10) {
                                    for (i in 5 until size step 5) {
                                        val pos = i * cellPx
                                        drawLine(
                                            color = majorLineColor,
                                            start = Offset(pos, 0f),
                                            end = Offset(pos, fullGridPx),
                                            strokeWidth = majorStroke
                                        )
                                        drawLine(
                                            color = majorLineColor,
                                            start = Offset(0f, pos),
                                            end = Offset(fullGridPx, pos),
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
