package com.example.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val CardGlideEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Immutable
data class BoardCardPlacement(
    val card: PlayingCard,
    val pileKey: String,
    val targetOffsetPx: Offset,
    val entranceOriginPx: Offset? = null,
    val entranceDelayMs: Int = 0,
    val entranceFlip: Boolean = false,
    val restZIndex: Float,
    val isSelected: Boolean = false,
    val isHinted: Boolean = false,
    val applyTableauScroll: Boolean = false
)

@Composable
fun AnimatedBoardCard(
    placement: BoardCardPlacement,
    onClick: (() -> Unit)?,
    cardWidth: Dp,
    cardHeight: Dp,
    dealGeneration: Int,
    boardSizeKey: Long,
    isOledMode: Boolean,
    cornerFont: TextUnit,
    centerFont: TextUnit,
    cardBackTheme: CardBackTheme = CardBackTheme.BLUE,
    tableauScrollPx: () -> Float = { 0f }
) {
    val density = LocalDensity.current
    val currentTarget by rememberUpdatedState(placement.targetOffsetPx)
    val currentApplyScroll by rememberUpdatedState(placement.applyTableauScroll)
    val currentBoardSizeKey by rememberUpdatedState(boardSizeKey)
    val currentDealGeneration by rememberUpdatedState(dealGeneration)

    val initialPos = remember(dealGeneration) {
        val origin = placement.entranceOriginPx
        when {
            origin != null && placement.applyTableauScroll ->
                origin + Offset(0f, tableauScrollPx())
            origin != null -> origin
            else -> placement.targetOffsetPx
        }
    }
    val initialFlip = when {
        placement.entranceFlip -> 180f
        placement.card.isFaceUp -> 0f
        else -> 180f
    }

    val posAnim = remember { Animatable(initialPos, Offset.VectorConverter) }
    val flipAnim = remember { Animatable(initialFlip) }

    var lastPileKey by remember { mutableStateOf(placement.pileKey) }
    var lastDealGen by remember { mutableIntStateOf(dealGeneration) }
    var lastBoardSizeKey by remember { mutableLongStateOf(boardSizeKey) }
    var lastApplyScroll by remember { mutableStateOf(placement.applyTableauScroll) }
    var lastFaceUp by remember {
        mutableStateOf(if (placement.entranceFlip) false else placement.card.isFaceUp)
    }
    var hasAnimatedEntrance by remember { mutableStateOf(false) }

    val pileChangedSynchronously =
        dealGeneration == lastDealGen &&
            boardSizeKey == lastBoardSizeKey &&
            placement.pileKey != lastPileKey
    val isAnimating by remember {
        derivedStateOf { posAnim.isRunning || flipAnim.isRunning }
    }
    val inFlight = isAnimating || pileChangedSynchronously

    LaunchedEffect(
        placement.targetOffsetPx,
        placement.pileKey,
        placement.card.isFaceUp,
        placement.applyTableauScroll,
        dealGeneration,
        boardSizeKey
    ) {
        if (dealGeneration != lastDealGen || boardSizeKey != lastBoardSizeKey) {
            lastDealGen = dealGeneration
            lastBoardSizeKey = boardSizeKey
            lastPileKey = placement.pileKey
            lastFaceUp = placement.card.isFaceUp
            lastApplyScroll = placement.applyTableauScroll
            hasAnimatedEntrance = true
            posAnim.snapTo(placement.targetOffsetPx)
            flipAnim.snapTo(if (placement.card.isFaceUp) 0f else 180f)
            return@LaunchedEffect
        }

        val pileChanged = placement.pileKey != lastPileKey
        val faceChanged = placement.card.isFaceUp != lastFaceUp
        val scrollDomainChanged = placement.applyTableauScroll != lastApplyScroll
        val isEntrance = !hasAnimatedEntrance && (placement.entranceOriginPx != null || placement.entranceFlip)
        hasAnimatedEntrance = true

        lastPileKey = placement.pileKey
        lastFaceUp = placement.card.isFaceUp
        lastApplyScroll = placement.applyTableauScroll

        if (scrollDomainChanged) {
            val scrollY = tableauScrollPx()
            val adjusted = if (placement.applyTableauScroll) {
                posAnim.value + Offset(0f, scrollY)
            } else {
                posAnim.value - Offset(0f, scrollY)
            }
            posAnim.snapTo(adjusted)
        }

        if (isEntrance && placement.entranceDelayMs > 0) {
            delay(placement.entranceDelayMs.toLong())
        }

        if (posAnim.value != placement.targetOffsetPx) {
            val moveSpec = if (pileChanged || isEntrance) {
                tween<Offset>(durationMillis = 210, easing = CardGlideEasing)
            } else {
                tween<Offset>(durationMillis = 160, easing = FastOutSlowInEasing)
            }
            launch(start = CoroutineStart.UNDISPATCHED) {
                posAnim.animateTo(
                    targetValue = placement.targetOffsetPx,
                    animationSpec = moveSpec
                )
            }
        }

        if (faceChanged || (isEntrance && placement.entranceFlip)) {
            launch(start = CoroutineStart.UNDISPATCHED) {
                flipAnim.animateTo(
                    targetValue = if (placement.card.isFaceUp) 0f else 180f,
                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    // Only invalidates composition once at the 90-degree midpoint of a flip, never per frame
    val showFace by remember { derivedStateOf { flipAnim.value <= 90f } }
    val renderedCard = if (showFace == placement.card.isFaceUp) {
        placement.card
    } else {
        placement.card.copy(isFaceUp = showFace)
    }

    val effectiveZIndex = if (inFlight) 100f + placement.restZIndex else placement.restZIndex

    Box(
        modifier = Modifier
            .offset {
                val target = currentTarget
                val scrollY = if (currentApplyScroll) tableauScrollPx() else 0f
                IntOffset(
                    x = target.x.roundToInt(),
                    y = (target.y - scrollY).roundToInt()
                )
            }
            .zIndex(effectiveZIndex)
            .width(cardWidth)
            .height(cardHeight)
            .graphicsLayer {
                if (lastDealGen != currentDealGeneration || lastBoardSizeKey != currentBoardSizeKey) {
                    translationX = 0f
                    translationY = 0f
                } else {
                    val target = currentTarget
                    val pos = posAnim.value
                    val scrollAdjustY = if (lastApplyScroll != currentApplyScroll) {
                        val s = tableauScrollPx()
                        if (currentApplyScroll) s else -s
                    } else {
                        0f
                    }
                    translationX = pos.x - target.x
                    translationY = (pos.y + scrollAdjustY) - target.y
                }
                val flipDeg = flipAnim.value
                rotationY = if (flipDeg > 90f) 180f - flipDeg else -flipDeg
                cameraDistance = 14f * density.density
            }
    ) {
        PlayingCardView(
            card = renderedCard,
            isOledMode = isOledMode,
            isSelected = placement.isSelected,
            isHinted = placement.isHinted,
            cardBackTheme = cardBackTheme,
            cornerFontSize = cornerFont,
            centerFontSize = centerFont,
            cardWidth = cardWidth,
            cardHeight = cardHeight,
            onClick = onClick,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Computes vertical Y offsets for each card in a tableau cascade using two-stage compression:
 * 1) Compress face-down backs down toward [minFaceDownStep] first while keeping face-up spacing full.
 * 2) Gently compress face-up cards down to [minFaceUpStep] so corner ranks & suits remain unclipped.
 * 3) Once both floors are reached, allow the column to exceed [availableHeight] so the tableau scrolls.
 */
fun computeTableauCascadeOffsets(
    faceUpFlags: List<Boolean>,
    availableHeight: Dp,
    cardHeight: Dp,
    defaultFaceDownStep: Dp,
    minFaceDownStep: Dp,
    defaultFaceUpStep: Dp,
    minFaceUpStep: Dp
): List<Dp> {
    if (faceUpFlags.size <= 1) return List(faceUpFlags.size) { 0.dp }

    var downCount = 0
    var upCount = 0
    for (i in 0 until faceUpFlags.lastIndex) {
        if (faceUpFlags[i]) upCount++ else downCount++
    }

    val maxUsable = (availableHeight - cardHeight).coerceAtLeast(32.dp)
    val defaultTotal = defaultFaceDownStep * downCount + defaultFaceUpStep * upCount

    val actualDownStep: Dp
    val actualUpStep: Dp
    if (defaultTotal <= maxUsable) {
        actualDownStep = defaultFaceDownStep
        actualUpStep = defaultFaceUpStep
    } else {
        val remainingAfterFullUp = maxUsable - defaultFaceUpStep * upCount
        if (downCount > 0 && remainingAfterFullUp >= minFaceDownStep * downCount) {
            actualDownStep = remainingAfterFullUp / downCount
            actualUpStep = defaultFaceUpStep
        } else {
            actualDownStep = minFaceDownStep
            val remainingForUp = maxUsable - minFaceDownStep * downCount
            actualUpStep = if (upCount > 0) {
                (remainingForUp / upCount).coerceIn(minFaceUpStep, defaultFaceUpStep)
            } else {
                defaultFaceUpStep
            }
        }
    }

    val result = ArrayList<Dp>(faceUpFlags.size)
    result.add(0.dp)
    var y = 0.dp
    for (i in 0 until faceUpFlags.lastIndex) {
        y += if (faceUpFlags[i]) actualUpStep else actualDownStep
        result.add(y)
    }
    return result
}

@Composable
fun TableauScrollIndicator(
    scrollState: ScrollState,
    contentHeight: Dp,
    viewportHeight: Dp,
    modifier: Modifier = Modifier,
    onDarkFelt: Boolean = false
) {
    if (scrollState.maxValue <= 0 || contentHeight <= viewportHeight) return
    val isDark = LocalIsDarkTheme.current
    val thumbColor = if (isDark || onDarkFelt) {
        Color.White.copy(alpha = 0.34f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.28f)
    }

    BoxWithConstraints(
        modifier = modifier
            .width(3.dp)
            .fillMaxHeight()
            .padding(vertical = 2.dp)
    ) {
        val trackHeight = maxHeight
        val fractionVisible = (viewportHeight.value / contentHeight.value).coerceIn(0.15f, 1f)
        val thumbHeight = (trackHeight * fractionVisible).coerceAtLeast(24.dp)
        val progress = (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
        val thumbOffset = (trackHeight - thumbHeight) * progress

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = thumbOffset)
                .width(3.dp)
                .height(thumbHeight)
                .clip(RoundedCornerShape(1.5.dp))
                .background(thumbColor)
        )
    }
}
