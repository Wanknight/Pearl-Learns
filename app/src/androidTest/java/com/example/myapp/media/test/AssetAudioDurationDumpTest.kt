package com.example.myapp.media.test

import android.content.Context
import android.media.MediaMetadataRetriever
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AssetAudioDurationDumpTest {
    @Test
    fun dumpAssetAudioDurationsToDownloads() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val assetManager = context.assets

        val mp3Assets = mutableListOf<String>()
        fun walk(dir: String) {
            val children = assetManager.list(dir).orEmpty()
            for (child in children) {
                val path = if (dir.isEmpty()) child else "$dir/$child"
                val grandChildren = assetManager.list(path).orEmpty()
                if (grandChildren.isNotEmpty()) {
                    walk(path)
                } else if (path.endsWith(".mp3", ignoreCase = true)) {
                    mp3Assets.add(path)
                }
            }
        }

        walk("audio")

        val pairs = mp3Assets.sorted().mapNotNull { assetPath ->
            val durationMs = runCatching {
                val afd = assetManager.openFd(assetPath)
                MediaMetadataRetriever().use { retriever ->
                    retriever.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    val raw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    raw?.toLongOrNull()
                }
            }.getOrNull()

            durationMs?.let { assetPath to it }
        }

        val json = buildString {
            append("{\n")
            pairs.forEachIndexed { index, (assetPath, durationMs) ->
                append("  \"")
                append(assetPath.replace("\\", "/"))
                append("\": ")
                append(durationMs)
                if (index != pairs.lastIndex) append(",")
                append("\n")
            }
            append("}\n")
        }

        val outFile = File("/sdcard/Download/pearl_audio_durations.json")
        outFile.writeText(json, Charsets.UTF_8)
        println("Wrote durations JSON to: ${outFile.absolutePath} (${pairs.size} items)")
    }
}

