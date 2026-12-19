package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatLineSpacing
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.InsertPageBreak
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BlockAlignment
import com.example.model.EditorDefaults
import com.example.model.MarginSize
import com.example.model.PageSize
import com.example.model.ParagraphType
import com.example.model.RibbonTab
import com.example.model.SaveStatus
import com.example.ui.DocuCraftUiState
import com.example.ui.theme.AmberSaving
import com.example.ui.theme.EmeraldSaved
import com.example.ui.theme.FmIndigo
import com.example.ui.theme.FmIndigoBorder
import com.example.ui.theme.FmIndigoContainer
import com.example.ui.theme.WordCobalt

@Composable
fun WordHeaderBar(
    state: DocuCraftUiState,
    onTitleChange: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onNewDoc: () -> Unit,
    onImportClick: () -> Unit,
    onToggleExportMenu: (Boolean) -> Unit,
    onExportDocx: () -> Unit,
    onPrintPdf: () -> Unit,
    onExportHtml: () -> Unit,
    onExportTxt: () -> Unit
) {
    Surface(
        color = WordCobalt,
        contentColor = Color.White,
        shadowElevation = 3.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val isCompact = maxWidth < 600.dp

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = stringResource(R.string.app_name),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BasicTextField(
                                value = state.docTitle,
                                onValueChange = onTitleChange,
                                singleLine = true,
                                cursorBrush = SolidColor(Color.White),
                                textStyle = TextStyle(
                                    color = Color.White,
                                    fontSize = if (isCompact) 14.sp else 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .widthIn(min = 80.dp, max = 260.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .testTag("doc_title_input")
                            )

                            if (!isCompact) {
                                SaveStatusBadge(state.saveStatus)
                            }
                        }

                        if (!isCompact) {
                            Text(
                                text = stringResource(R.string.subtitle_brand),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.padding(start = 2.dp, top = 2.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(start = 2.dp, top = 2.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.saveStatus == SaveStatus.SAVED) {
                                        Icons.Filled.CheckCircle
                                    } else {
                                        Icons.Filled.Sync
                                    },
                                    contentDescription = null,
                                    tint = if (state.saveStatus == SaveStatus.SAVED) EmeraldSaved else AmberSaving,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (state.saveStatus == SaveStatus.SAVED) {
                                        stringResource(R.string.status_saved)
                                    } else {
                                        stringResource(R.string.status_saving)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(
                        onClick = onUndo,
                        enabled = state.canUndo,
                        modifier = Modifier
                            .focusProperties { canFocus = false }
                            .testTag("undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = Color.White.copy(alpha = if (state.canUndo) 1f else 0.45f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onRedo,
                        enabled = state.canRedo,
                        modifier = Modifier
                            .focusProperties { canFocus = false }
                            .testTag("redo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo",
                            tint = Color.White.copy(alpha = if (state.canRedo) 1f else 0.45f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onNewDoc,
                        modifier = Modifier
                            .focusProperties { canFocus = false }
                            .testTag("new_doc_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NoteAdd,
                            contentDescription = stringResource(R.string.action_new),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onImportClick,
                        modifier = Modifier
                            .focusProperties { canFocus = false }
                            .testTag("import_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileUpload,
                            contentDescription = stringResource(R.string.action_import),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box {
                        Button(
                            onClick = { onToggleExportMenu(!state.showExportMenu) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = WordCobalt
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(
                                horizontal = if (isCompact) 10.dp else 14.dp,
                                vertical = 8.dp
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(start = 2.dp)
                                .focusProperties { canFocus = false }
                                .testTag("export_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = stringResource(R.string.action_export),
                                modifier = Modifier.size(16.dp)
                            )
                            if (!isCompact) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_export),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = state.showExportMenu,
                            onDismissRequest = { onToggleExportMenu(false) }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(R.string.export_docx),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Download, null, tint = WordCobalt)
                                },
                                onClick = onExportDocx
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(R.string.export_pdf),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Print, null)
                                },
                                onClick = onPrintPdf
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.export_html)) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Code, null, tint = Color(0xFFEA580C))
                                },
                                onClick = onExportHtml
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.export_txt)) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Article, null)
                                },
                                onClick = onExportTxt
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveStatusBadge(status: SaveStatus) {
    val isSaved = status == SaveStatus.SAVED
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Icon(
            imageVector = if (isSaved) Icons.Filled.CheckCircle else Icons.Filled.Sync,
            contentDescription = null,
            tint = if (isSaved) EmeraldSaved else AmberSaving,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = if (isSaved) stringResource(R.string.status_saved) else stringResource(R.string.status_saving),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}

@Composable
fun RibbonTabsBar(
    activeTab: RibbonTab,
    customFontCount: Int,
    onSelectTab: (RibbonTab) -> Unit,
    onOpenFontManager: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RibbonTab.entries.forEach { tab ->
                        val isSelected = tab == activeTab
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .focusProperties { canFocus = false }
                                .clickable { onSelectTab(tab) }
                                .padding(horizontal = 14.dp)
                                .testTag("tab_${tab.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.height(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        WordCobalt
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(3.dp)
                                    .background(
                                        color = if (isSelected) WordCobalt else Color.Transparent,
                                        shape = RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)
                                    )
                            )
                        }
                    }
                }

                Surface(
                    onClick = onOpenFontManager,
                    shape = CircleShape,
                    color = FmIndigoContainer,
                    border = BorderStroke(1.dp, FmIndigoBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .focusProperties { canFocus = false }
                        .testTag("fm_fonts_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = stringResource(R.string.fm_fonts),
                            tint = FmIndigo,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.fm_fonts),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = FmIndigo
                        )
                        if (customFontCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(FmIndigo)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = customFontCount.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        }
    }
}

@Composable
fun RibbonToolbar(
    state: DocuCraftUiState,
    onApplyFontFamily: (String) -> Unit,
    onApplyFontSize: (Int) -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onToggleStrike: () -> Unit,
    onApplyTextColor: (String) -> Unit,
    onApplyHighlightColor: (String) -> Unit,
    onSetAlignment: (BlockAlignment) -> Unit,
    onToggleListType: (ParagraphType) -> Unit,
    onSetLineSpacing: (String) -> Unit,
    onOpenTableModal: () -> Unit,
    onHorizontalLine: () -> Unit,
    onInsertPageBreak: () -> Unit,
    onOpenFontManager: () -> Unit,
    onSelectPageSize: (PageSize) -> Unit,
    onSelectMarginSize: (MarginSize) -> Unit,
    onTogglePrintLayout: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shadowElevation = 2.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (state.activeTab) {
                    RibbonTab.HOME -> HomeRibbonTools(
                        state = state,
                        onApplyFontFamily = onApplyFontFamily,
                        onApplyFontSize = onApplyFontSize,
                        onToggleBold = onToggleBold,
                        onToggleItalic = onToggleItalic,
                        onToggleUnderline = onToggleUnderline,
                        onToggleStrike = onToggleStrike,
                        onApplyTextColor = onApplyTextColor,
                        onApplyHighlightColor = onApplyHighlightColor,
                        onSetAlignment = onSetAlignment,
                        onToggleListType = onToggleListType,
                        onSetLineSpacing = onSetLineSpacing
                    )
                    RibbonTab.INSERT -> InsertRibbonTools(
                        onOpenTableModal = onOpenTableModal,
                        onHorizontalLine = onHorizontalLine,
                        onInsertPageBreak = onInsertPageBreak,
                        onOpenFontManager = onOpenFontManager
                    )
                    RibbonTab.LAYOUT -> LayoutRibbonTools(
                        state = state,
                        onSelectPageSize = onSelectPageSize,
                        onSelectMarginSize = onSelectMarginSize,
                        onTogglePrintLayout = onTogglePrintLayout
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        }
    }
}

@Composable
private fun HomeRibbonTools(
    state: DocuCraftUiState,
    onApplyFontFamily: (String) -> Unit,
    onApplyFontSize: (Int) -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onToggleStrike: () -> Unit,
    onApplyTextColor: (String) -> Unit,
    onApplyHighlightColor: (String) -> Unit,
    onSetAlignment: (BlockAlignment) -> Unit,
    onToggleListType: (ParagraphType) -> Unit,
    onSetLineSpacing: (String) -> Unit
) {
    var fontDropdownExpanded by remember { mutableStateOf(false) }
    var sizeDropdownExpanded by remember { mutableStateOf(false) }
    var textColorExpanded by remember { mutableStateOf(false) }
    var highlightColorExpanded by remember { mutableStateOf(false) }
    var spacingDropdownExpanded by remember { mutableStateOf(false) }

    val formatting = state.activeFormatting

    Box {
        RibbonSelectorChip(
            label = formatting.fontFamily,
            maxWidth = 156.dp,
            onClick = { fontDropdownExpanded = true },
            testTag = "font_family_selector"
        )
        DropdownMenu(
            expanded = fontDropdownExpanded,
            onDismissRequest = { fontDropdownExpanded = false }
        ) {
            if (state.customFonts.isNotEmpty()) {
                Text(
                    text = "Custom Sinhala FM Fonts",
                    style = MaterialTheme.typography.labelSmall,
                    color = FmIndigo,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
                state.customFonts.forEach { font ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "${font.name} (FM)",
                                fontWeight = if (formatting.fontFamily.equals(font.name, true)) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                }
                            )
                        },
                        onClick = {
                            fontDropdownExpanded = false
                            onApplyFontFamily(font.name)
                        }
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }
            Text(
                text = "Standard & Sinhala Unicode",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
            EditorDefaults.STANDARD_FONTS.forEach { font ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = font.label,
                            fontWeight = if (formatting.fontFamily.equals(font.name, true)) {
                                FontWeight.Bold
                            } else {
                                FontWeight.Normal
                            }
                        )
                    },
                    onClick = {
                        fontDropdownExpanded = false
                        onApplyFontFamily(font.name)
                    }
                )
            }
        }
    }

    Box {
        RibbonSelectorChip(
            label = "${formatting.fontSizePt}pt",
            maxWidth = 76.dp,
            onClick = { sizeDropdownExpanded = true },
            testTag = "font_size_selector"
        )
        DropdownMenu(
            expanded = sizeDropdownExpanded,
            onDismissRequest = { sizeDropdownExpanded = false }
        ) {
            EditorDefaults.FONT_SIZES.forEach { sizeOption ->
                DropdownMenuItem(
                    text = { Text(sizeOption.label) },
                    onClick = {
                        sizeDropdownExpanded = false
                        onApplyFontSize(sizeOption.pt)
                    }
                )
            }
        }
    }

    RibbonDivider()

    RibbonToggleIcon(
        icon = Icons.Filled.FormatBold,
        contentDescription = "Bold",
        active = formatting.isBold,
        testTag = "bold_button",
        onClick = onToggleBold
    )
    RibbonToggleIcon(
        icon = Icons.Filled.FormatItalic,
        contentDescription = "Italic",
        active = formatting.isItalic,
        testTag = "italic_button",
        onClick = onToggleItalic
    )
    RibbonToggleIcon(
        icon = Icons.Filled.FormatUnderlined,
        contentDescription = "Underline",
        active = formatting.isUnderline,
        testTag = "underline_button",
        onClick = onToggleUnderline
    )
    RibbonToggleIcon(
        icon = Icons.Filled.FormatStrikethrough,
        contentDescription = "Strikethrough",
        active = formatting.isStrike,
        testTag = "strike_button",
        onClick = onToggleStrike
    )

    RibbonDivider()

    Box {
        ColorSwatchButton(
            icon = Icons.Filled.FormatColorText,
            swatchColorHex = state.selectedTextColor,
            contentDescription = "Text Color",
            testTag = "text_color_button",
            onClick = { textColorExpanded = true }
        )
        DropdownMenu(
            expanded = textColorExpanded,
            onDismissRequest = { textColorExpanded = false }
        ) {
            ColorSwatchGrid(
                title = "Text Color",
                swatches = EditorDefaults.TEXT_COLOR_SWATCHES,
                onSelect = { hex ->
                    textColorExpanded = false
                    onApplyTextColor(hex)
                }
            )
        }
    }

    Box {
        ColorSwatchButton(
            icon = Icons.Filled.Highlight,
            swatchColorHex = state.selectedHighlightColor,
            contentDescription = "Highlight Color",
            testTag = "highlight_color_button",
            onClick = { highlightColorExpanded = true }
        )
        DropdownMenu(
            expanded = highlightColorExpanded,
            onDismissRequest = { highlightColorExpanded = false }
        ) {
            ColorSwatchGrid(
                title = "Highlight",
                swatches = EditorDefaults.HIGHLIGHT_COLOR_SWATCHES,
                onSelect = { hex ->
                    highlightColorExpanded = false
                    onApplyHighlightColor(hex)
                }
            )
        }
    }

    RibbonDivider()

    RibbonToggleIcon(
        icon = Icons.AutoMirrored.Filled.FormatAlignLeft,
        contentDescription = "Align Left",
        active = formatting.alignment == BlockAlignment.LEFT,
        testTag = "align_left_button",
        onClick = { onSetAlignment(BlockAlignment.LEFT) }
    )
    RibbonToggleIcon(
        icon = Icons.Filled.FormatAlignCenter,
        contentDescription = "Align Center",
        active = formatting.alignment == BlockAlignment.CENTER,
        testTag = "align_center_button",
        onClick = { onSetAlignment(BlockAlignment.CENTER) }
    )
    RibbonToggleIcon(
        icon = Icons.AutoMirrored.Filled.FormatAlignRight,
        contentDescription = "Align Right",
        active = formatting.alignment == BlockAlignment.RIGHT,
        testTag = "align_right_button",
        onClick = { onSetAlignment(BlockAlignment.RIGHT) }
    )
    RibbonToggleIcon(
        icon = Icons.Filled.FormatAlignJustify,
        contentDescription = "Justify",
        active = formatting.alignment == BlockAlignment.JUSTIFY,
        testTag = "align_justify_button",
        onClick = { onSetAlignment(BlockAlignment.JUSTIFY) }
    )

    RibbonDivider()

    RibbonToggleIcon(
        icon = Icons.AutoMirrored.Filled.FormatListBulleted,
        contentDescription = "Bullet List",
        active = formatting.isBulletList,
        testTag = "bullet_list_button",
        onClick = { onToggleListType(ParagraphType.BULLET) }
    )
    RibbonToggleIcon(
        icon = Icons.Filled.FormatListNumbered,
        contentDescription = "Numbered List",
        active = formatting.isNumberList,
        testTag = "number_list_button",
        onClick = { onToggleListType(ParagraphType.NUMBERED) }
    )

    RibbonDivider()

    Box {
        Surface(
            onClick = { spacingDropdownExpanded = true },
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .focusProperties { canFocus = false }
                .testTag("line_spacing_selector")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FormatLineSpacing,
                    contentDescription = "Line Spacing",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = state.lineSpacing,
                    style = MaterialTheme.typography.labelMedium
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        DropdownMenu(
            expanded = spacingDropdownExpanded,
            onDismissRequest = { spacingDropdownExpanded = false }
        ) {
            EditorDefaults.LINE_SPACINGS.forEach { sp ->
                DropdownMenuItem(
                    text = { Text("Line spacing $sp") },
                    onClick = {
                        spacingDropdownExpanded = false
                        onSetLineSpacing(sp)
                    }
                )
            }
        }
    }
}

