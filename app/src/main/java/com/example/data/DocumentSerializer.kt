package com.example.data

import com.example.DocumentBlock
import com.example.FontOption
import org.json.JSONArray
import org.json.JSONObject

object DocumentSerializer {

    fun toJson(blocks: List<DocumentBlock>): String {
        val arr = JSONArray()
        for (block in blocks) {
            val obj = JSONObject()
            when (block) {
                is DocumentBlock.Paragraph -> {
                    obj.put("type", "paragraph")
                    obj.put("text", block.text)
                    obj.put("fontSize", block.fontSize.toDouble())
                    obj.put("isBold", block.isBold)
                    obj.put("isItalic", block.isItalic)
                    obj.put("isUnderline", block.isUnderline)
                    block.fontOption?.let { font ->
                        val fontObj = JSONObject().apply {
                            put("id", font.id)
                            put("displayName", font.displayName)
                            put("cssFamily", font.cssFamily)
                            put("docxName", font.docxName)
                            put("format", font.format)
                            put("sizeBytes", font.sizeBytes)
                            if (font.filePath != null) put("filePath", font.filePath)
                        }
                        obj.put("fontOption", fontObj)
                    }
                }
                is DocumentBlock.Table -> {
                    obj.put("type", "table")
                    obj.put("rows", block.rows)
                    obj.put("columns", block.columns)
                    val rowsArr = JSONArray()
                    for (row in block.cells) {
                        val rowArr = JSONArray()
                        for (cell in row) {
                            rowArr.put(cell)
                        }
                        rowsArr.put(rowArr)
                    }
                    obj.put("cells", rowsArr)
                }
                is DocumentBlock.HorizontalRule -> {
                    obj.put("type", "horizontal_rule")
                }
                is DocumentBlock.PageBreak -> {
                    obj.put("type", "page_break")
                }
                else -> {}
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun fromJson(json: String): List<DocumentBlock> {
        if (json.isBlank()) return emptyList()
        return runCatching<List<DocumentBlock>> {
            val arr = JSONArray(json)
            val result = mutableListOf<DocumentBlock>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                when (obj.optString("type")) {
                    "paragraph" -> {
                        val fontObj = obj.optJSONObject("fontOption")
                        val font = fontObj?.let {
                            FontOption(
                                id = it.optString("id", "system_sans"),
                                displayName = it.optString("displayName", "System Sans"),
                                cssFamily = it.optString("cssFamily", "sans-serif"),
                                docxName = it.optString("docxName", "Arial"),
                                format = it.optString("format", "ttf"),
                                sizeBytes = it.optLong("sizeBytes", 0L),
                                filePath = if (it.has("filePath") && !it.isNull("filePath")) {
                                    it.optString("filePath")
                                } else {
                                    null
                                }
                            )
                        }
                        result.add(
                            DocumentBlock.Paragraph(
                                text = obj.optString("text", ""),
                                fontOption = font,
                                fontSize = obj.optDouble("fontSize", 14.0).toFloat(),
                                isBold = obj.optBoolean("isBold", false),
                                isItalic = obj.optBoolean("isItalic", false),
                                isUnderline = obj.optBoolean("isUnderline", false)
                            )
                        )
                    }
                    "table" -> {
                        val rows = obj.optInt("rows", 2)
                        val cols = obj.optInt("columns", 2)
                        val cellsArr = obj.optJSONArray("cells")
                        val cells = mutableListOf<List<String>>()
                        if (cellsArr != null) {
                            for (r in 0 until cellsArr.length()) {
                                val rowArr = cellsArr.optJSONArray(r) ?: continue
                                val rowList = mutableListOf<String>()
                                for (c in 0 until rowArr.length()) {
                                    rowList.add(rowArr.optString(c, ""))
                                }
                                cells.add(rowList)
                            }
                        }
                        result.add(
                            DocumentBlock.Table(
                                rows = rows,
                                columns = cols,
                                cells = cells
                            )
                        )
                    }
                    "horizontal_rule" -> result.add(DocumentBlock.HorizontalRule)
                    "page_break" -> result.add(DocumentBlock.PageBreak)
                    else -> {}
                }
            }
            result
        }.getOrElse { emptyList() }
    }

    fun exportAsPlainText(blocks: List<DocumentBlock>): String {
        val sb = StringBuilder()
        for (block in blocks) {
            when (block) {
                is DocumentBlock.Paragraph -> {
                    sb.append(block.text).append("\n\n")
                }
                is DocumentBlock.Table -> {
                    for (row in block.cells) {
                        sb.append(row.joinToString(" | ")).append("\n")
                    }
                    sb.append("\n")
                }
                is DocumentBlock.HorizontalRule -> {
                    sb.append("----------------------------------------\n\n")
                }
                is DocumentBlock.PageBreak -> {
                    sb.append("\n=== PAGE BREAK ===\n\n")
                }
                else -> {}
            }
        }
        return sb.toString().trimEnd()
    }

    fun exportAsHtml(title: String, blocks: List<DocumentBlock>): String {
        val sb = StringBuilder()
        sb.append("<!DOCTYPE html><html><head><meta charset=\"UTF-8\"><title>")
            .append(escapeHtml(title))
            .append("</title></head><body>\n")

        for (block in blocks) {
            when (block) {
                is DocumentBlock.Paragraph -> {
                    val fontCss = block.fontOption?.let {
                        "font-family: '${escapeHtml(it.cssFamily)}', sans-serif;"
                    } ?: ""
                    val boldCss = if (block.isBold) "font-weight: bold;" else ""
                    val italicCss = if (block.isItalic) "font-style: italic;" else ""
                    val underlineCss = if (block.isUnderline) "text-decoration: underline;" else ""
                    val sizeCss = "font-size: ${block.fontSize}px;"
                    sb.append("<p style=\"$fontCss $boldCss $italicCss $underlineCss $sizeCss\">")
                        .append(escapeHtml(block.text))
                        .append("</p>\n")
                }
                is DocumentBlock.Table -> {
                    sb.append("<table border=\"1\">\n")
                    for (row in block.cells) {
                        sb.append("  <tr>")
                        for (cell in row) {
                            sb.append("<td>").append(escapeHtml(cell)).append("</td>")
                        }
                        sb.append("</tr>\n")
                    }
                    sb.append("</table>\n")
                }
                is DocumentBlock.HorizontalRule -> {
                    sb.append("<hr />\n")
                }
                is DocumentBlock.PageBreak -> {
                    sb.append("<div style=\"page-break-after: always;\"></div>\n")
                }
                else -> {}
            }
        }

        sb.append("</body></html>")
        return sb.toString()
    }

    private fun escapeHtml(text: String): String {
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}
