package com.example.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cards.CardBackTheme
import com.example.cards.CardTableFelt
import com.example.cards.EmptyCardSlot
import com.example.cards.PlayingCard
import com.example.cards.PlayingCardView
import com.example.cards.Rank
import com.example.cards.Suit
import com.example.common.AppSettingsStore
import com.example.minesweeper.ui.components.MinesweeperFlagIcon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily

private val TileSlateBackground = Color(0xFF111A2B)

private fun tileFeltBackground(felt: CardTableFelt): Color {
    return if (felt == CardTableFelt.DEFAULT) TileSlateBackground else felt.darkBoardColor
}

private fun centeredTileTextStyle(
    fontSize: TextUnit,
    fontFamily: FontFamily,
    fontWeight: FontWeight,
    textAlign: TextAlign = TextAlign.Center
): TextStyle = TextStyle(
    fontFamily = fontFamily,
    fontWeight = fontWeight,
    fontSize = fontSize,
    lineHeight = fontSize,
    textAlign = textAlign,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

@Composable
fun GameTileArtwork(
    entry: GameMenuEntry,
    modifier: Modifier = Modifier
) {
    val appSettings by AppSettingsStore.settings.collectAsStateWithLifecycle()
    val tileBackground = when (entry.destination) {
        GameDestination.SOLITAIRE -> tileFeltBackground(appSettings.solitaireTableFelt)
        GameDestination.FREECELL -> tileFeltBackground(appSettings.freecellTableFelt)
        GameDestination.SPIDER_SOLITAIRE -> tileFeltBackground(appSettings.spiderTableFelt)
        else -> TileSlateBackground
    }
    CompositionLocalProvider(LocalIsDarkTheme provides true) {
        BoxWithConstraints(
            modifier = modifier
                .background(tileBackground)
                .semantics { contentDescription = "${entry.title} preview" },
            contentAlignment = Alignment.Center
        ) {
            val tileW = maxWidth
            val tileH = maxHeight

            when (entry.destination) {
                GameDestination.MINESWEEPER -> MinesweeperTilePreview(tileH = tileH)
                GameDestination.SOLITAIRE -> SolitaireTilePreview(
                    tileW = tileW,
                    tileH = tileH,
                    cardBackTheme = appSettings.solitaireCardBackTheme
                )
                GameDestination.FREECELL -> FreeCellTilePreview(tileH = tileH)
                GameDestination.SPIDER_SOLITAIRE -> SpiderTilePreview(
                    tileW = tileW,
                    tileH = tileH,
                    cardBackTheme = appSettings.spiderCardBackTheme
                )
                GameDestination.SUDOKU -> SudokuTilePreview(tileH = tileH)
                GameDestination.WORD_GUESS -> WordGuessTilePreview(tileH = tileH)
                GameDestination.WORD_CONNECT -> WordConnectTilePreview(tileW = tileW, tileH = tileH)
                GameDestination.NONOGRAM -> NonogramTilePreview(tileH = tileH)
            }
        }
    }
}

@Composable
private fun SolitaireTilePreview(
    tileW: Dp,
    tileH: Dp,
    cardBackTheme: CardBackTheme = CardBackTheme.BLUE
) {
    val cardH = tileH * 0.62f
    val cardW = cardH * 0.70f
    val corner = (cardW * 0.10f).coerceIn(2.dp, 5.dp)
    val gap = tileW * 0.055f

    Row(
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayingCardView(
            card = PlayingCard(Suit.SPADES, Rank.ACE, isFaceUp = true),
            cornerRadius = corner,
            cardWidth = cardW,
            cardHeight = cardH
        )
        PlayingCardView(
            card = PlayingCard(Suit.HEARTS, Rank.ACE, isFaceUp = true),
            cornerRadius = corner,
            cardWidth = cardW,
            cardHeight = cardH
        )
        PlayingCardView(
            card = PlayingCard(Suit.SPADES, Rank.ACE, isFaceUp = false),
            cardBackTheme = cardBackTheme,
            cornerRadius = corner,
            cardWidth = cardW,
            cardHeight = cardH
        )
    }
}

@Composable
private fun FreeCellTilePreview(tileH: Dp) {
    val cardH = tileH * 0.42f
    val cardW = cardH * 0.70f
    val corner = (cardW * 0.11f).coerceIn(2.dp, 4.5.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(tileH * 0.06f)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(cardW * 0.22f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmptyCardSlot(
                label = "",
                cornerRadius = corner,
                modifier = Modifier.width(cardW)
            )
            EmptyCardSlot(
                label = "",
                cornerRadius = corner,
                modifier = Modifier.width(cardW)
            )
        }

        Box(
            modifier = Modifier
                .width(cardW * 1.65f)
                .height(cardH * 1.08f)
        ) {
            PlayingCardView(
                card = PlayingCard(Suit.DIAMONDS, Rank.SEVEN, isFaceUp = true),
                cornerRadius = corner,
                cardWidth = cardW,
                cardHeight = cardH,
                modifier = Modifier.align(Alignment.TopStart)
            )
            PlayingCardView(
                card = PlayingCard(Suit.CLUBS, Rank.SIX, isFaceUp = true),
                cornerRadius = corner,
                cardWidth = cardW,
                cardHeight = cardH,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}

@Composable
private fun SpiderTilePreview(
    tileW: Dp,
    tileH: Dp,
    cardBackTheme: CardBackTheme = CardBackTheme.PURPLE
) {
    val cardH = tileH * 0.43f
    val cardW = cardH * 0.70f
    val corner = (cardW * 0.11f).coerceIn(2.dp, 4.5.dp)
    val stepY = cardH * 0.30f

    Row(
        horizontalArrangement = Arrangement.spacedBy(tileW * 0.055f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayingCardView(
            card = PlayingCard(Suit.SPADES, Rank.ACE, isFaceUp = false),
            cardBackTheme = cardBackTheme,
            cornerRadius = corner,
            cardWidth = cardW,
            cardHeight = cardH
        )

        Box(
            modifier = Modifier
                .width(cardW)
                .height(cardH + stepY * 2)
        ) {
            PlayingCardView(
                card = PlayingCard(Suit.SPADES, Rank.KING, isFaceUp = true),
                cornerRadius = corner,
                cardWidth = cardW,
                cardHeight = cardH,
                modifier = Modifier.offset(y = 0.dp)
            )
            PlayingCardView(
                card = PlayingCard(Suit.SPADES, Rank.QUEEN, isFaceUp = true),
                cornerRadius = corner,
                cardWidth = cardW,
                cardHeight = cardH,
                modifier = Modifier.offset(y = stepY)
            )
            PlayingCardView(
                card = PlayingCard(Suit.SPADES, Rank.JACK, isFaceUp = true),
                cornerRadius = corner,
                cardWidth = cardW,
                cardHeight = cardH,
                modifier = Modifier.offset(y = stepY * 2)
            )
        }

        EmptyCardSlot(
            label = "♠",
            cornerRadius = corner,
            modifier = Modifier
                .width(cardW)
                .height(cardH)
        )
    }
}

private enum class MinePreviewCell {
    HIDDEN,
    EMPTY,
    ONE,
    TWO,
    FLAG
}

@Composable
private fun MinesweeperTilePreview(tileH: Dp) {
    val cellSize = tileH * 0.24f
    val gridBorderColor = Color(0xFF1E293B)
    val density = LocalDensity.current
    val digitSp = with(density) { (cellSize * 0.58f).toSp() }

    val grid = listOf(
        listOf(MinePreviewCell.HIDDEN, MinePreviewCell.ONE, MinePreviewCell.EMPTY, MinePreviewCell.ONE, MinePreviewCell.HIDDEN),
        listOf(MinePreviewCell.HIDDEN, MinePreviewCell.TWO, MinePreviewCell.ONE, MinePreviewCell.TWO, MinePreviewCell.FLAG),
        listOf(MinePreviewCell.EMPTY, MinePreviewCell.ONE, MinePreviewCell.FLAG, MinePreviewCell.TWO, MinePreviewCell.HIDDEN)
    )

    Column(
        modifier = Modifier
            .border(1.dp, gridBorderColor, RectangleShape)
            .background(Color(0xFF0F172A))
    ) {
        grid.forEach { row ->
            Row {
                row.forEach { cell ->
                    val isCovered = cell == MinePreviewCell.HIDDEN || cell == MinePreviewCell.FLAG
                    Box(
                        modifier = Modifier
                            .size(cellSize)
                            .background(if (isCovered) Color(0xFF334155) else Color(0xFF1E293B))
                            .border(0.5.dp, gridBorderColor, RectangleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        when (cell) {
                            MinePreviewCell.ONE -> Text(
                                text = "1",
                                style = centeredTileTextStyle(digitSp, FontFamily.SansSerif, FontWeight.Bold),
                                color = Color(0xFF60A5FA)
                            )
                            MinePreviewCell.TWO -> Text(
                                text = "2",
                                style = centeredTileTextStyle(digitSp, FontFamily.SansSerif, FontWeight.Bold),
                                color = Color(0xFF4ADE80)
                            )
                            MinePreviewCell.FLAG -> MinesweeperFlagIcon(
                                modifier = Modifier.size(cellSize * 0.62f)
                            )
                            MinePreviewCell.HIDDEN,
                            MinePreviewCell.EMPTY -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SudokuTilePreview(tileH: Dp) {
    val gridSize = tileH * 0.76f
    val corner = (gridSize * 0.10f).coerceAtLeast(3.dp)
    val density = LocalDensity.current
    val digitSp = with(density) { (gridSize * 0.18f).toSp() }

    val digits = listOf(
        listOf("5", "", "3"),
        listOf("", "9", "7"),
        listOf("8", "", "2")
    )

    Column(
        modifier = Modifier
            .size(gridSize)
            .clip(RoundedCornerShape(corner))
            .background(Color(0xFF1E293B))
            .border(1.5.dp, Color(0xFF94A3B8), RoundedCornerShape(corner))
    ) {
        for (r in 0 until 3) {
            Row(modifier = Modifier.weight(1f)) {
                for (c in 0 until 3) {
                    val isSelected = r == 1 && c == 1
                    val isPeer = r == 1 || c == 1
                    val isUserEntry = (r == 0 && c == 2) || (r == 2 && c == 2)
                    val cellBg = when {
                        isSelected -> Color(0xFF1D4ED8).copy(alpha = 0.45f)
                        isPeer -> Color(0xFF283548)
                        else -> Color(0xFF1E293B)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(cellBg)
                            .border(0.6.dp, Color(0xFF475569)),
                        contentAlignment = Alignment.Center
                    ) {
                        val value = digits[r][c]
                        if (value.isNotEmpty()) {
                            Text(
                                text = value,
                                style = centeredTileTextStyle(digitSp, FontFamily.SansSerif, FontWeight.Bold),
                                color = if (isUserEntry) Color(0xFF60A5FA) else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class GuessTileState {
    ABSENT,
    PRESENT,
    CORRECT
}

@Composable
private fun WordGuessTilePreview(tileH: Dp) {
    val tileSize = tileH * 0.21f
    val gap = (tileSize * 0.16f).coerceAtLeast(1.dp)
    val corner = (tileSize * 0.20f).coerceAtLeast(2.dp)
    val density = LocalDensity.current
    val letterSp = with(density) { (tileSize * 0.54f).toSp() }

    val rows = listOf(
        listOf(
            'S' to GuessTileState.ABSENT,
            'T' to GuessTileState.PRESENT,
            'A' to GuessTileState.ABSENT,
            'R' to GuessTileState.PRESENT,
            'T' to GuessTileState.ABSENT
        ),
        listOf(
            'B' to GuessTileState.ABSENT,
            'R' to GuessTileState.CORRECT,
            'A' to GuessTileState.PRESENT,
            'I' to GuessTileState.ABSENT,
            'N' to GuessTileState.ABSENT
        ),
        listOf(
            'G' to GuessTileState.CORRECT,
            'R' to GuessTileState.CORRECT,
            'E' to GuessTileState.CORRECT,
            'A' to GuessTileState.CORRECT,
            'T' to GuessTileState.CORRECT
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { (ch, state) ->
                    val bg = when (state) {
                        GuessTileState.ABSENT -> Color(0xFF334155)
                        GuessTileState.PRESENT -> Color(0xFFCA8A04)
                        GuessTileState.CORRECT -> Color(0xFF16A34A)
                    }
                    Box(
                        modifier = Modifier
                            .size(tileSize)
                            .clip(RoundedCornerShape(corner))
                            .background(bg)
                            .border(0.6.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(corner)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ch.toString(),
                            style = centeredTileTextStyle(letterSp, OutfitFontFamily, FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WordConnectTilePreview(tileW: Dp, tileH: Dp) {
    val density = LocalDensity.current
    val cellSize = tileH * 0.18f
    val gap = (cellSize * 0.14f).coerceAtLeast(1.dp)
    val corner = (cellSize * 0.22f).coerceAtLeast(2.dp)
    val letterSp = with(density) { (cellSize * 0.56f).toSp() }
    val wheelSize = tileH * 0.62f
    val wheelLetterSp = with(density) { (wheelSize * 0.18f).toSp() }

    Row(
        horizontalArrangement = Arrangement.spacedBy(tileW * 0.06f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Mini intersecting crossword using only wheel letters (P, L, A, Y): P L A Y + L A P
        val crossRows: List<List<Char?>> = listOf(
            listOf('P', 'L', 'A', 'Y'),
            listOf(null, 'A', null, null),
            listOf(null, 'P', null, null)
        )
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            crossRows.forEachIndexed { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { ch ->
                        if (ch == null) {
                            Spacer(modifier = Modifier.size(cellSize))
                        } else {
                            val isFilled = r == 0 || r == 1
                            Box(
                                modifier = Modifier
                                    .size(cellSize)
                                    .clip(RoundedCornerShape(corner))
                                    .background(if (isFilled) Color(0xFF0284C7) else Color(0xFF1E293B))
                                    .border(
                                        0.8.dp,
                                        if (isFilled) Color(0xFF38BDF8) else Color(0xFF334155),
                                        RoundedCornerShape(corner)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isFilled) ch.toString() else "",
                                    style = centeredTileTextStyle(letterSp, OutfitFontFamily, FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // Letter wheel matching WordConnectScreen CircularLetterWheel
        val nodeSize = wheelSize * 0.30f
        Box(
            modifier = Modifier
                .size(wheelSize)
                .clip(CircleShape)
                .background(Color(0xFF1E293B).copy(alpha = 0.92f))
                .border(1.5.dp, Color(0xFF334155), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = (size.width * 0.085f).coerceAtLeast(1.2.dp.toPx())
                val top = Offset(size.width * 0.50f, size.height * 0.24f)
                val right = Offset(size.width * 0.76f, size.height * 0.50f)
                val bottom = Offset(size.width * 0.50f, size.height * 0.76f)
                val left = Offset(size.width * 0.24f, size.height * 0.50f)
                val pathColor = Color(0xFF0284C7).copy(alpha = 0.72f)
                drawLine(pathColor, left, top, strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(pathColor, top, right, strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(pathColor, right, bottom, strokeWidth = stroke, cap = StrokeCap.Round)
            }

            val wheelLetters = listOf(
                Triple(Alignment.TopCenter, "L", true),
                Triple(Alignment.CenterEnd, "A", true),
                Triple(Alignment.BottomCenter, "Y", true),
                Triple(Alignment.CenterStart, "P", true)
            )
            wheelLetters.forEach { (align, letter, active) ->
                Box(
                    modifier = Modifier
                        .align(align)
                        .padding((wheelSize * 0.08f).coerceAtLeast(1.dp))
                        .size(nodeSize)
                        .clip(CircleShape)
                        .background(if (active) Color(0xFF0284C7) else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter,
                        style = centeredTileTextStyle(wheelLetterSp, OutfitFontFamily, FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun NonogramTilePreview(tileH: Dp) {
    val cellSize = tileH * 0.124f
    val colGutterH = cellSize * 1.15f
    val rowGutterW = cellSize * 2.15f
    val density = LocalDensity.current
    val clueSp = with(density) { (cellSize * 0.56f).toSp() }

    val rowClues = listOf("1 1", "5", "5", "3", "1")
    val colClues = listOf("2", "4", "4", "4", "2")
    val pattern = listOf(
        listOf(0, 1, 0, 1, 0),
        listOf(1, 1, 1, 1, 1),
        listOf(1, 1, 1, 1, 1),
        listOf(0, 1, 1, 1, 0),
        listOf(2, 0, 1, 0, 2) // 2 = crossed cell
    )
    val minorLineColor = Color(0xFF334155)
    val majorLineColor = Color(0xFF94A3B8)

    Column(
        horizontalAlignment = Alignment.End
    ) {
        // Top column clues matching NonogramBoardView
        Row(
            modifier = Modifier
                .border(0.8.dp, minorLineColor, RectangleShape)
                .background(Color(0xFF172133))
        ) {
            colClues.forEachIndexed { idx, clue ->
                Box(
                    modifier = Modifier
                        .size(width = cellSize, height = colGutterH)
                        .background(if (idx % 2 == 1) Color(0xFF1E293B) else Color(0xFF172133)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = clue,
                        style = centeredTileTextStyle(clueSp, JetBrainsMonoFontFamily, FontWeight.Bold),
                        color = Color(0xFFF8FAFC),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(1.dp))

        Row(verticalAlignment = Alignment.Top) {
            // Row clues column
            Column(
                modifier = Modifier
                    .border(0.8.dp, minorLineColor, RectangleShape)
                    .background(Color(0xFF172133))
            ) {
                rowClues.forEachIndexed { r, clue ->
                    Box(
                        modifier = Modifier
                            .size(width = rowGutterW, height = cellSize)
                            .background(if (r % 2 == 1) Color(0xFF1E293B) else Color(0xFF172133))
                            .padding(end = (cellSize * 0.22f).coerceAtLeast(1.5.dp)),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = clue,
                            style = centeredTileTextStyle(
                                clueSp,
                                JetBrainsMonoFontFamily,
                                FontWeight.Bold,
                                textAlign = TextAlign.End
                            ),
                            color = Color(0xFFF8FAFC),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(1.dp))

            // 5x5 Nonogram board matching NonogramBoardView Canvas style
            Box(
                modifier = Modifier
                    .size(cellSize * 5)
                    .background(Color(0xFF1E293B))
                    .border(1.5.dp, majorLineColor, RectangleShape)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cellPx = size.width / 5f
                    val fillInset = (cellPx * 0.06f).coerceAtLeast(0.6.dp.toPx())
                    val crossInset = cellPx * 0.28f
                    val crossStroke = (cellPx * 0.11f).coerceIn(1.dp.toPx(), 2.2.dp.toPx())

                    for (r in 0 until 5) {
                        for (c in 0 until 5) {
                            val left = c * cellPx
                            val top = r * cellPx
                            when (pattern[r][c]) {
                                1 -> drawRect(
                                    color = Color(0xFF10B981),
                                    topLeft = Offset(left + fillInset, top + fillInset),
                                    size = Size(cellPx - fillInset * 2f, cellPx - fillInset * 2f)
                                )
                                2 -> {
                                    drawLine(
                                        color = Color(0xFF64748B),
                                        start = Offset(left + crossInset, top + crossInset),
                                        end = Offset(left + cellPx - crossInset, top + cellPx - crossInset),
                                        strokeWidth = crossStroke,
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = Color(0xFF64748B),
                                        start = Offset(left + cellPx - crossInset, top + crossInset),
                                        end = Offset(left + crossInset, top + cellPx - crossInset),
                                        strokeWidth = crossStroke,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }

                    val minorStroke = 0.7.dp.toPx()
                    for (i in 1 until 5) {
                        val pos = i * cellPx
                        drawLine(
                            color = minorLineColor,
                            start = Offset(pos, 0f),
                            end = Offset(pos, size.height),
                            strokeWidth = minorStroke
                        )
                        drawLine(
                            color = minorLineColor,
                            start = Offset(0f, pos),
                            end = Offset(size.width, pos),
                            strokeWidth = minorStroke
                        )
                    }
                }
            }
        }
    }
}