@Composable
private fun InsertRibbonTools(
    onOpenTableModal: () -> Unit,
    onHorizontalLine: () -> Unit,
    onInsertPageBreak: () -> Unit,
    onOpenFontManager: () -> Unit
) {
    RibbonActionChip(
        icon = Icons.Outlined.TableChart,
        label = stringResource(R.string.insert_table),
        iconTint = WordCobalt,
        testTag = "insert_table_button",
        onClick = onOpenTableModal
    )
    RibbonActionChip(
        icon = Icons.Filled.HorizontalRule,
        label = stringResource(R.string.horizontal_line),
        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
        testTag = "insert_hr_button",
        onClick = onHorizontalLine
    )
    RibbonActionChip(
        icon = Icons.Outlined.InsertPageBreak,
        label = stringResource(R.string.page_break),
        iconTint = FmIndigo,
        testTag = "insert_page_break_button",
        onClick = onInsertPageBreak
    )
    RibbonActionChip(
        icon = Icons.Outlined.FontDownload,
        label = "Upload Custom FM Font",
        iconTint = FmIndigo,
        containerColor = FmIndigoContainer,
        borderColor = FmIndigoBorder,
        testTag = "insert_upload_font_button",
        onClick = onOpenFontManager
    )
}

@Composable
private fun LayoutRibbonTools(
    state: DocuCraftUiState,
    onSelectPageSize: (PageSize) -> Unit,
    onSelectMarginSize: (MarginSize) -> Unit,
    onTogglePrintLayout: () -> Unit
) {
    var pageMenuExpanded by remember { mutableStateOf(false) }
    var marginMenuExpanded by remember { mutableStateOf(false) }

    Box {
        RibbonSelectorChip(
            label = "Size: ${state.pageSize.name}",
            maxWidth = 140.dp,
            onClick = { pageMenuExpanded = true },
            testTag = "page_size_selector"
        )
        DropdownMenu(
            expanded = pageMenuExpanded,
            onDismissRequest = { pageMenuExpanded = false }
        ) {
            PageSize.entries.forEach { size ->
                DropdownMenuItem(
                    text = { Text(size.label) },
                    onClick = {
                        pageMenuExpanded = false
                        onSelectPageSize(size)
                    }
                )
            }
        }
    }

    Box {
        RibbonSelectorChip(
            label = "Margins: ${state.marginSize.label}",
            maxWidth = 160.dp,
            onClick = { marginMenuExpanded = true },
            testTag = "margin_size_selector"
        )
        DropdownMenu(
            expanded = marginMenuExpanded,
            onDismissRequest = { marginMenuExpanded = false }
        ) {
            MarginSize.entries.forEach { margin ->
                DropdownMenuItem(
                    text = { Text(margin.label) },
                    onClick = {
                        marginMenuExpanded = false
                        onSelectMarginSize(margin)
                    }
                )
            }
        }
    }

    RibbonActionChip(
        icon = Icons.Outlined.MenuBook,
        label = if (state.printLayout) "Print Layout View" else "Web View",
        iconTint = if (state.printLayout) WordCobalt else MaterialTheme.colorScheme.onSurfaceVariant,
        containerColor = if (state.printLayout) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        borderColor = if (state.printLayout) WordCobalt else MaterialTheme.colorScheme.outline,
        testTag = "print_layout_toggle",
        onClick = onTogglePrintLayout
    )
}

