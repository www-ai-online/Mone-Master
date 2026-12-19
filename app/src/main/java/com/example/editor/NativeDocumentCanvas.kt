package com.example.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BlockAlignment
import com.example.model.CustomFontInfo
import com.example.model.DocumentBlock
import com.example.model.MarginSize
import com.example.model.PageSize
import com.example.model.ParagraphType
import com.example.model.TableCellData
import com.example.ui.theme.DeskSurfaceDark
import com.example.ui.theme.DeskSurfaceLight
import com.example.ui.theme.WordCobalt

data class FocusCommand(
    val blockId: String,
    val cursorPos: Int,
    val nonce: Long = System.nanoTime()
)

@Composable
fun NativeDocumentCanvas(
    modifier: Modifier = Modifier,
    blocks: List<DocumentBlock>,
    documentVersion: Long,
    customFonts: List<CustomFontInfo>,
    pageSize: PageSize,
    marginSize: MarginSize,
    lineSpacing: String,
    printLayout: Boolean,
    zoomPercent: Int,
    focusCommand: FocusCommand?,
    resolveFontFamily: (String?) -> FontFamily,
    onParagraphChanged: (blockId: String, newText: String, selStart: Int, selEnd: Int) -> Unit,
    onParagraphFocusOrSelection: (blockId: String, selStart: Int, selEnd: Int) -> Unit,
    onSplitParagraph: (blockId: String, splitIndex: Int) -> Unit,
    onBackspaceAtStart: (blockId: String) -> Unit,
    onTableCellChanged: (blockId: String, rowIdx: Int, colIdx: Int, newText: String, selStart: Int, selEnd: Int) -> Unit,
    onTableCellFocusOrSelection: (blockId: String, rowIdx: Int, colIdx: Int, selStart: Int, selEnd: Int) -> Unit,
    onRemoveBlock: (blockId: String) -> Unit
) {
    val isDarkDesk = isSystemInDarkTheme()
    val deskBg = if (isDarkDesk) DeskSurfaceDark else DeskSurfaceLight
    val scale = zoomPercent / 100f
    val lineMultiplier = lineSpacing.toFloatOrNull() ?: 1.5f

    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(deskBg)
    ) {
        val availableWidth = maxWidth
        val basePaperWidth = if (printLayout) {
            minOf(availableWidth - 20.dp, pageSize.widthDp.dp).coerceAtLeast(280.dp)
        } else {
            (availableWidth - 16.dp).coerceAtLeast(280.dp)
        }
        val paperWidth = basePaperWidth * scale
        val baseMargin = when (marginSize) {
            MarginSize.NARROW -> 16.dp
            MarginSize.NORMAL -> if (availableWidth < 520.dp) 22.dp else 44.dp
            MarginSize.WIDE -> if (availableWidth < 520.dp) 34.dp else 68.dp
        } * scale

        val paperMinHeight = if (printLayout) {
            (basePaperWidth * (pageSize.minHeightDp.toFloat() / pageSize.widthDp.toFloat())) * scale
        } else {
            540.dp
        }

        val hScrollModifier = if (paperWidth > availableWidth - 8.dp) {
            Modifier.horizontalScroll(hScroll)
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(vScroll)
                .then(hScrollModifier)
                .padding(horizontal = 10.dp, vertical = 14.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                color = Color.White,
                contentColor = Color(0xFF111827),
                shape = RoundedCornerShape(if (printLayout) 2.dp else 8.dp),
                shadowElevation = if (printLayout) 8.dp else 2.dp,
                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                modifier = Modifier
                    .width(paperWidth)
                    .heightIn(min = paperMinHeight)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(baseMargin),
                    verticalArrangement = Arrangement.spacedBy((6f * scale).dp)
                ) {
                    var numberedCounter = 1
                    blocks.forEach { block ->
                        if (block !is DocumentBlock.Paragraph || block.type != ParagraphType.NUMBERED) {
                            numberedCounter = 1
                        }
                        when (block) {
                            is DocumentBlock.Paragraph -> {
                                val listPrefix = when (block.type) {
                                    ParagraphType.BULLET -> "•"
                                    ParagraphType.NUMBERED -> "${numberedCounter++}."
                                    else -> null
                                }
                                ParagraphBlockRow(
                                    block = block,
                                    documentVersion = documentVersion,
                                    listPrefix = listPrefix,
                                    scale = scale,
                                    lineMultiplier = lineMultiplier,
                                    customFonts = customFonts,
                                    focusCommand = focusCommand,
                                    resolveFontFamily = resolveFontFamily,
                                    onChanged = onParagraphChanged,
                                    onFocusOrSelection = onParagraphFocusOrSelection,
                                    onSplitParagraph = onSplitParagraph,
                                    onBackspaceAtStart = onBackspaceAtStart
                                )
                            }
                            is DocumentBlock.HorizontalRule -> {
                                HorizontalRuleBlockRow(
                                    onRemove = { onRemoveBlock(block.id) }
                                )
                            }
                            is DocumentBlock.PageBreak -> {
                                PageBreakBlockRow(
                                    onRemove = { onRemoveBlock(block.id) }
                                )
                            }
                            is DocumentBlock.Table -> {
                                TableBlockView(
                                    block = block,
                                    documentVersion = documentVersion,
                                    scale = scale,
                                    lineMultiplier = lineMultiplier,
                                    customFonts = customFonts,
                                    resolveFontFamily = resolveFontFamily,
                                    onCellChanged = onTableCellChanged,
                                    onCellFocusOrSelection = onTableCellFocusOrSelection,
                                    onRemoveTable = { onRemoveBlock(block.id) }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(64.dp))
                }
            }
        }
    }
}

@Composable
private fun ParagraphBlockRow(
    block: DocumentBlock.Paragraph,
    documentVersion: Long,
    listPrefix: String?,
    scale: Float,
    lineMultiplier: Float,
    customFonts: List<CustomFontInfo>,
    focusCommand: FocusCommand?,
    resolveFontFamily: (String?) -> FontFamily,
    onChanged: (blockId: String, newText: String, selStart: Int, selEnd: Int) -> Unit,
    onFocusOrSelection: (blockId: String, selStart: Int, selEnd: Int) -> Unit,
    onSplitParagraph: (blockId: String, splitIndex: Int) -> Unit,
    onBackspaceAtStart: (blockId: String) -> Unit
) {
    val focusRequester = remember(block.id) { FocusRequester() }
    var selection by remember(block.id, documentVersion) {
        mutableStateOf(TextRange(block.text.length))
    }
    var composition by remember(block.id, documentVersion) {
        mutableStateOf<TextRange?>(null)
    }

    LaunchedEffect(focusCommand?.nonce) {
        if (focusCommand != null && focusCommand.blockId == block.id) {
            val clamped = focusCommand.cursorPos.coerceIn(0, block.text.length)
            selection = TextRange(clamped)
            composition = null
            runCatching { focusRequester.requestFocus() }
        }
    }

    val baseSize = RichTextSpanEngine.baseFontSizeForType(block.type)
    val baseBold = RichTextSpanEngine.baseBoldForType(block.type)

    val annotated = remember(block.text, block.spans, block.type, customFonts) {
        RichTextSpanEngine.buildAnnotatedString(
            text = block.text,
            spans = block.spans,
            baseFontSizePt = baseSize,
            baseBold = baseBold,
            resolveFontFamily = resolveFontFamily
        )
    }

    val safeSelection = TextRange(
        selection.start.coerceIn(0, block.text.length),
        selection.end.coerceIn(0, block.text.length)
    )
    val safeComposition = composition?.let {
        val cs = it.start.coerceIn(0, block.text.length)
        val ce = it.end.coerceIn(0, block.text.length)
        if (cs <= ce) TextRange(cs, ce) else null
    }

    val textAlign = when (block.alignment) {
        BlockAlignment.LEFT -> TextAlign.Start
        BlockAlignment.CENTER -> TextAlign.Center
        BlockAlignment.RIGHT -> TextAlign.End
        BlockAlignment.JUSTIFY -> TextAlign.Justify
    }

    val scaledBaseSp = (baseSize * scale).sp
    val scaledLineHeight = (baseSize * scale * lineMultiplier).sp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (listPrefix != null) (8f * scale).dp else 0.dp,
                top = if (block.type == ParagraphType.HEADING_1) 6.dp else 1.dp,
                bottom = 2.dp
            ),
        verticalAlignment = Alignment.Top
    ) {
        if (listPrefix != null) {
            Text(
                text = listPrefix,
                color = Color(0xFF334155),
                fontSize = scaledBaseSp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .width((24f * scale).dp)
                    .padding(top = 1.dp)
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            if (block.text.isEmpty() && block.type == ParagraphType.NORMAL) {
                Text(
                    text = "Start typing…",
                    color = Color(0xFF94A3B8),
                    fontSize = scaledBaseSp,
                    lineHeight = scaledLineHeight
                )
            }

            BasicTextField(
                value = TextFieldValue(
                    annotatedString = annotated,
                    selection = safeSelection,
                    composition = safeComposition
                ),
                onValueChange = { newVal ->
                    val newText = newVal.text
                    val newlineIdx = newText.indexOf('\n')
                    if (newlineIdx >= 0 && newText.length > block.text.length) {
                        val cleaned = newText.removeRange(newlineIdx, newlineIdx + 1)
                        selection = TextRange(newlineIdx.coerceIn(0, cleaned.length))
                        composition = null
                        if (cleaned != block.text) {
                            onChanged(block.id, cleaned, newlineIdx, newlineIdx)
                        }
                        onSplitParagraph(block.id, newlineIdx)
                    } else {
                        selection = newVal.selection
                        composition = newVal.composition
                        if (newText != block.text) {
                            onChanged(block.id, newText, newVal.selection.start, newVal.selection.end)
                        } else {
                            onFocusOrSelection(block.id, newVal.selection.start, newVal.selection.end)
                        }
                    }
                },
                textStyle = TextStyle(
                    color = Color(0xFF111827),
                    fontSize = scaledBaseSp,
                    lineHeight = scaledLineHeight,
                    textAlign = textAlign,
                    fontFamily = resolveFontFamily(null)
                ),
                cursorBrush = SolidColor(WordCobalt),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused) {
                            onFocusOrSelection(block.id, safeSelection.start, safeSelection.end)
                        }
                    }
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type == KeyEventType.KeyDown &&
                            keyEvent.key == Key.Backspace &&
                            safeSelection.collapsed &&
                            safeSelection.start == 0
                        ) {
                            onBackspaceAtStart(block.id)
                            true
                        } else {
                            false
                        }
                    }
            )
        }
    }
}

