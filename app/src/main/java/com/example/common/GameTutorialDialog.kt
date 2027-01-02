package com.example.common

import android.content.Context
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.cards.Suit
import com.example.home.GameDestination
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily

import androidx.annotation.StringRes

data class TutorialStep(
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int,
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
            titleRes = R.string.tut_mine_1_title,
            descriptionRes = R.string.tut_mine_1_desc,
            visualType = TutorialVisualType.MINE_UNCOVER
        ),
        TutorialStep(
            titleRes = R.string.tut_mine_2_title,
            descriptionRes = R.string.tut_mine_2_desc,
            visualType = TutorialVisualType.MINE_NUMBERS
        ),
        TutorialStep(
            titleRes = R.string.tut_mine_3_title,
            descriptionRes = R.string.tut_mine_3_desc,
            visualType = TutorialVisualType.MINE_FLAG
        ),
        TutorialStep(
            titleRes = R.string.tut_mine_4_title,
            descriptionRes = R.string.tut_mine_4_desc,
            visualType = TutorialVisualType.MINE_CHORD
        )
    )

    GameDestination.SOLITAIRE -> listOf(
        TutorialStep(
            titleRes = R.string.tut_sol_1_title,
            descriptionRes = R.string.tut_sol_1_desc,
            visualType = TutorialVisualType.SOL_FOUNDATIONS
        ),
        TutorialStep(
            titleRes = R.string.tut_sol_2_title,
            descriptionRes = R.string.tut_sol_2_desc,
            visualType = TutorialVisualType.SOL_CASCADE
        ),
        TutorialStep(
            titleRes = R.string.tut_sol_3_title,
            descriptionRes = R.string.tut_sol_3_desc,
            visualType = TutorialVisualType.SOL_STOCK
        ),
        TutorialStep(
            titleRes = R.string.tut_sol_4_title,
            descriptionRes = R.string.tut_sol_4_desc,
            visualType = TutorialVisualType.SOL_CONTROLS
        )
    )

    GameDestination.FREECELL -> listOf(
        TutorialStep(
            titleRes = R.string.tut_fc_1_title,
            descriptionRes = R.string.tut_fc_1_desc,
            visualType = TutorialVisualType.FC_TOP_CELLS
        ),
        TutorialStep(
            titleRes = R.string.tut_fc_2_title,
            descriptionRes = R.string.tut_fc_2_desc,
            visualType = TutorialVisualType.FC_SUPERMOVE
        ),
        TutorialStep(
            titleRes = R.string.tut_fc_3_title,
            descriptionRes = R.string.tut_fc_3_desc,
            visualType = TutorialVisualType.FC_SPACE
        ),
        TutorialStep(
            titleRes = R.string.tut_fc_4_title,
            descriptionRes = R.string.tut_fc_4_desc,
            visualType = TutorialVisualType.FC_CONTROLS
        )
    )

    GameDestination.SPIDER_SOLITAIRE -> listOf(
        TutorialStep(
            titleRes = R.string.tut_spider_1_title,
            descriptionRes = R.string.tut_spider_1_desc,
            visualType = TutorialVisualType.SPIDER_RUNS
        ),
        TutorialStep(
            titleRes = R.string.tut_spider_2_title,
            descriptionRes = R.string.tut_spider_2_desc,
            visualType = TutorialVisualType.SPIDER_STACK
        ),
        TutorialStep(
            titleRes = R.string.tut_spider_3_title,
            descriptionRes = R.string.tut_spider_3_desc,
            visualType = TutorialVisualType.SPIDER_STOCK
        ),
        TutorialStep(
            titleRes = R.string.tut_spider_4_title,
            descriptionRes = R.string.tut_spider_4_desc,
            visualType = TutorialVisualType.SPIDER_MODES
        ),
        TutorialStep(
            titleRes = R.string.tut_spider_5_title,
            descriptionRes = R.string.tut_spider_5_desc,
            visualType = TutorialVisualType.SPIDER_CONTROLS
        )
    )

    GameDestination.SUDOKU -> listOf(
        TutorialStep(
            titleRes = R.string.tut_sudoku_1_title,
            descriptionRes = R.string.tut_sudoku_1_desc,
            visualType = TutorialVisualType.SUDOKU_GRID
        ),
        TutorialStep(
            titleRes = R.string.tut_sudoku_2_title,
            descriptionRes = R.string.tut_sudoku_2_desc,
            visualType = TutorialVisualType.SUDOKU_PEERS
        ),
        TutorialStep(
            titleRes = R.string.tut_sudoku_3_title,
            descriptionRes = R.string.tut_sudoku_3_desc,
            visualType = TutorialVisualType.SUDOKU_NOTES
        ),
        TutorialStep(
            titleRes = R.string.tut_sudoku_4_title,
            descriptionRes = R.string.tut_sudoku_4_desc,
            visualType = TutorialVisualType.SUDOKU_TOOLS
        )
    )

    GameDestination.WORD_GUESS -> listOf(
        TutorialStep(
            titleRes = R.string.tut_wg_1_title,
            descriptionRes = R.string.tut_wg_1_desc,
            visualType = TutorialVisualType.WORD_GUESS_GRID
        ),
        TutorialStep(
            titleRes = R.string.tut_wg_2_title,
            descriptionRes = R.string.tut_wg_2_desc,
            visualType = TutorialVisualType.WORD_GUESS_GREEN
        ),
        TutorialStep(
            titleRes = R.string.tut_wg_3_title,
            descriptionRes = R.string.tut_wg_3_desc,
            visualType = TutorialVisualType.WORD_GUESS_YELLOW
        ),
        TutorialStep(
            titleRes = R.string.tut_wg_4_title,
            descriptionRes = R.string.tut_wg_4_desc,
            visualType = TutorialVisualType.WORD_GUESS_KEYBOARD
        ),
        TutorialStep(
            titleRes = R.string.tut_wg_5_title,
            descriptionRes = R.string.tut_wg_5_desc,
            visualType = TutorialVisualType.WORD_GUESS_HURDLE
        )
    )

    GameDestination.WORD_CONNECT -> listOf(
        TutorialStep(
            titleRes = R.string.tut_wc_1_title,
            descriptionRes = R.string.tut_wc_1_desc,
            visualType = TutorialVisualType.WC_WHEEL
        ),
        TutorialStep(
            titleRes = R.string.tut_wc_2_title,
            descriptionRes = R.string.tut_wc_2_desc,
            visualType = TutorialVisualType.WC_CROSSWORD
        ),
        TutorialStep(
            titleRes = R.string.tut_wc_3_title,
            descriptionRes = R.string.tut_wc_3_desc,
            visualType = TutorialVisualType.WC_BONUS
        ),
        TutorialStep(
            titleRes = R.string.tut_wc_4_title,
            descriptionRes = R.string.tut_wc_4_desc,
            visualType = TutorialVisualType.WC_HINTS
        )
    )

    GameDestination.NONOGRAM -> listOf(
        TutorialStep(
            titleRes = R.string.tut_nono_1_title,
            descriptionRes = R.string.tut_nono_1_desc,
            visualType = TutorialVisualType.NONOGRAM_CLUES
        ),
        TutorialStep(
            titleRes = R.string.tut_nono_2_title,
            descriptionRes = R.string.tut_nono_2_desc,
            visualType = TutorialVisualType.NONOGRAM_GAP
        ),
        TutorialStep(
            titleRes = R.string.tut_nono_3_title,
            descriptionRes = R.string.tut_nono_3_desc,
            visualType = TutorialVisualType.NONOGRAM_CROSS
        ),
        TutorialStep(
            titleRes = R.string.tut_nono_4_title,
            descriptionRes = R.string.tut_nono_4_desc,
            visualType = TutorialVisualType.NONOGRAM_SIZES
        ),
        TutorialStep(
            titleRes = R.string.tut_nono_5_title,
            descriptionRes = R.string.tut_nono_5_desc,
            visualType = TutorialVisualType.NONOGRAM_ZOOM_PAN
        )
    )
}

@StringRes
fun gameTitleResFor(game: GameDestination): Int = when (game) {
    GameDestination.MINESWEEPER -> R.string.game_title_minesweeper
    GameDestination.SOLITAIRE -> R.string.game_title_solitaire
    GameDestination.FREECELL -> R.string.game_title_freecell
    GameDestination.SPIDER_SOLITAIRE -> R.string.game_title_spider
    GameDestination.SUDOKU -> R.string.game_title_sudoku
    GameDestination.WORD_GUESS -> R.string.game_title_word_guess
    GameDestination.WORD_CONNECT -> R.string.game_title_word_connect
    GameDestination.NONOGRAM -> R.string.game_title_nonogram
}

fun gameTitleFor(context: Context, game: GameDestination): String =
    context.getString(gameTitleResFor(game))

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
                            imageVector = AppIcons.HelpOutline,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.tutorial_dialog_title, stringResource(gameTitleResFor(game))),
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
                    text = stringResource(step.titleRes),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = colors.primaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(step.descriptionRes),
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isLastStep) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.pillInactiveBg)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("tutorial_replay_hint"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = colors.secondaryText,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stringResource(R.string.tutorial_replay_hint),
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            color = colors.secondaryText,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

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

