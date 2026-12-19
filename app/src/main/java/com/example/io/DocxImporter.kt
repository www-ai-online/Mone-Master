package com.example.io

import com.example.model.BlockAlignment
import com.example.model.BuiltInFonts
import com.example.model.DocumentBlock
import com.example.model.DocumentContent
import com.example.model.DocumentPageConfig
import com.example.model.FontOption
import com.example.model.FormatSpan
import com.example.model.InlineStyle
import com.example.model.PageOrientation
import com.example.model.PageSize
import com.example.model.ParagraphKind
import com.example.model.SpanEngine
import com.example.model.TableCell
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.io.StringReader
import java.util.zip.ZipInputStream

object DocxImporter {

    fun importFromPlainText(text: String): DocumentContent {
        val normalized = text.replace("\r\n", "\n").replace("\r", "\n")
        val lines = normalized.split("\n")
        val blocks = if (lines.isEmpty()) {
            listOf(DocumentBlock.ParagraphBlock(text = ""))
        } else {
            lines.map { line ->
                DocumentBlock.ParagraphBlock(text = line)
            }
        }
        return DocumentContent(blocks = blocks, pageConfig = DocumentPageConfig())
    }

    fun importFromHtml(html: String): DocumentContent {
        val blocks = mutableListOf<DocumentBlock>()
        val cleaned = html
            .replace(Regex("(?is)<head>.*?</head>"), "")
            .replace(Regex("(?is)<style.*?</style>"), "")
            .replace(Regex("(?is)<script.*?</script>"), "")

        val blockRegex = Regex(
            "(?is)<(h1|h2|h3|blockquote|p|li|hr|table)(?:\\s[^>]*)?(?:/>|>(.*?)</\\1>)"
        )
        for (match in blockRegex.findAll(cleaned)) {
            val tag = match.groupValues[1].lowercase()
            val inner = match.groupValues[2]
            when (tag) {
                "hr" -> blocks.add(DocumentBlock.HorizontalRuleBlock())
                "h1" -> blocks.add(parseHtmlParagraph(inner, ParagraphKind.HEADING_1))
                "h2" -> blocks.add(parseHtmlParagraph(inner, ParagraphKind.HEADING_2))
                "h3" -> blocks.add(parseHtmlParagraph(inner, ParagraphKind.HEADING_3))
                "blockquote" -> blocks.add(parseHtmlParagraph(inner, ParagraphKind.QUOTE))
                "p" -> blocks.add(parseHtmlParagraph(inner, ParagraphKind.NORMAL))
                "li" -> {
                    val before = cleaned.substring(0, match.range.first).lowercase()
                    val lastOl = before.lastIndexOf("<ol")
                    val lastUl = before.lastIndexOf("<ul")
                    val kind = if (lastOl > lastUl) ParagraphKind.NUMBERED else ParagraphKind.BULLET
                    blocks.add(parseHtmlParagraph(inner, kind))
                }
                "table" -> {
                    val rowRegex = Regex("(?is)<tr[^>]*>(.*?)</tr>")
                    val cellRegex = Regex("(?is)<(td|th)[^>]*>(.*?)</\\1>")
                    val rows = mutableListOf<List<TableCell>>()
                    for (rMatch in rowRegex.findAll(inner)) {
                        val cells = cellRegex.findAll(rMatch.groupValues[1]).map { cMatch ->
                            val isHeader = cMatch.groupValues[1].equals("th", ignoreCase = true)
                            val cellText = stripHtmlTags(cMatch.groupValues[2])
                            TableCell(text = cellText, bold = isHeader)
                        }.toList()
                        if (cells.isNotEmpty()) rows.add(cells)
                    }
                    if (rows.isNotEmpty()) {
                        blocks.add(DocumentBlock.TableBlock(rows = rows))
                    }
                }
            }
        }
        if (blocks.isEmpty()) {
            val fallbackText = stripHtmlTags(cleaned).trim()
            blocks.add(DocumentBlock.ParagraphBlock(text = fallbackText))
        }
        return DocumentContent(blocks = blocks, pageConfig = DocumentPageConfig())
    }

