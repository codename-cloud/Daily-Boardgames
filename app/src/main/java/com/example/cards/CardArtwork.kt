package com.example.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.OutfitFontFamily

/**
 * Draws crisp vector playing-card suit symbols (Spade, Heart, Club, Diamond)
 * matching large-index classic Solitaire / FreeCell deck proportions.
 */
internal fun DrawScope.drawSuitSymbol(
    suit: Suit,
    color: Color,
    topLeft: Offset = Offset.Zero,
    symbolSize: Size = size
) {
    val ox = topLeft.x
    val oy = topLeft.y
    val w = symbolSize.width
    val h = symbolSize.height
    val s = minOf(w, h)
    val dx = ox + (w - s) / 2f
    val dy = oy + (h - s) / 2f

    when (suit) {
        Suit.HEARTS -> {
            val path = Path().apply {
                moveTo(dx + 0.50f * s, dy + 0.25f * s)
                cubicTo(
                    dx + 0.44f * s, dy + 0.05f * s,
                    dx + 0.05f * s, dy + 0.06f * s,
                    dx + 0.05f * s, dy + 0.36f * s
                )
                cubicTo(
                    dx + 0.05f * s, dy + 0.60f * s,
                    dx + 0.30f * s, dy + 0.77f * s,
                    dx + 0.50f * s, dy + 0.94f * s
                )
                cubicTo(
                    dx + 0.70f * s, dy + 0.77f * s,
                    dx + 0.95f * s, dy + 0.60f * s,
                    dx + 0.95f * s, dy + 0.36f * s
                )
                cubicTo(
                    dx + 0.95f * s, dy + 0.06f * s,
                    dx + 0.56f * s, dy + 0.05f * s,
                    dx + 0.50f * s, dy + 0.25f * s
                )
                close()
            }
            drawPath(path = path, color = color, style = Fill)
        }

        Suit.DIAMONDS -> {
            val path = Path().apply {
                moveTo(dx + 0.50f * s, dy + 0.04f * s)
                lineTo(dx + 0.89f * s, dy + 0.50f * s)
                lineTo(dx + 0.50f * s, dy + 0.96f * s)
                lineTo(dx + 0.11f * s, dy + 0.50f * s)
                close()
            }
            drawPath(path = path, color = color, style = Fill)
        }

        Suit.SPADES -> {
            val path = Path().apply {
                moveTo(dx + 0.50f * s, dy + 0.05f * s)
                cubicTo(
                    dx + 0.32f * s, dy + 0.24f * s,
                    dx + 0.07f * s, dy + 0.43f * s,
                    dx + 0.07f * s, dy + 0.63f * s
                )
                cubicTo(
                    dx + 0.07f * s, dy + 0.78f * s,
                    dx + 0.22f * s, dy + 0.85f * s,
                    dx + 0.37f * s, dy + 0.79f * s
                )
                cubicTo(
                    dx + 0.43f * s, dy + 0.76f * s,
                    dx + 0.46f * s, dy + 0.72f * s,
                    dx + 0.47f * s, dy + 0.69f * s
                )
                cubicTo(
                    dx + 0.46f * s, dy + 0.81f * s,
                    dx + 0.41f * s, dy + 0.89f * s,
                    dx + 0.34f * s, dy + 0.95f * s
                )
                lineTo(dx + 0.66f * s, dy + 0.95f * s)
                cubicTo(
                    dx + 0.59f * s, dy + 0.89f * s,
                    dx + 0.54f * s, dy + 0.81f * s,
                    dx + 0.53f * s, dy + 0.69f * s
                )
                cubicTo(
                    dx + 0.54f * s, dy + 0.72f * s,
                    dx + 0.57f * s, dy + 0.76f * s,
                    dx + 0.63f * s, dy + 0.79f * s
                )
                cubicTo(
                    dx + 0.78f * s, dy + 0.85f * s,
                    dx + 0.93f * s, dy + 0.78f * s,
                    dx + 0.93f * s, dy + 0.63f * s
                )
                cubicTo(
                    dx + 0.93f * s, dy + 0.43f * s,
                    dx + 0.68f * s, dy + 0.24f * s,
                    dx + 0.50f * s, dy + 0.05f * s
                )
                close()
            }
            drawPath(path = path, color = color, style = Fill)
        }

        Suit.CLUBS -> {
            val r = 0.215f * s
            drawCircle(color = color, radius = r, center = Offset(dx + 0.50f * s, dy + 0.27f * s))
            drawCircle(color = color, radius = r, center = Offset(dx + 0.265f * s, dy + 0.56f * s))
            drawCircle(color = color, radius = r, center = Offset(dx + 0.735f * s, dy + 0.56f * s))
            drawCircle(color = color, radius = 0.14f * s, center = Offset(dx + 0.50f * s, dy + 0.51f * s))

            val stemPath = Path().apply {
                moveTo(dx + 0.46f * s, dy + 0.54f * s)
                lineTo(dx + 0.54f * s, dy + 0.54f * s)
                cubicTo(
                    dx + 0.54f * s, dy + 0.75f * s,
                    dx + 0.58f * s, dy + 0.86f * s,
                    dx + 0.65f * s, dy + 0.95f * s
                )
                lineTo(dx + 0.35f * s, dy + 0.95f * s)
                cubicTo(
                    dx + 0.42f * s, dy + 0.86f * s,
                    dx + 0.46f * s, dy + 0.75f * s,
                    dx + 0.46f * s, dy + 0.54f * s
                )
                close()
            }
            drawPath(path = stemPath, color = color, style = Fill)
        }
    }
}

