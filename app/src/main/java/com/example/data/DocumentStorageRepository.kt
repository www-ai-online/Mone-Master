package com.example.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.core.content.res.ResourcesCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.example.model.CustomFontInfo
import com.example.model.DocumentBlock
import com.example.model.EditorDefaults
import com.example.model.MarginSize
import com.example.model.PageSize
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NotoSinhalaFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private val Context.docuCraftDataStore by preferencesDataStore(name = "docucraft_prefs")

data class PersistedDocumentState(
    val title: String,
    val blocks: List<DocumentBlock>,
    val pageSize: PageSize,
    val marginSize: MarginSize,
    val lineSpacing: String,
    val printLayout: Boolean,
    val zoomPercent: Int,
    val customFonts: List<CustomFontInfo>
)

class DocumentStorageRepository(private val context: Context) {

    private object Keys {
        val DOC_TITLE = stringPreferencesKey("doc_title")
        val PAGE_SIZE = stringPreferencesKey("page_size")
        val MARGIN_SIZE = stringPreferencesKey("margin_size")
        val LINE_SPACING = stringPreferencesKey("line_spacing")
        val PRINT_LAYOUT = booleanPreferencesKey("print_layout")
        val ZOOM_PERCENT = intPreferencesKey("zoom_percent")
        val CUSTOM_FONTS_JSON = stringPreferencesKey("custom_fonts_json")
        val HAS_CUSTOM_CONTENT = booleanPreferencesKey("has_custom_content")
    }

    private val composeFontCache = ConcurrentHashMap<String, FontFamily>()
    private val nativeTypefaceCache = ConcurrentHashMap<String, Typeface>()

    private val fontsDir: File
        get() = File(context.filesDir, "custom_fonts").apply { if (!exists()) mkdirs() }

    private val documentJsonFile: File
        get() = File(context.filesDir, "current_document.json")

    suspend fun loadState(): PersistedDocumentState = withContext(Dispatchers.IO) {
        val prefs = context.docuCraftDataStore.data.first()
        val title = prefs[Keys.DOC_TITLE] ?: context.getString(R.string.untitled_document)
        val pageSize = prefs[Keys.PAGE_SIZE]?.let { runCatching { PageSize.valueOf(it) }.getOrNull() } ?: PageSize.A4
        val marginSize = prefs[Keys.MARGIN_SIZE]?.let { runCatching { MarginSize.valueOf(it) }.getOrNull() } ?: MarginSize.NORMAL
        val lineSpacing = prefs[Keys.LINE_SPACING] ?: "1.5"
        val printLayout = prefs[Keys.PRINT_LAYOUT] ?: true
        val zoomPercent = (prefs[Keys.ZOOM_PERCENT] ?: 100).coerceIn(70, 140)
        val hasCustomContent = prefs[Keys.HAS_CUSTOM_CONTENT] ?: false

        val blocks = if (hasCustomContent && documentJsonFile.exists()) {
            val loaded = runCatching {
                DocumentSerializer.fromJson(documentJsonFile.readText(Charsets.UTF_8))
            }.getOrElse { emptyList() }
            loaded.ifEmpty { EditorDefaults.createDefaultDocument() }
        } else {
            EditorDefaults.createDefaultDocument()
        }

        val fonts = parseFontsJson(prefs[Keys.CUSTOM_FONTS_JSON] ?: "[]")
            .filter { File(fontsDir, it.storedFileName).exists() }

        fonts.forEach { warmFontCaches(it) }

        PersistedDocumentState(
            title = title,
            blocks = blocks,
            pageSize = pageSize,
            marginSize = marginSize,
            lineSpacing = lineSpacing,
            printLayout = printLayout,
            zoomPercent = zoomPercent,
            customFonts = fonts
        )
    }

    suspend fun saveDocument(title: String, blocks: List<DocumentBlock>) = withContext(Dispatchers.IO) {
        documentJsonFile.writeText(DocumentSerializer.toJson(blocks), Charsets.UTF_8)
        context.docuCraftDataStore.edit { prefs ->
            prefs[Keys.DOC_TITLE] = title
            prefs[Keys.HAS_CUSTOM_CONTENT] = true
        }
    }

    suspend fun saveTitle(title: String) = withContext(Dispatchers.IO) {
        context.docuCraftDataStore.edit { prefs ->
            prefs[Keys.DOC_TITLE] = title
        }
    }

    suspend fun saveLayoutSettings(
        pageSize: PageSize,
        marginSize: MarginSize,
        lineSpacing: String,
        printLayout: Boolean,
        zoomPercent: Int
    ) = withContext(Dispatchers.IO) {
        context.docuCraftDataStore.edit { prefs ->
            prefs[Keys.PAGE_SIZE] = pageSize.name
            prefs[Keys.MARGIN_SIZE] = marginSize.name
            prefs[Keys.LINE_SPACING] = lineSpacing
            prefs[Keys.PRINT_LAYOUT] = printLayout
            prefs[Keys.ZOOM_PERCENT] = zoomPercent
        }
    }

