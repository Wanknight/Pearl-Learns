package com.example.myapp.validation

import com.example.myapp.tpr.config.TprClipMediaType
import com.example.myapp.tpr.config.TprClipSpec
import com.example.myapp.tpr.config.TprWeekManifest
import org.junit.Assert.assertTrue
import org.junit.Test

class TprResourceValidatorTest {
    @Test
    fun validateWeekManifest_videoOnDay5_isError() {
        val manifest = TprWeekManifest(
            stageId = "S1",
            weekNo = 1,
            clips = listOf(
                TprClipSpec(
                    stageId = "S1",
                    weekNo = 1,
                    dayNo = 5,
                    commandKey = "head",
                    media = TprClipMediaType.VIDEO,
                    masterAssetPath = "video/萌芽期/061.mp4",
                    startMs = 0,
                    endMs = 3000,
                    outputAssetPath = "tpr_clips/video/萌芽期/S1-W01-D5-C-head-video-clip-v1.mp4"
                )
            )
        )

        val issues = TprResourceValidator.validateWeekManifest(
            manifest = manifest,
            assetExists = { true }
        )

        assertTrue(issues.any { it.severity == ValidationSeverity.ERROR && it.message.contains("Day5") })
    }
}
