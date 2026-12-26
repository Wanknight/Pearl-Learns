package com.example.myapp.activity

import org.json.JSONArray
import org.json.JSONObject

/**
 * 独立陪玩活动业务标识（不伪造正式日课的 weekNumber / dayNumber）。
 * 对齐 Doc 02 §4：`ActivityUnitKey = (subjectId, activityUnitId)`。
 */
data class ActivityUnitKey(
    val subjectId: String,
    val activityUnitId: String
) {
    val canonicalKey: String
        get() = "$subjectId/$activityUnitId"
}

enum class ActivityStepType {
    PROMPT,         // 中文引导语音（可标记 isOptional 供精简模式跳过）
    SPOKEN_CUE,     // 独立英文口令/自然单词
    SONG_PLAY,      // 完整原曲或自然乐句（按媒体自然结束推进）
    WAIT_RESPONSE,  // 语音结束后的静默等待留白（倒计时可冻结）
    INTERACT_TURN,  // 角色互换 / 换序 / 找实物互动
    CLOSURE         // 自然收尾与自动保存
}

enum class ActivityVisualMode {
    MASCOT_WAVE,
    ACTION_DEMO,
    LISTENING_WAIT,
    FULL_SONG,
    ROLE_SWAP,
    GOODBYE
}

data class ActivityStepSpec(
    val stepId: String,
    val stepType: ActivityStepType,
    val title: String,
    val voiceId: String? = null,
    val sfxAssetPath: String? = null,
    val mediaAssetPath: String? = null,
    val mediaStartMs: Long = 0L,
    val mediaEndMs: Long? = null,
    val videoAssetPath: String? = null,
    val videoStartMs: Long = 0L,
    val videoEndMs: Long? = null,
    val vttAssetPath: String? = null,
    val displayEn: String = "",
    val displayZh: String = "",
    val waitAfterSpeechMs: Long = 0L,
    val visualMode: ActivityVisualMode = ActivityVisualMode.MASCOT_WAVE,
    val targetId: String? = null,
    val isOptional: Boolean = false,
    val includeInShort: Boolean = true,
    val caregiverHint: String = ""
)

data class ActivityLessonSpec(
    val schemaVersion: Int,
    val subjectId: String,
    val activityUnitId: String,
    val contentVersion: Int,
    val sourceUnitId: String? = null,
    val title: String,
    val postureAndProps: String,
    val estimatedStandardMinutes: Int,
    val estimatedShortMinutes: Int,
    val targetIds: List<String>,
    val steps: List<ActivityStepSpec>
) {
    val key: ActivityUnitKey
        get() = ActivityUnitKey(subjectId, activityUnitId)

    /**
     * 按课长模式与引导密度派生最终执行步骤，不破坏原活动定义。
     */
    fun resolveSteps(
        isShort: Boolean,
        includeOptionalPrompts: Boolean = true
    ): List<ActivityStepSpec> {
        return steps.filter { step ->
            val passShort = !isShort || step.includeInShort
            val passDensity = includeOptionalPrompts || !step.isOptional
            passShort && passDensity
        }
    }
}

data class VoiceAssetEntry(
    val voiceId: String,
    val group: String,
    val role: String,
    val lang: String,
    val text: String,
    val isOptional: Boolean,
    val assetPath: String,
    val durationMs: Long,
    val version: Int,
    val source: String,
    val loudnessNormalized: Boolean,
    val sha256: String,
    val targetKey: String? = null,
    val auditStatus: String = "PENDING_HUMAN_LISTEN"
)

data class VoiceManifest(
    val schemaVersion: Int,
    val manifestVersion: String,
    val generatedAtUtc: String,
    val entries: List<VoiceAssetEntry>
) {
    private val byId: Map<String, VoiceAssetEntry> by lazy {
        entries.associateBy { it.voiceId }
    }

    fun find(voiceId: String): VoiceAssetEntry? = byId[voiceId]
}

object ActivitySpecParser {
    const val SUPPORTED_SCHEMA_VERSION = 1

