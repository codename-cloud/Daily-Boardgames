package com.example.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.cards.EmptyCardSlot
import com.example.cards.CardBackTheme
import com.example.cards.PlayingCard
import com.example.cards.PlayingCardView
import com.example.cards.Rank
import com.example.cards.Suit
import com.example.minesweeper.model.InteractionMode
import com.example.minesweeper.ui.components.MinesweeperModeTogglePill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme

@Composable
internal fun TutorialIllustration(
    visualType: TutorialVisualType,
    isOledMode: Boolean,
    accent: Color
) {
    val isDark = LocalIsDarkTheme.current
    when (visualType) {
        TutorialVisualType.MINE_UNCOVER -> MiniMinesGrid(
            cells = listOf(
                listOf(MiniMineCell.COVERED, MiniMineCell.NUMBER_1, MiniMineCell.REVEALED_EMPTY),
                listOf(MiniMineCell.COVERED, MiniMineCell.NUMBER_2, MiniMineCell.REVEALED_EMPTY),
                listOf(MiniMineCell.COVERED, MiniMineCell.NUMBER_1, MiniMineCell.REVEALED_EMPTY)
            ),
            highlightCenter = true,
            isOledMode = isOledMode,
            isDark = isDark
        )

        TutorialVisualType.MINE_NUMBERS -> MiniMinesGrid(
            cells = listOf(
                listOf(MiniMineCell.FLAG, MiniMineCell.COVERED, MiniMineCell.COVERED),
                listOf(MiniMineCell.COVERED, MiniMineCell.NUMBER_1, MiniMineCell.COVERED),
                listOf(MiniMineCell.COVERED, MiniMineCell.COVERED, MiniMineCell.COVERED)
            ),
            highlightCenter = true,
            highlightNeighbors = true,
            isOledMode = isOledMode,
            isDark = isDark
        )

        TutorialVisualType.MINE_FLAG -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MinesweeperModeTogglePill(
                currentMode = InteractionMode.FLAG,
                isOledMode = isOledMode
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniMineTile(
                    cell = MiniMineCell.COVERED,
                    isOledMode = isOledMode,
                    isDark = isDark,
                    standalone = true
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                MiniMineTile(
                    cell = MiniMineCell.FLAG,
                    isOledMode = isOledMode,
                    isDark = isDark,
                    standalone = true
                )
            }
        }

        TutorialVisualType.MINE_CHORD -> Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniMinesGrid(
                cells = listOf(
                    listOf(MiniMineCell.FLAG, MiniMineCell.COVERED, MiniMineCell.COVERED),
                    listOf(MiniMineCell.COVERED, MiniMineCell.NUMBER_2, MiniMineCell.FLAG),
                    listOf(MiniMineCell.COVERED, MiniMineCell.COVERED, MiniMineCell.COVERED)
                ),
                cellSize = 24.dp,
                highlightCenter = true,
                isOledMode = isOledMode,
                isDark = isDark
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            MiniMinesGrid(
                cells = listOf(
                    listOf(MiniMineCell.FLAG, MiniMineCell.NUMBER_2, MiniMineCell.NUMBER_1),
                    listOf(MiniMineCell.NUMBER_1, MiniMineCell.NUMBER_2, MiniMineCell.FLAG),
                    listOf(MiniMineCell.REVEALED_EMPTY, MiniMineCell.NUMBER_1, MiniMineCell.NUMBER_1)
                ),
                cellSize = 24.dp,
                highlightCenter = true,
                isOledMode = isOledMode,
                isDark = isDark
            )
        }

        TutorialVisualType.SOL_FOUNDATIONS -> Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayingCardView(
                card = PlayingCard(Suit.SPADES, Rank.ACE),
                modifier = Modifier.width(42.dp)
            )
            PlayingCardView(
                card = PlayingCard(Suit.HEARTS, Rank.TWO),
                modifier = Modifier.width(42.dp)
            )
            EmptyCardSlot(
                label = "A",
                isOledMode = isOledMode,
                modifier = Modifier.width(42.dp)
            )
            EmptyCardSlot(
                label = "A",
                isOledMode = isOledMode,
                modifier = Modifier.width(42.dp)
            )
        }

        TutorialVisualType.SOL_CASCADE -> Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.height(92.dp)) {
                PlayingCardView(
                    card = PlayingCard(Suit.SPADES, Rank.SEVEN),
                    modifier = Modifier.width(44.dp)
                )
                PlayingCardView(
                    card = PlayingCard(Suit.HEARTS, Rank.SIX),
                    modifier = Modifier
                        .padding(top = 18.dp)
                        .width(44.dp)
                )
                PlayingCardView(
                    card = PlayingCard(Suit.CLUBS, Rank.FIVE),
                    modifier = Modifier
                        .padding(top = 36.dp)
                        .width(44.dp)
                )
            }
            EmptyCardSlot(
                label = "K",
                isOledMode = isOledMode,
                modifier = Modifier.width(44.dp)
            )
        }

        TutorialVisualType.SOL_STOCK -> Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayingCardView(
                card = PlayingCard(Suit.SPADES, Rank.ACE, isFaceUp = false),
                cardBackTheme = CardBackTheme.BLUE,
                modifier = Modifier.width(44.dp)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Box(modifier = Modifier.width(68.dp)) {
                PlayingCardView(
                    card = PlayingCard(Suit.DIAMONDS, Rank.FOUR),
                    modifier = Modifier.width(44.dp)
                )
                PlayingCardView(
                    card = PlayingCard(Suit.CLUBS, Rank.NINE),
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .width(44.dp)
                )
                PlayingCardView(
                    card = PlayingCard(Suit.HEARTS, Rank.QUEEN),
                    modifier = Modifier
                        .padding(start = 24.dp)
                        .width(44.dp)
                )
            }
        }

        TutorialVisualType.SOL_CONTROLS,
        TutorialVisualType.FC_CONTROLS,
        TutorialVisualType.SPIDER_CONTROLS -> Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (visualType == TutorialVisualType.SOL_CONTROLS || visualType == TutorialVisualType.SPIDER_CONTROLS) {
                ArcadePillButton(
                    label = stringResource(R.string.action_auto_finish),
                    selected = true,
                    isOledMode = isOledMode,
                    accentColor = Color(0xFF16A34A),
                    onClick = {}
                )
            }
            GameResetButton(
                status = GameStatus.RUNNING,
                isOledMode = isOledMode,
                onClick = {}
            )
            ArcadePillButton(label = stringResource(R.string.action_undo), selected = false, isOledMode = isOledMode, onClick = {})
        }

        TutorialVisualType.FC_TOP_CELLS -> Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmptyCardSlot(label = "FC", isOledMode = isOledMode, modifier = Modifier.width(38.dp))
            PlayingCardView(
                card = PlayingCard(Suit.DIAMONDS, Rank.KING),
                modifier = Modifier.width(38.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            PlayingCardView(
                card = PlayingCard(Suit.HEARTS, Rank.ACE),
                modifier = Modifier.width(38.dp)
            )
            EmptyCardSlot(label = "A", isOledMode = isOledMode, modifier = Modifier.width(38.dp))
        }

        TutorialVisualType.FC_SUPERMOVE -> Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.height(92.dp)) {
                PlayingCardView(
                    card = PlayingCard(Suit.SPADES, Rank.NINE),
                    isSelected = true,
                    modifier = Modifier.width(44.dp)
                )
                PlayingCardView(
                    card = PlayingCard(Suit.DIAMONDS, Rank.EIGHT),
                    isSelected = true,
                    modifier = Modifier
                        .padding(top = 18.dp)
                        .width(44.dp)
                )
                PlayingCardView(
                    card = PlayingCard(Suit.CLUBS, Rank.SEVEN),
                    isSelected = true,
                    modifier = Modifier
                        .padding(top = 36.dp)
                        .width(44.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            PlayingCardView(
                card = PlayingCard(Suit.HEARTS, Rank.TEN),
                modifier = Modifier.width(44.dp)
            )
        }

        TutorialVisualType.FC_SPACE -> Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmptyCardSlot(label = "FC", isOledMode = isOledMode, isHighlighted = true, modifier = Modifier.width(42.dp))
            EmptyCardSlot(label = "FC", isOledMode = isOledMode, isHighlighted = true, modifier = Modifier.width(42.dp))
            EmptyCardSlot(label = "FC", isOledMode = isOledMode, modifier = Modifier.width(42.dp))
            EmptyCardSlot(label = "FC", isOledMode = isOledMode, modifier = Modifier.width(42.dp))
        }

        TutorialVisualType.SPIDER_RUNS -> Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayingCardView(card = PlayingCard(Suit.SPADES, Rank.KING), modifier = Modifier.width(34.dp))
            PlayingCardView(card = PlayingCard(Suit.SPADES, Rank.QUEEN), modifier = Modifier.width(34.dp))
            PlayingCardView(card = PlayingCard(Suit.SPADES, Rank.JACK), modifier = Modifier.width(34.dp))
            Text("…", color = accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            PlayingCardView(card = PlayingCard(Suit.SPADES, Rank.ACE), modifier = Modifier.width(34.dp))
        }

        TutorialVisualType.SPIDER_STACK -> Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.height(78.dp)) {
                PlayingCardView(
                    card = PlayingCard(Suit.HEARTS, Rank.SEVEN),
                    isSelected = true,
                    modifier = Modifier.width(42.dp)
                )
                PlayingCardView(
                    card = PlayingCard(Suit.HEARTS, Rank.SIX),
                    isSelected = true,
                    modifier = Modifier
                        .padding(top = 18.dp)
                        .width(42.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            PlayingCardView(
                card = PlayingCard(Suit.SPADES, Rank.EIGHT),
                modifier = Modifier.width(42.dp)
            )
        }

        TutorialVisualType.SPIDER_STOCK -> Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayingCardView(
                card = PlayingCard(Suit.SPADES, Rank.ACE, isFaceUp = false),
                cardBackTheme = CardBackTheme.PURPLE,
                modifier = Modifier.width(42.dp)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                PlayingCardView(card = PlayingCard(Suit.SPADES, Rank.NINE), modifier = Modifier.width(34.dp))
                PlayingCardView(card = PlayingCard(Suit.SPADES, Rank.FOUR), modifier = Modifier.width(34.dp))
                PlayingCardView(card = PlayingCard(Suit.HEARTS, Rank.JACK), modifier = Modifier.width(34.dp))
            }
        }

        TutorialVisualType.SPIDER_MODES -> Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArcadePillButton(label = stringResource(R.string.tutorial_spider_1_suit), selected = true, isOledMode = isOledMode, accentColor = accent, onClick = {})
            ArcadePillButton(label = stringResource(R.string.tutorial_spider_2_suits), selected = false, isOledMode = isOledMode, onClick = {})
            ArcadePillButton(label = stringResource(R.string.tutorial_spider_4_suits), selected = false, isOledMode = isOledMode, onClick = {})
        }

        TutorialVisualType.SUDOKU_GRID -> MiniSudokuBox(
            values = listOf(
                listOf("5", "3", ""),
                listOf("6", "", "9"),
                listOf("", "8", "1")
            ),
            selectedCoord = 1 to 1,
            highlightBox = false,
            isOledMode = isOledMode,
            isDark = isDark
        )

        TutorialVisualType.SUDOKU_PEERS -> MiniSudokuBox(
            values = listOf(
                listOf("4", "7", "2"),
                listOf("1", "5", "8"),
                listOf("9", "6", "3")
            ),
            selectedCoord = 1 to 1,
            highlightBox = true,
            isOledMode = isOledMode,
            isDark = isDark
        )

        TutorialVisualType.SUDOKU_NOTES -> {
            val cellBg = if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)
            val cellBorder = if (isDark) Color(0xFF94A3B8) else Color(0xFF334155)
            val noteColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(cellBg)
                    .border(2.dp, cellBorder, RoundedCornerShape(6.dp))
                    .padding(4.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val notes = setOf(2, 4, 7)
                    for (r in 0 until 3) {
                        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            for (c in 0 until 3) {
                                val d = r * 3 + c + 1
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (d in notes) {
                                        Text(
                                            text = d.toString(),
                                            color = noteColor,
                                            fontSize = 11.sp,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        TutorialVisualType.SUDOKU_TOOLS -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val effectiveOled = isDark && isOledMode
            val keyBg = when {
                effectiveOled -> Color(0xFF1D222B)
                isDark -> Color(0xFF1E293B)
                else -> Color.White
            }
            val keyBorder = when {
                effectiveOled -> Color(0xFF334155)
                isDark -> Color(0xFF475569)
                else -> Color(0xFF94A3B8)
            }
            val keyTextColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("1", "2", "3", "4").forEach { digit ->
                    Box(
                        modifier = Modifier
                            .size(width = 34.dp, height = 34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(keyBg)
                            .border(1.dp, keyBorder, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = digit,
                            color = keyTextColor,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ArcadePillButton(label = stringResource(R.string.action_undo), selected = false, isOledMode = isOledMode, onClick = {})
                ArcadePillButton(label = stringResource(R.string.action_erase), selected = false, isOledMode = isOledMode, onClick = {})
                ArcadePillButton(label = stringResource(R.string.tutorial_sudoku_notes_on), selected = true, isOledMode = isOledMode, onClick = {})
            }
        }

        else -> WordAndNonogramTutorialIllustration(
            visualType = visualType,
            isOledMode = isOledMode,
            isDark = isDark,
            accent = accent
        )
    }
}
