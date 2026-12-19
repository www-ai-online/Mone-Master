package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuiltInFonts
import com.example.model.DocumentBlock
import com.example.model.DocumentContent
import com.example.model.GutterPosition
import com.example.model.PageOrientation
import com.example.model.ParagraphKind
import com.example.model.SpanEngine
import com.example.model.ViewMode
import com.example.ui.theme.PaperBorder
import com.example.ui.theme.PaperInk
import com.example.ui.theme.PaperWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun DocumentCanvas(
    content: DocumentContent,
    activeBlockId: String,
    selections: Map<String, TextRange>,
    compositions: Map<String, TextRange?>,
    resolveFontFamily: (String) -> FontFamily,
    onFocusBlock: (String) -> Unit,
    onParagraphValueChange: (String, String, TextRange, TextRange?) -> Unit,
    onBackspaceAtStart: (String) -> Unit,
    onUpdateTableCell: (String, Int, Int, String) -> Unit,
    onAddTableRow: (String) -> Unit,
    onAddTableCol: (String) -> Unit,
    onAdjustImageWidth: (String, Float) -> Unit,
    onUpdateImageCaption: (String, String) -> Unit,
    onHeaderTextChange: (String) -> Unit,
    onFooterTextChange: (String) -> Unit,
    onDeleteBlock: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequesters = remember { mutableStateMapOf<String, FocusRequester>() }

    LaunchedEffect(activeBlockId) {
        if (activeBlockId.isNotEmpty()) {
            focusRequesters[activeBlockId]?.let { req ->
                try {
                    req.requestFocus()
                } catch (_: Exception) {
                }
            }
        }
    }

    val cfg = content.pageConfig
    val pages = remember(content.blocks, cfg.viewMode) {
        splitIntoVisualPages(content.blocks, cfg.viewMode)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val availableWidth = maxWidth
        val zoomFactor = cfg.zoomPercent / 100f
        val isLandscape = cfg.orientation == PageOrientation.LANDSCAPE
        val physicalWidthMm = if (isLandscape) cfg.pageSize.heightMm else cfg.pageSize.widthMm
        val physicalHeightMm = if (isLandscape) cfg.pageSize.widthMm else cfg.pageSize.heightMm
        val aspectRatio = physicalHeightMm / physicalWidthMm

        val basePageWidth: Dp = when (cfg.viewMode) {
            ViewMode.COMPACT_WEB -> availableWidth.coerceAtMost(840.dp)
            ViewMode.PRINT_LAYOUT -> (physicalWidthMm * 2.95f).dp
        }
        val targetWidth = (basePageWidth * zoomFactor).let { scaled ->
            if (cfg.viewMode == ViewMode.COMPACT_WEB && zoomFactor <= 1f) {
                availableWidth.coerceAtMost(840.dp)
            } else {
                scaled
            }
        }
        val needsHorizontalScroll = targetWidth > availableWidth - 16.dp
        val verticalScroll = rememberScrollState()
        val horizontalScroll = rememberScrollState()

        val mmToCanvasDp = if (cfg.viewMode == ViewMode.PRINT_LAYOUT) {
            (targetWidth.value / physicalWidthMm).coerceIn(1.4f, 4.2f)
        } else {
            1.4f * zoomFactor
        }
        val padTop = ((cfg.marginsMm.top + if (cfg.gutterPosition == GutterPosition.TOP) cfg.gutterMm else 0f) * mmToCanvasDp)
            .coerceIn(12f, 160f).dp
        val padBottom = (cfg.marginsMm.bottom * mmToCanvasDp).coerceIn(12f, 140f).dp
        val padLeft = ((cfg.marginsMm.left + if (cfg.gutterPosition == GutterPosition.LEFT) cfg.gutterMm else 0f) * mmToCanvasDp)
            .coerceIn(14f, 180f).dp
        val padRight = (cfg.marginsMm.right * mmToCanvasDp).coerceIn(14f, 160f).dp

        val minSheetHeight = when (cfg.viewMode) {
            ViewMode.PRINT_LAYOUT -> (targetWidth * aspectRatio).coerceAtLeast(420.dp)
            ViewMode.COMPACT_WEB -> 480.dp
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(verticalScroll)
                .then(if (needsHorizontalScroll) Modifier.horizontalScroll(horizontalScroll) else Modifier)
                .padding(horizontal = if (cfg.viewMode == ViewMode.PRINT_LAYOUT) 12.dp else 8.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            val numberIndices = remember(content.blocks) {
                val map = mutableMapOf<String, Int>()
                var counter = 1
                for (b in content.blocks) {
                    if (b is DocumentBlock.ParagraphBlock && b.kind == ParagraphKind.NUMBERED) {
                        map[b.id] = counter++
                    } else {
                        counter = 1
                    }
                }
                map
            }

            pages.forEachIndexed { pageIdx, pageSlice ->
                Surface(
                    color = PaperWhite,
                    shape = RoundedCornerShape(if (cfg.viewMode == ViewMode.PRINT_LAYOUT) 4.dp else 12.dp),
                    shadowElevation = if (cfg.viewMode == ViewMode.PRINT_LAYOUT) 4.dp else 1.dp,
                    border = BorderStroke(1.dp, PaperBorder.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .width(targetWidth)
                        .heightIn(min = minSheetHeight)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().heightIn(min = minSheetHeight)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = padLeft,
                                    end = padRight,
                                    top = if (cfg.showHeaderFooter) (padTop * 0.65f).coerceAtLeast(10.dp) else padTop,
                                    bottom = if (cfg.showHeaderFooter) (padBottom * 0.75f).coerceAtLeast(24.dp) else padBottom
                                ),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (cfg.showHeaderFooter) {
                                HeaderFooterField(
                                    value = cfg.headerText,
                                    placeholder = "Header (tap to edit)",
                                    onValueChange = onHeaderTextChange,
                                    isHeader = true,
                                    testTag = "document_header_input_$pageIdx"
                                )
                            }

                            pageSlice.blocks.forEach { block ->
                                when (block) {
                                    is DocumentBlock.ParagraphBlock -> {
                                        val req = focusRequesters.getOrPut(block.id) { FocusRequester() }
                                        ParagraphEditorRow(
                                            block = block,
                                            listNumber = numberIndices[block.id],
                                            isActive = block.id == activeBlockId,
                                            selection = selections[block.id] ?: TextRange(block.text.length),
                                            composition = compositions[block.id],
                                            zoomFactor = zoomFactor,
                                            focusRequester = req,
                                            resolveFontFamily = resolveFontFamily,
                                            onFocus = { onFocusBlock(block.id) },
                                            onValueChange = { text, sel, comp ->
                                                onParagraphValueChange(block.id, text, sel, comp)
                                            },
                                            onBackspaceAtStart = { onBackspaceAtStart(block.id) }
                                        )
                                    }

                                    is DocumentBlock.TableBlock -> {
                                        EditableTableBlock(
                                            table = block,
                                            isActive = block.id == activeBlockId,
                                            resolveFontFamily = resolveFontFamily,
                                            onActivate = { onFocusBlock(block.id) },
                                            onUpdateCell = { r, c, txt -> onUpdateTableCell(block.id, r, c, txt) },
                                            onAddRow = { onAddTableRow(block.id) },
                                            onAddCol = { onAddTableCol(block.id) },
                                            onDeleteTable = { onDeleteBlock(block.id) }
                                        )
                                    }

                                    is DocumentBlock.ImageBlock -> {
                                        EditableImageBlock(
                                            block = block,
                                            isActive = block.id == activeBlockId,
                                            onActivate = { onFocusBlock(block.id) },
                                            onAdjustWidth = { delta -> onAdjustImageWidth(block.id, delta) },
                                            onUpdateCaption = { cap -> onUpdateImageCaption(block.id, cap) },
                                            onDeleteImage = { onDeleteBlock(block.id) }
                                        )
                                    }

                                    is DocumentBlock.HorizontalRuleBlock -> {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            HorizontalDivider(
                                                modifier = Modifier.weight(1f),
                                                thickness = 1.5.dp,
                                                color = Color(0xFFCBD5E1)
                                            )
                                            IconButton(
                                                onClick = { onDeleteBlock(block.id) },
                                                modifier = Modifier.focusProperties { canFocus = false }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove Horizontal Rule",
                                                    tint = Color(0xFF94A3B8),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    is DocumentBlock.PageBreakBlock -> {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            HorizontalDivider(
                                                modifier = Modifier.weight(1f),
                                                color = Color(0xFF93C5FD)
                                            )
                                            Text(
                                                text = "PAGE BREAK",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF2563EB)
                                            )
                                            HorizontalDivider(
                                                modifier = Modifier.weight(1f),
                                                color = Color(0xFF93C5FD)
                                            )
                                            IconButton(
                                                onClick = { onDeleteBlock(block.id) },
                                                modifier = Modifier.focusProperties { canFocus = false }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove Page Break",
                                                    tint = Color(0xFF64748B),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (cfg.showHeaderFooter || cfg.viewMode == ViewMode.PRINT_LAYOUT) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = padLeft.coerceAtMost(padRight).coerceAtLeast(16.dp), vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (cfg.showHeaderFooter) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        HeaderFooterField(
                                            value = cfg.footerText,
                                            placeholder = "Footer (tap to edit)",
                                            onValueChange = onFooterTextChange,
                                            isHeader = false,
                                            testTag = "document_footer_input_$pageIdx"
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                                if (cfg.viewMode == ViewMode.PRINT_LAYOUT) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Page ${pageIdx + 1} of ${pages.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }
                        }
                    }
                }

                val breakId = pageSlice.trailingBreakId
                if (breakId != null && cfg.viewMode == ViewMode.PRINT_LAYOUT) {
                    Surface(
                        onClick = { onDeleteBlock(breakId) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = "Page Break • Tap to remove",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(64.dp))
        }
    }
}

@Composable
private fun HeaderFooterField(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    isHeader: Boolean,
    testTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (!isHeader) {
            HorizontalDivider(color = Color(0xFFE2E8F0))
            Spacer(modifier = Modifier.height(4.dp))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = Color(0xFF64748B),
                fontSize = 10.sp,
                textAlign = if (isHeader) TextAlign.End else TextAlign.Start
            ),
            cursorBrush = SolidColor(Color(0xFF1D4ED8)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .testTag(testTag),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isHeader) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = TextStyle(
                                color = Color(0xFFCBD5E1),
                                fontSize = 10.sp,
                                fontStyle = FontStyle.Italic
                            )
                        )
                    }
                    inner()
                }
            }
        )
        if (isHeader) {
            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = Color(0xFFE2E8F0))
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

private data class VisualPageSlice(
    val blocks: List<DocumentBlock>,
    val trailingBreakId: String? = null
)

private fun splitIntoVisualPages(
    blocks: List<DocumentBlock>,
    viewMode: ViewMode
): List<VisualPageSlice> {
    if (viewMode == ViewMode.COMPACT_WEB) {
        return listOf(VisualPageSlice(blocks = blocks))
    }
    val pages = mutableListOf<VisualPageSlice>()
    val current = mutableListOf<DocumentBlock>()
    for (block in blocks) {
        if (block is DocumentBlock.PageBreakBlock) {
            pages.add(VisualPageSlice(blocks = current.toList(), trailingBreakId = block.id))
            current.clear()
        } else {
            current.add(block)
        }
    }
    pages.add(VisualPageSlice(blocks = current.toList(), trailingBreakId = null))
    return pages
}

@Composable
private fun ParagraphEditorRow(
    block: DocumentBlock.ParagraphBlock,
    listNumber: Int?,
    isActive: Boolean,
    selection: TextRange,
    composition: TextRange?,
    zoomFactor: Float,
    focusRequester: FocusRequester,
    resolveFontFamily: (String) -> FontFamily,
    onFocus: () -> Unit,
    onValueChange: (String, TextRange, TextRange?) -> Unit,
    onBackspaceAtStart: () -> Unit
) {
    val annotated = remember(block.text, block.spans, block.kind) {
        SpanEngine.buildAnnotatedString(
            block = block,
            defaultFontId = BuiltInFonts.DEFAULT_FONT_ID,
            fontResolver = resolveFontFamily
        )
    }

    val safeStart = selection.start.coerceIn(0, block.text.length)
    val safeEnd = selection.end.coerceIn(0, block.text.length)
    val safeSelection = TextRange(safeStart, safeEnd)

    val textFieldValue = TextFieldValue(
        annotatedString = annotated,
        selection = safeSelection,
        composition = composition?.takeIf { it.start <= block.text.length && it.end <= block.text.length }
    )

    val effectiveLineHeight = (block.kind.defaultFontSizeSp * block.lineSpacing * zoomFactor).sp
    val baseFontSize = (block.kind.defaultFontSizeSp * zoomFactor).sp
    val isQuote = block.kind == ParagraphKind.QUOTE

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isQuote) {
                    Modifier
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                        .background(Color(0xFFF8FAFC))
                } else {
                    Modifier
                }
            )
            .padding(
                top = when (block.kind) {
                    ParagraphKind.HEADING_1 -> 8.dp
                    ParagraphKind.HEADING_2 -> 6.dp
                    ParagraphKind.HEADING_3 -> 4.dp
                    ParagraphKind.QUOTE -> 6.dp
                    else -> 1.dp
                },
                bottom = if (isQuote) 6.dp else 2.dp
            ),
        verticalAlignment = Alignment.Top
    ) {
        if (isQuote) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .heightIn(min = 24.dp)
                    .background(Color(0xFF3B82F6))
            )
            Spacer(modifier = Modifier.width(10.dp))
        }

        if (block.kind == ParagraphKind.BULLET || block.kind == ParagraphKind.NUMBERED) {
            Text(
                text = if (block.kind == ParagraphKind.BULLET) "•" else "${listNumber ?: 1}.",
                style = TextStyle(
                    color = PaperInk,
                    fontSize = baseFontSize,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = effectiveLineHeight
                ),
                modifier = Modifier
                    .width(26.dp)
                    .padding(start = 6.dp)
            )
        }

        BasicTextField(
            value = textFieldValue,
            onValueChange = { updated ->
                onValueChange(updated.text, updated.selection, updated.composition)
            },
            textStyle = TextStyle(
                color = if (isQuote) Color(0xFF334155) else PaperInk,
                fontSize = baseFontSize,
                lineHeight = effectiveLineHeight,
                textAlign = block.alignment.toComposeAlign(),
                fontFamily = resolveFontFamily(BuiltInFonts.DEFAULT_FONT_ID),
                fontWeight = if (block.kind.isHeading) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (isQuote) FontStyle.Italic else FontStyle.Normal
            ),
            cursorBrush = SolidColor(Color(0xFF1D4ED8)),
            modifier = Modifier
                .weight(1f)
                .padding(end = if (isQuote) 8.dp else 0.dp)
                .focusRequester(focusRequester)
                .onFocusChanged { if (it.isFocused) onFocus() }
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown &&
                        keyEvent.key == Key.Backspace &&
                        safeSelection.collapsed &&
                        safeSelection.start == 0
                    ) {
                        onBackspaceAtStart()
                        true
                    } else {
                        false
                    }
                }
                .testTag("editor_paragraph_${block.id}"),
            decorationBox = { innerTextField ->
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (block.text.isEmpty() && isActive) {
                        Text(
                            text = when (block.kind) {
                                ParagraphKind.HEADING_1 -> "Heading 1"
                                ParagraphKind.HEADING_2 -> "Heading 2"
                                ParagraphKind.HEADING_3 -> "Heading 3"
                                ParagraphKind.BULLET -> "List item"
                                ParagraphKind.NUMBERED -> "Numbered item"
                                ParagraphKind.QUOTE -> "Quote..."
                                ParagraphKind.NORMAL -> "Type here..."
                            },
                            style = TextStyle(
                                color = Color(0xFF94A3B8),
                                fontSize = baseFontSize,
                                fontWeight = if (block.kind.isHeading) FontWeight.Bold else FontWeight.Normal,
                                fontStyle = if (isQuote) FontStyle.Italic else FontStyle.Normal
                            )
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

@Composable
private fun EditableImageBlock(
    block: DocumentBlock.ImageBlock,
    isActive: Boolean,
    onActivate: () -> Unit,
    onAdjustWidth: (Float) -> Unit,
    onUpdateCaption: (String) -> Unit,
    onDeleteImage: () -> Unit
) {
    val imageBitmap by produceState<ImageBitmap?>(initialValue = null, block.filePath) {
        value = withContext(Dispatchers.IO) {
            val file = File(block.filePath)
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            } else {
                null
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onActivate() }
            .padding(vertical = 8.dp)
            .testTag("image_block_${block.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { onAdjustWidth(-0.15f) },
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFEFF6FF),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                    modifier = Modifier
                        .focusProperties { canFocus = false }
                        .minimumInteractiveComponentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Smaller Image", modifier = Modifier.size(14.dp), tint = Color(0xFF1D4ED8))
                        Text("Smaller", style = MaterialTheme.typography.labelSmall, color = Color(0xFF1D4ED8))
                    }
                }
                Surface(
                    onClick = { onAdjustWidth(0.15f) },
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFEFF6FF),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                    modifier = Modifier
                        .focusProperties { canFocus = false }
                        .minimumInteractiveComponentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Larger Image", modifier = Modifier.size(14.dp), tint = Color(0xFF1D4ED8))
                        Text("Larger", style = MaterialTheme.typography.labelSmall, color = Color(0xFF1D4ED8))
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    onClick = onDeleteImage,
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFFEF2F2),
                    border = BorderStroke(1.dp, Color(0xFFFECACA)),
                    modifier = Modifier
                        .focusProperties { canFocus = false }
                        .minimumInteractiveComponentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove Image", modifier = Modifier.size(14.dp), tint = Color(0xFFDC2626))
                        Text("Remove", style = MaterialTheme.typography.labelSmall, color = Color(0xFFDC2626))
                    }
                }
            }
        }

        val bmp = imageBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = block.caption.ifBlank { "Embedded document picture" },
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth(block.widthFraction.coerceIn(0.35f, 1f))
                    .clip(RoundedCornerShape(6.dp))
                    .border(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = if (isActive) Color(0xFF2563EB) else Color(0xFFE2E8F0),
                        shape = RoundedCornerShape(6.dp)
                    )
            )
        } else {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFFF1F5F9),
                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(100.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.BrokenImage,
                        contentDescription = "Image placeholder",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        BasicTextField(
            value = block.caption,
            onValueChange = onUpdateCaption,
            singleLine = true,
            textStyle = TextStyle(
                color = Color(0xFF64748B),
                fontSize = 11.sp,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(Color(0xFF1D4ED8)),
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .onFocusChanged { if (it.isFocused) onActivate() },
            decorationBox = { inner ->
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (block.caption.isEmpty()) {
                        Text(
                            text = "Add image caption (optional)",
                            style = TextStyle(
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.sp,
                                fontStyle = FontStyle.Italic
                            )
                        )
                    }
                    inner()
                }
            }
        )
    }
}

