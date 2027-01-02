package com.example.myapp.activity

import android.content.Context
import com.example.myapp.content.MediaAssetResolver

data class PilotCourseEntry(
    val courseKey: String,
    val emoji: String,
    val shortTabLabel: String,
    val primaryUnitId: String,
    val replayUnitId: String? = null
)

/**
 * 离线活动课程与语音清单加载器（纯本地 assets 读取，零网络依赖）。
 */
class ActivityAssetRepository(context: Context) {
    private val appContext = context.applicationContext
    private val resolver = MediaAssetResolver.getInstance(appContext)

    @Volatile
    private var cachedManifest: VoiceManifest? = null

    fun loadVoiceManifest(): VoiceManifest {
        cachedManifest?.let { return it }
        val raw = resolver.readTextOrNull(VOICE_MANIFEST_ASSET)
            ?: error("缺少语音清单：$VOICE_MANIFEST_ASSET")
        return ActivitySpecParser.parseVoiceManifest(raw).also { cachedManifest = it }
    }

    fun loadLessonSpec(activityUnitId: String, subjectId: String = "english_tpr"): ActivityLessonSpec {
        val assetPath = LESSON_ASSET_MAP[ActivityUnitKey(subjectId, activityUnitId).canonicalKey]
            ?: "activity_lessons/$subjectId/$activityUnitId.json"
        val raw = resolver.readTextOrNull(assetPath)
            ?: error("缺少活动课配置：$assetPath")
        return ActivitySpecParser.parseLessonSpec(raw)
    }

    fun resolveUnitIdForCourse(courseKey: String, snapshot: ActivitySessionStore.Snapshot): String {
        val entry = ALL_PILOT_COURSES.firstOrNull { it.courseKey == courseKey } ?: ALL_PILOT_COURSES.first()
        val replayId = entry.replayUnitId
        if (replayId != null && snapshot.completedSessions.any { it.activityUnitId == entry.primaryUnitId }) {
            return replayId
        }
        return entry.primaryUnitId
    }

    fun recommendHelloPilotUnitId(snapshot: ActivitySessionStore.Snapshot): String =
        resolveUnitIdForCourse(COURSE_213, snapshot)

    /**
     * 检查 assets/sfx/{key}.mp3 是否存在（供未来一键替换真实拟音/动物叫声，无需改代码）。
     */
    fun findOptionalSfxAsset(targetKey: String): String? {
        val candidates = listOf("sfx/animals/$targetKey.mp3", "sfx/$targetKey.mp3")
        return candidates.firstOrNull { path ->
            resolver.existsAnywhere(path)
        }
    }

    fun badgeStickerIdForUnit(activityUnitId: String): String = when (activityUnitId) {
        UNIT_HELLO_A1, UNIT_HELLO_A2 -> "sticker_pilot_213"
        UNIT_FINGER_B1 -> "sticker_pilot_023"
        UNIT_FARM_C1 -> "sticker_pilot_016"
        else -> "sticker_pilot_${activityUnitId.take(16)}"
    }

    fun badgeTitleForUnit(activityUnitId: String): String = when (activityUnitId) {
        UNIT_HELLO_A1, UNIT_HELLO_A2 -> "👏 拍手小达人奖章"
        UNIT_FINGER_B1 -> "👆 小手指探险奖章"
        UNIT_FARM_C1 -> "🐷 农场好朋友奖章"
        else -> "🌟 陪玩闪亮奖章"
    }

    companion object {
        const val VOICE_MANIFEST_ASSET = "voices/voice_manifest.json"
        const val COURSE_213 = "pilot_213"
        const val COURSE_023 = "pilot_023"
        const val COURSE_016 = "pilot_016"

        const val UNIT_HELLO_A1 = "hello_clap_stamp_a1"
        const val UNIT_HELLO_A2 = "hello_clap_stamp_a2"
        const val UNIT_FINGER_B1 = "finger_head_nose_b1"
        const val UNIT_FARM_C1 = "farm_pig_duck_c1"

        val ALL_PILOT_COURSES = listOf(
            PilotCourseEntry(COURSE_213, "👏", "拍手歌", UNIT_HELLO_A1, UNIT_HELLO_A2),
            PilotCourseEntry(COURSE_023, "👆", "小手指", UNIT_FINGER_B1, null),
            PilotCourseEntry(COURSE_016, "🐷", "农场", UNIT_FARM_C1, null)
        )

        private val LESSON_ASSET_MAP = mapOf(
            "english_tpr/$UNIT_HELLO_A1" to "activity_lessons/english_tpr/hello_clap_stamp.json",
            "english_tpr/$UNIT_HELLO_A2" to "activity_lessons/english_tpr/hello_clap_stamp_a2.json",
            "english_tpr/$UNIT_FINGER_B1" to "activity_lessons/english_tpr/finger_head_nose_b1.json",
            "english_tpr/$UNIT_FARM_C1" to "activity_lessons/english_tpr/farm_pig_duck_c1.json"
        )
    }
}
