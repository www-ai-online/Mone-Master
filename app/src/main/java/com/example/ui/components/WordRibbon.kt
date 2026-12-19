enum class RibbonTab { HOME, INSERT, LAYOUT, REVIEW, VIEW }

package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatClear
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertPageBreak
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Subscript
import androidx.compose.material.icons.rounded.Superscript
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BlockAlignment
import com.example.model.DocumentPageConfig
import com.example.model.FontOption
import com.example.model.InlineStyle
import com.example.model.MarginPreset
import com.example.model.PageOrientation
import com.example.model.PageSize
import com.example.model.ParagraphKind
import com.example.model.ViewMode
import com.example.viewmodel.RibbonTab

private val TextColorPalette = listOf(
    "Black" to 0xFF111827L,
    "Slate" to 0xFF475569L,
    "Navy" to 0xFF1E3A8AL,
    "Royal Blue" to 0xFF2563EBL,
    "Teal" to 0xFF0F766EL,
    "Emerald" to 0xFF15803DL,
    "Crimson" to 0xFFDC2626L,
    "Amber" to 0xFFB45309L,
    "Purple" to 0xFF7E22CEL
)

private val HighlightPalette = listOf(
    "Yellow" to 0xFFFEF08AL,
    "Amber" to 0xFFFEF3C7L,
    "Mint" to 0xFFBBF7D0L,
    "Cyan" to 0xFFA5F3FCL,
    "Sky" to 0xFFBFDBFEL,
    "Rose" to 0xFFFBCFE8L,
    "Coral" to 0xFFFECACAL
)

private val FontSizes = listOf(8f, 9f, 10f, 11f, 12f, 14f, 16f, 18f, 20f, 24f, 28f, 36f, 48f, 72f)
private val LineSpacings = listOf(1.0f, 1.15f, 1.25f, 1.5f, 2.0f)

