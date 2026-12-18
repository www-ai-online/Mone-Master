package com.example.fmsinhalakeyboard

/**
 * Pure Kotlin Wijesekara Sinhala syllable composer supporting:
 * - Kombuwa-first typing (`ෙ` + `ක` -> `කෙ`, `ෙ` + `ක` + `ා` -> `කො`, `ෙ` + `ක` + `ා` + `්` -> `කෝ`, etc.)
 *   while strictly preventing consonant-first `ක` + `ෙ` -> `කෙ`.
 * - Vowel+pilla normalization (`අ` + `ැ` -> `ඇ`, `අ` + `ෑ` -> `ඈ`, `අ` + `ා` -> `ආ`,
 *   `ඔ` + `්` -> `ඕ`, `එ` + `්` -> `ඒ`, `උ` + `ෟ` -> `ඌ`, `ඔ` + `ෟ` -> `ඖ`, `ෙ` + `එ` -> `ඓ`).
 * - Dual FM & Unicode output rendering, step-by-step Backspace undo, and long-press replay snapshots.
 */
class SinhalaComposer {

    sealed class State {
        data object Empty : State()
        data class PendingKombu(val count: Int) : State()
        data class Vowel(val text: String, val trailingSign: String = "") : State()
        data class Consonant(
            val base: String,
            val medial: String = "",
            val vowelSign: String = "",
            val trailingSign: String = ""
        ) : State()

        fun toUnicode(): String = when (this) {
            Empty -> ""
            is PendingKombu -> if (count >= 2) "ෙෙ" else "ෙ"
            is Vowel -> text + trailingSign
            is Consonant -> base + medial + vowelSign + trailingSign
        }

        fun render(isFmMode: Boolean): String {
            val uni = toUnicode()
            if (uni.isEmpty()) return ""
            return if (isFmMode) FmConverter.convertUniToFm(uni) else uni
        }
    }

    data class CommitAction(
        val deleteBeforeCursor: Int,
        val commitText: String,
        val consumedPrevious: Boolean
    )

    data class Snapshot(
        val state: State,
        val history: List<State>,
        val lastCommittedLen: Int
    )

    private var state: State = State.Empty
    private val history = mutableListOf<State>()
    var lastCommittedLen: Int = 0
        private set

    fun hasActiveSyllable(): Boolean = state != State.Empty

    fun reset() {
        state = State.Empty
        history.clear()
        lastCommittedLen = 0
    }

    fun snapshot(): Snapshot = Snapshot(
        state = state,
        history = history.toList(),
        lastCommittedLen = lastCommittedLen
    )

    fun restoreAndApply(
        snap: Snapshot,
        tapAction: CommitAction,
        replacementKey: String,
        isFmMode: Boolean
    ): CommitAction {
        val currentTapLen = tapAction.commitText.length
        if (tapAction.consumedPrevious) {
            // Rewind back to pre-tap syllable state and replace whatever tapAction put on screen
            state = snap.state
            history.clear()
            history.addAll(snap.history)
            lastCommittedLen = currentTapLen
            return processKey(replacementKey, isFmMode)
        } else {
            // Pre-tap syllable was left untouched on screen; erase only tapAction's newly appended text
            state = State.Empty
            history.clear()
            lastCommittedLen = 0
            val next = startFreshState(replacementKey)
            val out = if (next != null) {
                state = next
                val rendered = next.render(isFmMode)
                lastCommittedLen = rendered.length
                rendered
            } else {
                val rendered = renderRawKey(replacementKey, isFmMode)
                lastCommittedLen = if (replacementKey in FmKeyboardLayouts.PILLA_OR_SIGNS) 0 else rendered.length
                rendered
            }
            return CommitAction(
                deleteBeforeCursor = currentTapLen,
                commitText = out,
                consumedPrevious = false
            )
        }
    }

    fun processKey(key: String, isFmMode: Boolean): CommitAction {
        when (val cur = state) {
            State.Empty -> {
                val next = startFreshState(key)
                if (next == null) {
                    val out = renderRawKey(key, isFmMode)
                    reset()
                    lastCommittedLen = out.length
                    return CommitAction(0, out, consumedPrevious = false)
                }
                history.clear()
                state = next
                val out = next.render(isFmMode)
                lastCommittedLen = out.length
                return CommitAction(0, out, consumedPrevious = false)
            }

            is State.PendingKombu -> {
                val combined: State? = when {
                    key == "ෙ" && cur.count == 1 -> State.PendingKombu(2)
                    key == "එ" && cur.count == 1 -> State.Vowel("ඓ")
                    isConsonant(key) -> State.Consonant(
                        base = key,
                        vowelSign = if (cur.count >= 2) "ෛ" else "ෙ"
                    )
                    else -> null
                }
                if (combined != null) {
                    val del = lastCommittedLen
                    history.add(cur)
                    state = combined
                    val out = combined.render(isFmMode)
                    lastCommittedLen = out.length
                    return CommitAction(del, out, consumedPrevious = true)
                }
                // Pending kombuwa wasn't consumed: leave it on screen and start fresh
                return startFreshAfterFinalizing(key, isFmMode)
            }

            is State.Vowel -> {
                val combined = combineVowel(cur, key)
                if (combined != null) {
                    val del = lastCommittedLen
                    history.add(cur)
                    state = combined
                    val out = combined.render(isFmMode)
                    lastCommittedLen = out.length
                    return CommitAction(del, out, consumedPrevious = true)
                }
                return startFreshAfterFinalizing(key, isFmMode)
            }

            is State.Consonant -> {
                val combined = combineConsonant(cur, key)
                if (combined != null) {
                    val del = lastCommittedLen
                    history.add(cur)
                    state = combined
                    val out = combined.render(isFmMode)
                    lastCommittedLen = out.length
                    return CommitAction(del, out, consumedPrevious = true)
                }
                return startFreshAfterFinalizing(key, isFmMode)
            }
        }
    }

