package com.example.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.BlockAlignment
import com.example.model.DocumentBlock
import com.example.model.DocumentContent
import com.example.model.DocumentJsonCodec
import com.example.model.DocumentPageConfig
import com.example.model.FormatSpan
import com.example.model.InlineStyle
import com.example.model.ParagraphKind
import com.example.model.TableCell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed class FontUploadResult {
    data class Success(val font: CustomFontEntity) : FontUploadResult()
    data class Error(val message: String) : FontUploadResult()
}

class DocuCraftRepository(
    private val context: Context,
    private val documentDao: DocumentDao,
    private val customFontDao: CustomFontDao
) {
    companion object {
        const val MAX_SINGLE_FONT_BYTES = 10L * 1024L * 1024L // 10 MB per font file
        const val MAX_TOTAL_FONT_BYTES = 35L * 1024L * 1024L  // 35 MB local storage budget
        private const val PREFS_NAME = "docucraft_prefs"
        private const val KEY_ACTIVE_DOC_ID = "active_doc_id"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val fontsDir: File by lazy {
        File(context.filesDir, "custom_fonts").apply { mkdirs() }
    }

    val allDocuments: Flow<List<DocumentEntity>> = documentDao.observeAllDocuments()
    val allCustomFonts: Flow<List<CustomFontEntity>> = customFontDao.observeAllFonts()

    fun getLastActiveDocId(): String? = prefs.getString(KEY_ACTIVE_DOC_ID, null)

    fun setLastActiveDocId(id: String) {
        prefs.edit().putString(KEY_ACTIVE_DOC_ID, id).apply()
    }

    suspend fun getOrCreateInitialDocument(): DocumentEntity = withContext(Dispatchers.IO) {
        val lastId = getLastActiveDocId()
        val existing = lastId?.let { documentDao.getDocumentById(it) } ?: documentDao.getLatestDocument()
        if (existing != null) {
            setLastActiveDocId(existing.id)
            return@withContext existing
        }
        val starter = createWelcomeDocument()
        documentDao.upsertDocument(starter)
        setLastActiveDocId(starter.id)
        starter
    }

    suspend fun createNewDocument(title: String = "Untitled Document"): DocumentEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val content = DocumentContent(
            blocks = listOf(DocumentBlock.ParagraphBlock(text = "")),
            pageConfig = DocumentPageConfig()
        )
        val entity = DocumentEntity(
            id = UUID.randomUUID().toString(),
            title = title,
            contentJson = DocumentJsonCodec.encode(content),
            wordCount = 0,
            charCount = 0,
            createdAt = now,
            updatedAt = now
        )
        documentDao.upsertDocument(entity)
        setLastActiveDocId(entity.id)
        entity
    }

    suspend fun getDocumentById(id: String): DocumentEntity? = withContext(Dispatchers.IO) {
        documentDao.getDocumentById(id)
    }

    suspend fun saveDocument(
        id: String,
        title: String,
        content: DocumentContent,
        wordCount: Int,
        charCount: Int,
        createdAt: Long
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val entity = DocumentEntity(
            id = id,
            title = title.ifBlank { "Untitled Document" },
            contentJson = DocumentJsonCodec.encode(content),
            wordCount = wordCount,
            charCount = charCount,
            createdAt = createdAt,
            updatedAt = now
        )
        documentDao.upsertDocument(entity)
        setLastActiveDocId(id)
    }

    suspend fun deleteDocument(id: String) = withContext(Dispatchers.IO) {
        documentDao.deleteDocumentById(id)
    }

    suspend fun importCustomFont(uri: Uri): FontUploadResult = withContext(Dispatchers.IO) {
        try {
            val fileName = resolveFileName(uri) ?: "CustomFont.ttf"
            val lower = fileName.lowercase()
            val format = when {
                lower.endsWith(".ttf") -> "TTF"
                lower.endsWith(".otf") -> "OTF"
                else -> return@withContext FontUploadResult.Error(
                    "Unsupported file \"$fileName\". Please select a .ttf or .otf font file."
                )
            }

            val existingFonts = customFontDao.getAllFontsOnce()
            val usedBytes = existingFonts.sumOf { it.sizeBytes }

            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes()
            } ?: return@withContext FontUploadResult.Error("Unable to read \"$fileName\".")

            if (bytes.isEmpty()) {
                return@withContext FontUploadResult.Error("\"$fileName\" is empty.")
            }
            if (bytes.size > MAX_SINGLE_FONT_BYTES) {
                return@withContext FontUploadResult.Error(
                    "\"$fileName\" (${bytes.size / (1024 * 1024)} MB) exceeds the 10 MB per-font limit."
                )
            }
            if (usedBytes + bytes.size > MAX_TOTAL_FONT_BYTES) {
                return@withContext FontUploadResult.Error(
                    "Local font storage limit (35 MB) reached. Remove an unused font first."
                )
            }

            val fontId = "fm_${UUID.randomUUID().toString().take(8)}"
            val ext = if (format == "OTF") "otf" else "ttf"
            val destFile = File(fontsDir, "$fontId.$ext")
            destFile.writeBytes(bytes)

            // Validate font with Android Typeface engine
            val validTypeface = try {
                Typeface.createFromFile(destFile)
            } catch (_: Exception) {
                null
            }
            if (validTypeface == null) {
                destFile.delete()
                return@withContext FontUploadResult.Error(
                    "\"$fileName\" does not appear to be a valid TrueType or OpenType font."
                )
            }

            val displayName = fileName
                .substringBeforeLast('.')
                .replace('_', ' ')
                .replace('-', ' ')
                .trim()
                .ifBlank { "Custom FM Font" }

            val entity = CustomFontEntity(
                id = fontId,
                displayName = displayName,
                fileName = fileName,
                filePath = destFile.absolutePath,
                format = format,
                sizeBytes = bytes.size.toLong(),
                createdAt = System.currentTimeMillis()
            )
            customFontDao.upsertFont(entity)
            FontUploadResult.Success(entity)
        } catch (e: Exception) {
            FontUploadResult.Error(e.localizedMessage ?: "Failed to import font file.")
        }
    }

    suspend fun deleteCustomFont(font: CustomFontEntity) = withContext(Dispatchers.IO) {
        try {
            File(font.filePath).delete()
        } catch (_: Exception) {
        }
        customFontDao.deleteFontById(font.id)
    }

    private fun resolveFileName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun createWelcomeDocument(): DocumentEntity {
        val now = System.currentTimeMillis()
        val p1 = "DocuCraft Pro"
        val p2 = "A desktop-grade Word Processor crafted for seamless rich-text authoring, custom Sinhala FM typography, and portable .docx & Print/PDF output."
        val p3 = "Getting Started with Sinhala FM Fonts"
        val p4 = "Tap the FM Fonts button in the toolbar to upload your own .ttf or .otf fonts (such as FMBindumathi, FM Abhaya, or FM Malithi). Once uploaded, they register instantly in the Font dropdown and persist offline."
        val p5 = "Core Capabilities"
        val b1 = "Rich formatting: Bold, Italic, Underline, Strikethrough, Text & Highlight Colors"
        val b2 = "Paragraph tools: Headings, Alignment, Line Spacing, Bullet & Numbered Lists"
        val b3 = "Document objects: Editable Tables, Horizontal Rules, and Page Breaks"
        val b4 = "Export & Print: Real .docx files, HTML, TXT, and clean Print / Save as PDF"

        val blocks = listOf(
            DocumentBlock.ParagraphBlock(
                kind = ParagraphKind.HEADING_1,
                alignment = BlockAlignment.LEFT,
                lineSpacing = 1.2f,
                text = p1,
                spans = listOf(FormatSpan(0, p1.length, InlineStyle(fontId = "playfair", textColorHex = 0xFF1E3A8A)))
            ),
            DocumentBlock.ParagraphBlock(
                kind = ParagraphKind.NORMAL,
                alignment = BlockAlignment.LEFT,
                lineSpacing = 1.35f,
                text = p2,
                spans = listOf(
                    FormatSpan(0, p2.length, InlineStyle(fontId = "inter", fontSizeSp = 12f, textColorHex = 0xFF334155))
                )
            ),
            DocumentBlock.HorizontalRuleBlock(),
            DocumentBlock.ParagraphBlock(
                kind = ParagraphKind.HEADING_2,
                text = p3,
                spans = listOf(FormatSpan(0, p3.length, InlineStyle(fontId = "inter", textColorHex = 0xFF0F172A)))
            ),
            DocumentBlock.ParagraphBlock(
                kind = ParagraphKind.NORMAL,
                lineSpacing = 1.35f,
                text = p4,
                spans = listOf(
                    FormatSpan(12, 20, InlineStyle(bold = true, textColorHex = 0xFFB45309, highlightColorHex = 0xFFFEF3C7))
                )
            ),
            DocumentBlock.ParagraphBlock(
                kind = ParagraphKind.HEADING_2,
                text = p5
            ),
            DocumentBlock.ParagraphBlock(kind = ParagraphKind.BULLET, text = b1),
            DocumentBlock.ParagraphBlock(kind = ParagraphKind.BULLET, text = b2),
            DocumentBlock.ParagraphBlock(kind = ParagraphKind.BULLET, text = b3),
            DocumentBlock.ParagraphBlock(kind = ParagraphKind.BULLET, text = b4),
            DocumentBlock.TableBlock(
                rows = listOf(
                    listOf(
                        TableCell(text = "Format", bold = true, backgroundColorHex = 0xFFEFF6FF),
                        TableCell(text = "Support", bold = true, backgroundColorHex = 0xFFEFF6FF),
                        TableCell(text = "Notes", bold = true, backgroundColorHex = 0xFFEFF6FF)
                    ),
                    listOf(
                        TableCell(text = ".DOCX"),
                        TableCell(text = "Import & Export"),
                        TableCell(text = "Headings, styles, lists & tables")
                    ),
                    listOf(
                        TableCell(text = "FM Fonts"),
                        TableCell(text = ".TTF & .OTF"),
                        TableCell(text = "Instant FontFamily & PDF render")
                    )
                )
            )
        )
        val content = DocumentContent(blocks = blocks, pageConfig = DocumentPageConfig())
        val totalText = blocks.filterIsInstance<DocumentBlock.ParagraphBlock>().joinToString(" ") { it.text }
        val words = totalText.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        return DocumentEntity(
            id = UUID.randomUUID().toString(),
            title = "Welcome to DocuCraft Pro",
            contentJson = DocumentJsonCodec.encode(content),
            wordCount = words,
            charCount = totalText.length,
            createdAt = now,
            updatedAt = now
        )
    }
}
