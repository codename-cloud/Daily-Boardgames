package com.example.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Shuffle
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.cards.Suit
import com.example.home.GameDestination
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
    SPIDER_CONTROLS,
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
            description = "Tap the DIG/FLAG button to cycle to FLAG mode—or long-press any covered square—to plant a flag on a suspected mine.",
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
            description = "Tap a card to select it, then tap a destination—or tap Auto-Finish once all cards are face up to finish cleanly. Use Undo to rewind moves, or tap the reset button to start a new deal or replay this one.",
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
            description = "Stuck on a tricky deal? Use Undo to rewind moves, or tap the reset button to start a new deal or replay the exact numbered deal.",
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
        ),
        TutorialStep(
            title = "Auto-Finish & Controls",
            description = "Once the stock is empty and all cards are face up, tap Auto-Finish when it appears to wrap up a solved board. Use Undo to rewind moves, or tap the reset button to start a new deal or replay this one.",
            visualType = TutorialVisualType.SPIDER_CONTROLS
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

fun gameTitleFor(game: GameDestination): String = when (game) {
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
                            text = stringResource(R.string.tutorial_dialog_title, gameTitleFor(game)),
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            lineHeight = 21.sp,
                            color = colors.primaryText
                        )
                        Text(
                            text = stringResource(R.string.tutorial_step_counter, currentStepIndex + 1, steps.size),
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
                            text = stringResource(R.string.action_skip),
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
                        Text(stringResource(R.string.action_back))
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
                        text = stringResource(if (isLastStep) R.string.tutorial_action_start_playing else R.string.tutorial_action_next),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    )
}

