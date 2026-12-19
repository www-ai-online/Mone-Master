package com.example.editor

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import com.example.model.DocumentBlock
import com.example.model.ParagraphType
import com.example.model.TextRunSpan
import com.example.model.TypingStyle

object RichTextSpanEngine {

    fun buildAnnotatedString(
        text: String,
        spans: List<TextRunSpan>,
        baseFontSizePt: Int,
        baseBold: Boolean,
        resolveFontFamily: (String?) -> FontFamily
    ): AnnotatedString {
        return buildAnnotatedString {
            append(text)
            if (baseBold || baseFontSizePt != 15) {
                addStyle(
                    SpanStyle(
                        fontWeight = if (baseBold) FontWeight.Bold else FontWeight.Normal,
                        fontSize = baseFontSizePt.sp,
                        fontFamily = resolveFontFamily(null)
                    ),
                    0,
                    text.length
                )
            }
            spans.forEach { span ->
                val s = span.start.coerceIn(0, text.length)
                val e = span.end.coerceIn(0, text.length)
                if (s < e) {
                    val decorations = buildList {
                        if (span.underline) add(TextDecoration.Underline)
                        if (span.strike) add(TextDecoration.LineThrough)
                    }
                    val style = SpanStyle(
                        fontFamily = span.fontFamily?.let(resolveFontFamily),
                        fontSize = span.fontSizePt?.sp ?: androidx.compose.ui.unit.TextUnit.Unspecified,
                        fontWeight = if (span.bold) FontWeight.Bold else if (baseBold) FontWeight.Bold else null,
                        fontStyle = if (span.italic) FontStyle.Italic else null,
                        textDecoration = if (decorations.isNotEmpty()) TextDecoration.combine(decorations) else null,
                        color = span.textColorHex?.let(::parseColorOrNull) ?: Color.Unspecified,
                        background = span.highlightHex?.takeIf { it != "transparent" }?.let(::parseColorOrNull)
                            ?: Color.Unspecified
                    )
                    addStyle(style, s, e)
                }
            }
        }
    }

    /**
     * Adjusts span offsets after user typing or deletion without destroying existing formatting.
     * Newly inserted characters inherit [typingStyle].
     */
    fun adjustSpansForTextEdit(
        oldText: String,
        newText: String,
        oldSpans: List<TextRunSpan>,
        typingStyle: TypingStyle
    ): List<TextRunSpan> {
        if (oldText == newText) return oldSpans
        if (newText.isEmpty()) return emptyList()

        // Find common prefix and suffix
        var prefix = 0
        val minLen = minOf(oldText.length, newText.length)
        while (prefix < minLen && oldText[prefix] == newText[prefix]) {
            prefix++
        }
        var oldSuffix = oldText.length
        var newSuffix = newText.length
        while (oldSuffix > prefix && newSuffix > prefix && oldText[oldSuffix - 1] == newText[newSuffix - 1]) {
            oldSuffix--
            newSuffix--
        }

        val removedCount = oldSuffix - prefix
        val insertedCount = newSuffix - prefix
        val delta = insertedCount - removedCount

        val updated = mutableListOf<TextRunSpan>()
        for (span in oldSpans) {
            if (span.end <= prefix) {
                updated.add(span)
            } else if (span.start >= oldSuffix) {
                val ns = (span.start + delta).coerceIn(0, newText.length)
                val ne = (span.end + delta).coerceIn(0, newText.length)
                if (ns < ne) updated.add(span.copy(start = ns, end = ne))
            } else {
                // Overlaps edit region
                if (span.start < prefix) {
                    updated.add(span.copy(end = prefix))
                }
                if (span.end > oldSuffix) {
                    val ns = (oldSuffix + delta).coerceIn(0, newText.length)
                    val ne = (span.end + delta).coerceIn(0, newText.length)
                    if (ns < ne) updated.add(span.copy(start = ns, end = ne))
                }
            }
        }

        if (insertedCount > 0) {
            val hasCustomStyle = typingStyle.bold ||
                typingStyle.italic ||
                typingStyle.underline ||
                typingStyle.strike ||
                typingStyle.fontFamily != "Inter" ||
                typingStyle.fontSizePt != 15 ||
                typingStyle.textColorHex != "#111827" ||
                typingStyle.highlightHex != null

            if (hasCustomStyle) {
                updated.add(
                    TextRunSpan(
                        start = prefix,
                        end = prefix + insertedCount,
                        fontFamily = typingStyle.fontFamily,
                        fontSizePt = typingStyle.fontSizePt,
                        bold = typingStyle.bold,
                        italic = typingStyle.italic,
                        underline = typingStyle.underline,
                        strike = typingStyle.strike,
                        textColorHex = typingStyle.textColorHex,
                        highlightHex = typingStyle.highlightHex
                    )
                )
            }
        }

        return normalizeSpans(updated, newText.length)
    }

