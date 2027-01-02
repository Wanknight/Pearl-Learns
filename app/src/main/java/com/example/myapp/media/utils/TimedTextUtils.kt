package com.example.myapp.media.utils

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

data class TimedText(val timeMs: Long, val text: String)

object TimedTextUtils {
    suspend fun loadTimedText(context: Context, uriString: String): List<TimedText> {
        return withContext(Dispatchers.IO) {
            val content = readText(context, uriString) ?: return@withContext emptyList()
            when {
                uriString.endsWith(".lrc", ignoreCase = true) -> parseLrc(content)
                uriString.endsWith(".vtt", ignoreCase = true) -> parseWebVtt(content)
                else -> emptyList()
            }
        }
    }

    private fun readText(context: Context, uriString: String): String? {
        val normalized = normalizeAssetUri(uriString)
        return runCatching {
            when {
                normalized.startsWith("asset:///", ignoreCase = true) -> {
                    val assetPath = normalized.removePrefix("asset:///").trimStart('/')
                    com.example.myapp.content.MediaAssetResolver.getInstance(context)
                        .readTextOrNull(assetPath)
                }
                normalized.startsWith("file://", ignoreCase = true) ||
                    normalized.startsWith("content://", ignoreCase = true) ||
                    normalized.startsWith("android.resource://", ignoreCase = true) -> {
                    context.contentResolver.openInputStream(Uri.parse(normalized)).use { stream ->
                        stream?.readBytes()?.toString(Charsets.UTF_8)
                    }
                }
                else -> {
                    val file = File(normalized)
                    if (file.exists() && file.isFile) file.readText(Charsets.UTF_8) else null
                }
            }
        }.getOrNull()
    }

    private fun InputStream?.useStreamToString(): String? {
        if (this == null) return null
        return use { it.readBytes().toString(Charsets.UTF_8) }
    }

    private fun normalizeAssetUri(input: String): String {
        val assetPath = when {
            input.startsWith("asset:///", ignoreCase = true) -> input.removePrefix("asset:///")
            input.startsWith("asset:/", ignoreCase = true) -> input.removePrefix("asset:/")
            else -> input
        }.trimStart('/')
        return if (input.startsWith("asset", ignoreCase = true)) "asset:///$assetPath" else input
    }

    fun parseLrc(content: String): List<TimedText> {
        val result = mutableListOf<TimedText>()
        val timeRegex = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?\\]")
        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach
            val matches = timeRegex.findAll(line).toList()
            if (matches.isEmpty()) return@forEach
            val text = line.replace(timeRegex, "").trim()
            if (text.isEmpty()) return@forEach
            for (m in matches) {
                val min = m.groupValues[1].toLongOrNull() ?: continue
                val sec = m.groupValues[2].toLongOrNull() ?: continue
                val fracRaw = m.groupValues.getOrNull(3).orEmpty()
                val ms = when (fracRaw.length) {
                    0 -> 0L
                    1 -> fracRaw.toLongOrNull()?.times(100) ?: 0L
                    2 -> fracRaw.toLongOrNull()?.times(10) ?: 0L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val timeMs = min * 60_000 + sec * 1_000 + ms
                result.add(TimedText(timeMs = timeMs, text = text))
            }
        }
        return result.sortedBy { it.timeMs }
    }

    fun parseWebVtt(content: String): List<TimedText> {
        val lines = content.replace("\uFEFF", "").lines()
        val result = mutableListOf<TimedText>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.isEmpty() || line.equals("WEBVTT", ignoreCase = true)) {
                i++
                continue
            }

            val timeLine = if (line.contains("-->")) line else lines.getOrNull(i + 1)?.trim().orEmpty()
            if (!timeLine.contains("-->")) {
                i++
                continue
            }
            val startStr = timeLine.substringBefore("-->").trim()
            val startMs = parseVttTimestampMs(startStr)
            if (startMs == null) {
                i++
                continue
            }

            if (timeLine != line) i++

            val textLines = mutableListOf<String>()
            i++
            while (i < lines.size && lines[i].trim().isNotEmpty()) {
                textLines.add(lines[i].trimEnd())
                i++
            }
            val text = textLines.joinToString("\n").trim()
            if (text.isNotEmpty()) {
                result.add(TimedText(timeMs = startMs, text = text))
            }
        }
        return result.sortedBy { it.timeMs }
    }

    private fun parseVttTimestampMs(value: String): Long? {
        val parts = value.split(':')
        return when (parts.size) {
            3 -> {
                val h = parts[0].toLongOrNull() ?: return null
                val m = parts[1].toLongOrNull() ?: return null
                val (s, ms) = parseSecondsAndMillis(parts[2]) ?: return null
                h * 3_600_000 + m * 60_000 + s * 1_000 + ms
            }
            2 -> {
                val m = parts[0].toLongOrNull() ?: return null
                val (s, ms) = parseSecondsAndMillis(parts[1]) ?: return null
                m * 60_000 + s * 1_000 + ms
            }
            else -> null
        }
    }

    private fun parseSecondsAndMillis(part: String): Pair<Long, Long>? {
        val secPart = part.substringBefore('.')
        val msPart = part.substringAfter('.', "")
        val sec = secPart.toLongOrNull() ?: return null
        val ms = when (msPart.length) {
            0 -> 0L
            1 -> msPart.toLongOrNull()?.times(100) ?: 0L
            2 -> msPart.toLongOrNull()?.times(10) ?: 0L
            else -> msPart.take(3).toLongOrNull() ?: 0L
        }
        return sec to ms
    }
}

