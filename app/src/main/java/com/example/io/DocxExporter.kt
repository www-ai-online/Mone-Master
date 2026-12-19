package com.example.io

import com.example.model.BlockAlignment
import com.example.model.BuiltInFonts
import com.example.model.DocumentBlock
import com.example.model.DocumentContent
import com.example.model.FontOption
import com.example.model.FormatSpan
import com.example.model.GutterPosition
import com.example.model.InlineStyle
import com.example.model.PageOrientation
import com.example.model.ParagraphKind
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

object DocxExporter {

    private data class EmbeddedMedia(
        val rId: String,
        val mediaFileName: String,
        val extension: String,
        val mimeType: String,
        val bytes: ByteArray,
        val widthEmu: Long,
        val heightEmu: Long,
        val docPrId: Int
    )

    private data class RelEntry(
        val rId: String,
        val type: String,
        val target: String,
        val targetMode: String? = null
    )

    fun export(
        content: DocumentContent,
        fontLookup: (String) -> FontOption,
        outputStream: OutputStream
    ) {
        val cfg = content.pageConfig
        val rels = mutableListOf(
            RelEntry(
                rId = "rId1",
                type = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles",
                target = "styles.xml"
            ),
            RelEntry(
                rId = "rId2",
                type = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/numbering",
                target = "numbering.xml"
            )
        )
        var nextRelIndex = 3

        val hasHeader = cfg.showHeaderFooter && cfg.headerText.isNotBlank()
        val headerRelId = if (hasHeader) {
            "rId${nextRelIndex++}".also { id ->
                rels.add(
                    RelEntry(
                        rId = id,
                        type = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/header",
                        target = "header1.xml"
                    )
                )
            }
        } else null

        val hasFooter = cfg.showHeaderFooter && cfg.footerText.isNotBlank()
        val footerRelId = if (hasFooter) {
            "rId${nextRelIndex++}".also { id ->
                rels.add(
                    RelEntry(
                        rId = id,
                        type = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer",
                        target = "footer1.xml"
                    )
                )
            }
        } else null

        val mediaByBlockId = mutableMapOf<String, EmbeddedMedia>()
        var imgCounter = 1
        for (block in content.blocks) {
            if (block is DocumentBlock.ImageBlock) {
                val file = File(block.filePath)
                if (file.exists() && file.canRead()) {
                    val bytes = runCatching { file.readBytes() }.getOrNull()
                    if (bytes != null && bytes.isNotEmpty()) {
                        val ext = detectImageExtension(file.name, bytes)
                        val mime = if (ext == "png") "image/png" else "image/jpeg"
                        val (pxW, pxH) = readImageDimensions(bytes)
                        val usableWidthMm = (
                            (if (cfg.orientation == PageOrientation.LANDSCAPE) cfg.pageSize.heightMm else cfg.pageSize.widthMm) -
                                cfg.marginsMm.left - cfg.marginsMm.right -
                                (if (cfg.gutterPosition == GutterPosition.LEFT) cfg.gutterMm else 0f)
                            ).coerceAtLeast(60f)
                        val targetWidthMm = usableWidthMm * block.widthFraction.coerceIn(0.25f, 1f)
                        val widthEmu = (targetWidthMm * 36000f).toLong().coerceAtLeast(914400L)
                        val aspect = pxH.toDouble() / pxW.toDouble().coerceAtLeast(1.0)
                        val heightEmu = (widthEmu * aspect).toLong().coerceAtLeast(600000L)
                        val mediaName = "img_${imgCounter}.$ext"
                        val rId = "rId${nextRelIndex++}"
                        rels.add(
                            RelEntry(
                                rId = rId,
                                type = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/image",
                                target = "media/$mediaName"
                            )
                        )
                        mediaByBlockId[block.id] = EmbeddedMedia(
                            rId = rId,
                            mediaFileName = mediaName,
                            extension = ext,
                            mimeType = mime,
                            bytes = bytes,
                            widthEmu = widthEmu,
                            heightEmu = heightEmu,
                            docPrId = imgCounter
                        )
                        imgCounter++
                    }
                }
            }
        }

        val hyperlinkRelMap = mutableMapOf<String, String>()
        for (block in content.blocks) {
            if (block is DocumentBlock.ParagraphBlock) {
                for (span in block.spans) {
                    val url = span.style.linkUrl?.trim()
                    if (!url.isNullOrEmpty() && !hyperlinkRelMap.containsKey(url)) {
                        val rId = "rId${nextRelIndex++}"
                        hyperlinkRelMap[url] = rId
                        rels.add(
                            RelEntry(
                                rId = rId,
                                type = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink",
                                target = url,
                                targetMode = "External"
                            )
                        )
                    }
                }
            }
        }

        val mediaExtensions = mediaByBlockId.values
            .associate { it.extension to it.mimeType }

        ZipOutputStream(outputStream).use { zip ->
            writeEntry(
                zip,
                "[Content_Types].xml",
                contentTypesXml(hasHeader, hasFooter, mediaExtensions)
            )
            writeEntry(zip, "_rels/.rels", rootRelsXml())
            writeEntry(zip, "word/_rels/document.xml.rels", documentRelsXml(rels))
            writeEntry(zip, "word/styles.xml", stylesXml())
            writeEntry(zip, "word/numbering.xml", numberingXml())
            if (hasHeader) {
                writeEntry(zip, "word/header1.xml", headerFooterXml("hdr", cfg.headerText))
            }
            if (hasFooter) {
                writeEntry(zip, "word/footer1.xml", headerFooterXml("ftr", cfg.footerText))
            }
            for (media in mediaByBlockId.values) {
                zip.putNextEntry(ZipEntry("word/media/${media.mediaFileName}"))
                zip.write(media.bytes)
                zip.closeEntry()
            }
            writeEntry(
                zip,
                "word/document.xml",
                documentXml(
                    content = content,
                    fontLookup = fontLookup,
                    headerRelId = headerRelId,
                    footerRelId = footerRelId,
                    mediaByBlockId = mediaByBlockId,
                    hyperlinkRelMap = hyperlinkRelMap
                )
            )
        }
    }

