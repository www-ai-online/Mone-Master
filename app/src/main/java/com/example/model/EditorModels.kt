package com.example.model

import java.util.UUID

enum class RibbonTab(val title: String) {
    HOME("Home"),
    INSERT("Insert"),
    LAYOUT("Layout")
}

enum class PageSize(val label: String, val widthDp: Int, val minHeightDp: Int, val widthPts: Int, val heightPts: Int) {
    A4("A4 (210 × 297 mm)", 794, 1123, 595, 842),
    LETTER("Letter (8.5 × 11 in)", 816, 1056, 612, 792)
}

enum class MarginSize(val label: String, val paddingDp: Int, val marginPts: Int) {
    NORMAL("Normal", 40, 54),
    NARROW("Narrow", 20, 28),
    WIDE("Wide", 68, 84)
}

enum class SaveStatus {
    SAVED,
    SAVING
}

enum class ParagraphType {
    NORMAL,
    HEADING_1,
    HEADING_2,
    HEADING_3,
    BULLET,
    NUMBERED
}

enum class BlockAlignment(val wireName: String) {
    LEFT("left"),
    CENTER("center"),
    RIGHT("right"),
    JUSTIFY("justify")
}

data class TextRunSpan(
    val start: Int,
    val end: Int,
    val fontFamily: String? = null,
    val fontSizePt: Int? = null,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false,
    val textColorHex: String? = null,
    val highlightHex: String? = null
)

data class TypingStyle(
    val fontFamily: String = "Inter",
    val fontSizePt: Int = 15,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false,
    val textColorHex: String = "#111827",
    val highlightHex: String? = null
)

data class TableCellData(
    val id: String = UUID.randomUUID().toString(),
    val isHeader: Boolean = false,
    val alignment: BlockAlignment = BlockAlignment.LEFT,
    val text: String = "",
    val spans: List<TextRunSpan> = emptyList()
)

sealed interface DocumentBlock {
    val id: String

    data class Paragraph(
        override val id: String = UUID.randomUUID().toString(),
        val type: ParagraphType = ParagraphType.NORMAL,
        val alignment: BlockAlignment = BlockAlignment.LEFT,
        val text: String = "",
        val spans: List<TextRunSpan> = emptyList()
    ) : DocumentBlock

    data class Table(
        override val id: String = UUID.randomUUID().toString(),
        val rows: List<List<TableCellData>>
    ) : DocumentBlock

    data class HorizontalRule(
        override val id: String = UUID.randomUUID().toString()
    ) : DocumentBlock

    data class PageBreak(
        override val id: String = UUID.randomUUID().toString()
    ) : DocumentBlock
}

sealed interface FocusedTarget {
    data class Paragraph(val blockId: String, val selectionStart: Int, val selectionEnd: Int) : FocusedTarget
    data class TableCell(
        val blockId: String,
        val rowIndex: Int,
        val colIndex: Int,
        val selectionStart: Int,
        val selectionEnd: Int
    ) : FocusedTarget
}

data class CustomFontInfo(
    val id: String,
    val name: String,
    val fileName: String,
    val storedFileName: String,
    val sizeBytes: Long,
    val mimeType: String
) {
    val sizeLabel: String
        get() = if (sizeBytes < 1024L * 1024L) {
            String.format(java.util.Locale.US, "%.1f KB", sizeBytes / 1024.0)
        } else {
            String.format(java.util.Locale.US, "%.2f MB", sizeBytes / (1024.0 * 1024.0))
        }
}

data class FontOption(
    val name: String,
    val label: String,
    val isCustomFm: Boolean = false,
    val customFontId: String? = null
)

data class FontSizeOption(
    val pt: Int,
    val label: String
)

data class ActiveFormatting(
    val fontFamily: String = "Inter",
    val fontSizePt: Int = 15,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val isStrike: Boolean = false,
    val alignment: BlockAlignment = BlockAlignment.LEFT,
    val isBulletList: Boolean = false,
    val isNumberList: Boolean = false,
    val textColor: String = "#111827",
    val highlightColor: String = "#FEF08A"
)

data class ToastNotification(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val isError: Boolean = false
)

