package com.example.myapp.tpr.mapping

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TprClipMappingTest {
    @Test
    fun normalizeToAssetUri_relativePath_getsAssetScheme() {
        val uri = TprClipMapping.normalizeToAssetUri("tpr_clips/audio/萌芽期/a.mp3")
        assertEquals("asset:///tpr_clips/audio/萌芽期/a.mp3", uri)
    }

    @Test
    fun normalizeToAssetUri_assetPath_normalizesToTripleSlash() {
        val uri = TprClipMapping.normalizeToAssetUri("asset:/audio/萌芽期/061.mp3")
        assertEquals("asset:///audio/萌芽期/061.mp3", uri)
    }

    @Test
    fun clipDurationMs_invalidRange_isMaxValue() {
        assertTrue(TprClipMapping.clipDurationMs(1000, 900) == Long.MAX_VALUE)
        assertTrue(TprClipMapping.clipDurationMs(-1, 1000) == Long.MAX_VALUE)
    }

    @Test
    fun stageNameForStageId_mapsS1() {
        assertEquals("萌芽期", TprClipMapping.stageNameForStageId("S1"))
    }
}