@Composable
fun WordRibbon(
    activeTab: RibbonTab,
    activeStyle: InlineStyle,
    activeParagraphKind: ParagraphKind,
    activeAlignment: BlockAlignment,
    activeLineSpacing: Float,
    pageConfig: DocumentPageConfig,
    builtInFonts: List<FontOption>,
    customFonts: List<FontOption>,
    resolveFontFamily: (String) -> FontFamily,
    onSelectTab: (RibbonTab) -> Unit,
    onSelectParagraphKind: (ParagraphKind) -> Unit,
    onSelectFont: (String) -> Unit,
    onSelectFontSize: (Float) -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onToggleStrikethrough: () -> Unit,
    onToggleSubscript: () -> Unit,
    onToggleSuperscript: () -> Unit,
    onSelectTextColor: (Long?) -> Unit,
    onSelectHighlightColor: (Long?) -> Unit,
    onSelectAlignment: (BlockAlignment) -> Unit,
    onSelectLineSpacing: (Float) -> Unit,
    onClearFormatting: () -> Unit,
    onOpenFindReplace: () -> Unit,
    onOpenTablePicker: () -> Unit,
    onPickImage: () -> Unit,
    onOpenLinkDialog: () -> Unit,
    onInsertQuote: () -> Unit,
    onInsertHorizontalRule: () -> Unit,
    onInsertPageBreak: () -> Unit,
    onOpenFmFonts: () -> Unit,
    onOpenUnicodeConverter: () -> Unit,
    onInsertFmSample: () -> Unit,
    onInsertDate: () -> Unit,
    onSelectPageSize: (PageSize) -> Unit,
    onSelectOrientation: (PageOrientation) -> Unit,
    onSelectMarginPreset: (MarginPreset) -> Unit,
    onOpenPageSetup: () -> Unit,
    onToggleHeaderFooter: (Boolean) -> Unit,
    onSelectViewMode: (ViewMode) -> Unit,
    onSelectZoom: (Int) -> Unit
) {
    var ribbonExpanded by remember { mutableStateOf(true) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            // Ribbon Tabs Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RibbonTab.entries.forEach { tab ->
                        val selected = tab == activeTab && ribbonExpanded
                        Column(
                            modifier = Modifier
                                .focusProperties { canFocus = false }
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .clickable {
                                    if (activeTab == tab && !ribbonExpanded) {
                                        ribbonExpanded = true
                                    } else {
                                        onSelectTab(tab)
                                        ribbonExpanded = true
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("ribbon_tab_${tab.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .width(28.dp)
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                    )
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        onClick = onOpenUnicodeConverter,
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .focusProperties { canFocus = false }
                            .minimumInteractiveComponentSize()
                            .testTag("unicode_to_fm_ribbon_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = "Unicode to FM Converter",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Unicode → FM",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }

                    IconButton(
                        onClick = { ribbonExpanded = !ribbonExpanded },
                        modifier = Modifier.focusProperties { canFocus = false }
                    ) {
                        Icon(
                            imageVector = if (ribbonExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (ribbonExpanded) "Collapse Ribbon" else "Expand Ribbon",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            AnimatedVisibility(visible = ribbonExpanded) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    when (activeTab) {
                        RibbonTab.HOME -> HomeRibbonRow(
                            activeStyle = activeStyle,
                            activeParagraphKind = activeParagraphKind,
                            activeAlignment = activeAlignment,
                            activeLineSpacing = activeLineSpacing,
                            builtInFonts = builtInFonts,
                            customFonts = customFonts,
                            resolveFontFamily = resolveFontFamily,
                            onSelectParagraphKind = onSelectParagraphKind,
                            onSelectFont = onSelectFont,
                            onSelectFontSize = onSelectFontSize,
                            onToggleBold = onToggleBold,
                            onToggleItalic = onToggleItalic,
                            onToggleUnderline = onToggleUnderline,
                            onToggleStrikethrough = onToggleStrikethrough,
                            onToggleSubscript = onToggleSubscript,
                            onToggleSuperscript = onToggleSuperscript,
                            onSelectTextColor = onSelectTextColor,
                            onSelectHighlightColor = onSelectHighlightColor,
                            onSelectAlignment = onSelectAlignment,
                            onSelectLineSpacing = onSelectLineSpacing,
                            onClearFormatting = onClearFormatting,
                            onOpenFindReplace = onOpenFindReplace,
                            onOpenFmFonts = onOpenFmFonts
                        )
                        RibbonTab.INSERT -> InsertRibbonRow(
                            onOpenTablePicker = onOpenTablePicker,
                            onPickImage = onPickImage,
                            onOpenLinkDialog = onOpenLinkDialog,
                            onInsertQuote = onInsertQuote,
                            onInsertHorizontalRule = onInsertHorizontalRule,
                            onInsertPageBreak = onInsertPageBreak,
                            onOpenFmFonts = onOpenFmFonts,
                            onInsertFmSample = onInsertFmSample,
                            onInsertDate = onInsertDate
                        )
                        RibbonTab.LAYOUT -> LayoutRibbonRow(
                            pageConfig = pageConfig,
                            onSelectPageSize = onSelectPageSize,
                            onSelectOrientation = onSelectOrientation,
                            onSelectMarginPreset = onSelectMarginPreset,
                            onOpenPageSetup = onOpenPageSetup,
                            onToggleHeaderFooter = onToggleHeaderFooter,
                            onSelectViewMode = onSelectViewMode,
                            onSelectZoom = onSelectZoom
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun HomeRibbonRow(
    activeStyle: InlineStyle,
    activeParagraphKind: ParagraphKind,
    activeAlignment: BlockAlignment,
    activeLineSpacing: Float,
    builtInFonts: List<FontOption>,
    customFonts: List<FontOption>,
    resolveFontFamily: (String) -> FontFamily,
    onSelectParagraphKind: (ParagraphKind) -> Unit,
    onSelectFont: (String) -> Unit,
    onSelectFontSize: (Float) -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onToggleStrikethrough: () -> Unit,
    onToggleSubscript: () -> Unit,
    onToggleSuperscript: () -> Unit,
    onSelectTextColor: (Long?) -> Unit,
    onSelectHighlightColor: (Long?) -> Unit,
    onSelectAlignment: (BlockAlignment) -> Unit,
    onSelectLineSpacing: (Float) -> Unit,
    onClearFormatting: () -> Unit,
    onOpenFindReplace: () -> Unit,
    onOpenFmFonts: () -> Unit
) {
    var styleMenuOpen by remember { mutableStateOf(false) }
    var fontMenuOpen by remember { mutableStateOf(false) }
    var sizeMenuOpen by remember { mutableStateOf(false) }
    var textColorMenuOpen by remember { mutableStateOf(false) }
    var highlightMenuOpen by remember { mutableStateOf(false) }
    var spacingMenuOpen by remember { mutableStateOf(false) }

    val allFonts = builtInFonts + customFonts
    val currentFont = allFonts.firstOrNull { it.id == activeStyle.fontId } ?: builtInFonts.first()
    val currentSize = activeStyle.fontSizeSp ?: activeParagraphKind.defaultFontSizeSp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Paragraph Style Selector
        Box {
            RibbonDropdownChip(
                label = activeParagraphKind.label,
                testTag = "paragraph_style_dropdown",
                onClick = { styleMenuOpen = true }
            )
            DropdownMenu(expanded = styleMenuOpen, onDismissRequest = { styleMenuOpen = false }) {
                listOf(
                    ParagraphKind.NORMAL,
                    ParagraphKind.HEADING_1,
                    ParagraphKind.HEADING_2,
                    ParagraphKind.HEADING_3,
                    ParagraphKind.QUOTE
                ).forEach { kind ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = kind.label,
                                fontWeight = if (kind.isHeading) FontWeight.Bold else FontWeight.Normal,
                                fontStyle = if (kind == ParagraphKind.QUOTE) FontStyle.Italic else FontStyle.Normal,
                                fontSize = when (kind) {
                                    ParagraphKind.HEADING_1 -> 18.sp
                                    ParagraphKind.HEADING_2 -> 16.sp
                                    ParagraphKind.HEADING_3 -> 14.sp
                                    else -> 13.sp
                                }
                            )
                        },
                        onClick = {
                            styleMenuOpen = false
                            onSelectParagraphKind(kind)
                        }
                    )
                }
            }
        }

        // Font Family Selector (Built-in + Custom FM Fonts)
        Box {
            RibbonDropdownChip(
                label = currentFont.displayName,
                badge = if (currentFont.isCustomFm) "FM" else null,
                testTag = "font_family_dropdown",
                onClick = { fontMenuOpen = true }
            )
            DropdownMenu(
                expanded = fontMenuOpen,
                onDismissRequest = { fontMenuOpen = false },
                modifier = Modifier.widthIn(min = 230.dp)
            ) {
                if (customFonts.isNotEmpty()) {
                    Text(
                        text = "CUSTOM SINHALA FM FONTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                    customFonts.forEach { font ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = font.displayName,
                                        fontFamily = resolveFontFamily(font.id),
                                        fontWeight = if (font.id == currentFont.id) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = "FM",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            },
                            onClick = {
                                fontMenuOpen = false
                                onSelectFont(font.id)
                            }
                        )
                    }
                    HorizontalDivider()
                }

                Text(
                    text = "BUILT-IN FONTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
                builtInFonts.forEach { font ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = font.displayName,
                                fontFamily = resolveFontFamily(font.id),
                                fontWeight = if (font.id == currentFont.id) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            fontMenuOpen = false
                            onSelectFont(font.id)
                        }
                    )
                }
                HorizontalDivider()
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "+ Upload FM Font (.ttf / .otf)",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.FontDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    onClick = {
                        fontMenuOpen = false
                        onOpenFmFonts()
                    }
                )
            }
        }

        // Font Size Selector
        Box {
            RibbonDropdownChip(
                label = "${currentSize.toInt()}",
                testTag = "font_size_dropdown",
                onClick = { sizeMenuOpen = true }
            )
            DropdownMenu(expanded = sizeMenuOpen, onDismissRequest = { sizeMenuOpen = false }) {
                FontSizes.forEach { sz ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "${sz.toInt()} pt",
                                fontWeight = if (sz.toInt() == currentSize.toInt()) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            sizeMenuOpen = false
                            onSelectFontSize(sz)
                        }
                    )
                }
            }
        }

        RibbonGroupDivider()

        // Bold, Italic, Underline, Strikethrough
        RibbonToggleButton(
            icon = Icons.Rounded.FormatBold,
            contentDescription = "Bold",
            selected = activeStyle.bold == true,
            testTag = "bold_button",
            onClick = onToggleBold
        )
        RibbonToggleButton(
            icon = Icons.Rounded.FormatItalic,
            contentDescription = "Italic",
            selected = activeStyle.italic == true,
            testTag = "italic_button",
            onClick = onToggleItalic
        )
        RibbonToggleButton(
            icon = Icons.Rounded.FormatUnderlined,
            contentDescription = "Underline",
            selected = activeStyle.underline == true,
            testTag = "underline_button",
            onClick = onToggleUnderline
        )
        RibbonToggleButton(
            icon = Icons.Rounded.FormatStrikethrough,
            contentDescription = "Strikethrough",
            selected = activeStyle.strikethrough == true,
            testTag = "strikethrough_button",
            onClick = onToggleStrikethrough
        )
        RibbonToggleButton(
            icon = Icons.Rounded.Subscript,
            contentDescription = "Subscript",
            selected = activeStyle.subscript == true,
            testTag = "subscript_button",
            onClick = onToggleSubscript
        )
        RibbonToggleButton(
            icon = Icons.Rounded.Superscript,
            contentDescription = "Superscript",
            selected = activeStyle.superscript == true,
            testTag = "superscript_button",
            onClick = onToggleSuperscript
        )

        // Text Color
        Box {
            RibbonColorButton(
                icon = Icons.Rounded.FormatColorText,
                contentDescription = "Text Color",
                indicatorColor = activeStyle.textColorHex?.let { Color(it) } ?: Color(0xFF111827),
                testTag = "text_color_button",
                onClick = { textColorMenuOpen = true }
            )
            DropdownMenu(expanded = textColorMenuOpen, onDismissRequest = { textColorMenuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Automatic (Black)") },
                    onClick = {
                        textColorMenuOpen = false
                        onSelectTextColor(null)
                    }
                )
                HorizontalDivider()
                TextColorPalette.forEach { (name, hex) ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                        },
                        onClick = {
                            textColorMenuOpen = false
                            onSelectTextColor(hex)
                        }
                    )
                }
            }
        }

        // Highlight Color
        Box {
            RibbonColorButton(
                icon = Icons.Rounded.Highlight,
                contentDescription = "Highlight Color",
                indicatorColor = activeStyle.highlightColorHex?.let { Color(it) } ?: Color.Transparent,
                testTag = "highlight_color_button",
                onClick = { highlightMenuOpen = true }
            )
            DropdownMenu(expanded = highlightMenuOpen, onDismissRequest = { highlightMenuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("No Highlight") },
                    onClick = {
                        highlightMenuOpen = false
                        onSelectHighlightColor(null)
                    }
                )
                HorizontalDivider()
                HighlightPalette.forEach { (name, hex) ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(hex))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                            )
                        },
                        onClick = {
                            highlightMenuOpen = false
                            onSelectHighlightColor(hex)
                        }
                    )
                }
            }
        }

        RibbonGroupDivider()

        // Alignment
        RibbonToggleButton(
            icon = Icons.AutoMirrored.Rounded.FormatAlignLeft,
            contentDescription = "Align Left",
            selected = activeAlignment == BlockAlignment.LEFT,
            testTag = "align_left_button",
            onClick = { onSelectAlignment(BlockAlignment.LEFT) }
        )
        RibbonToggleButton(
            icon = Icons.Rounded.FormatAlignCenter,
            contentDescription = "Align Center",
            selected = activeAlignment == BlockAlignment.CENTER,
            testTag = "align_center_button",
            onClick = { onSelectAlignment(BlockAlignment.CENTER) }
        )
        RibbonToggleButton(
            icon = Icons.AutoMirrored.Rounded.FormatAlignRight,
            contentDescription = "Align Right",
            selected = activeAlignment == BlockAlignment.RIGHT,
            testTag = "align_right_button",
            onClick = { onSelectAlignment(BlockAlignment.RIGHT) }
        )
        RibbonToggleButton(
            icon = Icons.Rounded.FormatAlignJustify,
            contentDescription = "Justify",
            selected = activeAlignment == BlockAlignment.JUSTIFY,
            testTag = "align_justify_button",
            onClick = { onSelectAlignment(BlockAlignment.JUSTIFY) }
        )

        // Line Spacing
        Box {
            RibbonDropdownChip(
                label = "${activeLineSpacing}x",
                leadingIcon = Icons.Rounded.FormatLineSpacing,
                testTag = "line_spacing_dropdown",
                onClick = { spacingMenuOpen = true }
            )
            DropdownMenu(expanded = spacingMenuOpen, onDismissRequest = { spacingMenuOpen = false }) {
                LineSpacings.forEach { sp ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "$sp Line Spacing",
                                fontWeight = if (sp == activeLineSpacing) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            spacingMenuOpen = false
                            onSelectLineSpacing(sp)
                        }
                    )
                }
            }
        }

        RibbonGroupDivider()

        // Lists & Clear Formatting
        RibbonToggleButton(
            icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
            contentDescription = "Bullet List",
            selected = activeParagraphKind == ParagraphKind.BULLET,
            testTag = "bullet_list_button",
            onClick = { onSelectParagraphKind(ParagraphKind.BULLET) }
        )
        RibbonToggleButton(
            icon = Icons.Rounded.FormatListNumbered,
            contentDescription = "Numbered List",
            selected = activeParagraphKind == ParagraphKind.NUMBERED,
            testTag = "numbered_list_button",
            onClick = { onSelectParagraphKind(ParagraphKind.NUMBERED) }
        )
        RibbonToggleButton(
            icon = Icons.Rounded.FormatClear,
            contentDescription = "Clear Formatting",
            selected = false,
            testTag = "clear_formatting_button",
            onClick = onClearFormatting
        )
        RibbonToggleButton(
            icon = Icons.Rounded.FindReplace,
            contentDescription = "Find and Replace",
            selected = false,
            testTag = "find_replace_button",
            onClick = onOpenFindReplace
        )
    }
}

