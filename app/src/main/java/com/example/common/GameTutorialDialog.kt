package com.example.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cards.EmptyCardSlot
import com.example.cards.CardBackTheme
import com.example.cards.PlayingCard
import com.example.cards.PlayingCardView
import com.example.cards.Rank
import com.example.cards.Suit
import com.example.home.GameDestination
import com.example.minesweeper.model.InteractionMode
import com.example.minesweeper.ui.components.MinesweeperFlagIcon
import com.example.minesweeper.ui.components.MinesweeperModeTogglePill
import com.example.nonogram.NonogramCrossIcon
import com.example.nonogram.NonogramFillIcon
import com.example.nonogram.NonogramSecondaryActionButton
import com.example.nonogram.NonogramToolToggleButton
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily

data class TutorialStep(
    val title: String,
    val description: String,
    val visualType: TutorialVisualType
)

enum class TutorialVisualType {
    MINE_UNCOVER,
    MINE_NUMBERS,
    MINE_FLAG,
    MINE_CHORD,
    SOL_FOUNDATIONS,
    SOL_CASCADE,
    SOL_STOCK,
    SOL_CONTROLS,
    FC_TOP_CELLS,
    FC_SUPERMOVE,
    FC_SPACE,
    FC_CONTROLS,
    SPIDER_RUNS,
    SPIDER_STACK,
    SPIDER_STOCK,
    SPIDER_MODES,
    SUDOKU_GRID,
    SUDOKU_PEERS,
    SUDOKU_NOTES,
    SUDOKU_TOOLS,
    WORD_GUESS_GRID,
    WORD_GUESS_GREEN,
    WORD_GUESS_YELLOW,
    WORD_GUESS_KEYBOARD,
    WORD_GUESS_HURDLE,
    WC_WHEEL,
    WC_CROSSWORD,
    WC_BONUS,
    WC_HINTS,
    NONOGRAM_CLUES,
    NONOGRAM_GAP,
    NONOGRAM_CROSS,
    NONOGRAM_SIZES,
    NONOGRAM_ZOOM_PAN
}

