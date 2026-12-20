package com.example

import com.example.fmsinhalakeyboard.FmConverter
import org.junit.Assert.assertEquals
import org.junit.Test

class FmConverterTest {

    @Test
    fun convertsBasicVowelsAndConsonants() {
        assertEquals("w", FmConverter.convertUniToFm("අ"))
        assertEquals("wd", FmConverter.convertUniToFm("ආ"))
        assertEquals("l", FmConverter.convertUniToFm("ක"))
        assertEquals("l=", FmConverter.convertUniToFm("කු"))
        assertEquals("l+", FmConverter.convertUniToFm("කූ"))
    }

    @Test
    fun appliesPostRulesForComposedSyllables() {
        assertEquals("ñ", FmConverter.convertUniToFm("මි"))
        assertEquals("ó", FmConverter.convertUniToFm("මී"))
        assertEquals("ï", FmConverter.convertUniToFm("ම්"))
        assertEquals("Ñ", FmConverter.convertUniToFm("චි"))
        assertEquals("ú", FmConverter.convertUniToFm("වි"))
        assertEquals("È", FmConverter.convertUniToFm("දි"))
    }

    @Test
    fun convertsRakaranshayaAndSpecialConsonants() {
        assertEquals("Y%S", FmConverter.convertUniToFm("ශ්‍රී"))
        assertEquals("l%", FmConverter.convertUniToFm("ක්‍ර"))
        assertEquals("%", FmConverter.convertUniToFm("්‍ර"))
        assertEquals("Õc", FmConverter.convertUniToFm("ඦ"))
        assertEquals("Õð", FmConverter.convertUniToFm("ඦි"))
        assertEquals("Õ", FmConverter.convertUniToFm("ඟ"))
        assertEquals("Ûd", FmConverter.convertUniToFm("ඟා"))
        assertEquals("~", FmConverter.convertUniToFm("ඬ"))
        assertEquals("ç", FmConverter.convertUniToFm("ඬි"))
        assertEquals("å", FmConverter.convertUniToFm("ඬ්"))
        assertEquals("[", FmConverter.convertUniToFm("ඤ"))
        assertEquals("™", FmConverter.convertUniToFm("ඤු"))
        assertEquals("{", FmConverter.convertUniToFm("ඥ"))
        assertEquals("|", FmConverter.convertUniToFm("ඳ"))
        assertEquals("¢", FmConverter.convertUniToFm("ඳි"))
        assertEquals(",xld", FmConverter.convertUniToFm("ලංකා"))
    }

    @Test
    fun preservesAsciiDigitsAndPunctuation() {
        assertEquals("2026 w, l.", FmConverter.convertUniToFm("2026 අ, ක."))
    }

    @Test
    fun convertsStandaloneVowelSignsWithoutDropping() {
        assertEquals("s", FmConverter.convertUniToFm("ි"))
        assertEquals("d", FmConverter.convertUniToFm("ා"))
        assertEquals("a", FmConverter.convertUniToFm("්"))
    }

    @Test
    fun convertsYansayaAndComposedYansaya() {
        assertEquals("H", FmConverter.convertUniToFm("්‍ය"))
        assertEquals("lH", FmConverter.convertUniToFm("ක්‍ය"))
        assertEquals("lHd", FmConverter.convertUniToFm("ක්‍යා"))
        assertEquals("fl%", FmConverter.convertUniToFm("ක්‍රෙ"))
        assertEquals("fl%a", FmConverter.convertUniToFm("ක්‍රේ"))
        assertEquals("fl%d", FmConverter.convertUniToFm("ක්‍රො"))
        assertEquals("fl%da", FmConverter.convertUniToFm("ක්‍රෝ"))
        assertEquals("flH", FmConverter.convertUniToFm("ක්‍යෙ"))
        assertEquals("´", FmConverter.convertUniToFm("ඔ්"))
        assertEquals("ta", FmConverter.convertUniToFm("එ්"))
        assertEquals("we", FmConverter.convertUniToFm("අැ"))
        assertEquals("wE", FmConverter.convertUniToFm("අෑ"))
        assertEquals(",", FmConverter.convertUniToFm(","))
        assertEquals(".", FmConverter.convertUniToFm("."))
    }

