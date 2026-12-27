package com.example.minesweeper.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.minesweeper.model.InteractionMode
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt
import com.example.common.AppIcons

@Composable
fun MinesweeperModeToggleButton(
    currentMode: InteractionMode,
    isOledMode: Boolean = false,
    onToggle: () -> Unit
) {
    val description = stringResource(
        if (currentMode == InteractionMode.DIG) R.string.minesweeper_cd_dig_mode else R.string.minesweeper_cd_flag_mode
    )
    val switchLabel = stringResource(R.string.minesweeper_cd_switch_mode)
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = switchLabel,
                onClick = onToggle
            )
            .semantics { contentDescription = description }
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
    val isDig = currentMode == InteractionMode.DIG
    val backgroundColor by animateColorAsState(
        targetValue = if (isDig) Color(0xFF2563EB) else Color(0xFFDC2626),
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "mode_pill_bg"
    )

    Box(
        modifier = modifier
            .widthIn(min = 80.dp)
            .height(32.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isDig,
            contentAlignment = Alignment.Center,
            transitionSpec = {
                (fadeIn(animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)) +
                    scaleIn(
                        initialScale = 0.9f,
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                    )) togetherWith
                    (fadeOut(animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)) +
                        scaleOut(
                            targetScale = 0.9f,
                            animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)
                        )) using SizeTransform(clip = false)
            },
            label = "mode_pill_content"
        ) { targetIsDig ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
            ) {
                if (targetIsDig) {
                    MinesweeperDigIcon(
                        color = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.minesweeper_mode_dig),
                        color = Color.White,
                        fontSize = 12.sp,
                        letterSpacing = 0.4.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                } else {
                    MinesweeperFlagIcon(
                        color = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.minesweeper_mode_flag),
                        color = Color.White,
                        fontSize = 12.sp,
                        letterSpacing = 0.4.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun MinesweeperZoomChip(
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

    val cycleZoomCd = stringResource(R.string.minesweeper_cd_cycle_zoom)
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = cycleZoomCd }
            .testTag("minesweeper_zoom_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(32.dp)
                .clip(CircleShape)
                .background(bg)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (zoomScale >= 1.75f) AppIcons.ZoomOut else AppIcons.ZoomIn,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                color = fg,
                fontSize = 12.sp,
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
