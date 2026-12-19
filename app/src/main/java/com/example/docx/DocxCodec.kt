package com.example.docx

import android.util.Xml
import com.example.editor.RichTextSpanEngine
import com.example.model.BlockAlignment
import com.example.model.DocumentBlock
import com.example.model.MarginSize
import com.example.model.PageSize
import com.example.model.ParagraphType
import com.example.model.TableCellData
import com.example.model.TextRunSpan
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Pure-Kotlin OOXML (.docx) reader and writer operating directly on DocumentBlock models.
 */
object DocxCodec {

    fun writeDocx(
        outputStream: OutputStream,
        blocks: List<DocumentBlock>,
        pageSize: PageSize,
        marginSize: MarginSize,
        lineSpacing: String
    ) {
        val documentXml = buildDocumentXml(blocks, pageSize, marginSize, lineSpacing)

        ZipOutputStream(outputStream).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", CONTENT_TYPES_XML)
            writeZipEntry(zip, "_rels/.rels", ROOT_RELS_XML)
            writeZipEntry(zip, "word/_rels/document.xml.rels", DOCUMENT_RELS_XML)
            writeZipEntry(zip, "word/styles.xml", STYLES_XML)
            writeZipEntry(zip, "word/numbering.xml", NUMBERING_XML)
            writeZipEntry(zip, "word/document.xml", documentXml)
        }
    }

    fun readDocxAsBlocks(inputStream: InputStream): List<DocumentBlock> {
        var documentXmlBytes: ByteArray? = null
        var numberingXmlBytes: ByteArray? = null

        ZipInputStream(inputStream).use { zip ->
            var entry: ZipEntry? = zip.nextEntry
            while (entry != null) {
                when (entry.name) {
                    "word/document.xml" -> documentXmlBytes = zip.readBytes()
                    "word/numbering.xml" -> numberingXmlBytes = zip.readBytes()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val docBytes = documentXmlBytes ?: error("Invalid DOCX file: word/document.xml not found.")
        val orderedNumIds = numberingXmlBytes?.let { parseOrderedNumIds(it) } ?: emptySet()
        return parseDocumentXmlToBlocks(docBytes, orderedNumIds)
    }

    private fun writeZipEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildDocumentXml(
        blocks: List<DocumentBlock>,
        pageSize: PageSize,
        marginSize: MarginSize,
        lineSpacing: String
    ): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append(
            """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">"""
        )
        sb.append("<w:body>")

        val lineTwips = ((lineSpacing.toDoubleOrNull() ?: 1.5) * 240).toInt().coerceIn(240, 720)

        if (blocks.isEmpty()) {
            sb.append("<w:p><w:r><w:t></w:t></w:r></w:p>")
        } else {
            blocks.forEach { block ->
                when (block) {
                    is DocumentBlock.Paragraph -> appendParagraphXml(sb, block, lineTwips)
                    is DocumentBlock.HorizontalRule -> {
                        sb.append(
                            """<w:p><w:pPr><w:pBdr><w:bottom w:val="single" w:sz="8" w:space="1" w:color="CBD5E1"/></w:pBdr></w:pPr></w:p>"""
                        )
                    }
                    is DocumentBlock.PageBreak -> {
                        sb.append("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                    }
                    is DocumentBlock.Table -> appendTableXml(sb, block, lineTwips)
                }
            }
        }

        val (pgW, pgH) = when (pageSize) {
            PageSize.A4 -> 11906 to 16838
            PageSize.LETTER -> 12240 to 15840
        }
        val marginTwips = when (marginSize) {
            MarginSize.NARROW -> 720
            MarginSize.NORMAL -> 1440
            MarginSize.WIDE -> 2160
        }

        sb.append(
            """<w:sectPr><w:pgSz w:w="$pgW" w:h="$pgH"/><w:pgMar w:top="$marginTwips" w:right="$marginTwips" w:bottom="$marginTwips" w:left="$marginTwips" w:header="720" w:footer="720" w:gutter="0"/></w:sectPr>"""
        )
        sb.append("</w:body></w:document>")
        return sb.toString()
    }

    private fun appendParagraphXml(
        sb: StringBuilder,
        block: DocumentBlock.Paragraph,
        lineTwips: Int
    ) {
        val styleId = when (block.type) {
            ParagraphType.HEADING_1 -> "Heading1"
            ParagraphType.HEADING_2 -> "Heading2"
            ParagraphType.HEADING_3 -> "Heading3"
            ParagraphType.BULLET, ParagraphType.NUMBERED -> "ListParagraph"
            ParagraphType.NORMAL -> null
        }
        val numId = when (block.type) {
            ParagraphType.BULLET -> 1
            ParagraphType.NUMBERED -> 2
            else -> null
        }

        val align = mapAlignToWord(block.alignment)
        sb.append("<w:p><w:pPr>")
        if (styleId != null) {
            sb.append("""<w:pStyle w:val="$styleId"/>""")
        }
        if (numId != null) {
            sb.append("""<w:numPr><w:ilvl w:val="0"/><w:numId w:val="$numId"/></w:numPr>""")
        }
        sb.append("""<w:spacing w:after="120" w:line="$lineTwips" w:lineRule="auto"/>""")
        if (align != "left") {
            sb.append("""<w:jc w:val="$align"/>""")
        }
        sb.append("</w:pPr>")

        val runs = RichTextSpanEngine.resolveRunsForExport(
            text = block.text,
            spans = block.spans,
            defaultBold = RichTextSpanEngine.baseBoldForType(block.type),
            defaultSizePt = RichTextSpanEngine.baseFontSizeForType(block.type)
        )
        runs.forEach { run ->
            appendRunXml(sb, block.text.substring(run.start, run.end), run)
        }
        sb.append("</w:p>")
    }

    private fun appendTableXml(sb: StringBuilder, table: DocumentBlock.Table, lineTwips: Int) {
        if (table.rows.isEmpty()) return

        sb.append("<w:tbl>")
        sb.append(
            """<w:tblPr><w:tblW w:w="5000" w:type="pct"/><w:tblBorders>""" +
                """<w:top w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>""" +
                """<w:left w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>""" +
                """<w:bottom w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>""" +
                """<w:right w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>""" +
                """<w:insideH w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>""" +
                """<w:insideV w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>""" +
                """</w:tblBorders></w:tblPr>"""
        )

        table.rows.forEach { row ->
            sb.append("<w:tr>")
            row.forEach { cell ->
                val align = mapAlignToWord(cell.alignment)
                sb.append("<w:tc><w:tcPr>")
                if (cell.isHeader) {
                    sb.append("""<w:shd w:val="clear" w:color="auto" w:fill="F1F5F9"/>""")
                }
                sb.append("""<w:tcMar><w:top w:w="100" w:type="dxa"/><w:left w:w="140" w:type="dxa"/><w:bottom w:w="100" w:type="dxa"/><w:right w:w="140" w:type="dxa"/></w:tcMar>""")
                sb.append("</w:tcPr>")
                sb.append("""<w:p><w:pPr><w:spacing w:after="40" w:line="$lineTwips" w:lineRule="auto"/>""")
                if (align != "left") sb.append("""<w:jc w:val="$align"/>""")
                sb.append("</w:pPr>")
                val runs = RichTextSpanEngine.resolveRunsForExport(
                    text = cell.text,
                    spans = cell.spans,
                    defaultBold = cell.isHeader,
                    defaultSizePt = 13
                )
                runs.forEach { run ->
                    appendRunXml(sb, cell.text.substring(run.start, run.end), run)
                }
                sb.append("</w:p></w:tc>")
            }
            sb.append("</w:tr>")
        }
        sb.append("</w:tbl>")
    }

    private fun appendRunXml(sb: StringBuilder, text: String, run: TextRunSpan) {
        if (text.isEmpty()) return
        val font = run.fontFamily?.trim().orEmpty()
        val colorHex = run.textColorHex?.trim()?.removePrefix("#")?.uppercase()
        val highlightHex = run.highlightHex?.takeIf { it != "transparent" }?.trim()?.removePrefix("#")?.uppercase()

        sb.append("<w:r><w:rPr>")
        if (font.isNotEmpty()) {
            val escFont = escapeXml(font)
            sb.append("""<w:rFonts w:ascii="$escFont" w:hAnsi="$escFont" w:cs="$escFont"/>""")
        }
        if (run.bold) sb.append("<w:b/>")
        if (run.italic) sb.append("<w:i/>")
        if (run.underline) sb.append("""<w:u w:val="single"/>""")
        if (run.strike) sb.append("<w:strike/>")
        if (colorHex != null && colorHex.length == 6 && colorHex != "111827" && colorHex != "0F172A") {
            sb.append("""<w:color w:val="$colorHex"/>""")
        }
        run.fontSizePt?.let { pt ->
            val halfPoints = (pt * 2).coerceIn(12, 144)
            sb.append("""<w:sz w:val="$halfPoints"/><w:szCs w:val="$halfPoints"/>""")
        }
        if (highlightHex != null && highlightHex.length == 6) {
            val wordHighlight = mapHexToWordHighlight(highlightHex)
            if (wordHighlight != null) {
                sb.append("""<w:highlight w:val="$wordHighlight"/>""")
            } else {
                sb.append("""<w:shd w:val="clear" w:color="auto" w:fill="$highlightHex"/>""")
            }
        }
        sb.append("</w:rPr>")

        val lines = text.split("\n")
        lines.forEachIndexed { idx, part ->
            if (idx > 0) sb.append("<w:br/>")
            sb.append("""<w:t xml:space="preserve">""").append(escapeXml(part)).append("</w:t>")
        }
        sb.append("</w:r>")
    }

    private fun parseOrderedNumIds(numberingXml: ByteArray): Set<String> {
        val abstractOrdered = mutableSetOf<String>()
        val numIdToAbstract = mutableMapOf<String, String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(numberingXml), "UTF-8")

        var currentAbstractId: String? = null
        var currentNumId: String? = null
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "w:abstractNum" -> currentAbstractId = parser.getAttributeValue(null, "w:abstractNumId")
                        "w:numFmt" -> {
                            val fmt = parser.getAttributeValue(null, "w:val")
                            if (fmt != "bullet" && currentAbstractId != null) {
                                abstractOrdered.add(currentAbstractId)
                            }
                        }
                        "w:num" -> currentNumId = parser.getAttributeValue(null, "w:numId")
                        "w:abstractNumId" -> {
                            val absRef = parser.getAttributeValue(null, "w:val")
                            if (currentNumId != null && absRef != null) {
                                numIdToAbstract[currentNumId] = absRef
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "w:abstractNum") currentAbstractId = null
                    if (parser.name == "w:num") currentNumId = null
                }
            }
            event = parser.next()
        }
        return numIdToAbstract.filterValues { it in abstractOrdered }.keys
    }

    private fun parseDocumentXmlToBlocks(docBytes: ByteArray, orderedNumIds: Set<String>): List<DocumentBlock> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(docBytes), "UTF-8")

        val blocks = mutableListOf<DocumentBlock>()
        var inTable = false
        var inRow = false
        var inCell = false
        var inParagraph = false
        var inPPr = false
        var inRun = false
        var inRPr = false

        var tableRows = mutableListOf<MutableList<TableCellData>>()
        var currentRow = mutableListOf<TableCellData>()

        var pStyle: String? = null
        var pAlign: BlockAlignment = BlockAlignment.LEFT
        var pNumId: String? = null
        var pHasBottomBorder = false
        var pHasPageBreak = false
        val pText = StringBuilder()
        val pSpans = mutableListOf<TextRunSpan>()

        var rBold = false
        var rItalic = false
        var rUnderline = false
        var rStrike = false
        var rFont: String? = null
        var rColor: String? = null
        var rSizePt: Int? = null
        var rHighlight: String? = null
        val rText = StringBuilder()

        fun flushRun() {
            if (rText.isEmpty()) return
            val start = pText.length
            val txt = rText.toString()
            pText.append(txt)
            val end = pText.length
            if (rBold || rItalic || rUnderline || rStrike || rFont != null || rColor != null || rSizePt != null || rHighlight != null) {
                pSpans.add(
                    TextRunSpan(
                        start = start,
                        end = end,
                        fontFamily = rFont,
                        fontSizePt = rSizePt,
                        bold = rBold,
                        italic = rItalic,
                        underline = rUnderline,
                        strike = rStrike,
                        textColorHex = rColor?.let { "#$it" },
                        highlightHex = rHighlight
                    )
                )
            }
            rText.clear()
        }

        fun flushParagraph() {
            val textStr = pText.toString()
            if (inCell) {
                val existing = currentRow.lastOrNull()
                if (existing != null) {
                    val mergedText = if (existing.text.isEmpty()) textStr else "${existing.text}\n$textStr"
                    val offset = if (existing.text.isEmpty()) 0 else existing.text.length + 1
                    currentRow[currentRow.lastIndex] = existing.copy(
                        text = mergedText,
                        spans = existing.spans + RichTextSpanEngine.shiftSpans(pSpans, offset),
                        alignment = pAlign
                    )
                }
            } else {
                when {
                    pHasPageBreak && textStr.isBlank() -> blocks.add(DocumentBlock.PageBreak())
                    pHasBottomBorder && textStr.isBlank() -> blocks.add(DocumentBlock.HorizontalRule())
                    else -> {
                        val type = when {
                            pNumId != null -> if (pNumId in orderedNumIds) ParagraphType.NUMBERED else ParagraphType.BULLET
                            pStyle.equals("Heading1", true) || pStyle.equals("Title", true) -> ParagraphType.HEADING_1
                            pStyle.equals("Heading2", true) || pStyle.equals("Subtitle", true) -> ParagraphType.HEADING_2
                            pStyle.equals("Heading3", true) -> ParagraphType.HEADING_3
                            else -> ParagraphType.NORMAL
                        }
                        blocks.add(
                            DocumentBlock.Paragraph(
                                type = type,
                                alignment = pAlign,
                                text = textStr,
                                spans = pSpans.toList()
                            )
                        )
                    }
                }
            }
            pText.clear()
            pSpans.clear()
        }

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "w:tbl" -> {
                            inTable = true
                            tableRows = mutableListOf()
                        }
                        "w:tr" -> if (inTable) {
                            inRow = true
                            currentRow = mutableListOf()
                        }
                        "w:tc" -> if (inRow) {
                            inCell = true
                            currentRow.add(TableCellData(isHeader = tableRows.isEmpty()))
                        }
                        "w:p" -> {
                            inParagraph = true
                            pStyle = null
                            pAlign = BlockAlignment.LEFT
                            pNumId = null
                            pHasBottomBorder = false
                            pHasPageBreak = false
                            pText.clear()
                            pSpans.clear()
                        }
                        "w:pPr" -> if (inParagraph) inPPr = true
                        "w:pStyle" -> if (inPPr) pStyle = parser.getAttributeValue(null, "w:val")
                        "w:jc" -> if (inPPr) {
                            pAlign = when (parser.getAttributeValue(null, "w:val")) {
                                "center" -> BlockAlignment.CENTER
                                "right", "end" -> BlockAlignment.RIGHT
                                "both" -> BlockAlignment.JUSTIFY
                                else -> BlockAlignment.LEFT
                            }
                        }
                        "w:numId" -> if (inPPr) {
                            val id = parser.getAttributeValue(null, "w:val")
                            if (id != null && id != "0") pNumId = id
                        }
                        "w:bottom" -> if (inPPr) {
                            pHasBottomBorder = parser.getAttributeValue(null, "w:val") != "none"
                        }
                        "w:r" -> if (inParagraph) {
                            inRun = true
                            rBold = false
                            rItalic = false
                            rUnderline = false
                            rStrike = false
                            rFont = null
                            rColor = null
                            rSizePt = null
                            rHighlight = null
                            rText.clear()
                        }
                        "w:rPr" -> if (inRun) inRPr = true
                        "w:b" -> if (inRPr) rBold = parser.getAttributeValue(null, "w:val") != "0"
                        "w:i" -> if (inRPr) rItalic = parser.getAttributeValue(null, "w:val") != "0"
                        "w:u" -> if (inRPr) rUnderline = parser.getAttributeValue(null, "w:val") != "none"
                        "w:strike" -> if (inRPr) rStrike = parser.getAttributeValue(null, "w:val") != "0"
                        "w:rFonts" -> if (inRPr) {
                            rFont = parser.getAttributeValue(null, "w:ascii")
                                ?: parser.getAttributeValue(null, "w:hAnsi")
                                ?: parser.getAttributeValue(null, "w:cs")
                        }
                        "w:color" -> if (inRPr) {
                            val hex = parser.getAttributeValue(null, "w:val")
                            if (!hex.isNullOrBlank() && !hex.equals("auto", ignoreCase = true)) {
                                rColor = hex
                            }
                        }
                        "w:sz" -> if (inRPr) {
                            val hp = parser.getAttributeValue(null, "w:val")?.toIntOrNull()
                            if (hp != null && hp > 0) rSizePt = (hp / 2).coerceIn(8, 72)
                        }
                        "w:highlight" -> if (inRPr) {
                            rHighlight = mapWordHighlightToHex(parser.getAttributeValue(null, "w:val"))
                        }
                        "w:t", "w:delText" -> if (inRun) {
                            rText.append(parser.nextText())
                        }
                        "w:tab" -> if (inRun) rText.append("    ")
                        "w:br" -> if (inRun) {
                            val type = parser.getAttributeValue(null, "w:type")
                            if (type == "page") {
                                pHasPageBreak = true
                            } else {
                                rText.append("\n")
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "w:rPr" -> inRPr = false
                        "w:r" -> {
                            flushRun()
                            inRun = false
                        }
                        "w:pPr" -> inPPr = false
                        "w:p" -> {
                            flushParagraph()
                            inParagraph = false
                        }
                        "w:tc" -> inCell = false
                        "w:tr" -> {
                            if (currentRow.isNotEmpty()) tableRows.add(currentRow)
                            inRow = false
                        }
                        "w:tbl" -> {
                            if (tableRows.isNotEmpty()) {
                                blocks.add(DocumentBlock.Table(rows = tableRows))
                            }
                            inTable = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return blocks.ifEmpty { listOf(DocumentBlock.Paragraph()) }
    }

    private fun mapAlignToWord(align: BlockAlignment): String = when (align) {
        BlockAlignment.CENTER -> "center"
        BlockAlignment.RIGHT -> "right"
        BlockAlignment.JUSTIFY -> "both"
        BlockAlignment.LEFT -> "left"
    }

    private fun mapHexToWordHighlight(hex: String): String? = when (hex.uppercase()) {
        "FEF08A", "FFFF00" -> "yellow"
        "BBF7D0", "00FF00" -> "green"
        "BFDBFE", "00FFFF" -> "cyan"
        "FBCFE8", "FF00FF" -> "magenta"
        else -> null
    }

    private fun mapWordHighlightToHex(name: String?): String? = when (name?.lowercase()) {
        "yellow" -> "#FEF08A"
        "green" -> "#BBF7D0"
        "cyan" -> "#BFDBFE"
        "magenta" -> "#FBCFE8"
        "red" -> "#FECACA"
        "blue" -> "#DBEAFE"
        else -> null
    }

    private fun escapeXml(input: String): String = buildString(input.length) {
        input.forEach { ch ->
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
  <Override PartName="/word/numbering.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml"/>
</Types>"""

    private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

    private const val DOCUMENT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/numbering" Target="numbering.xml"/>
</Relationships>"""

    private const val STYLES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
    <w:name w:val="Normal"/>
    <w:rPr><w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="Heading1">
    <w:name w:val="heading 1"/>
    <w:basedOn w:val="Normal"/>
    <w:rPr><w:b/><w:sz w:val="40"/><w:szCs w:val="40"/></w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="Heading2">
    <w:name w:val="heading 2"/>
    <w:basedOn w:val="Normal"/>
    <w:rPr><w:b/><w:sz w:val="32"/><w:szCs w:val="32"/></w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="Heading3">
    <w:name w:val="heading 3"/>
    <w:basedOn w:val="Normal"/>
    <w:rPr><w:b/><w:sz w:val="28"/><w:szCs w:val="28"/></w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="ListParagraph">
    <w:name w:val="List Paragraph"/>
    <w:basedOn w:val="Normal"/>
    <w:pPr><w:ind w:left="720"/></w:pPr>
  </w:style>
</w:styles>"""

    private const val NUMBERING_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:numbering xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:abstractNum w:abstractNumId="0">
    <w:lvl w:ilvl="0">
      <w:start w:val="1"/>
      <w:numFmt w:val="bullet"/>
      <w:lvlText w:val="•"/>
      <w:lvlJc w:val="left"/>
      <w:pPr><w:ind w:left="720" w:hanging="360"/></w:pPr>
    </w:lvl>
  </w:abstractNum>
  <w:abstractNum w:abstractNumId="1">
    <w:lvl w:ilvl="0">
      <w:start w:val="1"/>
      <w:numFmt w:val="decimal"/>
      <w:lvlText w:val="%1."/>
      <w:lvlJc w:val="left"/>
      <w:pPr><w:ind w:left="720" w:hanging="360"/></w:pPr>
    </w:lvl>
  </w:abstractNum>
  <w:num w:numId="1"><w:abstractNumId w:val="0"/></w:num>
  <w:num w:numId="2"><w:abstractNumId w:val="1"/></w:num>
</w:numbering>"""
}
