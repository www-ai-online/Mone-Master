package com.example

import com.example.fmsinhalakeyboard.ClipStorage
import com.example.fmsinhalakeyboard.ClipboardClipManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardClipManagerTest {

    private class FakeStorage : ClipStorage {
        var raw: String? = null
        override fun readRaw(): String? = raw
        override fun writeRaw(raw: String) {
            this.raw = raw
        }
    }

    @Test
    fun `unpinned clips stay active before 1 hour and expire after 1 hour`() {
        val storage = FakeStorage()
        var currentTimeMs = 1_000_000L
        var nextId = 1
        val manager = ClipboardClipManager(
            storage = storage,
            nowProvider = { currentTimeMs },
            idGenerator = { "id_${nextId++}" }
        )

        manager.addOrTouchClip("ඔබට සුභ දවසක්!")
        assertEquals(1, manager.getActiveClips().size)

        // 59 minutes later -> still present
        currentTimeMs += 59 * 60 * 1000L
        val beforeExpiry = manager.getActiveClips()
        assertEquals(1, beforeExpiry.size)
        assertEquals(1L, manager.remainingMinutes(beforeExpiry.first(), currentTimeMs))

        // 60 minutes total -> automatically expired
        currentTimeMs += 60 * 1000L
        assertTrue(manager.getActiveClips().isEmpty())
    }

    @Test
    fun `pinned clips survive past 1 hour and sort above unpinned clips`() {
        val storage = FakeStorage()
        var currentTimeMs = 5_000_000L
        var nextId = 1
        val manager = ClipboardClipManager(
            storage = storage,
            nowProvider = { currentTimeMs },
            idGenerator = { "id_${nextId++}" }
        )

        manager.addOrTouchClip("Pinned message")
        manager.togglePin("id_1")
        manager.addOrTouchClip("Temporary copy")

        val listNow = manager.getActiveClips()
        assertEquals(2, listNow.size)
        assertEquals("Pinned message", listNow[0].text)
        assertTrue(listNow[0].isPinned)
        assertEquals("Temporary copy", listNow[1].text)
        assertFalse(listNow[1].isPinned)

        // Advance 24 hours -> only pinned survives
        currentTimeMs += 24 * ClipboardClipManager.ONE_HOUR_MILLIS
        val after24h = manager.getActiveClips()
        assertEquals(1, after24h.size)
        assertEquals("Pinned message", after24h[0].text)
        assertTrue(after24h[0].isPinned)
    }

    @Test
    fun `reloads multiline and tabbed unicode clips safely from persistence`() {
        val storage = FakeStorage()
        var currentTimeMs = 10_000_000L
        var nextId = 1
        val manager1 = ClipboardClipManager(
            storage = storage,
            nowProvider = { currentTimeMs },
            idGenerator = { "id_${nextId++}" }
        )

        val multiline = "Line 1\tColumn\nLine 2\nසිංහල වාක්‍යය \\ backslash"
        manager1.addOrTouchClip(multiline)
        manager1.togglePin("id_1")

        // Recreate from persisted raw string after 2 hours
        currentTimeMs += 2 * ClipboardClipManager.ONE_HOUR_MILLIS
        val manager2 = ClipboardClipManager(
            storage = storage,
            nowProvider = { currentTimeMs },
            idGenerator = { "id_${nextId++}" }
        )
        val restored = manager2.getActiveClips()
        assertEquals(1, restored.size)
        assertEquals(multiline, restored[0].text)
        assertTrue(restored[0].isPinned)
    }

    @Test
    fun `clearUnpinned keeps pinned clips and delete removes individual clip`() {
        val storage = FakeStorage()
        var currentTimeMs = 1_000_000L
        var nextId = 1
        val manager = ClipboardClipManager(
            storage = storage,
            nowProvider = { currentTimeMs },
            idGenerator = { "id_${nextId++}" }
        )

        manager.addOrTouchClip("Keep me")
        manager.togglePin("id_1")
        manager.addOrTouchClip("Clear me 1")
        manager.addOrTouchClip("Clear me 2")

        manager.clearUnpinned()
        assertEquals(listOf("Keep me"), manager.getActiveClips().map { it.text })

        manager.deleteClip("id_1")
        assertTrue(manager.getActiveClips().isEmpty())
    }
}
