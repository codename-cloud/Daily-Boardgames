package com.example.wordconnect

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.ResolvedBoardThemeColors
import com.example.ui.theme.OutfitFontFamily

@Composable
internal fun CrosswordGridBoard(
    puzzle: CrosswordPuzzle,
    revealedCells: Set<GridCoord>,
    foundWords: Set<String> = emptySet(),
    isDark: Boolean,
    isOledMode: Boolean,
    accentColor: Color = WordConnectAccent,
    boardThemeColors: ResolvedBoardThemeColors? = null,
    onSolvedWordsTapped: ((List<String>) -> Unit)? = null
) {
    val rows = puzzle.rows.coerceAtLeast(1)
    val cols = puzzle.cols.coerceAtLeast(1)
    val effectiveOled = isDark && isOledMode
    val coordToSolvedWords = remember(puzzle, foundWords) {
        buildMap<GridCoord, MutableList<String>> {
            puzzle.placedWords.forEach { placed ->
                if (placed.word in foundWords) {
                    placed.coords().forEach { coord ->
                        getOrPut(coord) { mutableListOf() }.add(placed.word)
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("wordconnect_grid"),
        contentAlignment = Alignment.Center
    ) {
        val gap = if (cols >= 9 || rows >= 9) 3.dp else 4.dp
        val maxTileW = (maxWidth - gap * (cols - 1)) / cols
        val maxTileH = (maxHeight - gap * (rows - 1)) / rows
        val baseTileSize = minOf(maxTileW, maxTileH).coerceIn(22.dp, 46.dp)
        val canZoom = baseTileSize < 34.dp || cols >= 8 || rows >= 8
        var isZoomed by remember(puzzle.puzzleNumber, cols, rows) { mutableStateOf(false) }
        val tileSize = if (canZoom && isZoomed) {
            (baseTileSize * 1.5f).coerceIn(36.dp, 50.dp)
        } else {
            baseTileSize
        }
        val cornerRadius = (tileSize.value * 0.2f).coerceIn(4f, 8f).dp
        val letterSize = (tileSize.value * 0.52f).coerceIn(12f, 24f).sp
        val hScrollState = rememberScrollState()
        val vScrollState = rememberScrollState()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (canZoom && isZoomed) {
                        Modifier
                            .horizontalScroll(hScrollState)
                            .verticalScroll(vScrollState)
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(gap),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            for (r in 0 until rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (c in 0 until cols) {
                        val coord = GridCoord(r, c)
                        val letter = puzzle.cellLetters[coord]
                        if (letter == null) {
                            Spacer(modifier = Modifier.size(tileSize))
                        } else {
                            val isRevealed = coord in revealedCells
                            val popScale by animateFloatAsState(
                                targetValue = if (isRevealed) 1f else 0.96f,
                                animationSpec = spring(dampingRatio = 0.55f, stiffness = 450f),
                                label = "wc_cell_${r}_$c"
                            )
                            val tileBg = when {
                                isRevealed -> accentColor
                                boardThemeColors != null -> boardThemeColors.surfaceBackground
                                effectiveOled -> Color(0xFF141821)
                                isDark -> Color(0xFF1E293B)
                                else -> Color.White.copy(alpha = 0.92f)
                            }
                            val tileBorder = when {
                                isRevealed -> accentColor
                                boardThemeColors != null -> boardThemeColors.borderColor
                                effectiveOled -> Color(0xFF334155)
                                isDark -> Color(0xFF475569)
                                else -> Color(0xFF94A3B8)
                            }

                            val nonEmptySolved = coordToSolvedWords[coord]?.takeIf { it.isNotEmpty() }

                            Box(
                                modifier = Modifier
                                    .size(tileSize)
                                    .graphicsLayer {
                                        scaleX = popScale
                                        scaleY = popScale
                                    }
                                    .clip(RoundedCornerShape(cornerRadius))
                                    .background(tileBg)
                                    .border(
                                        width = 1.25.dp,
                                        color = tileBorder,
                                        shape = RoundedCornerShape(cornerRadius)
                                    )
                                    .then(
                                        if (onSolvedWordsTapped != null && isRevealed && nonEmptySolved != null) {
                                            val defineLabel = stringResource(
                                                R.string.wc_define_word_label,
                                                nonEmptySolved.joinToString(" or ")
                                            )
                                            val seeDefLabel = stringResource(R.string.wc_see_definition)
                                            Modifier
                                                .semantics {
                                                    contentDescription = defineLabel
                                                }
                                                .clickable(
                                                    role = Role.Button,
                                                    onClickLabel = seeDefLabel
                                                ) {
                                                    onSolvedWordsTapped.invoke(nonEmptySolved.distinct())
                                                }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .testTag("wordconnect_cell_${r}_${c}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isRevealed) {
                                    Text(
                                        text = letter.toString(),
                                        color = Color.White,
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = letterSize,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        if (canZoom) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(48.dp)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (isZoomed) {
                            stringResource(R.string.wc_cd_zoom_reset)
                        } else {
                            stringResource(R.string.wc_cd_zoom_in)
                        },
                        onClick = { isZoomed = !isZoomed }
                    )
                    .testTag("wordconnect_zoom_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (isZoomed) {
                                accentColor.copy(alpha = 0.92f)
                            } else if (isDark || effectiveOled) {
                                Color(0xFF1E293B).copy(alpha = 0.88f)
                            } else {
                                Color.White.copy(alpha = 0.92f)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (isZoomed) accentColor else Color(0xFF64748B).copy(alpha = 0.5f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isZoomed) Icons.Default.ZoomOut else Icons.Default.ZoomIn,
                        contentDescription = if (isZoomed) {
                            stringResource(R.string.wc_cd_zoom_out)
                        } else {
                            stringResource(R.string.wc_cd_zoom_in)
                        },
                        tint = if (isZoomed) Color.White else if (isDark || effectiveOled) Color(0xFFE2E8F0) else Color(0xFF0F172A),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun WordPreviewBar(
    activeWord: String,
    feedbackMessage: String?,
    shakeTrigger: Int,
    isDark: Boolean,
    isOledMode: Boolean,
    accentColor: Color = WordConnectAccent,
    modifier: Modifier = Modifier
) {
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            val offsets = listOf(-12f, 12f, -9f, 9f, -5f, 5f, 0f)
            for (target in offsets) {
                shakeOffset.animateTo(target, tween(durationMillis = 36))
            }
        }
    }

    val effectiveOled = isDark && isOledMode
    Box(
        modifier = modifier
            .height(36.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        when {
            activeWord.isNotEmpty() -> {
                Box(
                    modifier = Modifier
                        .graphicsLayer { translationX = shakeOffset.value }
                        .clip(RoundedCornerShape(18.dp))
                        .background(accentColor)
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .testTag("wordconnect_preview_pill"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activeWord,
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        letterSpacing = 2.sp
                    )
                }
            }

            feedbackMessage != null -> {
                val text = feedbackMessage.orEmpty()
                val bg = if (effectiveOled) {
                    Color(0xFF1E293B)
                } else if (isDark) {
                    Color(0xFFF8FAFC)
                } else {
                    Color(0xFF0F172A)
                }
                val fg = if (!effectiveOled && isDark) {
                    Color(0xFF0F172A)
                } else {
                    Color.White
                }

                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(120)),
                    exit = fadeOut(tween(160))
                ) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer { translationX = shakeOffset.value }
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("wordconnect_feedback_banner"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = text,
                            color = fg,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
