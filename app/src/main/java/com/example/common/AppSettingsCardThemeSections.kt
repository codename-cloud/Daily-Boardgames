package com.example.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.cards.CardBackTheme
import com.example.cards.CardTableFelt
import com.example.cards.CourtCardStyle
import com.example.cards.Suit
import com.example.cards.SuitSymbolCanvas
import com.example.cards.cardInkColor
import com.example.ui.theme.ColorblindCorrectOrange
import com.example.ui.theme.ColorblindPresentBlue
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily

@Composable
internal fun <T> SettingsOptionChipGrid(
    sectionTitle: String,
    sectionSubtitle: String,
    sectionTestTag: String,
    items: List<T>,
    selectedItem: T,
    onSelectItem: (T) -> Unit,
    labelFor: (T) -> String,
    testTagFor: (T) -> String,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color,
    swatchFor: @Composable (T) -> Unit
) {
    val rows = remember(items) { items.chunked(2) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(sectionTestTag),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column {
            Text(
                text = sectionTitle,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = titleColor
            )
            Text(
                text = sectionSubtitle,
                fontSize = 12.sp,
                color = subTextColor
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { item ->
                        val isSelected = selectedItem == item
                        val chipBg = if (effectiveOledMode) {
                            if (isSelected) Color(0xFF222222) else Color(0xFF161616)
                        } else {
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                        val chipBorder = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else if (effectiveOledMode) {
                            Color(0xFF333333)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(chipBg)
                                .border(if (isSelected) 1.5.dp else 1.dp, chipBorder, RoundedCornerShape(10.dp))
                                .clickable { onSelectItem(item) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag(testTagFor(item)),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            swatchFor(item)
                            Text(
                                text = labelFor(item),
                                fontSize = 12.sp,
                                lineHeight = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (rowItems.size < 2) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun CardBackThemeSelectorSection(
    selectedTheme: CardBackTheme,
    onSelectTheme: (CardBackTheme) -> Unit,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    SettingsOptionChipGrid(
        sectionTitle = stringResource(R.string.settings_card_back_title),
        sectionSubtitle = stringResource(R.string.settings_card_back_desc),
        sectionTestTag = "card_back_theme_section",
        items = CardBackTheme.entries,
        selectedItem = selectedTheme,
        onSelectItem = onSelectTheme,
        labelFor = { it.label },
        testTagFor = { "card_back_option_${it.name.lowercase()}" },
        effectiveOledMode = effectiveOledMode,
        titleColor = titleColor,
        subTextColor = subTextColor
    ) { theme ->
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(19.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(theme.primaryColor, theme.secondaryColor)
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(3.dp))
        )
    }
}

@Composable
internal fun CardTableFeltSelectorSection(
    selectedFelt: CardTableFelt,
    onSelectFelt: (CardTableFelt) -> Unit,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    val isDark = LocalIsDarkTheme.current
    SettingsOptionChipGrid(
        sectionTitle = stringResource(R.string.settings_table_felt_title),
        sectionSubtitle = stringResource(R.string.settings_table_felt_desc),
        sectionTestTag = "table_felt_section",
        items = CardTableFelt.entries,
        selectedItem = selectedFelt,
        onSelectItem = onSelectFelt,
        labelFor = { it.label },
        testTagFor = { "table_felt_option_${it.name.lowercase()}" },
        effectiveOledMode = effectiveOledMode,
        titleColor = titleColor,
        subTextColor = subTextColor
    ) { felt ->
        val swatchColor = when {
            isDark && effectiveOledMode -> felt.oledBoardColor
            isDark -> felt.darkBoardColor
            else -> felt.lightBoardColor
        }
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(
                    1.dp,
                    if (isDark || felt != CardTableFelt.DEFAULT) Color.White.copy(alpha = 0.45f) else Color(0xFF64748B),
                    CircleShape
                )
        )
    }
}

@Composable
internal fun FourColorDeckSettingRow(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    titleColor: Color,
    subTextColor: Color
) {
    val previewSuits = remember { listOf(Suit.HEARTS, Suit.DIAMONDS, Suit.CLUBS, Suit.SPADES) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("four_color_deck_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_four_color_deck_title),
            subtitle = stringResource(R.string.settings_four_color_deck_desc),
            checked = enabled,
            onCheckedChange = onToggle,
            titleColor = titleColor,
            subTextColor = subTextColor,
            switchTestTag = "four_color_deck_switch"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            previewSuits.forEach { suit ->
                val ink = suit.cardInkColor(fourColorDeck = enabled)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFF94A3B8).copy(alpha = 0.45f), RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    SuitSymbolCanvas(
                        suit = suit,
                        color = ink,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ColorblindModeSettingRow(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    titleColor: Color,
    subTextColor: Color
) {
    val previewSuits = remember { listOf(Suit.HEARTS, Suit.DIAMONDS, Suit.CLUBS, Suit.SPADES) }
    val correctColor = if (enabled) ColorblindCorrectOrange else Color(0xFF16A34A)
    val presentColor = if (enabled) ColorblindPresentBlue else Color(0xFFCA8A04)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("colorblind_mode_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_colorblind_mode_title),
            subtitle = stringResource(R.string.settings_colorblind_mode_desc),
            checked = enabled,
            onCheckedChange = onToggle,
            titleColor = titleColor,
            subTextColor = subTextColor,
            switchTestTag = "colorblind_mode_switch"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(correctColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "A",
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
                if (enabled) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(8.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(presentColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "B",
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
                if (enabled) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.5.dp)
                            .size(6.5.dp)
                            .border(1.3.dp, Color.White, CircleShape)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFF94A3B8).copy(alpha = 0.45f), RoundedCornerShape(7.dp)),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                previewSuits.forEach { suit ->
                    SuitSymbolCanvas(
                        suit = suit,
                        color = suit.cardInkColor(fourColorDeck = enabled),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun CourtCardStyleSelectorSection(
    selectedStyle: CourtCardStyle,
    fourColorDeck: Boolean,
    onSelectStyle: (CourtCardStyle) -> Unit,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("court_card_style_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column {
            Text(
                text = stringResource(R.string.settings_court_card_style_title),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = titleColor
            )
            Text(
                text = stringResource(R.string.settings_court_card_style_desc),
                fontSize = 12.sp,
                color = subTextColor
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CourtCardStyle.entries.forEach { style ->
                val isSelected = selectedStyle == style
                val chipBg = if (effectiveOledMode) {
                    if (isSelected) Color(0xFF222222) else Color(0xFF161616)
                } else {
                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                }
                val chipBorder = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else if (effectiveOledMode) {
                    Color(0xFF333333)
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                }
                val previewInk = Suit.DIAMONDS.cardInkColor(fourColorDeck)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(chipBg)
                        .border(if (isSelected) 1.5.dp else 1.dp, chipBorder, RoundedCornerShape(10.dp))
                        .clickable { onSelectStyle(style) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("court_style_option_${style.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (style == CourtCardStyle.CLASSIC) {
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(26.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFF64748B).copy(alpha = 0.55f), RoundedCornerShape(3.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color(0xFFFDE68A), Color(0xFFDC2626))
                                        )
                                    )
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(26.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White)
                                .border(1.dp, previewInk.copy(alpha = 0.55f), RoundedCornerShape(3.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "K",
                                color = previewInk,
                                fontSize = 13.sp,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = style.label,
                            fontSize = 13.sp,
                            lineHeight = 15.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (style == CourtCardStyle.CLASSIC) {
                                stringResource(R.string.settings_court_style_illustrated)
                            } else {
                                stringResource(R.string.settings_court_style_typographic)
                            },
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            color = subTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