private fun buildSuitPath(
    suit: Suit,
    topLeft: Offset,
    symbolSize: Size
): Path {
    val ox = topLeft.x
    val oy = topLeft.y
    val w = symbolSize.width
    val h = symbolSize.height
    val s = minOf(w, h)
    val dx = ox + (w - s) / 2f
    val dy = oy + (h - s) / 2f

    return when (suit) {
        Suit.HEARTS -> Path().apply {
            moveTo(dx + 0.50f * s, dy + 0.25f * s)
            cubicTo(
                dx + 0.44f * s, dy + 0.05f * s,
                dx + 0.05f * s, dy + 0.06f * s,
                dx + 0.05f * s, dy + 0.36f * s
            )
            cubicTo(
                dx + 0.05f * s, dy + 0.60f * s,
                dx + 0.30f * s, dy + 0.77f * s,
                dx + 0.50f * s, dy + 0.94f * s
            )
            cubicTo(
                dx + 0.70f * s, dy + 0.77f * s,
                dx + 0.95f * s, dy + 0.60f * s,
                dx + 0.95f * s, dy + 0.36f * s
            )
            cubicTo(
                dx + 0.95f * s, dy + 0.06f * s,
                dx + 0.56f * s, dy + 0.05f * s,
                dx + 0.50f * s, dy + 0.25f * s
            )
            close()
        }

        Suit.DIAMONDS -> Path().apply {
            moveTo(dx + 0.50f * s, dy + 0.04f * s)
            lineTo(dx + 0.89f * s, dy + 0.50f * s)
            lineTo(dx + 0.50f * s, dy + 0.96f * s)
            lineTo(dx + 0.11f * s, dy + 0.50f * s)
            close()
        }

        Suit.SPADES -> Path().apply {
            moveTo(dx + 0.50f * s, dy + 0.05f * s)
            cubicTo(
                dx + 0.32f * s, dy + 0.24f * s,
                dx + 0.07f * s, dy + 0.43f * s,
                dx + 0.07f * s, dy + 0.63f * s
            )
            cubicTo(
                dx + 0.07f * s, dy + 0.78f * s,
                dx + 0.22f * s, dy + 0.85f * s,
                dx + 0.37f * s, dy + 0.79f * s
            )
            cubicTo(
                dx + 0.43f * s, dy + 0.76f * s,
                dx + 0.46f * s, dy + 0.72f * s,
                dx + 0.47f * s, dy + 0.69f * s
            )
            cubicTo(
                dx + 0.46f * s, dy + 0.81f * s,
                dx + 0.41f * s, dy + 0.89f * s,
                dx + 0.34f * s, dy + 0.95f * s
            )
            lineTo(dx + 0.66f * s, dy + 0.95f * s)
            cubicTo(
                dx + 0.59f * s, dy + 0.89f * s,
                dx + 0.54f * s, dy + 0.81f * s,
                dx + 0.53f * s, dy + 0.69f * s
            )
            cubicTo(
                dx + 0.54f * s, dy + 0.72f * s,
                dx + 0.57f * s, dy + 0.76f * s,
                dx + 0.63f * s, dy + 0.79f * s
            )
            cubicTo(
                dx + 0.78f * s, dy + 0.85f * s,
                dx + 0.93f * s, dy + 0.78f * s,
                dx + 0.93f * s, dy + 0.63f * s
            )
            cubicTo(
                dx + 0.93f * s, dy + 0.43f * s,
                dx + 0.68f * s, dy + 0.24f * s,
                dx + 0.50f * s, dy + 0.05f * s
            )
            close()
        }

        Suit.CLUBS -> {
            val r = 0.215f * s
            val lobesPath = Path().apply {
                fillType = PathFillType.NonZero
                addOval(
                    Rect(center = Offset(dx + 0.50f * s, dy + 0.27f * s), radius = r),
                    Path.Direction.CounterClockwise
                )
                addOval(
                    Rect(center = Offset(dx + 0.265f * s, dy + 0.56f * s), radius = r),
                    Path.Direction.CounterClockwise
                )
                addOval(
                    Rect(center = Offset(dx + 0.735f * s, dy + 0.56f * s), radius = r),
                    Path.Direction.CounterClockwise
                )
                addOval(
                    Rect(center = Offset(dx + 0.50f * s, dy + 0.51f * s), radius = 0.14f * s),
                    Path.Direction.CounterClockwise
                )
            }
            val stemPath = Path().apply {
                fillType = PathFillType.NonZero
                moveTo(dx + 0.46f * s, dy + 0.52f * s)
                cubicTo(
                    dx + 0.46f * s, dy + 0.74f * s,
                    dx + 0.42f * s, dy + 0.86f * s,
                    dx + 0.35f * s, dy + 0.95f * s
                )
                lineTo(dx + 0.65f * s, dy + 0.95f * s)
                cubicTo(
                    dx + 0.58f * s, dy + 0.86f * s,
                    dx + 0.54f * s, dy + 0.74f * s,
                    dx + 0.54f * s, dy + 0.52f * s
                )
                close()
            }
            Path.combine(PathOperation.Union, lobesPath, stemPath)
        }
    }
}