@Composable
private fun HorizontalRuleBlockRow(onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 2.dp,
            color = Color(0xFFCBD5E1)
        )
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Remove horizontal line",
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun PageBreakBlockRow(onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = Color(0xFF94A3B8)
        )
        Surface(
            color = Color(0xFFF8FAFC),
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                text = "PAGE BREAK",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF64748B),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = Color(0xFF94A3B8)
        )
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Remove page break",
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun TableBlockView(
    block: DocumentBlock.Table,
    documentVersion: Long,
    scale: Float,
    lineMultiplier: Float,
    customFonts: List<CustomFontInfo>,
    resolveFontFamily: (String?) -> FontFamily,
    onCellChanged: (blockId: String, rowIdx: Int, colIdx: Int, newText: String, selStart: Int, selEnd: Int) -> Unit,
    onCellFocusOrSelection: (blockId: String, rowIdx: Int, colIdx: Int, selStart: Int, selEnd: Int) -> Unit,
    onRemoveTable: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onRemoveTable) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove table",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFCBD5E1))
        ) {
            block.rows.forEachIndexed { rIdx, row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEachIndexed { cIdx, cell ->
                        TableCellView(
                            modifier = Modifier
                                .weight(1f)
                                .border(0.5.dp, Color(0xFFCBD5E1))
                                .background(if (cell.isHeader) Color(0xFFF1F5F9) else Color.White)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            cell = cell,
                            documentVersion = documentVersion,
                            scale = scale,
                            lineMultiplier = lineMultiplier,
                            customFonts = customFonts,
                            resolveFontFamily = resolveFontFamily,
                            onChanged = { newText, s, e ->
                                onCellChanged(block.id, rIdx, cIdx, newText, s, e)
                            },
                            onFocusOrSelection = { s, e ->
                                onCellFocusOrSelection(block.id, rIdx, cIdx, s, e)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TableCellView(
    modifier: Modifier,
    cell: TableCellData,
    documentVersion: Long,
    scale: Float,
    lineMultiplier: Float,
    customFonts: List<CustomFontInfo>,
    resolveFontFamily: (String?) -> FontFamily,
    onChanged: (newText: String, selStart: Int, selEnd: Int) -> Unit,
    onFocusOrSelection: (selStart: Int, selEnd: Int) -> Unit
) {
    var selection by remember(cell.id, documentVersion) {
        mutableStateOf(TextRange(cell.text.length))
    }
    var composition by remember(cell.id, documentVersion) {
        mutableStateOf<TextRange?>(null)
    }

    val annotated = remember(cell.text, cell.spans, cell.isHeader, customFonts) {
        RichTextSpanEngine.buildAnnotatedString(
            text = cell.text,
            spans = cell.spans,
            baseFontSizePt = 13,
            baseBold = cell.isHeader,
            resolveFontFamily = resolveFontFamily
        )
    }

    val safeSel = TextRange(
        selection.start.coerceIn(0, cell.text.length),
        selection.end.coerceIn(0, cell.text.length)
    )
    val safeComp = composition?.let {
        val cs = it.start.coerceIn(0, cell.text.length)
        val ce = it.end.coerceIn(0, cell.text.length)
        if (cs <= ce) TextRange(cs, ce) else null
    }
    val textAlign = when (cell.alignment) {
        BlockAlignment.LEFT -> TextAlign.Start
        BlockAlignment.CENTER -> TextAlign.Center
        BlockAlignment.RIGHT -> TextAlign.End
        BlockAlignment.JUSTIFY -> TextAlign.Justify
    }

    Box(modifier = modifier.heightIn(min = 34.dp)) {
        BasicTextField(
            value = TextFieldValue(
                annotatedString = annotated,
                selection = safeSel,
                composition = safeComp
            ),
            onValueChange = { newVal ->
                selection = newVal.selection
                composition = newVal.composition
                if (newVal.text != cell.text) {
                    onChanged(newVal.text, newVal.selection.start, newVal.selection.end)
                } else {
                    onFocusOrSelection(newVal.selection.start, newVal.selection.end)
                }
            },
            textStyle = TextStyle(
                color = Color(0xFF111827),
                fontSize = (13f * scale).sp,
                lineHeight = (13f * scale * lineMultiplier).sp,
                textAlign = textAlign,
                fontFamily = resolveFontFamily(null)
            ),
            cursorBrush = SolidColor(WordCobalt),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { fs ->
                    if (fs.isFocused) onFocusOrSelection(safeSel.start, safeSel.end)
                }
        )
    }
}