internal fun tutorialStepsFor(game: GameDestination): List<TutorialStep> = when (game) {
    GameDestination.MINESWEEPER -> listOf(
        TutorialStep(
            title = "Uncover Safe Tiles",
            description = "Tap any covered square to reveal it. Clear all safe squares without hitting a mine to win—your first tap is always safe!",
            visualType = TutorialVisualType.MINE_UNCOVER
        ),
        TutorialStep(
            title = "Read the Numbers",
            description = "Every revealed number tells you how many mines are hidden in the 8 surrounding squares (including diagonals).",
            visualType = TutorialVisualType.MINE_NUMBERS
        ),
        TutorialStep(
            title = "Mark Mines with Flags",
            description = "Switch to FLAG mode—or long-press any covered square in DIG mode—to plant a flag on a suspected mine.",
            visualType = TutorialVisualType.MINE_FLAG
        ),
        TutorialStep(
            title = "Chord & Guess-Free Play",
            description = "Once a number's mines are flagged, tap the number to clear its remaining safe neighbors automatically. Every board is solvable with pure logic!",
            visualType = TutorialVisualType.MINE_CHORD
        )
    )

    GameDestination.SOLITAIRE -> listOf(
        TutorialStep(
            title = "Build the 4 Foundations",
            description = "Move all 52 cards into the 4 top-right Ace piles by suit, stacking upward from Ace (A) through King (K).",
            visualType = TutorialVisualType.SOL_FOUNDATIONS
        ),
        TutorialStep(
            title = "Stack Alternating Colors",
            description = "On the 7 tableau columns, build descending sequences alternating red and black (e.g., 7♠ → 6♥ → 5♣). Only Kings can fill empty columns.",
            visualType = TutorialVisualType.SOL_CASCADE
        ),
        TutorialStep(
            title = "Draw from the Stock",
            description = "Tap the top-left Stock pile to flip cards into the Waste pile. You can switch between Draw 1 and Draw 3 anytime in Game Settings.",
            visualType = TutorialVisualType.SOL_STOCK
        ),
        TutorialStep(
            title = "Smart Moves & Auto-Finish",
            description = "Tap a card to select it, then tap a destination—or tap Auto once all cards are face up to finish cleanly. Undo and Replay are always ready.",
            visualType = TutorialVisualType.SOL_CONTROLS
        )
    )

    GameDestination.FREECELL -> listOf(
        TutorialStep(
            title = "4 Free Cells & 4 Foundations",
            description = "Every card starts face up! Use the 4 top-left Free Cells (FC) to park 1 card each while building the 4 top-right Foundations from Ace to King.",
            visualType = TutorialVisualType.FC_TOP_CELLS
        ),
        TutorialStep(
            title = "Cascades & Supermoves",
            description = "Build alternating red/black descending runs on the 8 columns. You can move an ordered stack at once when you have enough open Free Cells or empty columns.",
            visualType = TutorialVisualType.FC_SUPERMOVE
        ),
        TutorialStep(
            title = "Keep Free Cells Open",
            description = "Empty Free Cells and empty columns multiply your mobility. Safe cards can automatically fly to Foundations—toggle Auto-Move in Game Settings.",
            visualType = TutorialVisualType.FC_SPACE
        ),
        TutorialStep(
            title = "Undo & Replay",
            description = "Stuck on a tricky deal? Use Undo to rewind moves or Replay to restart the exact numbered deal.",
            visualType = TutorialVisualType.FC_CONTROLS
        )
    )

    GameDestination.SPIDER_SOLITAIRE -> listOf(
        TutorialStep(
            title = "Complete 8 Full Suit Runs",
            description = "Build 8 complete descending sequences from King (K) down to Ace (A) in the same suit. Completed runs clear automatically to the top!",
            visualType = TutorialVisualType.SPIDER_RUNS
        ),
        TutorialStep(
            title = "Mix Suits, Move Same-Suit",
            description = "You can place any card on a rank 1 higher of any suit (e.g., 7♥ on 8♠), or move any card into an empty column—but only same-suit sequences slide together.",
            visualType = TutorialVisualType.SPIDER_STACK
        ),
        TutorialStep(
            title = "Deal 10 Cards from Stock",
            description = "Tap the top-right Stock pile to deal 1 face-up card onto all 10 columns. Make sure no column is empty before dealing!",
            visualType = TutorialVisualType.SPIDER_STOCK
        ),
        TutorialStep(
            title = "Choose 1, 2, or 4 Suits",
            description = "Start relaxed with 1 Suit (all Spades), or challenge yourself with 2 Suits or 4 Suits anytime in Game Settings.",
            visualType = TutorialVisualType.SPIDER_MODES
        )
    )

    GameDestination.SUDOKU -> listOf(
        TutorialStep(
            title = "Complete the 9×9 Grid",
            description = "Fill every empty cell with a digit from 1 to 9. Tap any cell on the board, then tap a number on the bottom keypad to place it.",
            visualType = TutorialVisualType.SUDOKU_GRID
        ),
        TutorialStep(
            title = "Row, Column & Box Rule",
            description = "Each digit 1–9 can appear only once in every row, every column, and every 3×3 outlined box. Selecting a cell highlights its peers.",
            visualType = TutorialVisualType.SUDOKU_PEERS
        ),
        TutorialStep(
            title = "Use Notes for Candidates",
            description = "Toggle the Notes button to pencil small candidate digits inside an empty cell while narrowing down the right number.",
            visualType = TutorialVisualType.SUDOKU_NOTES
        ),
        TutorialStep(
            title = "Tools, Mistakes & Difficulty",
            description = "Use Undo, Erase, or Notes anytime—and watch your mistakes, since 3 mistakes will clear and reset the board. Pick Easy to Expert in Game Settings.",
            visualType = TutorialVisualType.SUDOKU_TOOLS
        )
    )

    GameDestination.WORD_GUESS -> listOf(
        TutorialStep(
            title = "Guess the 5-Letter Word",
            description = "Type any valid 5-letter English word and press ENTER. You have 6 tries to uncover the secret mystery word.",
            visualType = TutorialVisualType.WORD_GUESS_GRID
        ),
        TutorialStep(
            title = "Green Means Exact Match",
            description = "A green tile means that letter is in the mystery word and in the exact right spot.",
            visualType = TutorialVisualType.WORD_GUESS_GREEN
        ),
        TutorialStep(
            title = "Yellow Means Wrong Spot",
            description = "A yellow tile means the letter is in the word, but in a different position. Gray means it isn't in the word at all.",
            visualType = TutorialVisualType.WORD_GUESS_YELLOW
        ),
        TutorialStep(
            title = "Track Hints & Game Modes",
            description = "The keyboard remembers every clue you've discovered. Switch between Standard, Hard, or Hurdle mode anytime in Game Settings.",
            visualType = TutorialVisualType.WORD_GUESS_KEYBOARD
        ),
        TutorialStep(
            title = "Hurdle Mode (5 Rounds)",
            description = "Solve 5 words in a row! Each solved word carries over as the opening guess for the next round—then Round 5 pre-fills all 4 prior answers, leaving just 2 tries for the finale.",
            visualType = TutorialVisualType.WORD_GUESS_HURDLE
        )
    )

    GameDestination.WORD_CONNECT -> listOf(
        TutorialStep(
            title = "Swipe or Tap Letters",
            description = "Drag across letters on the wheel and release to submit—or tap letters one by one, then tap the center ✓ button once you have 3 or more.",
            visualType = TutorialVisualType.WC_WHEEL
        ),
        TutorialStep(
            title = "Fill the Crossword Grid",
            description = "Each target word snaps into its intersecting row or column. Fill every square on the board to solve the puzzle!",
            visualType = TutorialVisualType.WC_CROSSWORD
        ),
        TutorialStep(
            title = "Find Bonus Words for Hints",
            description = "Valid extra words that aren't on the board go into your Bonus Words book. Every 3 bonus words earn +1 Hint!",
            visualType = TutorialVisualType.WC_BONUS
        ),
        TutorialStep(
            title = "Hints, Shuffle, Skip & Harder Wheels",
            description = "Use the Lightbulb for a hint, Shuffle to view new combinations, or Skip to jump to a new puzzle. Harder difficulties pack up to 8 letters!",
            visualType = TutorialVisualType.WC_HINTS
        )
    )

    GameDestination.NONOGRAM -> listOf(
        TutorialStep(
            title = "Read the Line Clues",
            description = "Each number tells you the length of a solid block of filled squares in that row or column. Tap squares to mark them—or enable Drag to Fill in Settings to paint across multiple squares in one stroke!",
            visualType = TutorialVisualType.NONOGRAM_CLUES
        ),
        TutorialStep(
            title = "Keep a Gap Between Blocks",
            description = "Multiple numbers (like 2  1) appear in order from left to right or top to bottom, with at least one empty square separating each block.",
            visualType = TutorialVisualType.NONOGRAM_GAP
        ),
        TutorialStep(
            title = "Mark & Toggle Squares",
            description = "Switch to Cross mode to mark squares you know stay empty. Tap any filled or crossed square again with its tool to remove it—completed clue numbers dim automatically!",
            visualType = TutorialVisualType.NONOGRAM_CROSS
        ),
        TutorialStep(
            title = "Grid Sizes & Mistake Check",
            description = "Pick 5×5, 10×10, or 15×15 grids in Game Settings. Every puzzle is 100% logic-solvable, and 3 mistakes will reset the board.",
            visualType = TutorialVisualType.NONOGRAM_SIZES
        ),
        TutorialStep(
            title = "Zoom & Pan Larger Grids",
            description = "Tap Zoom to cycle between 1×, 1.5×, and 2× for bigger squares. When zoomed in, pan on the grid (or with two fingers if Drag to Fill is enabled) or drag the clue bars—and tap the top-left zoom badge anytime to reset.",
            visualType = TutorialVisualType.NONOGRAM_ZOOM_PAN
        )
    )
}

