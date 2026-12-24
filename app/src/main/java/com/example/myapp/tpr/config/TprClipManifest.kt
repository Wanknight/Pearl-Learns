package com.example.myapp.tpr.config

enum class TprClipMediaType {
    AUDIO,
    VIDEO
}

enum class TprUnitType {
    SONG_UNIT,
    REVIEW_UNIT
}

data class TprClipTrace(
    val vttPath: String? = null,
    val vttCueId: String? = null,
    val sourceSongId: String? = null,
    val displayEn: String? = null,
    val displayZh: String? = null,
    val lyricLine: String? = null,
    val gestureHint: String? = null,
    val motionType: String? = null,
    val lottieAsset: String? = null
)

data class TprClipSpec(
    val stageId: String,
    val weekNo: Int,
    val dayNo: Int,
    val commandKey: String,
    val media: TprClipMediaType,
    val masterAssetPath: String,
    val startMs: Long,
    val endMs: Long,
    val outputAssetPath: String,
    val trace: TprClipTrace? = null
)

data class TprWeekManifest(
    val stageId: String,
    val weekNo: Int,
    val clips: List<TprClipSpec>
)

data class TprTimelineWindow(
    val startMs: Long,
    val endMs: Long
)

data class TprSongMaster(
    val sourceSongId: String,
    val audioAsset: String,
    val videoAsset: String? = null,
    val vttPath: String? = null,
    val fullSongStartMs: Long = 0L,
    val fullSongEndMs: Long = Long.MAX_VALUE
)

data class TprUnitVocabItem(
    val commandKey: String,
    val order: Int,
    val part: Int = 1,
    val displayEn: String,
    val displayZh: String,
    val lyricLine: String,
    val gestureHint: String,
    val motionType: String = "GENERIC",
    val lottieAsset: String? = null,
    val clipStartMs: Long,
    val clipEndMs: Long,
    val videoStartMs: Long = clipStartMs,
    val videoEndMs: Long = clipEndMs,
    val songTimelineWindows: List<TprTimelineWindow> = emptyList(),
    val audioAssetOverride: String? = null,
    val videoAssetOverride: String? = null,
    val vttPathOverride: String? = null
)

data class TprSongUnitSpec(
    val schemaVersion: Int = 2,
    val unitId: String,
    val stageId: String,
    val weekNo: Int,
    val unitType: TprUnitType = TprUnitType.SONG_UNIT,
    val title: String,
    val coreSong: String,
    val coreGoal: String,
    val ageRangeMonths: String = "12-18",
    val lifeSceneTip: String = "",
    val primaryMaster: TprSongMaster? = null,
    val challengeMaster: TprSongMaster? = null,
    val vocabulary: List<TprUnitVocabItem> = emptyList()
) {
    val isReviewUnit: Boolean
        get() = unitType == TprUnitType.REVIEW_UNIT

    fun vocabularyForDay(dayNo: Int): List<TprUnitVocabItem> {
        val sorted = vocabulary.sortedBy { it.order }
        if (sorted.isEmpty()) return emptyList()
        val clampedDay = dayNo.coerceIn(1, 10)
        if (isReviewUnit) {
            return when (clampedDay) {
                1 -> sorted.filter { it.part == 1 }.ifEmpty { sorted.take((sorted.size + 1) / 2) }
                2 -> sorted.filter { it.part == 2 }.ifEmpty { sorted.drop((sorted.size + 1) / 2) }
                else -> sorted
            }
        }
        return when (clampedDay) {
            1 -> sorted.take(2)
            2 -> sorted.take(4)
            3 -> if (sorted.size > 4) sorted.drop(2).take(4) else sorted
            4 -> if (sorted.size > 6) sorted.drop(4) else sorted
            else -> sorted
        }
    }

    fun toWeekManifest(): TprWeekManifest {
        val clips = mutableListOf<TprClipSpec>()
        for (dayNo in 1..10) {
            val dayVocab = vocabularyForDay(dayNo)
            for (item in dayVocab) {
                val audioAsset = item.audioAssetOverride ?: primaryMaster?.audioAsset.orEmpty()
                val vttPath = item.vttPathOverride ?: primaryMaster?.vttPath
                val sourceSongId = primaryMaster?.sourceSongId ?: unitId
                val trace = TprClipTrace(
                    vttPath = vttPath,
                    vttCueId = item.commandKey,
                    sourceSongId = sourceSongId,
                    displayEn = item.displayEn,
                    displayZh = item.displayZh,
                    lyricLine = item.lyricLine,
                    gestureHint = item.gestureHint,
                    motionType = item.motionType,
                    lottieAsset = item.lottieAsset
                )
                if (audioAsset.isNotBlank()) {
                    clips.add(
                        TprClipSpec(
                            stageId = stageId,
                            weekNo = weekNo,
                            dayNo = dayNo,
                            commandKey = item.commandKey,
                            media = TprClipMediaType.AUDIO,
                            masterAssetPath = audioAsset,
                            startMs = item.clipStartMs,
                            endMs = item.clipEndMs,
                            outputAssetPath = audioAsset,
                            trace = trace
                        )
                    )
                }

                val videoAsset = item.videoAssetOverride ?: primaryMaster?.videoAsset
                if (!isReviewUnit && dayNo <= 4 && !videoAsset.isNullOrBlank()) {
                    clips.add(
                        TprClipSpec(
                            stageId = stageId,
                            weekNo = weekNo,
                            dayNo = dayNo,
                            commandKey = item.commandKey,
                            media = TprClipMediaType.VIDEO,
                            masterAssetPath = videoAsset,
                            startMs = item.videoStartMs,
                            endMs = item.videoEndMs,
                            outputAssetPath = videoAsset,
                            trace = trace
                        )
                    )
                }
            }
        }
        return TprWeekManifest(
            stageId = stageId,
            weekNo = weekNo,
            clips = clips
        )
    }

    fun toFullSongClip(dayNo: Int, useChallengeMaster: Boolean = false): TprClipSpec? {
        if (isReviewUnit) return null
        val master = if (useChallengeMaster) challengeMaster else primaryMaster
        master ?: return null
        return TprClipSpec(
            stageId = stageId,
            weekNo = weekNo,
            dayNo = dayNo,
            commandKey = "full-song",
            media = TprClipMediaType.AUDIO,
            masterAssetPath = master.audioAsset,
            startMs = master.fullSongStartMs,
            endMs = master.fullSongEndMs,
            outputAssetPath = master.audioAsset,
            trace = TprClipTrace(
                vttPath = master.vttPath,
                vttCueId = "full-song",
                sourceSongId = master.sourceSongId,
                displayEn = coreSong,
                displayZh = title,
                lyricLine = "跟着整首歌曲一起做动作",
                gestureHint = lifeSceneTip.ifBlank { "跟随整首歌曲节奏，与宝宝一起完成全套动作" },
                motionType = "FULL_SONG"
            )
        )
    }
}

data class TprCurriculumIndexEntry(
    val unitId: String,
    val stageId: String,
    val weekNo: Int,
    val manifestPath: String
)
