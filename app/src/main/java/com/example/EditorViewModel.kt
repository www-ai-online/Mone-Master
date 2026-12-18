package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FontOption(
    val id: String,
    val displayName: String,
    val cssFamily: String,
    val docxName: String,
    val format: String = "ttf",
    val sizeBytes: Long = 0L,
    val filePath: String? = null
)

sealed class DocumentBlock {
    data class Paragraph(
        val text: String = "",
        val fontOption: FontOption? = null,
        val fontSize: Float = 14f,
        val isBold: Boolean = false,
        val isItalic: Boolean = false,
        val isUnderline: Boolean = false
    ) : DocumentBlock()

    data class Table(
        val rows: Int = 2,
        val columns: Int = 2,
        val cells: List<List<String>> = emptyList()
    ) : DocumentBlock()

    data object HorizontalRule : DocumentBlock()
    data object PageBreak : DocumentBlock()
}

typealias Paragraph = DocumentBlock.Paragraph
typealias Table = DocumentBlock.Table
typealias HorizontalRule = DocumentBlock.HorizontalRule
typealias PageBreak = DocumentBlock.PageBreak

data class EditorUiState(
    val documentId: Long = 0L,
    val title: String = "Untitled Document",
    val blocks: List<DocumentBlock> = listOf(Paragraph(text = "")),
    val selectedBlockIndex: Int = 0,
    val selectedFont: FontOption = EditorViewModel.DEFAULT_FONTS.first(),
    val availableFonts: List<FontOption> = EditorViewModel.DEFAULT_FONTS,
    val fontSizeSp: Float = 14f,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val htmlExport: String = "",
    val plainTextExport: String = "",
    val charCount: Int = 0,
    val isSaving: Boolean = false,
    val message: String? = null
)

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val docDao = db.documentDao()

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    init {
        val initialFonts = DEFAULT_FONTS
        _uiState.update { state ->
            state.copy(
                availableFonts = initialFonts,
                selectedFont = initialFonts.first()
            )
        }
        recalculateExports()
    }

    fun setTitle(title: String) {
        _uiState.update { it.copy(title = title) }
    }

    fun selectFont(font: FontOption) {
        _uiState.update { state ->
            val updatedBlocks = state.blocks.mapIndexed { idx, block ->
                if (idx == state.selectedBlockIndex && block is Paragraph) {
                    block.copy(fontOption = font)
                } else {
                    block
                }
            }
            state.copy(selectedFont = font, blocks = updatedBlocks)
        }
        recalculateExports()
    }

    fun addCustomFont(
        id: String,
        displayName: String,
        cssFamily: String,
        docxName: String,
        format: String = "ttf",
        sizeBytes: Long = 0L,
        filePath: String? = null
    ) {
        val newFont = FontOption(
            id = id,
            displayName = displayName,
            cssFamily = cssFamily,
            docxName = docxName,
            format = format,
            sizeBytes = sizeBytes,
            filePath = filePath
        )
        _uiState.update { state ->
            val existing = state.availableFonts.filterNot { it.id == newFont.id }
            val updated = existing + newFont
            state.copy(availableFonts = updated, selectedFont = newFont)
        }
    }

    fun setFontSize(size: Float) {
        _uiState.update { state ->
            val updatedBlocks = state.blocks.mapIndexed { idx, block ->
                if (idx == state.selectedBlockIndex && block is Paragraph) {
                    block.copy(fontSize = size)
                } else {
                    block
                }
            }
            state.copy(fontSizeSp = size, blocks = updatedBlocks)
        }
        recalculateExports()
    }

    fun toggleBold() {
        _uiState.update { state ->
            val next = !state.isBold
            val updatedBlocks = state.blocks.mapIndexed { idx, block ->
                if (idx == state.selectedBlockIndex && block is Paragraph) {
                    block.copy(isBold = next)
                } else {
                    block
                }
            }
            state.copy(isBold = next, blocks = updatedBlocks)
        }
        recalculateExports()
    }

    fun toggleItalic() {
        _uiState.update { state ->
            val next = !state.isItalic
            val updatedBlocks = state.blocks.mapIndexed { idx, block ->
                if (idx == state.selectedBlockIndex && block is Paragraph) {
                    block.copy(isItalic = next)
                } else {
                    block
                }
            }
            state.copy(isItalic = next, blocks = updatedBlocks)
        }
        recalculateExports()
    }

    fun toggleUnderline() {
        _uiState.update { state ->
            val next = !state.isUnderline
            val updatedBlocks = state.blocks.mapIndexed { idx, block ->
                if (idx == state.selectedBlockIndex && block is Paragraph) {
                    block.copy(isUnderline = next)
                } else {
                    block
                }
            }
            state.copy(isUnderline = next, blocks = updatedBlocks)
        }
        recalculateExports()
    }

    fun updateParagraphText(index: Int, text: String) {
        _uiState.update { state ->
            val updated = state.blocks.mapIndexed { idx, block ->
                if (idx == index && block is Paragraph) {
                    block.copy(text = text)
                } else {
                    block
                }
            }
            state.copy(blocks = updated, selectedBlockIndex = index)
        }
        recalculateExports()
    }

    fun addParagraph(text: String = "") {
        _uiState.update { state ->
            val newBlock = Paragraph(
                text = text,
                fontOption = state.selectedFont,
                fontSize = state.fontSizeSp,
                isBold = state.isBold,
                isItalic = state.isItalic,
                isUnderline = state.isUnderline
            )
            val updated = state.blocks + newBlock
            state.copy(blocks = updated, selectedBlockIndex = updated.lastIndex)
        }
        recalculateExports()
    }

    fun addHorizontalRule() {
        _uiState.update { state ->
            val updated = state.blocks + HorizontalRule
            state.copy(blocks = updated, selectedBlockIndex = updated.lastIndex)
        }
        recalculateExports()
    }

    fun addPageBreak() {
        _uiState.update { state ->
            val updated = state.blocks + PageBreak
            state.copy(blocks = updated, selectedBlockIndex = updated.lastIndex)
        }
        recalculateExports()
    }

    fun addTable(rows: Int = 2, columns: Int = 2) {
        val initialCells = List(rows) { List(columns) { "" } }
        _uiState.update { state ->
            val newTable = Table(rows = rows, columns = columns, cells = initialCells)
            val updated = state.blocks + newTable
            state.copy(blocks = updated, selectedBlockIndex = updated.lastIndex)
        }
        recalculateExports()
    }

    fun updateTableCell(blockIndex: Int, row: Int, col: Int, value: String) {
        _uiState.update { state ->
            val updated = state.blocks.mapIndexed { idx, block ->
                if (idx == blockIndex && block is Table) {
                    val newCells = block.cells.mapIndexed { rIdx, rList ->
                        if (rIdx == row) {
                            rList.mapIndexed { cIdx, cellValue ->
                                if (cIdx == col) value else cellValue
                            }
                        } else {
                            rList
                        }
                    }
                    block.copy(cells = newCells)
                } else {
                    block
                }
            }
            state.copy(blocks = updated)
        }
        recalculateExports()
    }

    fun deleteBlock(index: Int) {
        _uiState.update { state ->
            if (state.blocks.size <= 1) {
                state.copy(blocks = listOf(Paragraph(text = "")))
            } else {
                val updated = state.blocks.toMutableList()
                if (index in updated.indices) {
                    updated.removeAt(index)
                }
                state.copy(
                    blocks = updated,
                    selectedBlockIndex = (index - 1).coerceAtLeast(0)
                )
            }
        }
        recalculateExports()
    }

    /**
     * Renders a document block to an HTML fragment.
     * All sealed DocumentBlock variants are handled exhaustively:
     * is HorizontalRule, is PageBreak, is Paragraph, is Table.
     */
    fun renderBlockToHtml(block: DocumentBlock): String {
        return when (block) {
            is HorizontalRule -> "<hr class=\"doc-divider\" />\n"
            is PageBreak -> "<div class=\"page-break\" style=\"page-break-after: always;\"></div>\n"
            is Paragraph -> {
                val fontCss = block.fontOption?.let {
                    "font-family: '${it.cssFamily}', sans-serif;"
                } ?: "font-family: inherit;"
                val boldStyle = if (block.isBold) "font-weight: bold;" else ""
                val italicStyle = if (block.isItalic) "font-style: italic;" else ""
                val underlineStyle = if (block.isUnderline) "text-decoration: underline;" else ""
                val sizeStyle = "font-size: ${block.fontSize}px;"
                val styleAttr = "style=\"$fontCss $boldStyle $italicStyle $underlineStyle $sizeStyle\"".trim()
                "<p $styleAttr>${escapeHtml(block.text)}</p>\n"
            }
            is Table -> {
                val sb = StringBuilder("<table border=\"1\" class=\"doc-table\">\n")
                for (row in block.cells) {
                    sb.append("  <tr>\n")
                    for (cell in row) {
                        sb.append("    <td>").append(escapeHtml(cell)).append("</td>\n")
                    }
                    sb.append("  </tr>\n")
                }
                sb.append("</table>\n")
                sb.toString()
            }
        }
    }

    /**
     * Converts a document block to plain text representation.
     * All sealed DocumentBlock variants are handled exhaustively:
     * is HorizontalRule, is PageBreak, is Paragraph, is Table.
     */
    fun renderBlockToPlainText(block: DocumentBlock): String {
        return when (block) {
            is HorizontalRule -> "----------------------------------------\n"
            is PageBreak -> "\n=== [PAGE BREAK] ===\n\n"
            is Paragraph -> block.text + "\n"
            is Table -> {
                val sb = StringBuilder()
                for (row in block.cells) {
                    sb.append(row.joinToString(separator = " | ")).append("\n")
                }
                sb.toString()
            }
        }
    }

    /**
     * Counts characters in a document block.
     * All sealed DocumentBlock variants are handled exhaustively:
     * is HorizontalRule, is PageBreak, is Paragraph, is Table.
     */
    fun countBlockCharacters(block: DocumentBlock): Int {
        return when (block) {
            is HorizontalRule -> 0
            is PageBreak -> 0
            is Paragraph -> block.text.length
            is Table -> block.cells.sumOf { row -> row.sumOf { it.length } }
        }
    }

    /**
     * Describes block metadata or tag name.
     * All sealed DocumentBlock variants are handled exhaustively:
     * is HorizontalRule, is PageBreak, is Paragraph, is Table.
     */
    fun describeBlock(block: DocumentBlock): String {
        return when (block) {
            is HorizontalRule -> "Horizontal Line"
            is PageBreak -> "Page Break"
            is Paragraph -> if (block.text.isBlank()) "Empty Paragraph" else "Paragraph (${block.text.length} chars)"
            is Table -> "Table (${block.rows} x ${block.columns})"
        }
    }

    private fun recalculateExports() {
        val blocks = _uiState.value.blocks
        val htmlSb = StringBuilder()
        val textSb = StringBuilder()
        var totalChars = 0

        for (block in blocks) {
            htmlSb.append(renderBlockToHtml(block))
            textSb.append(renderBlockToPlainText(block))
            totalChars += countBlockCharacters(block)
        }

        _uiState.update {
            it.copy(
                htmlExport = htmlSb.toString(),
                plainTextExport = textSb.toString(),
                charCount = totalChars
            )
        }
    }

    fun saveDocument() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val entity = DocumentEntity(
                id = state.documentId,
                title = state.title,
                content = state.plainTextExport,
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
            val matchingFont = _uiState.value.availableFonts.firstOrNull { it.id == doc.selectedFontId }
                ?: _uiState.value.selectedFont
            val initialBlock = Paragraph(
                text = doc.content,
                fontOption = matchingFont,
                fontSize = doc.fontSizeSp
            )
            _uiState.update {
                it.copy(
                    documentId = doc.id,
                    title = doc.title,
                    blocks = listOf(initialBlock),
                    selectedFont = matchingFont,
                    fontSizeSp = doc.fontSizeSp
                )
            }
            recalculateExports()
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun escapeHtml(text: String): String {
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }

    companion object {
        val DEFAULT_FONTS: List<FontOption> = listOf(
            FontOption(
                id = "fm_bindu",
                displayName = "FM Bindumathi",
                cssFamily = "FMBindumathi",
                docxName = "FM-Bindumathi",
                format = "ttf",
                sizeBytes = 85000L,
                filePath = null
            ),
            FontOption(
                id = "plus_jakarta_sans",
                displayName = "Plus Jakarta Sans",
                cssFamily = "Plus Jakarta Sans",
                docxName = "Plus Jakarta Sans",
                format = "ttf",
                sizeBytes = 142000L,
                filePath = null
            ),
            FontOption(
                id = "jetbrains_mono",
                displayName = "JetBrains Mono",
                cssFamily = "JetBrains Mono",
                docxName = "JetBrains Mono",
                format = "ttf",
                sizeBytes = 158000L,
                filePath = null
            ),
            FontOption(
                id = "system_sans",
                displayName = "System Sans",
                cssFamily = "sans-serif",
                docxName = "Arial",
                format = "system",
                sizeBytes = 0L,
                filePath = null
            ),
            FontOption(
                id = "system_serif",
                displayName = "System Serif",
                cssFamily = "serif",
                docxName = "Times New Roman",
                format = "system",
                sizeBytes = 0L,
                filePath = null
            )
        )
    }
}
