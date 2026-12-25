package com.example.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import java.util.Locale

@Composable
fun DigitalCounter(
    value: Int,
    modifier: Modifier = Modifier,
    testTag: String = "digital_counter",
    label: String? = null,
    isTimeFormat: Boolean = false,
    isWarning: Boolean = false,
    isOledMode: Boolean = false,
    compact: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode

    val displayValue = if (isTimeFormat) {
        formatGameTime(value)
    } else {
        value.coerceIn(-99, 999).toString()
    }

    val containerBg = when {
        isWarning && effectiveOled -> Color(0xFF2B1014)
        isWarning && isDark -> Color(0xFF3B151B)
        isWarning -> Color(0xFFFEE2E2)
        effectiveOled -> Color(0xFF141414)
        isDark -> Color(0xFF0F172A)
        else -> Color.White
    }
    val borderColor = when {
        isWarning && (isDark || effectiveOled) -> Color(0xFFEF4444)
        isWarning -> Color(0xFFDC2626)
        effectiveOled -> Color(0xFF2E2E2E)
        isDark -> Color(0xFF334155)
        else -> Color(0xFFCBD5E1)
    }
    val valueColor = when {
        isWarning && (isDark || effectiveOled) -> Color(0xFFF87171)
        isWarning -> Color(0xFFDC2626)
        isDark || effectiveOled -> Color(0xFFF8FAFC)
        else -> Color(0xFF0F172A)
    }
    val labelColor = when {
        isWarning && (isDark || effectiveOled) -> Color(0xFFFCA5A5)
        isWarning -> Color(0xFFB91C1C)
        effectiveOled -> Color(0xFF94A3B8)
        isDark -> Color(0xFF94A3B8)
        else -> Color(0xFF64748B)
    }

    val spokenDescription = if (label != null) {
        "${label.lowercase(Locale.US)}: $displayValue"
    } else {
        displayValue
    }

    if (compact) {
        Row(
            modifier = modifier
                .testTag(testTag)
                .semantics(mergeDescendants = true) { contentDescription = spokenDescription }
                .clip(CircleShape)
                .background(containerBg)
                .border(1.dp, borderColor, CircleShape)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (!label.isNullOrBlank()) {
                Text(
                    text = label.uppercase(Locale.US),
                    color = labelColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    maxLines = 1
                )
            }
            Text(
                text = displayValue,
                color = valueColor,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    } else {
        Column(
            modifier = modifier
                .testTag(testTag)
                .semantics(mergeDescendants = true) { contentDescription = spokenDescription },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 72.dp, minHeight = 34.dp)
                    .clip(CircleShape)
                    .background(containerBg)
                    .border(1.dp, borderColor, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayValue,
                    color = valueColor,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
            if (!label.isNullOrBlank()) {
                Text(
                    text = label.uppercase(Locale.US),
                    color = labelColor,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

const val MAX_GAME_TIMER_SECONDS = 35_999

fun formatGameTime(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val seconds = safe % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}
