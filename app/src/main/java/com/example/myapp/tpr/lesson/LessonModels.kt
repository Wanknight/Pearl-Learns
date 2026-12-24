package com.example.myapp.tpr.lesson

import com.example.myapp.tpr.config.TprClipSpec
import com.example.myapp.tpr.config.TprUnitVocabItem

enum class LessonSegmentType {
    RITUAL,
    TEACHING,
    PRACTICE,
    CLOSURE,
    QUIZ,
    FOCUS_TIMER
}

/**
 * 通用课程步骤模态，支持英语TPR音视频及后续语文/数学/逻辑/专注力多模态扩展
 */
enum class LessonModality {
    AUDIO_CLIP,
    VIDEO_CLIP,
    PICTURE_CARD,
    INTERACTIVE_CHOICE,
    TIMER_TASK
}

data class LessonActivityStep(
    val stepId: String,
    val stepType: LessonSegmentType,
    val modality: LessonModality,
    val title: String,
    val targetDurationMs: Long,
    val mediaUri: String? = null,
    val startMs: Long = 0L,
    val endMs: Long = Long.MAX_VALUE,
    val vttUri: String? = null,
    val payloadJson: String? = null
)

data class LessonSegment(
    val type: LessonSegmentType,
    val targetDurationMs: Long,
    val audioClips: List<TprClipSpec>,
    val videoClips: List<TprClipSpec>
)

data class TprLessonPlan(
    val subjectId: String = "english_tpr",
    val stageId: String,
    val weekNo: Int,
    val dayNo: Int,
    val commandKeys: List<String>,
    val segments: List<LessonSegment>,
    val activitySteps: List<LessonActivityStep> = emptyList(),
    val unitTitle: String = "",
    val coreSong: String = "",
    val lifeSceneTip: String = "",
    val isReviewUnit: Boolean = false,
    val isFullSongDay: Boolean = false,
    val vocabItems: List<TprUnitVocabItem> = emptyList(),
    val fullSongClip: TprClipSpec? = null,
    val challengeSongClip: TprClipSpec? = null
)

interface LessonOrchestrator {
    val subjectId: String
    fun buildLesson(stageId: String, weekNo: Int, dayNo: Int, coreVocabulary: List<String>): TprLessonPlan
}
