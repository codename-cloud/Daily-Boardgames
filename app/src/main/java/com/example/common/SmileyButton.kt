package com.example.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun GameResetButton(
    status: GameStatus,
    isOledMode: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlightPulse: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode
    val shouldPulse = highlightPulse && (status == GameStatus.READY || status == GameStatus.RUNNING)

    val baseBg = when (status) {
        GameStatus.WON -> Color(0xFF16A34A)
        GameStatus.LOST -> Color(0xFFDC2626)
        GameStatus.READY, GameStatus.RUNNING -> when {
            effectiveOled -> Color(0xFF16181F)
            isDark -> Color(0xFF334155)
            else -> Color.White
        }
    }
    val baseBorder = when (status) {
        GameStatus.WON -> if (isDark) Color(0xFF22C55E) else Color(0xFF15803D)
        GameStatus.LOST -> if (isDark) Color(0xFFEF4444) else Color(0xFFB91C1C)
        GameStatus.READY, GameStatus.RUNNING -> when {
            effectiveOled -> Color(0xFF334155)
            isDark -> Color(0xFF475569)
            else -> Color(0xFFCBD5E1)
        }
    }
    val baseContent = when (status) {
        GameStatus.WON, GameStatus.LOST -> Color.White
        GameStatus.READY, GameStatus.RUNNING -> if (isDark) Color.White else Color(0xFF0F172A)
    }

    val pulseProgress = if (shouldPulse) {
        val transition = rememberInfiniteTransition(label = "reset_no_moves_pulse")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "reset_no_moves_pulse_progress"
        )
        value
    } else {
        0f
    }

    val pulseAccent = if (isDark) Color(0xFFF59E0B) else Color(0xFFD97706)
    val pulseContent = if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E)

    val containerBg by animateColorAsState(
        targetValue = if (shouldPulse) {
            lerp(baseBg, pulseAccent.copy(alpha = if (isDark) 0.28f else 0.18f), 0.55f + 0.45f * pulseProgress)
        } else {
            baseBg
        },
        animationSpec = tween(durationMillis = 160),
        label = "reset_pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (shouldPulse) {
            lerp(baseBorder, pulseAccent, 0.50f + 0.50f * pulseProgress)
        } else {
            baseBorder
        },
        animationSpec = tween(durationMillis = 160),
        label = "reset_pill_border"
    )
    val contentColor by animateColorAsState(
        targetValue = if (shouldPulse) {
            lerp(baseContent, pulseContent, 0.65f + 0.35f * pulseProgress)
        } else {
            baseContent
        },
        animationSpec = tween(durationMillis = 160),
        label = "reset_pill_content"
    )

    val contentDesc = when {
        shouldPulse -> stringResource(R.string.cd_no_more_moves_new_game)
        status == GameStatus.WON -> stringResource(R.string.cd_play_new_game)
        status == GameStatus.LOST -> stringResource(R.string.cd_try_new_game)
        else -> stringResource(R.string.cd_start_new_game)
    }

    val borderWidth = if (shouldPulse) (1.2f + 0.8f * pulseProgress).dp else 1.dp
    val pulseScale = if (shouldPulse) 1f + 0.06f * pulseProgress else 1f

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = contentDesc,
                onClick = onClick
            )
            .testTag("reset_game_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                }
                .height(34.dp)
                .clip(CircleShape)
                .background(containerBg)
                .border(borderWidth, borderColor, CircleShape)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.reset_button_label),
                color = contentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