    private fun writeEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun contentTypesXml(
        hasHeader: Boolean,
        hasFooter: Boolean,
        mediaExtensions: Map<String, String>
    ): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        for ((ext, mime) in mediaExtensions) {
            append("""<Default Extension="$ext" ContentType="$mime"/>""")
        }
        append("""<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>""")
        append("""<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>""")
        append("""<Override PartName="/word/numbering.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml"/>""")
        if (hasHeader) {
            append("""<Override PartName="/word/header1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml"/>""")
        }
        if (hasFooter) {
            append("""<Override PartName="/word/footer1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml"/>""")
        }
        append("</Types>")
    }

    private fun rootRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
        </Relationships>
    """.trimIndent()

    private fun documentRelsXml(rels: List<RelEntry>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (rel in rels) {
            val modeAttr = rel.targetMode?.let { """ TargetMode="$it"""" }.orEmpty()
            append("""<Relationship Id="${rel.rId}" Type="${rel.type}" Target="${escapeXml(rel.target)}"$modeAttr/>""")
        }
        append("</Relationships>")
    }

    private fun headerFooterXml(rootTag: String, text: String): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <w:$rootTag xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
          <w:p>
            <w:pPr><w:jc w:val="right"/></w:pPr>
            <w:r>
              <w:rPr><w:color w:val="64748B"/><w:sz w:val="18"/><w:szCs w:val="18"/></w:rPr>
              <w:t xml:space="preserve">${escapeXml(text)}</w:t>
            </w:r>
          </w:p>
        </w:$rootTag>
    """.trimIndent()

    private fun stylesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
          <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
            <w:name w:val="Normal"/>
            <w:rPr>
              <w:sz w:val="24"/>
              <w:szCs w:val="24"/>
            </w:rPr>
          </w:style>
          <w:style w:type="paragraph" w:styleId="Heading1">
            <w:name w:val="heading 1"/>
            <w:basedOn w:val="Normal"/>
            <w:pPr><w:spacing w:before="240" w:after="120"/></w:pPr>
            <w:rPr><w:b/><w:sz w:val="44"/><w:szCs w:val="44"/></w:rPr>
          </w:style>
          <w:style w:type="paragraph" w:styleId="Heading2">
            <w:name w:val="heading 2"/>
            <w:basedOn w:val="Normal"/>
            <w:pPr><w:spacing w:before="200" w:after="80"/></w:pPr>
            <w:rPr><w:b/><w:sz w:val="34"/><w:szCs w:val="34"/></w:rPr>
          </w:style>
          <w:style w:type="paragraph" w:styleId="Heading3">
            <w:name w:val="heading 3"/>
            <w:basedOn w:val="Normal"/>
            <w:pPr><w:spacing w:before="160" w:after="60"/></w:pPr>
            <w:rPr><w:b/><w:sz w:val="28"/><w:szCs w:val="28"/></w:rPr>
          </w:style>
          <w:style w:type="paragraph" w:styleId="Quote">
            <w:name w:val="Quote"/>
            <w:basedOn w:val="Normal"/>
            <w:pPr>
              <w:ind w:left="360"/>
              <w:pBdr><w:left w:val="single" w:sz="18" w:space="8" w:color="3B82F6"/></w:pBdr>
              <w:shd w:val="clear" w:color="auto" w:fill="F8FAFC"/>
            </w:pPr>
            <w:rPr><w:i/><w:color w:val="334155"/><w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr>
          </w:style>
        </w:styles>
    """.trimIndent()

    private fun numberingXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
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
        </w:numbering>
    """.trimIndent()

    private fun documentXml(
        content: DocumentContent,
        fontLookup: (String) -> FontOption,
        headerRelId: String?,
        footerRelId: String?,
        mediaByBlockId: Map<String, EmbeddedMedia>,
        hyperlinkRelMap: Map<String, String>
    ): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append(
            """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" """ +
                """xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" """ +
                """xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" """ +
                """xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" """ +
                """xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">"""
        )
        sb.append("<w:body>")

        for (block in content.blocks) {
            when (block) {
                is DocumentBlock.ParagraphBlock -> appendParagraph(sb, block, fontLookup, hyperlinkRelMap)
                is DocumentBlock.TableBlock -> appendTable(sb, block, fontLookup)
                is DocumentBlock.ImageBlock -> {
                    val media = mediaByBlockId[block.id]
                    if (media != null) {
                        appendImage(sb, block, media)
                    }
                }
                is DocumentBlock.HorizontalRuleBlock -> {
                    sb.append(
                        """<w:p><w:pPr><w:pBdr><w:bottom w:val="single" w:sz="8" w:space="1" w:color="CBD5E1"/></w:pBdr></w:pPr></w:p>"""
                    )
                }
                is DocumentBlock.PageBreakBlock -> {
                    sb.append("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                }
            }
        }

        val cfg = content.pageConfig
        val pg = cfg.pageSize
        val isLandscape = cfg.orientation == PageOrientation.LANDSCAPE
        val pgW = if (isLandscape) pg.docxHeightTwips else pg.docxWidthTwips
        val pgH = if (isLandscape) pg.docxWidthTwips else pg.docxHeightTwips
        val orientAttr = if (isLandscape) """ w:orient="landscape"""" else ""

        val extraTopGutter = if (cfg.gutterPosition == GutterPosition.TOP) cfg.mmToTwips(cfg.gutterMm) else 0
        val topMar = cfg.mmToTwips(cfg.marginsMm.top) + extraTopGutter
        val bottomMar = cfg.mmToTwips(cfg.marginsMm.bottom)
        val leftMar = cfg.mmToTwips(cfg.marginsMm.left)
        val rightMar = cfg.mmToTwips(cfg.marginsMm.right)
        val gutterTwips = if (cfg.gutterPosition == GutterPosition.LEFT) cfg.mmToTwips(cfg.gutterMm) else 0

        sb.append("<w:sectPr>")
        if (headerRelId != null) {
            sb.append("""<w:headerReference w:type="default" r:id="$headerRelId"/>""")
        }
        if (footerRelId != null) {
            sb.append("""<w:footerReference w:type="default" r:id="$footerRelId"/>""")
        }
        sb.append("""<w:pgSz w:w="$pgW" w:h="$pgH"$orientAttr/>""")
        sb.append(
            """<w:pgMar w:top="$topMar" w:right="$rightMar" w:bottom="$bottomMar" w:left="$leftMar" w:header="720" w:footer="720" w:gutter="$gutterTwips"/>"""
        )
        sb.append("</w:sectPr>")
        sb.append("</w:body></w:document>")
        return sb.toString()
    }

    private fun appendImage(
        sb: StringBuilder,
        block: DocumentBlock.ImageBlock,
        media: EmbeddedMedia
    ) {
        val docId = media.docPrId
        sb.append("<w:p><w:pPr><w:jc w:val=\"center\"/></w:pPr><w:r><w:drawing>")
        sb.append("""<wp:inline distT="0" distB="0" distL="0" distR="0">""")
        sb.append("""<wp:extent cx="${media.widthEmu}" cy="${media.heightEmu}"/>""")
        sb.append("""<wp:docPr id="$docId" name="Picture $docId"/>""")
        sb.append("""<a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">""")
        sb.append("""<pic:pic>""")
        sb.append("""<pic:nvPicPr><pic:cNvPr id="$docId" name="${escapeXml(media.mediaFileName)}"/><pic:cNvPicPr/></pic:nvPicPr>""")
        sb.append("""<pic:blipFill><a:blip r:embed="${media.rId}"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>""")
        sb.append("""<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="${media.widthEmu}" cy="${media.heightEmu}"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>""")
        sb.append("""</pic:pic>""")
        sb.append("""</a:graphicData></a:graphic>""")
        sb.append("""</wp:inline>""")
        sb.append("</w:drawing></w:r></w:p>")
        if (block.caption.isNotBlank()) {
            sb.append(
                """<w:p><w:pPr><w:jc w:val="center"/></w:pPr><w:r><w:rPr><w:i/><w:sz w:val="18"/><w:color w:val="64748B"/></w:rPr><w:t xml:space="preserve">${escapeXml(block.caption)}</w:t></w:r></w:p>"""
            )
        }
    }

    private fun appendParagraph(
        sb: StringBuilder,
        block: DocumentBlock.ParagraphBlock,
        fontLookup: (String) -> FontOption,
        hyperlinkRelMap: Map<String, String>
    ) {
        sb.append("<w:p>")
        sb.append("<w:pPr>")
        when (block.kind) {
            ParagraphKind.HEADING_1 -> sb.append("""<w:pStyle w:val="Heading1"/>""")
            ParagraphKind.HEADING_2 -> sb.append("""<w:pStyle w:val="Heading2"/>""")
            ParagraphKind.HEADING_3 -> sb.append("""<w:pStyle w:val="Heading3"/>""")
            ParagraphKind.QUOTE -> {
                sb.append("""<w:pStyle w:val="Quote"/>""")
                sb.append("""<w:ind w:left="360"/>""")
                sb.append("""<w:pBdr><w:left w:val="single" w:sz="18" w:space="8" w:color="3B82F6"/></w:pBdr>""")
                sb.append("""<w:shd w:val="clear" w:color="auto" w:fill="F8FAFC"/>""")
            }
            ParagraphKind.BULLET -> sb.append("""<w:numPr><w:ilvl w:val="0"/><w:numId w:val="1"/></w:numPr>""")
            ParagraphKind.NUMBERED -> sb.append("""<w:numPr><w:ilvl w:val="0"/><w:numId w:val="2"/></w:numPr>""")
            ParagraphKind.NORMAL -> Unit
        }
        val jc = when (block.alignment) {
            BlockAlignment.LEFT -> "left"
            BlockAlignment.CENTER -> "center"
            BlockAlignment.RIGHT -> "right"
            BlockAlignment.JUSTIFY -> "both"
        }
        sb.append("""<w:jc w:val="$jc"/>""")
        val lineVal = (block.lineSpacing * 240f).roundToInt().coerceIn(240, 600)
        sb.append("""<w:spacing w:after="120" w:line="$lineVal" w:lineRule="auto"/>""")
        sb.append("</w:pPr>")

        if (block.text.isEmpty()) {
            sb.append("</w:p>")
            return
        }

        val segments = splitIntoSegments(block.text.length, block.spans)
        for ((start, end, style) in segments) {
            val segText = block.text.substring(start, end)
            if (segText.isEmpty()) continue
            val linkUrl = style.linkUrl?.trim()?.takeIf { it.isNotEmpty() }
            val linkRelId = linkUrl?.let { hyperlinkRelMap[it] }
            if (linkRelId != null) {
                sb.append("""<w:hyperlink r:id="$linkRelId">""")
            }
            sb.append("<w:r>")
            appendRunProps(sb, block.kind, style, fontLookup)
            sb.append("""<w:t xml:space="preserve">${escapeXml(segText)}</w:t>""")
            sb.append("</w:r>")
            if (linkRelId != null) {
                sb.append("</w:hyperlink>")
            }
        }
        sb.append("</w:p>")
    }

    private fun appendRunProps(
        sb: StringBuilder,
        kind: ParagraphKind,
        style: InlineStyle,
        fontLookup: (String) -> FontOption
    ) {
        val fontId = style.fontId ?: BuiltInFonts.DEFAULT_FONT_ID
        val fontOpt = fontLookup(fontId)
        val docxFontName = escapeXml(fontOpt.docxName)
        val halfPts = ((style.fontSizeSp ?: kind.defaultFontSizeSp) * 2f).roundToInt().coerceIn(12, 192)
        val isBold = style.bold ?: kind.isHeading
        val isItalic = style.italic ?: (kind == ParagraphKind.QUOTE)
        val isLink = !style.linkUrl.isNullOrBlank()
        val isUnderline = style.underline == true || isLink
        val isStrike = style.strikethrough == true

        sb.append("<w:rPr>")
        sb.append("""<w:rFonts w:ascii="$docxFontName" w:hAnsi="$docxFontName" w:cs="$docxFontName"/>""")
        if (isBold) sb.append("<w:b/>")
        if (isItalic) sb.append("<w:i/>")
        if (isUnderline) sb.append("""<w:u w:val="single"/>""")
        if (isStrike) sb.append("<w:strike/>")
        if (style.superscript == true) {
            sb.append("""<w:vertAlign w:val="superscript"/>""")
        } else if (style.subscript == true) {
            sb.append("""<w:vertAlign w:val="subscript"/>""")
        }
        sb.append("""<w:sz w:val="$halfPts"/><w:szCs w:val="$halfPts"/>""")
        val colorHex = when {
            style.textColorHex != null -> String.format("%06X", style.textColorHex and 0xFFFFFFL)
            isLink -> "1D4ED8"
            kind == ParagraphKind.QUOTE -> "334155"
            else -> null
        }
        colorHex?.let { rgb ->
            sb.append("""<w:color w:val="$rgb"/>""")
        }
        style.highlightColorHex?.let { hex ->
            val rgb = String.format("%06X", hex and 0xFFFFFFL)
            val wordHighlight = closestWordHighlight(hex)
            sb.append("""<w:highlight w:val="$wordHighlight"/>""")
            sb.append("""<w:shd w:val="clear" w:color="auto" w:fill="$rgb"/>""")
        }
        sb.append("</w:rPr>")
    }

    private fun appendTable(
        sb: StringBuilder,
        table: DocumentBlock.TableBlock,
        fontLookup: (String) -> FontOption
    ) {
        sb.append("<w:tbl>")
        sb.append(
            """
            <w:tblPr>
              <w:tblW w:w="9000" w:type="dxa"/>
              <w:tblBorders>
                <w:top w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>
                <w:left w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>
                <w:bottom w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>
                <w:right w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>
                <w:insideH w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>
                <w:insideV w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>
              </w:tblBorders>
            </w:tblPr>
            """.trimIndent()
        )
        for (row in table.rows) {
            sb.append("<w:tr>")
            val colCount = row.size.coerceAtLeast(1)
            val cellWidth = 9000 / colCount
            for (cell in row) {
                sb.append("<w:tc>")
                sb.append("<w:tcPr><w:tcW w:w=\"$cellWidth\" w:type=\"dxa\"/>")
                cell.backgroundColorHex?.let { bg ->
                    val rgb = String.format("%06X", bg and 0xFFFFFFL)
                    sb.append("""<w:shd w:val="clear" w:color="auto" w:fill="$rgb"/>""")
                }
                sb.append("</w:tcPr>")
                sb.append("<w:p><w:r>")
                val fontOpt = fontLookup(cell.fontId ?: BuiltInFonts.DEFAULT_FONT_ID)
                sb.append("<w:rPr>")
                sb.append("""<w:rFonts w:ascii="${escapeXml(fontOpt.docxName)}" w:hAnsi="${escapeXml(fontOpt.docxName)}"/>""")
                if (cell.bold) sb.append("<w:b/>")
                sb.append("""<w:sz w:val="22"/><w:szCs w:val="22"/>""")
                cell.textColorHex?.let { tc ->
                    val rgb = String.format("%06X", tc and 0xFFFFFFL)
                    sb.append("""<w:color w:val="$rgb"/>""")
                }
                sb.append("</w:rPr>")
                sb.append("""<w:t xml:space="preserve">${escapeXml(cell.text)}</w:t>""")
                sb.append("</w:r></w:p></w:tc>")
            }
            sb.append("</w:tr>")
        }
        sb.append("</w:tbl>")
    }

    private fun splitIntoSegments(textLength: Int, spans: List<FormatSpan>): List<Triple<Int, Int, InlineStyle>> {
        if (textLength <= 0) return emptyList()
        val points = sortedSetOf(0, textLength)
        for (span in spans) {
            points.add(span.start.coerceIn(0, textLength))
            points.add(span.end.coerceIn(0, textLength))
        }
        val pts = points.toList()
        val out = mutableListOf<Triple<Int, Int, InlineStyle>>()
        for (i in 0 until pts.size - 1) {
            val s = pts[i]
            val e = pts[i + 1]
            if (s >= e) continue
            var merged = InlineStyle()
            for (span in spans) {
                if (span.start <= s && span.end >= e) {
                    merged = merged.mergeWith(span.style)
                }
            }
            out.add(Triple(s, e, merged))
        }
        return out
    }

    private fun detectImageExtension(fileName: String, bytes: ByteArray): String {
        if (bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte()
        ) {
            return "png"
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) {
            return "jpg"
        }
        return if (fileName.lowercase().endsWith(".png")) "png" else "jpg"
    }

    private fun readImageDimensions(bytes: ByteArray): Pair<Int, Int> {
        // Pure-Kotlin PNG/JPEG header parser (works on both Android and JVM tests)
        if (bytes.size >= 24 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte()
        ) {
            val w = ((bytes[16].toInt() and 0xFF) shl 24) or
                ((bytes[17].toInt() and 0xFF) shl 16) or
                ((bytes[18].toInt() and 0xFF) shl 8) or
                (bytes[19].toInt() and 0xFF)
            val h = ((bytes[20].toInt() and 0xFF) shl 24) or
                ((bytes[21].toInt() and 0xFF) shl 16) or
                ((bytes[22].toInt() and 0xFF) shl 8) or
                (bytes[23].toInt() and 0xFF)
            if (w > 0 && h > 0) return w to h
        }
        if (bytes.size >= 4 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) {
            var i = 2
            while (i + 9 < bytes.size) {
                if (bytes[i] != 0xFF.toByte()) {
                    i++
                    continue
                }
                val marker = bytes[i + 1].toInt() and 0xFF
                if (marker == 0xC0 || marker == 0xC1 || marker == 0xC2) {
                    val h = ((bytes[i + 5].toInt() and 0xFF) shl 8) or (bytes[i + 6].toInt() and 0xFF)
                    val w = ((bytes[i + 7].toInt() and 0xFF) shl 8) or (bytes[i + 8].toInt() and 0xFF)
                    if (w > 0 && h > 0) return w to h
                }
                if (marker == 0xD8 || marker == 0xD9 || marker == 0x00) {
                    i += 2
                    continue
                }
                if (i + 3 >= bytes.size) break
                val segLen = ((bytes[i + 2].toInt() and 0xFF) shl 8) or (bytes[i + 3].toInt() and 0xFF)
                if (segLen < 2) break
                i += 2 + segLen
            }
        }
        return 800 to 500
    }

    private fun closestWordHighlight(argb: Long): String {
        val rgb = argb and 0xFFFFFFL
        return when (rgb) {
            0xFEF08AL, 0xFFFF00L, 0xFEF3C7L -> "yellow"
            0xBBF7D0L, 0x00FF00L -> "green"
            0xA5F3FCL, 0x00FFFFL -> "cyan"
            0xFBCFE8L, 0xFF00FFL -> "magenta"
            0xBFDBFEL -> "blue"
            0xFECACAL -> "red"
            else -> "yellow"
        }
    }

    private fun escapeXml(s: String): String = buildString(s.length) {
        for (ch in s) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                '\n' -> append(" ")
                else -> append(ch)
            }
        }
    }
}
