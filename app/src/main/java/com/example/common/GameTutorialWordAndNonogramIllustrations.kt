package com.example.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.nonogram.NonogramCrossIcon
import com.example.nonogram.NonogramFillIcon
import com.example.nonogram.NonogramSecondaryActionButton
import com.example.nonogram.NonogramToolToggleButton
import com.example.ui.theme.OutfitFontFamily

@Composable
internal fun WordAndNonogramTutorialIllustration(
    visualType: TutorialVisualType,
    isOledMode: Boolean,
    isDark: Boolean,
    accent: Color
) {
    when (visualType) {
        TutorialVisualType.WORD_GUESS_GRID -> MiniWordGuessRow(
            letters = listOf(
                'C' to MiniWordGuessEval.TYPED,
                'R' to MiniWordGuessEval.TYPED,
                'A' to MiniWordGuessEval.TYPED,
                'N' to MiniWordGuessEval.TYPED,
                'E' to MiniWordGuessEval.TYPED
            ),
            isOledMode = isOledMode,
            isDark = isDark
        )

        TutorialVisualType.WORD_GUESS_GREEN -> MiniWordGuessRow(
            letters = listOf(
                'W' to MiniWordGuessEval.CORRECT,
                'E' to MiniWordGuessEval.ABSENT,
                'A' to MiniWordGuessEval.ABSENT,
                'R' to MiniWordGuessEval.ABSENT,
                'Y' to MiniWordGuessEval.ABSENT
            ),
            isOledMode = isOledMode,
            isDark = isDark
        )

        TutorialVisualType.WORD_GUESS_YELLOW -> MiniWordGuessRow(
            letters = listOf(
                'P' to MiniWordGuessEval.ABSENT,
                'I' to MiniWordGuessEval.PRESENT,
                'L' to MiniWordGuessEval.ABSENT,
                'L' to MiniWordGuessEval.ABSENT,
                'S' to MiniWordGuessEval.ABSENT
            ),
            isOledMode = isOledMode,
            isDark = isDark
        )

        TutorialVisualType.WORD_GUESS_KEYBOARD -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val effectiveOled = isDark && isOledMode
            val defaultKeyBg = when {
                effectiveOled -> Color(0xFF272B36)
                isDark -> Color(0xFF475569)
                else -> Color(0xFFCBD5E1)
            }
            val absentKeyBg = when {
                effectiveOled -> Color(0xFF13161C)
                isDark -> Color(0xFF1E293B)
                else -> Color(0xFF64748B)
            }
            val colorblindMode = com.example.ui.theme.LocalColorblindMode.current
            val keyCorrectColor = if (colorblindMode) com.example.ui.theme.ColorblindCorrectOrange else Color(0xFF16A34A)
            val keyPresentColor = if (colorblindMode) com.example.ui.theme.ColorblindPresentBlue else Color(0xFFCA8A04)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    'Q' to MiniWordGuessEval.TYPED,
                    'W' to MiniWordGuessEval.CORRECT,
                    'E' to MiniWordGuessEval.ABSENT,
                    'R' to MiniWordGuessEval.PRESENT,
                    'T' to MiniWordGuessEval.TYPED
                ).forEach { (ch, eval) ->
                    val keyBg = when (eval) {
                        MiniWordGuessEval.CORRECT -> keyCorrectColor
                        MiniWordGuessEval.PRESENT -> keyPresentColor
                        MiniWordGuessEval.ABSENT -> absentKeyBg
                        MiniWordGuessEval.TYPED -> defaultKeyBg
                    }
                    val textColor = when {
                        eval != MiniWordGuessEval.TYPED -> Color.White
                        isDark -> Color.White
                        else -> Color(0xFF0F172A)
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 32.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(keyBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ch.toString(),
                            color = textColor,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
            ArcadePillButton(label = stringResource(R.string.tutorial_wg_hard_mode), selected = true, isOledMode = isOledMode, accentColor = accent, onClick = {})
        }

        TutorialVisualType.WORD_GUESS_HURDLE -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val effectiveOled = isDark && isOledMode
            val emptyBg = when {
                effectiveOled -> Color(0xFF0A0A0A)
                isDark -> Color(0xFF0F172A)
                else -> Color(0xFFF8FAFC)
            }
            val emptyBorder = when {
                effectiveOled -> Color(0xFF27272A)
                isDark -> Color(0xFF334155)
                else -> Color(0xFFCBD5E1)
            }
            val absentBg = when {
                effectiveOled -> Color(0xFF1F242D)
                isDark -> Color(0xFF334155)
                else -> Color(0xFF64748B)
            }
            val colorblindMode = com.example.ui.theme.LocalColorblindMode.current
            val correctBg = if (colorblindMode) com.example.ui.theme.ColorblindCorrectOrange else Color(0xFF16A34A)
            val presentBg = if (colorblindMode) com.example.ui.theme.ColorblindPresentBlue else Color(0xFFCA8A04)
            val secondaryTextColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (r in 1..5) {
                        Box(
                            modifier = Modifier
                                .size(width = 14.dp, height = 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (r < 5) correctBg else accent)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.tutorial_wg_hurdle_sample),
                    color = secondaryTextColor,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp
                )
            }

            val carryoverRows = listOf(
                listOf(absentBg, presentBg, absentBg, absentBg, absentBg),
                listOf(correctBg, absentBg, absentBg, presentBg, absentBg),
                listOf(absentBg, absentBg, correctBg, absentBg, presentBg),
                listOf(correctBg, absentBg, correctBg, correctBg, absentBg)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                carryoverRows.forEach { rowColors ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        rowColors.forEach { bg ->
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(bg)
                            )
                        }
                    }
                }
                repeat(2) { idx ->
                    val border = if (idx == 0) accent.copy(alpha = 0.85f) else emptyBorder
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(5) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(emptyBg)
                                    .border(1.2.dp, border, RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }

        TutorialVisualType.WC_WHEEL -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val effectiveOled = isDark && isOledMode
            val wheelBg = when {
                effectiveOled -> Color(0xFF0E131D)
                isDark -> Color(0xFF1E293B).copy(alpha = 0.92f)
                else -> Color.White.copy(alpha = 0.94f)
            }
            val wheelBorder = when {
                effectiveOled -> Color(0xFF283548)
                isDark -> Color(0xFF334155)
                else -> Color(0xFFCBD5E1)
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent)
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "STAR",
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    letterSpacing = 1.5.sp
                )
            }
            Box(
                modifier = Modifier
                    .size(98.dp)
                    .clip(CircleShape)
                    .background(wheelBg)
                    .border(2.dp, wheelBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val top = Offset(size.width * 0.50f, size.height * 0.19f)
                    val left = Offset(size.width * 0.19f, size.height * 0.50f)
                    val bottom = Offset(size.width * 0.50f, size.height * 0.81f)
                    val right = Offset(size.width * 0.81f, size.height * 0.50f)
                    val path = Path().apply {
                        moveTo(top.x, top.y)
                        lineTo(left.x, left.y)
                        lineTo(bottom.x, bottom.y)
                        lineTo(right.x, right.y)
                    }
                    drawPath(
                        path = path,
                        color = accent.copy(alpha = 0.72f),
                        style = Stroke(
                            width = 4.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                val nodes = listOf(
                    Alignment.TopCenter to "S",
                    Alignment.CenterStart to "T",
                    Alignment.BottomCenter to "A",
                    Alignment.CenterEnd to "R"
                )
                nodes.forEach { (align, letter) ->
                    Box(
                        modifier = Modifier
                            .align(align)
                            .padding(5.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = letter,
                            color = Color.White,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (com.example.ui.theme.LocalColorblindMode.current) {
                                com.example.ui.theme.ColorblindSuccessLight
                            } else {
                                Color(0xFF16A34A)
                            }
                        )
                        .border(1.5.dp, Color.White.copy(alpha = 0.92f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        TutorialVisualType.WC_CROSSWORD -> Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                MiniCrosswordCell("B", filled = true, accent = accent, isDark = isDark, isOledMode = isOledMode)
                MiniCrosswordCell("E", filled = true, accent = accent, isDark = isDark, isOledMode = isOledMode)
                MiniCrosswordCell("A", filled = true, accent = accent, isDark = isDark, isOledMode = isOledMode)
                MiniCrosswordCell("T", filled = true, accent = accent, isDark = isDark, isOledMode = isOledMode)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Spacer(modifier = Modifier.size(28.dp))
                MiniCrosswordCell("A", filled = false, accent = accent, isDark = isDark, isOledMode = isOledMode)
                Spacer(modifier = Modifier.size(28.dp))
                MiniCrosswordCell("E", filled = false, accent = accent, isDark = isDark, isOledMode = isOledMode)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Spacer(modifier = Modifier.size(28.dp))
                MiniCrosswordCell("T", filled = false, accent = accent, isDark = isDark, isOledMode = isOledMode)
                Spacer(modifier = Modifier.size(28.dp))
                MiniCrosswordCell("A", filled = false, accent = accent, isDark = isDark, isOledMode = isOledMode)
            }
        }

        TutorialVisualType.WC_BONUS -> Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TutorialWheelButtonPreview(
                icon = Icons.Default.MenuBook,
                label = stringResource(R.string.tutorial_wc_bonus_words),
                badgeText = "3",
                accent = accent,
                isDark = isDark,
                isOledMode = isOledMode
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            TutorialWheelButtonPreview(
                icon = Icons.Default.Lightbulb,
                label = stringResource(R.string.tutorial_wc_hint_earned),
                badgeText = "+1",
                accent = accent,
                isDark = isDark,
                isOledMode = isOledMode
            )
        }

        TutorialVisualType.WC_HINTS -> Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TutorialWheelButtonPreview(
                icon = Icons.Default.Shuffle,
                label = stringResource(R.string.action_shuffle),
                accent = accent,
                isDark = isDark,
                isOledMode = isOledMode
            )
            TutorialWheelButtonPreview(
                icon = Icons.Default.Lightbulb,
                label = stringResource(R.string.action_hint),
                badgeText = "2",
                accent = accent,
                isDark = isDark,
                isOledMode = isOledMode
            )
            TutorialWheelButtonPreview(
                icon = Icons.Default.SkipNext,
                label = stringResource(R.string.action_skip),
                accent = accent,
                isDark = isDark,
                isOledMode = isOledMode
            )
        }

        TutorialVisualType.NONOGRAM_CLUES -> MiniNonogramRow(
            clue = "4",
            cells = listOf(false, true, true, true, true),
            crossAt = emptySet(),
            clueDimmed = true,
            accent = accent,
            isDark = isDark,
            isOledMode = isOledMode
        )

        TutorialVisualType.NONOGRAM_GAP -> MiniNonogramRow(
            clue = "2 1",
            cells = listOf(true, true, false, false, true),
            crossAt = setOf(2),
            clueDimmed = false,
            accent = accent,
            isDark = isDark,
            isOledMode = isOledMode
        )

        TutorialVisualType.NONOGRAM_CROSS -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NonogramToolToggleButton(
                label = stringResource(R.string.tutorial_nonogram_fill),
                iconContent = { tint -> NonogramFillIcon(tint = tint) },
                selected = false,
                selectedBg = accent,
                isDark = isDark,
                isOledMode = isOledMode,
                onClick = {},
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            )
            NonogramToolToggleButton(
                label = stringResource(R.string.tutorial_nonogram_cross),
                iconContent = { tint -> NonogramCrossIcon(tint = tint) },
                selected = true,
                selectedBg = Color(0xFF0284C7),
                isDark = isDark,
                isOledMode = isOledMode,
                onClick = {},
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            )
        }

        TutorialVisualType.NONOGRAM_SIZES -> Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArcadePillButton(label = "5×5", selected = true, isOledMode = isOledMode, accentColor = accent, onClick = {})
            ArcadePillButton(label = "10×10", selected = false, isOledMode = isOledMode, onClick = {})
            ArcadePillButton(label = "15×15", selected = false, isOledMode = isOledMode, onClick = {})
        }

        TutorialVisualType.NONOGRAM_ZOOM_PAN -> Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NonogramSecondaryActionButton(
                label = stringResource(R.string.tutorial_nonogram_zoom_sample),
                icon = Icons.Default.ZoomIn,
                selected = true,
                accentColor = accent,
                isOledMode = isOledMode,
                onClick = {},
                modifier = Modifier.defaultMinSize(minHeight = 40.dp)
            )
            NonogramSecondaryActionButton(
                label = stringResource(R.string.tutorial_nonogram_pan_grid),
                icon = Icons.Default.OpenWith,
                selected = false,
                isOledMode = isOledMode,
                onClick = {},
                modifier = Modifier.defaultMinSize(minHeight = 40.dp)
            )
        }
        else -> Unit
    }
}
