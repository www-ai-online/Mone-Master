package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.CustomFontEntity
import com.example.data.DocuCraftRepository
import com.example.data.DocumentEntity
import com.example.data.FontUploadResult
import com.example.io.DocxExporter
import com.example.io.DocxImporter
import com.example.io.HtmlAndPrintExporter
import com.example.model.BlockAlignment
import com.example.model.BuiltInFonts
import com.example.model.DocumentBlock
import com.example.model.DocumentContent
import com.example.model.DocumentJsonCodec
import com.example.model.DocumentPageConfig
import com.example.model.FontOption
import com.example.model.GutterPosition
import com.example.model.InlineStyle
import com.example.model.MarginPreset
import com.example.model.PageMarginsMm
import com.example.model.PageOrientation
import com.example.model.PageSize
import com.example.model.ParagraphKind
import com.example.model.SpanEngine
import com.example.model.TableCell
import com.example.model.ViewMode
import com.example.model.loadComposeFontFamily
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class RibbonTab(val label: String) {
    HOME("Home"),
    INSERT("Insert"),
    LAYOUT("Layout")
}

enum class SaveStatus {
    SAVED,
    SAVING,
    UNSAVED
}

@Immutable
data class DocumentStats(
    val wordCount: Int = 0,
    val charCount: Int = 0,
    val charCountNoSpaces: Int = 0,
    val pageCount: Int = 1
)

private data class EditorSnapshot(
    val title: String,
    val content: DocumentContent,
    val activeBlockId: String,
    val selection: TextRange
)

