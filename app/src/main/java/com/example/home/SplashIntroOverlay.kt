package com.example.home

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashIntroOverlay(
    visible: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        if (!ValueAnimator.areAnimatorsEnabled()) {
            onFinished()
            return@LaunchedEffect
        }
        delay(2600L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 1.06f, animationSpec = tween(durationMillis = 320)),
        modifier = modifier
    ) {
        val tile1Progress = remember { Animatable(0f) }
        val tile2Progress = remember { Animatable(0f) }
        val tile3Progress = remember { Animatable(0f) }
        val tile4Progress = remember { Animatable(0f) }
        val titleProgress = remember { Animatable(0f) }
        val nonogramSweep = remember { Animatable(0f) }

        LaunchedEffect(Unit) {
            val bounceSpec = spring<Float>(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
            launch { tile1Progress.animateTo(1f, bounceSpec) }
            launch {
                delay(75L)
                tile2Progress.animateTo(1f, bounceSpec)
            }
            launch {
                delay(150L)
                tile3Progress.animateTo(1f, bounceSpec)
            }
            launch {
                delay(225L)
                tile4Progress.animateTo(1f, bounceSpec)
            }
            launch {
                delay(260L)
                nonogramSweep.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
            }
            launch {
                delay(280L)
                titleProgress.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
            }
        }

        val infiniteTransition = rememberInfiniteTransition(label = "splash_glow")
        val pulse by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "splash_pulse"
        )

        val interactionSource = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onFinished
                )
                .semantics { contentDescription = "Daily Boardgames launch animation, tap to continue" }
                .testTag("splash_intro_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Subtle ambient rings expanding behind the mosaic
            Canvas(modifier = Modifier.size(280.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.28f
                drawCircle(
                    color = Color(0xFF2563EB).copy(alpha = 0.14f + 0.08f * pulse),
                    radius = baseRadius + 24.dp.toPx() * pulse,
                    center = center
                )
                drawCircle(
                    color = Color(0xFF10B981).copy(alpha = 0.10f + 0.06f * (1f - pulse)),
                    radius = baseRadius + 46.dp.toPx() * (0.4f + 0.6f * pulse),
                    center = center
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                // 2x2 Animated Game Tile Mosaic
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Tile 1: Minesweeper Blue Flag
                        SplashTileCard(
                            progress = tile1Progress.value,
                            startTiltDeg = -18f,
                            bgColor = Color(0xFF2563EB),
                            borderColor = Color(0xFF60A5FA)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Flag,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        // Tile 2: Solitaire Crimson Card Diamond
                        SplashTileCard(
                            progress = tile2Progress.value,
                            startTiltDeg = 18f,
                            bgColor = Color(0xFFE11D48),
                            borderColor = Color(0xFFFB7185)
                        ) {
                            Canvas(modifier = Modifier.size(30.dp)) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val r = size.minDimension * 0.44f
                                val diamond = Path().apply {
                                    moveTo(cx, cy - r)
                                    lineTo(cx + r, cy)
                                    lineTo(cx, cy + r)
                                    lineTo(cx - r, cy)
                                    close()
                                }
                                drawPath(
                                    path = diamond,
                                    color = Color(0xFFFFF1F2)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Tile 3: Nonogram Emerald Pixel Pattern
                        SplashTileCard(
                            progress = tile3Progress.value,
                            startTiltDeg = 16f,
                            bgColor = Color(0xFF10B981),
                            borderColor = Color(0xFF6EE7B7)
                        ) {
                            SplashMiniNonogramGrid(sweepProgress = nonogramSweep.value)
                        }

                        // Tile 4: Sudoku Amber 9
                        SplashTileCard(
                            progress = tile4Progress.value,
                            startTiltDeg = -16f,
                            bgColor = Color(0xFFD97706),
                            borderColor = Color(0xFFFBBF24)
                        ) {
                            Text(
                                text = "9",
                                color = Color(0xFFFFFBEB),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 30.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Title & Tagline glide-in
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        val p = titleProgress.value
                        alpha = p
                        translationY = (1f - p) * 22.dp.toPx()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp,
                        color = Color(0xFFF8FAFC),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = stringResource(R.string.home_subtitle),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Subtle animated accent pips
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val pipColors = listOf(
                            Color(0xFF2563EB),
                            Color(0xFFE11D48),
                            Color(0xFF10B981),
                            Color(0xFFD97706)
                        )
                        pipColors.forEachIndexed { idx, color ->
                            val phase = ((pulse + idx * 0.25f) % 1f)
                            val dotAlpha = 0.45f + 0.55f * (1f - kotlin.math.abs(phase - 0.5f) * 2f)
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(color.copy(alpha = dotAlpha))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Text(
                        text = "Tap anywhere to continue",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B).copy(alpha = titleProgress.value * 0.85f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun SplashTileCard(
    progress: Float,
    startTiltDeg: Float,
    bgColor: Color,
    borderColor: Color,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .size(68.dp)
            .graphicsLayer {
                val clamped = progress.coerceIn(0f, 1.2f)
                scaleX = 0.35f + 0.65f * clamped
                scaleY = 0.35f + 0.65f * clamped
                rotationZ = (1f - progress.coerceIn(0f, 1f)) * startTiltDeg
                rotationY = (1f - progress.coerceIn(0f, 1f)) * 45f
                alpha = progress.coerceIn(0f, 1f)
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        bgColor,
                        bgColor.copy(alpha = 0.85f)
                    )
                )
            )
            .border(1.5.dp, borderColor.copy(alpha = 0.65f), shape),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun SplashMiniNonogramGrid(sweepProgress: Float) {
    // 3x3 heart-corner / checkerboard pixel art lighting up sequentially
    val litPattern = listOf(
        true, false, true,
        false, true, false,
        true, false, true
    )
    val litCount = (sweepProgress * 5f).toInt().coerceIn(0, 5)
    var seenLit = 0

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        for (r in 0 until 3) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (c in 0 until 3) {
                    val idx = r * 3 + c
                    val isTargetLit = litPattern[idx]
                    val active = if (isTargetLit) {
                        seenLit++
                        seenLit <= litCount
                    } else {
                        false
                    }
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (active) Color(0xFFECFDF5) else Color(0xFF065F46).copy(alpha = 0.45f)
                            )
                    )
                }
            }
        }
    }
}