internal fun gameTitleFor(game: GameDestination): String = when (game) {
    GameDestination.MINESWEEPER -> "Minesweeper"
    GameDestination.SOLITAIRE -> "Solitaire"
    GameDestination.FREECELL -> "FreeCell"
    GameDestination.SPIDER_SOLITAIRE -> "Spider Solitaire"
    GameDestination.SUDOKU -> "Sudoku"
    GameDestination.WORD_GUESS -> "Word Guess"
    GameDestination.WORD_CONNECT -> "Word Connect"
    GameDestination.NONOGRAM -> "Nonogram"
}

internal fun gameAccentFor(game: GameDestination): Color = when (game) {
    GameDestination.MINESWEEPER -> Color(0xFF2563EB)
    GameDestination.SOLITAIRE -> Color(0xFF16A34A)
    GameDestination.FREECELL -> Color(0xFF0D9488)
    GameDestination.SPIDER_SOLITAIRE -> Color(0xFF7C3AED)
    GameDestination.SUDOKU -> Color(0xFFD97706)
    GameDestination.WORD_GUESS -> Color(0xFFE11D48)
    GameDestination.WORD_CONNECT -> Color(0xFF0284C7)
    GameDestination.NONOGRAM -> Color(0xFF10B981)
}

@Composable
fun GameTutorialDialog(
    game: GameDestination,
    isOledMode: Boolean,
    onDismiss: () -> Unit
) {
    val steps = remember(game) { tutorialStepsFor(game) }
    var currentStepIndex by remember(game) { mutableIntStateOf(0) }
    val step = steps[currentStepIndex]
    val colors = rememberArcadeThemeColors(isOledMode)
    val effectiveOled = LocalIsDarkTheme.current && isOledMode
    val accent = gameAccentFor(game)
    val isLastStep = currentStepIndex == steps.lastIndex

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "${gameTitleFor(game)} Tutorial",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            lineHeight = 21.sp,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Step ${currentStepIndex + 1} of ${steps.size}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = colors.secondaryText
                        )
                    }
                }

                if (!isLastStep) {
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("tutorial_skip_button")
                    ) {
                        Text(
                            text = "Skip",
                            color = colors.secondaryText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("game_tutorial_dialog"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (effectiveOled) Color(0xFF07090D) else colors.screenBackground
                        )
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TutorialIllustration(
                        visualType = step.visualType,
                        isOledMode = effectiveOled,
                        accent = accent
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = step.title,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = colors.primaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = step.description,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Step progress dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.indices.forEach { idx ->
                        val active = idx == currentStepIndex
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(if (active) 20.dp else 7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (active) accent else colors.secondaryText.copy(alpha = 0.3f)
                                )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentStepIndex > 0) {
                    OutlinedButton(
                        onClick = { currentStepIndex-- },
                        modifier = Modifier.testTag("tutorial_back_button")
                    ) {
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        if (isLastStep) {
                            onDismiss()
                        } else {
                            currentStepIndex++
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.testTag(if (isLastStep) "tutorial_done_button" else "tutorial_next_button")
                ) {
                    Text(
                        text = if (isLastStep) "Start Playing" else "Next",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    )
}

@Composable
private fun TutorialIllustration(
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

        TutorialVisualType.SOL_CONTROLS, TutorialVisualType.FC_CONTROLS -> Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (visualType == TutorialVisualType.SOL_CONTROLS) {
                ArcadePillButton(
                    label = "Auto",
                    selected = true,
                    isOledMode = isOledMode,
                    accentColor = Color(0xFF16A34A),
                    onClick = {}
                )
            }
            ArcadePillButton(label = "Undo", selected = false, isOledMode = isOledMode, onClick = {})
            ArcadePillButton(label = "Replay", selected = false, isOledMode = isOledMode, onClick = {})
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
            ArcadePillButton(label = "1 Suit", selected = true, isOledMode = isOledMode, accentColor = accent, onClick = {})
            ArcadePillButton(label = "2 Suits", selected = false, isOledMode = isOledMode, onClick = {})
            ArcadePillButton(label = "4 Suits", selected = false, isOledMode = isOledMode, onClick = {})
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
                ArcadePillButton(label = "Undo", selected = false, isOledMode = isOledMode, onClick = {})
                ArcadePillButton(label = "Erase", selected = false, isOledMode = isOledMode, onClick = {})
                ArcadePillButton(label = "Notes ON", selected = true, isOledMode = isOledMode, onClick = {})
            }
        }

        TutorialVisualType.WORD_GUESS_GRID -> MiniWordGuessRow(
            letters = listOf(
                'C' to MiniWordGuessEval.TYPED,
                'R' to MiniWordGuessEval.TYPED,
                'A' to MiniWordGuessEval.TYPED,
                'N' to MiniWordGuessEval.TYPED,
                'E' to MiniWordGuessEval.TYPED
            ),
            isOledMode = isOledMode,
            isDark = isDark
        )

        TutorialVisualType.WORD_GUESS_GREEN -> MiniWordGuessRow(
            letters = listOf(
                'W' to MiniWordGuessEval.CORRECT,
                'E' to MiniWordGuessEval.ABSENT,
                'A' to MiniWordGuessEval.ABSENT,
                'R' to MiniWordGuessEval.ABSENT,
                'Y' to MiniWordGuessEval.ABSENT
            ),
            isOledMode = isOledMode,
            isDark = isDark
        )

        TutorialVisualType.WORD_GUESS_YELLOW -> MiniWordGuessRow(
            letters = listOf(
                'P' to MiniWordGuessEval.ABSENT,
                'I' to MiniWordGuessEval.PRESENT,
                'L' to MiniWordGuessEval.ABSENT,
                'L' to MiniWordGuessEval.ABSENT,
                'S' to MiniWordGuessEval.ABSENT
            ),
            isOledMode = isOledMode,
            isDark = isDark
        )

        TutorialVisualType.WORD_GUESS_KEYBOARD -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val effectiveOled = isDark && isOledMode
            val defaultKeyBg = when {
                effectiveOled -> Color(0xFF272B36)
                isDark -> Color(0xFF475569)
                else -> Color(0xFFCBD5E1)
            }
            val absentKeyBg = when {
                effectiveOled -> Color(0xFF13161C)
                isDark -> Color(0xFF1E293B)
                else -> Color(0xFF64748B)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    'Q' to MiniWordGuessEval.TYPED,
                    'W' to MiniWordGuessEval.CORRECT,
                    'E' to MiniWordGuessEval.ABSENT,
                    'R' to MiniWordGuessEval.PRESENT,
                    'T' to MiniWordGuessEval.TYPED
                ).forEach { (ch, eval) ->
                    val keyBg = when (eval) {
                        MiniWordGuessEval.CORRECT -> Color(0xFF16A34A)
                        MiniWordGuessEval.PRESENT -> Color(0xFFCA8A04)
                        MiniWordGuessEval.ABSENT -> absentKeyBg
                        MiniWordGuessEval.TYPED -> defaultKeyBg
                    }
                    val textColor = when {
                        eval != MiniWordGuessEval.TYPED -> Color.White
                        isDark -> Color.White
                        else -> Color(0xFF0F172A)
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 32.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(keyBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ch.toString(),
                            color = textColor,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
            ArcadePillButton(label = "Hard Mode", selected = true, isOledMode = isOledMode, accentColor = accent, onClick = {})
        }

        TutorialVisualType.WORD_GUESS_HURDLE -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val effectiveOled = isDark && isOledMode
            val emptyBg = when {
                effectiveOled -> Color(0xFF0A0A0A)
                isDark -> Color(0xFF0F172A)
                else -> Color(0xFFF8FAFC)
            }
            val emptyBorder = when {
                effectiveOled -> Color(0xFF27272A)
                isDark -> Color(0xFF334155)
                else -> Color(0xFFCBD5E1)
            }
            val absentBg = when {
                effectiveOled -> Color(0xFF1F242D)
                isDark -> Color(0xFF334155)
                else -> Color(0xFF64748B)
            }
            val correctBg = Color(0xFF16A34A)
            val presentBg = Color(0xFFCA8A04)
            val secondaryTextColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (r in 1..5) {
                        Box(
                            modifier = Modifier
                                .size(width = 14.dp, height = 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (r < 5) correctBg else accent)
                        )
                    }
                }
                Text(
                    text = "Round 5/5 • 2 tries left",
                    color = secondaryTextColor,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp
                )
            }

            val carryoverRows = listOf(
                listOf(absentBg, presentBg, absentBg, absentBg, absentBg),
                listOf(correctBg, absentBg, absentBg, presentBg, absentBg),
                listOf(absentBg, absentBg, correctBg, absentBg, presentBg),
                listOf(correctBg, absentBg, correctBg, correctBg, absentBg)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                carryoverRows.forEach { rowColors ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        rowColors.forEach { bg ->
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(bg)
                            )
                        }
                    }
                }
                repeat(2) { idx ->
                    val border = if (idx == 0) accent.copy(alpha = 0.85f) else emptyBorder
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(5) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(emptyBg)
                                    .border(1.2.dp, border, RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }

        TutorialVisualType.WC_WHEEL -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val effectiveOled = isDark && isOledMode
            val wheelBg = when {
                effectiveOled -> Color(0xFF0E131D)
                isDark -> Color(0xFF1E293B).copy(alpha = 0.92f)
                else -> Color.White.copy(alpha = 0.94f)
            }
            val wheelBorder = when {
                effectiveOled -> Color(0xFF283548)
                isDark -> Color(0xFF334155)
                else -> Color(0xFFCBD5E1)
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent)
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "STAR",
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    letterSpacing = 1.5.sp
                )
            }
            Box(
                modifier = Modifier
                    .size(98.dp)
                    .clip(CircleShape)
                    .background(wheelBg)
                    .border(2.dp, wheelBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val top = Offset(size.width * 0.50f, size.height * 0.19f)
                    val left = Offset(size.width * 0.19f, size.height * 0.50f)
                    val bottom = Offset(size.width * 0.50f, size.height * 0.81f)
                    val right = Offset(size.width * 0.81f, size.height * 0.50f)
                    val path = Path().apply {
                        moveTo(top.x, top.y)
                        lineTo(left.x, left.y)
                        lineTo(bottom.x, bottom.y)
                        lineTo(right.x, right.y)
                    }
                    drawPath(
                        path = path,
                        color = accent.copy(alpha = 0.72f),
                        style = Stroke(
                            width = 4.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                val nodes = listOf(
                    Alignment.TopCenter to "S",
                    Alignment.CenterStart to "T",
                    Alignment.BottomCenter to "A",
                    Alignment.CenterEnd to "R"
                )
                nodes.forEach { (align, letter) ->
                    Box(
                        modifier = Modifier
                            .align(align)
                            .padding(5.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = letter,
                            color = Color.White,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF16A34A))
                        .border(1.5.dp, Color.White.copy(alpha = 0.92f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        TutorialVisualType.WC_CROSSWORD -> Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                MiniCrosswordCell("B", filled = true, accent = accent, isDark = isDark, isOledMode = isOledMode)
                MiniCrosswordCell("E", filled = true, accent = accent, isDark = isDark, isOledMode = isOledMode)
                MiniCrosswordCell("A", filled = true, accent = accent, isDark = isDark, isOledMode = isOledMode)
                MiniCrosswordCell("T", filled = true, accent = accent, isDark = isDark, isOledMode = isOledMode)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Spacer(modifier = Modifier.size(28.dp))
                MiniCrosswordCell("A", filled = false, accent = accent, isDark = isDark, isOledMode = isOledMode)
                Spacer(modifier = Modifier.size(28.dp))
                MiniCrosswordCell("E", filled = false, accent = accent, isDark = isDark, isOledMode = isOledMode)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Spacer(modifier = Modifier.size(28.dp))
                MiniCrosswordCell("T", filled = false, accent = accent, isDark = isDark, isOledMode = isOledMode)
                Spacer(modifier = Modifier.size(28.dp))
                MiniCrosswordCell("A", filled = false, accent = accent, isDark = isDark, isOledMode = isOledMode)
            }
        }

        TutorialVisualType.WC_BONUS -> Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TutorialWheelButtonPreview(
                icon = Icons.Default.MenuBook,
                label = "Bonus Words",
                badgeText = "3",
                accent = accent,
                isDark = isDark,
                isOledMode = isOledMode
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            TutorialWheelButtonPreview(
                icon = Icons.Default.Lightbulb,
                label = "Hint Earned",
                badgeText = "+1",
                accent = accent,
                isDark = isDark,
                isOledMode = isOledMode
            )
        }

        TutorialVisualType.WC_HINTS -> Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TutorialWheelButtonPreview(
                icon = Icons.Default.Shuffle,
                label = "Shuffle",
                accent = accent,
                isDark = isDark,
                isOledMode = isOledMode
            )
            TutorialWheelButtonPreview(
                icon = Icons.Default.Lightbulb,
                label = "Hint",
                badgeText = "2",
                accent = accent,
                isDark = isDark,
                isOledMode = isOledMode
            )
            TutorialWheelButtonPreview(
                icon = Icons.Default.SkipNext,
                label = "Skip",
                accent = accent,
                isDark = isDark,
                isOledMode = isOledMode
            )
        }

        TutorialVisualType.NONOGRAM_CLUES -> MiniNonogramRow(
            clue = "4",
            cells = listOf(false, true, true, true, true),
            crossAt = emptySet(),
            clueDimmed = true,
            accent = accent,
            isDark = isDark,
            isOledMode = isOledMode
        )

        TutorialVisualType.NONOGRAM_GAP -> MiniNonogramRow(
            clue = "2 1",
            cells = listOf(true, true, false, false, true),
            crossAt = setOf(2),
            clueDimmed = false,
            accent = accent,
            isDark = isDark,
            isOledMode = isOledMode
        )

        TutorialVisualType.NONOGRAM_CROSS -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NonogramToolToggleButton(
                label = "Fill",
                iconContent = { tint -> NonogramFillIcon(tint = tint) },
                selected = false,
                selectedBg = accent,
                isDark = isDark,
                isOledMode = isOledMode,
                onClick = {},
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            )
            NonogramToolToggleButton(
                label = "Cross",
                iconContent = { tint -> NonogramCrossIcon(tint = tint) },
                selected = true,
                selectedBg = Color(0xFF0284C7),
                isDark = isDark,
                isOledMode = isOledMode,
                onClick = {},
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            )
        }

        TutorialVisualType.NONOGRAM_SIZES -> Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArcadePillButton(label = "5×5", selected = true, isOledMode = isOledMode, accentColor = accent, onClick = {})
            ArcadePillButton(label = "10×10", selected = false, isOledMode = isOledMode, onClick = {})
            ArcadePillButton(label = "15×15", selected = false, isOledMode = isOledMode, onClick = {})
        }

        TutorialVisualType.NONOGRAM_ZOOM_PAN -> Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NonogramSecondaryActionButton(
                label = "Zoom 1.5×",
                icon = Icons.Default.ZoomIn,
                selected = true,
                accentColor = accent,
                isOledMode = isOledMode,
                onClick = {},
                modifier = Modifier.defaultMinSize(minHeight = 40.dp)
            )
            NonogramSecondaryActionButton(
                label = "Pan Grid",
                icon = Icons.Default.OpenWith,
                selected = false,
                isOledMode = isOledMode,
                onClick = {},
                modifier = Modifier.defaultMinSize(minHeight = 40.dp)
            )
        }
    }
}

@Composable
private fun TutorialWheelButtonPreview(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    badgeText: String? = null,
    accent: Color = Color(0xFF0284C7),
    isDark: Boolean,
    isOledMode: Boolean
) {
    val effectiveOled = isDark && isOledMode
    val bg = when {
        effectiveOled -> Color(0xFF141821)
        isDark -> Color(0xFF1E293B)
        else -> Color.White
    }
    val borderColor = when {
        effectiveOled -> Color(0xFF2D3748)
        isDark -> Color(0xFF334155)
        else -> Color(0xFFCBD5E1)
    }
    val iconTint = if (isDark) Color.White else Color(0xFF1E293B)
    val labelColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier.size(54.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .border(1.5.dp, borderColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (badgeText != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent)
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
            color = labelColor
        )
    }
}

@Composable
private fun MiniCrosswordCell(
    letter: String,
    filled: Boolean,
    accent: Color,
    isDark: Boolean,
    isOledMode: Boolean
) {
    val effectiveOled = isDark && isOledMode
    val tileBg = when {
        filled -> accent
        effectiveOled -> Color(0xFF141821)
        isDark -> Color(0xFF1E293B)
        else -> Color.White.copy(alpha = 0.92f)
    }
    val tileBorder = when {
        filled -> accent
        effectiveOled -> Color(0xFF334155)
        isDark -> Color(0xFF475569)
        else -> Color(0xFF94A3B8)
    }
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(tileBg)
            .border(1.25.dp, tileBorder, RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (filled) {
            Text(
                text = letter,
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            )
        }
    }
}

private enum class MiniWordGuessEval {
    TYPED,
    CORRECT,
    PRESENT,
    ABSENT
}

@Composable
private fun MiniWordGuessRow(
    letters: List<Pair<Char, MiniWordGuessEval>>,
    isOledMode: Boolean,
    isDark: Boolean
) {
    val effectiveOled = isDark && isOledMode
    val absentBg = when {
        effectiveOled -> Color(0xFF1F242D)
        isDark -> Color(0xFF334155)
        else -> Color(0xFF64748B)
    }
    val emptyBg = when {
        effectiveOled -> Color(0xFF0A0A0A)
        isDark -> Color(0xFF0F172A)
        else -> Color(0xFFF8FAFC)
    }

    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        letters.forEach { (ch, eval) ->
            val bg = when (eval) {
                MiniWordGuessEval.CORRECT -> Color(0xFF16A34A)
                MiniWordGuessEval.PRESENT -> Color(0xFFCA8A04)
                MiniWordGuessEval.ABSENT -> absentBg
                MiniWordGuessEval.TYPED -> emptyBg
            }
            val borderColor = when (eval) {
                MiniWordGuessEval.CORRECT -> Color(0xFF16A34A)
                MiniWordGuessEval.PRESENT -> Color(0xFFCA8A04)
                MiniWordGuessEval.ABSENT -> if (effectiveOled) Color(0xFF334155) else absentBg
                MiniWordGuessEval.TYPED -> if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
            }
            val borderWidth = if (eval == MiniWordGuessEval.TYPED) 2.dp else 1.5.dp
            val textColor = when (eval) {
                MiniWordGuessEval.CORRECT,
                MiniWordGuessEval.PRESENT,
                MiniWordGuessEval.ABSENT -> Color.White
                MiniWordGuessEval.TYPED -> if (isDark) Color.White else Color(0xFF0F172A)
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .border(borderWidth, borderColor, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ch.toString(),
                    color = textColor,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

private enum class MiniMineCell {
    COVERED,
    REVEALED_EMPTY,
    NUMBER_1,
    NUMBER_2,
    FLAG
}

@Composable
private fun MiniMinesGrid(
    cells: List<List<MiniMineCell>>,
    cellSize: androidx.compose.ui.unit.Dp = 28.dp,
    highlightCenter: Boolean = false,
    highlightNeighbors: Boolean = false,
    isOledMode: Boolean,
    isDark: Boolean
) {
    val effectiveOled = isDark && isOledMode
    val outerBorderColor = when {
        effectiveOled -> Color(0xFF475569)
        isDark -> Color(0xFF334155)
        else -> Color(0xFF94A3B8)
    }
    Column(
        modifier = Modifier.border(1.5.dp, outerBorderColor, RectangleShape)
    ) {
        cells.forEachIndexed { r, row ->
            Row {
                row.forEachIndexed { c, cell ->
                    val isCenter = r == 1 && c == 1
                    MiniMineTile(
                        cell = cell,
                        cellSize = cellSize,
                        isHighlightCenter = highlightCenter && isCenter,
                        isHighlightedNeighbor = highlightNeighbors && !isCenter,
                        isOledMode = isOledMode,
                        isDark = isDark
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniMineTile(
    cell: MiniMineCell,
    cellSize: androidx.compose.ui.unit.Dp = 28.dp,
    isHighlightCenter: Boolean = false,
    isHighlightedNeighbor: Boolean = false,
    isOledMode: Boolean,
    isDark: Boolean,
    standalone: Boolean = false
) {
    val effectiveOled = isDark && isOledMode
    val isRevealed = cell == MiniMineCell.REVEALED_EMPTY ||
        cell == MiniMineCell.NUMBER_1 ||
        cell == MiniMineCell.NUMBER_2
    val baseBg = when {
        isRevealed -> if (effectiveOled) Color(0xFF0A0E17) else if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
        else -> if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
    }
    val bg = when {
        isHighlightedNeighbor && cell == MiniMineCell.FLAG ->
            if (isDark) Color(0xFF4B3726) else Color(0xFFFDE68A)
        isHighlightedNeighbor && !isRevealed ->
            if (isDark) Color(0xFF284878) else Color(0xFF93C5FD)
        else -> baseBg
    }
    val gridBorderColor = when {
        effectiveOled -> Color(0xFF2B384B)
        isDark -> Color(0xFF1E293B)
        else -> Color(0xFF94A3B8)
    }
    val outerBorderColor = when {
        effectiveOled -> Color(0xFF475569)
        isDark -> Color(0xFF334155)
        else -> Color(0xFF94A3B8)
    }
    val borderColor = when {
        isHighlightCenter -> Color(0xFF3B82F6).copy(alpha = 0.9f)
        isHighlightedNeighbor -> Color(0xFF60A5FA).copy(alpha = if (isDark) 0.75f else 0.85f)
        standalone -> outerBorderColor
        else -> gridBorderColor
    }
    val borderWidth = when {
        isHighlightCenter -> 1.5.dp
        isHighlightedNeighbor -> 1.2.dp
        standalone -> 1.5.dp
        else -> 0.5.dp
    }
    val textColor = when (cell) {
        MiniMineCell.NUMBER_1 -> if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
        MiniMineCell.NUMBER_2 -> if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
        else -> Color.White
    }
    val label = when (cell) {
        MiniMineCell.NUMBER_1 -> "1"
        MiniMineCell.NUMBER_2 -> "2"
        else -> ""
    }
    Box(
        modifier = Modifier
            .size(cellSize)
            .background(bg)
            .border(width = borderWidth, color = borderColor, shape = RectangleShape),
        contentAlignment = Alignment.Center
    ) {
        if (cell == MiniMineCell.FLAG) {
            MinesweeperFlagIcon(modifier = Modifier.size(cellSize * 0.62f))
        } else if (label.isNotEmpty()) {
            Text(
                text = label,
                color = textColor,
                fontSize = (cellSize.value * 0.58f).sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MiniSudokuBox(
    values: List<List<String>>,
    selectedCoord: Pair<Int, Int>,
    highlightBox: Boolean,
    isOledMode: Boolean,
    isDark: Boolean
) {
    val thinLineColor = if (isDark) Color(0xFF475569) else Color(0xFF94A3B8)
    val thickLineColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF334155)
    val boardShape = RoundedCornerShape(6.dp)

    Column(
        modifier = Modifier
            .clip(boardShape)
            .border(2.dp, thickLineColor, boardShape)
    ) {
        values.forEachIndexed { r, row ->
            Row {
                row.forEachIndexed { c, value ->
                    val isSelected = selectedCoord == (r to c)
                    val bg = when {
                        isSelected -> if (isDark) Color(0xFF1D4ED8).copy(alpha = 0.45f) else Color(0xFF93C5FD)
                        highlightBox -> if (isDark) Color(0xFF283548) else Color(0xFFDFE7F1)
                        else -> if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)
                    }
                    val isPlayerEntry = (r == 1 && c == 2) || (r == 2 && c == 1)
                    val textColor = when {
                        isPlayerEntry -> if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
                        isDark -> Color.White
                        else -> Color(0xFF0F172A)
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(bg)
                            .border(0.8.dp, thinLineColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = value,
                            color = textColor,
                            fontSize = 14.sp,
                            fontWeight = if (isPlayerEntry) FontWeight.Bold else FontWeight.ExtraBold,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniNonogramRow(
    clue: String,
    cells: List<Boolean>,
    crossAt: Set<Int>,
    clueDimmed: Boolean,
    accent: Color,
    isDark: Boolean,
    isOledMode: Boolean
) {
    val effectiveOled = isDark && isOledMode
    val clueHeaderBg = when {
        effectiveOled -> Color(0xFF0A0D12)
        isDark -> Color(0xFF172133)
        else -> Color(0xFFF1F5F9)
    }
    val clueActiveText = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val clueSatisfiedText = if (isDark) Color(0xFF475569) else Color(0xFF94A3B8)
    val cellBaseBg = when {
        effectiveOled -> Color(0xFF0B0E14)
        isDark -> Color(0xFF1E293B)
        else -> Color(0xFFF8FAFC)
    }
    val fillBlockColor = if (isDark) Color(0xFF10B981) else Color(0xFF059669)
    val crossStrokeColor = Color(0xFF64748B)
    val minorLineColor = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(30.dp)
                .background(clueHeaderBg)
                .border(1.dp, minorLineColor, RectangleShape)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = clue,
                color = if (clueDimmed) clueSatisfiedText else clueActiveText,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                softWrap = false
            )
        }
        Row(
            modifier = Modifier.border(1.dp, minorLineColor, RectangleShape)
        ) {
            cells.forEachIndexed { idx, filled ->
                val isCross = idx in crossAt
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(cellBaseBg)
                        .border(0.6.dp, minorLineColor, RectangleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (filled) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                                .background(fillBlockColor)
                        )
                    } else if (isCross) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val inset = size.width * 0.28f
                            val stroke = (size.width * 0.10f).coerceIn(1.5.dp.toPx(), 3.dp.toPx())
                            drawLine(
                                color = crossStrokeColor,
                                start = Offset(inset, inset),
                                end = Offset(size.width - inset, size.height - inset),
                                strokeWidth = stroke,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = crossStrokeColor,
                                start = Offset(size.width - inset, inset),
                                end = Offset(inset, size.height - inset),
                                strokeWidth = stroke,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }
    }
}
