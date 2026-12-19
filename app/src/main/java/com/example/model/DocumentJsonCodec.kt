package com.example.model

import org.json.JSONArray
import org.json.JSONObject

object DocumentJsonCodec {

    fun encode(content: DocumentContent): String {
        val root = JSONObject()
        val pc = content.pageConfig
        val cfg = JSONObject().apply {
            put("pageSize", pc.pageSize.name)
            put("orientation", pc.orientation.name)
            put("marginPreset", pc.marginPreset.name)
            put("marginsTop", pc.marginsMm.top.toDouble())
            put("marginsBottom", pc.marginsMm.bottom.toDouble())
            put("marginsLeft", pc.marginsMm.left.toDouble())
            put("marginsRight", pc.marginsMm.right.toDouble())
            put("gutterMm", pc.gutterMm.toDouble())
            put("gutterPosition", pc.gutterPosition.name)
            put("showHeaderFooter", pc.showHeaderFooter)
            put("headerText", pc.headerText)
            put("footerText", pc.footerText)
            put("viewMode", pc.viewMode.name)
            put("zoomPercent", pc.zoomPercent)
        }
        root.put("pageConfig", cfg)

        val blocksArr = JSONArray()
        for (block in content.blocks) {
            blocksArr.put(encodeBlock(block))
        }
        root.put("blocks", blocksArr)
        return root.toString()
    }

    fun decode(json: String): DocumentContent {
        return try {
            val root = JSONObject(json)
            val cfgObj = root.optJSONObject("pageConfig")
            val pageConfig = if (cfgObj != null) {
                val preset = enumValueOrDefault(cfgObj.optString("marginPreset"), MarginPreset.NORMAL)
                val marginsMm = PageMarginsMm(
                    top = cfgObj.optDouble("marginsTop", preset.marginsMm.top.toDouble()).toFloat(),
                    bottom = cfgObj.optDouble("marginsBottom", preset.marginsMm.bottom.toDouble()).toFloat(),
                    left = cfgObj.optDouble("marginsLeft", preset.marginsMm.left.toDouble()).toFloat(),
                    right = cfgObj.optDouble("marginsRight", preset.marginsMm.right.toDouble()).toFloat()
                )
                DocumentPageConfig(
                    pageSize = enumValueOrDefault(cfgObj.optString("pageSize"), PageSize.A4),
                    orientation = enumValueOrDefault(cfgObj.optString("orientation"), PageOrientation.PORTRAIT),
                    marginPreset = preset,
                    marginsMm = marginsMm,
                    gutterMm = cfgObj.optDouble("gutterMm", 0.0).toFloat().coerceIn(0f, 80f),
                    gutterPosition = enumValueOrDefault(cfgObj.optString("gutterPosition"), GutterPosition.LEFT),
                    showHeaderFooter = cfgObj.optBoolean("showHeaderFooter", true),
                    headerText = cfgObj.optString("headerText", ""),
                    footerText = cfgObj.optString("footerText", ""),
                    viewMode = enumValueOrDefault(cfgObj.optString("viewMode"), ViewMode.PRINT_LAYOUT),
                    zoomPercent = cfgObj.optInt("zoomPercent", 100).coerceIn(60, 150)
                )
            } else {
                DocumentPageConfig()
            }
            val blocksArr = root.optJSONArray("blocks")
            val blocks = mutableListOf<DocumentBlock>()
            if (blocksArr != null) {
                for (i in 0 until blocksArr.length()) {
                    decodeBlock(blocksArr.optJSONObject(i))?.let { blocks.add(it) }
                }
            }
            if (blocks.isEmpty()) {
                blocks.add(DocumentBlock.ParagraphBlock())
            }
            DocumentContent(blocks = blocks, pageConfig = pageConfig)
        } catch (_: Exception) {
            DocumentContent()
        }
    }

    private fun encodeBlock(block: DocumentBlock): JSONObject = when (block) {
        is DocumentBlock.ParagraphBlock -> JSONObject().apply {
            put("type", "paragraph")
            put("id", block.id)
            put("kind", block.kind.name)
            put("alignment", block.alignment.name)
            put("lineSpacing", block.lineSpacing.toDouble())
            put("text", block.text)
            val spansArr = JSONArray()
            for (span in block.spans) {
                spansArr.put(JSONObject().apply {
                    put("start", span.start)
                    put("end", span.end)
                    val s = span.style
                    s.fontId?.let { put("fontId", it) }
                    s.fontSizeSp?.let { put("fontSizeSp", it.toDouble()) }
                    s.bold?.let { put("bold", it) }
                    s.italic?.let { put("italic", it) }
                    s.underline?.let { put("underline", it) }
                    s.strikethrough?.let { put("strikethrough", it) }
                    s.subscript?.let { put("subscript", it) }
                    s.superscript?.let { put("superscript", it) }
                    s.textColorHex?.let { put("textColorHex", it) }
                    s.highlightColorHex?.let { put("highlightColorHex", it) }
                    s.linkUrl?.let { put("linkUrl", it) }
                })
            }
            put("spans", spansArr)
        }

        is DocumentBlock.TableBlock -> JSONObject().apply {
            put("type", "table")
            put("id", block.id)
            val rowsArr = JSONArray()
            for (row in block.rows) {
                val rowArr = JSONArray()
                for (cell in row) {
                    rowArr.put(JSONObject().apply {
                        put("id", cell.id)
                        put("text", cell.text)
                        put("bold", cell.bold)
                        cell.fontId?.let { put("fontId", it) }
                        cell.textColorHex?.let { put("textColorHex", it) }
                        cell.backgroundColorHex?.let { put("backgroundColorHex", it) }
                    })
                }
                rowsArr.put(rowArr)
            }
            put("rows", rowsArr)
        }

        is DocumentBlock.ImageBlock -> JSONObject().apply {
            put("type", "image")
            put("id", block.id)
            put("filePath", block.filePath)
            put("caption", block.caption)
            put("widthFraction", block.widthFraction.toDouble())
        }

        is DocumentBlock.HorizontalRuleBlock -> JSONObject().apply {
            put("type", "hr")
            put("id", block.id)
        }

        is DocumentBlock.PageBreakBlock -> JSONObject().apply {
            put("type", "pageBreak")
            put("id", block.id)
        }
    }

