package com.example.wordguess

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.Handedness
import com.example.common.ResolvedBoardThemeColors
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay

@Composable
internal fun WordGuessBoard(
    rows: List<WordGuessRow>,
    currentRowIndex: Int,
    shakeRowIndex: Int,
    shakeTrigger: Int,
    revealRowIndex: Int,
    revealMaxRowIndex: Int,
    revealTrigger: Int,
    isDark: Boolean,
    isOledMode: Boolean,
    boardThemeColors: ResolvedBoardThemeColors? = null
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val gap = 6.dp
        val maxTileW = (maxWidth - gap * 4) / WordGuessEngine.WORD_LENGTH
        val maxTileH = (maxHeight - gap * 5) / WordGuessEngine.MAX_GUESSES
        val tileSize = minOf(maxTileW, maxTileH).coerceIn(32.dp, 64.dp)

        Column(
            verticalArrangement = Arrangement.spacedBy(gap),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.testTag("wordguess_board")
        ) {
            rows.forEachIndexed { r, row ->
                WordGuessRowView(
                    rowIndex = r,
                    row = row,
                    isActiveRow = r == currentRowIndex,
                    tileSize = tileSize,
                    gap = gap,
                    isShaking = r == shakeRowIndex && shakeTrigger > 0,
                    shakeTrigger = shakeTrigger,
                    isRevealing = (r == revealRowIndex || r <= revealMaxRowIndex) && revealTrigger > 0,
                    revealTrigger = revealTrigger,
                    isDark = isDark,
                    isOledMode = isOledMode,
                    boardThemeColors = boardThemeColors
                )
            }
        }
    }
}

@Composable
private fun WordGuessRowView(
    rowIndex: Int,
    row: WordGuessRow,
    isActiveRow: Boolean,
    tileSize: Dp,
    gap: Dp,
    isShaking: Boolean,
    shakeTrigger: Int,
    isRevealing: Boolean,
    revealTrigger: Int,
    isDark: Boolean,
    isOledMode: Boolean,
    boardThemeColors: ResolvedBoardThemeColors? = null
) {
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeTrigger, isShaking) {
        if (isShaking) {
            val offsets = listOf(-12f, 12f, -10f, 10f, -6f, 6f, 0f)
            for (target in offsets) {
                shakeOffset.animateTo(target, tween(durationMillis = 38))
            }
        } else {
            shakeOffset.snapTo(0f)
        }
    }

    Row(
        modifier = Modifier
            .graphicsLayer { translationX = shakeOffset.value }
            .testTag("wordguess_row_$rowIndex"),
        horizontalArrangement = Arrangement.spacedBy(gap)
    ) {
        row.tiles.forEachIndexed { c, tile ->
            WordGuessTileView(
                rowIndex = rowIndex,
                colIndex = c,
                tile = tile,
                isActiveRow = isActiveRow,
                tileSize = tileSize,
                isRevealing = isRevealing,
                revealTrigger = revealTrigger,
                isDark = isDark,
                isOledMode = isOledMode,
                boardThemeColors = boardThemeColors
            )
        }
    }
}

