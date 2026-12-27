package com.example.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.home.GameDestination
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily

data class WelcomeTutorialStep(
    val title: String,
    val description: String,
    val visualType: WelcomeTutorialVisualType? = null
)

enum class WelcomeTutorialVisualType {
    DAILY_SWEEP,
    DAILY_CHALLENGE,
    TOGGLE_AND_ORDER,
    PERSONALIZE
}

internal fun welcomeTutorialSteps(): List<WelcomeTutorialStep> = listOf(
    WelcomeTutorialStep(
        title = "Welcome to Daily Boardgames",
        description = "Eight classic puzzle and card games in one offline collection. Every game tracks its own wins, stats, and daily streak.",
        visualType = null
    ),
    WelcomeTutorialStep(
        title = "Chase the Daily Sweep",
        description = "Win once a day in each tracked game to light up its flame. The trophy pill tracks how many are left—tap it for today's checklist, or tap the streak pill for your Daily Sweep streak.",
        visualType = WelcomeTutorialVisualType.DAILY_SWEEP
    ),
    WelcomeTutorialStep(
        title = "Daily vs. Random Deals",
        description = "Play today's shared Daily Challenge board to compare times and share results, or switch to unlimited Random deals anytime. Tap the Daily/Random chip in the top header or change it in game settings—every win counts toward your streaks. Toggle \"Prefer Daily Challenge Deals\" in App Settings to start uncompleted games on today's board.",
        visualType = WelcomeTutorialVisualType.DAILY_CHALLENGE
    ),
    WelcomeTutorialStep(
        title = "Choose Your Daily Games",
        description = "Pick which games count toward your Daily Sweep. Unselected games tuck into the Other Games folder—you can always change or reorder them later in App Settings.",
        visualType = WelcomeTutorialVisualType.TOGGLE_AND_ORDER
    ),
    WelcomeTutorialStep(
        title = "Tailored to Your Style",
        description = "Switch between Light, Dark, and OLED Pure Black themes, adjust handedness for cards or Word Guess, and view any game's tutorial from its settings.",
        visualType = WelcomeTutorialVisualType.PERSONALIZE
    )
)

@Composable
fun WelcomeTutorialDialog(
    isOledMode: Boolean,
    onDismiss: () -> Unit,
    trackedGames: Set<GameDestination> = GameDestination.entries.toSet(),
    gameOrder: List<GameDestination> = GameDestination.entries,
    onToggleTrackedGame: ((GameDestination, Boolean) -> Unit)? = null
) {
    val steps = remember { welcomeTutorialSteps() }
    var currentStepIndex by remember { mutableIntStateOf(0) }
    val step = steps[currentStepIndex]
    val colors = rememberArcadeThemeColors(isOledMode)
    val effectiveOled = LocalIsDarkTheme.current && isOledMode
    val accent = Color(0xFF2563EB)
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
                            imageVector = AppIcons.EmojiEvents,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.welcome_guide_title),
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
                        modifier = Modifier.testTag("welcome_tutorial_skip_button")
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
                    .testTag("welcome_tutorial_dialog"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                step.visualType?.let { visualType ->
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
                        WelcomeTutorialIllustration(
                            visualType = visualType,
                            isOledMode = effectiveOled,
                            trackedGames = trackedGames,
                            gameOrder = gameOrder,
                            onToggleTrackedGame = onToggleTrackedGame
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }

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
                        modifier = Modifier.testTag("welcome_tutorial_back_button")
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
                    modifier = Modifier.testTag(
                        if (isLastStep) "welcome_tutorial_done_button" else "welcome_tutorial_next_button"
                    )
                ) {
                    Text(
                        text = stringResource(if (isLastStep) R.string.tutorial_action_get_started else R.string.tutorial_action_next),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    )
}

@Composable
private fun WelcomeTutorialIllustration(
    visualType: WelcomeTutorialVisualType,
    isOledMode: Boolean,
    trackedGames: Set<GameDestination>,
    gameOrder: List<GameDestination>,
    onToggleTrackedGame: ((GameDestination, Boolean) -> Unit)?
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val isDark = LocalIsDarkTheme.current

    when (visualType) {
        WelcomeTutorialVisualType.DAILY_SWEEP -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.cardBackground)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFEA580C).copy(alpha = 0.16f))
                                .border(1.dp, Color(0xFFEA580C).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFF97316),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.welcome_sample_streak),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                color = if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = stringResource(R.string.welcome_sample_sweep_streak),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.secondaryText,
                            maxLines = 1
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.cardBackground)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.pillInactiveBg)
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.EmojiEvents,
                                contentDescription = null,
                                tint = colors.secondaryText,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.welcome_sample_left),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                color = colors.primaryText,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = stringResource(R.string.welcome_sample_todays_wins),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.secondaryText,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF16A34A).copy(alpha = if (isDark) 0.18f else 0.12f))
                        .border(1.dp, Color(0xFF16A34A).copy(alpha = if (isDark) 0.5f else 0.35f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.EmojiEvents,
                        contentDescription = null,
                        tint = if (isDark) Color(0xFF22C55E) else Color(0xFF15803D),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.welcome_sample_sweep_banner),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        WelcomeTutorialVisualType.DAILY_CHALLENGE -> {
            val dailyAccent = Color(0xFFF59E0B)
            val completedGreen = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.cardBackground)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .height(26.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(dailyAccent.copy(alpha = if (isDark) 0.20f else 0.14f))
                                .border(1.dp, dailyAccent.copy(alpha = 0.72f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = null,
                                tint = dailyAccent,
                                modifier = Modifier.size(12.5.dp)
                            )
                            Text(
                                text = stringResource(R.string.daily_challenge_chip_label),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = dailyAccent,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = stringResource(R.string.welcome_sample_daily_shared),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.cardBackground)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .height(26.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.pillInactiveBg.copy(alpha = if (isDark) 0.85f else 0.92f))
                                .border(
                                    1.dp,
                                    if (isOledMode) Color(0xFF2D3748) else colors.cardBorder,
                                    RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Shuffle,
                                contentDescription = null,
                                tint = colors.secondaryText,
                                modifier = Modifier.size(12.5.dp)
                            )
                            Text(
                                text = stringResource(R.string.daily_challenge_chip_random_label),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.secondaryText,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = stringResource(R.string.welcome_sample_random_deals),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF10B981).copy(alpha = if (isDark) 0.20f else 0.14f))
                        .border(1.dp, Color(0xFF10B981).copy(alpha = 0.72f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = completedGreen,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.welcome_sample_daily_counts_note),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = completedGreen,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        WelcomeTutorialVisualType.TOGGLE_AND_ORDER -> {
            TrackedGamesSelector(
                trackedGames = trackedGames,
                gameOrder = gameOrder,
                onToggleTrackedGame = onToggleTrackedGame,
                colors = colors,
                isDark = isDark
            )
        }

        WelcomeTutorialVisualType.PERSONALIZE -> {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniFeatureChip(
                    icon = Icons.Default.Settings,
                    label = stringResource(R.string.welcome_chip_oled),
                    accent = Color(0xFF38BDF8),
                    colors = colors
                )
                MiniFeatureChip(
                    icon = AppIcons.Tune,
                    label = stringResource(R.string.welcome_chip_handedness),
                    accent = Color(0xFF34D399),
                    colors = colors
                )
                MiniFeatureChip(
                    icon = AppIcons.HelpOutline,
                    label = stringResource(R.string.welcome_chip_tutorials),
                    accent = Color(0xFFFBBF24),
                    colors = colors
                )
            }
        }
    }
}

