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
        // Primary / ?123 symbol keys
        assertEquals("?", hints["@"])
        assertEquals("ඃ", hints["#"])
        assertEquals("/", hints["$"])
        assertEquals(")", hints["%"])
        assertEquals(")", hints["&"])
        assertEquals("©", hints["*"])
        assertEquals("-", hints["-"])
        assertEquals(".", hints["="])
        assertEquals(":", hints["("])
        assertEquals("*", hints[")"])
        assertEquals("ව", hints["!"])
        assertEquals("ඤ", hints["\""])
        assertEquals("´", hints["'"])
        assertEquals("ට", hints[":"])
        assertEquals("න", hints[";"])
        assertEquals("ළ", hints["/"])
        assertEquals("ඪ", hints["?"])
        assertEquals(",", hints[","])
        // Secondary / shifted symbol keys
        assertEquals("ඩ", hints["~"])
        assertEquals("ද්‍ර", hints["±"])
        assertEquals("ඳෙ", hints["×"])
        assertEquals("ඳු", hints["÷"])
        assertEquals("■", hints["•"])
        assertEquals("කඩ", hints["°"])
        assertEquals("(", hints["`"])
        assertEquals("ඔ", hints["´"])
        assertEquals("ශ්‍ර", hints["{"])
        assertEquals("-", hints["}"])
        assertEquals("ධ", hints["©"])
        assertEquals("ද", hints["£"])
        assertEquals("C", hints["€"])
        assertEquals("(", hints["^"])
        assertEquals("ධු", hints["®"])
        assertEquals("ට", hints["¥"])
        assertEquals("\"", hints["_"])
        assertEquals("ඪ", hints["+"])
        assertEquals("ඤ", hints["["])
        assertEquals("%", hints["]"])
        assertEquals(".", hints["¡"])
        assertEquals("C", hints["<"])
        assertEquals("ස", hints[">"])
        assertEquals("ද", hints["¢"])
        assertEquals("ඤ", hints["|"])
        assertEquals("ට", hints["\\"])
        assertEquals("ළ", hints["¿"])
        // Bottom-row dot key remains untouched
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
