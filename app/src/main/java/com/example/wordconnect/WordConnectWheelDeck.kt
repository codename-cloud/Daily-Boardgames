package com.example.wordconnect

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.ResolvedBoardThemeColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

@Composable
internal fun WordWheelDeck(
    game: WordConnectGameState,
    isDark: Boolean,
    isOledMode: Boolean,
    maxWheelDiameter: Dp,
    accentColor: Color = WordConnectAccent,
    boardThemeColors: ResolvedBoardThemeColors? = null,
    onDragWordChanged: (String) -> Unit,
    onWheelNodeStepped: () -> Unit,
    onSubmitWord: (String) -> Unit,
    onShuffle: () -> Unit,
    onRandomHint: () -> Unit,
    onOpenBonusWords: () -> Unit,
    onSkipPuzzle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wheelSize = maxWheelDiameter
    val hintBadgeText = when {
        game.unlimitedHints -> "∞"
        game.hintsRemaining > 0 -> game.hintsRemaining.toString()
        else -> null
    }

    val circleSize = 54.dp
    val sidePad = 6.dp
    val topPad = 2.dp
    val wheelAreaHeight = wheelSize + 16.dp

    val hintBonusFraction = if (game.unlimitedHints) {
        null
    } else {
        (game.bonusProgressTowardHint.toFloat() / WordConnectEngine.BONUS_WORDS_PER_HINT.toFloat())
            .coerceIn(0f, 1f)
    }
    val outOfHints = !game.unlimitedHints && game.hintsRemaining == 0

    Layout(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 368.dp),
        content = {
            // 0: Top-Left Shuffle
            WheelSideButton(
                icon = Icons.Default.Shuffle,
                label = stringResource(R.string.action_shuffle),
                contentDescription = stringResource(R.string.wc_cd_shuffle),
                badgeText = null,
                isDark = isDark,
                isOledMode = isOledMode,
                accentColor = accentColor,
                boardThemeColors = boardThemeColors,
                onClick = onShuffle,
                testTag = "wordconnect_shuffle_button"
            )
            // 1: Top-Right Hint
            WheelSideButton(
                icon = Icons.Default.Lightbulb,
                label = stringResource(R.string.action_hint),
                contentDescription = if (game.unlimitedHints) {
                    stringResource(R.string.wc_cd_hint_unlimited)
                } else {
                    stringResource(
                        R.string.wc_cd_hint_limited,
                        game.hintsRemaining,
                        game.bonusProgressTowardHint,
                        WordConnectEngine.BONUS_WORDS_PER_HINT
                    )
                },
                badgeText = hintBadgeText,
                progressFraction = hintBonusFraction,
                progressStepCount = game.bonusWordsFound.size,
                isDimmed = outOfHints,
                isDark = isDark,
                isOledMode = isOledMode,
                accentColor = accentColor,
                boardThemeColors = boardThemeColors,
                onClick = onRandomHint,
                testTag = "wordconnect_hint_button"
            )
            // 2: Bottom-Left Bonus
            WheelSideButton(
                icon = Icons.Default.MenuBook,
                label = stringResource(R.string.wc_wheel_bonus_label),
                contentDescription = stringResource(R.string.wc_cd_bonus_words, game.bonusWordsFound.size),
                badgeText = game.bonusWordsFound.size.takeIf { it > 0 }?.toString(),
                isDark = isDark,
                isOledMode = isOledMode,
                accentColor = accentColor,
                boardThemeColors = boardThemeColors,
                onClick = onOpenBonusWords,
                testTag = "wordconnect_bonus_button"
            )
            // 3: Bottom-Right Skip
            WheelSideButton(
                icon = Icons.Default.SkipNext,
                label = stringResource(R.string.action_skip),
                contentDescription = stringResource(R.string.wc_cd_skip_puzzle),
                badgeText = null,
                isDark = isDark,
                isOledMode = isOledMode,
                accentColor = accentColor,
                boardThemeColors = boardThemeColors,
                onClick = onSkipPuzzle,
                testTag = "wordconnect_skip_button"
            )
            // 4: Center Circular Wheel
            CircularLetterWheel(
                orderedLetters = game.orderedWheelLetters,
                isWon = game.isWon,
                wheelDiameter = wheelSize,
                isDark = isDark,
                isOledMode = isOledMode,
                accentColor = accentColor,
                boardThemeColors = boardThemeColors,
                onDragWordChanged = onDragWordChanged,
                onWheelNodeStepped = onWheelNodeStepped,
                onSubmitWord = onSubmitWord
            )
        }
    ) { measurables, constraints ->
        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val shuffleP = measurables[0].measure(looseConstraints)
        val hintP = measurables[1].measure(looseConstraints)
        val bonusP = measurables[2].measure(looseConstraints)
        val skipP = measurables[3].measure(looseConstraints)
        val wheelP = measurables[4].measure(looseConstraints)

        val sidePadPx = sidePad.roundToPx()
        val topPadPx = topPad.roundToPx()
        val circleSizePx = circleSize.roundToPx()
        val wheelAreaHeightPx = wheelAreaHeight.roundToPx()

        // Align the 4 circular button centers symmetrically around the wheel center,
        // reserving extra bottom height for the lower row's text labels so nothing clips.
        val bottomRowTopY = wheelAreaHeightPx - topPadPx - circleSizePx
        val bottomLabelOverhangPx = maxOf(bonusP.height, skipP.height) - circleSizePx
        val layoutWidth = if (constraints.hasBoundedWidth) {
            constraints.maxWidth
        } else {
            maxOf(wheelP.width, shuffleP.width + hintP.width) + sidePadPx * 2
        }
        val layoutHeight = maxOf(
            wheelAreaHeightPx,
            bottomRowTopY + maxOf(bonusP.height, skipP.height),
            wheelP.height + bottomLabelOverhangPx.coerceAtLeast(0)
        )

        layout(layoutWidth, layoutHeight) {
            // Place wheel centered within wheelAreaHeight so all 4 circle centers are equidistant
            val wheelX = (layoutWidth - wheelP.width) / 2
            val wheelY = (wheelAreaHeightPx - wheelP.height) / 2
            wheelP.placeRelative(wheelX, wheelY)

            // Left column center X = sidePad + circleRadius; Right column mirrors it
            val leftCenterX = sidePadPx + circleSizePx / 2
            val rightCenterX = layoutWidth - sidePadPx - circleSizePx / 2

            shuffleP.placeRelative(leftCenterX - shuffleP.width / 2, topPadPx)
            hintP.placeRelative(rightCenterX - hintP.width / 2, topPadPx)
            bonusP.placeRelative(leftCenterX - bonusP.width / 2, bottomRowTopY)
            skipP.placeRelative(rightCenterX - skipP.width / 2, bottomRowTopY)
        }
    }
}