@Composable
internal fun SuitSymbolCanvas(
    suit: Suit,
    color: Color,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val cachedPath = buildSuitPath(suit = suit, topLeft = Offset.Zero, symbolSize = size)
            onDrawBehind {
                drawPath(path = cachedPath, color = color, style = Fill)
            }
        }
    )
}

/**
 * Frameless traditional red/blue/gold royal court illustration for Jack, Queen, and King.
 */
@Composable
internal fun CourtCardArtwork(
    rank: Rank,
    suit: Suit,
    modifier: Modifier = Modifier
) {
    val royalRed = Color(0xFFDF1B1B)
    val royalBlue = Color(0xFF1E56D9)
    val royalGold = Color(0xFFFACC15)
    val skinCream = Color(0xFFFFF8EC)
    val inkBlack = Color(0xFF111111)

    val primaryRobe = if (suit.isRed) royalRed else royalBlue
    val secondaryRobe = if (suit.isRed) royalBlue else royalRed

    Spacer(
        modifier = modifier
            .drawWithCache {
                val w = size.width
                val h = size.height
                val strokeW = (w * 0.025f).coerceAtLeast(1f)
                val outline = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val eyeY = 0.39f * h
                val eyeR = (w * 0.022f).coerceAtLeast(1.2f)

                    val torsoPath = Path().apply {
                        moveTo(0.06f * w, 1.02f * h)
                        lineTo(0.14f * w, 0.64f * h)
                        quadraticTo(0.50f * w, 0.54f * h, 0.86f * w, 0.64f * h)
                        lineTo(0.94f * w, 1.02f * h)
                        close()
                    }
                    val panelPath = Path().apply {
                        moveTo(0.28f * w, 1.02f * h)
                        lineTo(0.36f * w, 0.60f * h)
                        lineTo(0.64f * w, 0.60f * h)
                        lineTo(0.72f * w, 1.02f * h)
                        close()
                    }
                    val sashPath = Path().apply {
                        moveTo(0.16f * w, 0.69f * h)
                        lineTo(0.84f * w, 0.86f * h)
                        lineTo(0.81f * w, 0.96f * h)
                        lineTo(0.13f * w, 0.79f * h)
                        close()
                    }
                    val collarPath = Path().apply {
                        moveTo(0.30f * w, 0.60f * h)
                        quadraticTo(0.50f * w, 0.70f * h, 0.70f * w, 0.60f * h)
                        lineTo(0.62f * w, 0.53f * h)
                        lineTo(0.38f * w, 0.53f * h)
                        close()
                    }
                    val hairColor = when (rank) {
                        Rank.KING -> Color(0xFFFDE047)
                        Rank.QUEEN -> Color(0xFF1E3A8A)
                        else -> Color(0xFFFACC15)
                    }
                    val faceRect = Rect(
                        left = 0.34f * w,
                        top = 0.28f * h,
                        right = 0.66f * w,
                        bottom = 0.56f * h
                    )
                    val beardPath = if (rank == Rank.KING) {
                        Path().apply {
                            moveTo(0.36f * w, 0.48f * h)
                            quadraticTo(0.50f * w, 0.63f * h, 0.64f * w, 0.48f * h)
                            quadraticTo(0.50f * w, 0.53f * h, 0.36f * w, 0.48f * h)
                            close()
                        }
                    } else null
                    val headpiecePath = when (rank) {
                        Rank.KING -> Path().apply {
                            moveTo(0.31f * w, 0.30f * h)
                            lineTo(0.28f * w, 0.12f * h)
                            lineTo(0.40f * w, 0.21f * h)
                            lineTo(0.50f * w, 0.08f * h)
                            lineTo(0.60f * w, 0.21f * h)
                            lineTo(0.72f * w, 0.12f * h)
                            lineTo(0.69f * w, 0.30f * h)
                            close()
                        }
                        Rank.QUEEN -> Path().apply {
                            moveTo(0.32f * w, 0.29f * h)
                            lineTo(0.35f * w, 0.15f * h)
                            lineTo(0.43f * w, 0.22f * h)
                            lineTo(0.50f * w, 0.10f * h)
                            lineTo(0.57f * w, 0.22f * h)
                            lineTo(0.65f * w, 0.15f * h)
                            lineTo(0.68f * w, 0.29f * h)
                            close()
                        }
                        Rank.JACK -> Path().apply {
                            moveTo(0.24f * w, 0.26f * h)
                            lineTo(0.26f * w, 0.14f * h)
                            lineTo(0.74f * w, 0.14f * h)
                            lineTo(0.76f * w, 0.26f * h)
                            close()
                        }
                        else -> null
                    }

                    onDrawBehind {
                        clipRect {
                            drawPath(torsoPath, color = primaryRobe)
                            drawPath(panelPath, color = secondaryRobe)
                            drawRect(
                                color = royalGold,
                                topLeft = Offset(0.45f * w, 0.61f * h),
                                size = Size(0.10f * w, 0.42f * h)
                            )
                            drawPath(sashPath, color = royalGold)
                            drawPath(torsoPath, color = inkBlack, style = outline)
                            drawPath(panelPath, color = inkBlack, style = outline)
                            drawPath(sashPath, color = inkBlack, style = outline)
                            drawPath(collarPath, color = royalGold)
                            drawPath(collarPath, color = inkBlack, style = outline)

                            drawOval(
                                color = hairColor,
                                topLeft = Offset(0.28f * w, 0.25f * h),
                                size = Size(0.44f * w, 0.34f * h)
                            )
                            drawOval(
                                color = inkBlack,
                                topLeft = Offset(0.28f * w, 0.25f * h),
                                size = Size(0.44f * w, 0.34f * h),
                                style = outline
                            )
                            drawOval(
                                color = skinCream,
                                topLeft = faceRect.topLeft,
                                size = faceRect.size
                            )
                            drawOval(
                                color = inkBlack,
                                topLeft = faceRect.topLeft,
                                size = faceRect.size,
                                style = outline
                            )

                            drawCircle(color = inkBlack, radius = eyeR, center = Offset(0.43f * w, eyeY))
                            drawCircle(color = inkBlack, radius = eyeR, center = Offset(0.57f * w, eyeY))
                            drawLine(
                                color = inkBlack,
                                start = Offset(0.50f * w, 0.39f * h),
                                end = Offset(0.49f * w, 0.46f * h),
                                strokeWidth = strokeW * 0.8f,
                                cap = StrokeCap.Round
                            )
                            if (beardPath != null) {
                                drawPath(beardPath, color = royalGold)
                                drawPath(beardPath, color = inkBlack, style = outline)
                            } else {
                                drawLine(
                                    color = royalRed,
                                    start = Offset(0.45f * w, 0.49f * h),
                                    end = Offset(0.55f * w, 0.49f * h),
                                    strokeWidth = strokeW,
                                    cap = StrokeCap.Round
                                )
                            }

                            when (rank) {
                                Rank.KING -> {
                                    headpiecePath?.let {
                                        drawPath(it, color = royalGold)
                                        drawPath(it, color = inkBlack, style = outline)
                                    }
                                    drawCircle(color = royalRed, radius = eyeR * 1.3f, center = Offset(0.50f * w, 0.25f * h))
                                    drawCircle(color = royalBlue, radius = eyeR * 1.1f, center = Offset(0.38f * w, 0.26f * h))
                                    drawCircle(color = royalBlue, radius = eyeR * 1.1f, center = Offset(0.62f * w, 0.26f * h))
                                    drawLine(
                                        color = Color(0xFF94A3B8),
                                        start = Offset(0.86f * w, 0.16f * h),
                                        end = Offset(0.86f * w, 0.66f * h),
                                        strokeWidth = strokeW * 1.8f,
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = inkBlack,
                                        start = Offset(0.86f * w, 0.16f * h),
                                        end = Offset(0.86f * w, 0.66f * h),
                                        strokeWidth = strokeW * 0.7f,
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = royalGold,
                                        start = Offset(0.78f * w, 0.56f * h),
                                        end = Offset(0.94f * w, 0.56f * h),
                                        strokeWidth = strokeW * 1.6f,
                                        cap = StrokeCap.Round
                                    )
                                }

                                Rank.QUEEN -> {
                                    headpiecePath?.let {
                                        drawPath(it, color = royalGold)
                                        drawPath(it, color = inkBlack, style = outline)
                                    }
                                    drawCircle(color = royalRed, radius = eyeR * 1.4f, center = Offset(0.50f * w, 0.23f * h))
                                    drawLine(
                                        color = inkBlack,
                                        start = Offset(0.15f * w, 0.62f * h),
                                        end = Offset(0.22f * w, 0.84f * h),
                                        strokeWidth = strokeW * 1.1f
                                    )
                                    drawCircle(color = royalGold, radius = w * 0.08f, center = Offset(0.14f * w, 0.58f * h))
                                    drawCircle(color = inkBlack, radius = w * 0.08f, center = Offset(0.14f * w, 0.58f * h), style = outline)
                                    drawCircle(color = royalRed, radius = w * 0.032f, center = Offset(0.14f * w, 0.58f * h))
                                }

                                Rank.JACK -> {
                                    headpiecePath?.let {
                                        drawPath(it, color = royalRed)
                                        drawPath(it, color = inkBlack, style = outline)
                                    }
                                    drawRoundRect(
                                        color = royalGold,
                                        topLeft = Offset(0.29f * w, 0.24f * h),
                                        size = Size(0.42f * w, 0.06f * h),
                                        cornerRadius = CornerRadius(2f, 2f)
                                    )
                                    drawRoundRect(
                                        color = inkBlack,
                                        topLeft = Offset(0.29f * w, 0.24f * h),
                                        size = Size(0.42f * w, 0.06f * h),
                                        cornerRadius = CornerRadius(2f, 2f),
                                        style = outline
                                    )
                                }

                                else -> Unit
                            }
                        }
                    }
                }
    )
}

