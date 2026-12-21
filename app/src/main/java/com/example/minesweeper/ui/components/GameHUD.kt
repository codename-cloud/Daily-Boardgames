package com.example.minesweeper.ui.components

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.common.AppSettingsStore
import com.example.common.DigitalCounter
import com.example.common.GameBoardTheme
import com.example.common.GameResetButton
import com.example.common.GameStatus
import com.example.common.RestartConfirmationDialog
import com.example.common.rememberGameBoardThemeColors
import com.example.minesweeper.model.Difficulty
import com.example.minesweeper.model.DifficultyType
import com.example.minesweeper.model.InteractionMode
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

@Composable
fun GameHUD(
    status: GameStatus,
    remainingMines: Int,
    timerSeconds: Int,
    currentDifficulty: Difficulty,
    interactionMode: InteractionMode,
    isSoundEnabled: Boolean,
    isOledMode: Boolean = false,
    onResetClick: () -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onToggleExpertOrientation: () -> Unit,
    onToggleInteractionMode: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleOledMode: () -> Unit = {},
    onOpenHapticSettings: () -> Unit,
    onOpenStats: () -> Unit,
    onBackToHome: (() -> Unit)? = null,
    isPaused: Boolean = false,
    onTogglePause: (() -> Unit)? = null,
    zoomScale: Float = 1f,
    onCycleZoom: (() -> Unit)? = null,
    showTimer: Boolean = true,
    showMinesCounter: Boolean = true,
    boardTheme: GameBoardTheme = GameBoardTheme.DEFAULT,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode
    val appSettings by AppSettingsStore.settings.collectAsStateWithLifecycle()
    var showRestartConfirmDialog by remember { mutableStateOf(false) }
    val handleResetAction: () -> Unit = {
        if (status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
            showRestartConfirmDialog = true
        } else {
            onResetClick()
        }
    }
    val hudBackground = when {
        effectiveOled -> Color.Black
        isDark -> Color(0xFF1E293B)
        else -> Color(0xFFF1F5F9)
    }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        // Compact single-row HUD in landscape mode to maximize vertical space for the board
        androidx.compose.ui.layout.Layout(
            modifier = modifier
                .fillMaxWidth()
                .background(hudBackground)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            content = {
                // Left: Back button, Mode switch, Pause, Settings, Stats
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (onBackToHome != null) {
                        IconButton(
                            onClick = onBackToHome,
                            modifier = Modifier.size(48.dp).testTag("back_to_home_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Game Selection",
                                modifier = Modifier.size(20.dp),
                                tint = if (isDark || isOledMode) Color.White else Color(0xFF1E293B)
                            )
                        }
                    }
                    ModeToggleButton(
                        currentMode = interactionMode,
                        isOledMode = isOledMode,
                        onToggle = onToggleInteractionMode
                    )

                    if (onTogglePause != null && (status == GameStatus.RUNNING || isPaused)) {
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier.size(48.dp).testTag("pause_game_button")
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (isPaused) "Resume Game" else "Pause Game",
                                modifier = Modifier.size(20.dp),
                                tint = if (isPaused) MaterialTheme.colorScheme.primary else if (isDark || isOledMode) Color.White else Color(0xFF1E293B)
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenStats,
                        modifier = Modifier.size(48.dp).testTag("stats_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = "Game statistics",
                            modifier = Modifier.size(20.dp),
                            tint = if (isDark || isOledMode) Color.White else Color(0xFF1E293B)
                        )
                    }
                    IconButton(
                        onClick = onOpenHapticSettings,
                        modifier = Modifier.size(48.dp).testTag("haptic_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Game Settings",
                            modifier = Modifier.size(20.dp),
                            tint = if (isDark || isOledMode) Color.White else Color(0xFF1E293B)
                        )
                    }
                }

                // Center: Mines, Smiley, Timer
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    if (showMinesCounter) {
                        DigitalCounter(
                            value = remainingMines,
                            testTag = "counter_mines",
                            label = "MINES",
                            isWarning = remainingMines < 0,
                            isOledMode = isOledMode,
                            compact = true
                        )
                    }
                    GameResetButton(
                        status = status,
                        isOledMode = isOledMode,
                        onClick = handleResetAction
                    )
                    if (showTimer) {
                        DigitalCounter(
                            value = timerSeconds,
                            testTag = "counter_timer",
                            label = "TIME",
                            isTimeFormat = true,
                            isOledMode = isOledMode,
                            compact = true
                        )
                    }
                }

                // Right: Zoom pill + Current difficulty indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    if (onCycleZoom != null) {
                        MinesweeperZoomChip(
                            zoomScale = zoomScale,
                            isOledMode = isOledMode,
                            onClick = onCycleZoom
                        )
                    }
                    Text(
                        text = currentDifficulty.name,
                        color = if (isDark || isOledMode) Color(0xFF94A3B8) else Color(0xFF475569),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
        ) { measurables, constraints ->
            val totalWidth = constraints.maxWidth
            val centerPlaceable = measurables[1].measure(constraints.copy(minWidth = 0))
            val maxRightWidth = (totalWidth - centerPlaceable.width).coerceAtLeast(0)
            val rightPlaceable = measurables[2].measure(
                constraints.copy(minWidth = 0, maxWidth = maxRightWidth)
            )
            val idealCenterX = ((totalWidth - centerPlaceable.width) / 2).coerceAtLeast(0)
            val maxCenterXForRight = (totalWidth - centerPlaceable.width - rightPlaceable.width).coerceAtLeast(0)
            val leftNaturalWidth = measurables[0].maxIntrinsicWidth(constraints.maxHeight)
            val centerX = minOf(maxOf(idealCenterX, leftNaturalWidth), maxCenterXForRight)
            val leftPlaceable = measurables[0].measure(
                constraints.copy(minWidth = 0, maxWidth = centerX.coerceAtLeast(0))
            )
            val height = maxOf(leftPlaceable.height, centerPlaceable.height, rightPlaceable.height)
            layout(totalWidth, height) {
                leftPlaceable.placeRelative(0, (height - leftPlaceable.height) / 2)
                centerPlaceable.placeRelative(centerX, (height - centerPlaceable.height) / 2)
                rightPlaceable.placeRelative(totalWidth - rightPlaceable.width, (height - rightPlaceable.height) / 2)
            }
        }
    } else {
        // Portrait Layout: Top nav + status bar, LED counters + Smiley, and Difficulty + Mode strip
        val primaryText = if (isDark || isOledMode) Color.White else Color(0xFF0F172A)
        val secondaryText = if (isOledMode) Color(0xFF94A3B8) else if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)

        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(hudBackground)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Back, Title, Daily Streak, Settings, Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onBackToHome != null) {
                        IconButton(
                            onClick = onBackToHome,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("back_to_home_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Game Selection",
                                tint = primaryText
                            )
                        }
                    }

                    Text(
                        text = "Minesweeper",
                        color = primaryText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = if (onBackToHome == null) 4.dp else 0.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onTogglePause != null && (status == GameStatus.RUNNING || isPaused)) {
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pause_game_button")
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (isPaused) "Resume Game" else "Pause Game",
                                tint = if (isPaused) MaterialTheme.colorScheme.primary else primaryText
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenStats,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("stats_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = "Game statistics",
                            tint = primaryText
                        )
                    }

                    IconButton(
                        onClick = onOpenHapticSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("haptic_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Game Settings",
                            tint = primaryText
                        )
                    }
                }
            }

            // Middle Row: Digital Mines Counter, Smiley Reset, Digital Timer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                if (showMinesCounter) {
                    DigitalCounter(
                        value = remainingMines,
                        testTag = "counter_mines",
                        label = "MINES",
                        isWarning = remainingMines < 0,
                        isOledMode = isOledMode,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 7.dp)
                    )
                }

                GameResetButton(
                    status = status,
                    isOledMode = isOledMode,
                    onClick = handleResetAction,
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                if (showTimer) {
                    DigitalCounter(
                        value = timerSeconds,
                        testTag = "counter_timer",
                        label = "TIME",
                        isTimeFormat = true,
                        isOledMode = isOledMode,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 7.dp)
                    )
                }
            }

            // Sub Row: Active Difficulty, Zoom Chip & Dig/Flag Mode Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .padding(top = 2.dp, bottom = 0.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${currentDifficulty.name} · ${currentDifficulty.cols}×${currentDifficulty.rows}",
                    color = secondaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                        .testTag("minesweeper_difficulty_label")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onCycleZoom != null) {
                        MinesweeperZoomChip(
                            zoomScale = zoomScale,
                            isOledMode = isOledMode,
                            onClick = onCycleZoom
                        )
                    }
                    ModeToggleButton(
                        currentMode = interactionMode,
                        isOledMode = isOledMode,
                        onToggle = onToggleInteractionMode
                    )
                }
            }
        }
    }

    if (showRestartConfirmDialog) {
        RestartConfirmationDialog(
            gameTitle = "Minesweeper",
            isOledMode = isOledMode,
            onConfirm = {
                showRestartConfirmDialog = false
                onResetClick()
            },
            onDismiss = { showRestartConfirmDialog = false }
        )
    }
}

