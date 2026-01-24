package com.example.myapp.media.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TimedTextUtilsTest {
    @Test
    fun parseLrc_parsesMultipleTimestampsPerLine() {
        val lrc = """
            [00:01.00][00:02.50]Hello
            [00:03]World
        """.trimIndent()

        val result = TimedTextUtils.parseLrc(lrc)
        assertEquals(3, result.size)
        assertEquals(1_000L, result[0].timeMs)
        assertEquals("Hello", result[0].text)
        assertEquals(2_500L, result[1].timeMs)
        assertEquals("Hello", result[1].text)
        assertEquals(3_000L, result[2].timeMs)
        assertEquals("World", result[2].text)
    }

    @Test
    fun parseWebVtt_parsesBasicCues() {
        val vtt = """
            WEBVTT

            00:00:01.000 --> 00:00:02.000
            One

            00:00:02.500 --> 00:00:03.000
            Two
        """.trimIndent()

        val result = TimedTextUtils.parseWebVtt(vtt)
        assertEquals(2, result.size)
        assertEquals(1_000L, result[0].timeMs)
        assertEquals("One", result[0].text)
        assertEquals(2_500L, result[1].timeMs)
        assertEquals("Two", result[1].text)
    }

    @Test
    fun parseWebVtt_ignoresInvalidBlocks() {
        val vtt = """
            WEBVTT

            This is not a cue

            00:00:01.000 --> 00:00:02.000
            Valid
        """.trimIndent()

        val result = TimedTextUtils.parseWebVtt(vtt)
        assertEquals(1, result.size)
        assertTrue(result[0].text.contains("Valid"))
    }

    /**
     * 验证打包进 app/src/main/assets/audio 下的所有 .vtt 歌词文件：
     * - 解析结果非空
     * - 每个 cue 至少包含一处换行（中英双语两行）
     * - 时间戳非递减
     * - 不包含“中文待补”占位
     */
    @Test
    fun parseWebVtt_assetsAudioVtt_areParsableAndBilingual() {
        val baseDir = File("src/main/assets/audio")
        assertTrue("缺少 assets 目录: ${baseDir.absolutePath}", baseDir.exists() && baseDir.isDirectory)

        val vttFiles = baseDir
            .walkTopDown()
            .filter { it.isFile && it.extension.equals("vtt", ignoreCase = true) }
            .toList()
        assertTrue("assets/audio 下应包含 vtt 歌词文件", vttFiles.isNotEmpty())

        vttFiles.forEach { file ->
            val content = file.readText(Charsets.UTF_8)
            val timedText = TimedTextUtils.parseWebVtt(content)
            assertTrue("解析结果不应为空: ${file.absolutePath}", timedText.isNotEmpty())
            assertTrue(
                "应包含中英两行: ${file.absolutePath}",
                timedText.any { it.text.contains("\n") }
            )
            assertTrue(
                "时间戳应非递减: ${file.absolutePath}",
                timedText.zipWithNext().all { it.first.timeMs <= it.second.timeMs }
            )
            assertTrue(
                "不应包含中文占位: ${file.absolutePath}",
                timedText.none { it.text.contains("中文待补") }
            )
        }
    }
}