    @Test
    fun convertsFmBackToUnicodeAccurately() {
        assertEquals("මි", FmConverter.fmToUnicode("ñ"))
        assertEquals("වි", FmConverter.fmToUnicode("ú"))
        assertEquals("රි", FmConverter.fmToUnicode("ß"))
        assertEquals("ක්ෂ", FmConverter.fmToUnicode("laI"))
        assertEquals("ශ්‍රී", FmConverter.fmToUnicode("Y%S"))
        assertEquals("ආයුබෝවන්", FmConverter.fmToUnicode("wdhqfndajka"))
        assertEquals("ක්‍රෝ", FmConverter.fmToUnicode("fl%da"))
        assertEquals("ප්‍රේමය", FmConverter.fmToUnicode("fm%auh"))
        assertEquals("කෛ", FmConverter.fmToUnicode("ffl"))
        assertEquals("ෆේ", FmConverter.fmToUnicode("f*a"))
        assertEquals(
            "ලංකා",
            FmConverter.convert(",xld", FmConverter.Direction.FM_TO_UNICODE)
        )
        assertEquals(
            ",xld",
            FmConverter.convert("ලංකා", FmConverter.Direction.UNICODE_TO_FM)
        )
    }

    @Test
    fun convertsThaAndColonWithoutSwap() {
        assertEquals(":", FmConverter.convertUniToFm("ථ"))
        assertEquals("f:", FmConverter.convertUniToFm("ථෙ"))
        assertEquals("f:a", FmConverter.convertUniToFm("ථේ"))
        assertEquals("(", FmConverter.convertUniToFm(":"))
        assertEquals(":(", FmConverter.convertUniToFm("ථ:"))
        assertEquals("ථෙ", FmConverter.fmToUnicode("f:"))
        assertEquals("ථේ", FmConverter.fmToUnicode("f:a"))
        assertEquals("ථා", FmConverter.fmToUnicode(":d"))
        assertEquals(":", FmConverter.fmToUnicode(":"))
        assertEquals("(", FmConverter.fmToUnicode("("))
        assertEquals(":(", FmConverter.fmToUnicode(":("))
    }

    @Test
    fun preservesPunctuationPeriodAndCommaInFmToUnicode() {
        assertEquals(".,", FmConverter.fmToUnicode(".,"))
        assertEquals(",.", FmConverter.fmToUnicode(",."))
        assertEquals(".", FmConverter.fmToUnicode("."))
        assertEquals(",", FmConverter.fmToUnicode(","))
        assertEquals("අමිල .,", FmConverter.fmToUnicode("අමිල .,"))
        assertEquals("() -: '|/", FmConverter.fmToUnicode("() -: '|/"))
        assertEquals("අමිල () -: '|/", FmConverter.fmToUnicode("අමිල () -: '|/"))
        assertEquals("2026/09/04 (12:30) - 50%", FmConverter.fmToUnicode("2026/09/04 (12:30) - 50%"))
        assertEquals("1,000", FmConverter.fmToUnicode("1,000"))
        assertEquals("\"", FmConverter.fmToUnicode("\""))
        assertEquals("'", FmConverter.fmToUnicode("'"))
        assertEquals("සිංහල", FmConverter.fmToUnicode("isxy,"))
        assertEquals("ලංකා", FmConverter.fmToUnicode(",xld"))
        assertEquals("පරිගණක", FmConverter.fmToUnicode("mß.Kl"))
        assertEquals("ගා", FmConverter.fmToUnicode(".d"))
        assertEquals("ගු", FmConverter.fmToUnicode(".="))
        assertEquals("තු", FmConverter.fmToUnicode(";="))
    }

