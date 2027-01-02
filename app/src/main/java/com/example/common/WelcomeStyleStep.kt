package com.example.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily

@Composable
internal fun StyleAndHandednessSelector(
    selectedStylePreset: AppStylePreset,
    onSelectStylePreset: ((AppStylePreset) -> Unit)?,
    selectedHandedness: Handedness,
    onSelectHandedness: ((Handedness) -> Unit)?,
    colors: ArcadeThemeColors,
    isDark: Boolean
) {
    val accent = if (isDark) Color(0xFF3B82F6) else Color(0xFF2563EB)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("welcome_style_handedness_selector"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.welcome_style_section_label),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = colors.secondaryText,
            modifier = Modifier.padding(horizontal = 2.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StylePresetCard(
                title = stringResource(R.string.welcome_style_standard_title),
                detailLine1 = stringResource(R.string.welcome_style_standard_detail_1),
                detailLine2 = stringResource(R.string.welcome_style_standard_detail_2),
                selected = selectedStylePreset == AppStylePreset.STANDARD,
                accent = accent,
                colors = colors,
                isDark = isDark,
                onClick = onSelectStylePreset?.let { callback -> { callback(AppStylePreset.STANDARD) } },
                modifier = Modifier
                    .weight(1f)
                    .testTag("welcome_style_standard_card")
            )
            StylePresetCard(
                title = stringResource(R.string.welcome_style_minimal_title),
                detailLine1 = stringResource(R.string.welcome_style_minimal_detail_1),
                detailLine2 = stringResource(R.string.welcome_style_minimal_detail_2),
                selected = selectedStylePreset == AppStylePreset.MINIMAL,
                accent = accent,
                colors = colors,
                isDark = isDark,
                onClick = onSelectStylePreset?.let { callback -> { callback(AppStylePreset.MINIMAL) } },
                modifier = Modifier
                    .weight(1f)
                    .testTag("welcome_style_minimal_card")
            )
        }

        HorizontalDivider(
            color = colors.cardBorder,
            thickness = 1.dp,
            modifier = Modifier.padding(vertical = 2.dp)
        )

        Text(
            text = stringResource(R.string.welcome_handedness_section_label),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = colors.secondaryText,
            modifier = Modifier.padding(horizontal = 2.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HandednessChoiceChip(
                handedness = Handedness.LEFT_HANDED,
                selected = selectedHandedness == Handedness.LEFT_HANDED,
                accent = accent,
                colors = colors,
                isDark = isDark,
                onClick = onSelectHandedness?.let { callback -> { callback(Handedness.LEFT_HANDED) } },
                modifier = Modifier
                    .weight(1f)
                    .testTag("welcome_handedness_left_card")
            )
            HandednessChoiceChip(
                handedness = Handedness.RIGHT_HANDED,
                selected = selectedHandedness == Handedness.RIGHT_HANDED,
                accent = accent,
                colors = colors,
                isDark = isDark,
                onClick = onSelectHandedness?.let { callback -> { callback(Handedness.RIGHT_HANDED) } },
                modifier = Modifier
                    .weight(1f)
                    .testTag("welcome_handedness_right_card")
            )
        }
    }
}

@Composable
private fun StylePresetCard(
    title: String,
    detailLine1: String,
    detailLine2: String,
    selected: Boolean,
    accent: Color,
    colors: ArcadeThemeColors,
    isDark: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) {
        accent.copy(alpha = if (isDark) 0.20f else 0.10f)
    } else {
        colors.cardBackground
    }
    val borderColor = if (selected) {
        accent.copy(alpha = if (isDark) 0.85f else 0.72f)
    } else {
        colors.cardBorder
    }

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
            .then(
                if (onClick != null) {
                    Modifier.selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (selected) Icons.Default.CheckCircle else AppIcons.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) accent else colors.secondaryText.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = detailLine1,
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colors.secondaryText,
                maxLines = 2
            )
            Text(
                text = detailLine2,
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colors.secondaryText,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun HandednessChoiceChip(
    handedness: Handedness,
    selected: Boolean,
    accent: Color,
    colors: ArcadeThemeColors,
    isDark: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) {
        accent.copy(alpha = if (isDark) 0.20f else 0.10f)
    } else {
        colors.cardBackground
    }
    val borderColor = if (selected) {
        accent.copy(alpha = if (isDark) 0.85f else 0.72f)
    } else {
        colors.cardBorder
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
            .then(
                if (onClick != null) {
                    Modifier.selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(handedness.labelRes),
            fontFamily = OutfitFontFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 12.5.sp,
            color = if (selected) colors.primaryText else colors.secondaryText,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