data class EditorUiState(
    val isLoading: Boolean = true,
    val documentId: String = "",
    val title: String = "Untitled Document",
    val createdAt: Long = System.currentTimeMillis(),
    val content: DocumentContent = DocumentContent(),
    val activeBlockId: String = "",
    val selections: Map<String, TextRange> = emptyMap(),
    val compositions: Map<String, TextRange?> = emptyMap(),
    val activeTypingStyle: InlineStyle = InlineStyle(fontId = BuiltInFonts.DEFAULT_FONT_ID),
    val activeTab: RibbonTab = RibbonTab.HOME,
    val saveStatus: SaveStatus = SaveStatus.SAVED,
    val lastSavedAt: Long = System.currentTimeMillis(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val stats: DocumentStats = DocumentStats(),
    val statusBanner: String? = null,
    val isErrorBanner: Boolean = false,
    val fontUploadMessage: String? = null,
    val isFontUploadError: Boolean = false
)

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val repository = DocuCraftRepository(
        context = application,
        documentDao = database.documentDao(),
        customFontDao = database.customFontDao()
    )

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    val savedDocuments: StateFlow<List<DocumentEntity>> = repository.allDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _loadedCustomFontFamilies = MutableStateFlow<Map<String, FontFamily>>(emptyMap())

    val customFonts: StateFlow<List<FontOption>> = repository.allCustomFonts
        .combine(_loadedCustomFontFamilies) { entities, _ ->
            entities.map { e ->
                FontOption(
                    id = e.id,
                    displayName = e.displayName,
                    cssFamily = "'${e.displayName}', sans-serif",
                    docxName = e.displayName,
                    isCustomFm = true,
                    format = e.format,
                    sizeBytes = e.sizeBytes,
                    filePath = e.filePath
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var customFontEntities: List<CustomFontEntity> = emptyList()
    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()
    private var lastUndoPushTime = 0L
    private var lastUndoBlockId: String? = null
    private var autoSaveJob: Job? = null
    private var bannerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.allCustomFonts.collect { entities ->
                customFontEntities = entities
                val map = withContext(Dispatchers.IO) {
                    entities.mapNotNull { entity ->
                        loadComposeFontFamily(entity.filePath)?.let { entity.id to it }
                    }.toMap()
                }
                _loadedCustomFontFamilies.value = map
            }
        }
        viewModelScope.launch {
            val initial = repository.getOrCreateInitialDocument()
            loadEntityIntoEditor(initial)
        }
    }

    fun resolveFontFamily(fontId: String): FontFamily {
        return _loadedCustomFontFamilies.value[fontId] ?: BuiltInFonts.composeFamily(fontId)
    }

    fun resolveFontOption(fontId: String): FontOption {
        return customFonts.value.firstOrNull { it.id == fontId }
            ?: BuiltInFonts.options.firstOrNull { it.id == fontId }
            ?: BuiltInFonts.options.first()
    }

    fun allFontOptions(): List<FontOption> = BuiltInFonts.options + customFonts.value

    fun selectRibbonTab(tab: RibbonTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null, isErrorBanner = false) }
    }

    fun clearFontUploadMessage() {
        _uiState.update { it.copy(fontUploadMessage = null, isFontUploadError = false) }
    }

    private fun showBanner(message: String, isError: Boolean = false) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBanner = message, isErrorBanner = isError) }
        bannerJob = viewModelScope.launch {
            delay(3200)
            _uiState.update { it.copy(statusBanner = null, isErrorBanner = false) }
        }
    }

    private fun loadEntityIntoEditor(entity: DocumentEntity) {
        val decoded = DocumentJsonCodec.decode(entity.contentJson)
        val firstPara = decoded.blocks.filterIsInstance<DocumentBlock.ParagraphBlock>().firstOrNull()
        val activeId = firstPara?.id ?: decoded.blocks.firstOrNull()?.id.orEmpty()
        undoStack.clear()
        redoStack.clear()
        _uiState.value = EditorUiState(
            isLoading = false,
            documentId = entity.id,
            title = entity.title,
            createdAt = entity.createdAt,
            content = decoded,
            activeBlockId = activeId,
            selections = if (activeId.isNotEmpty()) mapOf(activeId to TextRange(0)) else emptyMap(),
            activeTypingStyle = firstPara?.let {
                SpanEngine.styleAt(it.spans, 0, it.text.length)
            } ?: InlineStyle(fontId = BuiltInFonts.DEFAULT_FONT_ID),
            saveStatus = SaveStatus.SAVED,
            lastSavedAt = entity.updatedAt,
            stats = computeStats(decoded)
        )
    }

    fun createNewDocument() {
        viewModelScope.launch {
            persistCurrentImmediately()
            val entity = repository.createNewDocument()
            loadEntityIntoEditor(entity)
            showBanner("Created new document")
        }
    }

    fun openSavedDocument(docId: String) {
        viewModelScope.launch {
            persistCurrentImmediately()
            val entity = repository.getDocumentById(docId) ?: return@launch
            repository.setLastActiveDocId(entity.id)
            loadEntityIntoEditor(entity)
        }
    }

    fun deleteSavedDocument(docId: String) {
        viewModelScope.launch {
            repository.deleteDocument(docId)
            if (_uiState.value.documentId == docId) {
                val next = repository.getOrCreateInitialDocument()
                loadEntityIntoEditor(next)
            }
        }
    }

    fun updateTitle(newTitle: String) {
        _uiState.update {
            it.copy(
                title = newTitle,
                saveStatus = SaveStatus.UNSAVED
            )
        }
        scheduleAutoSave()
    }

    fun focusBlock(blockId: String) {
        val state = _uiState.value
        val block = state.content.blocks.firstOrNull { it.id == blockId } as? DocumentBlock.ParagraphBlock
        val sel = state.selections[blockId] ?: TextRange(block?.text?.length ?: 0)
        val styleAtCursor = block?.let { SpanEngine.styleAt(it.spans, sel.start, it.text.length) }
            ?: state.activeTypingStyle
        _uiState.update {
            it.copy(
                activeBlockId = blockId,
                activeTypingStyle = styleAtCursor
            )
        }
    }

    fun onParagraphValueChange(
        blockId: String,
        newText: String,
        newSelection: TextRange,
        newComposition: TextRange?
    ) {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == blockId }
        if (idx < 0) return
        val oldBlock = state.content.blocks[idx] as? DocumentBlock.ParagraphBlock ?: return

        // Selection / composition change only
        if (newText == oldBlock.text) {
            val styleAtCursor = if (newSelection.collapsed) {
                SpanEngine.styleAt(oldBlock.spans, newSelection.start, oldBlock.text.length)
            } else {
                SpanEngine.styleAt(oldBlock.spans, newSelection.min + 1, oldBlock.text.length)
            }
            _uiState.update {
                it.copy(
                    activeBlockId = blockId,
                    selections = it.selections + (blockId to newSelection),
                    compositions = it.compositions + (blockId to newComposition),
                    activeTypingStyle = styleAtCursor
                )
            }
            return
        }

        val now = System.currentTimeMillis()
        val shouldCoalesce = (lastUndoBlockId == blockId && (now - lastUndoPushTime) < 650L && !newText.contains('\n'))
        if (!shouldCoalesce) {
            pushUndoSnapshot(state)
        }
        lastUndoPushTime = now
        lastUndoBlockId = blockId

        // Compute prefix/suffix diff
        val oldText = oldBlock.text
        var prefixLen = 0
        val minLen = minOf(oldText.length, newText.length)
        while (prefixLen < minLen && oldText[prefixLen] == newText[prefixLen]) {
            prefixLen++
        }
        var suffixLen = 0
        while (
            suffixLen < (oldText.length - prefixLen) &&
            suffixLen < (newText.length - prefixLen) &&
            oldText[oldText.length - 1 - suffixLen] == newText[newText.length - 1 - suffixLen]
        ) {
            suffixLen++
        }
        val insertedStr = newText.substring(prefixLen, newText.length - suffixLen)

        // Handle Enter / newlines by splitting into ParagraphBlocks
        if (insertedStr.contains('\n')) {
            val cleanNewText = newText
            val parts = cleanNewText.split('\n')
            if (parts.size == 2 && oldBlock.text.isEmpty() &&
                (oldBlock.kind == ParagraphKind.BULLET || oldBlock.kind == ParagraphKind.NUMBERED)
            ) {
                // Pressing Enter on an empty list item exits list mode like Microsoft Word
                val updatedBlocks = state.content.blocks.toMutableList()
                updatedBlocks[idx] = oldBlock.copy(kind = ParagraphKind.NORMAL, text = "", spans = emptyList())
                val newContent = state.content.copy(blocks = updatedBlocks)
                applyContentUpdate(newContent, blockId, TextRange(0), null)
                return
            }

            // First adjust spans on full single-string before splitting at newline positions
            val adjustedSpans = SpanEngine.adjustSpansForTextEdit(
                spans = oldBlock.spans,
                oldLength = oldText.length,
                prefixLen = prefixLen,
                suffixLen = suffixLen,
                insertedLen = insertedStr.length,
                typingStyle = state.activeTypingStyle
            )
            val tempBlock = oldBlock.copy(text = cleanNewText, spans = adjustedSpans)
            val newParagraphs = mutableListOf<DocumentBlock.ParagraphBlock>()
            var remainder = tempBlock
            while (true) {
                val nlIdx = remainder.text.indexOf('\n')
                if (nlIdx < 0) {
                    newParagraphs.add(remainder)
                    break
                }
                val (left, rightWithNl) = SpanEngine.splitParagraphAt(remainder, nlIdx)
                // Remove leading '\n' from rightWithNl
                val rightSpans = SpanEngine.adjustSpansForTextEdit(
                    spans = rightWithNl.spans,
                    oldLength = rightWithNl.text.length,
                    prefixLen = 0,
                    suffixLen = (rightWithNl.text.length - 1).coerceAtLeast(0),
                    insertedLen = 0,
                    typingStyle = InlineStyle()
                )
                val rightClean = rightWithNl.copy(
                    text = rightWithNl.text.drop(1),
                    spans = rightSpans
                )
                newParagraphs.add(left)
                remainder = rightClean
            }

            val updatedBlocks = state.content.blocks.toMutableList()
            updatedBlocks.removeAt(idx)
            updatedBlocks.addAll(idx, newParagraphs)
            val focusTarget = newParagraphs.last()
            val newContent = state.content.copy(blocks = updatedBlocks)
            applyContentUpdate(newContent, focusTarget.id, TextRange(0), null)
            return
        }

        val updatedSpans = SpanEngine.adjustSpansForTextEdit(
            spans = oldBlock.spans,
            oldLength = oldText.length,
            prefixLen = prefixLen,
            suffixLen = suffixLen,
            insertedLen = insertedStr.length,
            typingStyle = state.activeTypingStyle
        )
        val updatedBlock = oldBlock.copy(text = newText, spans = updatedSpans)
        val updatedBlocks = state.content.blocks.toMutableList().apply { set(idx, updatedBlock) }
        val newContent = state.content.copy(blocks = updatedBlocks)
        applyContentUpdate(newContent, blockId, newSelection, newComposition)
    }

    fun handleBackspaceAtStart(blockId: String) {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == blockId }
        if (idx < 0) return
        val block = state.content.blocks[idx] as? DocumentBlock.ParagraphBlock ?: return

        pushUndoSnapshot(state)
        if (block.kind != ParagraphKind.NORMAL) {
            val updated = block.copy(kind = ParagraphKind.NORMAL)
            val blocks = state.content.blocks.toMutableList().apply { set(idx, updated) }
            applyContentUpdate(state.content.copy(blocks = blocks), blockId, TextRange(0), null)
            return
        }
        if (idx == 0) return

        val prev = state.content.blocks[idx - 1]
        val blocks = state.content.blocks.toMutableList()
        when (prev) {
            is DocumentBlock.ParagraphBlock -> {
                val mergeCursor = prev.text.length
                val merged = SpanEngine.mergeParagraphs(prev, block)
                blocks[idx - 1] = merged
                blocks.removeAt(idx)
                applyContentUpdate(state.content.copy(blocks = blocks), merged.id, TextRange(mergeCursor), null)
            }
            is DocumentBlock.HorizontalRuleBlock, is DocumentBlock.PageBreakBlock, is DocumentBlock.ImageBlock -> {
                blocks.removeAt(idx - 1)
                applyContentUpdate(state.content.copy(blocks = blocks), blockId, TextRange(0), null)
            }
            is DocumentBlock.TableBlock -> {
                if (block.text.isEmpty() && blocks.size > 1) {
                    blocks.removeAt(idx)
                    applyContentUpdate(state.content.copy(blocks = blocks), prev.id, TextRange(0), null)
                }
            }
                else -> {}
        }
    }

    // --- Formatting Actions (Preserve selection & never jump cursor!) ---

    fun toggleBold() = applyInlineTransform(
        transform = { st, currentActive ->
            val target = !(st.bold ?: currentActive)
            st.copy(bold = target)
        },
        activeFlag = { it.bold == true }
    )

    fun toggleItalic() = applyInlineTransform(
        transform = { st, currentActive ->
            val target = !(st.italic ?: currentActive)
            st.copy(italic = target)
        },
        activeFlag = { it.italic == true }
    )

    fun toggleUnderline() = applyInlineTransform(
        transform = { st, currentActive ->
            val target = !(st.underline ?: currentActive)
            st.copy(underline = target)
        },
        activeFlag = { it.underline == true }
    )

    fun toggleStrikethrough() = applyInlineTransform(
        transform = { st, currentActive ->
            val target = !(st.strikethrough ?: currentActive)
            st.copy(strikethrough = target)
        },
        activeFlag = { it.strikethrough == true }
    )

    fun toggleSubscript() = applyInlineTransform(
        transform = { st, currentActive ->
            val target = !(st.subscript ?: currentActive)
            st.copy(
                subscript = target,
                superscript = if (target) false else st.superscript
            )
        },
        activeFlag = { it.subscript == true }
    )

    fun toggleSuperscript() = applyInlineTransform(
        transform = { st, currentActive ->
            val target = !(st.superscript ?: currentActive)
            st.copy(
                superscript = target,
                subscript = if (target) false else st.subscript
            )
        },
        activeFlag = { it.superscript == true }
    )

    fun applyFontFamily(fontId: String) {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == state.activeBlockId }
        val newTyping = state.activeTypingStyle.copy(fontId = fontId)
        if (idx < 0) {
            _uiState.update { it.copy(activeTypingStyle = newTyping) }
            return
        }
        val block = state.content.blocks[idx] as? DocumentBlock.ParagraphBlock
        if (block == null) {
            _uiState.update { it.copy(activeTypingStyle = newTyping) }
            return
        }
        val sel = state.selections[block.id] ?: TextRange(block.text.length)
        if (!sel.collapsed) {
            pushUndoSnapshot(state)
            val newSpans = SpanEngine.applyStyleToRange(
                spans = block.spans,
                textLength = block.text.length,
                rangeStart = sel.min,
                rangeEnd = sel.max
            ) { it.copy(fontId = fontId) }
            val updated = block.copy(spans = newSpans)
            val blocks = state.content.blocks.toMutableList().apply { set(idx, updated) }
            applyContentUpdate(
                newContent = state.content.copy(blocks = blocks),
                focusId = block.id,
                selection = sel,
                composition = null,
                overrideTypingStyle = newTyping
            )
        } else {
            // If paragraph has no spans and is short/empty or user wants typing style, update typing style
            _uiState.update { it.copy(activeTypingStyle = newTyping) }
        }
    }

    fun applyFontSize(sizeSp: Float) {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == state.activeBlockId }
        val newTyping = state.activeTypingStyle.copy(fontSizeSp = sizeSp)
        if (idx < 0) {
            _uiState.update { it.copy(activeTypingStyle = newTyping) }
            return
        }
        val block = state.content.blocks[idx] as? DocumentBlock.ParagraphBlock ?: return
        val sel = state.selections[block.id] ?: TextRange(block.text.length)
        if (!sel.collapsed) {
            pushUndoSnapshot(state)
            val newSpans = SpanEngine.applyStyleToRange(
                spans = block.spans,
                textLength = block.text.length,
                rangeStart = sel.min,
                rangeEnd = sel.max
            ) { it.copy(fontSizeSp = sizeSp) }
            val updated = block.copy(spans = newSpans)
            val blocks = state.content.blocks.toMutableList().apply { set(idx, updated) }
            applyContentUpdate(
                newContent = state.content.copy(blocks = blocks),
                focusId = block.id,
                selection = sel,
                composition = null,
                overrideTypingStyle = newTyping
            )
        } else {
            _uiState.update { it.copy(activeTypingStyle = newTyping) }
        }
    }

    fun applyTextColor(colorHex: Long?) {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == state.activeBlockId }
        val newTyping = state.activeTypingStyle.copy(textColorHex = colorHex)
        if (idx < 0) {
            _uiState.update { it.copy(activeTypingStyle = newTyping) }
            return
        }
        val block = state.content.blocks[idx] as? DocumentBlock.ParagraphBlock ?: return
        val sel = state.selections[block.id] ?: TextRange(block.text.length)
        if (!sel.collapsed) {
            pushUndoSnapshot(state)
            val newSpans = SpanEngine.applyStyleToRange(
                spans = block.spans,
                textLength = block.text.length,
                rangeStart = sel.min,
                rangeEnd = sel.max
            ) { it.copy(textColorHex = colorHex) }
            val updated = block.copy(spans = newSpans)
            val blocks = state.content.blocks.toMutableList().apply { set(idx, updated) }
            applyContentUpdate(
                newContent = state.content.copy(blocks = blocks),
                focusId = block.id,
                selection = sel,
                composition = null,
                overrideTypingStyle = newTyping
            )
        } else {
            _uiState.update { it.copy(activeTypingStyle = newTyping) }
        }
    }

    fun applyHighlightColor(colorHex: Long?) {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == state.activeBlockId }
        val newTyping = state.activeTypingStyle.copy(highlightColorHex = colorHex)
        if (idx < 0) {
            _uiState.update { it.copy(activeTypingStyle = newTyping) }
            return
        }
        val block = state.content.blocks[idx] as? DocumentBlock.ParagraphBlock ?: return
        val sel = state.selections[block.id] ?: TextRange(block.text.length)
        if (!sel.collapsed) {
            pushUndoSnapshot(state)
            val newSpans = SpanEngine.applyStyleToRange(
                spans = block.spans,
                textLength = block.text.length,
                rangeStart = sel.min,
                rangeEnd = sel.max
            ) { it.copy(highlightColorHex = colorHex) }
            val updated = block.copy(spans = newSpans)
            val blocks = state.content.blocks.toMutableList().apply { set(idx, updated) }
            applyContentUpdate(
                newContent = state.content.copy(blocks = blocks),
                focusId = block.id,
                selection = sel,
                composition = null,
                overrideTypingStyle = newTyping
            )
        } else {
            _uiState.update { it.copy(activeTypingStyle = newTyping) }
        }
    }

    fun clearFormatting() {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == state.activeBlockId }
        val cleanStyle = InlineStyle(fontId = BuiltInFonts.DEFAULT_FONT_ID)
        if (idx < 0) {
            _uiState.update { it.copy(activeTypingStyle = cleanStyle) }
            return
        }
        val block = state.content.blocks[idx] as? DocumentBlock.ParagraphBlock ?: return
        val sel = state.selections[block.id] ?: TextRange(block.text.length)
        pushUndoSnapshot(state)
        val newSpans = if (!sel.collapsed) {
            SpanEngine.applyStyleToRange(block.spans, block.text.length, sel.min, sel.max) { InlineStyle() }
        } else {
            emptyList()
        }
        val updated = block.copy(kind = ParagraphKind.NORMAL, spans = newSpans)
        val blocks = state.content.blocks.toMutableList().apply { set(idx, updated) }
        applyContentUpdate(
            newContent = state.content.copy(blocks = blocks),
            focusId = block.id,
            selection = sel,
            composition = null,
            overrideTypingStyle = cleanStyle
        )
    }

    private fun applyInlineTransform(
        transform: (InlineStyle, Boolean) -> InlineStyle,
        activeFlag: (InlineStyle) -> Boolean
    ) {
        val state = _uiState.value
        val currentFlag = activeFlag(state.activeTypingStyle)
        val newTyping = transform(state.activeTypingStyle, currentFlag)
        val idx = state.content.blocks.indexOfFirst { it.id == state.activeBlockId }
        if (idx < 0) {
            _uiState.update { it.copy(activeTypingStyle = newTyping) }
            return
        }
        val block = state.content.blocks[idx] as? DocumentBlock.ParagraphBlock ?: return
        val sel = state.selections[block.id] ?: TextRange(block.text.length)
        if (!sel.collapsed) {
            pushUndoSnapshot(state)
            val newSpans = SpanEngine.applyStyleToRange(
                spans = block.spans,
                textLength = block.text.length,
                rangeStart = sel.min,
                rangeEnd = sel.max
            ) { spanStyle -> transform(spanStyle, currentFlag) }
            val updated = block.copy(spans = newSpans)
            val blocks = state.content.blocks.toMutableList().apply { set(idx, updated) }
            applyContentUpdate(
                newContent = state.content.copy(blocks = blocks),
                focusId = block.id,
                selection = sel,
                composition = null,
                overrideTypingStyle = newTyping
            )
        } else {
            _uiState.update { it.copy(activeTypingStyle = newTyping) }
        }
    }

    fun setParagraphKind(kind: ParagraphKind) {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == state.activeBlockId }
        if (idx < 0) return
        val block = state.content.blocks[idx] as? DocumentBlock.ParagraphBlock ?: return
        val targetKind = if (block.kind == kind && (kind == ParagraphKind.BULLET || kind == ParagraphKind.NUMBERED)) {
            ParagraphKind.NORMAL
        } else {
            kind
        }
        pushUndoSnapshot(state)
        val updated = block.copy(kind = targetKind)
        val blocks = state.content.blocks.toMutableList().apply { set(idx, updated) }
        val sel = state.selections[block.id] ?: TextRange(block.text.length)
        applyContentUpdate(state.content.copy(blocks = blocks), block.id, sel, null)
    }

    fun setBlockAlignment(alignment: BlockAlignment) {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == state.activeBlockId }
        if (idx < 0) return
        val block = state.content.blocks[idx] as? DocumentBlock.ParagraphBlock ?: return
        pushUndoSnapshot(state)
        val updated = block.copy(alignment = alignment)
        val blocks = state.content.blocks.toMutableList().apply { set(idx, updated) }
        val sel = state.selections[block.id] ?: TextRange(block.text.length)
        applyContentUpdate(state.content.copy(blocks = blocks), block.id, sel, null)
    }

    fun setLineSpacing(spacing: Float) {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == state.activeBlockId }
        if (idx < 0) return
        val block = state.content.blocks[idx] as? DocumentBlock.ParagraphBlock ?: return
        pushUndoSnapshot(state)
        val updated = block.copy(lineSpacing = spacing)
        val blocks = state.content.blocks.toMutableList().apply { set(idx, updated) }
        val sel = state.selections[block.id] ?: TextRange(block.text.length)
        applyContentUpdate(state.content.copy(blocks = blocks), block.id, sel, null)
    }

    // --- Insert Objects ---

    fun insertTable(rows: Int, cols: Int) {
        val state = _uiState.value
        pushUndoSnapshot(state)
        val rCount = rows.coerceIn(1, 10)
        val cCount = cols.coerceIn(1, 8)
        val tableRows = List(rCount) { r ->
            List(cCount) { c ->
                TableCell(
                    text = if (r == 0) "Header ${c + 1}" else "",
                    bold = r == 0,
                    backgroundColorHex = if (r == 0) 0xFFEFF6FFL else null
                )
            }
        }
        val tableBlock = DocumentBlock.TableBlock(rows = tableRows)
        val trailingPara = DocumentBlock.ParagraphBlock(text = "")
        val idx = state.content.blocks.indexOfFirst { it.id == state.activeBlockId }
        val insertAt = if (idx >= 0) idx + 1 else state.content.blocks.size
        val blocks = state.content.blocks.toMutableList()
        blocks.add(insertAt, tableBlock)
        if (insertAt + 1 >= blocks.size || blocks[insertAt + 1] !is DocumentBlock.ParagraphBlock) {
            blocks.add(insertAt + 1, trailingPara)
        }
        applyContentUpdate(state.content.copy(blocks = blocks), trailingPara.id, TextRange(0), null)
    }

    fun updateTableCell(tableId: String, rowIdx: Int, colIdx: Int, newText: String) {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == tableId }
        if (idx < 0) return
        val table = state.content.blocks[idx] as? DocumentBlock.TableBlock ?: return
        val newRows = table.rows.mapIndexed { r, row ->
            if (r != rowIdx) row else row.mapIndexed { c, cell ->
                if (c != colIdx) cell else cell.copy(text = newText)
            }
        }
        val blocks = state.content.blocks.toMutableList().apply { set(idx, table.copy(rows = newRows)) }
        applyContentUpdate(state.content.copy(blocks = blocks), state.activeBlockId, TextRange(0), null)
    }

    fun addTableRow(tableId: String) {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == tableId }
        if (idx < 0) return
        val table = state.content.blocks[idx] as? DocumentBlock.TableBlock ?: return
        pushUndoSnapshot(state)
        val cols = table.rows.firstOrNull()?.size ?: 2
        val newRow = List(cols) { TableCell(text = "") }
        val blocks = state.content.blocks.toMutableList().apply { set(idx, table.copy(rows = table.rows + listOf(newRow))) }
        applyContentUpdate(state.content.copy(blocks = blocks), state.activeBlockId, TextRange(0), null)
    }

    fun addTableColumn(tableId: String) {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == tableId }
        if (idx < 0) return
        val table = state.content.blocks[idx] as? DocumentBlock.TableBlock ?: return
        if ((table.rows.firstOrNull()?.size ?: 0) >= 8) return
        pushUndoSnapshot(state)
        val newRows = table.rows.mapIndexed { r, row ->
            row + TableCell(
                text = if (r == 0) "Header ${row.size + 1}" else "",
                bold = r == 0,
                backgroundColorHex = if (r == 0) 0xFFEFF6FFL else null
            )
        }
        val blocks = state.content.blocks.toMutableList().apply { set(idx, table.copy(rows = newRows)) }
        applyContentUpdate(state.content.copy(blocks = blocks), state.activeBlockId, TextRange(0), null)
    }

    fun deleteBlock(blockId: String) {
        val state = _uiState.value
        if (state.content.blocks.size <= 1) return
        pushUndoSnapshot(state)
        val blocks = state.content.blocks.filterNot { it.id == blockId }.ifEmpty {
            listOf(DocumentBlock.ParagraphBlock())
        }
        val focusId = blocks.filterIsInstance<DocumentBlock.ParagraphBlock>().firstOrNull()?.id ?: blocks.first().id
        applyContentUpdate(state.content.copy(blocks = blocks), focusId, TextRange(0), null)
    }

    fun insertHorizontalRule() {
        insertStructuralBlock(DocumentBlock.HorizontalRuleBlock())
    }

    fun insertPageBreak() {
        insertStructuralBlock(DocumentBlock.PageBreakBlock())
    }

    fun insertQuote() {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == state.activeBlockId }
        val activePara = if (idx >= 0) state.content.blocks[idx] as? DocumentBlock.ParagraphBlock else null
        if (activePara != null && activePara.text.isBlank()) {
            setParagraphKind(ParagraphKind.QUOTE)
        } else {
            pushUndoSnapshot(state)
            val quoteBlock = DocumentBlock.ParagraphBlock(
                kind = ParagraphKind.QUOTE,
                text = "Quote text..."
            )
            val insertAt = if (idx >= 0) idx + 1 else state.content.blocks.size
            val blocks = state.content.blocks.toMutableList()
            blocks.add(insertAt, quoteBlock)
            applyContentUpdate(
                newContent = state.content.copy(blocks = blocks),
                focusId = quoteBlock.id,
                selection = TextRange(0, quoteBlock.text.length),
                composition = null
            )
        }
    }

    fun selectedTextInActiveParagraph(): String {
        val state = _uiState.value
        val para = state.content.blocks.firstOrNull { it.id == state.activeBlockId } as? DocumentBlock.ParagraphBlock
            ?: return ""
        val sel = state.selections[para.id] ?: return ""
        if (sel.collapsed) return ""
        val s = sel.min.coerceIn(0, para.text.length)
        val e = sel.max.coerceIn(s, para.text.length)
        return para.text.substring(s, e)
    }

    fun insertLink(displayText: String, url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return
        val label = displayText.trim().ifEmpty { cleanUrl }
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == state.activeBlockId }
        val targetBlock = if (idx >= 0) state.content.blocks[idx] as? DocumentBlock.ParagraphBlock else null
        pushUndoSnapshot(state)
        if (targetBlock != null) {
            val sel = state.selections[targetBlock.id] ?: TextRange(targetBlock.text.length)
            val start = sel.min.coerceIn(0, targetBlock.text.length)
            val end = sel.max.coerceIn(start, targetBlock.text.length)
            val newText = targetBlock.text.substring(0, start) + label + targetBlock.text.substring(end)
            val linkStyle = state.activeTypingStyle.copy(
                linkUrl = cleanUrl,
                underline = true,
                textColorHex = 0xFF1D4ED8L
            )
            val newSpans = SpanEngine.adjustSpansForTextEdit(
                spans = targetBlock.spans,
                oldLength = targetBlock.text.length,
                prefixLen = start,
                suffixLen = targetBlock.text.length - end,
                insertedLen = label.length,
                typingStyle = linkStyle
            )
            val updated = targetBlock.copy(text = newText, spans = newSpans)
            val blocks = state.content.blocks.toMutableList().apply { set(idx, updated) }
            val cursor = start + label.length
            applyContentUpdate(
                newContent = state.content.copy(blocks = blocks),
                focusId = targetBlock.id,
                selection = TextRange(cursor),
                composition = null,
                overrideTypingStyle = state.activeTypingStyle.copy(linkUrl = null)
            )
        } else {
            val linkStyle = InlineStyle(
                fontId = BuiltInFonts.DEFAULT_FONT_ID,
                linkUrl = cleanUrl,
                underline = true,
                textColorHex = 0xFF1D4ED8L
            )
            val newBlock = DocumentBlock.ParagraphBlock(
                text = label,
                spans = listOf(com.example.model.FormatSpan(0, label.length, linkStyle))
            )
            val blocks = state.content.blocks + newBlock
            applyContentUpdate(
                newContent = state.content.copy(blocks = blocks),
                focusId = newBlock.id,
                selection = TextRange(label.length),
                composition = null
            )
        }
    }

    fun insertImageFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val app = getApplication<Application>()
                val destFile = withContext(Dispatchers.IO) {
                    val imagesDir = File(app.filesDir, "doc_images").apply { mkdirs() }
                    val bytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Unable to read selected image")
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    val maxDim = 1400
                    var sampleSize = 1
                    while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                        sampleSize *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                        ?: throw IllegalStateException("Unsupported image format")
                    val outFile = File(imagesDir, "img_${UUID.randomUUID()}.jpg")
                    FileOutputStream(outFile).use { fos ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos)
                    }
                    bitmap.recycle()
                    outFile
                }
                insertStructuralBlock(
                    DocumentBlock.ImageBlock(
                        filePath = destFile.absolutePath,
                        caption = "",
                        widthFraction = 0.85f
                    )
                )
                showBanner("Inserted image")
            } catch (e: Exception) {
                showBanner("Image insert failed: ${e.localizedMessage}", isError = true)
            }
        }
    }

    fun adjustImageWidth(blockId: String, deltaFraction: Float) {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == blockId }
        if (idx < 0) return
        val img = state.content.blocks[idx] as? DocumentBlock.ImageBlock ?: return
        val nextFrac = (img.widthFraction + deltaFraction).coerceIn(0.35f, 1.0f)
        val blocks = state.content.blocks.toMutableList().apply {
            set(idx, img.copy(widthFraction = nextFrac))
        }
        applyContentUpdate(
            state.content.copy(blocks = blocks),
            state.activeBlockId,
            state.selections[state.activeBlockId] ?: TextRange(0),
            null
        )
    }

    fun updateImageCaption(blockId: String, caption: String) {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == blockId }
        if (idx < 0) return
        val img = state.content.blocks[idx] as? DocumentBlock.ImageBlock ?: return
        val blocks = state.content.blocks.toMutableList().apply {
            set(idx, img.copy(caption = caption))
        }
        applyContentUpdate(
            state.content.copy(blocks = blocks),
            state.activeBlockId,
            state.selections[state.activeBlockId] ?: TextRange(0),
            null
        )
    }

    fun countMatches(query: String, matchCase: Boolean): Int {
        if (query.isEmpty()) return 0
        var total = 0
        for (block in _uiState.value.content.blocks) {
            when (block) {
                is DocumentBlock.ParagraphBlock -> total += countOccurrences(block.text, query, matchCase)
                is DocumentBlock.TableBlock -> {
                    for (row in block.rows) {
                        for (cell in row) {
                            total += countOccurrences(cell.text, query, matchCase)
                        }
                    }
                }
                else -> Unit
            }
        }
        return total
    }

    fun findAndReplaceAll(query: String, replacement: String, matchCase: Boolean): Int {
        if (query.isEmpty()) return 0
        val state = _uiState.value
        var totalReplaced = 0
        val newBlocks = state.content.blocks.map { block ->
            when (block) {
                is DocumentBlock.ParagraphBlock -> {
                    val ranges = findMatchRanges(block.text, query, matchCase)
                    if (ranges.isEmpty()) {
                        block
                    } else {
                        totalReplaced += ranges.size
                        var curText = block.text
                        var curSpans = block.spans
                        for (r in ranges.asReversed()) {
                            val prefixLen = r.first
                            val suffixLen = curText.length - (r.last + 1)
                            val styleAtMatch = SpanEngine.styleAt(curSpans, prefixLen + 1, curText.length)
                            curText = curText.substring(0, prefixLen) + replacement + curText.substring(r.last + 1)
                            curSpans = SpanEngine.adjustSpansForTextEdit(
                                spans = curSpans,
                                oldLength = prefixLen + (r.last - r.first + 1) + suffixLen,
                                prefixLen = prefixLen,
                                suffixLen = suffixLen,
                                insertedLen = replacement.length,
                                typingStyle = styleAtMatch
                            )
                        }
                        block.copy(text = curText, spans = curSpans)
                    }
                }
                is DocumentBlock.TableBlock -> {
                    var changed = false
                    val newRows = block.rows.map { row ->
                        row.map { cell ->
                            val ranges = findMatchRanges(cell.text, query, matchCase)
                            if (ranges.isEmpty()) {
                                cell
                            } else {
                                changed = true
                                totalReplaced += ranges.size
                                val sb = StringBuilder(cell.text)
                                for (r in ranges.asReversed()) {
                                    sb.replace(r.first, r.last + 1, replacement)
                                }
                                cell.copy(text = sb.toString())
                            }
                        }
                    }
                    if (changed) block.copy(rows = newRows) else block
                }
                else -> block
            }
        }
        if (totalReplaced > 0) {
            pushUndoSnapshot(state)
            val newContent = state.content.copy(blocks = newBlocks)
            val focusId = state.activeBlockId
            val focusPara = newBlocks.firstOrNull { it.id == focusId } as? DocumentBlock.ParagraphBlock
            val curSel = state.selections[focusId] ?: TextRange(0)
            val safeSel = if (focusPara != null) {
                TextRange(
                    curSel.start.coerceIn(0, focusPara.text.length),
                    curSel.end.coerceIn(0, focusPara.text.length)
                )
            } else {
                TextRange(0)
            }
            applyContentUpdate(newContent, focusId, safeSel, null)
            showBanner("Replaced $totalReplaced occurrence(s)")
        }
        return totalReplaced
    }

    private fun findMatchRanges(text: String, query: String, matchCase: Boolean): List<IntRange> {
        val out = mutableListOf<IntRange>()
        var idx = 0
        while (idx <= text.length - query.length) {
            val found = text.indexOf(query, startIndex = idx, ignoreCase = !matchCase)
            if (found < 0) break
            out.add(found until (found + query.length))
            idx = found + query.length
        }
        return out
    }

    private fun countOccurrences(text: String, query: String, matchCase: Boolean): Int {
        return findMatchRanges(text, query, matchCase).size
    }

    fun insertFormattedTextAtCursor(text: String, fontId: String? = null) {
        val state = _uiState.value
        val idx = state.content.blocks.indexOfFirst { it.id == state.activeBlockId }
        val targetBlock = if (idx >= 0) state.content.blocks[idx] as? DocumentBlock.ParagraphBlock else null
        pushUndoSnapshot(state)
        if (targetBlock != null) {
            val sel = state.selections[targetBlock.id] ?: TextRange(targetBlock.text.length)
            val insertAt = sel.min.coerceIn(0, targetBlock.text.length)
            val endAt = sel.max.coerceIn(insertAt, targetBlock.text.length)
            val newText = targetBlock.text.substring(0, insertAt) + text + targetBlock.text.substring(endAt)
            val style = state.activeTypingStyle.copy(fontId = fontId ?: state.activeTypingStyle.fontId)
            val newSpans = SpanEngine.adjustSpansForTextEdit(
                spans = targetBlock.spans,
                oldLength = targetBlock.text.length,
                prefixLen = insertAt,
                suffixLen = targetBlock.text.length - endAt,
                insertedLen = text.length,
                typingStyle = style
            )
            val updated = targetBlock.copy(text = newText, spans = newSpans)
            val blocks = state.content.blocks.toMutableList().apply { set(idx, updated) }
            val newCursor = insertAt + text.length
            applyContentUpdate(
                newContent = state.content.copy(blocks = blocks),
                focusId = targetBlock.id,
                selection = TextRange(newCursor),
                composition = null,
                overrideTypingStyle = style
            )
        } else {
            val style = InlineStyle(fontId = fontId ?: BuiltInFonts.DEFAULT_FONT_ID)
            val newBlock = DocumentBlock.ParagraphBlock(
                text = text,
                spans = if (text.isNotEmpty()) listOf(com.example.model.FormatSpan(0, text.length, style)) else emptyList()
            )
            val blocks = state.content.blocks + newBlock
            applyContentUpdate(
                newContent = state.content.copy(blocks = blocks),
                focusId = newBlock.id,
                selection = TextRange(text.length),
                composition = null,
                overrideTypingStyle = style
            )
        }
    }

    fun insertCurrentDate() {
        val dateStr = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(Date())
        insertFormattedTextAtCursor(dateStr)
    }

    private fun insertStructuralBlock(block: DocumentBlock) {
        val state = _uiState.value
        pushUndoSnapshot(state)
        val idx = state.content.blocks.indexOfFirst { it.id == state.activeBlockId }
        val insertAt = if (idx >= 0) idx + 1 else state.content.blocks.size
        val blocks = state.content.blocks.toMutableList()
        blocks.add(insertAt, block)
        val trailing = DocumentBlock.ParagraphBlock(text = "")
        if (insertAt + 1 >= blocks.size || blocks[insertAt + 1] !is DocumentBlock.ParagraphBlock) {
            blocks.add(insertAt + 1, trailing)
        }
        val focusBlock = blocks[insertAt + 1]
        applyContentUpdate(state.content.copy(blocks = blocks), focusBlock.id, TextRange(0), null)
    }

    // --- Layout & Page Setup Settings ---

    fun setPageSize(pageSize: PageSize) = updatePageConfig { it.copy(pageSize = pageSize) }
    fun setOrientation(orientation: PageOrientation) = updatePageConfig { it.copy(orientation = orientation) }
    fun setMarginPreset(preset: MarginPreset) = updatePageConfig {
        it.copy(marginPreset = preset, marginsMm = preset.marginsMm)
    }
    fun setViewMode(mode: ViewMode) = updatePageConfig { it.copy(viewMode = mode) }
    fun setZoomPercent(zoom: Int) = updatePageConfig { it.copy(zoomPercent = zoom.coerceIn(70, 150)) }
    fun setShowHeaderFooter(show: Boolean) = updatePageConfig { it.copy(showHeaderFooter = show) }
    fun updateHeaderText(text: String) = updatePageConfig { it.copy(headerText = text) }
    fun updateFooterText(text: String) = updatePageConfig { it.copy(footerText = text) }
    fun applyPageConfig(config: DocumentPageConfig) = updatePageConfig { config }

    private fun updatePageConfig(transform: (DocumentPageConfig) -> DocumentPageConfig) {
        val state = _uiState.value
        val newContent = state.content.copy(pageConfig = transform(state.content.pageConfig))
        applyContentUpdate(newContent, state.activeBlockId, state.selections[state.activeBlockId] ?: TextRange(0), null)
    }

    // --- Undo / Redo ---

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        val cur = _uiState.value
        redoStack.addLast(
            EditorSnapshot(
                title = cur.title,
                content = cur.content,
                activeBlockId = cur.activeBlockId,
                selection = cur.selections[cur.activeBlockId] ?: TextRange(0)
            )
        )
        _uiState.update {
            it.copy(
                title = prev.title,
                content = prev.content,
                activeBlockId = prev.activeBlockId,
                selections = it.selections + (prev.activeBlockId to prev.selection),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                stats = computeStats(prev.content),
                saveStatus = SaveStatus.UNSAVED
            )
        }
        scheduleAutoSave()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        val cur = _uiState.value
        undoStack.addLast(
            EditorSnapshot(
                title = cur.title,
                content = cur.content,
                activeBlockId = cur.activeBlockId,
                selection = cur.selections[cur.activeBlockId] ?: TextRange(0)
            )
        )
        _uiState.update {
            it.copy(
                title = next.title,
                content = next.content,
                activeBlockId = next.activeBlockId,
                selections = it.selections + (next.activeBlockId to next.selection),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                stats = computeStats(next.content),
                saveStatus = SaveStatus.UNSAVED
            )
        }
        scheduleAutoSave()
    }

    private fun pushUndoSnapshot(state: EditorUiState) {
        undoStack.addLast(
            EditorSnapshot(
                title = state.title,
                content = state.content,
                activeBlockId = state.activeBlockId,
                selection = state.selections[state.activeBlockId] ?: TextRange(0)
            )
        )
        while (undoStack.size > 40) undoStack.removeFirst()
        redoStack.clear()
    }

    private fun applyContentUpdate(
        newContent: DocumentContent,
        focusId: String,
        selection: TextRange,
        composition: TextRange?,
        overrideTypingStyle: InlineStyle? = null
    ) {
        val focusPara = newContent.blocks.firstOrNull { it.id == focusId } as? DocumentBlock.ParagraphBlock
        val nextTypingStyle = overrideTypingStyle ?: focusPara?.let {
            SpanEngine.styleAt(it.spans, selection.start, it.text.length)
        } ?: _uiState.value.activeTypingStyle

        _uiState.update {
            it.copy(
                content = newContent,
                activeBlockId = focusId,
                selections = it.selections + (focusId to selection),
                compositions = it.compositions + (focusId to composition),
                activeTypingStyle = nextTypingStyle,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                stats = computeStats(newContent),
                saveStatus = SaveStatus.UNSAVED
            )
        }
        scheduleAutoSave()
    }

    // --- Custom Sinhala FM Fonts ---

    fun importCustomFonts(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var importedCount = 0
            var lastImportedId: String? = null
            var lastError: String? = null
            for (uri in uris) {
                when (val result = repository.importCustomFont(uri)) {
                    is FontUploadResult.Success -> {
                        importedCount++
                        lastImportedId = result.font.id
                    }
                    is FontUploadResult.Error -> {
                        lastError = result.message
                    }
                }
            }
            if (importedCount > 0) {
                val msg = if (importedCount == 1) {
                    "FM font installed and ready in Font dropdown"
                } else {
                    "$importedCount FM fonts installed"
                }
                _uiState.update {
                    it.copy(fontUploadMessage = msg, isFontUploadError = false)
                }
                lastImportedId?.let { applyFontFamily(it) }
            } else if (lastError != null) {
                _uiState.update {
                    it.copy(fontUploadMessage = lastError, isFontUploadError = true)
                }
            }
        }
    }

    fun deleteCustomFont(fontOption: FontOption) {
        val entity = customFontEntities.firstOrNull { it.id == fontOption.id } ?: return
        viewModelScope.launch {
            repository.deleteCustomFont(entity)
            if (_uiState.value.activeTypingStyle.fontId == fontOption.id) {
                _uiState.update {
                    it.copy(activeTypingStyle = it.activeTypingStyle.copy(fontId = BuiltInFonts.DEFAULT_FONT_ID))
                }
            }
            _uiState.update {
                it.copy(fontUploadMessage = "Removed \"${fontOption.displayName}\"", isFontUploadError = false)
            }
        }
    }

    // --- Import / Export ---

    fun exportDocxToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val state = _uiState.value
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        DocxExporter.export(state.content, ::resolveFontOption, out)
                    } ?: throw IllegalStateException("Could not open output destination")
                }
                showBanner("Exported ${state.title}.docx")
            } catch (e: Exception) {
                showBanner("DOCX export failed: ${e.localizedMessage}", isError = true)
            }
        }
    }

    fun exportDocxBytes(): ByteArray {
        val out = ByteArrayOutputStream()
        DocxExporter.export(_uiState.value.content, ::resolveFontOption, out)
        return out.toByteArray()
    }

    fun exportHtmlToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val state = _uiState.value
                val html = HtmlAndPrintExporter.toHtml(
                    title = state.title,
                    content = state.content,
                    fontLookup = ::resolveFontOption,
                    customFonts = customFonts.value,
                    embedCustomFonts = true
                )
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(html.toByteArray(Charsets.UTF_8))
                    }
                }
                showBanner("Exported ${state.title}.html")
            } catch (e: Exception) {
                showBanner("HTML export failed: ${e.localizedMessage}", isError = true)
            }
        }
    }

    fun exportTxtToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val state = _uiState.value
                val txt = HtmlAndPrintExporter.toPlainText(state.content)
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(txt.toByteArray(Charsets.UTF_8))
                    }
                }
                showBanner("Exported ${state.title}.txt")
            } catch (e: Exception) {
                showBanner("TXT export failed: ${e.localizedMessage}", isError = true)
            }
        }
    }

    fun importFileFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val app = getApplication<Application>()
                val fileName = resolveUriDisplayName(uri) ?: "Imported Document"
                val lower = fileName.lowercase()
                val imported = withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        when {
                            lower.endsWith(".docx") -> DocxImporter.importFromDocx(input, allFontOptions())
                            lower.endsWith(".html") || lower.endsWith(".htm") ->
                                DocxImporter.importFromHtml(input.bufferedReader().readText())
                            else -> DocxImporter.importFromPlainText(input.bufferedReader().readText())
                        }
                    } ?: throw IllegalStateException("Unable to open selected file")
                }

                persistCurrentImmediately()
                val title = fileName.substringBeforeLast('.').ifBlank { "Imported Document" }
                val newId = UUID.randomUUID().toString()
                val now = System.currentTimeMillis()
                val stats = computeStats(imported)
                val entity = DocumentEntity(
                    id = newId,
                    title = title,
                    contentJson = DocumentJsonCodec.encode(imported),
                    wordCount = stats.wordCount,
                    charCount = stats.charCount,
                    createdAt = now,
                    updatedAt = now
                )
                repository.saveDocument(newId, title, imported, stats.wordCount, stats.charCount, now)
                loadEntityIntoEditor(entity)
                showBanner("Imported \"$fileName\"")
            } catch (e: Exception) {
                showBanner("Import failed: ${e.localizedMessage}", isError = true)
            }
        }
    }

    private fun resolveUriDisplayName(uri: Uri): String? {
        val resolver = getApplication<Application>().contentResolver
        resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    // --- Autosave & Stats ---

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(650L)
            persistCurrentImmediately()
        }
    }

    private suspend fun persistCurrentImmediately() {
        val state = _uiState.value
        if (state.isLoading || state.documentId.isEmpty()) return
        _uiState.update { it.copy(saveStatus = SaveStatus.SAVING) }
        repository.saveDocument(
            id = state.documentId,
            title = state.title,
            content = state.content,
            wordCount = state.stats.wordCount,
            charCount = state.stats.charCount,
            createdAt = state.createdAt
        )
        _uiState.update {
            it.copy(
                saveStatus = SaveStatus.SAVED,
                lastSavedAt = System.currentTimeMillis()
            )
        }
    }

    private fun computeStats(content: DocumentContent): DocumentStats {
        var words = 0
        var chars = 0
        var charsNoSpace = 0
        var explicitBreaks = 1
        for (block in content.blocks) {
            when (block) {
                is DocumentBlock.ParagraphBlock -> {
                    chars += block.text.length
                    charsNoSpace += block.text.count { !it.isWhitespace() }
                    words += block.text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
                }
                is DocumentBlock.TableBlock -> {
                    for (row in block.rows) {
                        for (cell in row) {
                            chars += cell.text.length
                            charsNoSpace += cell.text.count { !it.isWhitespace() }
                            words += cell.text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
                        }
                    }
                }
                is DocumentBlock.PageBreakBlock -> explicitBreaks++
                is DocumentBlock.HorizontalRuleBlock, is DocumentBlock.ImageBlock -> Unit
            }
                else -> {}
        }
        val estimatedByWords = ((words / 350) + 1).coerceAtLeast(1)
        return DocumentStats(
            wordCount = words,
            charCount = chars,
            charCountNoSpaces = charsNoSpace,
            pageCount = maxOf(explicitBreaks, estimatedByWords)
        )
    }
}
