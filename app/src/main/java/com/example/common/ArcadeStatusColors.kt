package com.example.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.ColorblindSuccessDark
import com.example.ui.theme.ColorblindSuccessLight
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.LocalIsDarkTheme

/**
 * Semantic status palette shared across home cards, Daily Sweep header pills,
 * stats heatmaps, and dialogs. Adapts consistently for Light, Dark, OLED,
 * and Colorblind modes so "completed", "in progress", and "streak" stay distinct.
 */
data class ArcadeStatusColors(
    val successAccent: Color,
    val successText: Color,
    val successSolid: Color,
    val successBg: Color,
    val successBorder: Color,
    val inProgressSolid: Color,
    val inProgressAccent: Color,
    val inProgressText: Color,
    val inProgressBg: Color,
    val inProgressBorder: Color,
    val streakAccent: Color,
    val streakText: Color,
    val streakBg: Color,
    val streakBorder: Color,
    val freezeAccent: Color,
    val freezeText: Color,
    val sweepGold: Color,
    val sweepText: Color,
    val sweepPartialBg: Color,
    val badgeBackdrop: Color
)

@Composable
fun rememberArcadeStatusColors(
    isOledMode: Boolean = false
): ArcadeStatusColors {
    val isDark = LocalIsDarkTheme.current
    val effectiveDark = isDark || isOledMode
    val colorblindMode = LocalColorblindMode.current

    val successAccent = when {
        colorblindMode && effectiveDark -> ColorblindSuccessDark
        colorblindMode -> ColorblindSuccessLight
        effectiveDark -> Color(0xFF4ADE80)
        else -> Color(0xFF16A34A)
    }
    val successSolid = if (colorblindMode) ColorblindSuccessLight else Color(0xFF16A34A)
    val successText = when {
        colorblindMode -> successAccent
        effectiveDark -> Color(0xFF4ADE80)
        else -> Color(0xFF15803D)
    }

    // Distinct from both green (standard completed) and sky-blue (colorblind completed)
    val inProgressSolid = Color(0xFFB45309) // >= 5.0:1 contrast against white
    val inProgressAccent = if (effectiveDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val inProgressText = if (effectiveDark) Color(0xFFFDE68A) else Color(0xFF92400E)

    val sweepGold = Color(0xFFF59E0B)

    return ArcadeStatusColors(
        successAccent = successAccent,
        successText = successText,
        successSolid = successSolid,
        successBg = successAccent.copy(alpha = if (effectiveDark) 0.16f else 0.12f),
        successBorder = successAccent.copy(alpha = if (effectiveDark) 0.50f else 0.45f),
        inProgressSolid = inProgressSolid,
        inProgressAccent = inProgressAccent,
        inProgressText = inProgressText,
        inProgressBg = inProgressAccent.copy(alpha = if (effectiveDark) 0.16f else 0.12f),
        inProgressBorder = inProgressAccent.copy(alpha = if (effectiveDark) 0.48f else 0.40f),
        streakAccent = if (effectiveDark) Color(0xFFF97316) else Color(0xFFEA580C),
        streakText = if (effectiveDark) Color(0xFFFDBA74) else Color(0xFFC2410C),
        streakBg = Color(0xFFEA580C).copy(alpha = if (effectiveDark) 0.16f else 0.12f),
        streakBorder = Color(0xFFEA580C).copy(alpha = if (effectiveDark) 0.45f else 0.35f),
        freezeAccent = Color(0xFF38BDF8),
        freezeText = if (effectiveDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
        sweepGold = sweepGold,
        sweepText = if (effectiveDark) Color(0xFFFCD34D) else Color(0xFFB45309),
        sweepPartialBg = sweepGold.copy(alpha = if (effectiveDark) 0.30f else 0.28f),
        badgeBackdrop = if (effectiveDark) {
            Color(0xFF0F172A).copy(alpha = 0.88f)
        } else {
            Color.White.copy(alpha = 0.94f)
        }
    )
}

/**
 * Darkens a saturated accent color just enough to ensure white foreground text/icons
 * meet comfortable visual contrast.
 */
fun darkenForWhiteText(color: Color): Color {
    var candidate = color
    repeat(8) {
        if (candidate.luminance() <= 0.17f) return candidate
        candidate = lerp(candidate, Color.Black, 0.12f)
    }
    return candidate
}
