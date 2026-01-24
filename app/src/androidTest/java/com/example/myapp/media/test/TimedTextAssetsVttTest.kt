package com.example.myapp.media.test

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapp.media.utils.TimedTextUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimedTextAssetsVttTest {
    @Test
    fun assetAudioVtt_isParsable_andBilingual() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val assetManager = context.assets

        val vttAssets = mutableListOf<String>()
        fun walk(dir: String) {
            val children = assetManager.list(dir).orEmpty()
            for (child in children) {
                val path = if (dir.isEmpty()) child else "$dir/$child"
                val grandChildren = assetManager.list(path).orEmpty()
                if (grandChildren.isNotEmpty()) {
                    walk(path)
                } else if (path.endsWith(".vtt", ignoreCase = true)) {
                    vttAssets.add(path)
                }
            }
        }

        walk("audio")

        assertTrue("assets/audio 下应包含 vtt 歌词文件", vttAssets.isNotEmpty())

        vttAssets.forEach { assetPath ->
            val uri = "asset:///$assetPath"
            val timedText = runBlocking { TimedTextUtils.loadTimedText(context, uri) }
            assertTrue("解析结果不应为空: $assetPath", timedText.isNotEmpty())
            assertTrue("应包含中英两行: $assetPath", timedText.any { it.text.contains("\n") })
            assertTrue("时间戳应非递减: $assetPath", timedText.zipWithNext().all { it.first.timeMs <= it.second.timeMs })
        }
    }
}
