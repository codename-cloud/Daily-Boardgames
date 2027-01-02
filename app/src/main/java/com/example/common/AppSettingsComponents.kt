package com.example.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalIsDarkTheme

internal enum class AppSettingsPage {
    LANDING,
    LOOK_AND_FEEL,
    HOME_AND_GAMES
}

@Composable
internal fun AppSettingsFolderCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    containerColor: Color,
    titleColor: Color,
    subTextColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, subTextColor.copy(alpha = 0.16f)),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = iconTint.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = titleColor
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = subTextColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.cd_open_game, title),
                tint = subTextColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
internal fun SettingsOptionDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier.padding(vertical = 8.dp))
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    titleColor: Color,
    subTextColor: Color,
    switchTestTag: String,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = if (enabled) titleColor else titleColor.copy(alpha = 0.5f)
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = if (enabled) subTextColor else subTextColor.copy(alpha = 0.6f)
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(switchTestTag)
        )
    }
}

@Composable
internal fun ThemeSettingsSection(
    themeMode: ThemeMode,
    isOledMode: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleOledMode: (Boolean) -> Unit,
    titleColor: Color,
    subTextColor: Color
) {
    val effectiveOled = LocalIsDarkTheme.current && isOledMode
    val canUseOled = themeMode != ThemeMode.LIGHT
    val subtitleText = when (themeMode) {
        ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system_desc)
        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light_desc)
        ThemeMode.DARK -> stringResource(R.string.settings_theme_dark_desc)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column {
            Text(
                text = stringResource(R.string.settings_section_appearance),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = titleColor
            )
            Text(
                text = subtitleText,
                fontSize = 12.sp,
                color = subTextColor
            )
        }

        val trackBg = if (effectiveOled) {
            Color(0xFF1A1A1A)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        }

        Surface(
            color = trackBg,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, subTextColor.copy(alpha = 0.16f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("theme_mode_selector")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                    ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                    ThemeMode.DARK to stringResource(R.string.settings_theme_dark)
                ).forEach { (mode, label) ->
                    val isSelected = themeMode == mode
                    Surface(
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onSelectThemeMode(mode) }
                            .testTag("theme_mode_${mode.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                fontSize = 13.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    SettingsOptionDivider()

    SettingsSwitchRow(
        title = stringResource(R.string.settings_oled_mode_title),
        subtitle = if (canUseOled) {
            stringResource(R.string.settings_oled_desc_enabled)
        } else {
            stringResource(R.string.settings_oled_desc_disabled)
        },
        checked = canUseOled && isOledMode,
        onCheckedChange = { enabled ->
            if (canUseOled) {
                onToggleOledMode(enabled)
            }
        },
        enabled = canUseOled,
        titleColor = titleColor,
        subTextColor = subTextColor,
        switchTestTag = "oled_mode_switch"
    )
}

@Composable
internal fun StylePresetSettingsSection(
    selectedPreset: AppStylePreset,
    onSelectPreset: (AppStylePreset) -> Unit,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    val trackBg = if (effectiveOledMode) {
        Color(0xFF1A1A1A)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column {
            Text(
                text = stringResource(R.string.settings_style_preset_title),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = titleColor
            )
            Text(
                text = stringResource(R.string.settings_style_preset_desc),
                fontSize = 12.sp,
                color = subTextColor
            )
        }

        Surface(
            color = trackBg,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, subTextColor.copy(alpha = 0.16f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("style_preset_selector")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppStylePreset.entries.forEach { option ->
                    val isSelected = selectedPreset == option
                    val labelRes = if (option == AppStylePreset.STANDARD) {
                        R.string.settings_style_standard
                    } else {
                        R.string.settings_style_minimal
                    }
                    val selectedContainer = if (effectiveOledMode) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                    val selectedTextColor = if (effectiveOledMode) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    }
                    Surface(
                        color = if (isSelected) selectedContainer else Color.Transparent,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onSelectPreset(option) }
                            .testTag("style_preset_${option.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(labelRes),
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) selectedTextColor else titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DefaultHandednessSettingsSection(
    selectedHandedness: Handedness,
    onSelectHandedness: (Handedness) -> Unit,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    val trackBg = if (effectiveOledMode) {
        Color(0xFF1A1A1A)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column {
            Text(
                text = stringResource(R.string.settings_default_handedness_title),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = titleColor
            )
            Text(
                text = stringResource(R.string.settings_default_handedness_desc),
                fontSize = 12.sp,
                color = subTextColor
            )
        }

        Surface(
            color = trackBg,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, subTextColor.copy(alpha = 0.16f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("default_handedness_selector")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Handedness.entries.forEach { option ->
                    val isSelected = selectedHandedness == option
                    val selectedContainer = if (effectiveOledMode) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        color = if (isSelected) selectedContainer else Color.Transparent,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onSelectHandedness(option) }
                            .testTag("default_handedness_${option.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(option.labelRes),
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HideStatusBarSection(
    mode: HideStatusBarMode,
    onSelectMode: (HideStatusBarMode) -> Unit,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    val subtitleText = when (mode) {
        HideStatusBarMode.OFF -> stringResource(R.string.settings_status_bar_off_desc)
        HideStatusBarMode.LANDSCAPE -> stringResource(R.string.settings_status_bar_landscape_desc)
        HideStatusBarMode.ALWAYS -> stringResource(R.string.settings_status_bar_always_desc)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column {
            Text(
                text = stringResource(R.string.settings_hide_status_bar_title),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = titleColor
            )
            Text(
                text = subtitleText,
                fontSize = 12.sp,
                color = subTextColor
            )
        }

        val trackBg = if (effectiveOledMode) {
            Color(0xFF1A1A1A)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        }

        Surface(
            color = trackBg,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, subTextColor.copy(alpha = 0.16f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hide_status_bar_selector")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HideStatusBarMode.entries.forEach { option ->
                    val isSelected = mode == option
                    Surface(
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onSelectMode(option) }
                            .testTag("hide_status_bar_${option.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(option.labelRes),
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SoundAndMasterHapticsSection(
    isSoundEnabled: Boolean?,
    onToggleSound: ((Boolean) -> Unit)?,
    soundVolume: Float = 1.0f,
    onChangeSoundVolume: ((Float) -> Unit)? = null,
    isHapticsEnabled: Boolean,
    onToggleMasterHaptics: (Boolean) -> Unit,
    hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    onSelectHapticStrength: ((HapticStrength) -> Unit)? = null,
    effectiveOledMode: Boolean = false,
    titleColor: Color,
    subTextColor: Color,
    leadingDivider: Boolean
) {
    val context = LocalContext.current
    val previewSound = remember { SoundManager() }
    val previewHaptic = remember { HapticManager(context) }
    var needsDivider = leadingDivider
    if (isSoundEnabled != null && onToggleSound != null) {
        if (needsDivider) {
            SettingsOptionDivider()
        }
        needsDivider = true
        SettingsSwitchRow(
            title = stringResource(R.string.settings_sound_effects_title),
            subtitle = stringResource(R.string.settings_sound_effects_desc),
            checked = isSoundEnabled,
            onCheckedChange = onToggleSound,
            titleColor = titleColor,
            subTextColor = subTextColor,
            switchTestTag = "sound_enabled_switch"
        )

        if (onChangeSoundVolume != null) {
            val pct = (soundVolume * 100f).toInt().coerceIn(10, 100)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_sound_volume_title),
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp,
                        color = if (isSoundEnabled) titleColor else titleColor.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "$pct%",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSoundEnabled) subTextColor else subTextColor.copy(alpha = 0.5f),
                        modifier = Modifier.testTag("sound_volume_value")
                    )
                }
                Slider(
                    value = soundVolume.coerceIn(0.1f, 1.0f),
                    onValueChange = onChangeSoundVolume,
                    onValueChangeFinished = {
                        if (isSoundEnabled) previewSound.playClick()
                    },
                    valueRange = 0.1f..1.0f,
                    enabled = isSoundEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sound_volume_slider")
                )
            }
        }
    }

    if (needsDivider) {
        SettingsOptionDivider()
    }

    SettingsSwitchRow(
        title = stringResource(R.string.settings_haptics_title),
        subtitle = stringResource(R.string.settings_haptics_desc),
        checked = isHapticsEnabled,
        onCheckedChange = onToggleMasterHaptics,
        titleColor = titleColor,
        subTextColor = subTextColor,
        switchTestTag = "master_haptics_switch"
    )

    if (onSelectHapticStrength != null) {
        val trackBg = if (effectiveOledMode) {
            Color(0xFF1A1A1A)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_haptic_strength_title),
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp,
                color = if (isHapticsEnabled) titleColor else titleColor.copy(alpha = 0.5f)
            )
            Surface(
                color = trackBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, subTextColor.copy(alpha = 0.16f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("haptic_strength_selector")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HapticStrength.entries.forEach { strength ->
                        val isSelected = hapticStrength == strength
                        Surface(
                            color = if (isSelected && isHapticsEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else if (isSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            } else {
                                Color.Transparent
                            },
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable(enabled = isHapticsEnabled) {
                                    onSelectHapticStrength(strength)
                                    previewHaptic.performFlagHaptic(strength)
                                }
                                .testTag("haptic_strength_${strength.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = strength.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isSelected -> Color.White.copy(alpha = if (isHapticsEnabled) 1f else 0.7f)
                                        isHapticsEnabled -> titleColor
                                        else -> titleColor.copy(alpha = 0.45f)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AppIconSelectorSection(
    selectedIcon: AppLauncherIcon,
    onSelectIcon: (AppLauncherIcon) -> Unit,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    val cardBg = if (effectiveOledMode) {
        Color(0xFF1A1A1A)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_icon_selector_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column {
            Text(
                text = stringResource(R.string.settings_app_icon_title),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = titleColor
            )
            Text(
                text = stringResource(R.string.settings_app_icon_desc),
                fontSize = 12.sp,
                color = subTextColor
            )
        }

        val rows = remember { AppLauncherIcon.entries.chunked(2) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { rowIcons ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowIcons.forEach { icon ->
                        val isSelected = icon == selectedIcon
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                } else {
                                    cardBg
                                }
                            ),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    subTextColor.copy(alpha = 0.2f)
                                }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 104.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectIcon(icon) }
                                .testTag("app_icon_option_${icon.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = stringResource(R.string.action_selected),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(18.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black)
                                            .border(
                                                width = 1.dp,
                                                color = Color.White.copy(alpha = 0.16f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = icon.foregroundRes),
                                            contentDescription = stringResource(
                                                R.string.settings_app_icon_preview_cd,
                                                stringResource(icon.labelRes)
                                            ),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    scaleX = 1.45f
                                                    scaleY = 1.45f
                                                }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = stringResource(icon.labelRes),
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = titleColor,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (icon == AppLauncherIcon.MEDALLION) {
                                        Text(
                                            text = stringResource(R.string.settings_default_badge),
                                            fontSize = 10.5.sp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                subTextColor
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

