package com.example.myapp.media.utils

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap

data class SongLyrics(
    val title: String,
    val lyrics: String
)

object LyricsParser {
    private val songLyricsMap = ConcurrentHashMap<String, SongLyrics>()
    @Volatile
    private var isLoaded = false

    suspend fun loadLyrics(context: Context) {
        if (isLoaded) return
        
        withContext(Dispatchers.IO) {
            try {
                loadLyricsFromAsset(context, "lyrics/lyrics1.md")
                loadLyricsFromAsset(context, "lyrics/lyrics2.md")
                isLoaded = true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun loadLyricsFromAsset(context: Context, assetPath: String) {
        try {
            val inputStream = context.assets.open(assetPath)
            val reader = BufferedReader(InputStreamReader(inputStream, "UTF-8"))
            val content = reader.use { it.readText() }
            parseMarkdownLyrics(content)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun parseMarkdownLyrics(content: String) {
        val lines = content.lines()
        var currentTitle: String? = null
        val lyricsBuilder = StringBuilder()

        for (line in lines) {
            val trimmedLine = line.trim()
            
            if (trimmedLine.startsWith("# ") && !trimmedLine.startsWith("# ![")) {
                if (currentTitle != null && lyricsBuilder.isNotEmpty()) {
                    val lyrics = lyricsBuilder.toString().trim()
                    if (lyrics.isNotEmpty()) {
                        val songLyrics = SongLyrics(title = currentTitle, lyrics = lyrics)
                        songLyricsMap[normalizeTitle(currentTitle)] = songLyrics
                    }
                    lyricsBuilder.clear()
                }
                currentTitle = trimmedLine.removePrefix("# ").trim()
            } else if (currentTitle != null) {
                if (trimmedLine.isEmpty() || 
                    trimmedLine.startsWith("![]") ||
                    trimmedLine.startsWith("images/") ||
                    trimmedLine.startsWith("Super Simple") ||
                    trimmedLine.matches(Regex("^\\d+$"))) {
                    continue
                }
                
                val cleanedLine = cleanedLyricsLine(trimmedLine)
                if (cleanedLine.isNotEmpty()) {
                    lyricsBuilder.append(cleanedLine).append("\n")
                }
            }
        }

        if (currentTitle != null && lyricsBuilder.isNotEmpty()) {
            val lyrics = lyricsBuilder.toString().trim()
            if (lyrics.isNotEmpty()) {
                val songLyrics = SongLyrics(title = currentTitle, lyrics = lyrics)
                songLyricsMap[normalizeTitle(currentTitle)] = songLyrics
            }
        }
    }

    private fun cleanedLyricsLine(line: String): String {
        return line
            .replace(Regex("!\\[.*?\\]\\(.*?\\)"), "")
            .replace(Regex("\\$\\^?\\*?\\{?[^}]*\\}?"), "*")
            .replace(Regex("\\$[^$]*\\$"), "")
            .replace(Regex("\\\\text\\{[^}]*\\}"), "")
            .replace(Regex("\\\\stackrel\\{[^}]*\\}"), "")
            .replace(Regex("\\\\bar\\{[^}]*\\}"), "")
            .replace(Regex("\\\\mathrm\\{[^}]*\\}"), "")
            .trim()
    }

    private fun normalizeTitle(title: String): String {
        return title
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun getLyrics(songTitle: String): SongLyrics? {
        val normalizedTitle = normalizeTitle(songTitle)
        
        val exactMatch = songLyricsMap[normalizedTitle]
        if (exactMatch != null) return exactMatch

        for ((key, value) in songLyricsMap) {
            if (key.contains(normalizedTitle) || normalizedTitle.contains(key)) {
                return value
            }
        }

        for ((key, value) in songLyricsMap) {
            val titleWords = normalizedTitle.split(" ")
            val keyWords = key.split(" ")
            val matchCount = titleWords.count { word -> keyWords.any { it.contains(word) || word.contains(it) } }
            if (matchCount >= titleWords.size.coerceAtMost(2)) {
                return value
            }
        }

        return null
    }

    fun getAllSongTitles(): List<String> {
        return songLyricsMap.values.map { it.title }.sorted()
    }
}