    /**
     * Applies or toggles a formatting attribute over [rangeStart, rangeEnd) by decomposing
     * overlapping spans into crisp non-overlapping segments.
     */
    fun applyStyleToRange(
        textLength: Int,
        existingSpans: List<TextRunSpan>,
        rangeStart: Int,
        rangeEnd: Int,
        transform: (TextRunSpan) -> TextRunSpan
    ): List<TextRunSpan> {
        val s = rangeStart.coerceIn(0, textLength)
        val e = rangeEnd.coerceIn(0, textLength)
        if (s >= e) return existingSpans

        val boundaries = sortedSetOf(0, s, e, textLength)
        existingSpans.forEach {
            boundaries.add(it.start.coerceIn(0, textLength))
            boundaries.add(it.end.coerceIn(0, textLength))
        }
        val points = boundaries.toList()
        val result = mutableListOf<TextRunSpan>()

        for (i in 0 until points.size - 1) {
            val segStart = points[i]
            val segEnd = points[i + 1]
            if (segStart >= segEnd) continue

            val base = mergedSpanAt(existingSpans, segStart, segEnd)
            val finalSpan = if (segStart >= s && segEnd <= e) {
                transform(base)
            } else {
                base
            }
            if (!isDefaultSpan(finalSpan)) {
                result.add(finalSpan)
            }
        }
        return normalizeSpans(result, textLength)
    }

    fun sliceSpans(spans: List<TextRunSpan>, from: Int, to: Int): List<TextRunSpan> {
        if (from >= to) return emptyList()
        return spans.mapNotNull { span ->
            val s = maxOf(span.start, from) - from
            val e = minOf(span.end, to) - from
            if (s < e) span.copy(start = s, end = e) else null
        }
    }

    fun shiftSpans(spans: List<TextRunSpan>, offset: Int): List<TextRunSpan> {
        return spans.map { it.copy(start = it.start + offset, end = it.end + offset) }
    }

    fun styleAtPosition(spans: List<TextRunSpan>, pos: Int, fallbackFontSizePt: Int, fallbackBold: Boolean): TypingStyle {
        val probe = (pos - 1).coerceAtLeast(0)
        val active = spans.lastOrNull { probe in it.start until it.end }
            ?: spans.lastOrNull { pos in it.start..it.end }
        return if (active != null) {
            TypingStyle(
                fontFamily = active.fontFamily ?: "Inter",
                fontSizePt = active.fontSizePt ?: fallbackFontSizePt,
                bold = active.bold || fallbackBold,
                italic = active.italic,
                underline = active.underline,
                strike = active.strike,
                textColorHex = active.textColorHex ?: "#111827",
                highlightHex = active.highlightHex
            )
        } else {
            TypingStyle(
                fontSizePt = fallbackFontSizePt,
                bold = fallbackBold
            )
        }
    }

    fun isRangeAllStyled(
        spans: List<TextRunSpan>,
        start: Int,
        end: Int,
        predicate: (TextRunSpan) -> Boolean
    ): Boolean {
        if (start >= end) return false
        val points = sortedSetOf(start, end)
        spans.forEach {
            if (it.start in start..end) points.add(it.start)
            if (it.end in start..end) points.add(it.end)
        }
        val list = points.toList()
        for (i in 0 until list.size - 1) {
            val segStart = list[i]
            val segEnd = list[i + 1]
            val merged = mergedSpanAt(spans, segStart, segEnd)
            if (!predicate(merged)) return false
        }
        return true
    }

