package com.example.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.zIndex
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
    val isHinted: Boolean = false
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
    cardBackTheme: CardBackTheme = CardBackTheme.BLUE
) {
    val density = LocalDensity.current
    val currentTarget by rememberUpdatedState(placement.targetOffsetPx)

    val initialPos = placement.entranceOriginPx ?: placement.targetOffsetPx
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
        dealGeneration,
        boardSizeKey
    ) {
        if (dealGeneration != lastDealGen || boardSizeKey != lastBoardSizeKey) {
            lastDealGen = dealGeneration
            lastBoardSizeKey = boardSizeKey
            lastPileKey = placement.pileKey
            lastFaceUp = placement.card.isFaceUp
            hasAnimatedEntrance = true
            posAnim.snapTo(placement.targetOffsetPx)
            flipAnim.snapTo(if (placement.card.isFaceUp) 0f else 180f)
            return@LaunchedEffect
        }

        val pileChanged = placement.pileKey != lastPileKey
        val faceChanged = placement.card.isFaceUp != lastFaceUp
        val isEntrance = !hasAnimatedEntrance && (placement.entranceOriginPx != null || placement.entranceFlip)
        hasAnimatedEntrance = true

        lastPileKey = placement.pileKey
        lastFaceUp = placement.card.isFaceUp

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
                IntOffset(
                    x = target.x.roundToInt(),
                    y = target.y.roundToInt()
                )
            }
            .zIndex(effectiveZIndex)
            .width(cardWidth)
            .height(cardHeight)
            .graphicsLayer {
                val target = currentTarget
                val pos = posAnim.value
                translationX = pos.x - target.x
                translationY = pos.y - target.y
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