    private fun parseHtmlParagraph(innerHtml: String, kind: ParagraphKind): DocumentBlock.ParagraphBlock {
        val textSb = StringBuilder()
        val spans = mutableListOf<FormatSpan>()
        var bold = 0
        var italic = 0
        var underline = 0
        var strike = 0
        var sub = 0
        var sup = 0

        val tokenRegex = Regex("(?is)(</?(?:b|strong|i|em|u|s|del|strike|sub|sup|br)[^>]*>)|([^<]+)")
        for (tok in tokenRegex.findAll(innerHtml)) {
            val tag = tok.groupValues[1]
            val txt = tok.groupValues[2]
            if (tag.isNotEmpty()) {
                val lower = tag.lowercase()
                when {
                    lower.startsWith("<b") || lower.startsWith("<strong") -> bold++
                    lower.startsWith("</b") || lower.startsWith("</strong") -> bold = (bold - 1).coerceAtLeast(0)
                    lower.startsWith("<i") || lower.startsWith("<em") -> italic++
                    lower.startsWith("</i") || lower.startsWith("</em") -> italic = (italic - 1).coerceAtLeast(0)
                    lower.startsWith("<u") -> underline++
                    lower.startsWith("</u") -> underline = (underline - 1).coerceAtLeast(0)
                    lower.startsWith("<s") && !lower.startsWith("<sub") && !lower.startsWith("<sup") -> strike++
                    lower.startsWith("<del") || lower.startsWith("<strike") -> strike++
                    lower.startsWith("</s") && !lower.startsWith("</sub") && !lower.startsWith("</sup") ->
                        strike = (strike - 1).coerceAtLeast(0)
                    lower.startsWith("</del") || lower.startsWith("</strike") ->
                        strike = (strike - 1).coerceAtLeast(0)
                    lower.startsWith("<sub") -> sub++
                    lower.startsWith("</sub") -> sub = (sub - 1).coerceAtLeast(0)
                    lower.startsWith("<sup") -> sup++
                    lower.startsWith("</sup") -> sup = (sup - 1).coerceAtLeast(0)
                    lower.startsWith("<br") -> textSb.append(" ")
                }
            } else if (txt.isNotEmpty()) {
                val decoded = decodeHtmlEntities(txt)
                val start = textSb.length
                textSb.append(decoded)
                val end = textSb.length
                if (start < end && (bold > 0 || italic > 0 || underline > 0 || strike > 0 || sub > 0 || sup > 0)) {
                    spans.add(
                        FormatSpan(
                            start = start,
                            end = end,
                            style = InlineStyle(
                                bold = if (bold > 0) true else null,
                                italic = if (italic > 0) true else null,
                                underline = if (underline > 0) true else null,
                                strikethrough = if (strike > 0) true else null,
                                subscript = if (sub > 0) true else null,
                                superscript = if (sup > 0) true else null
                            )
                        )
                    )
                }
            }
        }
        val text = textSb.toString()
        return DocumentBlock.ParagraphBlock(
            kind = kind,
            text = text,
            spans = SpanEngine.normalizeSpans(spans, text.length)
        )
    }

    private fun stripHtmlTags(html: String): String =
        decodeHtmlEntities(html.replace(Regex("<[^>]+>"), ""))

    private fun decodeHtmlEntities(s: String): String = s
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")