@Composable
fun EditorStatusBar(
    wordCount: Int,
    charCount: Int,
    activeFont: String,
    pageSize: PageSize,
    zoomPercent: Int,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Words: $wordCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Chars: $charCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$activeFont • ${pageSize.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onZoomOut,
                        modifier = Modifier
                            .focusProperties { canFocus = false }
                            .testTag("zoom_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Zoom Out",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "$zoomPercent%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    IconButton(
                        onClick = onZoomIn,
                        modifier = Modifier
                            .focusProperties { canFocus = false }
                            .testTag("zoom_in_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Zoom In",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RibbonDivider() {
    VerticalDivider(
        modifier = Modifier
            .height(24.dp)
            .padding(horizontal = 2.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    )
}

@Composable
private fun RibbonSelectorChip(
    label: String,
    maxWidth: androidx.compose.ui.unit.Dp,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .focusProperties { canFocus = false }
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = maxWidth)
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun RibbonToggleIcon(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .focusProperties { canFocus = false }
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.size(40.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) WordCobalt else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun RibbonActionChip(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    testTag: String,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .focusProperties { canFocus = false }
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ColorSwatchButton(
    icon: ImageVector,
    swatchColorHex: String,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    val swatchColor = parseHexColorSafe(swatchColorHex)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .focusProperties { canFocus = false }
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(swatchColor)
                    .border(0.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
private fun ColorSwatchGrid(
    title: String,
    swatches: List<String>,
    onSelect: (String) -> Unit
) {
    Column(modifier = Modifier.padding(12.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.take(4).forEach { hex ->
                SwatchCircle(hex = hex, onClick = { onSelect(hex) })
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.drop(4).forEach { hex ->
                SwatchCircle(hex = hex, onClick = { onSelect(hex) })
            }
        }
    }
}

@Composable
private fun SwatchCircle(hex: String, onClick: () -> Unit) {
    val isTransparent = hex == "transparent"
    val color = if (isTransparent) Color.White else parseHexColorSafe(hex)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(32.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isTransparent) {
            Text("×", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Red)
        }
    }
}

private fun parseHexColorSafe(hex: String): Color {
    return runCatching {
        if (hex == "transparent") Color.Transparent
        else Color(android.graphics.Color.parseColor(hex))
    }.getOrElse { Color(0xFF111827) }
}


private val WordCobalt = androidx.compose.ui.graphics.Color(0xFF185ABD)
private val FmIndigo = androidx.compose.ui.graphics.Color(0xFF3F51B5)
private val FmIndigoContainer = androidx.compose.ui.graphics.Color(0xFFE8EAF6)
private val FmIndigoBorder = androidx.compose.ui.graphics.Color(0xFFC5CAE9)
private val insert_table = androidx.compose.material.icons.Icons.Rounded.TableChart
private val horizontal_line = androidx.compose.material.icons.Icons.Rounded.HorizontalRule
private val page_break = androidx.compose.material.icons.Icons.Rounded.InsertPageBreak
