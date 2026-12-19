package com.example

import com.example.fmsinhalakeyboard.FmConverter
import com.example.fmsinhalakeyboard.WordSuggestionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WordSuggestionEngineTest {

    @Test
    fun bundledAssetWordLists_containAround10000RealWordsEach() {
        val enFile = File("src/main/assets/words_en.txt").takeIf { it.exists() }
            ?: File("app/src/main/assets/words_en.txt")
        val siFile = File("src/main/assets/words_si.txt").takeIf { it.exists() }
            ?: File("app/src/main/assets/words_si.txt")

        assertTrue("words_en.txt missing", enFile.exists())
        assertTrue("words_si.txt missing", siFile.exists())

        val enWords = enFile.readLines(Charsets.UTF_8).map { it.trim() }.filter { it.isNotEmpty() }
        val siWords = siFile.readLines(Charsets.UTF_8).map { it.trim() }.filter { it.isNotEmpty() }

        assertTrue("Expected ~10,000 English words, got ${enWords.size}", enWords.size >= 9900)
        assertTrue("Expected ~10,000 Sinhala words, got ${siWords.size}", siWords.size >= 10000)

        WordSuggestionEngine.loadFromListsForTest(enWords, siWords)
        val (enCount, siCount) = WordSuggestionEngine.getLoadedWordCounts()
        assertTrue(enCount >= 9900)
        assertTrue(siCount >= 10000)

        // Verify real asset suggestions strictly respect pillam
        val sa = WordSuggestionEngine.getSinhalaSuggestions("සා", 3)
        assertEquals(3, sa.size)
        assertTrue("Expected all 'සා' words, got $sa", sa.all { it.startsWith("සා") })
        assertFalse(sa.contains("සිංහල"))
        assertFalse(sa.contains("ස්තූතියි"))
        assertFalse(sa.contains("සුබ"))

        val mo = WordSuggestionEngine.getSinhalaSuggestions("මො", 3)
        assertEquals(3, mo.size)
        assertTrue("Expected all 'මො' words, got $mo", mo.all { it.startsWith("මො") })

        val we = WordSuggestionEngine.getSinhalaSuggestions("වෙ", 3)
        assertEquals(3, we.size)
        assertTrue("Expected all 'වෙ' words, got $we", we.all { it.startsWith("වෙ") })

        val wee = WordSuggestionEngine.getSinhalaSuggestions("වේ", 3)
        assertEquals(3, wee.size)
        assertTrue("Expected all 'වේ' words, got $wee", wee.all { it.startsWith("වේ") })

        // Verify English spelling correction (Levenshtein)
        val typo = WordSuggestionEngine.getEnglishSuggestions("teecher", 3)
        assertTrue("Expected 'teacher' for typo 'teecher', got $typo", typo.contains("teacher"))
    }

    @Test
    fun englishSuggestions_shortPrefixReturnsEmpty() {
        assertTrue(WordSuggestionEngine.getEnglishSuggestions("").isEmpty())
        assertTrue(WordSuggestionEngine.getEnglishSuggestions("t").isEmpty())
    }

    @Test
    fun englishSuggestions_matchesPrefixAndPreservesCapitalization() {
        val results = WordSuggestionEngine.getEnglishSuggestions("tea", limit = 3)
        assertEquals(3, results.size)
        assertTrue(results.all { it.startsWith("tea") && it != "tea" })
        val teacResults = WordSuggestionEngine.getEnglishSuggestions("teac", limit = 3)
        assertTrue("Expected 'teach' for 'teac', got $teacResults", teacResults.contains("teach"))

        val titleResults = WordSuggestionEngine.getEnglishSuggestions("Tea", limit = 3)
        assertTrue(titleResults.isNotEmpty())
        assertTrue(titleResults.all { it.first().isUpperCase() && it.drop(1).all { c -> c.isLowerCase() } })

        val upperResults = WordSuggestionEngine.getEnglishSuggestions("TEA", limit = 2)
        assertTrue(upperResults.isNotEmpty())
        assertTrue(upperResults.all { it.all { c -> c.isUpperCase() } })
    }

    @Test
    fun englishSuggestions_spellingCorrectionFindsCloseMatch() {
        val results = WordSuggestionEngine.getEnglishSuggestions("teecher", limit = 3)
        assertTrue("Expected 'teacher' for misspelled 'teecher', got $results", results.contains("teacher"))
    }

    @Test
    fun sinhalaSuggestions_blankReturnsEmpty() {
        assertTrue(WordSuggestionEngine.getSinhalaSuggestions("").isEmpty())
        assertTrue(WordSuggestionEngine.getSinhalaSuggestions("   ").isEmpty())
    }

    @Test
    fun sinhalaSuggestions_exactPrefixMatchesAndRespectsPillam() {
        val pra = WordSuggestionEngine.getSinhalaSuggestions("ප්‍ර", limit = 3)
        assertEquals(3, pra.size)
        assertTrue(pra.contains("ප්‍රධාන"))
        assertTrue(pra.contains("ප්‍රකාශ"))
        assertTrue(pra.contains("ප්‍රදේශයේ"))

        val sa = WordSuggestionEngine.getSinhalaSuggestions("සා", limit = 3)
        assertTrue("Expected 'සා' matches without 'සිංහල'/'සුබ'/'ස්තූතියි', got $sa",
            sa.isNotEmpty() && sa.all { it.startsWith("සා") })
        assertFalse(sa.contains("සිංහල"))
        assertFalse(sa.contains("සුබ"))
        assertFalse(sa.contains("ස්තූතියි"))

        val mo = WordSuggestionEngine.getSinhalaSuggestions("මො", limit = 3)
        assertTrue("Expected 'මො' matches, got $mo", mo.isNotEmpty() && mo.all { it.startsWith("මො") })

        val we = WordSuggestionEngine.getSinhalaSuggestions("වෙ", limit = 3)
        assertTrue("Expected 'වෙ' matches, got $we", we.isNotEmpty() && we.all { it.startsWith("වෙ") })

        val wee = WordSuggestionEngine.getSinhalaSuggestions("වේ", limit = 3)
        assertTrue("Expected 'වේ' matches, got $wee", wee.isNotEmpty() && wee.all { it.startsWith("වේ") })
    }

    @Test
    fun sinhalaSuggestions_bareConsonantPrefersBareBeforePillam() {
        val bareSa = WordSuggestionEngine.getSinhalaSuggestions("ස", limit = 3)
        assertTrue("Expected bare 'ස' words like 'සහ' first, got $bareSa",
            bareSa.isNotEmpty() && bareSa.first() == "සහ")
    }

    @Test
    fun fmPrefixesWithPillam_decodeAndSuggestMatchingWords() {
        // FM "id" -> "සා", "fud" -> "මො", "fj" -> "වෙ", "fja" -> "වේ", "isxy" -> "සිංහ"
        val cases = listOf(
            "id" to "සා",
            "fud" to "මො",
            "fj" to "වෙ",
            "fja" to "වේ"
        )
        for ((fm, expectedPrefix) in cases) {
            val decoded = FmConverter.fmToUnicode(fm)
            val suggestions = WordSuggestionEngine.getSinhalaSuggestions(decoded, limit = 3)
            assertTrue(
                "Expected suggestions starting with '$expectedPrefix' for FM '$fm' (decoded='$decoded'), got $suggestions",
                suggestions.isNotEmpty() && suggestions.all { it.startsWith(expectedPrefix) }
            )
        }

        val partialSinhala = FmConverter.fmToUnicode("isxy")
        val sinhalaSuggestions = WordSuggestionEngine.getSinhalaSuggestions(partialSinhala, limit = 3)
        assertTrue(sinhalaSuggestions.contains("සිංහල"))
    }
}
