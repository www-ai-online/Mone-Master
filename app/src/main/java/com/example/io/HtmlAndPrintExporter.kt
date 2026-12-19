package com.example.io

import android.app.Activity
import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.model.BlockAlignment
import com.example.model.DocumentBlock
import com.example.model.DocumentContent
import com.example.model.FontOption
import com.example.model.GutterPosition
import com.example.model.InlineStyle
import com.example.model.PageOrientation
import com.example.model.PageSize
import com.example.model.ParagraphKind
import java.io.File
import java.util.Locale

object HtmlAndPrintExporter {

    fun toPlainText(content: DocumentContent): String {
        val sb = StringBuilder()
        if (content.pageConfig.showHeaderFooter && content.pageConfig.headerText.isNotBlank()) {
            sb.append(content.pageConfig.headerText).append("\n\n")
        }
        var numIdx = 1
        for (block in content.blocks) {
            when (block) {
                is DocumentBlock.ParagraphBlock -> {
                    when (block.kind) {
                        ParagraphKind.BULLET -> {
                            numIdx = 1
                            sb.append("• ").append(block.text)
                        }
                        ParagraphKind.NUMBERED -> {
                            sb.append("${numIdx++}. ").append(block.text)
                        }
                        ParagraphKind.QUOTE -> {
                            numIdx = 1
                            sb.append("> ").append(block.text)
                        }
                        else -> {
                            numIdx = 1
                            sb.append(block.text)
                        }
                    }
                    sb.append("\n\n")
                }
                is DocumentBlock.TableBlock -> {
                    numIdx = 1
                    for (row in block.rows) {
                        sb.append(row.joinToString("\t") { it.text }).append("\n")
                    }
                    sb.append("\n")
                }
                is DocumentBlock.ImageBlock -> {
                    numIdx = 1
                    val cap = block.caption.ifBlank { "Image" }
                    sb.append("[$cap]\n\n")
                }
                is DocumentBlock.HorizontalRuleBlock -> {
                    numIdx = 1
                    sb.append("----------------------------------------\n\n")
                }
                is DocumentBlock.PageBreakBlock -> {
                    numIdx = 1
                    sb.append("\n--- Page Break ---\n\n")
                }
            }
        }
        if (content.pageConfig.showHeaderFooter && content.pageConfig.footerText.isNotBlank()) {
            sb.append(content.pageConfig.footerText)
        }
        return sb.toString().trimEnd()
    }