    @Test
    fun convertsLuLuuAndDraCorrectly() {
        // ලු <-> ¨ and ලූ <-> Æ
        assertEquals("¨", FmConverter.convertUniToFm("ලු"))
        assertEquals("Æ", FmConverter.convertUniToFm("ලූ"))
        assertEquals("ලු", FmConverter.fmToUnicode("¨"))
        assertEquals("ලූ", FmConverter.fmToUnicode("Æ"))

        // ද්‍ර <-> ø and kombuwa derivatives
        assertEquals("ø", FmConverter.convertUniToFm("ද\u0DCA\u200Dර"))
        assertEquals("ද\u0DCA\u200Dර", FmConverter.fmToUnicode("ø"))
        assertEquals("fø", FmConverter.convertUniToFm("ද\u0DCA\u200Dරෙ"))
        assertEquals("ද\u0DCA\u200Dරෙ", FmConverter.fmToUnicode("fø"))
        assertEquals("føa", FmConverter.convertUniToFm("ද\u0DCA\u200Dරේ"))
        assertEquals("ද\u0DCA\u200Dරේ", FmConverter.fmToUnicode("føa"))
        assertEquals("fød", FmConverter.convertUniToFm("ද\u0DCA\u200Dරො"))
        assertEquals("ද\u0DCA\u200Dරො", FmConverter.fmToUnicode("fød"))
        assertEquals("føda", FmConverter.convertUniToFm("ද\u0DCA\u200Dරෝ"))
        assertEquals("ද\u0DCA\u200Dරෝ", FmConverter.fmToUnicode("føda"))
    }

    @Test
    fun convertsLegacyFmSymbolsAndPunctuationToUnicode() {
        assertEquals("සිංහල/.", FmConverter.fmToUnicode("isxy,$¡"))
        assertEquals("සිංහල /.", FmConverter.fmToUnicode("isxy, $¡"))
        assertEquals("/.", FmConverter.fmToUnicode("$¡"))
        assertEquals("/", FmConverter.fmToUnicode("$"))
        assertEquals(".", FmConverter.fmToUnicode("¡"))
        assertEquals("(", FmConverter.fmToUnicode("^"))
        assertEquals(")", FmConverter.fmToUnicode("&"))
        assertEquals("(සිංහල)", FmConverter.fmToUnicode("^isxy,&"))
        assertEquals("සිංහල/.", FmConverter.fmToUnicode("isxy,$'"))
        assertEquals("සිංහල.", FmConverter.fmToUnicode("isxy,'"))
        assertEquals("සිංහල,", FmConverter.fmToUnicode("isxy,\""))
        assertEquals("සිංහල:", FmConverter.fmToUnicode("isxy,("))
        assertEquals(".,", FmConverter.fmToUnicode("¡,"))
        assertEquals("ආයුබෝවන්.", FmConverter.fmToUnicode("wdhqfndajka'"))
        assertEquals("ආයුබෝවන්,", FmConverter.fmToUnicode("wdhqfndajka\""))
        assertEquals("සිංහල", FmConverter.fmToUnicode("isxy,"))
        // Reverse Unicode -> FM remains intact
        assertEquals("isxy,", FmConverter.convertUniToFm("සිංහල"))
        assertEquals("(", FmConverter.convertUniToFm(":"))
        assertEquals("2026 w, l.", FmConverter.convertUniToFm("2026 අ, ක."))
    }

    @Test
    fun convertsCMapsToKkiAndZToUduKomaAndMixedTextAccurately() {
        assertEquals("ක්", FmConverter.fmToUnicode("C"))
        assertEquals("‘", FmConverter.fmToUnicode("z"))
        assertEquals("’", FmConverter.fmToUnicode("Z"))
        assertEquals("සිංහල email සිංහල භාෂාව", FmConverter.fmToUnicode("isxy, email සිංහල භාෂාව"))
    }

    @Test
    fun preservesStandaloneSymbolHintGlyphsInFmToUnicode() {
        val standalone = listOf(
            "?", "ඃ", "/", ")", "©", "-", ".", ":", "*",
            "ව", "ඤ", "´", "ට", "න", "ළ", "ඪ", ",",
            "ඩ", "ද්‍ර", "ඳෙ", "ඳු", "■", "කඩ", "(", "ඔ",
            "ශ්‍ර", "ධ", "ද", "ධු", "\"", "%", "ස"
        )
        for (glyph in standalone) {
            assertEquals("Expected $glyph to remain unchanged in FM->Unicode", glyph, FmConverter.fmToUnicode(glyph))
        }
        // Contextual ´ still decodes as ඕ inside FM words
        assertEquals("ඕනෑම", FmConverter.fmToUnicode("´kEu"))
    }
}