@Composable
private fun WordGuessTileView(
    rowIndex: Int,
    colIndex: Int,
    tile: WordGuessTile,
    isActiveRow: Boolean,
    tileSize: Dp,
    isRevealing: Boolean,
    revealTrigger: Int,
    isDark: Boolean,
    isOledMode: Boolean,
    boardThemeColors: ResolvedBoardThemeColors? = null
) {
    val density = LocalDensity.current.density
    val flipRotation = remember { Animatable(0f) }
    var flippedToBack by remember(rowIndex, colIndex) { mutableStateOf(true) }

    LaunchedEffect(revealTrigger, isRevealing) {
        if (isRevealing) {
            flippedToBack = false
            flipRotation.snapTo(0f)
            delay(colIndex * 90L)
            flipRotation.animateTo(
                targetValue = 90f,
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
            )
            flippedToBack = true
            flipRotation.snapTo(-90f)
            flipRotation.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
            )
        } else {
            flippedToBack = true
            flipRotation.snapTo(0f)
        }
    }

    val popScale by animateFloatAsState(
        targetValue = if (isActiveRow && tile.letter != null) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "tile_pop_${rowIndex}_$colIndex"
    )

    val effectiveEval = if (flippedToBack) tile.evaluation else LetterEvaluation.TYPED
    val effectiveOled = isDark && isOledMode

    val absentBg = when {
        boardThemeColors != null && effectiveOled -> boardThemeColors.surfaceAltBackground
        boardThemeColors != null && isDark -> boardThemeColors.coveredCellBackground
        boardThemeColors != null -> boardThemeColors.majorBorderColor
        effectiveOled -> Color(0xFF1F242D)
        isDark -> Color(0xFF334155)
        else -> Color(0xFF64748B)
    }

    val emptyBg = when {
        boardThemeColors != null -> boardThemeColors.surfaceBackground
        effectiveOled -> Color(0xFF0A0A0A)
        isDark -> Color(0xFF0F172A)
        else -> Color(0xFFF8FAFC)
    }

    val colorblindMode = LocalColorblindMode.current
    val correctColor = resolveCorrectTileColor(colorblindMode)
    val presentColor = resolvePresentTileColor(colorblindMode)

    val bg = when (effectiveEval) {
        LetterEvaluation.CORRECT -> correctColor
        LetterEvaluation.PRESENT -> presentColor
        LetterEvaluation.ABSENT -> absentBg
        LetterEvaluation.TYPED, LetterEvaluation.EMPTY -> emptyBg
    }

    val borderColor = when (effectiveEval) {
        LetterEvaluation.CORRECT -> correctColor
        LetterEvaluation.PRESENT -> presentColor
        LetterEvaluation.ABSENT -> when {
            boardThemeColors != null && effectiveOled -> boardThemeColors.borderColor
            effectiveOled -> Color(0xFF334155)
            else -> absentBg
        }
        LetterEvaluation.TYPED -> boardThemeColors?.majorBorderColor
            ?: if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
        LetterEvaluation.EMPTY -> boardThemeColors?.borderColor ?: when {
            isDark -> Color(0xFF334155)
            else -> Color(0xFFCBD5E1)
        }
    }

    val textColor = when (effectiveEval) {
        LetterEvaluation.CORRECT,
        LetterEvaluation.PRESENT,
        LetterEvaluation.ABSENT -> Color.White
        LetterEvaluation.TYPED, LetterEvaluation.EMPTY ->
            if (isDark) Color.White else Color(0xFF0F172A)
    }

    val fontSize = (tileSize.value * 0.52f).coerceIn(16f, 30f).sp

    Box(
        modifier = Modifier
            .size(tileSize)
            .graphicsLayer {
                scaleX = popScale
                scaleY = popScale
                rotationX = flipRotation.value
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(
                width = if (effectiveEval == LetterEvaluation.TYPED) 2.dp else 1.5.dp,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .testTag("wordguess_tile_${rowIndex}_${colIndex}"),
        contentAlignment = Alignment.Center
    ) {
        if (tile.letter != null) {
            Text(
                text = tile.letter.toString(),
                color = textColor,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize,
                textAlign = TextAlign.Center
            )
        }
        if (colorblindMode && effectiveEval == LetterEvaluation.CORRECT) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = stringResource(R.string.wg_cd_correct_position),
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size((tileSize * 0.22f).coerceIn(8.dp, 13.dp))
            )
        } else if (colorblindMode && effectiveEval == LetterEvaluation.PRESENT) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.5.dp)
                    .size((tileSize * 0.17f).coerceIn(6.dp, 10.dp))
                    .border(
                        width = 1.6.dp,
                        color = Color.White.copy(alpha = 0.92f),
                        shape = CircleShape
                    )
            )
        }
    }
}

