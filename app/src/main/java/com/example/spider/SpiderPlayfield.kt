package com.example.spider

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.cards.AnimatedBoardCard
import com.example.cards.BoardCardPlacement
import com.example.cards.CardBackTheme
import com.example.cards.EmptyCardSlot
import com.example.cards.PlayingCard
import com.example.cards.PlayingCardView
import com.example.cards.Rank
import com.example.cards.TableauScrollIndicator
import com.example.cards.computeTableauCascadeOffsets
import com.example.common.Handedness
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

private data class SpiderCardEntry(
    val uid: Int,
    val placement: BoardCardPlacement,
    val tapCol: Int,
    val tapCardIndex: Int
)

private class PrevSpiderStateRef(
    var dealGen: Int = -1,
    var game: SpiderGameState? = null
)

@Composable
internal fun SpiderPlayfield(
    game: SpiderGameState,
    dealGeneration: Int,
    selection: SpiderSelection?,
    handedness: Handedness,
    highlightEmptyColumns: Boolean,
    isOledMode: Boolean,
    isLandscape: Boolean,
    onStockClick: () -> Unit,
    onTableauCardClick: (Int, Int) -> Unit,
    cardBackTheme: CardBackTheme = CardBackTheme.PURPLE,
    boardBackground: Color = Color.Unspecified,
    isDarkFelt: Boolean = false,
    modifier: Modifier = Modifier
) {
    val prevRef = remember { PrevSpiderStateRef() }
    val prevGame = if (prevRef.dealGen == dealGeneration) prevRef.game else null
    SideEffect {
        prevRef.dealGen = dealGeneration
        prevRef.game = game
    }

    val colors = rememberArcadeThemeColors(isOledMode)
    val tableauScrollState = rememberScrollState()
    LaunchedEffect(dealGeneration) {
        tableauScrollState.scrollTo(0)
    }

    BoxWithConstraints(
        modifier = modifier
            .padding(
                horizontal = if (isLandscape) 8.dp else 5.dp,
                vertical = if (isLandscape) 3.dp else 6.dp
            )
            .testTag("spider_board")
    ) {
        val density = LocalDensity.current
        val gap = 2.5.dp
        val boardMaxWidth = maxWidth
        val boardMaxHeight = maxHeight
        val rowSpacing = if (isLandscape) 4.dp else 9.dp
        val widthBasedCardWidth = ((boardMaxWidth - gap * 9) / 10f).coerceAtMost(64.dp)
        val maxCardHeightForLayout = if (isLandscape) {
            (boardMaxHeight * 0.245f).coerceAtLeast(44.dp)
        } else {
            180.dp
        }
        val cardWidth = minOf(widthBasedCardWidth, maxCardHeightForLayout * 0.70f)
        val cardHeight = cardWidth / 0.70f
        val cornerFont = (cardWidth.value * 0.24f).coerceIn(9f, 14f).sp
        val centerFont = (cardWidth.value * 0.42f).coerceIn(14f, 24f).sp

        val boardSizeKey = remember(boardMaxWidth, boardMaxHeight) {
            with(density) {
                (boardMaxWidth.toPx().roundToInt().toLong() shl 32) or
                    (boardMaxHeight.toPx().roundToInt().toLong() and 0xFFFFFFFFL)
            }
        }

        val isLeftHanded = handedness == Handedness.LEFT_HANDED
        val colGap = ((boardMaxWidth - cardWidth * 10) / 9f).coerceAtLeast(0.dp)
        val colStep = cardWidth + colGap
        val stockOffsetPx = if (isLeftHanded) {
            Offset.Zero
        } else {
            with(density) { Offset((colStep * 9).toPx(), 0f) }
        }
        val tableauTopY = cardHeight + rowSpacing
        val tableauAvailableHeight = (boardMaxHeight - tableauTopY).coerceAtLeast(48.dp)

        val defaultFaceDownStep = if (isLandscape) 6.dp else 7.dp
        val minFaceDownStep = 3.5.dp
        val defaultFaceUpStep = maxOf(18.dp, cardHeight * 0.28f)
        val minFaceUpStep = maxOf(17.dp, cardHeight * 0.275f)

        val colOffsets = List(10) { col ->
            val pile = game.tableau[col]
            computeTableauCascadeOffsets(
                faceUpFlags = pile.map { it.isFaceUp },
                availableHeight = tableauAvailableHeight,
                cardHeight = cardHeight,
                defaultFaceDownStep = defaultFaceDownStep,
                minFaceDownStep = minFaceDownStep,
                defaultFaceUpStep = defaultFaceUpStep,
                minFaceUpStep = minFaceUpStep
            )
        }
        val maxColBottom = colOffsets.maxOfOrNull { offsets ->
            if (offsets.isEmpty()) cardHeight else offsets.last() + cardHeight
        } ?: cardHeight
        val isTableauOverflowing = maxColBottom > tableauAvailableHeight
        val tableauContentHeight = if (isTableauOverflowing) {
            maxColBottom + 10.dp
        } else {
            tableauAvailableHeight
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .scrollable(
                    state = tableauScrollState,
                    orientation = Orientation.Vertical,
                    enabled = isTableauOverflowing,
                    reverseDirection = true,
                    flingBehavior = ScrollableDefaults.flingBehavior()
                )
        ) {
            // Layer 1a: Scrollable empty tableau column slots (measures scroll bounds)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = tableauTopY)
                    .height(tableauAvailableHeight)
                    .clipToBounds()
                    .verticalScroll(tableauScrollState, enabled = false)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(tableauContentHeight),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    for (col in 0 until 10) {
                        val isEmptyCol = game.tableau[col].isEmpty()
                        Box(
                            modifier = Modifier
                                .width(cardWidth)
                                .fillMaxHeight()
                                .testTag("spider_tableau_$col")
                        ) {
                            EmptyCardSlot(
                                label = "",
                                isHighlighted = highlightEmptyColumns && isEmptyCol,
                                isOledMode = isOledMode,
                                onDarkFelt = isDarkFelt,
                                cornerRadius = 4.dp,
                                onClick = remember(col, onTableauCardClick) { { onTableauCardClick(col, 0) } },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Layer 1b: Pinned top row (8 completed suit piles + spacer + stock) masking scrolled cards underneath
            val effectiveBoardBg = if (boardBackground != Color.Unspecified) boardBackground else colors.screenBackground
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(tableauTopY)
                    .zIndex(45f)
                    .background(effectiveBoardBg)
                    .pointerInput(Unit) {
                        detectTapGestures {}
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardHeight),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    val completedSlotsSection: @Composable () -> Unit = {
                        for (slot in 0 until 8) {
                            val completedSuit = game.completedSuits.getOrNull(slot)
                            if (completedSuit != null) {
                                PlayingCardView(
                                    card = PlayingCard(suit = completedSuit, rank = Rank.KING, isFaceUp = true),
                                    isOledMode = isOledMode,
                                    cornerFontSize = cornerFont,
                                    centerFontSize = centerFont,
                                    cornerRadius = 4.dp,
                                    cardWidth = cardWidth,
                                    cardHeight = cardHeight,
                                    modifier = Modifier
                                        .size(width = cardWidth, height = cardHeight)
                                        .testTag("spider_completed_$slot")
                                )
                            } else {
                                EmptyCardSlot(
                                    label = "K",
                                    isOledMode = isOledMode,
                                    onDarkFelt = isDarkFelt,
                                    cornerRadius = 4.dp,
                                    modifier = Modifier
                                        .width(cardWidth)
                                        .testTag("spider_completed_$slot")
                                )
                            }
                        }
                    }

                    val stockSlotSection: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier
                                .width(cardWidth)
                                .height(cardHeight)
                                .testTag("spider_stock_pile")
                        ) {
                            if (game.stock.isEmpty()) {
                                EmptyCardSlot(
                                    label = "✓",
                                    isOledMode = isOledMode,
                                    onDarkFelt = isDarkFelt,
                                    cornerRadius = 4.dp,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                PlayingCardView(
                                    card = game.stock.last().card,
                                    isOledMode = isOledMode,
                                    cardBackTheme = cardBackTheme,
                                    cornerRadius = 4.dp,
                                    cardWidth = cardWidth,
                                    cardHeight = cardHeight,
                                    onClick = onStockClick,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .clickable(role = Role.Button, onClick = onStockClick)
                                        .padding(horizontal = 5.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${game.stockDealsRemaining}",
                                        color = Color.White,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    if (isLeftHanded) {
                        stockSlotSection()
                        Spacer(modifier = Modifier.width(cardWidth))
                        completedSlotsSection()
                    } else {
                        completedSlotsSection()
                        Spacer(modifier = Modifier.width(cardWidth))
                        stockSlotSection()
                    }
                }
            }

            // Layer 2: Keyed animated playing cards across the 10 tableau columns
            val dealtFromStock = prevGame != null && prevGame.stock.size > game.stock.size
            val prevStockUids = if (prevGame != null && prevGame.stock.size > game.stock.size) {
                prevGame.stock.map { it.uid }.toSet()
            } else {
                emptySet()
            }

            val placements = buildList {
                for (col in 0 until 10) {
                    val pile = game.tableau[col]
                    if (pile.isNotEmpty()) {
                        val offsets = colOffsets[col]
                        val colX = colStep * col
                        pile.forEachIndexed { idx, spiderCard ->
                            val isSelected = selection != null &&
                                selection.col == col &&
                                idx >= selection.cardIndex
                            val justDealt = dealtFromStock && spiderCard.uid in prevStockUids
                            val targetPx = with(density) {
                                Offset(colX.toPx(), (tableauTopY + offsets[idx]).toPx())
                            }
                            add(
                                SpiderCardEntry(
                                    uid = spiderCard.uid,
                                    placement = BoardCardPlacement(
                                        card = spiderCard.card,
                                        pileKey = "spider_tableau_$col",
                                        targetOffsetPx = targetPx,
                                        entranceOriginPx = if (justDealt) stockOffsetPx else null,
                                        entranceDelayMs = if (justDealt) col * 24 else 0,
                                        entranceFlip = justDealt,
                                        restZIndex = 10f + idx * 0.5f,
                                        isSelected = isSelected,
                                        applyTableauScroll = true
                                    ),
                                    tapCol = col,
                                    tapCardIndex = idx
                                )
                            )
                        }
                    }
                }
            }

            for (entry in placements) {
                key("spider_${entry.uid}") {
                    val onCardClick = remember(entry.tapCol, entry.tapCardIndex, onTableauCardClick) {
                        { onTableauCardClick(entry.tapCol, entry.tapCardIndex) }
                    }
                    AnimatedBoardCard(
                        placement = entry.placement,
                        onClick = onCardClick,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        dealGeneration = dealGeneration,
                        boardSizeKey = boardSizeKey,
                        isOledMode = isOledMode,
                        cornerFont = cornerFont,
                        centerFont = centerFont,
                        cardBackTheme = cardBackTheme,
                        tableauScrollPx = { tableauScrollState.value.toFloat() }
                    )
                }
            }

            TableauScrollIndicator(
                scrollState = tableauScrollState,
                contentHeight = tableauContentHeight,
                viewportHeight = tableauAvailableHeight,
                onDarkFelt = isDarkFelt,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = tableauTopY)
                    .height(tableauAvailableHeight)
                    .zIndex(48f)
            )
        }
    }
}
