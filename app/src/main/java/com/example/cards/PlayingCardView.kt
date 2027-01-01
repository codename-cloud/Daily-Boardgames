package com.example.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardSelectedGold
import com.example.ui.theme.LocalIsDarkTheme

enum class CardBackTheme(
    val label: String,
    val primaryColor: Color,
    val secondaryColor: Color
) {
    BLUE("Classic Blue", Color(0xFF2563EB), Color(0xFF1E3A8A)),
    PURPLE("Royal Purple", Color(0xFF7C3AED), Color(0xFF4C1D95)),
    EMERALD("Emerald Green", Color(0xFF059669), Color(0xFF065F46)),
    CRIMSON("Crimson Red", Color(0xFFDC2626), Color(0xFF991B1B)),
    GOLD("Amber Gold", Color(0xFFD97706), Color(0xFFB45309))
}

enum class CardTableFelt(
    val label: String,
    val lightBoardColor: Color,
    val darkBoardColor: Color,
    val oledBoardColor: Color
) {
    DEFAULT("Classic Slate", Color(0xFFE2E8F0), Color(0xFF0F172A), Color(0xFF000000)),
    EMERALD("Casino Green", Color(0xFF14532D), Color(0xFF14532D), Color(0xFF14532D)),
    NAVY("Midnight Blue", Color(0xFF1E3A5F), Color(0xFF1E3A5F), Color(0xFF1E3A5F)),
    TEAL("Ocean Teal", Color(0xFF0F4C5C), Color(0xFF0F4C5C), Color(0xFF0F4C5C)),
    BURGUNDY("Royal Burgundy", Color(0xFF5B1928), Color(0xFF5B1928), Color(0xFF5B1928)),
    CHARCOAL("Warm Charcoal", Color(0xFF2E2D32), Color(0xFF2E2D32), Color(0xFF2E2D32))
}

enum class CourtCardStyle(val label: String) {
    CLASSIC("Classic"),
    MINIMAL("Minimal")
}

val LocalFourColorDeck = compositionLocalOf { false }
val LocalCourtCardStyle = compositionLocalOf { CourtCardStyle.CLASSIC }

fun Suit.cardInkColor(fourColorDeck: Boolean): Color {
    return if (fourColorDeck) {
        when (this) {
            Suit.HEARTS -> Color(0xFFDC2626)
            Suit.DIAMONDS -> Color(0xFF1D4ED8)
            Suit.CLUBS -> Color(0xFF15803D)
            Suit.SPADES -> Color(0xFF111827)
        }
    } else {
        if (isRed) Color(0xFFEB1414) else Color(0xFF111111)
    }
}

@Composable
fun rememberCardBoardBackground(
    felt: CardTableFelt,
    isOledMode: Boolean,
    defaultBackground: Color
): Color {
    if (felt == CardTableFelt.DEFAULT) return defaultBackground
    val isDark = LocalIsDarkTheme.current
    return when {
        isDark && isOledMode -> felt.oledBoardColor
        isDark -> felt.darkBoardColor
        else -> felt.lightBoardColor
    }
}

private val BlueCardBackGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF2563EB), Color(0xFF1E3A8A))
)

private val PurpleCardBackGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF7C3AED), Color(0xFF4C1D95))
)

private val EmeraldCardBackGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF059669), Color(0xFF065F46))
)

private val CrimsonCardBackGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFDC2626), Color(0xFF991B1B))
)

private val GoldCardBackGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFD97706), Color(0xFFB45309))
)