    suspend fun importFontFromUri(uri: Uri): Result<CustomFontInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = resolveDisplayName(uri) ?: "custom_font_${System.currentTimeMillis()}.ttf"
            val ext = fileName.substringAfterLast('.', "").lowercase()
            if (ext !in setOf("ttf", "otf")) {
                error("Unsupported font format: $fileName. Select a .ttf or .otf file.")
            }

            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Could not read font file $fileName")

            if (bytes.size > 20 * 1024 * 1024) {
                error("$fileName exceeds the 20 MB local font storage limit.")
            }
            if (bytes.isEmpty()) {
                error("$fileName is empty.")
            }

            val cleanName = fileName.replace(Regex("\\.(ttf|otf)$", RegexOption.IGNORE_CASE), "").trim()
                .ifEmpty { "FMFont_${System.currentTimeMillis()}" }

            val storedFileName = "${UUID.randomUUID()}.$ext"
            val targetFile = File(fontsDir, storedFileName)
            targetFile.writeBytes(bytes)

            try {
                Typeface.createFromFile(targetFile)
            } catch (e: Exception) {
                targetFile.delete()
                error("Invalid or corrupted font file: $fileName")
            }

            val mimeType = if (ext == "otf") "font/otf" else "font/ttf"
            val info = CustomFontInfo(
                id = "${cleanName}-${System.currentTimeMillis()}",
                name = cleanName,
                fileName = fileName,
                storedFileName = storedFileName,
                sizeBytes = bytes.size.toLong(),
                mimeType = mimeType
            )

            val existing = parseFontsJson(context.docuCraftDataStore.data.first()[Keys.CUSTOM_FONTS_JSON] ?: "[]")
            existing.filter { it.name.equals(cleanName, ignoreCase = true) }
                .forEach { File(fontsDir, it.storedFileName).delete() }

            val updated = existing.filterNot { it.name.equals(cleanName, ignoreCase = true) } + info
            persistFontsMetadata(updated)
            warmFontCaches(info)
            info
        }
    }

    suspend fun removeFont(font: CustomFontInfo) = withContext(Dispatchers.IO) {
        File(fontsDir, font.storedFileName).delete()
        composeFontCache.remove(font.name.lowercase())
        nativeTypefaceCache.remove(font.name.lowercase())
        val existing = parseFontsJson(context.docuCraftDataStore.data.first()[Keys.CUSTOM_FONTS_JSON] ?: "[]")
        val updated = existing.filterNot { it.id == font.id }
        persistFontsMetadata(updated)
    }

    fun resolveComposeFontFamily(fontName: String?): FontFamily {
        if (fontName.isNullOrBlank() || fontName.equals("Inter", ignoreCase = true)) {
            return InterFontFamily
        }
        composeFontCache[fontName.lowercase()]?.let { return it }

        return when {
            fontName.equals("Noto Sans Sinhala", ignoreCase = true) ||
                fontName.equals("Iskoola Pota", ignoreCase = true) -> NotoSinhalaFontFamily
            fontName.equals("Times New Roman", ignoreCase = true) ||
                fontName.equals("Georgia", ignoreCase = true) -> FontFamily.Serif
            fontName.equals("Courier New", ignoreCase = true) -> FontFamily.Monospace
            else -> FontFamily.SansSerif
        }
    }

    fun resolveNativeTypeface(fontName: String?): Typeface {
        if (fontName.isNullOrBlank() || fontName.equals("Inter", ignoreCase = true)) {
            return ResourcesCompat.getFont(context, R.font.inter) ?: Typeface.SANS_SERIF
        }
        nativeTypefaceCache[fontName.lowercase()]?.let { return it }

        return when {
            fontName.equals("Noto Sans Sinhala", ignoreCase = true) ||
                fontName.equals("Iskoola Pota", ignoreCase = true) -> {
                ResourcesCompat.getFont(context, R.font.noto_sans_sinhala) ?: Typeface.SANS_SERIF
            }
            fontName.equals("Times New Roman", ignoreCase = true) ||
                fontName.equals("Georgia", ignoreCase = true) -> Typeface.SERIF
            fontName.equals("Courier New", ignoreCase = true) -> Typeface.MONOSPACE
            else -> Typeface.SANS_SERIF
        }
    }

    private fun warmFontCaches(font: CustomFontInfo) {
        val file = File(fontsDir, font.storedFileName)
        if (!file.exists()) return
        runCatching {
            val tf = Typeface.createFromFile(file)
            nativeTypefaceCache[font.name.lowercase()] = tf
            composeFontCache[font.name.lowercase()] = FontFamily(Font(file))
        }
    }

    private suspend fun persistFontsMetadata(fonts: List<CustomFontInfo>) {
        val array = JSONArray()
        fonts.forEach { f ->
            array.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("fileName", f.fileName)
                    put("storedFileName", f.storedFileName)
                    put("sizeBytes", f.sizeBytes)
                    put("mimeType", f.mimeType)
                }
            )
        }
        context.docuCraftDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_FONTS_JSON] = array.toString()
        }
    }

    private fun parseFontsJson(raw: String): List<CustomFontInfo> {
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        CustomFontInfo(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            fileName = obj.getString("fileName"),
                            storedFileName = obj.getString("storedFileName"),
                            sizeBytes = obj.getLong("sizeBytes"),
                            mimeType = obj.optString("mimeType", "font/ttf")
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) return cursor.getString(idx)
                    }
                }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }
}
