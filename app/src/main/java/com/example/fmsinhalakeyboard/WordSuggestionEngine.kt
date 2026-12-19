package com.example.fmsinhalakeyboard

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

object WordSuggestionEngine {

    private val defaultEnglishWords: List<String> = listOf(
        "teach", "teacher", "teachers", "teaching", "team", "technology", "telephone",
        "tell", "test", "text", "thank", "thanks", "that", "the", "their", "them",
        "then", "there", "these", "they", "thing", "think", "this", "time", "today",
        "together", "tomorrow", "tool", "tools", "topic", "total", "touch", "travel",
        "true", "try", "type", "typing", "understand", "unit", "update", "user",
        "valid", "value", "version", "very", "view", "voice", "want", "watch", "water",
        "way", "week", "welcome", "well", "what", "when", "where", "which", "who",
        "why", "will", "with", "without", "word", "words", "work", "working", "world",
        "write", "writing", "wrong", "year", "yes", "you", "your", "receive", "believe"
    )

    private val defaultSinhalaWords: List<String> = listOf(
        "ප්‍රධාන", "ප්‍රකාශ", "ප්‍රදේශයේ", "ප්‍රශ්න", "ප්‍රතිඵල", "ප්‍රයෝජන",
        "සිංහල", "ශ්‍රී", "ලංකා", "කාර්යාල", "ලිපිය", "අංකය", "දිනය", "නම",
        "නිවැරදි", "පහසුකම්", "කරුණාකර", "ස්තූතියි", "හොඳ", "වැඩ", "කාලය",
        "අද", "හෙට", "මම", "ඔබ", "අපි", "එය", "මේ", "සහ", "හෝ", "නමුත්",
        "සාමාන්‍ය", "සාකච්ඡා", "සාර්ථක", "සාක්ෂි", "මොකද", "මොන", "මොකක්ද",
        "වෙලා", "වෙන", "වෙන්න", "වේවා", "වේගය", "කොහොමද", "සුබ", "සුදු"
    )

    @Volatile
    private var englishWords: List<String> = defaultEnglishWords

    @Volatile
    private var englishWordsLower: List<String> = defaultEnglishWords.map { it.lowercase(Locale.ROOT) }

    @Volatile
    private var sinhalaWords: List<String> = defaultSinhalaWords

    @Volatile
    private var loaded: Boolean = false