@Composable
internal fun WheelSideButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    badgeText: String?,
    isDark: Boolean,
    isOledMode: Boolean,
    accentColor: Color = WordConnectAccent,
    boardThemeColors: ResolvedBoardThemeColors? = null,
    progressFraction: Float? = null,
    progressStepCount: Int = 0,
    isDimmed: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val effectiveOled = isDark && isOledMode
    val bg = boardThemeColors?.surfaceBackground ?: when {
        effectiveOled -> Color(0xFF141821)
        isDark -> Color(0xFF1E293B)
        else -> Color.White
    }
    val borderColor = boardThemeColors?.borderColor ?: when {
        effectiveOled -> Color(0xFF2D3748)
        isDark -> Color(0xFF334155)
        else -> Color(0xFFCBD5E1)
    }
    val iconTint = if (isDark) Color.White else Color(0xFF1E293B)
    val labelColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)

    val progressAnimatable = remember { Animatable(progressFraction ?: 0f) }
    var lastProgressTarget by remember { mutableFloatStateOf(progressFraction ?: 0f) }
    var lastStepCount by remember { mutableIntStateOf(progressStepCount) }

    LaunchedEffect(progressFraction, progressStepCount) {
        val target = progressFraction ?: 0f
        val prevTarget = lastProgressTarget
        val prevStep = lastStepCount
        lastProgressTarget = target
        lastStepCount = progressStepCount

        if (progressFraction == null) {
            progressAnimatable.snapTo(0f)
        } else if (progressStepCount < prevStep) {
            // New or skipped puzzle: reset immediately without animating backward
            progressAnimatable.snapTo(target)
        } else if (target == 0f && prevTarget > 0f && progressStepCount > prevStep) {
            // Completed the 3rd bonus word: finish the circle counterclockwise, then snap to 0
            progressAnimatable.animateTo(1f, tween(durationMillis = 280))
            delay(180L)
            progressAnimatable.snapTo(0f)
        } else if (target > prevTarget) {
            // If a rapid bonus word interrupted the completed-ring hold, restart from 0
            if (progressAnimatable.value > target) {
                progressAnimatable.snapTo(0f)
            }
            progressAnimatable.animateTo(target, tween(durationMillis = 280))
        } else {
            progressAnimatable.snapTo(target)
        }
    }

    val animatedProgress = progressAnimatable.value

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier.size(54.dp),
            contentAlignment = Alignment.Center
        ) {
            if (progressFraction != null) {
                Canvas(modifier = Modifier.size(52.dp)) {
                    val strokePx = 2.5.dp.toPx()
                    drawCircle(
                        color = borderColor.copy(alpha = 0.55f),
                        style = Stroke(width = strokePx)
                    )
                    if (animatedProgress > 0.005f) {
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = -animatedProgress * 360f,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .border(
                        width = if (progressFraction != null) 1.dp else 1.5.dp,
                        color = borderColor,
                        shape = CircleShape
                    )
                    .clickable(
                        role = Role.Button,
                        onClickLabel = contentDescription,
                        onClick = onClick
                    )
                    .testTag(testTag),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier
                        .size(22.dp)
                        .alpha(if (isDimmed) 0.45f else 1f)
                )
            }

            if (badgeText != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor)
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
            color = labelColor,
            maxLines = 1,
            softWrap = false
        )
    }
}
