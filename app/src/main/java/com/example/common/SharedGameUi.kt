package com.example.common

import android.content.res.Configuration
import android.os.Build
import android.view.RoundedCorner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.home.GameDestination
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.sqrt

@Composable
fun Modifier.gameHudInsetsPadding(): Modifier {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val view = LocalView.current
    val appSettings by AppSettingsStore.settings.collectAsStateWithLifecycle()
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val expectStatusBarHidden = appSettings.shouldHideStatusBar(inGame = true, isLandscape = isLandscape)

    val safeAreaInsets = if (expectStatusBarHidden) {
        WindowInsets.navigationBars.union(WindowInsets.displayCutout)
    } else {
        WindowInsets.systemBars.union(WindowInsets.displayCutout)
    }
    val topPx = safeAreaInsets.getTop(density)
    val leftPx = safeAreaInsets.getLeft(density, layoutDirection)
    val rightPx = safeAreaInsets.getRight(density, layoutDirection)
    val statusBarTopPx = WindowInsets.statusBars.getTop(density)

    var extraTopDp = 0.dp
    var extraLeftDp = 0.dp
    var extraRightDp = 0.dp

    if (expectStatusBarHidden || statusBarTopPx == 0) {
        val minVerticalClearancePx = with(density) { 4.dp.toPx() }
        val effectiveTopPx = maxOf(topPx.toFloat(), minVerticalClearancePx)
        extraTopDp = with(density) { (effectiveTopPx - topPx).coerceAtLeast(0f).toDp() }

        val assumedCornerRadiusPx = with(density) { 32.dp.toPx() }
        val cornerCushionPx = with(density) { 4.dp.toPx() }

        val (topLeftRadiusPx, topRightRadiusPx) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val rootInsets = view.rootWindowInsets
            val leftR = rootInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius ?: 0
            val rightR = rootInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius ?: 0
            (if (leftR > 0) leftR.toFloat() else assumedCornerRadiusPx) to
                (if (rightR > 0) rightR.toFloat() else assumedCornerRadiusPx)
        } else {
            assumedCornerRadiusPx to assumedCornerRadiusPx
        }

        fun cornerHorizontalClearancePx(cornerRadiusPx: Float): Float {
            if (effectiveTopPx >= cornerRadiusPx) return 0f
            val dy = cornerRadiusPx - effectiveTopPx
            val dx = cornerRadiusPx - sqrt((cornerRadiusPx * cornerRadiusPx - dy * dy).coerceAtLeast(0f))
            return dx + cornerCushionPx
        }

        val targetLeftPx = cornerHorizontalClearancePx(topLeftRadiusPx)
        val targetRightPx = cornerHorizontalClearancePx(topRightRadiusPx)

        extraLeftDp = with(density) { (targetLeftPx - leftPx).coerceAtLeast(0f).toDp() }
        extraRightDp = with(density) { (targetRightPx - rightPx).coerceAtLeast(0f).toDp() }
    }

    return this
        .windowInsetsPadding(
            safeAreaInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        )
        .padding(
            top = extraTopDp,
            start = if (layoutDirection == LayoutDirection.Ltr) extraLeftDp else extraRightDp,
            end = if (layoutDirection == LayoutDirection.Ltr) extraRightDp else extraLeftDp
        )
}

data class ArcadeThemeColors(
    val screenBackground: Color,
    val hudBackground: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val pillInactiveBg: Color,
    val pillInactiveText: Color,
    val pillActiveBg: Color,
    val dialogSurface: Color
)

@Composable
fun rememberArcadeThemeColors(
    isOledMode: Boolean,
    boardTheme: GameBoardTheme = GameBoardTheme.DEFAULT
): ArcadeThemeColors {
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode
    val resolvedBoard = if (boardTheme != GameBoardTheme.DEFAULT) {
        rememberGameBoardThemeColors(boardTheme, isOledMode)
    } else {
        null
    }
    return ArcadeThemeColors(
        screenBackground = when {
            resolvedBoard != null -> resolvedBoard.screenBackground
            effectiveOled -> Color.Black
            isDark -> Color(0xFF0F172A)
            else -> Color(0xFFE2E8F0)
        },
        hudBackground = when {
            effectiveOled -> Color.Black
            isDark -> Color(0xFF1E293B)
            else -> Color(0xFFF1F5F9)
        },
        cardBackground = when {
            resolvedBoard != null -> resolvedBoard.surfaceBackground
            effectiveOled -> Color(0xFF0A0A0A)
            isDark -> Color(0xFF1E293B)
            else -> Color.White
        },
        cardBorder = when {
            resolvedBoard != null -> resolvedBoard.borderColor
            effectiveOled -> Color(0xFF262626)
            isDark -> Color(0xFF334155)
            else -> Color(0xFFCBD5E1)
        },
        primaryText = if (isDark || effectiveOled) Color.White else Color(0xFF0F172A),
        secondaryText = if (effectiveOled) Color(0xFF94A3B8) else if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
        pillInactiveBg = when {
            resolvedBoard != null -> resolvedBoard.surfaceAltBackground
            effectiveOled -> Color(0xFF171717)
            isDark -> Color(0xFF334155)
            else -> Color(0xFFE2E8F0)
        },
        pillInactiveText = if (isDark || effectiveOled) Color(0xFFCBD5E1) else Color(0xFF334155),
        pillActiveBg = resolvedBoard?.solidAccent
            ?: if (isDark || effectiveOled) Color(0xFF2563EB) else Color(0xFF1D4ED8),
        dialogSurface = when {
            effectiveOled -> Color(0xFF121212)
            isDark -> Color(0xFF1E293B)
            else -> Color.White
        }
    )
}