@Composable
private fun InsertRibbonRow(
    onOpenTablePicker: () -> Unit,
    onPickImage: () -> Unit,
    onOpenLinkDialog: () -> Unit,
    onInsertQuote: () -> Unit,
    onInsertHorizontalRule: () -> Unit,
    onInsertPageBreak: () -> Unit,
    onOpenFmFonts: () -> Unit,
    onInsertFmSample: () -> Unit,
    onInsertDate: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RibbonActionPill(
            icon = Icons.Rounded.TableChart,
            label = "Table",
            testTag = "insert_table_button",
            onClick = onOpenTablePicker
        )
        RibbonActionPill(
            icon = Icons.Rounded.Image,
            label = "Picture",
            testTag = "insert_picture_button",
            onClick = onPickImage
        )
        RibbonActionPill(
            icon = Icons.Rounded.Link,
            label = "Link",
            testTag = "insert_link_button",
            onClick = onOpenLinkDialog
        )
        RibbonActionPill(
            icon = Icons.Rounded.FormatQuote,
            label = "Quote",
            testTag = "insert_quote_button",
            onClick = onInsertQuote
        )
        RibbonActionPill(
            icon = Icons.Rounded.HorizontalRule,
            label = "Horizontal Rule",
            testTag = "insert_hr_button",
            onClick = onInsertHorizontalRule
        )
        RibbonActionPill(
            icon = Icons.Rounded.InsertPageBreak,
            label = "Page Break",
            testTag = "insert_page_break_button",
            onClick = onInsertPageBreak
        )
        RibbonGroupDivider()
        RibbonActionPill(
            icon = Icons.Rounded.FontDownload,
            label = "FM Font Manager",
            testTag = "insert_fm_manager_button",
            highlighted = true,
            onClick = onOpenFmFonts
        )
        RibbonActionPill(
            icon = Icons.Rounded.Translate,
            label = "Insert FM Sample",
            testTag = "insert_fm_sample_button",
            onClick = onInsertFmSample
        )
        RibbonActionPill(
            icon = Icons.Rounded.CalendarToday,
            label = "Date",
            testTag = "insert_date_button",
            onClick = onInsertDate
        )
    }
}

