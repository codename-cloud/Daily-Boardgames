package com.example.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cards.CardTableFelt
import com.example.common.AppSettingsStore
import com.example.common.GameBoardTheme
import com.example.ui.theme.LocalIsDarkTheme

private val TileSlateBackground = Color(0xFF111A2B)

private fun tileFeltBackground(felt: CardTableFelt): Color {
    return if (felt == CardTableFelt.DEFAULT) TileSlateBackground else felt.darkBoardColor
}

private fun tileBoardBackground(theme: GameBoardTheme): Color {
    return if (theme == GameBoardTheme.DEFAULT) TileSlateBackground else theme.darkScreenBg
}

internal fun centeredTileTextStyle(
    fontSize: TextUnit,
    fontFamily: FontFamily,
    fontWeight: FontWeight,
    textAlign: TextAlign = TextAlign.Center
): TextStyle = TextStyle(
    fontFamily = fontFamily,
    fontWeight = fontWeight,
    fontSize = fontSize,
    lineHeight = fontSize,
    textAlign = textAlign,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

@Composable
fun GameTileArtwork(
    entry: GameMenuEntry,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val appSettings by AppSettingsStore.settings.collectAsStateWithLifecycle()
    val tileBackground = when (entry.destination) {
        GameDestination.MINESWEEPER -> tileBoardBackground(appSettings.minesweeperTheme)
        GameDestination.SOLITAIRE -> tileFeltBackground(appSettings.solitaireTableFelt)
        GameDestination.FREECELL -> tileFeltBackground(appSettings.freecellTableFelt)
        GameDestination.SPIDER_SOLITAIRE -> tileFeltBackground(appSettings.spiderTableFelt)
        GameDestination.SUDOKU -> tileBoardBackground(appSettings.sudokuTheme)
        GameDestination.WORD_GUESS -> tileBoardBackground(appSettings.wordGuessTheme)
        GameDestination.WORD_CONNECT -> tileBoardBackground(appSettings.wordConnectTheme)
        GameDestination.NONOGRAM -> tileBoardBackground(appSettings.nonogramTheme)
    }
    CompositionLocalProvider(LocalIsDarkTheme provides true) {
        BoxWithConstraints(
            modifier = modifier
                .background(tileBackground)
                .semantics { contentDescription = "${entry.title} preview" }
                .padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            val tileW = maxWidth
            val tileH = maxHeight

            when (entry.destination) {
                GameDestination.MINESWEEPER -> MinesweeperTilePreview(
                    tileH = tileH,
                    boardTheme = appSettings.minesweeperTheme,
                    dimSatisfiedNumbers = appSettings.minesweeperDimSatisfiedNumbers
                )
                GameDestination.SOLITAIRE -> SolitaireTilePreview(
                    tileW = tileW,
                    tileH = tileH,
                    cardBackTheme = appSettings.solitaireCardBackTheme
                )
                GameDestination.FREECELL -> FreeCellTilePreview(tileH = tileH)
                GameDestination.SPIDER_SOLITAIRE -> SpiderTilePreview(
                    tileW = tileW,
                    tileH = tileH,
                    cardBackTheme = appSettings.spiderCardBackTheme
                )
                GameDestination.SUDOKU -> SudokuTilePreview(
                    tileH = tileH,
                    boardTheme = appSettings.sudokuTheme
                )
                GameDestination.WORD_GUESS -> WordGuessTilePreview(tileH = tileH)
                GameDestination.WORD_CONNECT -> WordConnectTilePreview(
                    tileW = tileW,
                    tileH = tileH,
                    boardTheme = appSettings.wordConnectTheme
                )
                GameDestination.NONOGRAM -> NonogramTilePreview(
                    tileH = tileH,
                    boardTheme = appSettings.nonogramTheme
                )
            }
        }
    }
}