/**
 * Minesweeper-style top HUD shared by arcade games:
 * - Top row: Left LED counter, center Smiley reset button, right LED timer
 * - Action row: Back to menu, game title, Settings, Stats
 */
@Composable
fun ArcadeGameHUD(
    title: String,
    leftCounterValue: Int,
    leftCounterTag: String,
    timerSeconds: Int,
    status: GameStatus,
    isOledMode: Boolean,
    onBackClick: () -> Unit,
    onResetClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStats: () -> Unit,
    modifier: Modifier = Modifier,
    onReplayDeal: (() -> Unit)? = null,
    boardTheme: GameBoardTheme = GameBoardTheme.DEFAULT,
    isPaused: Boolean = false,
    onTogglePause: (() -> Unit)? = null,
    showTimer: Boolean = true,
    showLeftCounter: Boolean = true,
    leftCounterLabel: String = "LEFT",
    leftCounterIsWarning: Boolean = false,
    landscapeActionsContent: (@Composable RowScope.() -> Unit)? = null,
    subRowLeftContent: (@Composable RowScope.(isCondensed: Boolean) -> Unit)? = null,
    subRowRightContent: (@Composable RowScope.(isCondensed: Boolean) -> Unit)? = null,
    subRowContent: (@Composable () -> Unit)? = null
) {
    val colors = rememberArcadeThemeColors(isOledMode, boardTheme)
    val appSettings by AppSettingsStore.settings.collectAsStateWithLifecycle()
    var showRestartConfirmDialog by remember { mutableStateOf(false) }
    val handleResetAction: () -> Unit = {
        when {
            onReplayDeal != null && status != GameStatus.READY -> showRestartConfirmDialog = true
            status == GameStatus.RUNNING && appSettings.confirmRestartInProgress -> showRestartConfirmDialog = true
            else -> onResetClick()
        }
    }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        // Single-row compact HUD in landscape to maximize vertical board space
        Layout(
            modifier = modifier
                .fillMaxWidth()
                .background(colors.hudBackground)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            content = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("back_to_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Game Selection",
                            modifier = Modifier.size(20.dp),
                            tint = colors.primaryText
                        )
                    }

                    Text(
                        text = title,
                        color = colors.primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .weight(1f, fill = false)
                    )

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
                                modifier = Modifier.size(20.dp),
                                tint = if (isPaused) MaterialTheme.colorScheme.primary else colors.primaryText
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
                            modifier = Modifier.size(20.dp),
                            tint = colors.primaryText
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("game_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Game Settings",
                            modifier = Modifier.size(20.dp),
                            tint = colors.primaryText
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    if (showLeftCounter) {
                        DigitalCounter(
                            value = leftCounterValue,
                            testTag = leftCounterTag,
                            label = leftCounterLabel,
                            isWarning = leftCounterIsWarning,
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

                if (landscapeActionsContent != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)
                    ) {
                        landscapeActionsContent()
                    }
                }
            }
        ) { measurables, constraints ->
            val totalWidth = constraints.maxWidth
            val centerPlaceable = measurables[1].measure(constraints.copy(minWidth = 0))
            val maxRightWidth = (totalWidth - centerPlaceable.width).coerceAtLeast(0)
            val rightPlaceable = measurables.getOrNull(2)?.measure(
                constraints.copy(minWidth = 0, maxWidth = maxRightWidth)
            )
            val rightWidth = rightPlaceable?.width ?: 0
            val idealCenterX = ((totalWidth - centerPlaceable.width) / 2).coerceAtLeast(0)
            val maxCenterXForRight = (totalWidth - centerPlaceable.width - rightWidth).coerceAtLeast(0)
            val leftNaturalWidth = measurables[0].maxIntrinsicWidth(constraints.maxHeight)
            val centerX = minOf(maxOf(idealCenterX, leftNaturalWidth), maxCenterXForRight)
            val leftPlaceable = measurables[0].measure(
                constraints.copy(minWidth = 0, maxWidth = centerX.coerceAtLeast(0))
            )
            val height = maxOf(
                leftPlaceable.height,
                centerPlaceable.height,
                rightPlaceable?.height ?: 0
            )
            layout(totalWidth, height) {
                leftPlaceable.placeRelative(0, (height - leftPlaceable.height) / 2)
                centerPlaceable.placeRelative(centerX, (height - centerPlaceable.height) / 2)
                rightPlaceable?.placeRelative(totalWidth - rightWidth, (height - rightPlaceable.height) / 2)
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(colors.hudBackground)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Navigation + Quick settings bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("back_to_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Game Selection",
                            tint = colors.primaryText
                        )
                    }

                    Text(
                        text = title,
                        color = colors.primaryText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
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
                                tint = if (isPaused) MaterialTheme.colorScheme.primary else colors.primaryText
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
                            tint = colors.primaryText
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("game_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Game Settings",
                            tint = colors.primaryText
                        )
                    }
                }
            }

            val hasCountersRow = showLeftCounter || showTimer
            val hasStructuredSubRow =
                subRowLeftContent != null || subRowRightContent != null
            if (hasCountersRow) {
                // Modern pill counters row
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    if (showLeftCounter) {
                        DigitalCounter(
                            value = leftCounterValue,
                            testTag = leftCounterTag,
                            label = leftCounterLabel,
                            isWarning = leftCounterIsWarning,
                            isOledMode = isOledMode,
                            modifier = Modifier.align(Alignment.CenterStart)
                        )
                    }

                    if (showTimer) {
                        DigitalCounter(
                            value = timerSeconds,
                            testTag = "counter_timer",
                            label = "TIME",
                            isTimeFormat = true,
                            isOledMode = isOledMode,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                }
            }

            if (hasStructuredSubRow) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        subRowLeftContent?.invoke(this, true)
                    }
                    Box(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GameResetButton(
                            status = status,
                            isOledMode = isOledMode,
                            onClick = handleResetAction
                        )
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        subRowRightContent?.invoke(this, true)
                    }
                }
            } else if (subRowContent != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                    ) {
                        subRowContent()
                    }
                    GameResetButton(
                        status = status,
                        isOledMode = isOledMode,
                        onClick = handleResetAction,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GameResetButton(
                        status = status,
                        isOledMode = isOledMode,
                        onClick = handleResetAction
                    )
                }
            }
        }
    }

    if (showRestartConfirmDialog) {
        if (onReplayDeal != null) {
            DealResetDialog(
                gameTitle = title,
                isInProgress = status == GameStatus.RUNNING,
                isOledMode = isOledMode,
                onNewDeal = {
                    showRestartConfirmDialog = false
                    onResetClick()
                },
                onReplayDeal = {
                    showRestartConfirmDialog = false
                    onReplayDeal()
                },
                onDismiss = { showRestartConfirmDialog = false }
            )
        } else {
            RestartConfirmationDialog(
                gameTitle = title,
                isOledMode = isOledMode,
                onConfirm = {
                    showRestartConfirmDialog = false
                    onResetClick()
                },
                onDismiss = { showRestartConfirmDialog = false }
            )
        }
    }
}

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
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(bg)
            .then(
                if (isOledMode && !selected) {
                    Modifier.border(1.dp, Color(0xFF262626), RoundedCornerShape(15.dp))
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
    contentDescriptionLabel: String = "Switch mode: $label",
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
                .clip(RoundedCornerShape(14.dp))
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
                    .height(28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(pillBg)
                    .border(1.dp, pillBorder, RoundedCornerShape(14.dp))
                    .padding(start = 10.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    color = textColor,
                    fontSize = 11.5.sp,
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
                                contentDescription = "Selected",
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

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                onClickLabel = "Toggle $checkedLabel (${if (checked) "On" else "Off"})",
                onClick = onToggle
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .height(28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(bgColor)
                .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                .padding(horizontal = 9.dp),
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
                fontSize = 11.5.sp,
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

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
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
                        onClickLabel = "Auto-Finish game",
                        onClick = onClick
                    )
                    .padding(horizontal = 20.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Auto-Finish",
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

@Composable
fun rememberNextDailyGame(excluding: GameDestination): GameDestination? {
    val settings by AppSettingsStore.settings.collectAsStateWithLifecycle()
    val dailyStreaks by AppSettingsStore.dailyStreaks.collectAsStateWithLifecycle()
    return remember(excluding, settings.gameOrder, settings.dailyWinsGames, dailyStreaks) {
        val ordered = settings.gameOrder.distinct() +
            GameDestination.entries.filterNot { it in settings.gameOrder }
        ordered.firstOrNull { game ->
            game != excluding &&
                game in settings.dailyWinsGames &&
                dailyStreaks[game]?.isWinAwardedToday != true
        }
    }
}