@Composable
private fun DifficultyPill(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val isDark = LocalIsDarkTheme.current
    val activeBg = if (isDark) Color(0xFF2563EB) else Color(0xFF1D4ED8)
    val inactiveBg = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val activeText = Color.White
    val inactiveText = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155)

    Box(
        modifier = Modifier
            .padding(horizontal = 3.dp)
            .testTag(testTag)
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) activeBg else inactiveBg)
            .clickable(
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (selected) activeText else inactiveText,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun ModeToggleButton(
    currentMode: InteractionMode,
    isOledMode: Boolean = false,
    onToggle: () -> Unit
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(
                role = Role.Button,
                onClickLabel = "Toggle Dig or Flag mode",
                onClick = onToggle
            )
            .testTag("mode_toggle_button"),
        contentAlignment = Alignment.Center
    ) {
        MinesweeperModeTogglePill(
            currentMode = currentMode,
            isOledMode = isOledMode
        )
    }
}

@Composable
fun MinesweeperModeTogglePill(
    currentMode: InteractionMode,
    isOledMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode
    val useDarkPalette = isDark || effectiveOled
    val isDig = currentMode == InteractionMode.DIG

    val trackColor = when {
        effectiveOled -> Color(0xFF161616)
        isDark -> Color(0xFF0F172A)
        else -> Color(0xFFE2E8F0)
    }
    val inactiveLabelColor = if (useDarkPalette) Color(0xFF94A3B8) else Color(0xFF64748B)

    val digBg by animateColorAsState(
        targetValue = if (isDig) Color(0xFF2563EB) else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "dig_segment_bg"
    )
    val flagBg by animateColorAsState(
        targetValue = if (!isDig) Color(0xFFDC2626) else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "flag_segment_bg"
    )
    val digLabelColor by animateColorAsState(
        targetValue = if (isDig) Color.White else inactiveLabelColor,
        animationSpec = tween(durationMillis = 180),
        label = "dig_label_color"
    )
    val flagLabelColor by animateColorAsState(
        targetValue = if (!isDig) Color.White else inactiveLabelColor,
        animationSpec = tween(durationMillis = 180),
        label = "flag_label_color"
    )
    val digIconColor by animateColorAsState(
        targetValue = if (isDig) Color.White else if (useDarkPalette) Color(0xFF60A5FA) else Color(0xFF2563EB),
        animationSpec = tween(durationMillis = 180),
        label = "dig_icon_color"
    )
    val flagIconColor by animateColorAsState(
        targetValue = if (!isDig) Color.White else Color(0xFFEF4444),
        animationSpec = tween(durationMillis = 180),
        label = "flag_icon_color"
    )

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(trackColor)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(digBg)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MinesweeperDigIcon(
                    color = digIconColor,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "DIG",
                    color = digLabelColor,
                    fontSize = 11.5.sp,
                    letterSpacing = 0.4.sp,
                    fontWeight = if (isDig) FontWeight.Bold else FontWeight.SemiBold
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(flagBg)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MinesweeperFlagIcon(
                    color = flagIconColor,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "FLAG",
                    color = flagLabelColor,
                    fontSize = 11.5.sp,
                    letterSpacing = 0.4.sp,
                    fontWeight = if (!isDig) FontWeight.Bold else FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun MinesweeperZoomChip(
    zoomScale: Float,
    isOledMode: Boolean,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode
    val isZoomed = zoomScale > 1.02f
    val tenths = (zoomScale * 10f).roundToInt()
    val label = if (tenths % 10 == 0) "${tenths / 10}×" else "${tenths / 10f}×"
    val bg = when {
        isZoomed -> Color(0xFF2563EB)
        effectiveOled -> Color(0xFF161616)
        isDark -> Color(0xFF0F172A)
        else -> Color(0xFFE2E8F0)
    }
    val fg = when {
        isZoomed -> Color.White
        isDark || effectiveOled -> Color(0xFFCBD5E1)
        else -> Color(0xFF334155)
    }

    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Cycle Minesweeper board zoom" }
            .testTag("minesweeper_zoom_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(bg)
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = if (zoomScale >= 1.75f) Icons.Default.ZoomOut else Icons.Default.ZoomIn,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                color = fg,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MinesweeperDigIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height)
        val ox = (size.width - s) / 2f
        val oy = (size.height - s) / 2f
        val strokeWidth = (s * 0.14f).coerceAtLeast(1.2.dp.toPx())

        // Pickaxe handle
        drawLine(
            color = color,
            start = Offset(ox + s * 0.18f, oy + s * 0.82f),
            end = Offset(ox + s * 0.69f, oy + s * 0.31f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        // Curved pickaxe head
        val headPath = Path().apply {
            moveTo(ox + s * 0.34f, oy + s * 0.16f)
            quadraticTo(
                ox + s * 0.66f,
                oy + s * 0.25f,
                ox + s * 0.84f,
                oy + s * 0.66f
            )
        }
        drawPath(
            path = headPath,
            color = color,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

