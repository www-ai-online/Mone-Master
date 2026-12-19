package com.example.editor

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.pdf.PrintedPdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.MetricAffectingSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import com.example.data.DocumentStorageRepository
import com.example.model.BlockAlignment
import com.example.model.DocumentBlock
import com.example.model.MarginSize
import com.example.model.PageSize
import com.example.model.ParagraphType
import com.example.model.TextRunSpan
import java.io.FileOutputStream

class DocumentPrintAdapter(
    private val context: Context,
    private val jobName: String,
    private val blocks: List<DocumentBlock>,
    private val pageSize: PageSize,
    private val marginSize: MarginSize,
    private val lineSpacing: String,
    private val repository: DocumentStorageRepository
) : PrintDocumentAdapter() {

    private var pdfDocument: PrintedPdfDocument? = null
    private var printAttrs: PrintAttributes? = null

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        pdfDocument = PrintedPdfDocument(context, newAttributes)
        printAttrs = newAttributes

        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }

        val totalPages = renderPages(dryRun = true).coerceAtLeast(1)
        val info = PrintDocumentInfo.Builder(jobName.ifBlank { "DocuCraft_Document" } + ".pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(totalPages)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        val doc = pdfDocument ?: PrintedPdfDocument(
            context,
            printAttrs ?: PrintAttributes.Builder().build()
        )
        renderPages(dryRun = false, targetDoc = doc)

        if (cancellationSignal?.isCanceled == true) {
            callback.onWriteCancelled()
            doc.close()
            pdfDocument = null
            return
        }

        try {
            FileOutputStream(destination.fileDescriptor).use { out ->
                doc.writeTo(out)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.message)
        } finally {
            doc.close()
            pdfDocument = null
        }
    }

    private fun renderPages(dryRun: Boolean, targetDoc: PrintedPdfDocument? = null): Int {
        val pageWidth = pageSize.widthPts
        val pageHeight = pageSize.heightPts
        val margin = marginSize.marginPts.toFloat()
        val contentWidth = (pageWidth - margin * 2).toInt().coerceAtLeast(120)
        val lineMultiplier = lineSpacing.toFloatOrNull() ?: 1.5f

        var pageCount = 1
        var currentPage: PdfDocument.Page? = if (!dryRun) targetDoc?.startPage(0) else null
        var canvas: Canvas? = currentPage?.canvas
        var y = margin

        fun nextPage() {
            if (!dryRun && currentPage != null) {
                targetDoc?.finishPage(currentPage)
            }
            pageCount++
            if (!dryRun) {
                currentPage = targetDoc?.startPage(pageCount - 1)
                canvas = currentPage?.canvas
            }
            y = margin
        }

        val rulePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1.5f
        }
        val cellBgPaint = Paint().apply {
            color = Color.parseColor("#F1F5F9")
            style = Paint.Style.FILL
        }
        val cellBorderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }

        var numberedCounter = 1
        blocks.forEach { block ->
            if (block !is DocumentBlock.Paragraph || block.type != ParagraphType.NUMBERED) {
                numberedCounter = 1
            }

            when (block) {
                is DocumentBlock.PageBreak -> {
                    nextPage()
                }
                is DocumentBlock.HorizontalRule -> {
                    if (y + 18f > pageHeight - margin) nextPage()
                    y += 8f
                    canvas?.drawLine(margin, y, pageWidth - margin, y, rulePaint)
                    y += 10f
                }
                is DocumentBlock.Paragraph -> {
                    val baseSize = RichTextSpanEngine.baseFontSizeForType(block.type)
                    val baseBold = RichTextSpanEngine.baseBoldForType(block.type)
                    val prefix = when (block.type) {
                        ParagraphType.BULLET -> "• "
                        ParagraphType.NUMBERED -> "${numberedCounter++}. "
                        else -> ""
                    }
                    val fullText = prefix + block.text
                    val shiftedSpans = if (prefix.isEmpty()) block.spans else {
                        RichTextSpanEngine.shiftSpans(block.spans, prefix.length)
                    }
                    val spannable = buildSpannable(fullText, shiftedSpans, baseSize, baseBold)
                    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#111827")
                        textSize = baseSize.toFloat()
                        typeface = repository.resolveNativeTypeface(null)
                    }
                    val align = when (block.alignment) {
                        BlockAlignment.CENTER -> Layout.Alignment.ALIGN_CENTER
                        BlockAlignment.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                        else -> Layout.Alignment.ALIGN_NORMAL
                    }
                    val indent = if (prefix.isNotEmpty()) 12f else 0f
                    val layout = StaticLayout.Builder
                        .obtain(spannable, 0, spannable.length, paint, (contentWidth - indent).toInt().coerceAtLeast(80))
                        .setAlignment(align)
                        .setLineSpacing(0f, lineMultiplier)
                        .build()

                    val blockHeight = layout.height.toFloat() + 6f
                    if (y + blockHeight > pageHeight - margin) {
                        nextPage()
                    }
                    canvas?.save()
                    canvas?.translate(margin + indent, y)
                    layout.draw(canvas)
                    canvas?.restore()
                    y += blockHeight
                }
                is DocumentBlock.Table -> {
                    val cols = block.rows.maxOfOrNull { it.size } ?: 1
                    val colWidth = contentWidth / cols.coerceAtLeast(1)
                    block.rows.forEach { row ->
                        val cellLayouts = row.map { cell ->
                            val sp = buildSpannable(cell.text, cell.spans, 11, cell.isHeader)
                            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.parseColor("#111827")
                                textSize = 11f
                                typeface = repository.resolveNativeTypeface(null)
                            }
                            StaticLayout.Builder
                                .obtain(sp, 0, sp.length, tp, (colWidth - 12).coerceAtLeast(30))
                                .setLineSpacing(0f, 1.2f)
                                .build()
                        }
                        val rowHeight = (cellLayouts.maxOfOrNull { it.height } ?: 16) + 12f
                        if (y + rowHeight > pageHeight - margin) {
                            nextPage()
                        }
                        row.forEachIndexed { cIdx, cell ->
                            val left = margin + cIdx * colWidth
                            val right = left + colWidth
                            if (cell.isHeader) {
                                canvas?.drawRect(left, y, right, y + rowHeight, cellBgPaint)
                            }
                            canvas?.drawRect(left, y, right, y + rowHeight, cellBorderPaint)
                            canvas?.save()
                            canvas?.translate(left + 6f, y + 6f)
                            cellLayouts[cIdx].draw(canvas)
                            canvas?.restore()
                        }
                        y += rowHeight
                    }
                    y += 8f
                }
            }
        }

        if (!dryRun && currentPage != null) {
            targetDoc?.finishPage(currentPage)
        }
        return pageCount
    }

    private fun buildSpannable(
        text: String,
        spans: List<TextRunSpan>,
        baseSizePt: Int,
        baseBold: Boolean
    ): SpannableStringBuilder {
        val sb = SpannableStringBuilder(text)
        if (baseBold && text.isNotEmpty()) {
            sb.setSpan(StyleSpan(Typeface.BOLD), 0, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        spans.forEach { sp ->
            val s = sp.start.coerceIn(0, text.length)
            val e = sp.end.coerceIn(0, text.length)
            if (s < e) {
                sp.fontFamily?.let { fam ->
                    val tf = repository.resolveNativeTypeface(fam)
                    sb.setSpan(CustomTypefaceSpan(tf), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                sp.fontSizePt?.let { pt ->
                    sb.setSpan(AbsoluteSizeSpan(pt, false), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                val style = when {
                    (sp.bold || baseBold) && sp.italic -> Typeface.BOLD_ITALIC
                    sp.bold || baseBold -> Typeface.BOLD
                    sp.italic -> Typeface.ITALIC
                    else -> null
                }
                if (style != null) {
                    sb.setSpan(StyleSpan(style), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                if (sp.underline) {
                    sb.setSpan(UnderlineSpan(), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                if (sp.strike) {
                    sb.setSpan(StrikethroughSpan(), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                sp.textColorHex?.let { hex ->
                    runCatching { Color.parseColor(hex) }.getOrNull()?.let { colorInt ->
                        sb.setSpan(ForegroundColorSpan(colorInt), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                }
                sp.highlightHex?.takeIf { it != "transparent" }?.let { hex ->
                    runCatching { Color.parseColor(hex) }.getOrNull()?.let { colorInt ->
                        sb.setSpan(BackgroundColorSpan(colorInt), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                }
            }
        }
        return sb
    }

    private class CustomTypefaceSpan(private val customTypeface: Typeface) : MetricAffectingSpan() {
        override fun updateDrawState(tp: TextPaint) {
            apply(tp)
        }

        override fun updateMeasureState(tp: TextPaint) {
            apply(tp)
        }

        private fun apply(paint: Paint) {
            val oldStyle = paint.typeface?.style ?: Typeface.NORMAL
            val tf = Typeface.create(customTypeface, oldStyle)
            paint.typeface = tf
        }
    }
}
