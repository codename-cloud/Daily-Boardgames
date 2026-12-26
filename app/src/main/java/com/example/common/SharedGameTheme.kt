package com.example.common

import android.os.Build
import android.view.RoundedCorner
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
    val isLandscape = rememberIsLandscapeLayout()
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
