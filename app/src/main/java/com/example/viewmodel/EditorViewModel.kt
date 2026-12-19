package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppDatabase
import com.example.DocumentBlock
import com.example.DocumentEntity
import com.example.EditorViewModel as RootEditorViewModel
import com.example.FontOption
import com.example.data.DocumentSerializer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DocumentStats(
    val wordCount: Int = 0,
    val charCount: Int = 0,
    val pageCount: Int = 1
)

data class EditorUiState(
    val documentId: Long = 0L,
    val title: String = "Untitled Document",
    val blocks: List<DocumentBlock> = listOf(DocumentBlock.Paragraph(text = "")),
    val selectedBlockIndex: Int = 0,
    val selectedFont: FontOption = RootEditorViewModel.DEFAULT_FONTS.first(),
    val availableFonts: List<FontOption> = RootEditorViewModel.DEFAULT_FONTS,
    val fontSizeSp: Float = 14f,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val stats: DocumentStats = DocumentStats(),
    val isSaving: Boolean = false,
    val message: String? = null
)

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val docDao = AppDatabase.getDatabase(application).documentDao()

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<List<DocumentBlock>>()

    private fun pushUndoSnapshot(blocks: List<DocumentBlock>) {
        if (undoStack.size >= MAX_UNDO_STEPS) {
            undoStack.removeFirst()
        }
        undoStack.addLast(blocks)
    }

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        val restoredIndex = _uiState.value.selectedBlockIndex.coerceIn(0, (previous.size - 1).coerceAtLeast(0))
        val prev = previous.getOrNull(restoredIndex)

        var restoredBold = _uiState.value.isBold
        var restoredItalic = _uiState.value.isItalic
        var restoredUnderline = _uiState.value.isUnderline
        var restoredSize = _uiState.value.fontSizeSp
        var restoredFont = _uiState.value.selectedFont

        if (prev != null) {
            when (prev) {
                is DocumentBlock.Paragraph -> {
                    restoredBold = prev.isBold
                    restoredItalic = prev.isItalic
                    restoredUnderline = prev.isUnderline
                    restoredSize = prev.fontSize
                    prev.fontOption?.let { restoredFont = it }
                }
                is DocumentBlock.Table -> {
                    restoredBold = false
                    restoredItalic = false
                    restoredUnderline = false
                }
                is DocumentBlock.HorizontalRule -> Unit
                is DocumentBlock.PageBreak -> Unit
                else -> {}
            }
        }

        _uiState.update { state ->
            state.copy(
                blocks = previous,
                selectedBlockIndex = restoredIndex,
                selectedFont = restoredFont,
                fontSizeSp = restoredSize,
                isBold = restoredBold,
                isItalic = restoredItalic,
                isUnderline = restoredUnderline,
                stats = computeStats(previous)
            )
        }
    }

    // --- Formatting Actions ---

    fun setTitle(title: String) {
        _uiState.update { it.copy(title = title) }
    }

    fun selectFont(font: FontOption) {
        _uiState.update { state ->
            pushUndoSnapshot(state.blocks)
            val updated = state.blocks.mapIndexed { idx, block ->
                if (idx == state.selectedBlockIndex && block is DocumentBlock.Paragraph) {
                    block.copy(fontOption = font)
                } else {
                    block
                }
            }
            state.copy(selectedFont = font, blocks = updated, stats = computeStats(updated))
        }
    }

    fun toggleBold() {
        _uiState.update { state ->
            pushUndoSnapshot(state.blocks)
            val next = !state.isBold
            val updated = state.blocks.mapIndexed { idx, block ->
                if (idx == state.selectedBlockIndex && block is DocumentBlock.Paragraph) {
                    block.copy(isBold = next)
                } else {
                    block
                }
            }
            state.copy(isBold = next, blocks = updated)
        }
    }

    fun toggleItalic() {
        _uiState.update { state ->
            pushUndoSnapshot(state.blocks)
            val next = !state.isItalic
            val updated = state.blocks.mapIndexed { idx, block ->
                if (idx == state.selectedBlockIndex && block is DocumentBlock.Paragraph) {
                    block.copy(isItalic = next)
                } else {
                    block
                }
            }
            state.copy(isItalic = next, blocks = updated)
        }
    }

    fun toggleUnderline() {
        _uiState.update { state ->
            pushUndoSnapshot(state.blocks)
            val next = !state.isUnderline
            val updated = state.blocks.mapIndexed { idx, block ->
                if (idx == state.selectedBlockIndex && block is DocumentBlock.Paragraph) {
                    block.copy(isUnderline = next)
                } else {
                    block
                }
            }
            state.copy(isUnderline = next, blocks = updated)
        }
    }

    fun updateParagraphText(index: Int, text: String) {
        _uiState.update { state ->
            val updated = state.blocks.mapIndexed { idx, block ->
                if (idx == index && block is DocumentBlock.Paragraph) {
                    block.copy(text = text)
                } else {
                    block
                }
            }
            state.copy(
                blocks = updated,
                selectedBlockIndex = index,
                stats = computeStats(updated)
            )
        }
    }

    fun addTable(rows: Int = 2, columns: Int = 2) {
        _uiState.update { state ->
            pushUndoSnapshot(state.blocks)
            val table = DocumentBlock.Table(
                rows = rows,
                columns = columns,
                cells = List(rows) { List(columns) { "" } }
            )
            val updated = state.blocks + table
            state.copy(
                blocks = updated,
                selectedBlockIndex = updated.lastIndex,
                stats = computeStats(updated)
            )
        }
    }

    fun addHorizontalRule() {
        _uiState.update { state ->
            pushUndoSnapshot(state.blocks)
            val updated = state.blocks + DocumentBlock.HorizontalRule
            state.copy(
                blocks = updated,
                selectedBlockIndex = updated.lastIndex,
                stats = computeStats(updated)
            )
        }
    }

    fun addPageBreak() {
        _uiState.update { state ->
            pushUndoSnapshot(state.blocks)
            val updated = state.blocks + DocumentBlock.PageBreak
            state.copy(
                blocks = updated,
                selectedBlockIndex = updated.lastIndex,
                stats = computeStats(updated)
            )
        }
    }

    fun computeStats(blocks: List<DocumentBlock>): DocumentStats {
        var words = 0
        var chars = 0
        var explicitPages = 1

        for (block in blocks) {
            when (block) {
                is DocumentBlock.Paragraph -> {
                    chars += block.text.length
                    words += countWords(block.text)
                }
                is DocumentBlock.Table -> {
                    for (row in block.cells) {
                        for (cell in row) {
                            chars += cell.length
                            words += countWords(cell)
                        }
                    }
                }
                is DocumentBlock.HorizontalRule -> Unit
                is DocumentBlock.PageBreak -> {
                    explicitPages += 1
                }
                else -> {}
            }
        }

        val estimatedByWords = (words / WORDS_PER_PAGE) + 1
        return DocumentStats(
            wordCount = words,
            charCount = chars,
            pageCount = maxOf(explicitPages, estimatedByWords)
        )
    }

    fun exportPlainText(): String = DocumentSerializer.exportAsPlainText(_uiState.value.blocks)

    fun exportHtml(): String = DocumentSerializer.exportAsHtml(
        title = _uiState.value.title,
        blocks = _uiState.value.blocks
    )

    fun saveDocument() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val entity = DocumentEntity(
                id = state.documentId,
                title = state.title,
                content = DocumentSerializer.toJson(state.blocks),
                selectedFontId = state.selectedFont.id,
                fontSizeSp = state.fontSizeSp,
                updatedAt = System.currentTimeMillis()
            )
            val assignedId = if (state.documentId == 0L) {
                docDao.insertDocument(entity)
            } else {
                docDao.updateDocument(entity)
                state.documentId
            }
            _uiState.update {
                it.copy(
                    documentId = assignedId,
                    isSaving = false,
                    message = "Document saved"
                )
            }
        }
    }

    fun loadDocument(id: Long) {
        viewModelScope.launch {
            val doc = docDao.getDocumentById(id) ?: return@launch
            val parsed = DocumentSerializer.fromJson(doc.content)
            val blocks = if (parsed.isNotEmpty()) {
                parsed
            } else {
                listOf(DocumentBlock.Paragraph(text = doc.content, fontSize = doc.fontSizeSp))
            }
            val matchingFont = _uiState.value.availableFonts.firstOrNull { it.id == doc.selectedFontId }
                ?: _uiState.value.selectedFont
            _uiState.update {
                it.copy(
                    documentId = doc.id,
                    title = doc.title,
                    blocks = blocks,
                    selectedBlockIndex = 0,
                    selectedFont = matchingFont,
                    fontSizeSp = doc.fontSizeSp,
                    stats = computeStats(blocks)
                )
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun countWords(text: String): Int {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return 0
        return trimmed.split(WHITESPACE_REGEX).count { it.isNotEmpty() }
    }

    companion object {
        private const val MAX_UNDO_STEPS = 50
        private const val WORDS_PER_PAGE = 350
        private val WHITESPACE_REGEX = Regex("\\s+")
    }
}
