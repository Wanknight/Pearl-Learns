package com.example.myapp.tpr.lesson

import com.example.myapp.tpr.config.TprClipMediaType
import com.example.myapp.tpr.config.TprClipSpec
import com.example.myapp.tpr.config.TprCommandCatalog
import com.example.myapp.tpr.config.TprManifestLoader
import com.example.myapp.tpr.config.TprSongUnitSpec
import com.example.myapp.tpr.config.TprUnitVocabItem
import com.example.myapp.tpr.config.TprWeekManifest
import com.example.myapp.tpr.mapping.TprClipMapping

class TprLessonOrchestrator private constructor(
    private val manifestProvider: (String, Int) -> TprWeekManifest?,
    private val unitSpecProvider: ((String, Int) -> TprSongUnitSpec?)?
) : LessonOrchestrator {

    constructor(manifestProvider: (Int) -> TprWeekManifest?) : this(
        manifestProvider = { _, weekNo -> manifestProvider(weekNo) },
        unitSpecProvider = null
    )

    constructor(manifestLoader: TprManifestLoader) : this(
        manifestProvider = { stageId, weekNo ->
            try {
                manifestLoader.loadWeekManifest(stageId, weekNo)
            } catch (_: Exception) {
                null
            }
        },
        unitSpecProvider = { stageId, weekNo ->
            try {
                manifestLoader.loadUnitSpec(stageId, weekNo)
            } catch (_: Exception) {
                null
            }
        }
    )

    override val subjectId: String = "english_tpr"

    override fun buildLesson(
        stageId: String,
        weekNo: Int,
        dayNo: Int,
        coreVocabulary: List<String>
    ): TprLessonPlan {
        val normalizedStageId = stageId.ifBlank { "S1" }.uppercase()
        val normalizedDayNo = dayNo.coerceIn(1, 10)
        val unitSpec = unitSpecProvider?.invoke(normalizedStageId, weekNo)

        if (unitSpec != null) {
            return buildFromUnitSpec(unitSpec, normalizedDayNo)
        }

        val commandKeys = selectCommandKeysForLegacyDay(normalizedDayNo, coreVocabulary)
        val isReviewWeek = normalizedStageId == "S1" && (weekNo == 4 || weekNo == 7)
        val manifest = manifestProvider(normalizedStageId, weekNo)

        val audioClips = commandKeys.mapNotNull { commandKey ->
            findBestClip(
                clips = manifest?.clips.orEmpty(),
                commandKey = commandKey,
                requestedDayNo = normalizedDayNo,
                media = TprClipMediaType.AUDIO
            )
        }

        val videoClips = if (!isReviewWeek && normalizedDayNo <= 3) {
            commandKeys.mapNotNull { commandKey ->
                findBestClip(
                    clips = manifest?.clips.orEmpty(),
                    commandKey = commandKey,
                    requestedDayNo = normalizedDayNo,
                    media = TprClipMediaType.VIDEO
                )
            }
        } else {
            emptyList()
        }

        val fallbackVocabItems = commandKeys.mapIndexed { idx, key ->
            val meta = TprCommandCatalog.find(key)
            val clip = audioClips.firstOrNull { it.commandKey == key }
            TprUnitVocabItem(
                commandKey = key,
                order = idx + 1,
                part = if (idx < (commandKeys.size + 1) / 2) 1 else 2,
                displayEn = clip?.trace?.displayEn ?: meta.displayEn,
                displayZh = clip?.trace?.displayZh ?: meta.displayZh,
                lyricLine = clip?.trace?.lyricLine ?: meta.lyricLine,
                gestureHint = clip?.trace?.gestureHint ?: meta.gestureHint,
                motionType = clip?.trace?.motionType ?: meta.motionType,
                clipStartMs = clip?.startMs ?: 0L,
                clipEndMs = clip?.endMs ?: 30_000L
            )
        }

        return TprLessonPlan(
            subjectId = subjectId,
            stageId = normalizedStageId,
            weekNo = weekNo,
            dayNo = normalizedDayNo,
            commandKeys = commandKeys,
            segments = buildSegments(audioClips, videoClips),
            activitySteps = buildActivitySteps(weekNo, normalizedDayNo, audioClips, videoClips),
            isReviewUnit = isReviewWeek,
            vocabItems = fallbackVocabItems
        )
    }

    fun buildStage1Lesson(weekNo: Int, dayNo: Int, coreVocabulary: List<String>): TprLessonPlan {
        return buildLesson(stageId = "S1", weekNo = weekNo, dayNo = dayNo, coreVocabulary = coreVocabulary)
    }

    private fun buildFromUnitSpec(unitSpec: TprSongUnitSpec, dayNo: Int): TprLessonPlan {
        val dayVocab = unitSpec.vocabularyForDay(dayNo)
        val commandKeys = dayVocab.map { it.commandKey }
        val manifest = unitSpec.toWeekManifest()
        val isReview = unitSpec.isReviewUnit

        val audioClips = commandKeys.mapNotNull { key ->
            findBestClip(
                clips = manifest.clips,
                commandKey = key,
                requestedDayNo = dayNo,
                media = TprClipMediaType.AUDIO
            )
        }

        // 复习单元严格不出现视频；常规歌曲单元 Day 1–4 提供视频示范（10天单元拆解期）
        val videoClips = if (!isReview && dayNo <= 4) {
            commandKeys.mapNotNull { key ->
                findBestClip(
                    clips = manifest.clips,
                    commandKey = key,
                    requestedDayNo = dayNo,
                    media = TprClipMediaType.VIDEO
                )
            }
        } else {
            emptyList()
        }

        // 所有非常规复习日均提供整曲音频，由 DayTemplateStrategy 决定每条路线如何编排整曲磨耳朵/合练
        val isFullSongDay = !isReview && dayNo >= 4
        val fullSongClip = if (!isReview) unitSpec.toFullSongClip(dayNo, useChallengeMaster = false) else null
        val challengeSongClip = if (!isReview && dayNo >= 9) {
            unitSpec.toFullSongClip(dayNo, useChallengeMaster = true)
        } else {
            null
        }

        return TprLessonPlan(
            subjectId = subjectId,
            stageId = unitSpec.stageId,
            weekNo = unitSpec.weekNo,
            dayNo = dayNo,
            commandKeys = commandKeys,
            segments = buildSegments(audioClips, videoClips),
            activitySteps = buildActivitySteps(unitSpec.weekNo, dayNo, audioClips, videoClips),
            unitTitle = unitSpec.title,
            coreSong = unitSpec.coreSong,
            lifeSceneTip = unitSpec.lifeSceneTip,
            isReviewUnit = isReview,
            isFullSongDay = isFullSongDay,
            vocabItems = dayVocab,
            fullSongClip = fullSongClip,
            challengeSongClip = challengeSongClip
        )
    }

    private fun buildSegments(
        audioClips: List<TprClipSpec>,
        videoClips: List<TprClipSpec>
    ): List<LessonSegment> {
        return listOf(
            LessonSegment(
                type = LessonSegmentType.RITUAL,
                targetDurationMs = 15_000,
                audioClips = emptyList(),
                videoClips = emptyList()
            ),
            LessonSegment(
                type = LessonSegmentType.TEACHING,
                targetDurationMs = 120_000,
                audioClips = audioClips,
                videoClips = videoClips
            ),
            LessonSegment(
                type = LessonSegmentType.PRACTICE,
                targetDurationMs = 90_000,
                audioClips = audioClips,
                videoClips = emptyList()
            ),
            LessonSegment(
                type = LessonSegmentType.CLOSURE,
                targetDurationMs = 15_000,
                audioClips = emptyList(),
                videoClips = emptyList()
            )
        )
    }

    private fun buildActivitySteps(
        weekNo: Int,
        dayNo: Int,
        audioClips: List<TprClipSpec>,
        videoClips: List<TprClipSpec>
    ): List<LessonActivityStep> {
        val steps = mutableListOf<LessonActivityStep>()
        videoClips.forEachIndexed { index, clip ->
            steps += LessonActivityStep(
                stepId = "w${weekNo}_d${dayNo}_video_$index",
                stepType = LessonSegmentType.TEACHING,
                modality = LessonModality.VIDEO_CLIP,
                title = "动作示范：${clip.trace?.displayZh ?: clip.commandKey}",
                targetDurationMs = TprClipMapping.clipDurationMs(clip.startMs, clip.endMs),
                mediaUri = TprClipMapping.normalizeToAssetUri(clip.outputAssetPath),
                startMs = clip.startMs,
                endMs = clip.endMs,
                vttUri = clip.trace?.vttPath?.takeIf { it.isNotBlank() }?.let(TprClipMapping::normalizeToAssetUri)
            )
        }
        audioClips.forEachIndexed { index, clip ->
            steps += LessonActivityStep(
                stepId = "w${weekNo}_d${dayNo}_audio_$index",
                stepType = LessonSegmentType.PRACTICE,
                modality = LessonModality.AUDIO_CLIP,
                title = "听音做动作：${clip.trace?.displayZh ?: clip.commandKey}",
                targetDurationMs = TprClipMapping.clipDurationMs(clip.startMs, clip.endMs),
                mediaUri = TprClipMapping.normalizeToAssetUri(clip.outputAssetPath),
                startMs = clip.startMs,
                endMs = clip.endMs,
                vttUri = clip.trace?.vttPath?.takeIf { it.isNotBlank() }?.let(TprClipMapping::normalizeToAssetUri)
            )
        }
        return steps
    }

    private fun selectCommandKeysForLegacyDay(dayNo: Int, coreVocabulary: List<String>): List<String> {
        val words = coreVocabulary.map { it.trim() }.filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()

        val firstHalf = words.take((words.size + 1) / 2)
        val secondHalf = words.drop((words.size + 1) / 2).ifEmpty { words.takeLast(2) }
        return when (dayNo) {
            1 -> firstHalf
            2 -> secondHalf
            else -> words
        }
    }

    private fun findBestClip(
        clips: List<TprClipSpec>,
        commandKey: String,
        requestedDayNo: Int,
        media: TprClipMediaType
    ): TprClipSpec? {
        val candidates = clips.filter { it.commandKey == commandKey && it.media == media }
        if (candidates.isEmpty()) return null

        val exact = candidates.firstOrNull { it.dayNo == requestedDayNo }
        if (exact != null) return exact

        val fallbackDay = requestedDayNo.coerceAtMost(3)
        val fallback = candidates.firstOrNull { it.dayNo == fallbackDay }
        if (fallback != null) return fallback

        return candidates.minByOrNull { kotlin.math.abs(it.dayNo - requestedDayNo) }
    }
}