/**
 * Draws a sleek minimalist typographic court card (J / Q / K) tinted in [inkColor]
 * so 4-color deck hues carry cleanly through the monogram, emblem, and suit pip.
 */
@Composable
internal fun MinimalistCourtCardArtwork(
    rank: Rank,
    suit: Suit,
    inkColor: Color,
    cardWidth: Dp,
    cardHeight: Dp,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val isTiny = cardWidth < 30.dp
    val frameCorner = (cardWidth * 0.07f).coerceIn(2.dp, 4.dp)
    val frameShape = RoundedCornerShape(frameCorner)
    val frameStroke = (cardWidth * 0.018f).coerceIn(0.6.dp, 1.1.dp)
    val monogramSize = with(density) {
        (minOf(cardWidth * 0.44f, cardHeight * 0.30f)).toSp()
    }
    val suitPipSize = minOf(cardWidth * 0.28f, cardHeight * 0.19f)
        .coerceAtLeast(if (isTiny) 5.dp else 8.dp)
    val crestWidth = (cardWidth * 0.34f).coerceIn(8.dp, 22.dp)
    val crestHeight = crestWidth * 0.56f
    val verticalGap = (cardHeight * 0.025f).coerceIn(1.dp, 3.dp)

    Box(
        modifier = modifier
            .padding(
                horizontal = (cardWidth * 0.055f).coerceAtLeast(1.dp),
                vertical = (cardHeight * 0.018f).coerceIn(0.5.dp, 2.dp)
            )
            .clip(frameShape)
            .background(inkColor.copy(alpha = 0.055f))
            .border(frameStroke, inkColor.copy(alpha = 0.22f), frameShape),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = (cardHeight * 0.03f).coerceIn(1.dp, 4.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (!isTiny) {
                MinimalistRankCrest(
                    rank = rank,
                    color = inkColor.copy(alpha = 0.80f),
                    modifier = Modifier.size(width = crestWidth, height = crestHeight)
                )
                Spacer(modifier = Modifier.height(verticalGap))
            }

            Text(
                text = rank.label,
                color = inkColor,
                style = TextStyle(
                    fontSize = monogramSize,
                    lineHeight = monogramSize,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim = LineHeightStyle.Trim.Both
                    )
                ),
                maxLines = 1,
                softWrap = false
            )

            Spacer(modifier = Modifier.height(verticalGap))

            if (!isTiny) {
                Spacer(
                    modifier = Modifier
                        .size(width = (cardWidth * 0.42f).coerceIn(10.dp, 28.dp), height = 2.dp)
                        .drawWithCache {
                            val lineColor = inkColor.copy(alpha = 0.28f)
                            val dotColor = inkColor.copy(alpha = 0.65f)
                            val cy = size.height / 2f
                            val cx = size.width / 2f
                            val strokeW = (size.height * 0.42f).coerceAtLeast(1f)
                            onDrawBehind {
                                val gap = size.height * 1.45f
                                if (cx - gap > 0f) {
                                    drawLine(
                                        color = lineColor,
                                        start = Offset(0f, cy),
                                        end = Offset(cx - gap, cy),
                                        strokeWidth = strokeW,
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = lineColor,
                                        start = Offset(cx + gap, cy),
                                        end = Offset(size.width, cy),
                                        strokeWidth = strokeW,
                                        cap = StrokeCap.Round
                                    )
                                }
                                val r = size.height * 0.55f
                                val diamond = Path().apply {
                                    moveTo(cx, cy - r)
                                    lineTo(cx + r, cy)
                                    lineTo(cx, cy + r)
                                    lineTo(cx - r, cy)
                                    close()
                                }
                                drawPath(diamond, color = dotColor, style = Fill)
                            }
                        }
                )
                Spacer(modifier = Modifier.height(verticalGap))
            }

            SuitSymbolCanvas(
                suit = suit,
                color = inkColor,
                modifier = Modifier.size(suitPipSize)
            )
        }
    }
}

