package com.example.myapp.tpr.lesson

import com.example.myapp.tpr.config.TprClipMediaType
import com.example.myapp.tpr.config.TprClipSpec
import com.example.myapp.tpr.config.TprWeekManifest
import com.example.myapp.tpr.mapping.TprClipMapping
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TprLessonOrchestratorTest {

    @Test
    fun reviewWeeks4And7_neverIncludeVideoClipsOnDay1To3() {
        val orchestrator = TprLessonOrchestrator { weekNo ->
            TprWeekManifest(
                stageId = "S1",
                weekNo = weekNo,
                clips = listOf(
                    TprClipSpec(
                        stageId = "S1",
                        weekNo = weekNo,
                        dayNo = 1,
                        commandKey = "head",
                        media = TprClipMediaType.VIDEO,
                        masterAssetPath = "video/萌芽期/061.Head Shoulders Knees & Toes (Speeding Up).mp4",
                        startMs = 0L,
                        endMs = 15_000L,
                        outputAssetPath = "video/萌芽期/061.Head Shoulders Knees & Toes (Speeding Up).mp4"
                    ),
                    TprClipSpec(
                        stageId = "S1",
                        weekNo = weekNo,
                        dayNo = 1,
                        commandKey = "head",
                        media = TprClipMediaType.AUDIO,
                        masterAssetPath = "audio/萌芽期/061.Head Shoulders Knees & Toes (Speeding Up).mp3",
                        startMs = 0L,
                        endMs = 15_000L,
                        outputAssetPath = "audio/萌芽期/061.Head Shoulders Knees & Toes (Speeding Up).mp3"
                    )
                )
            )
        }

        listOf(4, 7).forEach { reviewWeek ->
            for (dayNo in 1..3) {
                val plan = orchestrator.buildStage1Lesson(
                    weekNo = reviewWeek,
                    dayNo = dayNo,
                    coreVocabulary = listOf("head", "shoulders", "chin", "arm")
                )
                val teachingSegment = plan.segments.first { it.type == LessonSegmentType.TEACHING }
                assertTrue(
                    "Week $reviewWeek Day $dayNo should have no video clips",
                    teachingSegment.videoClips.isEmpty()
                )
                assertTrue(
                    "Week $reviewWeek Day $dayNo activitySteps should not contain VIDEO_CLIP",
                    plan.activitySteps.none { it.modality == LessonModality.VIDEO_CLIP }
                )
            }
        }
    }

    @Test
    fun toMediaSeed_preservesStartEndAndCommandKey() {
        val spec = TprClipSpec(
            stageId = "S1",
            weekNo = 1,
            dayNo = 1,
            commandKey = "nose",
            media = TprClipMediaType.AUDIO,
            masterAssetPath = "audio/萌芽期/061.Head Shoulders Knees & Toes (Speeding Up).mp3",
            startMs = 15_000L,
            endMs = 32_500L,
            outputAssetPath = "audio/萌芽期/061.Head Shoulders Knees & Toes (Speeding Up).mp3",
            trace = null
        )

        val seed = TprClipMapping.toMediaSeed(spec, order = 2)
        assertEquals("nose", seed.commandKey)
        assertEquals(15_000L, seed.startMs)
        assertEquals(32_500L, seed.endMs)
        assertEquals(17_500L, seed.durationMs)
    }
}
