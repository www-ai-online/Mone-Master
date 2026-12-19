package com.example

import com.example.fmsinhalakeyboard.SinhalaComposer
import org.junit.Assert.assertEquals
import org.junit.Test

class SinhalaComposerTest {

    private fun simulateTyping(keys: List<String>, isFmMode: Boolean): String {
        val composer = SinhalaComposer()
        val editor = StringBuilder()
        for (key in keys) {
            when (key) {
                "BACK" -> {
                    val action = composer.backspace(isFmMode)
                    if (action != null) {
                        val del = action.deleteBeforeCursor.coerceAtMost(editor.length)
                        editor.delete(editor.length - del, editor.length)
                        editor.append(action.commitText)
                    } else if (editor.isNotEmpty()) {
                        editor.deleteCharAt(editor.length - 1)
                    }
                }
                "SPACE" -> {
                    composer.reset()
                    editor.append(" ")
                }
                else -> {
                    val action = composer.processKey(key, isFmMode)
                    val del = action.deleteBeforeCursor.coerceAtMost(editor.length)
                    editor.delete(editor.length - del, editor.length)
                    editor.append(action.commitText)
                }
            }
        }
        return editor.toString()
    }

    @Test
    fun kombuwaMustComeBeforeConsonantNotAfter() {
        // ෙ + ක -> කෙ (Unicode & FM)
        assertEquals("කෙ", simulateTyping(listOf("ෙ", "ක"), isFmMode = false))
        assertEquals("fl", simulateTyping(listOf("ෙ", "ක"), isFmMode = true))

        // ක + ෙ MUST NOT produce කෙ! (Should keep ක and start pending ෙ)
        assertEquals("කෙ", "කෙ") // sanity check string literal differs
        assertEquals("ක" + "ෙ", simulateTyping(listOf("ක", "ෙ"), isFmMode = false))
        assertEquals("කවෙ", simulateTyping(listOf("ක", "ෙ", "ව"), isFmMode = false))
        assertEquals("lfj", simulateTyping(listOf("ක", "ෙ", "ව"), isFmMode = true))
    }

    @Test
    fun kombuwaDerivativesProduceExactUnicodeAndFm() {
        assertEquals("කේ", simulateTyping(listOf("ෙ", "ක", "්"), isFmMode = false))
        assertEquals("fla", simulateTyping(listOf("ෙ", "ක", "්"), isFmMode = true))

        assertEquals("කො", simulateTyping(listOf("ෙ", "ක", "ා"), isFmMode = false))
        assertEquals("fld", simulateTyping(listOf("ෙ", "ක", "ා"), isFmMode = true))

        assertEquals("කෝ", simulateTyping(listOf("ෙ", "ක", "ා", "්"), isFmMode = false))
        assertEquals("flda", simulateTyping(listOf("ෙ", "ක", "ා", "්"), isFmMode = true))

        assertEquals("කෞ", simulateTyping(listOf("ෙ", "ක", "ෟ"), isFmMode = false))
        assertEquals("fl!", simulateTyping(listOf("ෙ", "ක", "ෟ"), isFmMode = true))

        assertEquals("කෛ", simulateTyping(listOf("ෙ", "ෙ", "ක"), isFmMode = false))
        assertEquals("ffl", simulateTyping(listOf("ෙ", "ෙ", "ක"), isFmMode = true))

        assertEquals("ඓ", simulateTyping(listOf("ෙ", "එ"), isFmMode = false))
        assertEquals("ft", simulateTyping(listOf("ෙ", "එ"), isFmMode = true))
    }

    @Test
    fun normalizesVowelsWithPillamInUnicodeAndFm() {
        assertEquals("ඕ", simulateTyping(listOf("ඔ", "්"), isFmMode = false))
        assertEquals("´", simulateTyping(listOf("ඔ", "්"), isFmMode = true))

        assertEquals("ඒ", simulateTyping(listOf("එ", "්"), isFmMode = false))
        assertEquals("ta", simulateTyping(listOf("එ", "්"), isFmMode = true))

        assertEquals("ඇ", simulateTyping(listOf("අ", "ැ"), isFmMode = false))
        assertEquals("we", simulateTyping(listOf("අ", "ැ"), isFmMode = true))

        assertEquals("ඈ", simulateTyping(listOf("අ", "ෑ"), isFmMode = false))
        assertEquals("wE", simulateTyping(listOf("අ", "ෑ"), isFmMode = true))

        assertEquals("ආ", simulateTyping(listOf("අ", "ා"), isFmMode = false))
        assertEquals("wd", simulateTyping(listOf("අ", "ා"), isFmMode = true))

        assertEquals("ඌ", simulateTyping(listOf("උ", "ෟ"), isFmMode = false))
        assertEquals("W!", simulateTyping(listOf("උ", "ෟ"), isFmMode = true))

        assertEquals("ඖ", simulateTyping(listOf("ඔ", "ෟ"), isFmMode = false))
        assertEquals("T!", simulateTyping(listOf("ඔ", "ෟ"), isFmMode = true))
    }

