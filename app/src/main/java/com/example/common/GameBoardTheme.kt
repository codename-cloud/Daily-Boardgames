package com.example.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LocalIsDarkTheme

enum class GameBoardTheme(
    val label: String,
    val swatchLight: Color,
    val swatchDark: Color,
    val lightScreenBg: Color,
    val lightHudBg: Color,
    val lightSurfaceBg: Color,
    val lightSurfaceAltBg: Color,
    val lightPeerBg: Color,
    val lightCoveredBg: Color,
    val lightBorder: Color,
    val lightMajorBorder: Color,
    val lightSolidAccent: Color,
    val lightInkAccent: Color,
    val darkScreenBg: Color,
    val darkHudBg: Color,
    val darkSurfaceBg: Color,
    val darkSurfaceAltBg: Color,
    val darkPeerBg: Color,
    val darkCoveredBg: Color,
    val darkBorder: Color,
    val darkMajorBorder: Color,
    val darkSolidAccent: Color,
    val darkInkAccent: Color,
    val oledSurfaceBg: Color,
    val oledSurfaceAltBg: Color,
    val oledPeerBg: Color,
    val oledCoveredBg: Color,
    val oledBorder: Color,
    val oledMajorBorder: Color
) {
    DEFAULT(
        label = "Classic Slate",
        swatchLight = Color(0xFFE2E8F0),
        swatchDark = Color(0xFF0F172A),
        lightScreenBg = Color(0xFFE2E8F0),
        lightHudBg = Color(0xFFF1F5F9),
        lightSurfaceBg = Color(0xFFF8FAFC),
        lightSurfaceAltBg = Color(0xFFE9EFF6),
        lightPeerBg = Color(0xFFDFE7F1),
        lightCoveredBg = Color(0xFFCBD5E1),
        lightBorder = Color(0xFF94A3B8),
        lightMajorBorder = Color(0xFF334155),
        lightSolidAccent = Color(0xFF1D4ED8),
        lightInkAccent = Color(0xFF1D4ED8),
        darkScreenBg = Color(0xFF0F172A),
        darkHudBg = Color(0xFF1E293B),
        darkSurfaceBg = Color(0xFF1E293B),
        darkSurfaceAltBg = Color(0xFF253042),
        darkPeerBg = Color(0xFF283548),
        darkCoveredBg = Color(0xFF334155),
        darkBorder = Color(0xFF475569),
        darkMajorBorder = Color(0xFF94A3B8),
        darkSolidAccent = Color(0xFF2563EB),
        darkInkAccent = Color(0xFF60A5FA),
        oledSurfaceBg = Color(0xFF0E131D),
        oledSurfaceAltBg = Color(0xFF151C29),
        oledPeerBg = Color(0xFF1A2434),
        oledCoveredBg = Color(0xFF273244),
        oledBorder = Color(0xFF334155),
        oledMajorBorder = Color(0xFF64748B)
    ),
    WARM_PAPER(
        label = "Warm Paper",
        swatchLight = Color(0xFFEADBC4),
        swatchDark = Color(0xFF3B2E22),
        lightScreenBg = Color(0xFFEFE5D5),
        lightHudBg = Color(0xFFF8F1E5),
        lightSurfaceBg = Color(0xFFFCF8F0),
        lightSurfaceAltBg = Color(0xFFF2E8D8),
        lightPeerBg = Color(0xFFE5D7C0),
        lightCoveredBg = Color(0xFFD8C8AE),
        lightBorder = Color(0xFFC4B193),
        lightMajorBorder = Color(0xFF6B5942),
        lightSolidAccent = Color(0xFFB45309),
        lightInkAccent = Color(0xFFB45309),
        darkScreenBg = Color(0xFF1A1511),
        darkHudBg = Color(0xFF241D17),
        darkSurfaceBg = Color(0xFF261F19),
        darkSurfaceAltBg = Color(0xFF312820),
        darkPeerBg = Color(0xFF3D3127),
        darkCoveredBg = Color(0xFF44372C),
        darkBorder = Color(0xFF57473A),
        darkMajorBorder = Color(0xFFA8937A),
        darkSolidAccent = Color(0xFFB45309),
        darkInkAccent = Color(0xFFF59E0B),
        oledSurfaceBg = Color(0xFF1F1711),
        oledSurfaceAltBg = Color(0xFF2B2017),
        oledPeerBg = Color(0xFF3A2B1F),
        oledCoveredBg = Color(0xFF473526),
        oledBorder = Color(0xFF69503B),
        oledMajorBorder = Color(0xFFB39574)
    ),
    SAGE(
        label = "Sage Meadow",
        swatchLight = Color(0xFFCCE3D5),
        swatchDark = Color(0xFF14532D),
        lightScreenBg = Color(0xFFDCEBE2),
        lightHudBg = Color(0xFFEDF6F0),
        lightSurfaceBg = Color(0xFFF5FAF7),
        lightSurfaceAltBg = Color(0xFFE4F1E9),
        lightPeerBg = Color(0xFFCEE3D6),
        lightCoveredBg = Color(0xFFB8D4C3),
        lightBorder = Color(0xFF99BA9F),
        lightMajorBorder = Color(0xFF3A5E4B),
        lightSolidAccent = Color(0xFF047857),
        lightInkAccent = Color(0xFF047857),
        darkScreenBg = Color(0xFF0D1E17),
        darkHudBg = Color(0xFF132A20),
        darkSurfaceBg = Color(0xFF152C22),
        darkSurfaceAltBg = Color(0xFF1B372B),
        darkPeerBg = Color(0xFF224637),
        darkCoveredBg = Color(0xFF274A3B),
        darkBorder = Color(0xFF345E4C),
        darkMajorBorder = Color(0xFF72A68E),
        darkSolidAccent = Color(0xFF059669),
        darkInkAccent = Color(0xFF34D399),
        oledSurfaceBg = Color(0xFF10281E),
        oledSurfaceAltBg = Color(0xFF173629),
        oledPeerBg = Color(0xFF204736),
        oledCoveredBg = Color(0xFF275440),
        oledBorder = Color(0xFF3B735A),
        oledMajorBorder = Color(0xFF75B096)
    ),
    OCEAN(
        label = "Ocean Breeze",
        swatchLight = Color(0xFFCAE2F0),
        swatchDark = Color(0xFF114252),
        lightScreenBg = Color(0xFFDCEAF2),
        lightHudBg = Color(0xFFEDF5FA),
        lightSurfaceBg = Color(0xFFF5FAFD),
        lightSurfaceAltBg = Color(0xFFE2EFF7),
        lightPeerBg = Color(0xFFC9E0EE),
        lightCoveredBg = Color(0xFFB4D1E3),
        lightBorder = Color(0xFF93B8CE),
        lightMajorBorder = Color(0xFF36596E),
        lightSolidAccent = Color(0xFF0369A1),
        lightInkAccent = Color(0xFF0369A1),
        darkScreenBg = Color(0xFF0A1B24),
        darkHudBg = Color(0xFF102734),
        darkSurfaceBg = Color(0xFF122B39),
        darkSurfaceAltBg = Color(0xFF183647),
        darkPeerBg = Color(0xFF1F455B),
        darkCoveredBg = Color(0xFF24485E),
        darkBorder = Color(0xFF315D78),
        darkMajorBorder = Color(0xFF72A3BF),
        darkSolidAccent = Color(0xFF0284C7),
        darkInkAccent = Color(0xFF38BDF8),
        oledSurfaceBg = Color(0xFF0E2533),
        oledSurfaceAltBg = Color(0xFF143245),
        oledPeerBg = Color(0xFF1C435B),
        oledCoveredBg = Color(0xFF224F6B),
        oledBorder = Color(0xFF336A8C),
        oledMajorBorder = Color(0xFF70A8C9)
    ),
    INDIGO(
        label = "Midnight Indigo",
        swatchLight = Color(0xFFD6DAFA),
        swatchDark = Color(0xFF272B5E),
        lightScreenBg = Color(0xFFE2E5F6),
        lightHudBg = Color(0xFFF0F2FC),
        lightSurfaceBg = Color(0xFFF7F8FE),
        lightSurfaceAltBg = Color(0xFFE7EAFA),
        lightPeerBg = Color(0xFFD2D7F4),
        lightCoveredBg = Color(0xFFBEC5EB),
        lightBorder = Color(0xFF9DA6D6),
        lightMajorBorder = Color(0xFF424A7A),
        lightSolidAccent = Color(0xFF4338CA),
        lightInkAccent = Color(0xFF4338CA),
        darkScreenBg = Color(0xFF121428),
        darkHudBg = Color(0xFF191C38),
        darkSurfaceBg = Color(0xFF1C203D),
        darkSurfaceAltBg = Color(0xFF24294D),
        darkPeerBg = Color(0xFF2E3563),
        darkCoveredBg = Color(0xFF303761),
        darkBorder = Color(0xFF444D80),
        darkMajorBorder = Color(0xFF8C96D6),
        darkSolidAccent = Color(0xFF4F46E5),
        darkInkAccent = Color(0xFF818CF8),
        oledSurfaceBg = Color(0xFF161A36),
        oledSurfaceAltBg = Color(0xFF1E2347),
        oledPeerBg = Color(0xFF2A315E),
        oledCoveredBg = Color(0xFF32396B),
        oledBorder = Color(0xFF4A5491),
        oledMajorBorder = Color(0xFF8792D1)
    ),
    ROSEWOOD(
        label = "Velvet Berry",
        swatchLight = Color(0xFFEED1DC),
        swatchDark = Color(0xFF5B1928),
        lightScreenBg = Color(0xFFF1E2E8),
        lightHudBg = Color(0xFFFAF0F4),
        lightSurfaceBg = Color(0xFFFDF7F9),
        lightSurfaceAltBg = Color(0xFFF4E4EA),
        lightPeerBg = Color(0xFFE7CCD6),
        lightCoveredBg = Color(0xFFD9B6C3),
        lightBorder = Color(0xFFC297A7),
        lightMajorBorder = Color(0xFF6B3E4E),
        lightSolidAccent = Color(0xFFBE123C),
        lightInkAccent = Color(0xFFBE123C),
        darkScreenBg = Color(0xFF1E0F16),
        darkHudBg = Color(0xFF2B151F),
        darkSurfaceBg = Color(0xFF2D1722),
        darkSurfaceAltBg = Color(0xFF3A1F2C),
        darkPeerBg = Color(0xFF4A2738),
        darkCoveredBg = Color(0xFF4D293B),
        darkBorder = Color(0xFF66384E),
        darkMajorBorder = Color(0xFFBA7C95),
        darkSolidAccent = Color(0xFFBE123C),
        darkInkAccent = Color(0xFFFB7185),
        oledSurfaceBg = Color(0xFF26121C),
        oledSurfaceAltBg = Color(0xFF331825),
        oledPeerBg = Color(0xFF452233),
        oledCoveredBg = Color(0xFF52283C),
        oledBorder = Color(0xFF733C56),
        oledMajorBorder = Color(0xFFBD7B98)
    )
}

