package com.example.common

import androidx.annotation.StringRes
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
import com.example.home.GameDestination
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily

data class WelcomeTutorialStep(
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int,
    val visualType: WelcomeTutorialVisualType? = null
)

enum class WelcomeTutorialVisualType {
    DAILY_SWEEP,
    DAILY_CHALLENGE,
    TOGGLE_AND_ORDER,
    STYLE_AND_HANDEDNESS
}

internal fun welcomeTutorialSteps(): List<WelcomeTutorialStep> = listOf(
    WelcomeTutorialStep(
        titleRes = R.string.welcome_step_1_title,
        descriptionRes = R.string.welcome_step_1_desc,
        visualType = null
    ),
    WelcomeTutorialStep(
        titleRes = R.string.welcome_step_2_title,
        descriptionRes = R.string.welcome_step_2_desc,
        visualType = WelcomeTutorialVisualType.DAILY_SWEEP
    ),
    WelcomeTutorialStep(
        titleRes = R.string.welcome_step_3_title,
        descriptionRes = R.string.welcome_step_3_desc,
        visualType = WelcomeTutorialVisualType.DAILY_CHALLENGE
    ),
    WelcomeTutorialStep(
        titleRes = R.string.welcome_step_4_title,
        descriptionRes = R.string.welcome_step_4_desc,
        visualType = WelcomeTutorialVisualType.TOGGLE_AND_ORDER
    ),
    WelcomeTutorialStep(
        titleRes = R.string.welcome_step_style_title,
        descriptionRes = R.string.welcome_step_style_desc,
        visualType = WelcomeTutorialVisualType.STYLE_AND_HANDEDNESS
    )
)

@Composable
fun WelcomeTutorialDialog(
    isOledMode: Boolean,
    onDismiss: () -> Unit,
    trackedGames: Set<GameDestination> = GameDestination.entries.toSet(),
    gameOrder: List<GameDestination> = GameDestination.entries,
    onToggleTrackedGame: ((GameDestination, Boolean) -> Unit)? = null,
    selectedStylePreset: AppStylePreset = AppStylePreset.STANDARD,
    onSelectStylePreset: ((AppStylePreset) -> Unit)? = null,
    selectedHandedness: Handedness = Handedness.RIGHT_HANDED,
    onSelectHandedness: ((Handedness) -> Unit)? = null
) {
    val steps = remember { welcomeTutorialSteps() }
    var currentStepIndex by remember { mutableIntStateOf(0) }
    val step = steps[currentStepIndex]
    val colors = rememberArcadeThemeColors(isOledMode)
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode
    val accent = if (effectiveOled) Color(0xFF3B82F6) else Color(0xFF2563EB)
    val accentContainer = if (effectiveOled) Color(0xFF2563EB).copy(alpha = 0.88f) else accent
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
                            onToggleTrackedGame = onToggleTrackedGame,
                            selectedStylePreset = selectedStylePreset,
                            onSelectStylePreset = onSelectStylePreset,
                            selectedHandedness = selectedHandedness,
                            onSelectHandedness = onSelectHandedness
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }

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
                    colors = ButtonDefaults.buttonColors(containerColor = accentContainer),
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
