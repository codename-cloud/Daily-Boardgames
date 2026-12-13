package com.example

import androidx.compose.ui.unit.dp
import com.example.cards.computeTableauCascadeOffsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TableauCascadeTest {

    @Test
    fun shortColumnUsesDefaultStepsWithoutCompression() {
        // 2 face-down + 3 face-up cards
        val flags = listOf(false, false, true, true, true)
        val offsets = computeTableauCascadeOffsets(
            faceUpFlags = flags,
            availableHeight = 300.dp,
            cardHeight = 76.dp,
            defaultFaceDownStep = 6.dp,
            minFaceDownStep = 3.5.dp,
            defaultFaceUpStep = 22.dp,
            minFaceUpStep = 20.dp
        )

        assertEquals(listOf(0f, 6f, 12f, 34f, 56f), offsets.map { it.value })
    }

    @Test
    fun mediumColumnCompressesFaceDownBeforeFaceUp() {
        // Landscape-like viewport: availableHeight = 200.dp, cardHeight = 76.dp -> maxUsable = 124.dp
        // 6 face-down + 5 face-up (4 face-up intervals):
        // Default: 6*6 + 4*22 = 36 + 88 = 124dp (fits cleanly), bump to 5 face-down + 6 face-up (5*22=110, 5 down intervals -> 14dp budget/5 = 2.8? wait: 4 down + 5 up = 4*6 + 4*22 = 112; let's use maxUsable=110 with 5 down + 5 up)
        // 5 down + 5 up (4 up steps * 22 = 88 -> remainingAfterFullUp = 22dp -> 22/5 = 4.4dp >= 3.5dp!)
        val flags = List(5) { false } + List(5) { true }
        val offsets = computeTableauCascadeOffsets(
            faceUpFlags = flags,
            availableHeight = 186.dp, // maxUsable = 186 - 76 = 110.dp
            cardHeight = 76.dp,
            defaultFaceDownStep = 6.dp,
            minFaceDownStep = 3.5.dp,
            defaultFaceUpStep = 22.dp,
            minFaceUpStep = 20.dp
        )

        // Face-down intervals shrink to 4.4dp, face-up intervals stay full 22dp
        for (i in 0 until 5) {
            assertEquals(4.4f, offsets[i + 1].value - offsets[i].value, 0.01f)
        }
        for (i in 5 until 9) {
            assertEquals(22f, offsets[i + 1].value - offsets[i].value, 0.01f)
        }
        assertTrue(offsets.last() + 76.dp <= 186.dp)
    }

    @Test
    fun longLandscapeColumnPreservesMinFaceUpStepAndOverflowsForScrolling() {
        // Extreme Spider landscape stack: 4 face-down + 16 face-up cards in 210.dp height
        val flags = List(4) { false } + List(16) { true }
        val minFaceDown = 3.5.dp
        val minFaceUp = 20.9.dp
        val availableHeight = 210.dp
        val cardHeight = 76.dp

        val offsets = computeTableauCascadeOffsets(
            faceUpFlags = flags,
            availableHeight = availableHeight,
            cardHeight = cardHeight,
            defaultFaceDownStep = 6.dp,
            minFaceDownStep = minFaceDown,
            defaultFaceUpStep = 21.3.dp,
            minFaceUpStep = minFaceUp
        )

        for (i in 0 until 4) {
            assertEquals(minFaceDown.value, offsets[i + 1].value - offsets[i].value, 0.01f)
        }
        for (i in 4 until flags.lastIndex) {
            assertEquals(minFaceUp.value, offsets[i + 1].value - offsets[i].value, 0.01f)
        }
        assertTrue(offsets.last() + cardHeight > availableHeight)
    }
}
