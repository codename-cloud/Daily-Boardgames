package com.example.common

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.cards.CardBackTheme
import com.example.cards.CardTableFelt
import com.example.home.GameDestination
import com.example.ui.theme.LocalIsDarkTheme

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