@Composable
private fun LayoutRibbonRow(
    pageConfig: DocumentPageConfig,
    onSelectPageSize: (PageSize) -> Unit,
    onSelectOrientation: (PageOrientation) -> Unit,
    onSelectMarginPreset: (MarginPreset) -> Unit,
    onOpenPageSetup: () -> Unit,
    onToggleHeaderFooter: (Boolean) -> Unit,
    onSelectViewMode: (ViewMode) -> Unit,
    onSelectZoom: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Size:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        PageSize.entries.forEach { size ->
            RibbonChoiceChip(
                label = size.label,
                selected = pageConfig.pageSize == size,
                onClick = { onSelectPageSize(size) }
            )
        }

        RibbonGroupDivider()

        Text(
            text = "Orient:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        PageOrientation.entries.forEach { orient ->
            RibbonChoiceChip(
                label = orient.label,
                selected = pageConfig.orientation == orient,
                onClick = { onSelectOrientation(orient) }
            )
        }

        RibbonGroupDivider()

        RibbonActionPill(
            icon = Icons.Rounded.Tune,
            label = "Page Setup & Gutter",
            testTag = "open_page_setup_button",
            highlighted = pageConfig.marginPreset == MarginPreset.CUSTOM || pageConfig.gutterMm > 0f,
            onClick = onOpenPageSetup
        )

        listOf(MarginPreset.NARROW, MarginPreset.NORMAL, MarginPreset.WIDE).forEach { preset ->
            RibbonChoiceChip(
                label = preset.label,
                selected = pageConfig.marginPreset == preset,
                onClick = { onSelectMarginPreset(preset) }
            )
        }

        RibbonGroupDivider()

        RibbonChoiceChip(
            label = if (pageConfig.showHeaderFooter) "Header/Footer: ON" else "Header/Footer: OFF",
            selected = pageConfig.showHeaderFooter,
            onClick = { onToggleHeaderFooter(!pageConfig.showHeaderFooter) }
        )

        RibbonGroupDivider()

        Text(
            text = "View:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        ViewMode.entries.forEach { mode ->
            RibbonChoiceChip(
                label = mode.label,
                selected = pageConfig.viewMode == mode,
                onClick = { onSelectViewMode(mode) }
            )
        }

        RibbonGroupDivider()

        Text(
            text = "Zoom:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        listOf(75, 100, 125, 150).forEach { zoom ->
            RibbonChoiceChip(
                label = "$zoom%",
                selected = pageConfig.zoomPercent == zoom,
                onClick = { onSelectZoom(zoom) }
            )
        }
    }
}

@Composable
private fun RibbonDropdownChip(
    label: String,
    badge: String? = null,
    leadingIcon: ImageVector? = null,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier
            .focusProperties { canFocus = false }
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (badge != null) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 120.dp)
            )
            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RibbonToggleButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        border = if (selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        } else {
            null
        },
        modifier = Modifier
            .focusProperties { canFocus = false }
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun RibbonColorButton(
    icon: ImageVector,
    contentDescription: String,
    indicatorColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        modifier = Modifier
            .focusProperties { canFocus = false }
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (indicatorColor == Color.Transparent) {
                            MaterialTheme.colorScheme.outline
                        } else {
                            indicatorColor
                        }
                    )
            )
        }
    }
}

@Composable
private fun RibbonActionPill(
    icon: ImageVector,
    label: String,
    testTag: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (highlighted) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
        ),
        modifier = Modifier
            .focusProperties { canFocus = false }
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (highlighted) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun RibbonChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .focusProperties { canFocus = false }
            .minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun RibbonGroupDivider() {
    VerticalDivider(
        modifier = Modifier
            .height(26.dp)
            .padding(horizontal = 2.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    )
}
