package com.example.fmsinhalakeyboard

import android.content.Context
import java.util.UUID

data class ClipItem(
    val id: String,
    val text: String,
    val createdAtMillis: Long,
    val isPinned: Boolean = false
)

interface ClipStorage {
    fun readRaw(): String?
    fun writeRaw(raw: String)
}

class SharedPreferencesClipStorage(context: Context) : ClipStorage {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun readRaw(): String? = prefs.getString(KEY_CLIPS_DATA, null)

    override fun writeRaw(raw: String) {
        prefs.edit().putString(KEY_CLIPS_DATA, raw).apply()
    }

    companion object {
        private const val PREFS_NAME = "fm_sinhala_ime_prefs"
        private const val KEY_CLIPS_DATA = "clipboard_clips_v1"
    }
}

class ClipboardClipManager(
    private val storage: ClipStorage,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val idGenerator: () -> String = { UUID.randomUUID().toString() }
) {
    private val clips = mutableListOf<ClipItem>()

    init {
        loadFromStorage()
    }

    fun getActiveClips(): List<ClipItem> {
        val now = nowProvider()
        if (pruneExpired(now)) {
            saveToStorage()
        }
        return sortedClips()
    }

    fun addOrTouchClip(rawText: String): Boolean {
        if (rawText.isBlank()) return false
        val normalized = rawText.trimEnd('\u0000')
        val now = nowProvider()
        pruneExpired(now)

        val existingIndex = clips.indexOfFirst { it.text == normalized }
        if (existingIndex >= 0) {
            val existing = clips.removeAt(existingIndex)
            clips.add(
                0,
                existing.copy(createdAtMillis = now)
            )
        } else {
            clips.add(
                0,
                ClipItem(
                    id = idGenerator(),
                    text = normalized,
                    createdAtMillis = now,
                    isPinned = false
                )
            )
        }

        enforceMaxSize()
        saveToStorage()
        return true
    }

    fun togglePin(id: String): Boolean {
        val now = nowProvider()
        pruneExpired(now)
        val index = clips.indexOfFirst { it.id == id }
        if (index < 0) return false
        val current = clips[index]
        clips[index] = current.copy(
            isPinned = !current.isPinned,
            createdAtMillis = if (current.isPinned) now else current.createdAtMillis
        )
        saveToStorage()
        return true
    }

    fun deleteClip(id: String): Boolean {
        val removed = clips.removeAll { it.id == id }
        if (removed) {
            saveToStorage()
        }
        return removed
    }

    fun clearUnpinned() {
        if (clips.removeAll { !it.isPinned }) {
            saveToStorage()
        }
    }

    fun remainingMinutes(clip: ClipItem, now: Long = nowProvider()): Long {
        if (clip.isPinned) return 0L
        val remainingMs = (ONE_HOUR_MILLIS - (now - clip.createdAtMillis)).coerceAtLeast(0L)
        return ((remainingMs + 59_999L) / 60_000L).coerceIn(1L, 60L)
    }

    private fun pruneExpired(now: Long): Boolean {
        return clips.removeAll { !it.isPinned && (now - it.createdAtMillis) >= ONE_HOUR_MILLIS }
    }

    private fun enforceMaxSize() {
        if (clips.size <= MAX_CLIPS) return
        val unpinnedIndices = clips.indices.filter { !clips[it].isPinned }.reversed()
        for (idx in unpinnedIndices) {
            if (clips.size <= MAX_CLIPS) break
            clips.removeAt(idx)
        }
        while (clips.size > MAX_CLIPS) {
            clips.removeAt(clips.lastIndex)
        }
    }

    private fun sortedClips(): List<ClipItem> =
        clips.sortedWith(
            compareByDescending<ClipItem> { it.isPinned }
                .thenByDescending { it.createdAtMillis }
        )

    private fun loadFromStorage() {
        clips.clear()
        val raw = storage.readRaw().orEmpty()
        if (raw.isEmpty()) return

        val now = nowProvider()
        for (line in raw.split('\n')) {
            if (line.isEmpty()) continue
            val parts = line.split('\t', limit = 4)
            if (parts.size != 4) continue
            val id = parts[0]
            val createdAt = parts[1].toLongOrNull() ?: continue
            val pinned = parts[2] == "1"
            val text = unescape(parts[3])
            if (text.isBlank()) continue
            if (!pinned && (now - createdAt) >= ONE_HOUR_MILLIS) continue
            clips.add(
                ClipItem(
                    id = id,
                    text = text,
                    createdAtMillis = createdAt,
                    isPinned = pinned
                )
            )
        }
        saveToStorage()
    }

    private fun saveToStorage() {
        val serialized = sortedClips().joinToString("\n") { clip ->
            val safeId = clip.id.replace("\t", "").replace("\n", "")
            val pinnedFlag = if (clip.isPinned) "1" else "0"
            "$safeId\t${clip.createdAtMillis}\t$pinnedFlag\t${escape(clip.text)}"
        }
        storage.writeRaw(serialized)
    }

    companion object {
        const val ONE_HOUR_MILLIS = 60L * 60L * 1000L
        const val MAX_CLIPS = 40

        internal fun escape(input: String): String {
            val sb = StringBuilder(input.length + 8)
            for (ch in input) {
                when (ch) {
                    '\\' -> sb.append("\\\\")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\t' -> sb.append("\\t")
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }

        internal fun unescape(input: String): String {
            val sb = StringBuilder(input.length)
            var i = 0
            while (i < input.length) {
                val ch = input[i]
                if (ch == '\\' && i + 1 < input.length) {
                    when (input[i + 1]) {
                        '\\' -> {
                            sb.append('\\')
                            i += 2
                        }
                        'n' -> {
                            sb.append('\n')
                            i += 2
                        }
                        'r' -> {
                            sb.append('\r')
                            i += 2
                        }
                        't' -> {
                            sb.append('\t')
                            i += 2
                        }
                        else -> {
                            sb.append(ch)
                            i++
                        }
                    }
                } else {
                    sb.append(ch)
                    i++
                }
            }
            return sb.toString()
        }
    }
}
