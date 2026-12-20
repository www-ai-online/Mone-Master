package com.example

import android.view.inputmethod.EditorInfo
import androidx.core.view.inputmethod.EditorInfoCompat
import com.example.fmsinhalakeyboard.AnimatedGifEncoder
import com.example.fmsinhalakeyboard.GifCatalog
import com.example.fmsinhalakeyboard.GifContentSender
import com.example.fmsinhalakeyboard.GifMediaManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GifMediaAndEncoderTest {

    @Test
    fun animatedGifEncoderProducesValidLoopingMultiFrameGif89a() {
        val width = 24
        val height = 16
        val encoder = AnimatedGifEncoder(width, height, loopCount = 0)
        val frame1 = IntArray(width * height) { idx ->
            if ((idx % width) < width / 2) 0xFF0F766E.toInt() else 0xFFFFFFFF.toInt()
        }
        val frame2 = IntArray(width * height) { idx ->
            if ((idx / width) < height / 2) 0xFFE11D48.toInt() else 0xFF2563EB.toInt()
        }
        encoder.addFrame(frame1, 100)
        encoder.addFrame(frame2, 120)

        val bytes = encoder.encodeToByteArray()
        assertTrue("Encoded GIF must have valid GIF89a header", AnimatedGifEncoder.isValidGifHeader(bytes))
        assertEquals("GIF89a", String(bytes, 0, 6, Charsets.US_ASCII))
        assertEquals("GIF must end with 0x3B trailer", 0x3B, bytes.last().toInt() and 0xFF)

        val ascii = String(bytes, Charsets.ISO_8859_1)
        assertTrue("Must contain NETSCAPE2.0 looping extension", ascii.contains("NETSCAPE2.0"))

        var gceCount = 0
        for (i in 0 until bytes.size - 1) {
            if ((bytes[i].toInt() and 0xFF) == 0x21 && (bytes[i + 1].toInt() and 0xFF) == 0xF9) {
                gceCount++
            }
        }
        assertEquals("Expected one graphic control extension per frame", 2, gceCount)
    }

    @Test
    fun gifHeaderValidationAcceptsOnlyGif87aAndGif89a() {
        assertTrue(AnimatedGifEncoder.isValidGifHeader("GIF89a1234".toByteArray(Charsets.US_ASCII)))
        assertTrue(AnimatedGifEncoder.isValidGifHeader("GIF87a1234".toByteArray(Charsets.US_ASCII)))
        assertFalse(AnimatedGifEncoder.isValidGifHeader("PNG".toByteArray(Charsets.US_ASCII)))
        assertFalse(AnimatedGifEncoder.isValidGifHeader("GIF80a".toByteArray(Charsets.US_ASCII)))
        assertFalse(AnimatedGifEncoder.isValidGifHeader(ByteArray(0)))
    }

    @Test
    fun sanitizeFileKeyStripsUnsafeCharactersAndFallbackWhenEmpty() {
        assertEquals("sinhala_1", GifMediaManager.sanitizeFileKey("sinhala_1"))
        assertEquals("______bad_id__", GifMediaManager.sanitizeFileKey("../../bad/id?%"))
        assertEquals("gif_item", GifMediaManager.sanitizeFileKey(""))
    }

    @Test
    fun parseWikimediaGifUrlsFiltersNonGifHttpAndOversizedEntries() {
        val sampleJson = """
            {
              "query": {
                "pages": {
                  "1": {
                    "imageinfo": [
                      { "url": "https://upload.wikimedia.org/a.gif", "mime": "image/gif", "size": 250000 }
                    ]
                  },
                  "2": {
                    "imageinfo": [
                      { "url": "http://upload.wikimedia.org/insecure.gif", "mime": "image/gif", "size": 5000 }
                    ]
                  },
                  "3": {
                    "imageinfo": [
                      { "url": "https://upload.wikimedia.org/photo.png", "mime": "image/png", "size": 5000 }
                    ]
                  },
                  "4": {
                    "imageinfo": [
                      { "url": "https://upload.wikimedia.org/huge.gif", "mime": "image/gif", "size": 99999999 }
                    ]
                  }
                }
              }
            }
        """.trimIndent()

        val urls = GifMediaManager.parseWikimediaGifUrls(sampleJson)
        assertEquals(listOf("https://upload.wikimedia.org/a.gif"), urls)
    }

    @Test
    fun supportsGifChecksEditorMimeTypesProperly() {
        assertFalse(GifContentSender.supportsGif(null))

        val gifEditor = EditorInfo()
        EditorInfoCompat.setContentMimeTypes(gifEditor, arrayOf("image/gif", "image/png"))
        assertTrue(GifContentSender.supportsGif(gifEditor))

        val wildcardEditor = EditorInfo()
        EditorInfoCompat.setContentMimeTypes(wildcardEditor, arrayOf("image/*"))
        assertTrue(GifContentSender.supportsGif(wildcardEditor))

        val anyEditor = EditorInfo()
        EditorInfoCompat.setContentMimeTypes(anyEditor, arrayOf("*/*"))
        assertTrue(GifContentSender.supportsGif(anyEditor))

        val textOnlyEditor = EditorInfo()
        EditorInfoCompat.setContentMimeTypes(textOnlyEditor, arrayOf("text/plain"))
        assertFalse(GifContentSender.supportsGif(textOnlyEditor))
    }

    @Test
    fun gifCatalogCategoriesAndItemsHaveNonBlankSearchQueries() {
        assertEquals(20, GifCatalog.categories.size)
        var total = 0
        for (cat in GifCatalog.categories) {
            assertTrue("Category ${cat.id} searchQuery must not be blank", cat.searchQuery.isNotBlank())
            assertEquals(20, cat.items.size)
            for (item in cat.items) {
                assertTrue("Item ${item.id} searchQuery must not be blank", item.searchQuery.isNotBlank())
                total++
            }
        }
        assertEquals(400, total)
    }
}