    fun parseVoiceManifest(rawJson: String): VoiceManifest {
        val root = JSONObject(rawJson)
        val schemaVersion = root.optInt("schemaVersion", 0)
        require(schemaVersion == SUPPORTED_SCHEMA_VERSION) {
            "Unsupported VoiceManifest schemaVersion: $schemaVersion"
        }
        val entriesJson = root.optJSONArray("entries") ?: JSONArray()
        val entries = buildList {
            for (i in 0 until entriesJson.length()) {
                val obj = entriesJson.getJSONObject(i)
                val voiceId = obj.getString("voiceId").trim()
                val assetPath = obj.getString("assetPath").trim()
                val durationMs = obj.optLong("durationMs", -1L)
                require(voiceId.isNotBlank()) { "Voice entry #$i has blank voiceId" }
                require(assetPath.isNotBlank()) { "Voice entry $voiceId has blank assetPath" }
                require(durationMs > 0L) { "Voice entry $voiceId must have positive durationMs" }
                add(
                    VoiceAssetEntry(
                        voiceId = voiceId,
                        group = obj.optString("group", "common"),
                        role = obj.optString("role", "zh_guide"),
                        lang = obj.optString("lang", "zh-CN"),
                        text = obj.optString("text", ""),
                        isOptional = obj.optBoolean("isOptional", false),
                        assetPath = assetPath,
                        durationMs = durationMs,
                        version = obj.optInt("version", 1),
                        source = obj.optString("source", "unknown"),
                        loudnessNormalized = obj.optBoolean("loudnessNormalized", false),
                        sha256 = obj.optString("sha256", ""),
                        targetKey = obj.optString("targetKey", "").takeIf { it.isNotBlank() && it != "null" },
                        auditStatus = obj.optString("auditStatus", "PENDING_HUMAN_LISTEN")
                    )
                )
            }
        }
        return VoiceManifest(
            schemaVersion = schemaVersion,
            manifestVersion = root.optString("manifestVersion", "1"),
            generatedAtUtc = root.optString("generatedAtUtc", ""),
            entries = entries
        )
    }

