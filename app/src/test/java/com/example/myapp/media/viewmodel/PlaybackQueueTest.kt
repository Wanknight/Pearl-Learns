package com.example.myapp.media.viewmodel

import com.example.myapp.model.MediaResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Random

class PlaybackQueueTest {
    private fun audio(id: String): MediaResource {
        return MediaResource(
            id = id,
            name = id,
            type = MediaResource.Type.AUDIO,
            uri = "asset:///audio/$id.mp3",
            source = MediaResource.Source.ASSETS
        )
    }

    @Test
    fun single_setsCurrentToOnlyItem() {
        val q = PlaybackQueue.single(audio("a"))
        assertEquals("a", q.currentOrNull()?.id)
        assertNull(q.previousOrNull())
        assertNull(q.nextOrNull())
    }

    @Test
    fun fromSelection_selectsById() {
        val items = listOf(audio("a"), audio("b"), audio("c"))
        val q = PlaybackQueue.fromSelection(items, audio("b"))
        assertEquals("b", q.currentOrNull()?.id)
        assertEquals("c", q.nextOrNull()?.id)
        assertEquals("a", q.previousOrNull()?.id)
    }

    @Test
    fun nextOrNull_returnsNullAtEnd() {
        val items = listOf(audio("a"), audio("b"))
        val q = PlaybackQueue(items, currentIndex = 1)
        assertEquals("b", q.currentOrNull()?.id)
        assertNull(q.nextOrNull())
    }

    @Test
    fun listRepeat_next_wrapsToStart() {
        val items = listOf(audio("a"), audio("b"), audio("c"))
        val q = PlaybackQueue(items, currentIndex = 2)
        assertEquals(0, q.nextIndexListRepeat())
    }

    @Test
    fun listRepeat_previous_wrapsToEnd() {
        val items = listOf(audio("a"), audio("b"), audio("c"))
        val q = PlaybackQueue(items, currentIndex = 0)
        assertEquals(2, q.previousIndexListRepeat())
    }

    @Test
    fun shuffle_randomNextIndex_neverEqualsCurrentWhenSizeGt1() {
        val items = listOf(audio("a"), audio("b"), audio("c"))
        val q = PlaybackQueue(items, currentIndex = 1)
        repeat(20) {
            val next = q.randomNextIndex(Random(it.toLong()))
            assertNotEquals(1, next)
        }
    }
}