@Suppress("UNUSED_PARAMETER")
@Composable
fun PlayingCardView(
    card: PlayingCard,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isHinted: Boolean = false,
    isOledMode: Boolean = false,
    cardBackTheme: CardBackTheme = CardBackTheme.BLUE,
    cornerFontSize: TextUnit = 13.sp,
    centerFontSize: TextUnit = 22.sp,
    cornerRadius: Dp = 5.dp,
    cardWidth: Dp = Dp.Unspecified,
    cardHeight: Dp = Dp.Unspecified,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(cornerRadius)

    val faceBg = Color.White
    val backBg = when (cardBackTheme) {
        CardBackTheme.BLUE -> Color(0xFF1E3A8A)
        CardBackTheme.PURPLE -> Color(0xFF4C1D95)
        CardBackTheme.EMERALD -> Color(0xFF065F46)
        CardBackTheme.CRIMSON -> Color(0xFF991B1B)
        CardBackTheme.GOLD -> Color(0xFFB45309)
    }

    val borderColor = when {
        isSelected -> CardSelectedGold
        isHinted -> Color(0xFF38BDF8)
        card.isFaceUp -> Color(0xFF334155)
        cardBackTheme == CardBackTheme.PURPLE -> Color(0xFFA78BFA).copy(alpha = 0.65f)
        cardBackTheme == CardBackTheme.EMERALD -> Color(0xFF6EE7B7).copy(alpha = 0.65f)
        cardBackTheme == CardBackTheme.CRIMSON -> Color(0xFFFCA5A5).copy(alpha = 0.65f)
        cardBackTheme == CardBackTheme.GOLD -> Color(0xFFFCD34D).copy(alpha = 0.65f)
        else -> Color(0xFF60A5FA).copy(alpha = 0.55f)
    }
    val borderWidth = if (isSelected || isHinted) 2.dp else 1.dp

    val cardDescription = if (card.isFaceUp) {
        "${card.rank.label} of ${card.suit.displayName}"
    } else {
        "Face-down card"
    }

    val hasExplicitSize = cardWidth != Dp.Unspecified && cardHeight != Dp.Unspecified
    val containerModifier = modifier
        .then(
            if (hasExplicitSize) {
                Modifier.size(width = cardWidth, height = cardHeight)
            } else {
                Modifier.aspectRatio(0.70f)
            }
        )
        .then(
            if (isSelected) {
                Modifier.shadow(
                    elevation = 6.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.4f),
                    spotColor = Color.Black.copy(alpha = 0.4f)
                )
            } else {
                Modifier
            }
        )
        .clip(shape)
        .background(if (card.isFaceUp) faceBg else backBg)
        .border(borderWidth, borderColor, shape)
        .semantics { contentDescription = cardDescription }
        .then(
            if (onClick != null) {
                Modifier.clickable(role = Role.Button, onClick = onClick)
            } else {
                Modifier
            }
        )

    if (hasExplicitSize) {
        Box(modifier = containerModifier) {
            PlayingCardContent(
                card = card,
                cardWidth = cardWidth,
                cardHeight = cardHeight,
                isSelected = isSelected,
                isHinted = isHinted,
                cardBackTheme = cardBackTheme,
                cornerRadius = cornerRadius
            )
        }
    } else {
        BoxWithConstraints(modifier = containerModifier) {
            PlayingCardContent(
                card = card,
                cardWidth = maxWidth,
                cardHeight = maxHeight,
                isSelected = isSelected,
                isHinted = isHinted,
                cardBackTheme = cardBackTheme,
                cornerRadius = cornerRadius
            )
        }
    }
}

