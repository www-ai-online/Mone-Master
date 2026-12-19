package com.example.fmsinhalakeyboard

import android.content.Context
import android.graphics.Color
import android.view.View
import android.view.inputmethod.InputConnection
import android.widget.LinearLayout

class TypingSuggestionController(
    private val context: Context,
    private val topBarIconsView: View?,
    private val suggestionContainer: LinearLayout?,
    private val inputConnectionProvider: () -> InputConnection? = { null },
    private val isFmOutputActive: () -> Boolean = { false },
    private val styleProvider: () -> Pair<Int, Int> = {
        Color.parseColor("#111111") to Color.parseColor("#55332200")
    },
    private val onAfterSuggestionCommitted: () -> Unit = {}
) {
    private val currentWord = StringBuilder()

    fun onStartInput() {
        WordSuggestionEngine.ensureLoaded(context)
        resetWordAndShowIcons()
    }

    fun onCharTyped(ch: Char, isEnglishMode: Boolean) {
        WordSuggestionEngine.ensureLoaded(context)

        if (ch.isWhitespace() || ch in WORD_BOUNDARY_CHARS) {
            resetWordAndShowIcons()
            return
        }

        currentWord.append(ch)
        showSuggestionsFor(currentWord.toString(), isEnglishMode)
    }

    fun onSuggestionClicked(
        selectedWord: String,
        inputConnection: InputConnection?
    ) {
        val typedLength = currentWord.length
        val commitText = if (isFmOutputActive()) {
            FmConverter.convertUniToFm(selectedWord)
        } else {
            selectedWord
        }
        if (inputConnection != null && typedLength > 0) {
            inputConnection.beginBatchEdit()
            inputConnection.deleteSurroundingText(typedLength, 0)
            inputConnection.commitText("$commitText ", 1)
            inputConnection.endBatchEdit()
        }
        resetWordAndShowIcons()
        onAfterSuggestionCommitted()
    }

    fun onBackspace(isEnglishMode: Boolean) {
        WordSuggestionEngine.ensureLoaded(context)
        if (currentWord.isNotEmpty()) {
            currentWord.deleteCharAt(currentWord.lastIndex)
        }
        if (currentWord.isEmpty()) {
            resetWordAndShowIcons()
            return
        }

        showSuggestionsFor(currentWord.toString(), isEnglishMode)
    }

    fun refreshFromInputConnection(
        inputConnection: InputConnection?,
        isEnglishMode: Boolean,
        isFmMode: Boolean
    ) {
        WordSuggestionEngine.ensureLoaded(context)
        val ic = inputConnection ?: run {
            resetWordAndShowIcons()
            return
        }
        val rawBefore = ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        val rawToken = extractWordToken(rawBefore, isEnglishMode, isFmMode)
        if (rawToken.isEmpty()) {
            resetWordAndShowIcons()
            return
        }

        currentWord.clear()
        currentWord.append(rawToken)

        val query = when {
            isEnglishMode -> rawToken
            isFmMode -> {
                val decoded = FmConverter.fmToUnicode(rawToken)
                if (decoded.any { it in '\u0D80'..'\u0DFF' }) decoded else ""
            }
            else -> rawToken
        }

        if (query.isEmpty()) {
            resetWordAndShowIcons()
            return
        }

        showSuggestionsFor(query, isEnglishMode)
    }

    fun resetWordAndShowIcons() {
        currentWord.clear()
        SuggestionTopBarHelper.showTopBarIcons(topBarIconsView, suggestionContainer)
    }

    private fun showSuggestionsFor(prefix: String, isEnglishMode: Boolean) {
        val suggestions = if (isEnglishMode) {
            WordSuggestionEngine.getEnglishSuggestions(prefix, limit = 3)
        } else {
            WordSuggestionEngine.getSinhalaSuggestions(prefix, limit = 3)
        }

        val (textColor, dividerColor) = styleProvider()
        SuggestionTopBarHelper.updateSuggestions(
            topBarIconsView = topBarIconsView,
            suggestionContainer = suggestionContainer,
            suggestions = suggestions,
            textColor = textColor,
            dividerColor = dividerColor
        ) { selectedWord ->
            onSuggestionClicked(selectedWord, inputConnectionProvider())
        }
    }

    private fun extractWordToken(
        textBeforeCursor: String,
        isEnglishMode: Boolean,
        isFmMode: Boolean
    ): String {
        if (textBeforeCursor.isEmpty()) return ""
        return when {
            isEnglishMode -> textBeforeCursor.takeLastWhile { it in 'a'..'z' || it in 'A'..'Z' }
            isFmMode -> textBeforeCursor.takeLastWhile { !it.isWhitespace() }
            else -> textBeforeCursor.takeLastWhile {
                it in '\u0D80'..'\u0DFF' || it == '\u200C' || it == '\u200D'
            }
        }
    }

    companion object {
        private val WORD_BOUNDARY_CHARS = setOf(',', '.', '?', '!', ';', ':', '/', '-', '(', ')')
    }
}