@Composable
private fun MinimalistRankCrest(
    rank: Rank,
    color: Color,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                when (rank) {
                    Rank.KING -> {
                        moveTo(0.10f * w, 0.88f * h)
                        lineTo(0.06f * w, 0.28f * h)
                        lineTo(0.32f * w, 0.54f * h)
                        lineTo(0.50f * w, 0.08f * h)
                        lineTo(0.68f * w, 0.54f * h)
                        lineTo(0.94f * w, 0.28f * h)
                        lineTo(0.90f * w, 0.88f * h)
                        close()
                    }
                    Rank.QUEEN -> {
                        moveTo(0.14f * w, 0.88f * h)
                        lineTo(0.08f * w, 0.40f * h)
                        lineTo(0.33f * w, 0.60f * h)
                        lineTo(0.50f * w, 0.22f * h)
                        lineTo(0.67f * w, 0.60f * h)
                        lineTo(0.92f * w, 0.40f * h)
                        lineTo(0.86f * w, 0.88f * h)
                        close()
                    }
                    else -> {
                        // Sleek geometric chevron crest for Jack
                        moveTo(0.50f * w, 0.14f * h)
                        lineTo(0.84f * w, 0.62f * h)
                        lineTo(0.68f * w, 0.86f * h)
                        lineTo(0.50f * w, 0.60f * h)
                        lineTo(0.32f * w, 0.86f * h)
                        lineTo(0.16f * w, 0.62f * h)
                        close()
                    }
                }
            }
            val dotRadius = (w * 0.08f).coerceAtLeast(1.2f)
            onDrawBehind {
                drawPath(path = path, color = color, style = Fill)
                if (rank == Rank.QUEEN) {
                    drawCircle(color = color, radius = dotRadius, center = Offset(0.50f * w, 0.12f * h))
                    drawCircle(color = color, radius = dotRadius * 0.85f, center = Offset(0.10f * w, 0.30f * h))
                    drawCircle(color = color, radius = dotRadius * 0.85f, center = Offset(0.90f * w, 0.30f * h))
                }
            }
        }
    )
}