data class ResolvedBoardThemeColors(
    val theme: GameBoardTheme,
    val isDark: Boolean,
    val effectiveOled: Boolean,
    val screenBackground: Color,
    val hudBackground: Color,
    val surfaceBackground: Color,
    val surfaceAltBackground: Color,
    val peerHighlightBackground: Color,
    val coveredCellBackground: Color,
    val borderColor: Color,
    val majorBorderColor: Color,
    val solidAccent: Color,
    val inkAccent: Color,
    val dockBackground: Color,
    val dockBorder: Color
) {
    val isCustom: Boolean get() = theme != GameBoardTheme.DEFAULT
}

@Composable
fun rememberGameBoardThemeColors(
    theme: GameBoardTheme,
    isOledMode: Boolean
): ResolvedBoardThemeColors {
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode
    val screenBg = when {
        effectiveOled && theme == GameBoardTheme.DEFAULT -> Color.Black
        effectiveOled || isDark -> theme.darkScreenBg
        else -> theme.lightScreenBg
    }
    val hudBg = when {
        effectiveOled -> Color.Black
        isDark -> Color(0xFF1E293B)
        else -> Color(0xFFF1F5F9)
    }
    val surfaceBg = when {
        effectiveOled -> theme.oledSurfaceBg
        isDark -> theme.darkSurfaceBg
        else -> theme.lightSurfaceBg
    }
    val surfaceAltBg = when {
        effectiveOled -> theme.oledSurfaceAltBg
        isDark -> theme.darkSurfaceAltBg
        else -> theme.lightSurfaceAltBg
    }
    val peerBg = when {
        effectiveOled -> theme.oledPeerBg
        isDark -> theme.darkPeerBg
        else -> theme.lightPeerBg
    }
    val coveredBg = when {
        effectiveOled -> theme.oledCoveredBg
        isDark -> theme.darkCoveredBg
        else -> theme.lightCoveredBg
    }
    val border = when {
        effectiveOled -> theme.oledBorder
        isDark -> theme.darkBorder
        else -> theme.lightBorder
    }
    val majorBorder = when {
        effectiveOled -> theme.oledMajorBorder
        isDark -> theme.darkMajorBorder
        else -> theme.lightMajorBorder
    }
    val solidAccent = if (isDark || effectiveOled) theme.darkSolidAccent else theme.lightSolidAccent
    val inkAccent = if (isDark || effectiveOled) theme.darkInkAccent else theme.lightInkAccent
    val dockBg = when {
        effectiveOled -> theme.oledSurfaceBg
        isDark -> theme.darkHudBg
        else -> theme.lightScreenBg
    }
    val dockBorder = when {
        effectiveOled -> theme.oledBorder
        isDark -> theme.darkBorder
        else -> theme.lightBorder
    }

    return ResolvedBoardThemeColors(
        theme = theme,
        isDark = isDark,
        effectiveOled = effectiveOled,
        screenBackground = screenBg,
        hudBackground = hudBg,
        surfaceBackground = surfaceBg,
        surfaceAltBackground = surfaceAltBg,
        peerHighlightBackground = peerBg,
        coveredCellBackground = coveredBg,
        borderColor = border,
        majorBorderColor = majorBorder,
        solidAccent = solidAccent,
        inkAccent = inkAccent,
        dockBackground = dockBg,
        dockBorder = dockBorder
    )
}
