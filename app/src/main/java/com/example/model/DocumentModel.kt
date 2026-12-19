package com.example.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import java.util.UUID
import kotlin.math.roundToInt

enum class PageSize(
    val label: String,
    val widthMm: Float,
    val heightMm: Float,
    val docxWidthTwips: Int,
    val docxHeightTwips: Int
) {
    A4("A4", 210f, 297f, 11906, 16838),
    LETTER("Letter", 215.9f, 279.4f, 12240, 15840),
    LEGAL("Legal", 215.9f, 355.6f, 12240, 20160)
}

enum class PageOrientation(val label: String) {
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape")
}

enum class GutterPosition(val label: String) {
    LEFT("Left"),
    TOP("Top")
}

data class PageMarginsMm(
    val top: Float = 25.4f,
    val bottom: Float = 25.4f,
    val left: Float = 25.4f,
    val right: Float = 25.4f
)

enum class MarginPreset(val label: String, val marginsMm: PageMarginsMm) {
    NARROW("Narrow", PageMarginsMm(12.7f, 12.7f, 12.7f, 12.7f)),
    NORMAL("Normal", PageMarginsMm(25.4f, 25.4f, 25.4f, 25.4f)),
    WIDE("Wide", PageMarginsMm(25.4f, 25.4f, 50.8f, 50.8f)),
    CUSTOM("Custom", PageMarginsMm(25.4f, 25.4f, 25.4f, 25.4f))
}

enum class ViewMode(val label: String) {
    PRINT_LAYOUT("Print Layout"),
    COMPACT_WEB("Web Layout")
}

enum class ParagraphKind(val label: String, val defaultFontSizeSp: Float, val isHeading: Boolean = false) {
    NORMAL("Normal", 12f, false),
    HEADING_1("Heading 1", 22f, true),
    HEADING_2("Heading 2", 17f, true),
    HEADING_3("Heading 3", 14f, true),
    BULLET("Bullet List", 12f, false),
    NUMBERED("Numbered List", 12f, false),
    QUOTE("Quote", 12f, false)
}

enum class BlockAlignment(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
    JUSTIFY("Justify");

    fun toComposeAlign(): TextAlign = when (this) {
        LEFT -> TextAlign.Start
        CENTER -> TextAlign.Center
        RIGHT -> TextAlign.End
        JUSTIFY -> TextAlign.Justify
    }
}

data class InlineStyle(
    val fontId: String? = null,
    val fontSizeSp: Float? = null,
    val bold: Boolean? = null,
    val italic: Boolean? = null,
    val underline: Boolean? = null,
    val strikethrough: Boolean? = null,
    val subscript: Boolean? = null,
    val superscript: Boolean? = null,
    val textColorHex: Long? = null,
    val highlightColorHex: Long? = null,
    val linkUrl: String? = null
) {
    fun isEmpty(): Boolean =
        fontId == null &&
            fontSizeSp == null &&
            bold == null &&
            italic == null &&
            underline == null &&
            strikethrough == null &&
            subscript == null &&
            superscript == null &&
            textColorHex == null &&
            highlightColorHex == null &&
            linkUrl == null

    fun mergeWith(override: InlineStyle): InlineStyle = InlineStyle(
        fontId = override.fontId ?: fontId,
        fontSizeSp = override.fontSizeSp ?: fontSizeSp,
        bold = override.bold ?: bold,
        italic = override.italic ?: italic,
        underline = override.underline ?: underline,
        strikethrough = override.strikethrough ?: strikethrough,
        subscript = override.subscript ?: subscript,
        superscript = override.superscript ?: superscript,
        textColorHex = override.textColorHex ?: textColorHex,
        highlightColorHex = override.highlightColorHex ?: highlightColorHex,
        linkUrl = override.linkUrl ?: linkUrl
    )
}

data class FormatSpan(
    val start: Int,
    val end: Int,
    val style: InlineStyle
)

