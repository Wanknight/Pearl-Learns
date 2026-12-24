package com.example.myapp.runtime

import com.example.myapp.R
import com.example.myapp.tpr.config.TprClipMediaType
import com.example.myapp.tpr.config.TprClipSpec
import com.example.myapp.tpr.config.TprUnitVocabItem
import com.example.myapp.tpr.lesson.LessonSegment
import com.example.myapp.tpr.lesson.LessonSegmentType
import com.example.myapp.tpr.lesson.TprLessonPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseRuntimeControllerTest {

    @Test
    fun controller_advancesThroughItemsScenesAndAwardsStarsAtomically() {
        val controller = CourseRuntimeController()
        val scenes = listOf(
            CourseScene(sceneId = "s0", type = CourseSceneType.WARMUP, title = "热身"),
            CourseScene(
                sceneId = "s1",
                type = CourseSceneType.TPR_PRACTICE,
                title = "挑战",
                items = listOf(
                    SceneItem(itemId = "i1", commandKey = "head", title = "Head"),
                    SceneItem(itemId = "i2", commandKey = "nose", title = "Nose")
                )
            ),
            CourseScene(sceneId = "s2", type = CourseSceneType.CLOSURE, title = "收尾")
        )
        controller.loadSession("english_tpr", "S1", 1, 1, scenes)

        // Warmup -> Practice item 0
        controller.nextStep()
        assertEquals(1, controller.state.value.currentSceneIndex)
        assertEquals("i1", controller.state.value.currentItem?.itemId)

        // Mark item 0 achieved -> +1 star & advance to item 1
        val afterFirst = controller.markCurrentItemAchievedAndAdvance()
        assertEquals(1, afterFirst.starsEarned)
        assertEquals(1, afterFirst.currentItemIndex)
        assertTrue(afterFirst.completedItemIds.contains("i1"))

        // Go back to item 0 and re-achieve -> must NOT double-award star
        assertTrue(controller.previousItemInCurrentScene())
        val afterRetry = controller.markCurrentItemAchievedAndAdvance()
        assertEquals(1, afterRetry.starsEarned)

        // Mark item 1 achieved -> +1 star & advance to Closure scene
        val afterSecond = controller.markCurrentItemAchievedAndAdvance()
        assertEquals(2, afterSecond.starsEarned)
        assertEquals(2, afterSecond.currentSceneIndex)
        assertFalse(afterSecond.isFinished)

        // Closure -> Finish (+3 bonus stars)
        val finished = controller.nextStep()
        assertTrue(finished.isFinished)
        assertEquals(5, finished.starsEarned)
    }

    @Test
    fun illustrationResolver_doesNotConfuseScarfWithCar() {
        val scarfMeta = TprIllustrationResolver.resolveMeta("scarf")
        assertNotEquals(R.drawable.tpr_vocab_car, scarfMeta.iconResId)
        assertEquals("小围巾", scarfMeta.chineseLabel)

        val washFeetMeta = TprIllustrationResolver.resolveMeta("wash-feet")
        assertEquals("洗一洗", washFeetMeta.chineseLabel)

        val week1Keys = listOf("clap", "stretch", "touch-toes", "turn-around", "say-hello", "stamp")
        week1Keys.forEach { key ->
            val meta = TprIllustrationResolver.resolveMeta(key)
            assertNotEquals("Week 1 key '$key' should have concrete action illustration", ActionIllustrationType.NONE, meta.illustrationType)
        }
    }

    @Test
    fun tprCourseSceneAdapter_respectsIsReviewUnitAndVocabItems() {
        val videoClip = TprClipSpec(
            stageId = "S1",
            weekNo = 7,
            dayNo = 1,
            commandKey = "wash-hands",
            media = TprClipMediaType.VIDEO,
            masterAssetPath = "video/萌芽期/063.The Bath Song.mp4",
            startMs = 5_000L,
            endMs = 15_000L,
            outputAssetPath = "video/萌芽期/063.The Bath Song.mp4"
        )
        val audioClip = videoClip.copy(
            media = TprClipMediaType.AUDIO,
            masterAssetPath = "audio/萌芽期/063.The Bath Song.mp3",
            outputAssetPath = "audio/萌芽期/063.The Bath Song.mp3"
        )
        val planW7 = TprLessonPlan(
            stageId = "S1",
            weekNo = 7,
            dayNo = 1,
            commandKeys = listOf("wash-hands"),
            segments = listOf(
                LessonSegment(LessonSegmentType.TEACHING, 120_000L, listOf(audioClip), listOf(videoClip)),
                LessonSegment(LessonSegmentType.PRACTICE, 90_000L, listOf(audioClip), emptyList())
            ),
            isReviewUnit = false,
            vocabItems = listOf(
                TprUnitVocabItem(
                    commandKey = "wash-hands",
                    order = 1,
                    part = 1,
                    displayEn = "Wash Hands",
                    displayZh = "洗洗手",
                    lyricLine = "Wash your hands",
                    gestureHint = "双手搓一搓洗香香",
                    motionType = "action",
                    clipStartMs = 5_000L,
                    clipEndMs = 15_000L
                )
            )
        )

        // S1-W07 非复习周应保留视频并读取 vocabItems 中的中英文案
        val scenesW7 = TprCourseSceneAdapter.fromTprLessonPlan(planW7)
        val teachingW7 = scenesW7.first { it.type == CourseSceneType.TPR_TEACHING }
        assertTrue(teachingW7.allowVideo)
        assertEquals("Wash Hands", teachingW7.items.first().title)
        assertEquals("洗洗手", teachingW7.items.first().subtitleCn)
        assertEquals("双手搓一搓洗香香", teachingW7.items.first().parentHint)

        // 复习周（isReviewUnit = true）严格禁用视频，走轻量化听音快反闯关
        val scenesReview = TprCourseSceneAdapter.fromTprLessonPlan(planW7.copy(weekNo = 9, isReviewUnit = true))
        assertTrue(scenesReview.all { !it.allowVideo })
        assertTrue(scenesReview.flatMap { it.items }.all { it.videoUri == null })
        assertTrue(scenesReview.any { it.type == CourseSceneType.TPR_PRACTICE })
    }
}