object EditorDefaults {
    val STANDARD_FONTS = listOf(
        FontOption("Inter", "Inter (Default)"),
        FontOption("Arial", "Arial"),
        FontOption("Times New Roman", "Times New Roman"),
        FontOption("Georgia", "Georgia"),
        FontOption("Courier New", "Courier New"),
        FontOption("Verdana", "Verdana"),
        FontOption("Trebuchet MS", "Trebuchet MS"),
        FontOption("Iskoola Pota", "Iskoola Pota (Sinhala)"),
        FontOption("Noto Sans Sinhala", "Noto Sans Sinhala")
    )

    val FONT_SIZES = listOf(
        FontSizeOption(10, "10pt"),
        FontSizeOption(13, "13pt"),
        FontSizeOption(15, "15pt"),
        FontSizeOption(18, "18pt"),
        FontSizeOption(24, "24pt"),
        FontSizeOption(32, "32pt"),
        FontSizeOption(48, "48pt")
    )

    val LINE_SPACINGS = listOf("1.0", "1.15", "1.5", "2.0", "2.5")

    val TEXT_COLOR_SWATCHES = listOf(
        "#111827", "#185ABD", "#DC2626", "#059669",
        "#7C3AED", "#D97706", "#0F766E", "#475569"
    )

    val HIGHLIGHT_COLOR_SWATCHES = listOf(
        "#FEF08A", "#BBF7D0", "#BFDBFE", "#FBCFE8",
        "#FED7AA", "#E9D5FF", "#E2E8F0", "transparent"
    )

    fun createDefaultDocument(): List<DocumentBlock> = listOf(
        DocumentBlock.Paragraph(
            type = ParagraphType.HEADING_1,
            text = "Welcome to DocuCraft Pro",
            spans = listOf(
                TextRunSpan(
                    start = 0,
                    end = 25,
                    fontSizePt = 24,
                    bold = true,
                    textColorHex = "#1E3A8A"
                )
            )
        ),
        DocumentBlock.Paragraph(
            type = ParagraphType.NORMAL,
            text = "A modern Word Processor built for seamless editing with custom Sinhala FM fonts (such as FMBindumathi, FM Abhaya, and DL-Araliya).",
            spans = listOf(
                TextRunSpan(start = 54, end = 77, bold = true),
                TextRunSpan(start = 87, end = 99, italic = true),
                TextRunSpan(start = 101, end = 110, italic = true),
                TextRunSpan(start = 116, end = 126, italic = true)
            )
        ),
        DocumentBlock.Paragraph(
            type = ParagraphType.NORMAL,
            text = "Tap \"FM Fonts\" in the ribbon bar to import your .ttf or .otf font files. Uploaded fonts are saved locally on your device and appear directly in the Font selector.",
            spans = listOf(
                TextRunSpan(start = 4, end = 14, bold = true),
                TextRunSpan(start = 48, end = 52, fontFamily = "Courier New", highlightHex = "#F1F5F9"),
                TextRunSpan(start = 56, end = 60, fontFamily = "Courier New", highlightHex = "#F1F5F9")
            )
        ),
        DocumentBlock.Paragraph(
            type = ParagraphType.BULLET,
            text = "Use Home for fonts, sizes, colors, alignment, and lists.",
            spans = listOf(TextRunSpan(start = 4, end = 8, bold = true))
        ),
        DocumentBlock.Paragraph(
            type = ParagraphType.BULLET,
            text = "Use Insert to add tables, horizontal lines, and page breaks.",
            spans = listOf(TextRunSpan(start = 4, end = 10, bold = true))
        ),
        DocumentBlock.Paragraph(
            type = ParagraphType.BULLET,
            text = "Use Layout to switch A4 / Letter page size and margins.",
            spans = listOf(TextRunSpan(start = 4, end = 10, bold = true))
        ),
        DocumentBlock.Paragraph(
            type = ParagraphType.BULLET,
            text = "Export directly to .DOCX, PDF / Print, .HTML, or .TXT.",
            spans = listOf(
                TextRunSpan(start = 19, end = 24, bold = true),
                TextRunSpan(start = 26, end = 37, bold = true),
                TextRunSpan(start = 39, end = 44, bold = true),
                TextRunSpan(start = 49, end = 53, bold = true)
            )
        )
    )
}
