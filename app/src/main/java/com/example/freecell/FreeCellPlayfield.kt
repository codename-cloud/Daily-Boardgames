package com.example.freecell

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.cards.AnimatedBoardCard
import com.example.cards.BoardCardPlacement
import com.example.cards.EmptyCardSlot
import com.example.cards.TableauScrollIndicator
import com.example.cards.computeTableauCascadeOffsets
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

private data class FreeCellCardEntry(
    val placement: BoardCardPlacement,
    val tapType: Int,
    val arg1: Int = 0,
    val arg2: Int = 0
)

private const val FC_TAP_NONE = 0
private const val FC_TAP_FREECELL = 1
private const val FC_TAP_FOUNDATION = 2
private const val FC_TAP_TABLEAU = 3

@Composable
internal fun FreeCellPlayfield(
    game: FreeCellGameState,
    dealGeneration: Int,
    selection: FreeCellSelection?,
    isOledMode: Boolean,
    isLandscape: Boolean,
    onFreeCellClick: (Int) -> Unit,
    onFoundationClick: (Int) -> Unit,
    onTableauCardClick: (Int, Int) -> Unit,
    boardBackground: Color = Color.Unspecified,
    isDarkFelt: Boolean = false,
    modifier: Modifier = Modifier
) {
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
            .testTag("freecell_board")
    ) {
        val density = LocalDensity.current
        val isDark = LocalIsDarkTheme.current
        val gap = if (isLandscape) 4.dp else 3.dp
        val topIntraGap = if (isLandscape) 3.dp else 2.dp
        val minTopCenterGap = if (isLandscape) 16.dp else 12.dp
        val minTotalGaps = maxOf(gap * 7, topIntraGap * 6 + minTopCenterGap)
        val boardMaxWidth = maxWidth
        val boardMaxHeight = maxHeight
        val rowSpacing = if (isLandscape) 5.dp else 10.dp
        val widthBasedCardWidth = ((boardMaxWidth - minTotalGaps) / 8f).coerceAtMost(70.dp)
        val maxCardHeightForLayout = if (isLandscape) {
            (boardMaxHeight * 0.25f).coerceAtLeast(48.dp)
        } else {
            200.dp
        }
        val cardWidth = minOf(widthBasedCardWidth, maxCardHeightForLayout * 0.70f)
        val cardHeight = cardWidth / 0.70f
        val cornerFont = (cardWidth.value * 0.25f).coerceIn(9.5f, 14f).sp
        val centerFont = (cardWidth.value * 0.42f).coerceIn(14f, 24f).sp

        val boardSizeKey = remember(boardMaxWidth, boardMaxHeight) {
            with(density) {
                (boardMaxWidth.toPx().roundToInt().toLong() shl 32) or
                    (boardMaxHeight.toPx().roundToInt().toLong() and 0xFFFFFFFFL)
            }
        }

        val colGap = ((boardMaxWidth - cardWidth * 8) / 7f).coerceAtLeast(0.dp)
        val colStep = cardWidth + colGap
        val topRemainingWidth = (boardMaxWidth - cardWidth * 8).coerceAtLeast(minTotalGaps)
        val topCenterGap = (topRemainingWidth - topIntraGap * 6).coerceAtLeast(minTopCenterGap)
        val topGroupStep = cardWidth + topIntraGap
        val foundationsStartX = cardWidth * 4 + topIntraGap * 3 + topCenterGap
        val dividerWidth = if (isLandscape) 5.dp else 4.dp
        val dividerColor = when {
            isDarkFelt -> Color.White.copy(alpha = 0.30f)
            isDark -> Color(0xFF475569)
            else -> Color(0xFF94A3B8)
        }
        val tableauTopY = cardHeight + rowSpacing
        val tableauAvailableHeight = (boardMaxHeight - tableauTopY).coerceAtLeast(48.dp)

        val defaultFaceUpStep = maxOf(23.dp, cardHeight * 0.28f)
        val minFaceUpStep = maxOf(17.dp, cardHeight * 0.275f)

        val colOffsets = List(8) { col ->
            val pile = game.tableau[col]
            computeTableauCascadeOffsets(
                faceUpFlags = List(pile.size) { true },
                availableHeight = tableauAvailableHeight,
                cardHeight = cardHeight,
                defaultFaceDownStep = 0.dp,
                minFaceDownStep = 0.dp,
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
            // Layer 1a: Scrollable empty tableau slots (measures scroll bounds)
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
                    for (col in 0..7) {
                        Box(
                            modifier = Modifier
                                .width(cardWidth)
                                .fillMaxHeight()
                                .testTag("freecell_tableau_$col")
                        ) {
                            EmptyCardSlot(
                                label = "",
                                isOledMode = isOledMode,
                                onDarkFelt = isDarkFelt,
                                onClick = remember(col, onTableauCardClick) { { onTableauCardClick(col, 0) } },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Layer 1b: Pinned top row backdrop & empty slots masking scrolled tableau cards underneath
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardHeight)
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.TopStart),
                        horizontalArrangement = Arrangement.spacedBy(topIntraGap),
                        verticalAlignment = Alignment.Top
                    ) {
                        for (i in 0..3) {
                            EmptyCardSlot(
                                label = "FC",
                                isOledMode = isOledMode,
                                onDarkFelt = isDarkFelt,
                                onClick = remember(i, onFreeCellClick) { { onFreeCellClick(i) } },
                                modifier = Modifier
                                    .width(cardWidth)
                                    .testTag("freecell_cell_$i")
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(dividerWidth)
                            .height((cardHeight - 8.dp).coerceAtLeast(24.dp))
                            .clip(RoundedCornerShape(dividerWidth / 2f))
                            .background(dividerColor)
                            .testTag("freecell_top_divider")
                    )

                    Row(
                        modifier = Modifier.align(Alignment.TopEnd),
                        horizontalArrangement = Arrangement.spacedBy(topIntraGap),
                        verticalAlignment = Alignment.Top
                    ) {
                        for (f in 0..3) {
                            EmptyCardSlot(
                                label = "A",
                                isOledMode = isOledMode,
                                onDarkFelt = isDarkFelt,
                                onClick = remember(f, onFoundationClick) { { onFoundationClick(f) } },
                                modifier = Modifier
                                    .width(cardWidth)
                                    .testTag("freecell_foundation_$f")
                            )
                        }
                    }
                }
            }

            // Layer 2: Keyed animated playing cards
            val placements = buildList {
                for (i in 0..3) {
                    val card = game.freeCells[i]
                    if (card != null) {
                        val targetPx = with(density) { Offset((topGroupStep * i).toPx(), 0f) }
                        add(
                            FreeCellCardEntry(
                                placement = BoardCardPlacement(
                                    card = card,
                                    pileKey = "freecell_$i",
                                    targetOffsetPx = targetPx,
                                    restZIndex = 60f,
                                    isSelected = selection == FreeCellSelection.FreeCell(i)
                                ),
                                tapType = FC_TAP_FREECELL,
                                arg1 = i
                            )
                        )
                    }
                }

                for (f in 0..3) {
                    val targetPx = with(density) { Offset((foundationsStartX + topGroupStep * f).toPx(), 0f) }
                    val visibleFoundation = game.foundations[f].takeLast(4)
                    visibleFoundation.forEachIndexed { idx, card ->
                        val isTop = idx == visibleFoundation.lastIndex
                        add(
                            FreeCellCardEntry(
                                placement = BoardCardPlacement(
                                    card = card,
                                    pileKey = "foundation_$f",
                                    targetOffsetPx = targetPx,
                                    restZIndex = 55f + card.rank.value * 0.01f,
                                    isSelected = isTop && selection == FreeCellSelection.Foundation(f)
                                ),
                                tapType = if (isTop) FC_TAP_FOUNDATION else FC_TAP_NONE,
                                arg1 = f
                            )
                        )
                    }
                }

                for (col in 0..7) {
                    val pile = game.tableau[col]
                    if (pile.isNotEmpty()) {
                        val offsets = colOffsets[col]
                        val colX = colStep * col
                        pile.forEachIndexed { idx, card ->
                            val isSelected = selection is FreeCellSelection.Tableau &&
                                selection.col == col && idx >= selection.cardIndex
                            val targetPx = with(density) {
                                Offset(colX.toPx(), (tableauTopY + offsets[idx]).toPx())
                            }
                            add(
                                FreeCellCardEntry(
                                    placement = BoardCardPlacement(
                                        card = card,
                                        pileKey = "tableau_$col",
                                        targetOffsetPx = targetPx,
                                        restZIndex = 10f + idx * 0.5f,
                                        isSelected = isSelected,
                                        applyTableauScroll = true
                                    ),
                                    tapType = FC_TAP_TABLEAU,
                                    arg1 = col,
                                    arg2 = idx
                                )
                            )
                        }
                    }
                }
            }

            for (entry in placements) {
                key(entry.placement.card.id) {
                    val onCardClick = remember(
                        entry.tapType,
                        entry.arg1,
                        entry.arg2,
                        onFreeCellClick,
                        onFoundationClick,
                        onTableauCardClick
                    ) {
                        when (entry.tapType) {
                            FC_TAP_FREECELL -> ({ onFreeCellClick(entry.arg1) })
                            FC_TAP_FOUNDATION -> ({ onFoundationClick(entry.arg1) })
                            FC_TAP_TABLEAU -> ({ onTableauCardClick(entry.arg1, entry.arg2) })
                            else -> null
                        }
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
