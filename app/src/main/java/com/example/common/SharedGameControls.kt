package com.example.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun ArcadePillButton(
    label: String,
    selected: Boolean,
    isOledMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color? = null,
    testTag: String? = null
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val bg = when {
        !enabled -> colors.pillInactiveBg.copy(alpha = 0.45f)
        selected -> accentColor ?: colors.pillActiveBg
        else -> colors.pillInactiveBg
    }
    val textColor = when {
        !enabled -> colors.pillInactiveText.copy(alpha = 0.4f)
        selected -> Color.White
        else -> colors.pillInactiveText
    }

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .then(
                if (isOledMode && !selected) {
                    Modifier.border(1.dp, Color(0xFF262626), RoundedCornerShape(16.dp))
                } else {
                    Modifier
                }
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun <T> ArcadeModeQuickSwitchChip(
    label: String,
    selected: T,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    isOledMode: Boolean,
    modifier: Modifier = Modifier,
    isOptionSelected: (T) -> Boolean = { it == selected },
    accentColor: Color? = null,
    isHighlighted: Boolean = false,
    enabled: Boolean = true,
    contentDescriptionLabel: String = stringResource(R.string.cd_switch_mode, label),
    testTag: String? = null
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val isDark = LocalIsDarkTheme.current
    var expanded by remember { mutableStateOf(false) }

    val resolvedAccent = accentColor ?: MaterialTheme.colorScheme.primary
    val pillBg = when {
        isHighlighted -> resolvedAccent.copy(alpha = if (isDark) 0.18f else 0.12f)
        else -> colors.pillInactiveBg.copy(alpha = if (isDark) 0.85f else 0.9f)
    }
    val pillBorder = when {
        isHighlighted -> resolvedAccent.copy(alpha = if (isDark) 0.55f else 0.42f)
        isOledMode -> Color(0xFF2D3748)
        else -> colors.cardBorder
    }
    val textColor = when {
        !enabled -> colors.secondaryText.copy(alpha = 0.45f)
        isHighlighted -> resolvedAccent
        else -> colors.primaryText
    }
    val chevronTint = when {
        !enabled -> colors.secondaryText.copy(alpha = 0.4f)
        isHighlighted -> resolvedAccent.copy(alpha = 0.9f)
        else -> colors.secondaryText
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .clip(RoundedCornerShape(16.dp))
                .clickable(
                    enabled = enabled,
                    role = Role.DropdownList,
                    onClickLabel = contentDescriptionLabel,
                    onClick = { expanded = true }
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(pillBg)
                    .border(1.dp, pillBorder, RoundedCornerShape(16.dp))
                    .padding(start = 10.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    color = textColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = chevronTint,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.dialogSurface
        ) {
            options.forEach { option ->
                val isCurrent = isOptionSelected(option)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionLabel(option),
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCurrent) resolvedAccent else colors.primaryText
                        )
                    },
                    trailingIcon = if (isCurrent) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.action_selected),
                                tint = resolvedAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        if (!isCurrent) {
                            onSelect(option)
                        }
                    },
                    modifier = Modifier.testTag(
                        "${testTag ?: "mode_chip"}_option_${optionLabel(option).lowercase().replace(" ", "_")}"
                    )
                )
            }
        }
    }
}

@Composable
fun ArcadeModeToggleChip(
    checked: Boolean,
    checkedLabel: String,
    uncheckedLabel: String,
    onToggle: () -> Unit,
    isOledMode: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColor: Color? = null,
    testTag: String? = null
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val isDark = LocalIsDarkTheme.current
    val colorblindMode = com.example.ui.theme.LocalColorblindMode.current
    val resolvedActive = activeColor ?: when {
        colorblindMode && isDark -> com.example.ui.theme.ColorblindSuccessDark
        colorblindMode -> com.example.ui.theme.ColorblindSuccessLight
        else -> Color(0xFF16A34A)
    }

    val label = if (checked) checkedLabel else uncheckedLabel
    val bgColor = when {
        checked -> resolvedActive.copy(alpha = if (isDark) 0.18f else 0.12f)
        else -> colors.pillInactiveBg.copy(alpha = if (isDark) 0.85f else 0.9f)
    }
    val borderColor = when {
        checked -> resolvedActive.copy(alpha = if (isDark) 0.55f else 0.42f)
        isOledMode -> Color(0xFF2D3748)
        else -> colors.cardBorder
    }
    val fgColor = when {
        !enabled -> colors.secondaryText.copy(alpha = 0.45f)
        checked && activeColor != null -> activeColor
        checked && colorblindMode -> resolvedActive
        checked -> if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
        else -> colors.secondaryText
    }
    val dotColor = when {
        !enabled -> colors.secondaryText.copy(alpha = 0.35f)
        checked && activeColor != null -> activeColor
        checked && colorblindMode -> resolvedActive
        checked -> if (isDark) Color(0xFF4ADE80) else resolvedActive
        else -> Color.Transparent
    }

    val toggleStateLabel = stringResource(
        if (checked) R.string.action_on else R.string.action_off
    )
    val toggleClickLabel = stringResource(R.string.cd_toggle_state, checkedLabel, toggleStateLabel)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                onClickLabel = toggleClickLabel,
                onClick = onToggle
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(bgColor)
                .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .then(
                        if (!checked) {
                            Modifier.border(1.5.dp, colors.secondaryText.copy(alpha = 0.7f), CircleShape)
                        } else {
                            Modifier
                        }
                    )
            )
            Text(
                text = label,
                color = fgColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CardAutoFinishBar(
    visible: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colorblindMode = com.example.ui.theme.LocalColorblindMode.current
    val bgColor = if (colorblindMode) {
        com.example.ui.theme.ColorblindSuccessLight
    } else {
        Color(0xFF16A34A)
    }

    val reduceMotion = com.example.ui.theme.LocalReduceMotion.current
    AnimatedVisibility(
        visible = visible,
        enter = if (reduceMotion) EnterTransition.None else expandVertically() + fadeIn(),
        exit = if (reduceMotion) ExitTransition.None else shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(38.dp)
                    .clip(RoundedCornerShape(19.dp))
                    .background(bgColor)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.cd_auto_finish_game),
                        onClick = onClick
                    )
                    .padding(horizontal = 20.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = AppIcons.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.action_auto_finish),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