data class TableCell(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val bold: Boolean = false,
    val fontId: String? = null,
    val textColorHex: Long? = null,
    val backgroundColorHex: Long? = null
)

sealed class DocumentBlock {
    abstract val id: String

    data class ParagraphBlock(
        override val id: String = UUID.randomUUID().toString(),
        val kind: ParagraphKind = ParagraphKind.NORMAL,
        val alignment: BlockAlignment = BlockAlignment.LEFT,
        val lineSpacing: Float = 1.25f,
        val text: String = "",
        val spans: List<FormatSpan> = emptyList()
    ) : DocumentBlock()

    data class TableBlock(
        override val id: String = UUID.randomUUID().toString(),
        val rows: List<List<TableCell>>
    ) : DocumentBlock()

    data class ImageBlock(
        override val id: String = UUID.randomUUID().toString(),
        val filePath: String,
        val caption: String = "",
        val widthFraction: Float = 0.85f
    ) : DocumentBlock()

    data class HorizontalRuleBlock(
        override val id: String = UUID.randomUUID().toString()
    ) : DocumentBlock()

    data class PageBreakBlock(
        override val id: String = UUID.randomUUID().toString()
    ) : DocumentBlock()
}

data class DocumentPageConfig(
    val pageSize: PageSize = PageSize.A4,
    val orientation: PageOrientation = PageOrientation.PORTRAIT,
    val marginPreset: MarginPreset = MarginPreset.NORMAL,
    val marginsMm: PageMarginsMm = MarginPreset.NORMAL.marginsMm,
    val gutterMm: Float = 0f,
    val gutterPosition: GutterPosition = GutterPosition.LEFT,
    val showHeaderFooter: Boolean = true,
    val headerText: String = "",
    val footerText: String = "",
    val viewMode: ViewMode = ViewMode.PRINT_LAYOUT,
    val zoomPercent: Int = 100
) {
    fun mmToTwips(mm: Float): Int = (mm * 56.6929f).roundToInt().coerceAtLeast(0)
}

data class DocumentContent(
    val blocks: List<DocumentBlock> = listOf(DocumentBlock.ParagraphBlock()),
    val pageConfig: DocumentPageConfig = DocumentPageConfig()
)

object SpanEngine {

    fun normalizeSpans(spans: List<FormatSpan>, textLength: Int): List<FormatSpan> {
        if (textLength <= 0 || spans.isEmpty()) return emptyList()
        val points = sortedSetOf(0, textLength)
        for (span in spans) {
            val s = span.start.coerceIn(0, textLength)
            val e = span.end.coerceIn(0, textLength)
            if (s < e && !span.style.isEmpty()) {
                points.add(s)
                points.add(e)
            }
        }
        val pts = points.toList()
        val result = mutableListOf<FormatSpan>()
        for (i in 0 until pts.size - 1) {
            val segStart = pts[i]
            val segEnd = pts[i + 1]
            if (segStart >= segEnd) continue
            var merged = InlineStyle()
            for (span in spans) {
                if (span.start <= segStart && span.end >= segEnd) {
                    merged = merged.mergeWith(span.style)
                }
            }
            if (!merged.isEmpty()) {
                val last = result.lastOrNull()
                if (last != null && last.end == segStart && last.style == merged) {
                    result[result.lastIndex] = last.copy(end = segEnd)
                } else {
                    result.add(FormatSpan(segStart, segEnd, merged))
                }
            }
        }
        return result
    }