    fun toHtml(
        title: String,
        content: DocumentContent,
        fontLookup: (String) -> FontOption,
        customFonts: List<FontOption>,
        embedCustomFonts: Boolean
    ): String {
        val cfg = content.pageConfig
        val pageSizeName = when (cfg.pageSize) {
            PageSize.A4 -> "A4"
            PageSize.LETTER -> "letter"
            PageSize.LEGAL -> "legal"
        }
        val orientName = if (cfg.orientation == PageOrientation.LANDSCAPE) "landscape" else "portrait"
        val topMm = cfg.marginsMm.top + if (cfg.gutterPosition == GutterPosition.TOP) cfg.gutterMm else 0f
        val leftMm = cfg.marginsMm.left + if (cfg.gutterPosition == GutterPosition.LEFT) cfg.gutterMm else 0f
        val rightMm = cfg.marginsMm.right
        val bottomMm = cfg.marginsMm.bottom
        val marginCss = String.format(
            Locale.US,
            "%.1fmm %.1fmm %.1fmm %.1fmm",
            topMm,
            rightMm,
            bottomMm,
            leftMm
        )

        val fontFaceCss = buildString {
            if (embedCustomFonts) {
                for (font in customFonts) {
                    val path = font.filePath ?: continue
                    val file = File(path)
                    if (!file.exists()) continue
                    val b64 = Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
                    val fmt = if (font.format == "OTF") "opentype" else "truetype"
                    append(
                        "@font-face { font-family: 'dc_${font.id}'; src: url('data:font/$fmt;base64,$b64') format('$fmt'); }\n"
                    )
                }
            }
        }

        val headerHtml = if (cfg.showHeaderFooter && cfg.headerText.isNotBlank()) {
            """<div class="doc-header">${escapeHtml(cfg.headerText)}</div>"""
        } else ""
        val footerHtml = if (cfg.showHeaderFooter && cfg.footerText.isNotBlank()) {
            """<div class="doc-footer">${escapeHtml(cfg.footerText)}</div>"""
        } else ""

        val bodyHtml = buildString {
            var listMode: ParagraphKind? = null

            fun closeList() {
                when (listMode) {
                    ParagraphKind.BULLET -> append("</ul>\n")
                    ParagraphKind.NUMBERED -> append("</ol>\n")
                    else -> Unit
                }
                listMode = null
            }

            for (block in content.blocks) {
                when (block) {
                    is DocumentBlock.ParagraphBlock -> {
                        if (block.kind == ParagraphKind.BULLET || block.kind == ParagraphKind.NUMBERED) {
                            if (listMode != block.kind) {
                                closeList()
                                listMode = block.kind
                                append(if (block.kind == ParagraphKind.BULLET) "<ul>\n" else "<ol>\n")
                            }
                            append("<li style=\"${paragraphCss(block)}\">${renderRunsHtml(block, fontLookup, embedCustomFonts)}</li>\n")
                        } else {
                            closeList()
                            val tag = when (block.kind) {
                                ParagraphKind.HEADING_1 -> "h1"
                                ParagraphKind.HEADING_2 -> "h2"
                                ParagraphKind.HEADING_3 -> "h3"
                                ParagraphKind.QUOTE -> "blockquote"
                                else -> "p"
                            }
                            val inner = renderRunsHtml(block, fontLookup, embedCustomFonts).ifEmpty { "&nbsp;" }
                            append("<$tag style=\"${paragraphCss(block)}\">$inner</$tag>\n")
                        }
                    }
                    is DocumentBlock.TableBlock -> {
                        closeList()
                        append("<table>\n")
                        for ((rIdx, row) in block.rows.withIndex()) {
                            append("<tr>")
                            for (cell in row) {
                                val cellTag = if (rIdx == 0 && cell.bold) "th" else "td"
                                val bg = cell.backgroundColorHex?.let {
                                    "background-color: #${String.format("%06X", it and 0xFFFFFFL)};"
                                }.orEmpty()
                                val weight = if (cell.bold) "font-weight: 700;" else ""
                                val fontCss = cell.fontId?.let { fid ->
                                    "font-family: ${resolveCssFamily(fid, fontLookup, embedCustomFonts)};"
                                }.orEmpty()
                                append("<$cellTag style=\"$bg$weight$fontCss\">${escapeHtml(cell.text)}</$cellTag>")
                            }
                            append("</tr>\n")
                        }
                        append("</table>\n")
                    }
                    is DocumentBlock.ImageBlock -> {
                        closeList()
                        val imgFile = File(block.filePath)
                        if (imgFile.exists()) {
                            val bytes = runCatching { imgFile.readBytes() }.getOrNull()
                            if (bytes != null) {
                                val mime = if (imgFile.name.lowercase().endsWith(".png")) "image/png" else "image/jpeg"
                                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                                val widthPct = (block.widthFraction.coerceIn(0.25f, 1f) * 100f).toInt()
                                append("<figure style=\"text-align: center; margin: 12px 0;\">")
                                append("<img src=\"data:$mime;base64,$b64\" style=\"max-width: $widthPct%; height: auto; border-radius: 4px;\"/>")
                                if (block.caption.isNotBlank()) {
                                    append("<figcaption style=\"font-size: 9pt; color: #64748B; margin-top: 4px; font-style: italic;\">${escapeHtml(block.caption)}</figcaption>")
                                }
                                append("</figure>\n")
                            }
                        }
                    }
                    is DocumentBlock.HorizontalRuleBlock -> {
                        closeList()
                        append("<hr/>\n")
                    }
                    is DocumentBlock.PageBreakBlock -> {
                        closeList()
                        append("<div class=\"page-break\"></div>\n")
                    }
                }
            }
            closeList()
        }

        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8"/>
              <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
              <title>${escapeHtml(title)}</title>
              <style>
                $fontFaceCss
                @page { size: $pageSizeName $orientName; margin: $marginCss; }
                body {
                  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
                  color: #111827;
                  margin: 0;
                  padding: 16px;
                  line-height: 1.4;
                }
                .doc-header {
                  font-size: 9pt;
                  color: #64748B;
                  border-bottom: 1px solid #E2E8F0;
                  padding-bottom: 6px;
                  margin-bottom: 16px;
                  text-align: right;
                }
                .doc-footer {
                  font-size: 9pt;
                  color: #64748B;
                  border-top: 1px solid #E2E8F0;
                  padding-top: 6px;
                  margin-top: 20px;
                  text-align: right;
                }
                h1, h2, h3, p { margin: 0 0 10px 0; }
                blockquote {
                  border-left: 3px solid #3B82F6;
                  background: #F8FAFC;
                  padding: 8px 12px;
                  margin: 8px 0 12px 0;
                  font-style: italic;
                  color: #334155;
                }
                ul, ol { margin: 0 0 10px 0; padding-left: 24px; }
                li { margin-bottom: 4px; }
                hr { border: none; border-top: 1px solid #CBD5E1; margin: 14px 0; }
                table { width: 100%; border-collapse: collapse; margin: 12px 0; }
                th, td { border: 1px solid #CBD5E1; padding: 8px 10px; text-align: left; font-size: 11pt; }
                a { color: #1D4ED8; text-decoration: underline; }
                .page-break { page-break-after: always; break-after: page; height: 1px; }
                @media print {
                  body { padding: 0; }
                }
              </style>
            </head>
            <body>
              $headerHtml
              $bodyHtml
              $footerHtml
            </body>
            </html>
        """.trimIndent()
    }

    fun printDocument(
        activity: Activity,
        title: String,
        content: DocumentContent,
        fontLookup: (String) -> FontOption,
        customFonts: List<FontOption>
    ) {
        val html = toHtml(
            title = title,
            content = content,
            fontLookup = fontLookup,
            customFonts = customFonts,
            embedCustomFonts = true
        )
        val webView = WebView(activity)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val jobName = title.ifBlank { "DocuCraft Document" }
                val printAdapter = webView.createPrintDocumentAdapter(jobName)
                val baseMedia = when (content.pageConfig.pageSize) {
                    PageSize.A4 -> PrintAttributes.MediaSize.ISO_A4
                    PageSize.LETTER -> PrintAttributes.MediaSize.NA_LETTER
                    PageSize.LEGAL -> PrintAttributes.MediaSize.NA_LEGAL
                }
                val mediaSize = if (content.pageConfig.orientation == PageOrientation.LANDSCAPE) {
                    baseMedia.asLandscape()
                } else {
                    baseMedia.asPortrait()
                }
                val attrs = PrintAttributes.Builder()
                    .setMediaSize(mediaSize)
                    .build()
                printManager.print(jobName, printAdapter, attrs)
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    private fun paragraphCss(block: DocumentBlock.ParagraphBlock): String {
        val align = when (block.alignment) {
            BlockAlignment.LEFT -> "left"
            BlockAlignment.CENTER -> "center"
            BlockAlignment.RIGHT -> "right"
            BlockAlignment.JUSTIFY -> "justify"
        }
        return "text-align: $align; line-height: ${block.lineSpacing}; font-size: ${block.kind.defaultFontSizeSp}pt;"
    }

    private fun renderRunsHtml(
        block: DocumentBlock.ParagraphBlock,
        fontLookup: (String) -> FontOption,
        embedCustomFonts: Boolean
    ): String {
        if (block.text.isEmpty()) return ""
        val points = sortedSetOf(0, block.text.length)
        for (span in block.spans) {
            points.add(span.start.coerceIn(0, block.text.length))
            points.add(span.end.coerceIn(0, block.text.length))
        }
        val pts = points.toList()
        val sb = StringBuilder()
        for (i in 0 until pts.size - 1) {
            val s = pts[i]
            val e = pts[i + 1]
            if (s >= e) continue
            var merged = InlineStyle()
            for (span in block.spans) {
                if (span.start <= s && span.end >= e) {
                    merged = merged.mergeWith(span.style)
                }
            }
            var seg = escapeHtml(block.text.substring(s, e))
            if (merged.superscript == true) seg = "<sup>$seg</sup>"
            else if (merged.subscript == true) seg = "<sub>$seg</sub>"

            val css = buildString {
                merged.fontId?.let { append("font-family: ${resolveCssFamily(it, fontLookup, embedCustomFonts)};") }
                merged.fontSizeSp?.let { append("font-size: ${it}pt;") }
                if (merged.bold == true) append("font-weight: 700;")
                if (merged.italic == true) append("font-style: italic;")
                val dec = buildList {
                    if (merged.underline == true || !merged.linkUrl.isNullOrBlank()) add("underline")
                    if (merged.strikethrough == true) add("line-through")
                }
                if (dec.isNotEmpty()) append("text-decoration: ${dec.joinToString(" ")};")
                val color = when {
                    merged.textColorHex != null -> String.format("%06X", merged.textColorHex and 0xFFFFFFL)
                    !merged.linkUrl.isNullOrBlank() -> "1D4ED8"
                    else -> null
                }
                color?.let { append("color: #$it;") }
                merged.highlightColorHex?.let { append("background-color: #${String.format("%06X", it and 0xFFFFFFL)};") }
            }
            val styled = if (css.isEmpty()) seg else "<span style=\"$css\">$seg</span>"
            val linkUrl = merged.linkUrl?.trim()?.takeIf { it.isNotEmpty() }
            if (linkUrl != null) {
                sb.append("<a href=\"${escapeHtml(linkUrl)}\" target=\"_blank\" rel=\"noopener\">$styled</a>")
            } else {
                sb.append(styled)
            }
        }
        return sb.toString()
    }

    private fun resolveCssFamily(
        fontId: String,
        fontLookup: (String) -> FontOption,
        embedCustomFonts: Boolean
    ): String {
        val opt = fontLookup(fontId)
        return if (opt.isCustomFm && embedCustomFonts) {
            "'dc_${opt.id}', sans-serif"
        } else {
            opt.cssFamily
        }
    }

    private fun escapeHtml(s: String): String = buildString(s.length) {
        for (ch in s) {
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
