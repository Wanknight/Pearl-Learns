package com.example.myapp.tpr.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TprManifestLoaderTest {
    @Test
    fun parseWeekManifest_objectShape_parsesClips() {
        val raw = """
            {
              "stageId": "S1",
              "weekNo": 1,
              "clips": [
                {
                  "dayNo": 1,
                  "commandKey": "head",
                  "media": "audio",
                  "masterAssetPath": "audio/萌芽期/061.mp3",
                  "startMs": 1000,
                  "endMs": 9000,
                  "outputAssetPath": "tpr_clips/audio/萌芽期/S1-W01-D1-C-head-audio-clip-v1.mp3"
                }
              ]
            }
        """.trimIndent()

        val manifest = TprManifestLoader.parseWeekManifest(raw, fallbackStageId = "S1", fallbackWeekNo = 1)
        assertEquals("S1", manifest.stageId)
        assertEquals(1, manifest.weekNo)
        assertEquals(1, manifest.clips.size)
        assertEquals("head", manifest.clips.first().commandKey)
        assertEquals(TprClipMediaType.AUDIO, manifest.clips.first().media)
    }

    @Test
    fun parseWeekManifest_arrayShape_parsesClips() {
        val raw = """
            [
              {
                "dayNumber": 2,
                "commandKey": "clap",
                "media": "video",
                "masterAssetPath": "video/萌芽期/209.mp4",
                "startMs": 0,
                "endMs": 5000,
                "outputClipPath": "tpr_clips/video/萌芽期/S1-W02-D2-C-clap-video-clip-v1.mp4"
              }
            ]
        """.trimIndent()

        val manifest = TprManifestLoader.parseWeekManifest(raw, fallbackStageId = "S1", fallbackWeekNo = 2)
        assertEquals("S1", manifest.stageId)
        assertEquals(2, manifest.weekNo)
        assertEquals(1, manifest.clips.size)
        assertEquals(2, manifest.clips.first().dayNo)
        assertEquals(TprClipMediaType.VIDEO, manifest.clips.first().media)
        assertTrue(manifest.clips.first().outputAssetPath.contains("tpr_clips"))
    }
}

