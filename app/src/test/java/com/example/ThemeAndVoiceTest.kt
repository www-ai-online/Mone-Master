package com.example

import android.view.inputmethod.EditorInfo
import com.example.fmsinhalakeyboard.AppliedKeyboardTheme
import com.example.fmsinhalakeyboard.EnterActionResolver
import com.example.fmsinhalakeyboard.EnterActionType
import com.example.fmsinhalakeyboard.FmConverter
import com.example.fmsinhalakeyboard.FmKeyboardLayouts
import com.example.fmsinhalakeyboard.KeyBorderShape
import com.example.fmsinhalakeyboard.KeyboardThemeRepository
import com.example.fmsinhalakeyboard.StreamingSpeechDiff
import com.example.fmsinhalakeyboard.TopBarThemeManager
import com.example.fmsinhalakeyboard.VoiceDictationController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeAndVoiceTest {

    @Test
    fun `theme repository provides 50 distinct free themes per category totaling 200`() {
        assertEquals(50, KeyboardThemeRepository.colorThemes.size)
        assertEquals(50, KeyboardThemeRepository.gradientThemes.size)
        assertEquals(50, KeyboardThemeRepository.radialThemes.size)
        assertEquals(50, KeyboardThemeRepository.borderThemes.size)
        assertEquals(200, KeyboardThemeRepository.allThemes.size)

        val uniqueIds = KeyboardThemeRepository.allThemes.map { it.id }.toSet()
        assertEquals(200, uniqueIds.size)

        assertTrue(KeyBorderShape.entries.size >= 5)
        assertEquals(KeyBorderShape.PILL, KeyBorderShape.fromId("pill"))

        val defaults = AppliedKeyboardTheme()
        assertEquals(1.0f, defaults.keySizeScale, 0.001f)
        assertEquals(2.0f, defaults.keySpacingDp, 0.001f)
        assertEquals(1.0f, defaults.keyTextSizeScale, 0.001f)
        assertTrue(defaults.isDefaultLayout)

        val resized = defaults.copy(keySizeScale = 1.15f, keySpacingDp = 4.0f)
        assertFalse(resized.isDefaultLayout)

        val resizedText = defaults.copy(keyTextSizeScale = 1.25f)
        assertFalse(resizedText.isDefaultLayout)
    }

    @Test
    fun `enter action resolver maps Search, Go, Send, Next, Done vs multiline Newline`() {
        assertEquals(
            EnterActionType.SEARCH,
            EnterActionResolver.resolve(EditorInfo.IME_ACTION_SEARCH, EditorInfo.TYPE_CLASS_TEXT)
        )
        assertEquals(
            EnterActionType.GO,
            EnterActionResolver.resolve(EditorInfo.IME_ACTION_GO, EditorInfo.TYPE_CLASS_TEXT)
        )
        assertEquals(
            EnterActionType.SEND,
            EnterActionResolver.resolve(EditorInfo.IME_ACTION_SEND, EditorInfo.TYPE_CLASS_TEXT)
        )
        assertEquals(
            EnterActionType.NEXT,
            EnterActionResolver.resolve(EditorInfo.IME_ACTION_NEXT, EditorInfo.TYPE_CLASS_TEXT)
        )
        assertEquals(
            EnterActionType.DONE,
            EnterActionResolver.resolve(EditorInfo.IME_ACTION_DONE, EditorInfo.TYPE_CLASS_TEXT)
        )
        assertEquals(
            EnterActionType.NEWLINE,
            EnterActionResolver.resolve(
                EditorInfo.IME_ACTION_SEND or EditorInfo.IME_FLAG_NO_ENTER_ACTION,
                EditorInfo.TYPE_CLASS_TEXT or EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE
            )
        )
        assertEquals(
            EnterActionType.NEWLINE,
            EnterActionResolver.resolve(
                EditorInfo.IME_ACTION_NONE,
                EditorInfo.TYPE_CLASS_TEXT or EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE
            )
        )
    }

    @Test
    fun `voice dictation silence timeout is configured to 5 seconds`() {
        assertEquals(5000L, VoiceDictationController.COMPLETE_SILENCE_LENGTH_MS)
        assertEquals(5000L, VoiceDictationController.POSSIBLY_COMPLETE_SILENCE_LENGTH_MS)
        assertEquals(1500L, VoiceDictationController.MINIMUM_SPEECH_LENGTH_MS)
    }

    @Test
    fun `symbols shift layout includes all extended symbols shown in reference layout`() {
        assertEquals(5, FmKeyboardLayouts.symbolRows.size)
        assertEquals(5, FmKeyboardLayouts.symbolShiftRows.size)
        val flattened = FmKeyboardLayouts.symbolShiftRows.flatten().toSet()
        val requiredSymbols = listOf(
            "~", "±", "×", "÷", "•", "°", "`", "´", "{", "}",
            "©", "£", "€", "^", "®", "¥", "_", "+", "[", "]",
            "¡", "<", ">", "¢", "|", "\\", "¿"
        )
        for (symbol in requiredSymbols) {
            assertTrue("Missing symbol $symbol", symbol in flattened)
        }
    }

    @Test
    fun `streaming speech diff handles FM conversion including mi and vi without duplication`() {
        assertEquals("ñ", FmConverter.convertUniToFm("මි"))
        assertEquals("ú", FmConverter.convertUniToFm("වි"))

        // Step 1: user starts saying "ම"
        val p1 = StreamingSpeechDiff.computePatch(
            previouslyCommitted = "",
            rawSpokenText = "ම",
            convertToFm = true,
            appendTrailingSpace = false
        )
        assertNotNull(p1)
        assertEquals(0, p1!!.deleteBeforeCursor)
        assertEquals("u", p1.commitText)

        // Step 2: recognizer refines partial to "මි" -> cleanly replaces "u" with "ñ"
        val p2 = StreamingSpeechDiff.computePatch(
            previouslyCommitted = p1.updatedCommittedText,
            rawSpokenText = "මි",
            convertToFm = true,
            appendTrailingSpace = false
        )
        assertNotNull(p2)
        assertEquals(1, p2!!.deleteBeforeCursor)
        assertEquals("ñ", p2.commitText)

        // Step 3: recognizer streams "මි වි" -> keeps "ñ", only appends " ú"
        val p3 = StreamingSpeechDiff.computePatch(
            previouslyCommitted = p2.updatedCommittedText,
            rawSpokenText = "මි වි",
            convertToFm = true,
            appendTrailingSpace = false
        )
        assertNotNull(p3)
        assertEquals(0, p3!!.deleteBeforeCursor)
        assertEquals(" ú", p3.commitText)
        assertEquals("ñ ú", p3.updatedCommittedText)

        // Step 4: final utterance adds trailing space without repeating already-committed chars
        val p4 = StreamingSpeechDiff.computePatch(
            previouslyCommitted = p3.updatedCommittedText,
            rawSpokenText = "මි වි",
            convertToFm = true,
            appendTrailingSpace = true
        )
        assertNotNull(p4)
        assertEquals(0, p4!!.deleteBeforeCursor)
        assertEquals(" ", p4.commitText)
    }

    @Test
    fun `streaming speech diff streams Sinhala and English Unicode cleanly`() {
        val p1 = StreamingSpeechDiff.computePatch(
            previouslyCommitted = "",
            rawSpokenText = "සුභ",
            convertToFm = false,
            appendTrailingSpace = false
        )!!
        assertEquals("සුභ", p1.commitText)

        val p2 = StreamingSpeechDiff.computePatch(
            previouslyCommitted = p1.updatedCommittedText,
            rawSpokenText = "සුභ උදෑසනක්",
            convertToFm = false,
            appendTrailingSpace = true
        )!!
        assertEquals(0, p2.deleteBeforeCursor)
        assertEquals(" උදෑසනක් ", p2.commitText)
        assertEquals("සුභ උදෑසනක් ", p2.updatedCommittedText)
    }

    @Test
    fun `top bar theme manager provides 12 distinct free solid and gradient themes`() {
        val themes = TopBarThemeManager.themes
        assertEquals(12, themes.size)
        assertEquals(12, themes.map { it.id }.toSet().size)
        assertTrue(themes.any { it.isGradient })
        assertTrue(themes.any { !it.isGradient })
        assertNotNull(themes.find { it.id == "tb_light" })
    }

    @Test
    fun `top bar style computes contrasting icon tint for light and dark backgrounds`() {
        val darkBg = 0xFF1E1B4B.toInt()
        val lightBg = 0xFFF8FAFC.toInt()
        assertEquals(0xFFFFFFFF.toInt(), com.example.fmsinhalakeyboard.TopBarStyle.computeContrastingIconTint(darkBg))
        assertEquals(0xFF0F172A.toInt(), com.example.fmsinhalakeyboard.TopBarStyle.computeContrastingIconTint(lightBg))
    }
}
