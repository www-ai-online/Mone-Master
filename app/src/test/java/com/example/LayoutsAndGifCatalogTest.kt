package com.example

import com.example.fmsinhalakeyboard.FmKeyboardLayouts
import com.example.fmsinhalakeyboard.GifCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutsAndGifCatalogTest {

    @Test
    fun symbolLayoutsMatchHelakuruReferenceWithDotUntouched() {
        assertEquals(
            listOf(
                listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
                listOf("@", "#", "$", "%", "&", "*", "-", "=", "(", ")"),
                listOf("SHIFT", "!", "\"", "'", ":", ";", "/", "?", "BACK"),
                listOf("ABC", "LANG", ",", "SPACE", ".", "ENTER")
            ),
            FmKeyboardLayouts.symbolRows
        )

        assertEquals(
            listOf(
                listOf("~", "±", "×", "÷", "•", "°", "`", "´", "{", "}"),
                listOf("©", "£", "€", "^", "®", "¥", "_", "+", "[", "]"),
                listOf("SHIFT", "¡", "<", ">", "¢", "|", "\\", "¿", "BACK"),
                listOf("ABC", "LANG", ",", "SPACE", ".", "ENTER")
            ),
            FmKeyboardLayouts.symbolShiftRows
        )
    }

    @Test
    fun gifCatalogHasTwentyCategoriesWithTwentyItemsEach() {
        val expectedNames = listOf(
            "Sinhala", "Reactions", "Greetings", "Love", "Funny",
            "Angry", "Sorry", "Thanks", "Celebration", "Sports",
            "Animals", "Food", "Work", "Moods", "Dance",
            "Music", "Travel", "Movies", "Memes", "Misc"
        )
        assertEquals(20, GifCatalog.categories.size)
        assertEquals(expectedNames, GifCatalog.categories.map { it.name })

        val allIds = mutableSetOf<String>()
        for (cat in GifCatalog.categories) {
            assertEquals("Category ${cat.name} must have 20 items", 20, cat.items.size)
            for (item in cat.items) {
                assertTrue("Duplicate GIF id: ${item.id}", allIds.add(item.id))
                assertTrue(item.insertText.isNotBlank())
            }
        }
        assertEquals(400, allIds.size)
    }

    @Test
    fun fmSymbolOutputHintsMatchExpectedMappings() {
        val hints = FmKeyboardLayouts.FM_SYMBOL_OUTPUT_HINTS
        assertEquals("ථ", hints[":"])
        assertEquals("ත", hints[";"])
        assertEquals("රැ", hints["/"])
        assertEquals("රෑ", hints["?"])
        assertEquals("ෆ", hints["*"])
        assertEquals(",", hints[","])
        assertEquals("ළ", hints["<"])
        assertEquals("ඝ", hints[">"])
        assertEquals("ඳ", hints["|"])
        assertEquals("ඬ", hints["~"])
        assertEquals("ඤ", hints["["])
        assertEquals("ඥ", hints["{"])
        assertEquals("ඃ", hints["#"])
        assertEquals("/", hints["$"])
        assertEquals("(", hints["^"])
        assertEquals(")", hints["&"])
        assertEquals("්‍ර", hints["%"])
        assertEquals("ෟ", hints["!"])
        assertEquals("ු", hints["="])
        assertEquals("ූ", hints["+"])
        assertEquals(":", hints["("])
        assertEquals(",", hints["\""])
        assertEquals(".", hints["'"])
        assertEquals(".", hints["¡"])
        assertEquals("ළු", hints["¿"])
        assertEquals(null, hints["."])

        val skip = setOf("SHIFT", "BACK", "ABC", "LANG", "SPACE", "ENTER", ".") +
            ('0'..'9').map { it.toString() }
        val allSymbols = (FmKeyboardLayouts.symbolRows + FmKeyboardLayouts.symbolShiftRows)
            .flatten()
            .filterNot { it in skip }
        for (sym in allSymbols) {
            assertTrue("Missing FM hint for symbol $sym", hints.containsKey(sym))
        }
    }
}