    fun resolveRunsForExport(text: String, spans: List<TextRunSpan>, defaultBold: Boolean = false, defaultSizePt: Int = 0): List<TextRunSpan> {
        if (text.isEmpty()) return emptyList()
        val points = sortedSetOf(0, text.length)
        spans.forEach {
            points.add(it.start.coerceIn(0, text.length))
            points.add(it.end.coerceIn(0, text.length))
        }
        val pts = points.toList()
        val out = mutableListOf<TextRunSpan>()
        for (i in 0 until pts.size - 1) {
            val s = pts[i]
            val e = pts[i + 1]
            if (s < e) {
                val m = mergedSpanAt(spans, s, e)
                out.add(
                    m.copy(
                        bold = m.bold || defaultBold,
                        fontSizePt = m.fontSizePt ?: defaultSizePt.takeIf { it > 0 }
                    )
                )
            }
        }
        return out
    }

    fun countStats(blocks: List<DocumentBlock>): Pair<Int, Int> {
        val sb = StringBuilder()
        blocks.forEach { block ->
            when (block) {
                is DocumentBlock.Paragraph -> {
                    if (sb.isNotEmpty()) sb.append('\n')
                    sb.append(block.text)
                }
                is DocumentBlock.Table -> {
                    block.rows.forEach { row ->
                        row.forEach { cell ->
                            if (sb.isNotEmpty()) sb.append(' ')
                            sb.append(cell.text)
                        }
                    }
                }
                is DocumentBlock.HorizontalRule, is DocumentBlock.PageBreak -> Unit
            }
        }
        val raw = sb.toString()
        val trimmed = raw.trim()
        val words = if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).size
        return words to raw.length
    }

    fun baseFontSizeForType(type: ParagraphType): Int = when (type) {
        ParagraphType.HEADING_1 -> 24
        ParagraphType.HEADING_2 -> 20
        ParagraphType.HEADING_3 -> 17
        else -> 15
    }

    fun baseBoldForType(type: ParagraphType): Boolean = when (type) {
        ParagraphType.HEADING_1, ParagraphType.HEADING_2, ParagraphType.HEADING_3 -> true
        else -> false
    }

    private fun mergedSpanAt(spans: List<TextRunSpan>, segStart: Int, segEnd: Int): TextRunSpan {
        var merged = TextRunSpan(start = segStart, end = segEnd)
        spans.forEach { sp ->
            if (sp.start <= segStart && sp.end >= segEnd) {
                merged = merged.copy(
                    fontFamily = sp.fontFamily ?: merged.fontFamily,
                    fontSizePt = sp.fontSizePt ?: merged.fontSizePt,
                    bold = merged.bold || sp.bold,
                    italic = merged.italic || sp.italic,
                    underline = merged.underline || sp.underline,
                    strike = merged.strike || sp.strike,
                    textColorHex = sp.textColorHex ?: merged.textColorHex,
                    highlightHex = sp.highlightHex ?: merged.highlightHex
                )
            }
        }
        return merged
    }

    private fun normalizeSpans(spans: List<TextRunSpan>, maxLen: Int): List<TextRunSpan> {
        val sorted = spans
            .mapNotNull {
                val s = it.start.coerceIn(0, maxLen)
                val e = it.end.coerceIn(0, maxLen)
                if (s < e && !isDefaultSpan(it)) it.copy(start = s, end = e) else null
            }
            .sortedWith(compareBy({ it.start }, { it.end }))

        val merged = mutableListOf<TextRunSpan>()
        for (item in sorted) {
            val last = merged.lastOrNull()
            if (last != null && last.end == item.start && hasSameStyle(last, item)) {
                merged[merged.lastIndex] = last.copy(end = item.end)
            } else {
                merged.add(item)
            }
        }
        return merged
    }

    private fun hasSameStyle(a: TextRunSpan, b: TextRunSpan): Boolean {
        return a.fontFamily == b.fontFamily &&
            a.fontSizePt == b.fontSizePt &&
            a.bold == b.bold &&
            a.italic == b.italic &&
            a.underline == b.underline &&
            a.strike == b.strike &&
            a.textColorHex == b.textColorHex &&
            a.highlightHex == b.highlightHex
    }

    private fun isDefaultSpan(s: TextRunSpan): Boolean {
        return s.fontFamily == null &&
            s.fontSizePt == null &&
            !s.bold &&
            !s.italic &&
            !s.underline &&
            !s.strike &&
            s.textColorHex == null &&
            s.highlightHex == null
    }

    fun parseColorOrNull(hex: String): Color? {
        return runCatching {
            Color(AndroidColor.parseColor(hex))
        }.getOrNull()
    }
}