    fun parseLessonSpec(rawJson: String): ActivityLessonSpec {
        val root = JSONObject(rawJson)
        val schemaVersion = root.optInt("schemaVersion", 0)
        require(schemaVersion == SUPPORTED_SCHEMA_VERSION) {
            "Unsupported ActivityLessonSpec schemaVersion: $schemaVersion"
        }
        val subjectId = root.getString("subjectId").trim()
        val activityUnitId = root.getString("activityUnitId").trim()
        require(subjectId.isNotBlank() && activityUnitId.isNotBlank()) {
            "subjectId and activityUnitId must not be blank"
        }

        val targetIds = mutableListOf<String>()
        val targetsJson = root.optJSONArray("targetIds") ?: JSONArray()
        for (i in 0 until targetsJson.length()) {
            val tid = targetsJson.optString(i, "").trim()
            if (tid.isNotBlank()) targetIds += tid
        }

        val stepsJson = root.getJSONArray("steps")
        require(stepsJson.length() > 0) { "ActivityLessonSpec $activityUnitId must have at least 1 step" }
        val steps = buildList {
            for (i in 0 until stepsJson.length()) {
                val obj = stepsJson.getJSONObject(i)
                val stepId = obj.getString("stepId").trim()
                val stepType = ActivityStepType.valueOf(obj.getString("stepType").trim().uppercase())
                val visualMode = ActivityVisualMode.valueOf(
                    obj.optString("visualMode", ActivityVisualMode.MASCOT_WAVE.name).trim().uppercase()
                )
                val mediaStartMs = obj.optLong("mediaStartMs", 0L)
                val mediaEndMs = if (obj.has("mediaEndMs") && !obj.isNull("mediaEndMs")) {
                    obj.getLong("mediaEndMs")
                } else {
                    null
                }
                val waitMs = obj.optLong("waitAfterSpeechMs", 0L)
                require(stepId.isNotBlank()) { "Step #$i has blank stepId" }
                require(mediaStartMs >= 0L) { "Step $stepId has negative mediaStartMs" }
                require(mediaEndMs == null || mediaEndMs > mediaStartMs) {
                    "Step $stepId has invalid media window [$mediaStartMs..$mediaEndMs]"
                }
                require(waitMs >= 0L) { "Step $stepId has negative waitAfterSpeechMs" }

                val videoStartMs = obj.optLong("videoStartMs", 0L)
                val videoEndMs = if (obj.has("videoEndMs") && !obj.isNull("videoEndMs")) {
                    obj.getLong("videoEndMs")
                } else {
                    null
                }
                add(
                    ActivityStepSpec(
                        stepId = stepId,
                        stepType = stepType,
                        title = obj.optString("title", stepId),
                        voiceId = obj.optString("voiceId", "").takeIf { it.isNotBlank() && it != "null" },
                        sfxAssetPath = obj.optString("sfxAssetPath", "").takeIf { it.isNotBlank() && it != "null" },
                        mediaAssetPath = obj.optString("mediaAssetPath", "").takeIf { it.isNotBlank() && it != "null" },
                        mediaStartMs = mediaStartMs,
                        mediaEndMs = mediaEndMs,
                        videoAssetPath = obj.optString("videoAssetPath", "").takeIf { it.isNotBlank() && it != "null" },
                        videoStartMs = videoStartMs,
                        videoEndMs = videoEndMs,
                        vttAssetPath = obj.optString("vttAssetPath", "").takeIf { it.isNotBlank() && it != "null" },
                        displayEn = obj.optString("displayEn", ""),
                        displayZh = obj.optString("displayZh", ""),
                        waitAfterSpeechMs = waitMs,
                        visualMode = visualMode,
                        targetId = obj.optString("targetId", "").takeIf { it.isNotBlank() && it != "null" },
                        isOptional = obj.optBoolean("isOptional", false),
                        includeInShort = obj.optBoolean("includeInShort", true),
                        caregiverHint = obj.optString("caregiverHint", "")
                    )
                )
            }
        }

        return ActivityLessonSpec(
            schemaVersion = schemaVersion,
            subjectId = subjectId,
            activityUnitId = activityUnitId,
            contentVersion = root.optInt("contentVersion", 1),
            sourceUnitId = root.optString("sourceUnitId", "").takeIf { it.isNotBlank() && it != "null" },
            title = root.getString("title").trim(),
            postureAndProps = root.optString("postureAndProps", ""),
            estimatedStandardMinutes = root.optInt("estimatedStandardMinutes", 7),
            estimatedShortMinutes = root.optInt("estimatedShortMinutes", 4),
            targetIds = targetIds,
            steps = steps
        )
    }

    /**
     * 静态校验：确认每个引用的 voiceId 均在 VoiceManifest 中存在，且短课/标准课均非空且含自然收尾。
     */
    fun validateAgainstManifest(
        spec: ActivityLessonSpec,
        voiceManifest: VoiceManifest
    ): List<String> {
        val errors = mutableListOf<String>()
        val seenStepIds = mutableSetOf<String>()
        for (step in spec.steps) {
            if (!seenStepIds.add(step.stepId)) {
                errors += "Duplicate stepId: ${step.stepId}"
            }
            if (step.voiceId != null && voiceManifest.find(step.voiceId) == null) {
                errors += "Step ${step.stepId} references unknown voiceId: ${step.voiceId}"
            }
            if (step.stepType == ActivityStepType.SONG_PLAY && step.mediaAssetPath.isNullOrBlank()) {
                errors += "SONG_PLAY step ${step.stepId} missing mediaAssetPath"
            }
        }
        val shortSteps = spec.resolveSteps(isShort = true)
        if (shortSteps.isEmpty()) {
            errors += "Short variant has 0 steps"
        }
        if (shortSteps.none { it.stepType == ActivityStepType.CLOSURE }) {
            errors += "Short variant missing CLOSURE step"
        }
        if (spec.steps.none { it.stepType == ActivityStepType.CLOSURE }) {
            errors += "Standard variant missing CLOSURE step"
        }
        return errors
    }
}
