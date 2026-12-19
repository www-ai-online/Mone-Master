package com.example.data

import com.example.editor.RichTextSpanEngine
import com.example.model.BlockAlignment
import com.example.model.DocumentBlock
import com.example.model.ParagraphType
import com.example.model.TableCellData
import com.example.model.TextRunSpan
import org.json.JSONArray
import org.json.JSONObject

object DocumentSerializer {

    fun toJson(blocks: List<DocumentBlock>): String {
        val arr = JSONArray()
        blocks.forEach { block ->
            val obj = JSONObject()
            obj.put("id", block.id)
            when (block) {
                is DocumentBlock.Paragraph -> {
                    obj.put("kind", "paragraph")
                    obj.put("type", block.type.name)
                    obj.put("alignment", block.alignment.name)
                    obj.put("text", block.text)
                    obj.put("spans", spansToJson(block.spans))
                }
                is DocumentBlock.Table -> {
                    obj.put("kind", "table")
                    val rowsArr = JSONArray()
                    block.rows.forEach { row ->
                        val rowArr = JSONArray()
                        row.forEach { cell ->
                            rowArr.put(
                                JSONObject().apply {
                                    put("id", cell.id)
                                    put("isHeader", cell.isHeader)
                                    put("alignment", cell.alignment.name)
                                    put("text", cell.text)
                                    put("spans", spansToJson(cell.spans))
                                }
                            )
                        }
                        rowsArr.put(rowArr)
                    }
                    obj.put("rows", rowsArr)
                }
                is DocumentBlock.HorizontalRule -> obj.put("kind", "hr")
                is DocumentBlock.PageBreak -> obj.put("kind", "pageBreak")
                else -> {}
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun fromJson(raw: String): List<DocumentBlock> {
        return runCatching<List<DocumentBlock>> {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id")
                    when (obj.optString("kind")) {
                        "hr" -> add(DocumentBlock.HorizontalRule(id = id))
                        "pageBreak" -> add(DocumentBlock.PageBreak(id = id))
                        "table" -> {
                            val rowsArr = obj.optJSONArray("rows") ?: JSONArray()
                            val rows = buildList {
                                for (r in 0 until rowsArr.length()) {
                                    val rowArr = rowsArr.getJSONArray(r)
                                    add(
                                        buildList {
                                            for (c in 0 until rowArr.length()) {
                                                val cellObj = rowArr.getJSONObject(c)
                                                add(
                                                    TableCellData(
                                                        id = cellObj.optString("id"),
                                                        isHeader = cellObj.optBoolean("isHeader", false),
                                                        alignment = parseEnum(cellObj.optString("alignment"), BlockAlignment.LEFT),
                                                        text = cellObj.optString("text", ""),
                                                        spans = jsonToSpans(cellObj.optJSONArray("spans"))
                                                    )
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                            if (rows.isNotEmpty()) add(DocumentBlock.Table(id = id, rows = rows))
                        }
                        else -> {
                            add(
                                DocumentBlock.Paragraph(
                                    id = id,
                                    type = parseEnum(obj.optString("type"), ParagraphType.NORMAL),
                                    alignment = parseEnum(obj.optString("alignment"), BlockAlignment.LEFT),
                                    text = obj.optString("text", ""),
                                    spans = jsonToSpans(obj.optJSONArray("spans"))
                                )
                            )
                        }
                    }
                }
            }
        }.getOrElse { emptyList() }
    }

    fun exportAsPlainText(blocks: List<DocumentBlock>): String {
        val sb = StringBuilder()
        var numberCounter = 1
        blocks.forEach { block ->
            if (block !is DocumentBlock.Paragraph || block.type != ParagraphType.NUMBERED) {
                numberCounter = 1
            }
            when (block) {
                is DocumentBlock.Paragraph -> {
                    when (block.type) {
                        ParagraphType.BULLET -> sb.append("• ").append(block.text)
                        ParagraphType.NUMBERED -> {
                            sb.append("${numberCounter++}. ").append(block.text)
                        }
                        else -> sb.append(block.text)
                    }
                    sb.append("\n")
                }
                is DocumentBlock.Table -> {
                    block.rows.forEach { row ->
                        sb.append(row.joinToString("\t") { it.text }).append("\n")
                    }
                }
                is DocumentBlock.HorizontalRule -> sb.append("----------------------------------------\n")
                is DocumentBlock.PageBreak -> sb.append("\n--- PAGE BREAK ---\n\n")
            }
                else -> {}
        }
        return sb.toString().trimEnd()
    }

    fun exportAsHtml(blocks: List<DocumentBlock>, title: String, lineSpacing: String): String {
        val body = StringBuilder()
        var openList: String? = null

        fun closeList() {
            if (openList != null) {
                body.append("</$openList>")
                openList = null
            }
        }

        blocks.forEach { block ->
            when (block) {
                is DocumentBlock.Paragraph -> {
                    val alignCss = if (block.alignment != BlockAlignment.LEFT) {
                        """ style="text-align: ${block.alignment.wireName};""""
                    } else {
                        ""
                    }
                    val contentHtml = renderInlineHtml(
                        text = block.text,
                        spans = block.spans,
                        defaultBold = RichTextSpanEngine.baseBoldForType(block.type),
                        defaultSize = RichTextSpanEngine.baseFontSizeForType(block.type)
                    ).ifEmpty { "<br>" }

                    when (block.type) {
                        ParagraphType.BULLET -> {
                            if (openList != "ul") {
                                closeList()
                                body.append("<ul>")
                                openList = "ul"
                            }
                            body.append("<li$alignCss>$contentHtml</li>")
                        }
                        ParagraphType.NUMBERED -> {
                            if (openList != "ol") {
                                closeList()
                                body.append("<ol>")
                                openList = "ol"
                            }
                            body.append("<li$alignCss>$contentHtml</li>")
                        }
                        ParagraphType.HEADING_1 -> {
                            closeList()
                            body.append("<h1$alignCss>$contentHtml</h1>")
                        }
                        ParagraphType.HEADING_2 -> {
                            closeList()
                            body.append("<h2$alignCss>$contentHtml</h2>")
                        }
                        ParagraphType.HEADING_3 -> {
                            closeList()
                            body.append("<h3$alignCss>$contentHtml</h3>")
                        }
                        ParagraphType.NORMAL -> {
                            closeList()
                            body.append("<p$alignCss>$contentHtml</p>")
                        }
                    }
                }
                is DocumentBlock.HorizontalRule -> {
                    closeList()
                    body.append("<hr>")
                }
                is DocumentBlock.PageBreak -> {
                    closeList()
                    body.append("""<div style="page-break-after: always;"></div>""")
                }
                is DocumentBlock.Table -> {
                    closeList()
                    body.append("""<table style="width:100%; border-collapse:collapse; margin:12px 0;">""")
                    block.rows.forEach { row ->
                        body.append("<tr>")
                        row.forEach { cell ->
                            val bg = if (cell.isHeader) "background-color:#F1F5F9; font-weight:bold;" else ""
                            val cellHtml = renderInlineHtml(cell.text, cell.spans, cell.isHeader, 14).ifEmpty { "&nbsp;" }
                            body.append("""<td style="border:1px solid #CBD5E1; padding:8px; text-align:${cell.alignment.wireName}; $bg">$cellHtml</td>""")
                        }
                        body.append("</tr>")
                    }
                    body.append("</table>")
                }
            }
        }
        closeList()

        return """<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8">
<title>${escapeHtml(title)}</title>
</head>
<body style="font-family: Inter, 'Noto Sans Sinhala', sans-serif; max-width: 800px; margin: 40px auto; line-height: $lineSpacing; color: #111827;">
$body
</body>
</html>"""
    }

    fun importFromPlainText(raw: String): List<DocumentBlock> {
        val lines = raw.replace("\r\n", "\n").split("\n")
        if (lines.isEmpty()) return listOf(DocumentBlock.Paragraph())
        return lines.map { line ->
            DocumentBlock.Paragraph(text = line)
        }
    }

    fun importFromHtml(rawHtml: String): List<DocumentBlock> {
        val body = rawHtml
            .replace(Regex("(?is).*<body[^>]*>"), "")
            .replace(Regex("(?is)</body>.*"), "")
            .ifBlank { rawHtml }

        val blocks = mutableListOf<DocumentBlock>()
        val blockRegex = Regex("(?is)<(h1|h2|h3|p|li|hr|div)(?:\\s[^>]*)?>(.*?)</\\1>|<hr\\s*/?>")
        val matches = blockRegex.findAll(body).toList()
        if (matches.isEmpty()) {
            val plain = stripHtmlTags(body)
            return importFromPlainText(plain)
        }

        matches.forEach { m ->
            val rawMatch = m.value.lowercase()
            if (rawMatch.startsWith("<hr")) {
                blocks.add(DocumentBlock.HorizontalRule())
            } else {
                val tag = m.groupValues[1].lowercase()
                val inner = m.groupValues[2]
                if (rawMatch.contains("page-break")) {
                    blocks.add(DocumentBlock.PageBreak())
                } else {
                    val pType = when (tag) {
                        "h1" -> ParagraphType.HEADING_1
                        "h2" -> ParagraphType.HEADING_2
                        "h3" -> ParagraphType.HEADING_3
                        "li" -> ParagraphType.BULLET
                        else -> ParagraphType.NORMAL
                    }
                    val text = stripHtmlTags(inner)
                    blocks.add(DocumentBlock.Paragraph(type = pType, text = text))
                }
            }
        }
        return blocks.ifEmpty { listOf(DocumentBlock.Paragraph()) }
    }

    private fun stripHtmlTags(input: String): String {
        return input
            .replace(Regex("(?is)<br\\s*/?>"), "\n")
            .replace(Regex("(?is)<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .trimEnd()
    }

    private fun renderInlineHtml(
        text: String,
        spans: List<TextRunSpan>,
        defaultBold: Boolean,
        defaultSize: Int
    ): String {
        if (text.isEmpty()) return ""
        val runs = RichTextSpanEngine.resolveRunsForExport(text, spans, defaultBold, defaultSize)
        return buildString {
            runs.forEach { r ->
                val slice = escapeHtml(text.substring(r.start, r.end))
                val styles = buildList {
                    r.fontFamily?.let { add("font-family: '${escapeHtml(it)}', sans-serif") }
                    r.fontSizePt?.let { add("font-size: ${it}pt") }
                    r.textColorHex?.let { add("color: $it") }
                    r.highlightHex?.takeIf { it != "transparent" }?.let { add("background-color: $it") }
                }
                var out = if (styles.isNotEmpty()) """<span style="${styles.joinToString("; ")}">$slice</span>""" else slice
                if (r.bold) out = "<strong>$out</strong>"
                if (r.italic) out = "<em>$out</em>"
                if (r.underline) out = "<u>$out</u>"
                if (r.strike) out = "<s>$out</s>"
                append(out)
            }
        }
    }

    private fun spansToJson(spans: List<TextRunSpan>): JSONArray {
        val arr = JSONArray()
        spans.forEach { sp ->
            arr.put(
                JSONObject().apply {
                    put("start", sp.start)
                    put("end", sp.end)
                    sp.fontFamily?.let { put("fontFamily", it) }
                    sp.fontSizePt?.let { put("fontSizePt", it) }
                    put("bold", sp.bold)
                    put("italic", sp.italic)
                    put("underline", sp.underline)
                    put("strike", sp.strike)
                    sp.textColorHex?.let { put("textColorHex", it) }
                    sp.highlightHex?.let { put("highlightHex", it) }
                }
            )
        }
        return arr
    }

    private fun jsonToSpans(arr: JSONArray?): List<TextRunSpan> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    TextRunSpan(
                        start = o.optInt("start", 0),
                        end = o.optInt("end", 0),
                        fontFamily = o.optString("fontFamily", "").ifBlank { null },
                        fontSizePt = if (o.has("fontSizePt")) o.optInt("fontSizePt") else null,
                        bold = o.optBoolean("bold", false),
                        italic = o.optBoolean("italic", false),
                        underline = o.optBoolean("underline", false),
                        strike = o.optBoolean("strike", false),
                        textColorHex = o.optString("textColorHex", "").ifBlank { null },
                        highlightHex = o.optString("highlightHex", "").ifBlank { null }
                    )
                )
            }
        }
    }

    private inline fun <reified T : Enum<T>> parseEnum(name: String, default: T): T {
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }

    private fun escapeHtml(input: String): String = buildString(input.length) {
        input.forEach { ch ->
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                else -> append(ch)
            }
        }
    }
}
