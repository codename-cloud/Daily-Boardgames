package com.example.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily

data class WelcomeTutorialStep(
    val title: String,
    val description: String,
    val visualType: WelcomeTutorialVisualType
)

enum class WelcomeTutorialVisualType {
    GAME_SUITE,
    DAILY_SWEEP,
    TOGGLE_AND_ORDER,
    PERSONALIZE
}

internal fun welcomeTutorialSteps(): List<WelcomeTutorialStep> = listOf(
    WelcomeTutorialStep(
        title = "Welcome to Daily Boardgames",
        description = "Six classic puzzle and card games in one offline collection. Every game tracks its own wins, stats, and daily streak.",
        visualType = WelcomeTutorialVisualType.GAME_SUITE
    ),
    WelcomeTutorialStep(
        title = "Chase the Daily Sweep",
        description = "Win once a day in each tracked game to light up its streak flame. Complete every tracked game in the same day to earn a Daily Sweep!",
        visualType = WelcomeTutorialVisualType.DAILY_SWEEP
    ),
    WelcomeTutorialStep(
        title = "Toggle & Reorder Games",
        description = "Open App Settings (gear icon) to toggle which games count toward your Daily Sweep and reorder your grid. Untracked games tuck neatly into the Other Games folder.",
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
    onDismiss: () -> Unit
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
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Quick Guide",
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
                        modifier = Modifier.testTag("welcome_tutorial_skip_button")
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
                    .testTag("welcome_tutorial_dialog"),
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
                    WelcomeTutorialIllustration(
                        visualType = step.visualType,
                        isOledMode = effectiveOled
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
                    modifier = Modifier.testTag(
                        if (isLastStep) "welcome_tutorial_done_button" else "welcome_tutorial_next_button"
                    )
                ) {
                    Text(
                        text = if (isLastStep) "Get Started" else "Next",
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
    isOledMode: Boolean
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val isDark = LocalIsDarkTheme.current

    when (visualType) {
        WelcomeTutorialVisualType.GAME_SUITE -> {
            val miniGames = listOf(
                "Mines" to Color(0xFF2563EB),
                "Solitaire" to Color(0xFF16A34A),
                "FreeCell" to Color(0xFF0D9488),
                "Spider" to Color(0xFF7C3AED),
                "Sudoku" to Color(0xFFD97706),
                "Word" to Color(0xFFE11D48)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                miniGames.chunked(3).forEach { rowGames ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowGames.forEach { (label, dotColor) ->
                            Row(
                                modifier = Modifier
                                    .width(82.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.cardBackground)
                                    .border(1.dp, colors.cardBorder, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 7.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Text(
                                    text = label,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = colors.primaryText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        WelcomeTutorialVisualType.DAILY_SWEEP -> {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.cardBackground)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daily Wins",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = colors.primaryText
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFF16A34A).copy(alpha = if (isDark) 0.22f else 0.14f))
                            .border(
                                1.dp,
                                Color(0xFF16A34A).copy(alpha = if (isDark) 0.55f else 0.35f),
                                RoundedCornerShape(7.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "4 / 4",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFEA580C).copy(alpha = 0.16f))
                            .border(1.dp, Color(0xFFEA580C).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color(0xFFF97316),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "7d Streak",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF16A34A).copy(alpha = 0.16f))
                            .border(1.dp, Color(0xFF16A34A).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFF22C55E),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Daily Sweep!",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
                        )
                    }
                }
            }
        }

        WelcomeTutorialVisualType.TOGGLE_AND_ORDER -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniSettingsOrderRow(
                    label = "Word Guess",
                    isEnabled = true,
                    colors = colors
                )
                MiniSettingsOrderRow(
                    label = "Sudoku",
                    isEnabled = false,
                    colors = colors
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.pillInactiveBg)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = colors.secondaryText,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Other Games (1)",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = colors.primaryText
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        WelcomeTutorialVisualType.PERSONALIZE -> {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniFeatureChip(
                    icon = Icons.Default.Settings,
                    label = "OLED Black",
                    accent = Color(0xFF38BDF8),
                    colors = colors
                )
                MiniFeatureChip(
                    icon = Icons.Default.Tune,
                    label = "Handedness",
                    accent = Color(0xFF34D399),
                    colors = colors
                )
                MiniFeatureChip(
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    label = "Tutorials",
                    accent = Color(0xFFFBBF24),
                    colors = colors
                )
            }
        }
    }
}

@Composable
private fun MiniSettingsOrderRow(
    label: String,
    isEnabled: Boolean,
    colors: ArcadeThemeColors
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.cardBackground)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = colors.primaryText
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = null,
                tint = colors.secondaryText,
                modifier = Modifier.size(14.dp)
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.secondaryText,
                modifier = Modifier.size(14.dp)
            )
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isEnabled) Color(0xFF2563EB) else colors.secondaryText.copy(alpha = 0.25f))
                    .padding(2.dp),
                contentAlignment = if (isEnabled) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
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