@Composable
private fun TrackedGamesSelector(
    trackedGames: Set<GameDestination>,
    gameOrder: List<GameDestination>,
    onToggleTrackedGame: ((GameDestination, Boolean) -> Unit)?,
    colors: ArcadeThemeColors,
    isDark: Boolean
) {
    val orderedGames = remember(gameOrder) {
        val unique = gameOrder.distinct()
        unique + GameDestination.entries.filterNot { it in unique }
    }
    val trackedCount = remember(orderedGames, trackedGames) {
        orderedGames.count { it in trackedGames }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("welcome_tracked_games_selector"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.welcome_tracked_count, trackedCount, orderedGames.size),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = colors.primaryText,
                modifier = Modifier.testTag("welcome_tracked_games_count")
            )
            Text(
                text = stringResource(if (trackedCount <= 1) R.string.welcome_min_one_required else R.string.welcome_tap_to_toggle),
                fontSize = 11.sp,
                fontWeight = if (trackedCount <= 1) FontWeight.SemiBold else FontWeight.Normal,
                color = if (trackedCount <= 1) {
                    if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
                } else {
                    colors.secondaryText
                }
            )
        }

        val rows = remember(orderedGames) { orderedGames.chunked(2) }
        rows.forEach { rowGames ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowGames.forEach { game ->
                    val isSelected = game in trackedGames
                    val canToggleOff = !(isSelected && trackedCount <= 1)
                    val isInteractive = onToggleTrackedGame != null && canToggleOff
                    val accent = gameAccentFor(game)
                    val tileBg = if (isSelected) {
                        accent.copy(alpha = if (isDark) 0.22f else 0.12f)
                    } else {
                        colors.cardBackground
                    }
                    val tileBorder = if (isSelected) {
                        accent.copy(alpha = if (isDark) 0.72f else 0.55f)
                    } else {
                        colors.cardBorder
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tileBg)
                            .border(1.dp, tileBorder, RoundedCornerShape(10.dp))
                            .then(
                                if (onToggleTrackedGame != null) {
                                    Modifier.toggleable(
                                        value = isSelected,
                                        enabled = isInteractive,
                                        role = Role.Checkbox,
                                        onValueChange = { checked ->
                                            onToggleTrackedGame(game, checked)
                                        }
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("welcome_tracked_game_${game.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) {
                                Icons.Default.CheckCircle
                            } else {
                                AppIcons.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            tint = if (isSelected) accent else colors.secondaryText.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = gameTitleFor(game),
                            fontFamily = OutfitFontFamily,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 11.5.sp,
                            lineHeight = 14.sp,
                            color = if (isSelected) colors.primaryText else colors.secondaryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (rowGames.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MiniFeatureChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    colors: ArcadeThemeColors
) {
    Column(
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.cardBackground)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.5.sp,
            color = colors.primaryText,
            maxLines = 1
        )
    }
}