@Composable
private fun EditableTableBlock(
    table: DocumentBlock.TableBlock,
    isActive: Boolean,
    resolveFontFamily: (String) -> FontFamily,
    onActivate: () -> Unit,
    onUpdateCell: (Int, Int, String) -> Unit,
    onAddRow: () -> Unit,
    onAddCol: () -> Unit,
    onDeleteTable: () -> Unit
) {
    var tableFocused by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("table_block_${table.id}")
    ) {
        if (isActive || tableFocused) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onAddRow,
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFEFF6FF),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                    modifier = Modifier.focusProperties { canFocus = false }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF1D4ED8))
                        Text("Row", style = MaterialTheme.typography.labelSmall, color = Color(0xFF1D4ED8))
                    }
                }
                Surface(
                    onClick = onAddCol,
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFEFF6FF),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                    modifier = Modifier.focusProperties { canFocus = false }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF1D4ED8))
                        Text("Column", style = MaterialTheme.typography.labelSmall, color = Color(0xFF1D4ED8))
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    onClick = onDeleteTable,
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFFEF2F2),
                    border = BorderStroke(1.dp, Color(0xFFFECACA)),
                    modifier = Modifier.focusProperties { canFocus = false }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFFDC2626))
                        Text("Delete Table", style = MaterialTheme.typography.labelSmall, color = Color(0xFFDC2626))
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
        ) {
            table.rows.forEachIndexed { rIdx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    row.forEachIndexed { cIdx, cell ->
                        val bgColor = cell.backgroundColorHex?.let { Color(it) } ?: PaperWhite
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(bgColor)
                                .border(0.5.dp, Color(0xFFCBD5E1))
                                .padding(horizontal = 8.dp, vertical = 7.dp)
                        ) {
                            BasicTextField(
                                value = cell.text,
                                onValueChange = { onUpdateCell(rIdx, cIdx, it) },
                                textStyle = TextStyle(
                                    color = cell.textColorHex?.let { Color(it) } ?: PaperInk,
                                    fontSize = 12.sp,
                                    fontWeight = if (cell.bold) FontWeight.SemiBold else FontWeight.Normal,
                                    fontFamily = resolveFontFamily(cell.fontId ?: BuiltInFonts.DEFAULT_FONT_ID)
                                ),
                                cursorBrush = SolidColor(Color(0xFF1D4ED8)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged {
                                        tableFocused = it.isFocused
                                        if (it.isFocused) onActivate()
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}
