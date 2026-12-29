package com.example.solitaire

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.theme.OutfitFontFamily
import com.example.cards.AnimatedBoardCard
import com.example.cards.CardBackTheme
import com.example.cards.BoardCardPlacement
import com.example.cards.EmptyCardSlot
import com.example.cards.TableauScrollIndicator
import com.example.common.DailyChallengeCalendarCard
import com.example.home.GameDestination
import com.example.cards.computeTableauCascadeOffsets
import com.example.common.Handedness
import com.example.common.ResetStatsConfirmationDialog
import com.example.common.formatGameTime
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

private data class SolitaireCardEntry(
    val placement: BoardCardPlacement,
    val tapType: Int,
    val arg1: Int = 0,
    val arg2: Int = 0
)

private const val SOL_TAP_NONE = 0
private const val SOL_TAP_STOCK = 1
private const val SOL_TAP_WASTE = 2
private const val SOL_TAP_FOUNDATION = 3
private const val SOL_TAP_TABLEAU = 4

private class PrevSolitaireStateRef(
    var dealGen: Int = -1,
    var game: SolitaireGameState? = null
)

@Composable
internal fun SolitairePlayfield(
    game: SolitaireGameState,
    dealGeneration: Int,
    selection: SolitaireSelection?,
    handedness: Handedness,
    isOledMode: Boolean,
    isLandscape: Boolean,
    onStockClick: () -> Unit,
    onWasteClick: () -> Unit,
    onFoundationClick: (Int) -> Unit,
    onTableauCardClick: (Int, Int) -> Unit,
    cardBackTheme: CardBackTheme = CardBackTheme.BLUE,
    boardBackground: Color = Color.Unspecified,
    isDarkFelt: Boolean = false,
    modifier: Modifier = Modifier
) {
    val prevRef = remember { PrevSolitaireStateRef() }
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
                horizontal = if (isLandscape) 8.dp else 6.dp,
                vertical = if (isLandscape) 3.dp else 6.dp
            )
            .testTag("solitaire_board")
    ) {
        val density = LocalDensity.current
        val gap = 4.dp
        val boardMaxWidth = maxWidth
        val boardMaxHeight = maxHeight
        val rowSpacing = if (isLandscape) 5.dp else 10.dp
        val widthBasedCardWidth = ((boardMaxWidth - gap * 6) / 7f).coerceAtMost(74.dp)
        val maxCardHeightForLayout = if (isLandscape) {
            (boardMaxHeight * 0.25f).coerceAtLeast(48.dp)
        } else {
            200.dp
        }
        val cardWidth = minOf(widthBasedCardWidth, maxCardHeightForLayout * 0.70f)
        val cardHeight = cardWidth / 0.70f
        val cornerFont = (cardWidth.value * 0.24f).coerceIn(10f, 15f).sp
        val centerFont = (cardWidth.value * 0.42f).coerceIn(16f, 26f).sp

        val boardSizeKey = remember(boardMaxWidth, boardMaxHeight) {
            with(density) {
                (boardMaxWidth.toPx().roundToInt().toLong() shl 32) or
                    (boardMaxHeight.toPx().roundToInt().toLong() and 0xFFFFFFFFL)
            }
        }

        val isLeftHanded = handedness == Handedness.LEFT_HANDED
        val stockX = if (isLeftHanded) 0.dp else (boardMaxWidth - cardWidth).coerceAtLeast(0.dp)
        val wasteBaseX = if (isLeftHanded) {
            cardWidth + 8.dp
        } else {
            (stockX - 8.dp - cardWidth).coerceAtLeast(0.dp)
        }
        val stockOffsetPx = with(density) { Offset(stockX.toPx(), 0f) }
        val wasteBaseOffsetPx = with(density) { Offset(wasteBaseX.toPx(), 0f) }
        val wasteStepPx = with(density) { 12.dp.toPx() }
        val foundationsStartX = if (isLeftHanded) {
            (boardMaxWidth - (cardWidth * 4 + gap * 3)).coerceAtLeast(0.dp)
        } else {
            0.dp
        }
        val tableauTopY = cardHeight + rowSpacing
        val tableauAvailableHeight = (boardMaxHeight - tableauTopY).coerceAtLeast(48.dp)
        val tableauColGap = ((boardMaxWidth - cardWidth * 7) / 6f).coerceAtLeast(0.dp)
        val tableauColStep = cardWidth + tableauColGap

        val defaultFaceDownStep = if (isLandscape) 8.dp else 10.dp
        val minFaceDownStep = 4.dp
        val defaultFaceUpStep = maxOf(24.dp, cardHeight * 0.28f)
        val minFaceUpStep = maxOf(17.dp, cardHeight * 0.275f)

        val colOffsets = List(7) { col ->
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
                    for (col in 0..6) {
                        Box(
                            modifier = Modifier
                                .width(cardWidth)
                                .fillMaxHeight()
                                .testTag("solitaire_tableau_$col")
                        ) {
                            EmptyCardSlot(
                                label = "K",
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardHeight),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    val stockWasteSection: @Composable () -> Unit = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            if (isLeftHanded) {
                                EmptyCardSlot(
                                    label = "↻",
                                    isOledMode = isOledMode,
                                    onDarkFelt = isDarkFelt,
                                    onClick = onStockClick,
                                    modifier = Modifier
                                        .width(cardWidth)
                                        .testTag("solitaire_stock_pile")
                                )

                                Box(
                                    modifier = Modifier
                                        .width(cardWidth * 1.45f)
                                        .height(cardHeight)
                                        .testTag("solitaire_waste_pile")
                                ) {
                                    EmptyCardSlot(
                                        label = "",
                                        isOledMode = isOledMode,
                                        onDarkFelt = isDarkFelt,
                                        modifier = Modifier
                                            .width(cardWidth)
                                            .align(Alignment.TopStart)
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .width(cardWidth * 1.45f)
                                        .height(cardHeight)
                                        .testTag("solitaire_waste_pile")
                                ) {
                                    EmptyCardSlot(
                                        label = "",
                                        isOledMode = isOledMode,
                                        onDarkFelt = isDarkFelt,
                                        modifier = Modifier
                                            .width(cardWidth)
                                            .align(Alignment.TopEnd)
                                    )
                                }

                                EmptyCardSlot(
                                    label = "↻",
                                    isOledMode = isOledMode,
                                    onDarkFelt = isDarkFelt,
                                    onClick = onStockClick,
                                    modifier = Modifier
                                        .width(cardWidth)
                                        .testTag("solitaire_stock_pile")
                                )
                            }
                        }
                    }

                    val foundationsSection: @Composable () -> Unit = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(gap),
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
                                        .testTag("solitaire_foundation_$f")
                                )
                            }
                        }
                    }

                    if (isLeftHanded) {
                        stockWasteSection()
                        foundationsSection()
                    } else {
                        foundationsSection()
                        stockWasteSection()
                    }
                }
            }

            // Layer 2: Keyed animated playing cards
            val placements = buildList {
                val stockVisible = game.stock.takeLast(2)
                val recycledFromWaste = prevGame != null && prevGame.stock.isEmpty() && game.stock.isNotEmpty()
                stockVisible.forEachIndexed { idx, card ->
                    val isTop = idx == stockVisible.lastIndex
                    add(
                        SolitaireCardEntry(
                            placement = BoardCardPlacement(
                                card = card,
                                pileKey = "stock",
                                targetOffsetPx = stockOffsetPx,
                                entranceOriginPx = if (isTop && recycledFromWaste) wasteBaseOffsetPx else null,
                                restZIndex = 51f + idx
                            ),
                            tapType = if (isTop) SOL_TAP_STOCK else SOL_TAP_NONE
                        )
                    )
                }

                val drawnFromStock = prevGame != null && prevGame.stock.size > game.stock.size
                val prevStockIds = if (prevGame != null && prevGame.stock.size > game.stock.size) {
                    prevGame.stock.map { it.id }.toSet()
                } else {
                    emptySet()
                }
                val visibleWaste = if (game.drawMode == SolitaireDrawMode.DRAW_3) {
                    game.waste.takeLast(3)
                } else {
                    game.waste.takeLast(2)
                }
                visibleWaste.forEachIndexed { idx, card ->
                    val isTop = idx == visibleWaste.lastIndex
                    val fanX = if (game.drawMode == SolitaireDrawMode.DRAW_3) {
                        if (isLeftHanded) idx * wasteStepPx else -idx * wasteStepPx
                    } else {
                        0f
                    }
                    val justDrawn = drawnFromStock && card.id in prevStockIds
                    add(
                        SolitaireCardEntry(
                            placement = BoardCardPlacement(
                                card = card,
                                pileKey = "waste",
                                targetOffsetPx = Offset(wasteBaseOffsetPx.x + fanX, wasteBaseOffsetPx.y),
                                entranceOriginPx = if (justDrawn) stockOffsetPx else null,
                                entranceDelayMs = if (justDrawn && game.drawMode == SolitaireDrawMode.DRAW_3) idx * 35 else 0,
                                entranceFlip = justDrawn,
                                restZIndex = 70f + idx,
                                isSelected = isTop && selection == SolitaireSelection.Waste
                            ),
                            tapType = if (isTop) SOL_TAP_WASTE else SOL_TAP_NONE
                        )
                    )
                }

                for (f in 0..3) {
                    val foundationX = foundationsStartX + (cardWidth + gap) * f
                    val foundationOffsetPx = with(density) { Offset(foundationX.toPx(), 0f) }
                    val visibleFoundation = game.foundations[f].takeLast(4)
                    visibleFoundation.forEachIndexed { idx, card ->
                        val isTop = idx == visibleFoundation.lastIndex
                        add(
                            SolitaireCardEntry(
                                placement = BoardCardPlacement(
                                    card = card,
                                    pileKey = "foundation_$f",
                                    targetOffsetPx = foundationOffsetPx,
                                    restZIndex = 55f + card.rank.value * 0.01f,
                                    isSelected = isTop && selection == SolitaireSelection.Foundation(f)
                                ),
                                tapType = if (isTop) SOL_TAP_FOUNDATION else SOL_TAP_NONE,
                                arg1 = f
                            )
                        )
                    }
                }

                for (col in 0..6) {
                    val pile = game.tableau[col]
                    if (pile.isNotEmpty()) {
                        val offsets = colOffsets[col]
                        val colX = tableauColStep * col
                        pile.forEachIndexed { idx, card ->
                            val isSelected = selection is SolitaireSelection.Tableau &&
                                selection.col == col && idx >= selection.cardIndex
                            val targetPx = with(density) {
                                Offset(colX.toPx(), (tableauTopY + offsets[idx]).toPx())
                            }
                            add(
                                SolitaireCardEntry(
                                    placement = BoardCardPlacement(
                                        card = card,
                                        pileKey = "tableau_$col",
                                        targetOffsetPx = targetPx,
                                        restZIndex = 10f + idx * 0.5f,
                                        isSelected = isSelected,
                                        applyTableauScroll = true
                                    ),
                                    tapType = SOL_TAP_TABLEAU,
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
                        onStockClick,
                        onWasteClick,
                        onFoundationClick,
                        onTableauCardClick
                    ) {
                        when (entry.tapType) {
                            SOL_TAP_STOCK -> onStockClick
                            SOL_TAP_WASTE -> onWasteClick
                            SOL_TAP_FOUNDATION -> ({ onFoundationClick(entry.arg1) })
                            SOL_TAP_TABLEAU -> ({ onTableauCardClick(entry.arg1, entry.arg2) })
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

@Composable
internal fun SolitaireStatsDialog(
    stats: Map<SolitaireDrawMode, SolitaireStats>,
    initialMode: SolitaireDrawMode,
    isOledMode: Boolean,
    onReset: (SolitaireDrawMode) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val effectiveOled = LocalIsDarkTheme.current && isOledMode
    var selectedTab by remember { mutableStateOf(initialMode) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val current = stats[selectedTab] ?: SolitaireStats()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = stringResource(R.string.stats_dialog_title, stringResource(R.string.game_title_solitaire)),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.primaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("solitaire_stats_dialog")
            ) {
                TabRow(
                    selectedTabIndex = SolitaireDrawMode.entries.indexOf(selectedTab).coerceAtLeast(0),
                    containerColor = Color.Transparent
                ) {
                    SolitaireDrawMode.entries.forEach { mode ->
                        val isSelected = selectedTab == mode
                        Tab(
                            selected = isSelected,
                            onClick = { selectedTab = mode }
                        ) {
                            Text(
                                text = mode.label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) colors.primaryText else colors.secondaryText,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (effectiveOled) {
                            Color(0xFF1A1A1A)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatLine(stringResource(R.string.stats_games_played), current.played.toString(), colors.secondaryText, colors.primaryText)
                        StatLine(stringResource(R.string.stats_games_won), current.won.toString(), colors.secondaryText, colors.primaryText)
                        StatLine(stringResource(R.string.stats_win_rate), "${current.winPercentage}%", colors.secondaryText, colors.primaryText)
                        StatLine(stringResource(R.string.stats_best_time), current.bestTimeSeconds?.let(::formatGameTime) ?: "—", colors.secondaryText, colors.primaryText)
                        StatLine(stringResource(R.string.stats_fewest_moves), current.bestMoves?.toString() ?: "—", colors.secondaryText, colors.primaryText)
                        StatLine(stringResource(R.string.stats_current_streak), current.currentStreak.toString(), colors.secondaryText, colors.primaryText)
                        StatLine(stringResource(R.string.stats_best_streak), current.maxStreak.toString(), colors.secondaryText, colors.primaryText)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                DailyChallengeCalendarCard(
                    game = GameDestination.SOLITAIRE,
                    variantKeys = setOf(selectedTab.name),
                    isOledMode = isOledMode
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.testTag("reset_stats_button")
                    ) {
                        Text(stringResource(R.string.action_reset_category), color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_stats_button")
            ) {
                Text(stringResource(R.string.action_close))
            }
        }
    )

    if (showResetConfirm) {
        ResetStatsConfirmationDialog(
            categoryLabel = selectedTab.label,
            isOledMode = isOledMode,
            onConfirm = {
                showResetConfirm = false
                onReset(selectedTab)
            },
            onDismiss = { showResetConfirm = false }
        )
    }
}

@Composable
private fun StatLine(label: String, value: String, labelColor: Color, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = labelColor)
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}
