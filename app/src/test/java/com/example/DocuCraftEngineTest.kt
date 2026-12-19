package com.example

import com.example.io.DocxExporter
import com.example.io.HtmlAndPrintExporter
import com.example.model.BlockAlignment
import com.example.model.BuiltInFonts
import com.example.model.DocumentBlock
import com.example.model.DocumentContent
import com.example.model.DocumentPageConfig
import com.example.model.FontOption
import com.example.model.FormatSpan
import com.example.model.GutterPosition
import com.example.model.InlineStyle
import com.example.model.MarginPreset
import com.example.model.PageMarginsMm
import com.example.model.PageOrientation
import com.example.model.PageSize
import com.example.model.ParagraphKind
import com.example.model.SinhalaConverter
import com.example.model.SpanEngine
import com.example.model.TableCell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class DocuCraftEngineTest {

    @Test
    fun sinhalaConverter_convertsUnicodeToFmAscii() {
        val convertedGreeting = SinhalaConverter.convertUnicodeToFm("ආයුබෝවන්")
        assertTrue(convertedGreeting.isNotEmpty())
        assertFalse(convertedGreeting.contains("ආ"))
        assertEquals("Hello 123!", SinhalaConverter.convertUnicodeToFm("Hello 123!"))
        assertEquals("", SinhalaConverter.convertUnicodeToFm(""))
    }

    @Test
    fun spanEngine_preservesAndSplitsStylesCleanly() {
        val text = "Hello World"
        val initial = listOf(FormatSpan(0, 5, InlineStyle(bold = true)))
        val withItalic = SpanEngine.applyStyleToRange(
            spans = initial,
            textLength = text.length,
            rangeStart = 3,
            rangeEnd = 8
        ) { it.copy(italic = true) }

        assertEquals(3, withItalic.size)
        assertEquals(InlineStyle(bold = true), withItalic[0].style)
        assertEquals(InlineStyle(bold = true, italic = true), withItalic[1].style)
        assertEquals(InlineStyle(italic = true), withItalic[2].style)

        val adjusted = SpanEngine.adjustSpansForTextEdit(
            spans = withItalic,
            oldLength = text.length,
            prefixLen = 6,
            suffixLen = 5,
            insertedLen = 3,
            typingStyle = InlineStyle(underline = true)
        )
        assertTrue(adjusted.any { it.start == 6 && it.end == 9 && it.style.underline == true })
        assertTrue(adjusted.any { it.start == 9 && it.end == 11 && it.style.italic == true })
    }

    @Test
    fun spanEngine_splitsAndMergesParagraphs() {
        val para = DocumentBlock.ParagraphBlock(
            kind = ParagraphKind.HEADING_1,
            text = "HelloWorld",
            spans = listOf(FormatSpan(0, 10, InlineStyle(bold = true, fontId = "playfair")))
        )
        val (left, right) = SpanEngine.splitParagraphAt(para, 5)
        assertEquals("Hello", left.text)
        assertEquals("World", right.text)
        assertEquals(ParagraphKind.HEADING_1, left.kind)
        assertEquals(ParagraphKind.NORMAL, right.kind)
        assertEquals(5, left.spans.first().end)
        assertEquals(0, right.spans.first().start)
        assertEquals(5, right.spans.first().end)

        val merged = SpanEngine.mergeParagraphs(left, right)
        assertEquals("HelloWorld", merged.text)
        assertEquals(1, merged.spans.size)
        assertEquals(10, merged.spans.first().end)
    }

    @Test
    fun docxExporter_producesValidOoxmlArchiveWithAdvancedFeatures() {
        val fmFont = FontOption(
            id = "fm_1",
            displayName = "FMBindumathi",
            cssFamily = "'FMBindumathi', sans-serif",
            docxName = "FMBindumathi",
            isCustomFm = true
        )
        val allFonts = BuiltInFonts.options + fmFont
        val lookup: (String) -> FontOption = { id ->
            allFonts.firstOrNull { it.id == id } ?: BuiltInFonts.options.first()
        }

        // Minimal valid 1x1 PNG header + bytes for testing ImageBlock export
        val tempPng = File.createTempFile("docucraft_test_", ".png").apply {
            writeBytes(
                byteArrayOf(
                    0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                    0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
                    0x00, 0x00, 0x00, 0x10, 0x00, 0x00, 0x00, 0x10,
                    0x08, 0x02, 0x00, 0x00, 0x00
                )
            )
            deleteOnExit()
        }

        val content = DocumentContent(
            blocks = listOf(
                DocumentBlock.ParagraphBlock(
                    kind = ParagraphKind.HEADING_1,
                    alignment = BlockAlignment.LEFT,
                    text = "Annual Report"
                ),
                DocumentBlock.ParagraphBlock(
                    kind = ParagraphKind.QUOTE,
                    text = "Important blockquote remark."
                ),
                DocumentBlock.ParagraphBlock(
                    kind = ParagraphKind.NORMAL,
                    text = "H2O and E=mc2 visit Docs",
                    spans = listOf(
                        FormatSpan(1, 2, InlineStyle(subscript = true)),
                        FormatSpan(12, 13, InlineStyle(superscript = true)),
                        FormatSpan(20, 24, InlineStyle(linkUrl = "https://example.com", underline = true))
                    )
                ),
                DocumentBlock.ParagraphBlock(
                    kind = ParagraphKind.NORMAL,
                    text = "wdhqfndajka",
                    spans = listOf(
                        FormatSpan(0, 11, InlineStyle(fontId = "fm_1", bold = true, fontSizeSp = 16f))
                    )
                ),
                DocumentBlock.ParagraphBlock(kind = ParagraphKind.BULLET, text = "First bullet item"),
                DocumentBlock.ParagraphBlock(kind = ParagraphKind.NUMBERED, text = "First numbered item"),
                DocumentBlock.ImageBlock(filePath = tempPng.absolutePath, caption = "Figure 1", widthFraction = 0.7f),
                DocumentBlock.TableBlock(
                    rows = listOf(
                        listOf(TableCell(text = "Col1", bold = true), TableCell(text = "Col2", bold = true)),
                        listOf(TableCell(text = "Val1"), TableCell(text = "Val2"))
                    )
                )
            ),
            pageConfig = DocumentPageConfig(
                pageSize = PageSize.LEGAL,
                orientation = PageOrientation.LANDSCAPE,
                marginPreset = MarginPreset.CUSTOM,
                marginsMm = PageMarginsMm(top = 20f, bottom = 20f, left = 30f, right = 25f),
                gutterMm = 10f,
                gutterPosition = GutterPosition.LEFT,
                showHeaderFooter = true,
                headerText = "DocuCraft Header",
                footerText = "DocuCraft Footer"
            )
        )

        val out = ByteArrayOutputStream()
        DocxExporter.export(content, lookup, out)
        val bytes = out.toByteArray()
        assertTrue(bytes.isNotEmpty())

        val entries = mutableMapOf<String, String>()
        val binaryEntries = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name.startsWith("word/media/")) {
                    binaryEntries.add(entry.name)
                    zip.readBytes()
                } else {
                    entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("word/document.xml"))
        assertTrue(entries.containsKey("word/styles.xml"))
        assertTrue(entries.containsKey("word/numbering.xml"))
        assertTrue(entries.containsKey("word/header1.xml"))
        assertTrue(entries.containsKey("word/footer1.xml"))
        assertTrue(binaryEntries.contains("word/media/img_1.png"))

        val docXml = entries.getValue("word/document.xml")
        assertTrue(docXml.contains("Annual Report"))
        assertTrue(docXml.contains("FMBindumathi"))
        assertTrue(docXml.contains("<w:tbl>"))
        assertTrue(docXml.contains("<w:pStyle w:val=\"Quote\"/>"))
        assertTrue(docXml.contains("<w:vertAlign w:val=\"subscript\"/>"))
        assertTrue(docXml.contains("<w:vertAlign w:val=\"superscript\"/>"))
        assertTrue(docXml.contains("<w:hyperlink"))
        assertTrue(docXml.contains("<w:drawing>"))
        assertTrue(docXml.contains("w:orient=\"landscape\""))
        assertTrue(docXml.contains("w:w=\"20160\""))

        val relsXml = entries.getValue("word/_rels/document.xml.rels")
        assertTrue(relsXml.contains("https://example.com"))
        assertTrue(relsXml.contains("media/img_1.png"))

        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val parsed = factory.newDocumentBuilder().parse(ByteArrayInputStream(docXml.toByteArray()))
        assertEquals("document", parsed.documentElement.localName)
    }

    @Test
    fun htmlExporter_generatesSemanticMarkupWithLayoutAndInlineTags() {
        val content = DocumentContent(
            blocks = listOf(
                DocumentBlock.ParagraphBlock(kind = ParagraphKind.HEADING_2, text = "Summary"),
                DocumentBlock.ParagraphBlock(kind = ParagraphKind.QUOTE, text = "Cited note"),
                DocumentBlock.ParagraphBlock(
                    kind = ParagraphKind.NORMAL,
                    text = "x2 link",
                    spans = listOf(
                        FormatSpan(1, 2, InlineStyle(superscript = true)),
                        FormatSpan(3, 7, InlineStyle(linkUrl = "https://example.org"))
                    )
                )
            ),
            pageConfig = DocumentPageConfig(
                pageSize = PageSize.LEGAL,
                orientation = PageOrientation.LANDSCAPE,
                showHeaderFooter = true,
                headerText = "Top Header",
                footerText = "Bottom Footer"
            )
        )
        val html = HtmlAndPrintExporter.toHtml(
            title = "Test Doc",
            content = content,
            fontLookup = { BuiltInFonts.options.first() },
            customFonts = emptyList(),
            embedCustomFonts = false
        )
        assertTrue(html.contains("size: legal landscape"))
        assertTrue(html.contains("Top Header"))
        assertTrue(html.contains("Bottom Footer"))
        assertTrue(html.contains("<h2"))
        assertTrue(html.contains("<blockquote"))
        assertTrue(html.contains("<sup>2</sup>"))
        assertTrue(html.contains("href=\"https://example.org\""))
    }
}
