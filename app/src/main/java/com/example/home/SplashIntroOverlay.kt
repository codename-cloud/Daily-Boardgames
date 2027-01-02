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
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.AppLauncherIcon
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashIntroOverlay(
    visible: Boolean,
    selectedIcon: AppLauncherIcon = AppLauncherIcon.MEDALLION,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    LaunchedEffect(visible, reduceMotion) {
        if (!visible) return@LaunchedEffect
        if (reduceMotion || !ValueAnimator.areAnimatorsEnabled()) {
            onFinished()
            return@LaunchedEffect
        }
        delay(2400L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 1.06f, animationSpec = tween(durationMillis = 320)),
        modifier = modifier
    ) {
        val emblemProgress = remember { Animatable(0f) }
        val sheenProgress = remember { Animatable(0f) }
        val titleProgress = remember { Animatable(0f) }

        LaunchedEffect(Unit) {
            val bounceSpec = spring<Float>(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
            launch { emblemProgress.animateTo(1f, bounceSpec) }
            launch {
                delay(240L)
                sheenProgress.animateTo(1f, tween(durationMillis = 700, easing = FastOutSlowInEasing))
            }
            launch {
                delay(260L)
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

        val splashCd = stringResource(R.string.home_splash_cd)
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
                .semantics { contentDescription = splashCd }
                .testTag("splash_intro_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Subtle ambient rings expanding behind the emblem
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
                val p = emblemProgress.value
                val clamped = p.coerceIn(0f, 1.2f)
                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .graphicsLayer {
                            scaleX = 0.45f + 0.55f * clamped
                            scaleY = 0.45f + 0.55f * clamped
                            rotationZ = (1f - p.coerceIn(0f, 1f)) * -16f
                            alpha = p.coerceIn(0f, 1f)
                        }
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(
                            width = 1.5.dp,
                            color = Color.White.copy(alpha = 0.16f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = selectedIcon.foregroundRes),
                        contentDescription = stringResource(R.string.splash_icon_cd, stringResource(selectedIcon.labelRes)),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1.45f
                                scaleY = 1.45f
                            }
                    )

                    val s = sheenProgress.value
                    if (s in 0.01f..0.99f) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val sweepX = size.width * (-0.4f + 1.8f * s)
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.18f),
                                        Color.Transparent
                                    ),
                                    start = Offset(sweepX - size.width * 0.25f, 0f),
                                    end = Offset(sweepX + size.width * 0.25f, size.height)
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Title & Tagline glide-in
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        val tp = titleProgress.value
                        alpha = tp
                        translationY = (1f - tp) * 22.dp.toPx()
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
                        text = stringResource(R.string.home_splash_tap_to_continue),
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
