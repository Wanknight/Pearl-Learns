package com.example.myapp.feedback

import org.json.JSONArray
import org.json.JSONObject

enum class FeedbackCategory(
    val displayLabel: String,
    val emoji: String,
    val githubLabel: String
) {
    BUG("Bug 反馈", "🐛", "bug"),
    FEATURE("功能建议", "✨", "enhancement"),
    CONTENT("课程与字幕", "🎵", "curriculum"),
    EXPERIENCE("体验优化", "💡", "ux")
}

enum class FeedbackSyncStatus(val displayLabel: String) {
    LOCAL_ONLY("已存本地"),
    BROWSER_HANDOFF("已跳转 GitHub"),
    SUBMITTED_API("已提交 Issue")
}

data class FeedbackRecord(
    val id: String,
    val category: FeedbackCategory,
    val title: String,
    val detail: String,
    val appVersion: String,
    val deviceInfo: String,
    val createdAtMs: Long,
    val status: FeedbackSyncStatus = FeedbackSyncStatus.LOCAL_ONLY,
    val issueNumber: Int? = null,
    val issueUrl: String? = null
)

sealed class FeedbackSubmitResult {
    data class SubmittedToGitHub(
        val record: FeedbackRecord,
        val issueNumber: Int,
        val issueUrl: String
    ) : FeedbackSubmitResult()

    data class SavedLocally(
        val record: FeedbackRecord,
        val prefilledIssueUrl: String,
        val message: String
    ) : FeedbackSubmitResult()
}

object FeedbackJsonCodec {
    fun encodeList(records: List<FeedbackRecord>): String {
        val array = JSONArray()
        records.forEach { rec ->
            array.put(
                JSONObject().apply {
                    put("id", rec.id)
                    put("category", rec.category.name)
                    put("title", rec.title)
                    put("detail", rec.detail)
                    put("appVersion", rec.appVersion)
                    put("deviceInfo", rec.deviceInfo)
                    put("createdAtMs", rec.createdAtMs)
                    put("status", rec.status.name)
                    if (rec.issueNumber != null) put("issueNumber", rec.issueNumber)
                    if (!rec.issueUrl.isNullOrBlank()) put("issueUrl", rec.issueUrl)
                }
            )
        }
        return JSONObject().apply {
            put("schemaVersion", 1)
            put("records", array)
        }.toString(2)
    }

    fun decodeList(raw: String): List<FeedbackRecord> {
        if (raw.isBlank()) return emptyList()
        val root = JSONObject(raw)
        val array = root.optJSONArray("records") ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val cat = runCatching {
                    FeedbackCategory.valueOf(obj.optString("category", FeedbackCategory.BUG.name))
                }.getOrDefault(FeedbackCategory.BUG)
                val status = runCatching {
                    FeedbackSyncStatus.valueOf(obj.optString("status", FeedbackSyncStatus.LOCAL_ONLY.name))
                }.getOrDefault(FeedbackSyncStatus.LOCAL_ONLY)
                add(
                    FeedbackRecord(
                        id = obj.optString("id"),
                        category = cat,
                        title = obj.optString("title"),
                        detail = obj.optString("detail"),
                        appVersion = obj.optString("appVersion"),
                        deviceInfo = obj.optString("deviceInfo"),
                        createdAtMs = obj.optLong("createdAtMs", 0L),
                        status = status,
                        issueNumber = if (obj.has("issueNumber") && !obj.isNull("issueNumber")) obj.optInt("issueNumber") else null,
                        issueUrl = obj.optString("issueUrl").takeIf { it.isNotBlank() }
                    )
                )
            }
        }
    }
}