    fun applyStyleToRange(
        spans: List<FormatSpan>,
        textLength: Int,
        rangeStart: Int,
        rangeEnd: Int,
        transform: (InlineStyle) -> InlineStyle
    ): List<FormatSpan> {
        val s = rangeStart.coerceIn(0, textLength)
        val e = rangeEnd.coerceIn(0, textLength)
        if (s >= e) return normalizeSpans(spans, textLength)

        val points = sortedSetOf(0, textLength, s, e)
        for (span in spans) {
            points.add(span.start.coerceIn(0, textLength))
            points.add(span.end.coerceIn(0, textLength))
        }
        val pts = points.toList()
        val out = mutableListOf<FormatSpan>()
        for (i in 0 until pts.size - 1) {
            val segStart = pts[i]
            val segEnd = pts[i + 1]
            if (segStart >= segEnd) continue
            var base = InlineStyle()
            for (span in spans) {
                if (span.start <= segStart && span.end >= segEnd) {
                    base = base.mergeWith(span.style)
                }
            }
            val finalStyle = if (segStart >= s && segEnd <= e) {
                transform(base)
            } else {
                base
            }
            if (!finalStyle.isEmpty()) {
                val last = out.lastOrNull()
                if (last != null && last.end == segStart && last.style == finalStyle) {
                    out[out.lastIndex] = last.copy(end = segEnd)
                } else {
                    out.add(FormatSpan(segStart, segEnd, finalStyle))
                }
            }
        }
        return out
    }

    fun adjustSpansForTextEdit(
        spans: List<FormatSpan>,
        oldLength: Int,
        prefixLen: Int,
        suffixLen: Int,
        insertedLen: Int,
        typingStyle: InlineStyle
    ): List<FormatSpan> {
        val newLength = prefixLen + insertedLen + suffixLen
        if (newLength <= 0) return emptyList()

        val deletedStart = prefixLen
        val deletedEnd = (oldLength - suffixLen).coerceAtLeast(deletedStart)
        val delta = insertedLen - (deletedEnd - deletedStart)

        val updated = mutableListOf<FormatSpan>()
        for (span in spans) {
            if (span.end <= deletedStart) {
                updated.add(span)
            } else if (span.start >= deletedEnd) {
                updated.add(span.copy(start = span.start + delta, end = span.end + delta))
            } else {
                val beforeEnd = deletedStart.coerceAtMost(span.end)
                if (span.start < beforeEnd) {
                    updated.add(span.copy(start = span.start, end = beforeEnd))
                }
                val afterStart = deletedEnd.coerceAtLeast(span.start)
                if (afterStart < span.end) {
                    updated.add(span.copy(start = afterStart + delta, end = span.end + delta))
                }
            }
        }

        if (insertedLen > 0 && !typingStyle.isEmpty()) {
            updated.add(FormatSpan(prefixLen, prefixLen + insertedLen, typingStyle))
        }

        return normalizeSpans(updated, newLength)
    }

    fun styleAt(spans: List<FormatSpan>, pos: Int, textLength: Int): InlineStyle {
        if (textLength <= 0 || spans.isEmpty()) return InlineStyle()
        val probe = if (pos > 0) (pos - 1).coerceIn(0, textLength - 1) else 0
        var result = InlineStyle()
        for (span in spans) {
            if (probe >= span.start && probe < span.end) {
                result = result.mergeWith(span.style)
            }
        }
        return result
    }

    fun splitParagraphAt(
        block: DocumentBlock.ParagraphBlock,
        index: Int
    ): Pair<DocumentBlock.ParagraphBlock, DocumentBlock.ParagraphBlock> {
        val safeIdx = index.coerceIn(0, block.text.length)
        val leftText = block.text.substring(0, safeIdx)
        val rightText = block.text.substring(safeIdx)

        val leftSpans = block.spans.mapNotNull { span ->
            val s = span.start.coerceAtMost(safeIdx)
            val e = span.end.coerceAtMost(safeIdx)
            if (s < e) FormatSpan(s, e, span.style) else null
        }
        val rightSpans = block.spans.mapNotNull { span ->
            val s = (span.start - safeIdx).coerceAtLeast(0)
            val e = (span.end - safeIdx).coerceAtLeast(0)
            if (s < e) FormatSpan(s, e, span.style) else null
        }

        val leftBlock = block.copy(
            text = leftText,
            spans = normalizeSpans(leftSpans, leftText.length)
        )
        val nextKind = when (block.kind) {
            ParagraphKind.HEADING_1, ParagraphKind.HEADING_2, ParagraphKind.HEADING_3, ParagraphKind.QUOTE -> ParagraphKind.NORMAL
            ParagraphKind.BULLET, ParagraphKind.NUMBERED -> block.kind
            ParagraphKind.NORMAL -> ParagraphKind.NORMAL
        }
        val rightBlock = DocumentBlock.ParagraphBlock(
            kind = nextKind,
            alignment = block.alignment,
            lineSpacing = block.lineSpacing,
            text = rightText,
            spans = normalizeSpans(rightSpans, rightText.length)
        )
        return leftBlock to rightBlock
    }

