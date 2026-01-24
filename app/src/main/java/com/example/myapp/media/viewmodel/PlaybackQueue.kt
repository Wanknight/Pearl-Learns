package com.example.myapp.media.viewmodel

import com.example.myapp.model.MediaResource
import java.util.Random

data class PlaybackQueue(
    val items: List<MediaResource> = emptyList(),
    val currentIndex: Int = -1
) {
    fun currentOrNull(): MediaResource? {
        return if (currentIndex in items.indices) items[currentIndex] else null
    }

    fun nextOrNull(): MediaResource? {
        val nextIndex = currentIndex + 1
        return if (nextIndex in items.indices) items[nextIndex] else null
    }

    fun previousOrNull(): MediaResource? {
        val previousIndex = currentIndex - 1
        return if (previousIndex in items.indices) items[previousIndex] else null
    }

    fun withIndex(index: Int): PlaybackQueue {
        return copy(currentIndex = index)
    }

    fun contains(id: String): Boolean {
        return items.any { it.id == id }
    }

    fun indexOf(id: String): Int {
        return items.indexOfFirst { it.id == id }
    }

    fun itemAtOrNull(index: Int): MediaResource? {
        return if (index in items.indices) items[index] else null
    }

    fun nextIndexOrNull(): Int? {
        val nextIndex = currentIndex + 1
        return nextIndex.takeIf { it in items.indices }
    }

    fun previousIndexOrNull(): Int? {
        val previousIndex = currentIndex - 1
        return previousIndex.takeIf { it in items.indices }
    }

    fun nextIndexListRepeat(): Int {
        if (items.isEmpty()) return -1
        val nextIndex = currentIndex + 1
        return if (nextIndex in items.indices) nextIndex else 0
    }

    fun previousIndexListRepeat(): Int {
        if (items.isEmpty()) return -1
        val previousIndex = currentIndex - 1
        return if (previousIndex in items.indices) previousIndex else items.lastIndex
    }

    fun randomNextIndex(random: Random = Random()): Int {
        val size = items.size
        if (size <= 1) return currentIndex.coerceAtLeast(0)
        var next = random.nextInt(size)
        while (next == currentIndex) {
            next = random.nextInt(size)
        }
        return next
    }

    companion object {
        fun single(item: MediaResource): PlaybackQueue {
            return PlaybackQueue(items = listOf(item), currentIndex = 0)
        }

        fun fromSelection(items: List<MediaResource>, selected: MediaResource): PlaybackQueue {
            val index = items.indexOfFirst { it.id == selected.id }.takeIf { it >= 0 } ?: 0
            return PlaybackQueue(items = items, currentIndex = index)
        }
    }
}

enum class PlaybackMode {
    SINGLE_REPEAT,
    LIST_REPEAT,
    SHUFFLE
}