@Composable
internal fun WordGuessKeyboard(
    keyboardStates: Map<Char, LetterEvaluation>,
    handedness: Handedness,
    isDark: Boolean,
    isOledMode: Boolean,
    compactHeight: Boolean,
    boardThemeColors: ResolvedBoardThemeColors? = null,
    canSubmit: Boolean = true,
    onLetterClick: (Char) -> Unit,
    onEnterClick: () -> Unit,
    onBackspaceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyHeight = if (compactHeight) 44.dp else 60.dp
    val rowGap = if (compactHeight) 6.dp else 8.dp
    val keyGap = if (compactHeight) 4.dp else 5.dp

    val row1 = "QWERTYUIOP"
    val row2 = "ASDFGHJKL"
    val row3 = "ZXCVBNM"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .testTag("wordguess_keyboard"),
        verticalArrangement = Arrangement.spacedBy(rowGap),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            row1.forEach { ch ->
                LetterKey(
                    letter = ch,
                    evaluation = keyboardStates[ch],
                    height = keyHeight,
                    isDark = isDark,
                    isOledMode = isOledMode,
                    boardThemeColors = boardThemeColors,
                    onClick = { onLetterClick(ch) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            row2.forEach { ch ->
                LetterKey(
                    letter = ch,
                    evaluation = keyboardStates[ch],
                    height = keyHeight,
                    isDark = isDark,
                    isOledMode = isOledMode,
                    boardThemeColors = boardThemeColors,
                    onClick = { onLetterClick(ch) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            val enterKey: @Composable () -> Unit = {
                val enterTextColor = when {
                    canSubmit -> Color.White
                    isDark -> Color.White.copy(alpha = 0.55f)
                    else -> Color(0xFF0F172A).copy(alpha = 0.55f)
                }
                val enterLabel = stringResource(R.string.wg_key_enter)
                ActionKey(
                    label = enterLabel,
                    height = keyHeight,
                    isDark = isDark,
                    isOledMode = isOledMode,
                    isAccent = canSubmit,
                    boardThemeColors = boardThemeColors,
                    onClick = onEnterClick,
                    testTag = "wordguess_key_enter",
                    modifier = Modifier.weight(1.55f)
                ) {
                    Text(
                        text = enterLabel,
                        color = enterTextColor,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compactHeight) 11.sp else 12.5.sp,
                        maxLines = 1
                    )
                }
            }

            val backspaceKey: @Composable () -> Unit = {
                val backspaceLabel = stringResource(R.string.wg_key_backspace)
                ActionKey(
                    label = backspaceLabel,
                    height = keyHeight,
                    isDark = isDark,
                    isOledMode = isOledMode,
                    isAccent = false,
                    boardThemeColors = boardThemeColors,
                    onClick = onBackspaceClick,
                    testTag = "wordguess_key_backspace",
                    modifier = Modifier.weight(1.55f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = backspaceLabel,
                        tint = if (isDark) Color.White else Color(0xFF0F172A),
                        modifier = Modifier.size(if (compactHeight) 19.dp else 22.dp)
                    )
                }
            }

            if (handedness == Handedness.LEFT_HANDED) {
                enterKey()
            } else {
                backspaceKey()
            }

            row3.forEach { ch ->
                LetterKey(
                    letter = ch,
                    evaluation = keyboardStates[ch],
                    height = keyHeight,
                    isDark = isDark,
                    isOledMode = isOledMode,
                    boardThemeColors = boardThemeColors,
                    onClick = { onLetterClick(ch) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (handedness == Handedness.LEFT_HANDED) {
                backspaceKey()
            } else {
                enterKey()
            }
        }
    }
}

@Composable
private fun LetterKey(
    letter: Char,
    evaluation: LetterEvaluation?,
    height: Dp,
    isDark: Boolean,
    isOledMode: Boolean,
    boardThemeColors: ResolvedBoardThemeColors? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveOled = isDark && isOledMode
    val defaultBg = when {
        boardThemeColors != null -> boardThemeColors.coveredCellBackground
        effectiveOled -> Color(0xFF3A4252)
        isDark -> Color(0xFF4F5E73)
        else -> Color(0xFFCBD5E1)
    }
    val absentBg = when {
        boardThemeColors != null && (isDark || effectiveOled) -> boardThemeColors.surfaceBackground
        boardThemeColors != null -> boardThemeColors.majorBorderColor
        effectiveOled -> Color(0xFF141820)
        isDark -> Color(0xFF1E293B)
        else -> Color(0xFF64748B)
    }

    val colorblindMode = LocalColorblindMode.current
    val bg = when (evaluation) {
        LetterEvaluation.CORRECT -> resolveCorrectTileColor(colorblindMode)
        LetterEvaluation.PRESENT -> resolvePresentTileColor(colorblindMode)
        LetterEvaluation.ABSENT -> absentBg
        else -> defaultBg
    }

    val textColor = when (evaluation) {
        LetterEvaluation.CORRECT,
        LetterEvaluation.PRESENT -> Color.White
        LetterEvaluation.ABSENT -> if (isDark) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.85f)
        else -> if (isDark) Color.White else Color(0xFF0F172A)
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.wg_cd_letter, letter.toString()),
                onClick = onClick
            )
            .testTag("wordguess_key_${letter.lowercaseChar()}"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter.toString(),
            color = textColor,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (height < 48.dp) 15.sp else 18.sp
        )
        if (colorblindMode && evaluation == LetterEvaluation.CORRECT) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(9.dp)
            )
        } else if (colorblindMode && evaluation == LetterEvaluation.PRESENT) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(6.5.dp)
                    .border(
                        width = 1.4.dp,
                        color = Color.White.copy(alpha = 0.92f),
                        shape = CircleShape
                    )
            )
        }
    }
}

@Composable
private fun ActionKey(
    label: String,
    height: Dp,
    isDark: Boolean,
    isOledMode: Boolean,
    isAccent: Boolean,
    boardThemeColors: ResolvedBoardThemeColors? = null,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val effectiveOled = isDark && isOledMode
    val colorblindMode = LocalColorblindMode.current
    val bg = when {
        isAccent -> boardThemeColors?.solidAccent ?: resolveCorrectTileColor(colorblindMode)
        boardThemeColors != null -> boardThemeColors.coveredCellBackground
        effectiveOled -> Color(0xFF3A4252)
        isDark -> Color(0xFF4F5E73)
        else -> Color(0xFFCBD5E1)
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable(
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