    fun mergeParagraphs(
        first: DocumentBlock.ParagraphBlock,
        second: DocumentBlock.ParagraphBlock
    ): DocumentBlock.ParagraphBlock {
        val offset = first.text.length
        val mergedText = first.text + second.text
        val shiftedSecond = second.spans.map {
            FormatSpan(it.start + offset, it.end + offset, it.style)
        }
        return first.copy(
            text = mergedText,
            spans = normalizeSpans(first.spans + shiftedSecond, mergedText.length)
        )
    }

    fun buildAnnotatedString(
        block: DocumentBlock.ParagraphBlock,
        defaultFontId: String,
        fontResolver: (String) -> FontFamily
    ): AnnotatedString = buildAnnotatedString {
        append(block.text)
        val baseSize = block.kind.defaultFontSizeSp
        val baseBold = block.kind.isHeading
        val baseItalic = block.kind == ParagraphKind.QUOTE
        val baseColor = if (block.kind == ParagraphKind.QUOTE) Color(0xFF334155) else Color(0xFF111827)

        addStyle(
            style = SpanStyle(
                fontFamily = fontResolver(defaultFontId),
                fontSize = baseSize.sp,
                fontWeight = if (baseBold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (baseItalic) FontStyle.Italic else FontStyle.Normal,
                color = baseColor
            ),
            start = 0,
            end = block.text.length
        )

        for (span in block.spans) {
            val s = span.start.coerceIn(0, block.text.length)
            val e = span.end.coerceIn(0, block.text.length)
            if (s >= e) continue
            val st = span.style
            val isLink = !st.linkUrl.isNullOrBlank()
            val decorations = buildList {
                if (st.underline == true || isLink) add(TextDecoration.Underline)
                if (st.strikethrough == true) add(TextDecoration.LineThrough)
            }
            val textDecoration = if (decorations.isEmpty()) null else TextDecoration.combine(decorations)

            val baseline = when {
                st.superscript == true -> BaselineShift.Superscript
                st.subscript == true -> BaselineShift.Subscript
                else -> null
            }
            val effectiveSize: TextUnit = when {
                st.fontSizeSp != null && (st.superscript == true || st.subscript == true) -> (st.fontSizeSp * 0.72f).sp
                st.superscript == true || st.subscript == true -> (baseSize * 0.72f).sp
                st.fontSizeSp != null -> st.fontSizeSp.sp
                else -> TextUnit.Unspecified
            }

            addStyle(
                style = SpanStyle(
                    fontFamily = st.fontId?.let(fontResolver),
                    fontSize = effectiveSize,
                    fontWeight = when (st.bold) {
                        true -> FontWeight.Bold
                        false -> FontWeight.Normal
                        null -> null
                    },
                    fontStyle = when (st.italic) {
                        true -> FontStyle.Italic
                        false -> FontStyle.Normal
                        null -> null
                    },
                    baselineShift = baseline,
                    textDecoration = textDecoration,
                    color = when {
                        st.textColorHex != null -> Color(st.textColorHex)
                        isLink -> Color(0xFF1D4ED8)
                        else -> Color.Unspecified
                    },
                    background = st.highlightColorHex?.let { Color(it) } ?: Color.Unspecified
                ),
                start = s,
                end = e
            )
        }
    }
}