    private fun decodeBlock(obj: JSONObject?): DocumentBlock? {
        if (obj == null) return null
        val id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() }
        return when (obj.optString("type")) {
            "paragraph" -> {
                val text = obj.optString("text", "")
                val spansArr = obj.optJSONArray("spans")
                val spans = mutableListOf<FormatSpan>()
                if (spansArr != null) {
                    for (i in 0 until spansArr.length()) {
                        val sObj = spansArr.optJSONObject(i) ?: continue
                        val style = InlineStyle(
                            fontId = if (sObj.has("fontId")) sObj.optString("fontId") else null,
                            fontSizeSp = if (sObj.has("fontSizeSp")) sObj.optDouble("fontSizeSp").toFloat() else null,
                            bold = if (sObj.has("bold")) sObj.optBoolean("bold") else null,
                            italic = if (sObj.has("italic")) sObj.optBoolean("italic") else null,
                            underline = if (sObj.has("underline")) sObj.optBoolean("underline") else null,
                            strikethrough = if (sObj.has("strikethrough")) sObj.optBoolean("strikethrough") else null,
                            subscript = if (sObj.has("subscript")) sObj.optBoolean("subscript") else null,
                            superscript = if (sObj.has("superscript")) sObj.optBoolean("superscript") else null,
                            textColorHex = if (sObj.has("textColorHex")) sObj.optLong("textColorHex") else null,
                            highlightColorHex = if (sObj.has("highlightColorHex")) sObj.optLong("highlightColorHex") else null,
                            linkUrl = if (sObj.has("linkUrl")) sObj.optString("linkUrl") else null
                        )
                        if (!style.isEmpty()) {
                            spans.add(FormatSpan(sObj.optInt("start"), sObj.optInt("end"), style))
                        }
                    }
                }
                DocumentBlock.ParagraphBlock(
                    id = id,
                    kind = enumValueOrDefault(obj.optString("kind"), ParagraphKind.NORMAL),
                    alignment = enumValueOrDefault(obj.optString("alignment"), BlockAlignment.LEFT),
                    lineSpacing = obj.optDouble("lineSpacing", 1.25).toFloat().coerceIn(1.0f, 2.5f),
                    text = text,
                    spans = SpanEngine.normalizeSpans(spans, text.length)
                )
            }

            "table" -> {
                val rowsArr = obj.optJSONArray("rows") ?: return null
                val rows = mutableListOf<List<TableCell>>()
                for (r in 0 until rowsArr.length()) {
                    val rowArr = rowsArr.optJSONArray(r) ?: continue
                    val cells = mutableListOf<TableCell>()
                    for (c in 0 until rowArr.length()) {
                        val cObj = rowArr.optJSONObject(c) ?: continue
                        cells.add(
                            TableCell(
                                id = cObj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                                text = cObj.optString("text", ""),
                                bold = cObj.optBoolean("bold", false),
                                fontId = if (cObj.has("fontId")) cObj.optString("fontId") else null,
                                textColorHex = if (cObj.has("textColorHex")) cObj.optLong("textColorHex") else null,
                                backgroundColorHex = if (cObj.has("backgroundColorHex")) cObj.optLong("backgroundColorHex") else null
                            )
                        )
                    }
                    if (cells.isNotEmpty()) rows.add(cells)
                }
                if (rows.isEmpty()) null else DocumentBlock.TableBlock(id = id, rows = rows)
            }

            "image" -> {
                val path = obj.optString("filePath", "")
                if (path.isBlank()) null else DocumentBlock.ImageBlock(
                    id = id,
                    filePath = path,
                    caption = obj.optString("caption", ""),
                    widthFraction = obj.optDouble("widthFraction", 0.85).toFloat().coerceIn(0.3f, 1.0f)
                )
            }

            "hr" -> DocumentBlock.HorizontalRuleBlock(id = id)
            "pageBreak" -> DocumentBlock.PageBreakBlock(id = id)
            else -> null
        }
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String, default: T): T {
        return try {
            enumValueOf<T>(name)
        } catch (_: Exception) {
            default
        }
    }
}
