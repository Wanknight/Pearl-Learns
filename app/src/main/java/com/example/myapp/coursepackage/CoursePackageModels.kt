package com.example.myapp.coursepackage

import com.example.myapp.tpr.lesson.LessonModality
import com.example.myapp.tpr.lesson.LessonSegmentType
import org.json.JSONObject

/**
 * 标准化课程包协议（v1）
 * 用于接入 OpenMAIC 等外部内容生产工具导出的多学科路线资源
 */
data class CoursePackageSpec(
    val schemaVersion: Int = 1,
    val packageId: String,
    val subjectId: String,
    val subjectName: String,
    val stageId: String,
    val stageName: String,
    val strategyType: String = "GENERAL",
    val weeks: List<CourseWeekSpec>
)

data class CourseWeekSpec(
    val weekNumber: Int,
    val title: String,
    val coreGoal: String,
    val coreVocabulary: String = "",
    val coreSong: String = "",
    val days: List<CourseDaySpec>
)

data class CourseDaySpec(
    val dayNumber: Int,
    val title: String = "",
    val description: String = "",
    val steps: List<CourseStepSpec>
)

data class CourseStepSpec(
    val stepType: LessonSegmentType = LessonSegmentType.TEACHING,
    val modality: LessonModality = LessonModality.AUDIO_CLIP,
    val title: String,
    val commandKey: String = "",
    val mediaPath: String? = null,
    val startMs: Long = 0L,
    val endMs: Long = Long.MAX_VALUE,
    val payloadJson: String? = null
)

object CoursePackageParser {
    fun parse(jsonText: String): CoursePackageSpec {
        val root = JSONObject(jsonText)
        val schemaVersion = root.optInt("schemaVersion", 1)
        val packageId = root.optString("packageId").ifBlank { error("Missing packageId") }
        val subjectId = root.optString("subjectId").ifBlank { error("Missing subjectId") }
        val subjectName = root.optString("subjectName", subjectId)
        val stageId = root.optString("stageId").ifBlank { "S1" }
        val stageName = root.optString("stageName", "基础阶段")
        val strategyType = root.optString("strategyType", "GENERAL")

        val weeksArray = root.optJSONArray("weeks")
        val weeks = buildList {
            if (weeksArray != null) {
                for (i in 0 until weeksArray.length()) {
                    val wObj = weeksArray.getJSONObject(i)
                    val weekNumber = wObj.getInt("weekNumber")
                    val daysArray = wObj.optJSONArray("days")
                    val days = buildList {
                        if (daysArray != null) {
                            for (j in 0 until daysArray.length()) {
                                val dObj = daysArray.getJSONObject(j)
                                val stepsArray = dObj.optJSONArray("steps")
                                val steps = buildList {
                                    if (stepsArray != null) {
                                        for (k in 0 until stepsArray.length()) {
                                            val sObj = stepsArray.getJSONObject(k)
                                            val stepType = runCatching {
                                                LessonSegmentType.valueOf(sObj.optString("stepType", "TEACHING").uppercase())
                                            }.getOrDefault(LessonSegmentType.TEACHING)
                                            val modality = runCatching {
                                                LessonModality.valueOf(sObj.optString("modality", "AUDIO_CLIP").uppercase())
                                            }.getOrDefault(LessonModality.AUDIO_CLIP)
                                            add(
                                                CourseStepSpec(
                                                    stepType = stepType,
                                                    modality = modality,
                                                    title = sObj.optString("title", "学习步骤"),
                                                    commandKey = sObj.optString("commandKey", ""),
                                                    mediaPath = sObj.optString("mediaPath").takeIf { it.isNotBlank() },
                                                    startMs = sObj.optLong("startMs", 0L),
                                                    endMs = sObj.optLong("endMs", Long.MAX_VALUE),
                                                    payloadJson = sObj.optString("payloadJson").takeIf { it.isNotBlank() }
                                                )
                                            )
                                        }
                                    }
                                }
                                add(
                                    CourseDaySpec(
                                        dayNumber = dObj.getInt("dayNumber"),
                                        title = dObj.optString("title", ""),
                                        description = dObj.optString("description", ""),
                                        steps = steps
                                    )
                                )
                            }
                        }
                    }
                    add(
                        CourseWeekSpec(
                            weekNumber = weekNumber,
                            title = wObj.optString("title", "第${weekNumber}周"),
                            coreGoal = wObj.optString("coreGoal", ""),
                            coreVocabulary = wObj.optString("coreVocabulary", ""),
                            coreSong = wObj.optString("coreSong", ""),
                            days = days
                        )
                    )
                }
            }
        }

        return CoursePackageSpec(
            schemaVersion = schemaVersion,
            packageId = packageId,
            subjectId = subjectId,
            subjectName = subjectName,
            stageId = stageId,
            stageName = stageName,
            strategyType = strategyType,
            weeks = weeks
        )
    }
}