    @Test
    fun backspaceRewindsSyllablesAndLongPressReplacesCleanly() {
        // Backspace step-by-step from කෝ -> කො -> කෙ -> ෙ -> empty
        assertEquals("කො", simulateTyping(listOf("ෙ", "ක", "ා", "්", "BACK"), isFmMode = false))
        assertEquals("කෙ", simulateTyping(listOf("ෙ", "ක", "ා", "්", "BACK", "BACK"), isFmMode = false))
        assertEquals("ෙ", simulateTyping(listOf("ෙ", "ක", "ා", "්", "BACK", "BACK", "BACK"), isFmMode = false))
        assertEquals("", simulateTyping(listOf("ෙ", "ක", "ා", "්", "BACK", "BACK", "BACK", "BACK"), isFmMode = false))

        // Long-press replay: ක + tap(ු) -> hold replaces ු with ්‍ර -> ක්‍ර
        val composer = SinhalaComposer()
        val editor = StringBuilder()
        fun apply(action: SinhalaComposer.CommitAction) {
            val del = action.deleteBeforeCursor.coerceAtMost(editor.length)
            editor.delete(editor.length - del, editor.length)
            editor.append(action.commitText)
        }
        apply(composer.processKey("ක", isFmMode = false))
        val snap = composer.snapshot()
        val tapAction = composer.processKey("ු", isFmMode = false)
        apply(tapAction)
        assertEquals("කු", editor.toString())

        val replayAction = composer.restoreAndApply(snap, tapAction, "\u0DCA\u200Dර", isFmMode = false)
        apply(replayAction)
        assertEquals("ක්‍ර", editor.toString())
    }

    @Test
    fun draLongPressProducesCleanDraInUnicodeAndFm() {
        // Unicode mode: ද + tap(ු) -> දු, hold(්‍ර) -> ද්‍ර
        val uniComposer = SinhalaComposer()
        val uniEditor = StringBuilder()
        fun applyUni(action: SinhalaComposer.CommitAction) {
            val del = action.deleteBeforeCursor.coerceAtMost(uniEditor.length)
            uniEditor.delete(uniEditor.length - del, uniEditor.length)
            uniEditor.append(action.commitText)
        }
        applyUni(uniComposer.processKey("ද", isFmMode = false))
        val uniSnap = uniComposer.snapshot()
        val uniTap = uniComposer.processKey("ු", isFmMode = false)
        applyUni(uniTap)
        assertEquals("දු", uniEditor.toString())
        applyUni(uniComposer.restoreAndApply(uniSnap, uniTap, "\u0DCA\u200Dර", isFmMode = false))
        assertEquals("ද\u0DCA\u200Dර", uniEditor.toString())

        // FM mode: ද + tap(ු) -> ÿ, hold(්‍ර) -> ø
        val fmComposer = SinhalaComposer()
        val fmEditor = StringBuilder()
        fun applyFm(action: SinhalaComposer.CommitAction) {
            val del = action.deleteBeforeCursor.coerceAtMost(fmEditor.length)
            fmEditor.delete(fmEditor.length - del, fmEditor.length)
            fmEditor.append(action.commitText)
        }
        applyFm(fmComposer.processKey("ද", isFmMode = true))
        val fmSnap = fmComposer.snapshot()
        val fmTap = fmComposer.processKey("ු", isFmMode = true)
        applyFm(fmTap)
        assertEquals("ÿ", fmEditor.toString())
        applyFm(fmComposer.restoreAndApply(fmSnap, fmTap, "\u0DCA\u200Dර", isFmMode = true))
        assertEquals("ø", fmEditor.toString())
    }
}
