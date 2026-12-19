package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DocumentSerializer
import com.example.data.DocumentStorageRepository
import com.example.docx.DocxCodec
import com.example.editor.DocumentPrintAdapter
import com.example.editor.FocusCommand
import com.example.editor.RichTextSpanEngine
import com.example.model.ActiveFormatting
import com.example.model.BlockAlignment
import com.example.model.CustomFontInfo
import com.example.model.DocumentBlock
import com.example.model.EditorDefaults
import com.example.model.FocusedTarget
import com.example.model.FontOption
import com.example.model.MarginSize
import com.example.model.PageSize
import com.example.model.ParagraphType
import com.example.model.RibbonTab
import com.example.model.SaveStatus
import com.example.model.TableCellData
import com.example.model.TextRunSpan
import com.example.model.ToastNotification
import com.example.model.TypingStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DocuCraftUiState(
    val isLoaded: Boolean = false,
    val docTitle: String = "Untitled Document",
    val blocks: List<DocumentBlock> = emptyList(),
    val documentVersion: Long = 1L,
    val focusCommand: FocusCommand? = null,
    val activeTab: RibbonTab = RibbonTab.HOME,
    val pageSize: PageSize = PageSize.A4,
    val marginSize: MarginSize = MarginSize.NORMAL,
    val lineSpacing: String = "1.5",
    val printLayout: Boolean = true,
    val zoomPercent: Int = 100,
    val wordCount: Int = 0,
    val charCount: Int = 0,
    val saveStatus: SaveStatus = SaveStatus.SAVED,
    val customFonts: List<CustomFontInfo> = emptyList(),
    val activeFormatting: ActiveFormatting = ActiveFormatting(),
    val selectedTextColor: String = "#111827",
    val selectedHighlightColor: String = "#FEF08A",
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val showFontModal: Boolean = false,
    val showTableModal: Boolean = false,
    val showExportMenu: Boolean = false,
    val isUploadingFonts: Boolean = false,
    val notification: ToastNotification? = null
) {
    val allFontOptions: List<FontOption>
        get() = EditorDefaults.STANDARD_FONTS + customFonts.map {
            FontOption(
                name = it.name,
                label = "${it.name} (FM)",
                isCustomFm = true,
                customFontId = it.id
            )
        }
}

class DocuCraftViewModel(application: Application) : AndroidViewModel(application) {

    val repository = DocumentStorageRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(DocuCraftUiState())
    val uiState: StateFlow<DocuCraftUiState> = _uiState.asStateFlow()

    private var focusedTarget: FocusedTarget? = null
    private var typingStyle: TypingStyle = TypingStyle()

    private val undoStack = ArrayDeque<List<DocumentBlock>>()
    private val redoStack = ArrayDeque<List<DocumentBlock>>()
    private var lastTypingUndoTime = 0L

