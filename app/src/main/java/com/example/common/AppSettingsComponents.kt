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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.cards.CardBackTheme
import com.example.cards.CardTableFelt
import com.example.home.GameDestination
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
                contentDescription = "Open $title",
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
        ThemeMode.SYSTEM -> "Follows your device appearance"
        ThemeMode.LIGHT -> "Always use light appearance"
        ThemeMode.DARK -> "Always use dark appearance"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column {
            Text(
                text = "Appearance",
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
                    ThemeMode.SYSTEM to "System",
                    ThemeMode.LIGHT to "Light",
                    ThemeMode.DARK to "Dark"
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
        title = "OLED Pure Black Mode",
        subtitle = if (canUseOled) {
            "Pure #000000 theme when dark mode is active"
        } else {
            "Select System or Dark appearance to use OLED Pure Black"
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
internal fun HideStatusBarSection(
    mode: HideStatusBarMode,
    onSelectMode: (HideStatusBarMode) -> Unit,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    val subtitleText = when (mode) {
        HideStatusBarMode.OFF -> "Always show the system status bar"
        HideStatusBarMode.LANDSCAPE -> "Hide the status bar during games in landscape"
        HideStatusBarMode.ALWAYS -> "Hide the status bar whenever playing a game"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column {
            Text(
                text = "Hide Status Bar",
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
                                text = option.label,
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
            title = "Sound Effects",
            subtitle = "Play audio cues for moves and wins",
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
                        text = "Sound Volume",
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
        title = "Vibrations & Haptics",
        subtitle = "Enable all tactile feedback",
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
                text = "Haptic Strength",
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
                text = "App Icon",
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = titleColor
            )
            Text(
                text = "Choose how the app icon looks on your home screen",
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
                                        contentDescription = "Selected",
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
                                            contentDescription = "${icon.label} app icon preview",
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
                                        text = icon.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = titleColor,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (icon == AppLauncherIcon.MEDALLION) {
                                        Text(
                                            text = "Default",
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

@Composable
internal fun CardBackThemeSelectorSection(
    selectedTheme: CardBackTheme,
    onSelectTheme: (CardBackTheme) -> Unit,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    val rows = remember { CardBackTheme.entries.chunked(2) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_back_theme_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column {
            Text(
                text = "Card Back Color",
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = titleColor
            )
            Text(
                text = "Customize the card back style for this game",
                fontSize = 12.sp,
                color = subTextColor
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { rowThemes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowThemes.forEach { theme ->
                        val isSelected = selectedTheme == theme
                        val chipBg = if (effectiveOledMode) {
                            if (isSelected) Color(0xFF222222) else Color(0xFF161616)
                        } else {
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                        val chipBorder = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else if (effectiveOledMode) {
                            Color(0xFF333333)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(chipBg)
                                .border(if (isSelected) 1.5.dp else 1.dp, chipBorder, RoundedCornerShape(10.dp))
                                .clickable { onSelectTheme(theme) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("card_back_option_${theme.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(19.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(theme.primaryColor, theme.secondaryColor)
                                        )
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(3.dp))
                            )
                            Text(
                                text = theme.label,
                                fontSize = 12.sp,
                                lineHeight = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (rowThemes.size < 2) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun CardTableFeltSelectorSection(
    selectedFelt: CardTableFelt,
    onSelectFelt: (CardTableFelt) -> Unit,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    val isDark = LocalIsDarkTheme.current
    val rows = remember { CardTableFelt.entries.chunked(2) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("table_felt_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column {
            Text(
                text = "Table Felt Color",
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = titleColor
            )
            Text(
                text = "Customize the tabletop felt background for this game",
                fontSize = 12.sp,
                color = subTextColor
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { rowFelts ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowFelts.forEach { felt ->
                        val isSelected = selectedFelt == felt
                        val chipBg = if (effectiveOledMode) {
                            if (isSelected) Color(0xFF222222) else Color(0xFF161616)
                        } else {
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                        val chipBorder = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else if (effectiveOledMode) {
                            Color(0xFF333333)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        }
                        val swatchColor = when {
                            isDark && effectiveOledMode -> felt.oledBoardColor
                            isDark -> felt.darkBoardColor
                            else -> felt.lightBoardColor
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(chipBg)
                                .border(if (isSelected) 1.5.dp else 1.dp, chipBorder, RoundedCornerShape(10.dp))
                                .clickable { onSelectFelt(felt) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("table_felt_option_${felt.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        1.dp,
                                        if (isDark || felt != CardTableFelt.DEFAULT) Color.White.copy(alpha = 0.45f) else Color(0xFF64748B),
                                        CircleShape
                                    )
                            )
                            Text(
                                text = felt.label,
                                fontSize = 12.sp,
                                lineHeight = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (rowFelts.size < 2) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun GameBoardThemeSelectorSection(
    selectedTheme: GameBoardTheme,
    onSelectTheme: (GameBoardTheme) -> Unit,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    val isDark = LocalIsDarkTheme.current
    val rows = remember { GameBoardTheme.entries.chunked(2) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_board_theme_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column {
            Text(
                text = "Board Theme",
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = titleColor
            )
            Text(
                text = "Customize the board palette and accent color for this game",
                fontSize = 12.sp,
                color = subTextColor
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { rowThemes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowThemes.forEach { theme ->
                        val isSelected = selectedTheme == theme
                        val chipBg = if (effectiveOledMode) {
                            if (isSelected) Color(0xFF222222) else Color(0xFF161616)
                        } else {
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                        val chipBorder = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else if (effectiveOledMode) {
                            Color(0xFF333333)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        }
                        val swatchSurface = if (isDark) theme.swatchDark else theme.swatchLight
                        val swatchAccent = if (isDark) theme.darkInkAccent else theme.lightSolidAccent
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(chipBg)
                                .border(if (isSelected) 1.5.dp else 1.dp, chipBorder, RoundedCornerShape(10.dp))
                                .clickable { onSelectTheme(theme) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("game_board_theme_option_${theme.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(swatchSurface, swatchAccent)
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        if (isDark || theme != GameBoardTheme.DEFAULT) {
                                            Color.White.copy(alpha = 0.45f)
                                        } else {
                                            Color(0xFF64748B)
                                        },
                                        CircleShape
                                    )
                            )
                            Text(
                                text = theme.label,
                                fontSize = 12.sp,
                                lineHeight = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (rowThemes.size < 2) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeOrderAndDailyWinsSection(
    gameOrder: List<GameDestination>,
    dailyWinsGames: Set<GameDestination>,
    onToggleDailyWinsGame: (GameDestination, Boolean) -> Unit,
    onMoveGameOrder: ((GameDestination, Int) -> Unit)?,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    val orderedGames = remember(gameOrder) {
        val unique = gameOrder.distinct()
        unique + GameDestination.entries.filterNot { it in unique }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_wins_settings_section"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = if (onMoveGameOrder != null) "Home Order & Daily Wins" else "Daily Wins Tracker",
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = titleColor
        )
        Text(
            text = if (onMoveGameOrder != null) {
                "Reorder games on the home screen and toggle Daily Wins"
            } else {
                "Choose which games count toward Daily Wins & Daily Sweep"
            },
            fontSize = 12.sp,
            color = subTextColor
        )

        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (effectiveOledMode) {
                    Color(0xFF1E1E1E)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                }
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                orderedGames.forEachIndexed { index, game ->
                    val isIncluded = game in dailyWinsGames
                    val canToggleOff = !(isIncluded && dailyWinsGames.size <= 1)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = gameTitleFor(game),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 4.dp)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            if (onMoveGameOrder != null) {
                                val canMoveUp = index > 0
                                val canMoveDown = index < orderedGames.lastIndex
                                IconButton(
                                    onClick = { onMoveGameOrder(game, -1) },
                                    enabled = canMoveUp,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("move_game_up_${game.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = "Move ${gameTitleFor(game)} up",
                                        tint = if (canMoveUp) titleColor else subTextColor.copy(alpha = 0.28f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveGameOrder(game, 1) },
                                    enabled = canMoveDown,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("move_game_down_${game.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Move ${gameTitleFor(game)} down",
                                        tint = if (canMoveDown) titleColor else subTextColor.copy(alpha = 0.28f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Switch(
                                checked = isIncluded,
                                enabled = canToggleOff,
                                onCheckedChange = { checked ->
                                    onToggleDailyWinsGame(game, checked)
                                },
                                modifier = Modifier.testTag("daily_wins_toggle_${game.name.lowercase()}")
                            )
                        }
                    }
                    if (index < orderedGames.lastIndex) {
                        HorizontalDivider(
                            color = subTextColor.copy(alpha = 0.14f)
                        )
                    }
                }
            }
        }

        if (dailyWinsGames.size <= 1) {
            Text(
                text = "At least 1 game must remain active.",
                fontSize = 11.sp,
                color = subTextColor
            )
        }
    }
}

@Composable
internal fun TutorialActionButton(
    label: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("watch_tutorial_button"),
        shape = RoundedCornerShape(10.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
            contentDescription = null,
            modifier = Modifier.padding(end = 6.dp)
        )
        Text(
            text = label,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun AppUpdatesActionButton(
    availableTag: String?,
    onClick: () -> Unit
) {
    val hasUpdate = availableTag != null
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("open_app_updates_button"),
        shape = RoundedCornerShape(10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.SystemUpdate,
            contentDescription = null,
            tint = if (hasUpdate) Color(0xFF22C55E) else MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 6.dp)
        )
        Text(
            text = if (hasUpdate) {
                "Update Available ($availableTag)"
            } else {
                "GitHub Updates (v${BuildConfig.VERSION_NAME})"
            },
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun ResetDailyStreaksSection(
    streaksJustReset: Boolean,
    subTextColor: Color,
    onRequestConfirm: () -> Unit
) {
    OutlinedButton(
        onClick = onRequestConfirm,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("reset_all_daily_streaks_button"),
        shape = RoundedCornerShape(10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.RestartAlt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(end = 6.dp)
        )
        Text(
            text = "Reset All Daily Streaks",
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.SemiBold
        )
    }

    if (streaksJustReset) {
        Text(
            text = "All daily streaks have been reset.",
            fontSize = 12.sp,
            color = subTextColor,
            modifier = Modifier
                .padding(top = 6.dp)
                .testTag("streaks_reset_confirmation_text")
        )
    }
}

@Composable
internal fun BackupRestoreSection(
    statusMessage: String?,
    statusIsError: Boolean,
    titleColor: Color,
    subTextColor: Color,
    onExportClick: () -> Unit,
    onRestoreClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("backup_restore_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column {
            Text(
                text = "Backup & Restore",
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = titleColor
            )
            Text(
                text = "Save or restore your streaks, stats, and settings as a file",
                fontSize = 12.sp,
                color = subTextColor
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onExportClick,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("export_backup_button"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CloudUpload,
                    contentDescription = null,
                    modifier = Modifier
                        .size(18.dp)
                        .padding(end = 4.dp)
                )
                Text(
                    text = "Export",
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            OutlinedButton(
                onClick = onRestoreClick,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("restore_backup_button"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CloudDownload,
                    contentDescription = null,
                    modifier = Modifier
                        .size(18.dp)
                        .padding(end = 4.dp)
                )
                Text(
                    text = "Restore",
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
        if (!statusMessage.isNullOrBlank()) {
            Text(
                text = statusMessage,
                fontSize = 12.sp,
                color = if (statusIsError) MaterialTheme.colorScheme.error else Color(0xFF16A34A),
                modifier = Modifier.testTag("backup_status_message")
            )
        }
    }
}
