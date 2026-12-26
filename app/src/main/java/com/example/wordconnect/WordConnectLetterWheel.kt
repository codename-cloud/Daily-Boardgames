package com.example.wordconnect

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.ResolvedBoardThemeColors
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun CircularLetterWheel(
    orderedLetters: List<Pair<Int, Char>>,
    isWon: Boolean,
    wheelDiameter: Dp,
    isDark: Boolean,
    isOledMode: Boolean,
    accentColor: Color = WordConnectAccent,
    boardThemeColors: ResolvedBoardThemeColors? = null,
    onDragWordChanged: (String) -> Unit,
    onWheelNodeStepped: () -> Unit,
    onSubmitWord: (String) -> Unit
) {
    val effectiveOled = isDark && isOledMode
    val density = LocalDensity.current
    val letterCount = orderedLetters.size.coerceAtLeast(1)

    val nodeDiameter = when {
        letterCount <= 5 -> 50.dp
        letterCount == 6 -> 45.dp
        letterCount == 7 -> 41.dp
        else -> 37.dp
    }
    val letterFontSize = when {
        letterCount <= 5 -> 24.sp
        letterCount == 6 -> 21.sp
        letterCount == 7 -> 19.sp
        else -> 17.sp
    }

    val wheelSizePx = with(density) { wheelDiameter.toPx() }
    val nodeDiameterPx = with(density) { nodeDiameter.toPx() }
    val nodeRadiusPx = nodeDiameterPx / 2f
    val ringRadiusPx = (wheelSizePx / 2f) - nodeRadiusPx - with(density) { 10.dp.toPx() }
    val center = Offset(wheelSizePx / 2f, wheelSizePx / 2f)

    val nodeCenters = remember(orderedLetters, wheelSizePx, ringRadiusPx) {
        orderedLetters.indices.map { index ->
            val angle = (-PI / 2.0) + (2.0 * PI * index.toDouble() / letterCount.toDouble())
            Offset(
                x = center.x + (ringRadiusPx * cos(angle)).toFloat(),
                y = center.y + (ringRadiusPx * sin(angle)).toFloat()
            )
        }
    }

    var tappedPositions by remember(orderedLetters) { mutableStateOf<List<Int>>(emptyList()) }
    var swipePositions by remember(orderedLetters) { mutableStateOf<List<Int>>(emptyList()) }
    var pressedPosition by remember(orderedLetters) { mutableStateOf<Int?>(null) }
    var dragPointer by remember(orderedLetters) { mutableStateOf<Offset?>(null) }

    val latestOrderedLetters by rememberUpdatedState(orderedLetters)
    val latestNodeCenters by rememberUpdatedState(nodeCenters)
    val latestOnDragWordChanged by rememberUpdatedState(onDragWordChanged)
    val latestOnStepped by rememberUpdatedState(onWheelNodeStepped)
    val latestOnSubmit by rememberUpdatedState(onSubmitWord)
    val latestIsWon by rememberUpdatedState(isWon)

    LaunchedEffect(orderedLetters, isWon) {
        tappedPositions = emptyList()
        swipePositions = emptyList()
        pressedPosition = null
        dragPointer = null
        latestOnDragWordChanged("")
    }

    val activePositions = if (swipePositions.isNotEmpty()) swipePositions else tappedPositions
    val canSubmitTapped = tappedPositions.size >= 3 && swipePositions.isEmpty() && !isWon

    val wheelBg = when {
        boardThemeColors != null -> boardThemeColors.surfaceBackground.copy(
            alpha = if (effectiveOled) 1f else 0.94f
        )
        effectiveOled -> Color(0xFF0E131D)
        isDark -> Color(0xFF1E293B).copy(alpha = 0.92f)
        else -> Color.White.copy(alpha = 0.94f)
    }
    val wheelBorder = boardThemeColors?.borderColor ?: when {
        effectiveOled -> Color(0xFF283548)
        isDark -> Color(0xFF334155)
        else -> Color(0xFFCBD5E1)
    }

    Box(
        modifier = Modifier
            .size(wheelDiameter)
            .clip(CircleShape)
            .background(wheelBg)
            .border(2.dp, wheelBorder, CircleShape)
            .pointerInput(orderedLetters) {
                val hitRadius = nodeRadiusPx * 1.18f
                val touchSlopPx = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    if (latestIsWon) return@awaitEachGesture
                    val initialHit = latestNodeCenters.indexOfFirst { c ->
                        hypot(down.position.x - c.x, down.position.y - c.y) <= hitRadius
                    }
                    if (initialHit < 0) return@awaitEachGesture

                    down.consume()
                    val downPos = down.position
                    var didEnterSwipe = false
                    var currentSwipe = emptyList<Int>()
                    pressedPosition = initialHit

                    fun wordFor(positions: List<Int>): String =
                        positions.joinToString("") { pos ->
                            latestOrderedLetters[pos].second.toString()
                        }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()

                        val hitPos = latestNodeCenters.indexOfFirst { c ->
                            hypot(change.position.x - c.x, change.position.y - c.y) <= hitRadius
                        }

                        if (!didEnterSwipe) {
                            val movedDistance = hypot(
                                change.position.x - downPos.x,
                                change.position.y - downPos.y
                            )
                            val draggedToOtherNode = hitPos >= 0 && hitPos != initialHit
                            if (draggedToOtherNode || movedDistance > touchSlopPx) {
                                didEnterSwipe = true
                                pressedPosition = null
                                tappedPositions = emptyList()
                                currentSwipe = listOf(initialHit)
                                if (draggedToOtherNode) {
                                    currentSwipe = currentSwipe + hitPos
                                }
                                swipePositions = currentSwipe
                                dragPointer = change.position
                                latestOnStepped()
                                latestOnDragWordChanged(wordFor(currentSwipe))
                            }
                        } else {
                            dragPointer = change.position
                            if (hitPos >= 0) {
                                val previousPos = currentSwipe.dropLast(1).lastOrNull()
                                if (previousPos != null && hitPos == previousPos) {
                                    currentSwipe = currentSwipe.dropLast(1)
                                    swipePositions = currentSwipe
                                    latestOnStepped()
                                    latestOnDragWordChanged(wordFor(currentSwipe))
                                } else if (hitPos !in currentSwipe) {
                                    currentSwipe = currentSwipe + hitPos
                                    swipePositions = currentSwipe
                                    latestOnStepped()
                                    latestOnDragWordChanged(wordFor(currentSwipe))
                                }
                            }
                        }
                    }

                    pressedPosition = null
                    if (didEnterSwipe) {
                        val submitted = wordFor(currentSwipe)
                        swipePositions = emptyList()
                        dragPointer = null
                        latestOnDragWordChanged("")
                        if (submitted.length >= 2) {
                            latestOnSubmit(submitted)
                        }
                    } else {
                        val nextTapped = when {
                            initialHit == tappedPositions.lastOrNull() -> tappedPositions.dropLast(1)
                            initialHit !in tappedPositions -> tappedPositions + initialHit
                            else -> tappedPositions
                        }
                        if (nextTapped != tappedPositions) {
                            tappedPositions = nextTapped
                            latestOnStepped()
                            latestOnDragWordChanged(wordFor(nextTapped))
                        }
                    }
                }
            }
            .testTag("wordconnect_wheel")
    ) {
        // Connector path behind nodes
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (activePositions.isNotEmpty()) {
                val points = activePositions.map { pos -> nodeCenters[pos] }.toMutableList()
                dragPointer?.let { pointer ->
                    points.add(pointer)
                }
                if (points.size >= 2) {
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = accentColor.copy(alpha = 0.72f),
                        style = Stroke(
                            width = 9.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }

        // Letter nodes positioned around the circle
        orderedLetters.forEachIndexed { pos, (letterIdx, ch) ->
            val nodeCenter = nodeCenters[pos]
            val isSelected = pos in activePositions
            val isPressed = pos == pressedPosition && !isSelected
            val nodeBg = when {
                isSelected -> accentColor
                isPressed -> accentColor.copy(alpha = 0.25f)
                else -> Color.Transparent
            }
            val letterColor = when {
                isSelected -> Color.White
                isDark -> Color.White
                else -> Color(0xFF0F172A)
            }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (nodeCenter.x - nodeRadiusPx).roundToInt(),
                            y = (nodeCenter.y - nodeRadiusPx).roundToInt()
                        )
                    }
                    .size(nodeDiameter)
                    .clip(CircleShape)
                    .background(nodeBg)
                    .testTag("wordconnect_wheel_letter_$letterIdx"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ch.toString(),
                    color = letterColor,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = letterFontSize,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Center checkmark submit button shown after 3+ tapped letters
        AnimatedVisibility(
            visible = canSubmitTapped,
            enter = fadeIn(tween(150)) + scaleIn(
                initialScale = 0.72f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f)
            ),
            exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.75f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (com.example.ui.theme.LocalColorblindMode.current) {
                            com.example.ui.theme.ColorblindSuccessLight
                        } else {
                            Color(0xFF16A34A)
                        }
                    )
                    .border(2.dp, Color.White.copy(alpha = 0.92f), CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.wc_cd_submit_word)
                    ) {
                        val wordToSubmit = tappedPositions.joinToString("") { pos ->
                            orderedLetters[pos].second.toString()
                        }
                        tappedPositions = emptyList()
                        dragPointer = null
                        onDragWordChanged("")
                        if (wordToSubmit.length >= 3) {
                            onSubmitWord(wordToSubmit)
                        }
                    }
                    .testTag("wordconnect_submit_check_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.wc_cd_submit_word),
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