    private var autoSaveJob: Job? = null
    private var toastDismissJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = repository.loadState()
            val blocks = saved.blocks.ifEmpty { listOf(DocumentBlock.Paragraph()) }
            val (words, chars) = RichTextSpanEngine.countStats(blocks)
            val firstPara = blocks.filterIsInstance<DocumentBlock.Paragraph>().firstOrNull()
            if (firstPara != null) {
                focusedTarget = FocusedTarget.Paragraph(firstPara.id, 0, 0)
            }
            _uiState.update {
                it.copy(
                    isLoaded = true,
                    docTitle = saved.title,
                    blocks = blocks,
                    pageSize = saved.pageSize,
                    marginSize = saved.marginSize,
                    lineSpacing = saved.lineSpacing,
                    printLayout = saved.printLayout,
                    zoomPercent = saved.zoomPercent,
                    wordCount = words,
                    charCount = chars,
                    customFonts = saved.customFonts
                )
            }
        }
    }

    fun selectTab(tab: RibbonTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun updateTitle(newTitle: String) {
        _uiState.update { it.copy(docTitle = newTitle, saveStatus = SaveStatus.SAVING) }
        viewModelScope.launch {
            repository.saveTitle(newTitle)
            _uiState.update { it.copy(saveStatus = SaveStatus.SAVED) }
        }
    }

    fun onParagraphFocusOrSelection(blockId: String, selStart: Int, selEnd: Int) {
        focusedTarget = FocusedTarget.Paragraph(blockId, selStart, selEnd)
        syncActiveFormattingFromTarget()
    }

    fun onTableCellFocusOrSelection(blockId: String, rowIdx: Int, colIdx: Int, selStart: Int, selEnd: Int) {
        focusedTarget = FocusedTarget.TableCell(blockId, rowIdx, colIdx, selStart, selEnd)
        syncActiveFormattingFromTarget()
    }

    fun onParagraphChanged(blockId: String, newText: String, selStart: Int, selEnd: Int) {
        val currentBlocks = _uiState.value.blocks
        val idx = currentBlocks.indexOfFirst { it.id == blockId }
        val target = currentBlocks.getOrNull(idx) as? DocumentBlock.Paragraph ?: return

        maybePushTypingUndo(currentBlocks)

        val updatedSpans = RichTextSpanEngine.adjustSpansForTextEdit(
            oldText = target.text,
            newText = newText,
            oldSpans = target.spans,
            typingStyle = typingStyle
        )
        val updatedBlocks = currentBlocks.toMutableList()
        updatedBlocks[idx] = target.copy(text = newText, spans = updatedSpans)
        focusedTarget = FocusedTarget.Paragraph(blockId, selStart, selEnd)
        commitBlocksUpdate(updatedBlocks, bumpVersion = false)
    }

    fun onSplitParagraph(blockId: String, splitIndex: Int) {
        val currentBlocks = _uiState.value.blocks
        val idx = currentBlocks.indexOfFirst { it.id == blockId }
        val target = currentBlocks.getOrNull(idx) as? DocumentBlock.Paragraph ?: return

        pushUndoSnapshot(currentBlocks)

        val clamped = splitIndex.coerceIn(0, target.text.length)
        // Exit list if pressing Enter on an empty list item
        if ((target.type == ParagraphType.BULLET || target.type == ParagraphType.NUMBERED) && target.text.isBlank()) {
            val updated = currentBlocks.toMutableList()
            updated[idx] = target.copy(type = ParagraphType.NORMAL)
            focusedTarget = FocusedTarget.Paragraph(target.id, 0, 0)
            commitBlocksUpdate(updated, bumpVersion = true, focusCmd = FocusCommand(target.id, 0))
            return
        }

        val leftText = target.text.substring(0, clamped)
        val rightText = target.text.substring(clamped)
        val leftSpans = RichTextSpanEngine.sliceSpans(target.spans, 0, clamped)
        val rightSpans = RichTextSpanEngine.sliceSpans(target.spans, clamped, target.text.length)

        val nextType = when (target.type) {
            ParagraphType.BULLET -> ParagraphType.BULLET
            ParagraphType.NUMBERED -> ParagraphType.NUMBERED
            else -> ParagraphType.NORMAL
        }
        val newPara = DocumentBlock.Paragraph(
            type = nextType,
            alignment = target.alignment,
            text = rightText,
            spans = rightSpans
        )

        val updated = currentBlocks.toMutableList()
        updated[idx] = target.copy(text = leftText, spans = leftSpans)
        updated.add(idx + 1, newPara)

        focusedTarget = FocusedTarget.Paragraph(newPara.id, 0, 0)
        commitBlocksUpdate(updated, bumpVersion = true, focusCmd = FocusCommand(newPara.id, 0))
    }

    fun onBackspaceAtStart(blockId: String) {
        val currentBlocks = _uiState.value.blocks
        val idx = currentBlocks.indexOfFirst { it.id == blockId }
        if (idx < 0) return
        val current = currentBlocks[idx] as? DocumentBlock.Paragraph ?: return

        // If it's a list item or heading, convert back to normal first
        if (current.type != ParagraphType.NORMAL) {
            pushUndoSnapshot(currentBlocks)
            val updated = currentBlocks.toMutableList()
            updated[idx] = current.copy(type = ParagraphType.NORMAL)
            commitBlocksUpdate(updated, bumpVersion = true, focusCmd = FocusCommand(current.id, 0))
            return
        }

        if (idx == 0) return
        val prev = currentBlocks[idx - 1]
        pushUndoSnapshot(currentBlocks)
        val updated = currentBlocks.toMutableList()

        if (prev is DocumentBlock.Paragraph) {
            val joinPos = prev.text.length
            val mergedText = prev.text + current.text
            val mergedSpans = prev.spans + RichTextSpanEngine.shiftSpans(current.spans, joinPos)
            updated[idx - 1] = prev.copy(text = mergedText, spans = mergedSpans)
            updated.removeAt(idx)
            focusedTarget = FocusedTarget.Paragraph(prev.id, joinPos, joinPos)
            commitBlocksUpdate(updated, bumpVersion = true, focusCmd = FocusCommand(prev.id, joinPos))
        } else {
            updated.removeAt(idx - 1)
            commitBlocksUpdate(updated, bumpVersion = true, focusCmd = FocusCommand(current.id, 0))
        }
    }

    fun onTableCellChanged(
        blockId: String,
        rowIdx: Int,
        colIdx: Int,
        newText: String,
        selStart: Int,
        selEnd: Int
    ) {
        val currentBlocks = _uiState.value.blocks
        val idx = currentBlocks.indexOfFirst { it.id == blockId }
        val table = currentBlocks.getOrNull(idx) as? DocumentBlock.Table ?: return
        val cell = table.rows.getOrNull(rowIdx)?.getOrNull(colIdx) ?: return

        maybePushTypingUndo(currentBlocks)
        val updatedSpans = RichTextSpanEngine.adjustSpansForTextEdit(
            oldText = cell.text,
            newText = newText,
            oldSpans = cell.spans,
            typingStyle = typingStyle
        )
        val newRows = table.rows.mapIndexed { r, row ->
            if (r != rowIdx) row else row.mapIndexed { c, cData ->
                if (c != colIdx) cData else cData.copy(text = newText, spans = updatedSpans)
            }
        }
        val updated = currentBlocks.toMutableList()
        updated[idx] = table.copy(rows = newRows)
        focusedTarget = FocusedTarget.TableCell(blockId, rowIdx, colIdx, selStart, selEnd)
        commitBlocksUpdate(updated, bumpVersion = false)
    }

    fun removeBlock(blockId: String) {
        val currentBlocks = _uiState.value.blocks
        pushUndoSnapshot(currentBlocks)
        val updated = currentBlocks.filterNot { it.id == blockId }
            .ifEmpty { listOf(DocumentBlock.Paragraph()) }
        commitBlocksUpdate(updated, bumpVersion = true)
    }

    fun toggleBold() = toggleInlineFlag(
        getter = { it.bold },
        typingGetter = { typingStyle.bold },
        typingSetter = { typingStyle = typingStyle.copy(bold = it) },
        spanTransform = { span, value -> span.copy(bold = value) }
    )

    fun toggleItalic() = toggleInlineFlag(
        getter = { it.italic },
        typingGetter = { typingStyle.italic },
        typingSetter = { typingStyle = typingStyle.copy(italic = it) },
        spanTransform = { span, value -> span.copy(italic = value) }
    )

    fun toggleUnderline() = toggleInlineFlag(
        getter = { it.underline },
        typingGetter = { typingStyle.underline },
        typingSetter = { typingStyle = typingStyle.copy(underline = it) },
        spanTransform = { span, value -> span.copy(underline = value) }
    )

    fun toggleStrike() = toggleInlineFlag(
        getter = { it.strike },
        typingGetter = { typingStyle.strike },
        typingSetter = { typingStyle = typingStyle.copy(strike = it) },
        spanTransform = { span, value -> span.copy(strike = value) }
    )

    fun applyFontFamily(fontName: String) {
        typingStyle = typingStyle.copy(fontFamily = fontName)
        applyRangeTransform(
            predicateForEmpty = {},
            transform = { it.copy(fontFamily = fontName) }
        )
    }

    fun applyFontSize(sizePt: Int) {
        typingStyle = typingStyle.copy(fontSizePt = sizePt)
        applyRangeTransform(
            predicateForEmpty = {},
            transform = { it.copy(fontSizePt = sizePt) }
        )
    }

    fun applyTextColor(hex: String) {
        typingStyle = typingStyle.copy(textColorHex = hex)
        _uiState.update { it.copy(selectedTextColor = hex) }
        applyRangeTransform(
            predicateForEmpty = {},
            transform = { it.copy(textColorHex = hex) }
        )
    }

    fun applyHighlightColor(hex: String) {
        val resolved = if (hex == "transparent") null else hex
        typingStyle = typingStyle.copy(highlightHex = resolved)
        _uiState.update { it.copy(selectedHighlightColor = hex) }
        applyRangeTransform(
            predicateForEmpty = {},
            transform = { it.copy(highlightHex = resolved) }
        )
    }

    fun setAlignment(alignment: BlockAlignment) {
        val target = focusedTarget ?: return
        val currentBlocks = _uiState.value.blocks
        pushUndoSnapshot(currentBlocks)
        val updated = currentBlocks.toMutableList()

        when (target) {
            is FocusedTarget.Paragraph -> {
                val idx = updated.indexOfFirst { it.id == target.blockId }
                val para = updated.getOrNull(idx) as? DocumentBlock.Paragraph ?: return
                updated[idx] = para.copy(alignment = alignment)
            }
            is FocusedTarget.TableCell -> {
                val idx = updated.indexOfFirst { it.id == target.blockId }
                val table = updated.getOrNull(idx) as? DocumentBlock.Table ?: return
                val newRows = table.rows.mapIndexed { r, row ->
                    if (r != target.rowIndex) row else row.mapIndexed { c, cell ->
                        if (c != target.colIndex) cell else cell.copy(alignment = alignment)
                    }
                }
                updated[idx] = table.copy(rows = newRows)
            }
        }
        commitBlocksUpdate(updated, bumpVersion = false)
    }

    fun toggleListType(listType: ParagraphType) {
        val target = focusedTarget as? FocusedTarget.Paragraph ?: return
        val currentBlocks = _uiState.value.blocks
        val idx = currentBlocks.indexOfFirst { it.id == target.blockId }
        val para = currentBlocks.getOrNull(idx) as? DocumentBlock.Paragraph ?: return

        pushUndoSnapshot(currentBlocks)
        val updated = currentBlocks.toMutableList()
        val nextType = if (para.type == listType) ParagraphType.NORMAL else listType
        updated[idx] = para.copy(type = nextType)
        commitBlocksUpdate(updated, bumpVersion = false)
    }

    fun insertTable(rows: Int, cols: Int) {
        _uiState.update { it.copy(showTableModal = false) }
        val rCount = rows.coerceIn(1, 20)
        val cCount = cols.coerceIn(1, 12)
        val tableRows = List(rCount) { r ->
            List(cCount) { c ->
                TableCellData(
                    isHeader = r == 0,
                    text = if (r == 0) "Header ${c + 1}" else ""
                )
            }
        }
        insertBlockAfterFocused(DocumentBlock.Table(rows = tableRows))
    }

    fun insertHorizontalRule() {
        insertBlockAfterFocused(DocumentBlock.HorizontalRule())
    }

    fun insertPageBreak() {
        insertBlockAfterFocused(DocumentBlock.PageBreak())
    }

    fun insertTestFmText(fontName: String) {
        _uiState.update { it.copy(showFontModal = false) }
        typingStyle = typingStyle.copy(fontFamily = fontName, fontSizePt = 20)
        val sampleText = "wjia wkd.;hla fjkqfjka - $fontName Test (සිංහල FM Font Sample)"
        val samplePara = DocumentBlock.Paragraph(
            type = ParagraphType.NORMAL,
            text = sampleText,
            spans = listOf(
                TextRunSpan(
                    start = 0,
                    end = sampleText.length,
                    fontFamily = fontName,
                    fontSizePt = 20
                )
            )
        )
        val currentBlocks = _uiState.value.blocks
        pushUndoSnapshot(currentBlocks)
        val insertIdx = resolveInsertIndex(currentBlocks)
        val updated = currentBlocks.toMutableList()
        updated.add(insertIdx, samplePara)
        focusedTarget = FocusedTarget.Paragraph(samplePara.id, sampleText.length, sampleText.length)
        commitBlocksUpdate(
            updated,
            bumpVersion = true,
            focusCmd = FocusCommand(samplePara.id, sampleText.length)
        )
        notify("Inserted sample text using $fontName")
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_uiState.value.blocks)
        commitBlocksUpdate(prev, bumpVersion = true, clearRedo = false)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_uiState.value.blocks)
        commitBlocksUpdate(next, bumpVersion = true, clearRedo = false)
    }

    fun setLineSpacing(spacing: String) {
        _uiState.update { it.copy(lineSpacing = spacing) }
        persistLayout()
    }

    fun setPageSize(pageSize: PageSize) {
        _uiState.update { it.copy(pageSize = pageSize) }
        persistLayout()
    }

    fun setMarginSize(marginSize: MarginSize) {
        _uiState.update { it.copy(marginSize = marginSize) }
        persistLayout()
    }

    fun togglePrintLayout() {
        _uiState.update { it.copy(printLayout = !it.printLayout) }
        persistLayout()
    }

    fun adjustZoom(delta: Int) {
        _uiState.update { it.copy(zoomPercent = (it.zoomPercent + delta).coerceIn(70, 140)) }
        persistLayout()
    }

    fun setShowFontModal(show: Boolean) {
        _uiState.update { it.copy(showFontModal = show) }
    }

    fun setShowTableModal(show: Boolean) {
        _uiState.update { it.copy(showTableModal = show) }
    }

    fun setShowExportMenu(show: Boolean) {
        _uiState.update { it.copy(showExportMenu = show) }
    }

    fun importFonts(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingFonts = true) }
            var successCount = 0
            var lastError: String? = null
            for (uri in uris) {
                repository.importFontFromUri(uri)
                    .onSuccess { successCount++ }
                    .onFailure { err -> lastError = err.message ?: "Could not load font." }
            }
            val refreshed = repository.loadState().customFonts
            _uiState.update { it.copy(customFonts = refreshed, isUploadingFonts = false) }
            if (successCount > 0) {
                notify("$successCount custom FM font(s) registered and saved!")
            } else if (lastError != null) {
                notify(lastError, isError = true)
            }
        }
    }

    fun removeFont(font: CustomFontInfo) {
        viewModelScope.launch {
            repository.removeFont(font)
            val refreshed = repository.loadState().customFonts
            if (typingStyle.fontFamily == font.name) {
                typingStyle = typingStyle.copy(fontFamily = "Inter")
            }
            _uiState.update { state ->
                val resetFont = if (state.activeFormatting.fontFamily == font.name) "Inter" else state.activeFormatting.fontFamily
                state.copy(
                    customFonts = refreshed,
                    activeFormatting = state.activeFormatting.copy(fontFamily = resetFont)
                )
            }
            notify("Removed font \"${font.name}\".")
        }
    }

    fun createNewDocument() {
        val blank = listOf(DocumentBlock.Paragraph())
        pushUndoSnapshot(_uiState.value.blocks)
        val untitled = "Untitled Document"
        focusedTarget = FocusedTarget.Paragraph(blank.first().id, 0, 0)
        _uiState.update { it.copy(docTitle = untitled) }
        commitBlocksUpdate(blank, bumpVersion = true, focusCmd = FocusCommand(blank.first().id, 0))
        viewModelScope.launch {
            repository.saveDocument(untitled, blank)
        }
        notify("Created a new blank document.")
    }

    fun importDocument(uri: Uri, displayName: String?) {
        viewModelScope.launch {
            val fileName = displayName ?: uri.lastPathSegment ?: "imported_document"
            val ext = fileName.substringAfterLast('.', "").lowercase()
            val cleanTitle = fileName.substringBeforeLast('.', fileName).ifBlank { "Imported Document" }

            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val cr = getApplication<Application>().contentResolver
                    when (ext) {
                        "docx" -> {
                            cr.openInputStream(uri)?.use { DocxCodec.readDocxAsBlocks(it) }
                                ?: error("Unable to open DOCX file.")
                        }
                        "html", "htm" -> {
                            val html = cr.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                                ?: error("Unable to open HTML file.")
                            DocumentSerializer.importFromHtml(html)
                        }
                        "txt" -> {
                            val text = cr.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                                ?: error("Unable to open TXT file.")
                            DocumentSerializer.importFromPlainText(text)
                        }
                        else -> error("Unsupported file type. Select a .docx, .html, or .txt file.")
                    }
                }
            }

            result.onSuccess { importedBlocks ->
                val safeBlocks = importedBlocks.ifEmpty { listOf(DocumentBlock.Paragraph()) }
                pushUndoSnapshot(_uiState.value.blocks)
                _uiState.update { it.copy(docTitle = cleanTitle) }
                val firstPara = safeBlocks.filterIsInstance<DocumentBlock.Paragraph>().firstOrNull()
                if (firstPara != null) {
                    focusedTarget = FocusedTarget.Paragraph(firstPara.id, 0, 0)
                }
                commitBlocksUpdate(
                    safeBlocks,
                    bumpVersion = true,
                    focusCmd = firstPara?.let { FocusCommand(it.id, 0) }
                )
                repository.saveDocument(cleanTitle, safeBlocks)
                notify("Imported \"$fileName\" successfully!")
            }.onFailure { err ->
                notify(err.message ?: "Failed to import file.", isError = true)
            }
        }
    }

    fun exportToUri(type: String, destinationUri: Uri) {
        val state = _uiState.value
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val cr = getApplication<Application>().contentResolver
                    cr.openOutputStream(destinationUri)?.use { out ->
                        when (type) {
                            "docx" -> DocxCodec.writeDocx(
                                outputStream = out,
                                blocks = state.blocks,
                                pageSize = state.pageSize,
                                marginSize = state.marginSize,
                                lineSpacing = state.lineSpacing
                            )
                            "html" -> {
                                val html = DocumentSerializer.exportAsHtml(
                                    blocks = state.blocks,
                                    title = state.docTitle,
                                    lineSpacing = state.lineSpacing
                                )
                                out.write(html.toByteArray(Charsets.UTF_8))
                            }
                            "txt" -> {
                                val txt = DocumentSerializer.exportAsPlainText(state.blocks)
                                out.write(txt.toByteArray(Charsets.UTF_8))
                            }
                            else -> error("Unknown export type")
                        }
                    } ?: error("Could not open destination file for writing.")
                }
            }

            result.onSuccess {
                notify("Exported as .${type.uppercase()}!")
            }.onFailure { err ->
                notify("Export failed: ${err.message ?: "Unknown error"}", isError = true)
            }
        }
    }

    fun printDocument(context: Context) {
        _uiState.update { it.copy(showExportMenu = false) }
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            notify("Print service unavailable on this device.", isError = true)
            return
        }
        val state = _uiState.value
        val jobName = state.docTitle.ifBlank { "DocuCraft Document" }
        val adapter = DocumentPrintAdapter(
            context = context,
            jobName = jobName,
            blocks = state.blocks,
            pageSize = state.pageSize,
            marginSize = state.marginSize,
            lineSpacing = state.lineSpacing,
            repository = repository
        )
        val mediaSize = when (state.pageSize) {
            PageSize.A4 -> PrintAttributes.MediaSize.ISO_A4
            PageSize.LETTER -> PrintAttributes.MediaSize.NA_LETTER
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(mediaSize)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    fun notify(message: String, isError: Boolean = false) {
        val toast = ToastNotification(message = message, isError = isError)
        _uiState.update { it.copy(notification = toast) }
        toastDismissJob?.cancel()
        toastDismissJob = viewModelScope.launch {
            delay(3200)
            _uiState.update {
                if (it.notification?.id == toast.id) it.copy(notification = null) else it
            }
        }
    }

    private fun toggleInlineFlag(
        getter: (TextRunSpan) -> Boolean,
        typingGetter: () -> Boolean,
        typingSetter: (Boolean) -> Unit,
        spanTransform: (TextRunSpan, Boolean) -> TextRunSpan
    ) {
        val target = focusedTarget
        if (target == null) {
            typingSetter(!typingGetter())
            syncActiveFormattingFromTarget()
            return
        }

        val currentBlocks = _uiState.value.blocks
        val (selStart, selEnd, spans) = when (target) {
            is FocusedTarget.Paragraph -> {
                val p = currentBlocks.firstOrNull { it.id == target.blockId } as? DocumentBlock.Paragraph
                Triple(target.selectionStart, target.selectionEnd, p?.spans ?: emptyList())
            }
            is FocusedTarget.TableCell -> {
                val t = currentBlocks.firstOrNull { it.id == target.blockId } as? DocumentBlock.Table
                val c = t?.rows?.getOrNull(target.rowIndex)?.getOrNull(target.colIndex)
                Triple(target.selectionStart, target.selectionEnd, c?.spans ?: emptyList())
            }
        }
        val min = minOf(selStart, selEnd)
        val max = maxOf(selStart, selEnd)

        if (min == max) {
            typingSetter(!typingGetter())
            syncActiveFormattingFromTarget()
        } else {
            val allSet = RichTextSpanEngine.isRangeAllStyled(spans, min, max, getter)
            val newValue = !allSet
            typingSetter(newValue)
            applyRangeTransform(
                predicateForEmpty = {},
                transform = { spanTransform(it, newValue) }
            )
        }
    }

    private fun applyRangeTransform(
        predicateForEmpty: () -> Unit,
        transform: (TextRunSpan) -> TextRunSpan
    ) {
        val target = focusedTarget ?: return
        val currentBlocks = _uiState.value.blocks

        when (target) {
            is FocusedTarget.Paragraph -> {
                val idx = currentBlocks.indexOfFirst { it.id == target.blockId }
                val para = currentBlocks.getOrNull(idx) as? DocumentBlock.Paragraph ?: return
                val min = minOf(target.selectionStart, target.selectionEnd).coerceIn(0, para.text.length)
                val max = maxOf(target.selectionStart, target.selectionEnd).coerceIn(0, para.text.length)
                if (min == max) {
                    predicateForEmpty()
                    syncActiveFormattingFromTarget()
                    return
                }
                pushUndoSnapshot(currentBlocks)
                val updatedSpans = RichTextSpanEngine.applyStyleToRange(
                    textLength = para.text.length,
                    existingSpans = para.spans,
                    rangeStart = min,
                    rangeEnd = max,
                    transform = transform
                )
                val updated = currentBlocks.toMutableList()
                updated[idx] = para.copy(spans = updatedSpans)
                commitBlocksUpdate(updated, bumpVersion = false)
            }
            is FocusedTarget.TableCell -> {
                val idx = currentBlocks.indexOfFirst { it.id == target.blockId }
                val table = currentBlocks.getOrNull(idx) as? DocumentBlock.Table ?: return
                val cell = table.rows.getOrNull(target.rowIndex)?.getOrNull(target.colIndex) ?: return
                val min = minOf(target.selectionStart, target.selectionEnd).coerceIn(0, cell.text.length)
                val max = maxOf(target.selectionStart, target.selectionEnd).coerceIn(0, cell.text.length)
                if (min == max) {
                    predicateForEmpty()
                    syncActiveFormattingFromTarget()
                    return
                }
                pushUndoSnapshot(currentBlocks)
                val updatedSpans = RichTextSpanEngine.applyStyleToRange(
                    textLength = cell.text.length,
                    existingSpans = cell.spans,
                    rangeStart = min,
                    rangeEnd = max,
                    transform = transform
                )
                val newRows = table.rows.mapIndexed { r, row ->
                    if (r != target.rowIndex) row else row.mapIndexed { c, cData ->
                        if (c != target.colIndex) cData else cData.copy(spans = updatedSpans)
                    }
                }
                val updated = currentBlocks.toMutableList()
                updated[idx] = table.copy(rows = newRows)
                commitBlocksUpdate(updated, bumpVersion = false)
            }
        }
    }

    private fun insertBlockAfterFocused(block: DocumentBlock) {
        val currentBlocks = _uiState.value.blocks
        pushUndoSnapshot(currentBlocks)
        val insertIdx = resolveInsertIndex(currentBlocks)
        val trailingPara = DocumentBlock.Paragraph()
        val updated = currentBlocks.toMutableList()
        updated.add(insertIdx, block)
        updated.add(insertIdx + 1, trailingPara)
        focusedTarget = FocusedTarget.Paragraph(trailingPara.id, 0, 0)
        commitBlocksUpdate(updated, bumpVersion = true, focusCmd = FocusCommand(trailingPara.id, 0))
    }

    private fun resolveInsertIndex(blocks: List<DocumentBlock>): Int {
        val targetId = when (val t = focusedTarget) {
            is FocusedTarget.Paragraph -> t.blockId
            is FocusedTarget.TableCell -> t.blockId
            null -> null
        } ?: return blocks.size
        val idx = blocks.indexOfFirst { it.id == targetId }
        return if (idx >= 0) idx + 1 else blocks.size
    }

    private fun syncActiveFormattingFromTarget() {
        val blocks = _uiState.value.blocks
        val target = focusedTarget
        when (target) {
            is FocusedTarget.Paragraph -> {
                val para = blocks.firstOrNull { it.id == target.blockId } as? DocumentBlock.Paragraph ?: return
                val min = minOf(target.selectionStart, target.selectionEnd)
                val max = maxOf(target.selectionStart, target.selectionEnd)
                if (min == max) {
                    val posStyle = RichTextSpanEngine.styleAtPosition(
                        spans = para.spans,
                        pos = min,
                        fallbackFontSizePt = RichTextSpanEngine.baseFontSizeForType(para.type),
                        fallbackBold = RichTextSpanEngine.baseBoldForType(para.type)
                    )
                    if (para.text.isNotEmpty() && min > 0) {
                        typingStyle = posStyle
                    }
                }
                val active = ActiveFormatting(
                    fontFamily = typingStyle.fontFamily,
                    fontSizePt = typingStyle.fontSizePt,
                    isBold = typingStyle.bold,
                    isItalic = typingStyle.italic,
                    isUnderline = typingStyle.underline,
                    isStrike = typingStyle.strike,
                    alignment = para.alignment,
                    isBulletList = para.type == ParagraphType.BULLET,
                    isNumberList = para.type == ParagraphType.NUMBERED,
                    textColor = typingStyle.textColorHex,
                    highlightColor = typingStyle.highlightHex ?: "#FEF08A"
                )
                _uiState.update { it.copy(activeFormatting = active) }
            }
            is FocusedTarget.TableCell -> {
                val table = blocks.firstOrNull { it.id == target.blockId } as? DocumentBlock.Table ?: return
                val cell = table.rows.getOrNull(target.rowIndex)?.getOrNull(target.colIndex) ?: return
                val min = minOf(target.selectionStart, target.selectionEnd)
                val max = maxOf(target.selectionStart, target.selectionEnd)
                if (min == max && cell.text.isNotEmpty() && min > 0) {
                    typingStyle = RichTextSpanEngine.styleAtPosition(
                        spans = cell.spans,
                        pos = min,
                        fallbackFontSizePt = 13,
                        fallbackBold = cell.isHeader
                    )
                }
                val active = ActiveFormatting(
                    fontFamily = typingStyle.fontFamily,
                    fontSizePt = typingStyle.fontSizePt,
                    isBold = typingStyle.bold,
                    isItalic = typingStyle.italic,
                    isUnderline = typingStyle.underline,
                    isStrike = typingStyle.strike,
                    alignment = cell.alignment,
                    isBulletList = false,
                    isNumberList = false,
                    textColor = typingStyle.textColorHex,
                    highlightColor = typingStyle.highlightHex ?: "#FEF08A"
                )
                _uiState.update { it.copy(activeFormatting = active) }
            }
            null -> {
                _uiState.update {
                    it.copy(
                        activeFormatting = it.activeFormatting.copy(
                            fontFamily = typingStyle.fontFamily,
                            fontSizePt = typingStyle.fontSizePt,
                            isBold = typingStyle.bold,
                            isItalic = typingStyle.italic,
                            isUnderline = typingStyle.underline,
                            isStrike = typingStyle.strike
                        )
                    )
                }
            }
        }
    }

    private fun commitBlocksUpdate(
        updatedBlocks: List<DocumentBlock>,
        bumpVersion: Boolean,
        focusCmd: FocusCommand? = null,
        clearRedo: Boolean = true
    ) {
        if (clearRedo) redoStack.clear()
        val (words, chars) = RichTextSpanEngine.countStats(updatedBlocks)
        _uiState.update { state ->
            state.copy(
                blocks = updatedBlocks,
                documentVersion = if (bumpVersion) state.documentVersion + 1 else state.documentVersion,
                focusCommand = focusCmd ?: state.focusCommand,
                wordCount = words,
                charCount = chars,
                saveStatus = SaveStatus.SAVING,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        syncActiveFormattingFromTarget()
        scheduleAutoSave(updatedBlocks)
    }

    private fun pushUndoSnapshot(snapshot: List<DocumentBlock>) {
        if (undoStack.size >= 40) undoStack.removeFirst()
        undoStack.addLast(snapshot)
    }

    private fun maybePushTypingUndo(snapshot: List<DocumentBlock>) {
        val now = System.currentTimeMillis()
        if (now - lastTypingUndoTime > 1200L) {
            pushUndoSnapshot(snapshot)
        }
        lastTypingUndoTime = now
    }

    private fun scheduleAutoSave(blocks: List<DocumentBlock>) {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(600)
            repository.saveDocument(_uiState.value.docTitle, blocks)
            _uiState.update { it.copy(saveStatus = SaveStatus.SAVED) }
        }
    }

    private fun persistLayout() {
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveLayoutSettings(
                pageSize = state.pageSize,
                marginSize = state.marginSize,
                lineSpacing = state.lineSpacing,
                printLayout = state.printLayout,
                zoomPercent = state.zoomPercent
            )
        }
    }
}