    fun backspace(isFmMode: Boolean): CommitAction? {
        if (state == State.Empty) {
            return null
        }
        val del = lastCommittedLen
        val prev = if (history.isNotEmpty()) history.removeAt(history.lastIndex) else State.Empty
        state = prev
        if (prev == State.Empty) {
            lastCommittedLen = 0
            return CommitAction(del, "", consumedPrevious = true)
        }
        val out = prev.render(isFmMode)
        lastCommittedLen = out.length
        return CommitAction(del, out, consumedPrevious = true)
    }

    private fun startFreshAfterFinalizing(key: String, isFmMode: Boolean): CommitAction {
        history.clear()
        val next = startFreshState(key)
        if (next == null) {
            state = State.Empty
            val out = renderRawKey(key, isFmMode)
            lastCommittedLen = 0
            return CommitAction(0, out, consumedPrevious = false)
        }
        state = next
        val out = next.render(isFmMode)
        lastCommittedLen = out.length
        return CommitAction(0, out, consumedPrevious = false)
    }

    private fun startFreshState(key: String): State? = when {
        key == "ෙ" -> State.PendingKombu(1)
        isVowel(key) -> State.Vowel(key)
        isConsonant(key) || key == "ළු" -> State.Consonant(base = key)
        else -> null
    }

    private fun combineVowel(cur: State.Vowel, key: String): State? {
        if (cur.trailingSign.isNotEmpty()) return null
        val upgraded = when (cur.text to key) {
            "අ" to "ා" -> "ආ"
            "අ" to "ැ" -> "ඇ"
            "අ" to "ෑ" -> "ඈ"
            "ඇ" to "ැ" -> "ඈ"
            "උ" to "ෟ" -> "ඌ"
            "ඍ" to "ෘ" -> "ඎ"
            "එ" to "්" -> "ඒ"
            "ඔ" to "්" -> "ඕ"
            "ඔ" to "ෟ" -> "ඖ"
            else -> null
        }
        if (upgraded != null) {
            return cur.copy(text = upgraded)
        }
        if (key == "ං" || key == "ඃ") {
            return cur.copy(trailingSign = key)
        }
        return null
    }

    private fun combineConsonant(cur: State.Consonant, key: String): State? {
        if (cur.trailingSign.isNotEmpty()) return null

        // Precomposed key like "ළු" only accepts trailing ං / ඃ
        if (cur.base.length > 1) {
            return if (key == "ං" || key == "ඃ") cur.copy(trailingSign = key) else null
        }

        // Medial rakaranshaya (්‍ර) or yansaya (්‍ය)
        if ((key == RAKARANSHAYA || key == YANSAYA) && cur.medial.isEmpty()) {
            return cur.copy(medial = key)
        }

        // Trailing anusvara (ං) or visarga (ඃ)
        if (key == "ං" || key == "ඃ") {
            return cur.copy(trailingSign = key)
        }

        // Kombuwa (`ෙ`) NEVER combines backwards after a consonant (`ක` + `ෙ` != `කෙ`).
        if (key == "ෙ") {
            return null
        }

        // Vowel sign combinations
        return when {
            cur.vowelSign == "ෙ" && key == "්" -> cur.copy(vowelSign = "ේ")
            cur.vowelSign == "ෙ" && key == "ා" -> cur.copy(vowelSign = "ො")
            cur.vowelSign == "ෙ" && key == "ෟ" -> cur.copy(vowelSign = "ෞ")
            cur.vowelSign == "ො" && key == "්" -> cur.copy(vowelSign = "ෝ")
            cur.vowelSign == "ෘ" && key == "ෘ" -> cur.copy(vowelSign = "ෲ")
            cur.vowelSign.isEmpty() && key in DIRECT_CONSONANT_SIGNS -> cur.copy(vowelSign = key)
            else -> null
        }
    }

    private fun previewConsumeCheck(prevState: State, key: String): Boolean = when (prevState) {
        State.Empty -> false
        is State.PendingKombu -> (key == "ෙ" && prevState.count == 1) ||
            (key == "එ" && prevState.count == 1) ||
            isConsonant(key)
        is State.Vowel -> combineVowel(prevState, key) != null
        is State.Consonant -> combineConsonant(prevState, key) != null
    }

    private fun renderRawKey(key: String, isFmMode: Boolean): String {
        return if (isFmMode) FmConverter.convertUniToFm(key) else key
    }

    companion object {
        private const val RAKARANSHAYA = "\u0DCA\u200Dර"
        private const val YANSAYA = "\u0DCA\u200Dය"

        private val VOWELS = setOf(
            "අ", "ආ", "ඇ", "ඈ", "ඉ", "ඊ", "උ", "ඌ",
            "ඍ", "ඎ", "ඏ", "ඐ", "එ", "ඒ", "ඓ", "ඔ", "ඕ", "ඖ"
        )

        private val DIRECT_CONSONANT_SIGNS = setOf(
            "්", "ා", "ැ", "ෑ", "ි", "ී", "ු", "ූ", "ෘ", "ෟ"
        )

        fun isVowel(key: String): Boolean = key in VOWELS

        fun isConsonant(key: String): Boolean {
            if (key.length != 1) return false
            val ch = key[0]
            return ch in '\u0D9A'..'\u0DC6'
        }
    }
}