    fun importFromDocx(
        inputStream: InputStream,
        availableFonts: List<FontOption>
    ): DocumentContent {
        var documentXml: String? = null
        var numberingXml: String? = null

        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                when (entry.name) {
                    "word/document.xml" -> documentXml = zip.readBytes().toString(Charsets.UTF_8)
                    "word/numbering.xml" -> numberingXml = zip.readBytes().toString(Charsets.UTF_8)
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val docXml = documentXml ?: return DocumentContent()
        val numTypes = parseNumberingTypes(numberingXml)
        val (blocks, pageConfig) = parseDocumentXml(docXml, numTypes, availableFonts)
        return DocumentContent(
            blocks = blocks.ifEmpty { listOf(DocumentBlock.ParagraphBlock()) },
            pageConfig = pageConfig
        )
    }

    private fun parseNumberingTypes(numberingXml: String?): Map<String, ParagraphKind> {
        if (numberingXml == null) return emptyMap()
        val abstractFmt = mutableMapOf<String, String>()
        val numToAbstract = mutableMapOf<String, String>()
        try {
            val parser = newPullParser()
            parser.setInput(StringReader(numberingXml))
            var curAbstractId: String? = null
            var curNumId: String? = null
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    val name = parser.name.substringAfter(':')
                    when (name) {
                        "abstractNum" -> curAbstractId = parser.getAttributeValue(null, "w:abstractNumId")
                            ?: parser.getAttributeValue(null, "abstractNumId")
                        "numFmt" -> {
                            val fmt = parser.getAttributeValue(null, "w:val")
                                ?: parser.getAttributeValue(null, "val")
                            if (curAbstractId != null && fmt != null && !abstractFmt.containsKey(curAbstractId)) {
                                abstractFmt[curAbstractId] = fmt
                            }
                        }
                        "num" -> curNumId = parser.getAttributeValue(null, "w:numId")
                            ?: parser.getAttributeValue(null, "numId")
                        "abstractNumId" -> {
                            val ref = parser.getAttributeValue(null, "w:val")
                                ?: parser.getAttributeValue(null, "val")
                            if (curNumId != null && ref != null) {
                                numToAbstract[curNumId] = ref
                            }
                        }
                    }
                } else if (event == XmlPullParser.END_TAG) {
                    val name = parser.name.substringAfter(':')
                    if (name == "abstractNum") curAbstractId = null
                    if (name == "num") curNumId = null
                }
                event = parser.next()
            }
        } catch (_: Exception) {
        }
        val out = mutableMapOf<String, ParagraphKind>()
        for ((numId, absId) in numToAbstract) {
            val fmt = abstractFmt[absId]
            out[numId] = if (fmt == "bullet") ParagraphKind.BULLET else ParagraphKind.NUMBERED
        }
        return out
    }

    private fun parseDocumentXml(
        xml: String,
        numTypes: Map<String, ParagraphKind>,
        availableFonts: List<FontOption>
    ): Pair<List<DocumentBlock>, DocumentPageConfig> {
        val blocks = mutableListOf<DocumentBlock>()
        var pageSize = PageSize.A4
        var orientation = PageOrientation.PORTRAIT
        val parser = newPullParser()
        parser.setInput(StringReader(xml))

        var inTable = false
        val tableRows = mutableListOf<MutableList<TableCell>>()
        var currentRow: MutableList<TableCell>? = null
        var inTableCell = false
        var cellText = StringBuilder()
        var cellBold = false

        var inParagraph = false
        var pKind = ParagraphKind.NORMAL
        var pAlign = BlockAlignment.LEFT
        var pLineSpacing = 1.25f
        var pHasBottomBorder = false
        var pHasPageBreak = false
        val pText = StringBuilder()
        val pSpans = mutableListOf<FormatSpan>()

        var inRun = false
        var rStyle = InlineStyle()
        val rText = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.substringAfter(':')
                    when (tag) {
                        "pgSz" -> {
                            val w = attr(parser, "w")?.toIntOrNull()
                            val h = attr(parser, "h")?.toIntOrNull()
                            val orient = attr(parser, "orient")?.lowercase()
                            if (orient == "landscape" || (w != null && h != null && w > h)) {
                                orientation = PageOrientation.LANDSCAPE
                            }
                            if (w != null && h != null) {
                                val longSide = maxOf(w, h)
                                pageSize = when {
                                    longSide >= 19000 -> PageSize.LEGAL
                                    longSide <= 16200 -> PageSize.LETTER
                                    else -> PageSize.A4
                                }
                            }
                        }
                        "tbl" -> {
                            inTable = true
                            tableRows.clear()
                        }
                        "tr" -> if (inTable) {
                            currentRow = mutableListOf()
                        }
                        "tc" -> if (inTable) {
                            inTableCell = true
                            cellText = StringBuilder()
                            cellBold = false
                        }
                        "p" -> if (!inTable) {
                            inParagraph = true
                            pKind = ParagraphKind.NORMAL
                            pAlign = BlockAlignment.LEFT
                            pLineSpacing = 1.25f
                            pHasBottomBorder = false
                            pHasPageBreak = false
                            pText.clear()
                            pSpans.clear()
                        }
                        "pStyle" -> if (inParagraph) {
                            val v = attr(parser, "val")?.lowercase().orEmpty()
                            pKind = when {
                                v.contains("heading1") || v == "1" -> ParagraphKind.HEADING_1
                                v.contains("heading2") || v == "2" -> ParagraphKind.HEADING_2
                                v.contains("heading3") || v == "3" -> ParagraphKind.HEADING_3
                                v.contains("quote") -> ParagraphKind.QUOTE
                                else -> pKind
                            }
                        }
                        "numId" -> if (inParagraph) {
                            val v = attr(parser, "val")
                            if (v != null && v != "0") {
                                pKind = numTypes[v] ?: ParagraphKind.BULLET
                            }
                        }
                        "jc" -> if (inParagraph) {
                            pAlign = when (attr(parser, "val")?.lowercase()) {
                                "center" -> BlockAlignment.CENTER
                                "right" -> BlockAlignment.RIGHT
                                "both", "distribute" -> BlockAlignment.JUSTIFY
                                else -> BlockAlignment.LEFT
                            }
                        }
                        "spacing" -> if (inParagraph) {
                            val lineAttr = attr(parser, "line")?.toFloatOrNull()
                            if (lineAttr != null && lineAttr >= 200f) {
                                pLineSpacing = (lineAttr / 240f).coerceIn(1.0f, 2.5f)
                            }
                        }
                        "bottom" -> if (inParagraph) {
                            val v = attr(parser, "val")
                            if (v != null && v != "none" && v != "nil") {
                                pHasBottomBorder = true
                            }
                        }
                        "r" -> {
                            inRun = true
                            rStyle = InlineStyle()
                            rText.clear()
                        }
                        "rFonts" -> if (inRun) {
                            val fName = attr(parser, "ascii") ?: attr(parser, "hAnsi") ?: attr(parser, "cs")
                            if (!fName.isNullOrBlank()) {
                                val matched = matchFontId(fName, availableFonts)
                                if (matched != null) {
                                    rStyle = rStyle.copy(fontId = matched)
                                }
                            }
                        }
                        "b" -> if (inRun) {
                            val v = attr(parser, "val")
                            if (v != "0" && v != "false") {
                                rStyle = rStyle.copy(bold = true)
                                if (inTableCell) cellBold = true
                            }
                        }
                        "i" -> if (inRun) {
                            val v = attr(parser, "val")
                            if (v != "0" && v != "false") rStyle = rStyle.copy(italic = true)
                        }
                        "u" -> if (inRun) {
                            val v = attr(parser, "val")
                            if (v != "none") rStyle = rStyle.copy(underline = true)
                        }
                        "strike" -> if (inRun) {
                            val v = attr(parser, "val")
                            if (v != "0" && v != "false") rStyle = rStyle.copy(strikethrough = true)
                        }
                        "vertAlign" -> if (inRun) {
                            when (attr(parser, "val")?.lowercase()) {
                                "superscript" -> rStyle = rStyle.copy(superscript = true, subscript = false)
                                "subscript" -> rStyle = rStyle.copy(subscript = true, superscript = false)
                            }
                        }
                        "sz" -> if (inRun) {
                            val halfPts = attr(parser, "val")?.toFloatOrNull()
                            if (halfPts != null && halfPts > 0f) {
                                rStyle = rStyle.copy(fontSizeSp = (halfPts / 2f).coerceIn(8f, 72f))
                            }
                        }
                        "color" -> if (inRun) {
                            val hex = attr(parser, "val")
                            if (hex != null && hex != "auto" && hex.length == 6) {
                                hex.toLongOrNull(16)?.let { rgb ->
                                    rStyle = rStyle.copy(textColorHex = 0xFF000000L or rgb)
                                }
                            }
                        }
                        "highlight" -> if (inRun) {
                            val h = wordHighlightToHex(attr(parser, "val"))
                            if (h != null) rStyle = rStyle.copy(highlightColorHex = h)
                        }
                        "shd" -> if (inRun) {
                            val fill = attr(parser, "fill")
                            if (fill != null && fill != "auto" && fill.length == 6) {
                                fill.toLongOrNull(16)?.let { rgb ->
                                    rStyle = rStyle.copy(highlightColorHex = 0xFF000000L or rgb)
                                }
                            }
                        }
                        "br" -> if (inRun && attr(parser, "type") == "page") {
                            pHasPageBreak = true
                        }
                        "t" -> if (inRun) {
                            val textVal = parser.nextText()
                            rText.append(textVal)
                        }
                        "tab" -> if (inRun) rText.append("    ")
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.substringAfter(':')
                    when (tag) {
                        "r" -> {
                            val runStr = rText.toString()
                            if (inTableCell) {
                                cellText.append(runStr)
                            } else if (inParagraph && runStr.isNotEmpty()) {
                                val start = pText.length
                                pText.append(runStr)
                                val end = pText.length
                                if (!rStyle.isEmpty()) {
                                    pSpans.add(FormatSpan(start, end, rStyle))
                                }
                            }
                            inRun = false
                        }
                        "p" -> if (inParagraph && !inTable) {
                            val textStr = pText.toString()
                            when {
                                pHasPageBreak && textStr.isBlank() -> {
                                    blocks.add(DocumentBlock.PageBreakBlock())
                                }
                                pHasBottomBorder && textStr.isBlank() -> {
                                    blocks.add(DocumentBlock.HorizontalRuleBlock())
                                }
                                else -> {
                                    blocks.add(
                                        DocumentBlock.ParagraphBlock(
                                            kind = pKind,
                                            alignment = pAlign,
                                            lineSpacing = pLineSpacing,
                                            text = textStr,
                                            spans = SpanEngine.normalizeSpans(pSpans, textStr.length)
                                        )
                                    )
                                    if (pHasPageBreak) blocks.add(DocumentBlock.PageBreakBlock())
                                }
                            }
                            inParagraph = false
                        }
                        "tc" -> if (inTableCell) {
                            currentRow?.add(
                                TableCell(
                                    text = cellText.toString().trim(),
                                    bold = cellBold
                                )
                            )
                            inTableCell = false
                        }
                        "tr" -> if (inTable) {
                            currentRow?.let { if (it.isNotEmpty()) tableRows.add(it) }
                            currentRow = null
                        }
                        "tbl" -> if (inTable) {
                            if (tableRows.isNotEmpty()) {
                                blocks.add(DocumentBlock.TableBlock(rows = tableRows.map { it.toList() }))
                            }
                            inTable = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return blocks to DocumentPageConfig(pageSize = pageSize, orientation = orientation)
    }

    private fun attr(parser: XmlPullParser, localName: String): String? {
        return parser.getAttributeValue(null, "w:$localName")
            ?: parser.getAttributeValue(null, localName)
            ?: (0 until parser.attributeCount)
                .firstOrNull { parser.getAttributeName(it).substringAfter(':') == localName }
                ?.let { parser.getAttributeValue(it) }
    }

    private fun matchFontId(name: String, availableFonts: List<FontOption>): String? {
        val lower = name.trim().lowercase()
        val match = availableFonts.firstOrNull {
            it.displayName.lowercase() == lower ||
                it.docxName.lowercase() == lower ||
                it.displayName.lowercase().contains(lower) ||
                lower.contains(it.displayName.lowercase())
        }
        return match?.id ?: BuiltInFonts.options.firstOrNull {
            it.docxName.lowercase() == lower
        }?.id
    }

    private fun wordHighlightToHex(name: String?): Long? = when (name?.lowercase()) {
        "yellow" -> 0xFFFEF08AL
        "green" -> 0xFFBBF7D0L
        "cyan" -> 0xFFA5F3FCL
        "magenta" -> 0xFFFBCFE8L
        "blue" -> 0xFFBFDBFEL
        "red" -> 0xFFFECACAL
        "lightgray", "darkgray" -> 0xFFE2E8F0L
        else -> null
    }

    private fun newPullParser(): XmlPullParser =
        XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
        }.newPullParser()
}