@Composable
private fun PlayingCardContent(
    card: PlayingCard,
    cardWidth: Dp,
    cardHeight: Dp,
    isSelected: Boolean,
    isHinted: Boolean,
    cardBackTheme: CardBackTheme,
    cornerRadius: Dp
) {
    val density = LocalDensity.current
    val fourColorDeck = LocalFourColorDeck.current
    val courtCardStyle = LocalCourtCardStyle.current

    if (card.isFaceUp) {
        val inkColor = card.suit.cardInkColor(fourColorDeck)
        val isCourt = card.rank.value >= 11
        val isTen = card.rank == Rank.TEN

        val isTiny = cardWidth < 30.dp
        val headerHeight = cardHeight * 0.265f
        val artHPad = (cardWidth * 0.045f).coerceAtLeast(if (isTiny) 1.dp else 1.5.dp)
        val headerStartPad = (cardWidth * 0.095f).coerceAtLeast(if (isTiny) 1.6.dp else 3.2.dp)
        // SuitSymbolCanvas has ~7% internal side margin, so slightly tighter end padding keeps left/right visually balanced.
        val headerEndPad = (cardWidth * 0.08f).coerceAtLeast(if (isTiny) 1.4.dp else 2.7.dp)
        val headerTopPad = (cardHeight * 0.025f).coerceAtLeast(if (isTiny) 0.5.dp else 1.dp)
        val rankFontDp = if (isTen) cardWidth * 0.255f else cardWidth * 0.31f
        val rankFontSize = with(density) { rankFontDp.toSp() }
        val topSuitSize = (if (isTen) cardWidth * 0.225f else cardWidth * 0.25f)
            .coerceAtLeast(if (isTiny) 4.5.dp else 8.dp)

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerHeight)
                    .padding(start = headerStartPad, end = headerEndPad, top = headerTopPad),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = card.rank.label,
                    color = inkColor,
                    style = TextStyle(
                        fontSize = rankFontSize,
                        lineHeight = rankFontSize,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = if (isTen) FontWeight.SemiBold else FontWeight.Medium,
                        letterSpacing = if (isTen) (-1.3).sp else (-0.2).sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both
                        )
                    ),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentSize(align = Alignment.CenterStart, unbounded = true)
                )

                SuitSymbolCanvas(
                    suit = card.suit,
                    color = inkColor,
                    modifier = Modifier.size(topSuitSize)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(
                        start = if (isCourt) artHPad else if (isTiny) 1.dp else 2.dp,
                        end = if (isCourt) artHPad else if (isTiny) 1.dp else 2.dp,
                        bottom = if (isCourt && courtCardStyle == CourtCardStyle.CLASSIC) {
                            0.dp
                        } else if (isTiny) {
                            1.dp
                        } else {
                            3.dp
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isCourt) {
                    when (courtCardStyle) {
                        CourtCardStyle.CLASSIC -> CourtCardArtwork(
                            rank = card.rank,
                            suit = card.suit,
                            modifier = Modifier.fillMaxSize()
                        )
                        CourtCardStyle.MINIMAL -> MinimalistCourtCardArtwork(
                            rank = card.rank,
                            suit = card.suit,
                            inkColor = inkColor,
                            cardWidth = cardWidth,
                            cardHeight = cardHeight,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    val centerPipSize = minOf(cardWidth * 0.72f, cardHeight * 0.50f)
                    SuitSymbolCanvas(
                        suit = card.suit,
                        color = inkColor,
                        modifier = Modifier.size(centerPipSize)
                    )
                }
            }
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CardSelectedGold.copy(alpha = 0.16f))
            )
        } else if (isHinted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF38BDF8).copy(alpha = 0.16f))
            )
        }
    } else {
        val innerShape = RoundedCornerShape((cornerRadius - 2.dp).coerceAtLeast(2.dp))
        val backGradient = when (cardBackTheme) {
            CardBackTheme.BLUE -> BlueCardBackGradient
            CardBackTheme.PURPLE -> PurpleCardBackGradient
            CardBackTheme.EMERALD -> EmeraldCardBackGradient
            CardBackTheme.CRIMSON -> CrimsonCardBackGradient
            CardBackTheme.GOLD -> GoldCardBackGradient
        }
        val patternColor = when (cardBackTheme) {
            CardBackTheme.BLUE -> Color(0xFF93C5FD).copy(alpha = 0.35f)
            CardBackTheme.PURPLE -> Color(0xFFC4B5FD).copy(alpha = 0.38f)
            CardBackTheme.EMERALD -> Color(0xFFA7F3D0).copy(alpha = 0.38f)
            CardBackTheme.CRIMSON -> Color(0xFFFECACA).copy(alpha = 0.38f)
            CardBackTheme.GOLD -> Color(0xFFFDE68A).copy(alpha = 0.38f)
        }
        val backInset = (cardWidth * 0.06f).coerceIn(1.2.dp, 2.5.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(backInset)
                .clip(innerShape)
                .background(backGradient)
                .border(
                    width = if (cardWidth < 20.dp) 0.5.dp else 0.8.dp,
                    color = Color.White.copy(alpha = 0.35f),
                    shape = innerShape
                )
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val step = (size.width * 0.22f).coerceIn(3.5.dp.toPx(), 9.dp.toPx())
                        val stroke = Stroke(width = (size.width * 0.022f).coerceIn(0.6.dp.toPx(), 0.9.dp.toPx()))
                        val gridPath = Path().apply {
                            var x = -size.height
                            while (x < size.width + size.height) {
                                moveTo(x, 0f)
                                lineTo(x + size.height, size.height)
                                moveTo(x + size.height, 0f)
                                lineTo(x, size.height)
                                x += step
                            }
                        }
                        onDrawBehind {
                            drawPath(path = gridPath, color = patternColor, style = stroke)
                        }
                    }
            )
        }
    }
}

@Composable
fun EmptyCardSlot(
    label: String,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    isOledMode: Boolean = false,
    onDarkFelt: Boolean = false,
    tint: Color? = null,
    cornerRadius: Dp = 5.dp,
    borderWidth: Dp = 1.dp,
    labelFontSize: TextUnit = 15.sp,
    onClick: (() -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode
    val shape = RoundedCornerShape(cornerRadius)
    val slotBg = when {
        onDarkFelt -> Color.Black.copy(alpha = if (effectiveOled) 0.34f else 0.24f)
        effectiveOled -> Color.Black
        isDark -> Color(0xFF1E293B).copy(alpha = 0.7f)
        else -> Color(0xFFCBD5E1).copy(alpha = 0.65f)
    }
    val slotBorder = when {
        isHighlighted -> CardSelectedGold
        onDarkFelt -> Color.White.copy(alpha = 0.24f)
        effectiveOled -> Color(0xFF334155)
        isDark -> Color(0xFF334155)
        else -> Color(0xFF94A3B8)
    }
    val labelTint = tint ?: when {
        onDarkFelt -> Color.White.copy(alpha = 0.65f)
        effectiveOled -> Color(0xFF64748B)
        isDark -> Color(0xFF94A3B8)
        else -> Color(0xFF475569)
    }

    Box(
        modifier = modifier
            .aspectRatio(0.70f)
            .clip(shape)
            .background(slotBg)
            .border(
                width = if (isHighlighted) 2.dp else borderWidth,
                color = slotBorder,
                shape = shape
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                color = labelTint,
                style = TextStyle(
                    fontSize = labelFontSize,
                    lineHeight = labelFontSize,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim = LineHeightStyle.Trim.Both
                    )
                ),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