    private val loadLock = Any()

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(loadLock) {
            if (loaded) return
            val appCtx = context.applicationContext
            val enList = loadAssetWordList(appCtx, "words_en.txt", defaultEnglishWords)
            val siList = loadAssetWordList(appCtx, "words_si.txt", defaultSinhalaWords)
            englishWords = enList
            englishWordsLower = enList.map { it.lowercase(Locale.ROOT) }
            sinhalaWords = siList
            loaded = true
        }
    }

    /**
     * Loads words from plain text files (useful for JVM tests without Android Context).
     */
    internal fun loadFromListsForTest(en: List<String>, si: List<String>) {
        val enClean = en.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase(Locale.ROOT) }
        val siClean = si.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        englishWords = enClean
        englishWordsLower = enClean.map { it.lowercase(Locale.ROOT) }
        sinhalaWords = siClean
        loaded = true
    }

    fun getLoadedWordCounts(): Pair<Int, Int> = Pair(englishWords.size, sinhalaWords.size)

    private fun loadAssetWordList(
        context: Context,
        assetFileName: String,
        fallback: List<String>
    ): List<String> {
        return try {
            val words = context.assets.open(assetFileName).use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).useLines { lines ->
                    lines.map { it.trim() }
                        .filter { it.isNotEmpty() && !it.startsWith("#") }
                        .distinct()
                        .toList()
                }
            }
            if (words.isNotEmpty()) words else fallback
        } catch (_: Exception) {
            fallback
        }
    }

    fun getEnglishSuggestions(prefix: String, limit: Int = 3): List<String> {
        val clean = prefix.trim()
        if (limit <= 0 || clean.length < 2) return emptyList()

        val words = englishWords
        val lowerWords = englishWordsLower
        val lowerInput = clean.lowercase(Locale.ROOT)
        val firstChar = lowerInput.first()
        val isAllUpper = clean.all { !it.isLetter() || it.isUpperCase() }
        val isCapitalized = clean.first().isUpperCase() && !isAllUpper

        val combined = LinkedHashSet<String>()

        // 1) Fast exact prefix matches (prefer shorter common completions first)
        val prefixMatches = mutableListOf<String>()
        for (i in words.indices) {
            val low = lowerWords[i]
            if (low.startsWith(lowerInput) && low != lowerInput) {
                prefixMatches.add(words[i])
                if (prefixMatches.size >= 40) break
            }
        }
        prefixMatches.sortBy { it.length }
        for (word in prefixMatches) {
            combined.add(word)
            if (combined.size >= limit) break
        }

        // 2) Spelling correction via Levenshtein distance (e.g., "teecher" -> "teacher")
        if (combined.size < limit) {
            val maxAllowedDistance = if (lowerInput.length <= 4) 1 else 2
            val spellingCandidates = mutableListOf<Pair<String, Int>>()
            for (i in words.indices) {
                val low = lowerWords[i]
                if (low.firstOrNull() != firstChar) continue
                if (abs(low.length - lowerInput.length) > maxAllowedDistance) continue
                val dist = levenshteinDistance(lowerInput, low)
                if (dist in 1..maxAllowedDistance) {
                    spellingCandidates.add(words[i] to dist)
                }
            }
            spellingCandidates.sortBy { it.second }
            for ((word, _) in spellingCandidates) {
                combined.add(word)
                if (combined.size >= limit) break
            }
        }

        // 3) Substring match fallback if still fewer than limit
        if (combined.size < limit) {
            val subMatches = mutableListOf<String>()
            for (i in words.indices) {
                val low = lowerWords[i]
                if (low.contains(lowerInput) && low != lowerInput && words[i] !in combined) {
                    subMatches.add(words[i])
                    if (subMatches.size >= 20) break
                }
            }
            subMatches.sortBy { it.length }
            for (word in subMatches) {
                combined.add(word)
                if (combined.size >= limit) break
            }
        }

        return combined.take(limit).map { word ->
            when {
                isAllUpper -> word.uppercase(Locale.ROOT)
                isCapitalized -> word.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
                }
                else -> word
            }
        }
    }

    private fun levenshteinDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)

        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            val temp = prev
            prev = curr
            curr = temp
        }
        return prev[b.length]
    }

    /**
     * Suggests Sinhala words strictly respecting typed vowel signs (pillam) and virama/hal kirima.
     * For example, typing "සා" only suggests words starting with "සා" (e.g., "සාමාන්‍ය", "සාකච්ඡා",
     * "සාර්ථක") and never falls back to unrelated base-consonant words like "සිංහල" or "සුබ".
     */
    fun getSinhalaSuggestions(prefix: String, limit: Int = 3): List<String> {
        val clean = normalizeSinhalaVowelSigns(prefix.trim())
        if (limit <= 0 || clean.isEmpty()) return emptyList()

        val words = sinhalaWords
        val endsWithVowelOrHal = isSinhalaModifier(clean.last())
        val results = LinkedHashSet<String>()

        // 1) Exact grapheme-boundary prefix matches (e.g., "ස" prefers "සහ", "සා" matches "සාමාන්‍ය")
        for (word in words) {
            if (word == clean) continue
            if (word.startsWith(clean) && !hasContinuingModifier(word, clean.length)) {
                results.add(word)
                if (results.size >= limit) return results.toList()
            }
        }

        // 2) If user typed a bare consonant (no pillam yet), allow words where that consonant takes a pillam
        //    ONLY when we don't have enough bare-consonant prefix matches.
        if (!endsWithVowelOrHal && results.size < limit) {
            for (word in words) {
                if (word == clean || word in results) continue
                if (word.startsWith(clean)) {
                    results.add(word)
                    if (results.size >= limit) return results.toList()
                }
            }
        }

        // 3) If still fewer than limit, allow exact syllable substring matches (preserving exact vowel signs!)
        if (results.size < limit && clean.length >= 2) {
            for (word in words) {
                if (word == clean || word in results) continue
                val idx = word.indexOf(clean)
                if (idx >= 0 && !hasContinuingModifier(word, idx + clean.length)) {
                    results.add(word)
                    if (results.size >= limit) return results.toList()
                }
            }
        }

        return results.take(limit)
    }

    /**
     * Composes split Sinhala vowel signs produced by some legacy FM decoders or typing sequences:
     * ෙ + ් -> ේ, ෙ + ා + ් -> ෝ, ෙ + ා -> ො, ෙ + ෟ -> ෞ, ෙ + ෙ -> ෛ.
     */
    internal fun normalizeSinhalaVowelSigns(text: String): String {
        if (text.indexOf('\u0DD9') < 0) return text
        return text
            .replace("\u0DD9\u0DCF\u0DCA", "\u0DDD") // ෙ + ා + ් -> ෝ
            .replace("\u0DD9\u0DCA", "\u0DDA")       // ෙ + ් -> ේ
            .replace("\u0DD9\u0DCF", "\u0DDC")       // ෙ + ා -> ො
            .replace("\u0DD9\u0DDF", "\u0DDE")       // ෙ + ෟ -> ෞ
            .replace("\u0DD9\u0DD9", "\u0DDB")       // ෙ + ෙ -> ෛ
    }

    /**
     * Checks whether the character right after a matched prefix is a combining Sinhala
     * vowel sign (pillama), virama (hal kirima), or ZWJ conjunct marker.
     * Prevents "ස" from falsely matching "සි"/"සා", and prevents "වෙ" from falsely matching "වේ".
     */
    private fun hasContinuingModifier(word: String, nextIndex: Int): Boolean {
        if (nextIndex >= word.length) return false
        val ch = word[nextIndex]
        return isSinhalaModifier(ch) || ch == '\u200D'
    }

    private fun isSinhalaModifier(ch: Char): Boolean {
        return ch == '\u0DCA' || // Virama / Al-lakuna (්)
            ch in '\u0DCF'..'\u0DDF' || // Pillam (ා ැ ෑ ි ී ු ූ ෘ ෙ ේ ෛ ො ෝ ෞ ෟ)
            ch == '\u0DF2' || ch == '\u0DF3' // Long vocalic signs
    }
}
