package com.example.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cards.CardBackTheme
import com.example.cards.EmptyCardSlot
import com.example.cards.PlayingCard
import com.example.cards.PlayingCardView
import com.example.cards.Rank
import com.example.cards.Suit

@Composable
internal fun SolitaireTilePreview(
    tileW: Dp,
    tileH: Dp,
    cardBackTheme: CardBackTheme = CardBackTheme.BLUE
) {
    val cardH = tileH * 0.56f
    val cardW = cardH * 0.70f
    val corner = (cardW * 0.10f).coerceIn(2.dp, 5.dp)
    val gap = tileW * 0.05f

    Row(
        modifier = Modifier.padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayingCardView(
            card = PlayingCard(Suit.SPADES, Rank.ACE, isFaceUp = true),
            cornerRadius = corner,
            cardWidth = cardW,
            cardHeight = cardH
        )
        PlayingCardView(
            card = PlayingCard(Suit.HEARTS, Rank.ACE, isFaceUp = true),
            cornerRadius = corner,
            cardWidth = cardW,
            cardHeight = cardH
        )
        PlayingCardView(
            card = PlayingCard(Suit.SPADES, Rank.ACE, isFaceUp = false),
            cardBackTheme = cardBackTheme,
            cornerRadius = corner,
            cardWidth = cardW,
            cardHeight = cardH
        )
    }
}

@Composable
internal fun FreeCellTilePreview(tileH: Dp) {
    val cardH = tileH * 0.43f
    val cardW = cardH * 0.70f
    val corner = (cardW * 0.11f).coerceIn(2.dp, 4.5.dp)
    val slotBorder = (cardW * 0.055f).coerceIn(0.6.dp, 1.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(tileH * 0.04f)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(cardW * 0.24f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmptyCardSlot(
                label = "",
                onDarkFelt = true,
                cornerRadius = corner,
                borderWidth = slotBorder,
                modifier = Modifier
                    .width(cardW)
                    .height(cardH)
            )
            EmptyCardSlot(
                label = "",
                onDarkFelt = true,
                cornerRadius = corner,
                borderWidth = slotBorder,
                modifier = Modifier
                    .width(cardW)
                    .height(cardH)
            )
        }

        Box(
            modifier = Modifier
                .width(cardW * 2.12f)
                .height(cardH * 1.10f)
        ) {
            PlayingCardView(
                card = PlayingCard(Suit.DIAMONDS, Rank.SEVEN, isFaceUp = true),
                cornerRadius = corner,
                cardWidth = cardW,
                cardHeight = cardH,
                modifier = Modifier.align(Alignment.TopStart)
            )
            PlayingCardView(
                card = PlayingCard(Suit.CLUBS, Rank.SIX, isFaceUp = true),
                cornerRadius = corner,
                cardWidth = cardW,
                cardHeight = cardH,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}

@Composable
internal fun SpiderTilePreview(
    tileW: Dp,
    tileH: Dp,
    cardBackTheme: CardBackTheme = CardBackTheme.PURPLE
) {
    val density = LocalDensity.current
    val cardH = tileH * 0.48f
    val cardW = cardH * 0.70f
    val corner = (cardW * 0.11f).coerceIn(2.dp, 4.5.dp)
    val stepY = cardH * 0.30f
    val slotBorder = (cardW * 0.055f).coerceIn(0.6.dp, 1.dp)
    val slotLabelSp = with(density) { (cardH * 0.38f).toSp() }

    Row(
        horizontalArrangement = Arrangement.spacedBy(tileW * 0.055f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayingCardView(
            card = PlayingCard(Suit.SPADES, Rank.ACE, isFaceUp = false),
            cardBackTheme = cardBackTheme,
            cornerRadius = corner,
            cardWidth = cardW,
            cardHeight = cardH
        )

        Box(
            modifier = Modifier
                .width(cardW)
                .height(cardH + stepY * 2)
        ) {
            PlayingCardView(
                card = PlayingCard(Suit.SPADES, Rank.KING, isFaceUp = true),
                cornerRadius = corner,
                cardWidth = cardW,
                cardHeight = cardH,
                modifier = Modifier.offset(y = 0.dp)
            )
            PlayingCardView(
                card = PlayingCard(Suit.SPADES, Rank.QUEEN, isFaceUp = true),
                cornerRadius = corner,
                cardWidth = cardW,
                cardHeight = cardH,
                modifier = Modifier.offset(y = stepY)
            )
            PlayingCardView(
                card = PlayingCard(Suit.SPADES, Rank.JACK, isFaceUp = true),
                cornerRadius = corner,
                cardWidth = cardW,
                cardHeight = cardH,
                modifier = Modifier.offset(y = stepY * 2)
            )
        }

        EmptyCardSlot(
            label = "K",
            onDarkFelt = true,
            cornerRadius = corner,
            borderWidth = slotBorder,
            labelFontSize = slotLabelSp,
            modifier = Modifier
                .width(cardW)
                .height(cardH)
        )
    }
}
