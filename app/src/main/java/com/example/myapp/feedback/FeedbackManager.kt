package com.example.myapp.feedback

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.myapp.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * 家长区问题反馈管理器（本地离线反馈匣 + GitHub Issues 双通道，零硬编码密钥）：
 * 1. 每条反馈先原子写入本地 filesDir/feedback/feedback_history.json，离线永不丢失；
 * 2. 若本机可选配置了 Fine-grained GitHub Token（仅限 Issues 读写），可直接调用 GitHub API 静默建 Issue；
 * 3. 未配置 Token 时，一键生成带标题/正文/版本号/机型预填参数的 GitHub New Issue 网页链接，或导出 Markdown 分享给开发者。
 */
class FeedbackManager(
    private val storageFile: File,
    private val repoSlug: String = DEFAULT_GITHUB_REPO,
    private val appVersionProvider: () -> String = { "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})" },
    private val deviceInfoProvider: () -> String = {
        "${Build.MANUFACTURER} ${Build.MODEL} / Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
    }
) {
    constructor(context: Context) : this(
        storageFile = File(File(context.applicationContext.filesDir, "feedback"), "feedback_history.json")
    )

    private val lock = Any()

    fun loadRecords(): List<FeedbackRecord> = synchronized(lock) {
        if (!storageFile.exists()) return emptyList()
        runCatching {
            FeedbackJsonCodec.decodeList(storageFile.readText(Charsets.UTF_8))
                .sortedByDescending { it.createdAtMs }
        }.getOrDefault(emptyList())
    }

    fun buildIssueTitle(category: FeedbackCategory, title: String): String {
        val clean = title.trim().ifBlank { "来自珍果粒 App 的问题反馈" }
        return "[${category.displayLabel}] $clean"
    }

    fun buildIssueBody(
        category: FeedbackCategory,
        detail: String,
        appVersion: String = appVersionProvider(),
        deviceInfo: String = deviceInfoProvider(),
        createdAtMs: Long = System.currentTimeMillis()
    ): String {
        val timeText = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(createdAtMs))
        return buildString {
            appendLine("### 反馈说明")
            appendLine(detail.trim().ifBlank { "（未填写详细描述）" })
            appendLine()
            appendLine("### 环境信息（自动采集）")
            appendLine("- **应用版本**：$appVersion")
            appendLine("- **反馈分类**：${category.emoji} ${category.displayLabel}")
            appendLine("- **设备与系统**：$deviceInfo")
            appendLine("- **提交时间**：$timeText")
        }
    }

    fun buildPrefilledGitHubIssueUrl(record: FeedbackRecord): String {
        val encodedTitle = URLEncoder.encode(buildIssueTitle(record.category, record.title), "UTF-8")
        val encodedBody = URLEncoder.encode(
            buildIssueBody(
                category = record.category,
                detail = record.detail,
                appVersion = record.appVersion,
                deviceInfo = record.deviceInfo,
                createdAtMs = record.createdAtMs
            ),
            "UTF-8"
        )
        val encodedLabel = URLEncoder.encode(record.category.githubLabel, "UTF-8")
        return "https://github.com/$repoSlug/issues/new?title=$encodedTitle&body=$encodedBody&labels=$encodedLabel"
    }

    fun buildOpenBrowserIntent(url: String): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))

    fun exportAllAsMarkdown(): String {
        val list = loadRecords()
        if (list.isEmpty()) return "暂无本地反馈记录。"
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
        return buildString {
            appendLine("# 珍果粒 App 反馈记录（共 ${list.size} 条）")
            appendLine()
            list.forEachIndexed { idx, rec ->
                val issueBadge = rec.issueNumber?.let { " · Issue #$it" }.orEmpty()
                appendLine("## ${idx + 1}. [${rec.category.displayLabel}] ${rec.title}$issueBadge")
                appendLine("- 时间：${fmt.format(Date(rec.createdAtMs))} | 版本：${rec.appVersion} | 状态：${rec.status.displayLabel}")
                appendLine("- 设备：${rec.deviceInfo}")
                appendLine("- 详情：${rec.detail}")
                if (!rec.issueUrl.isNullOrBlank()) {
                    appendLine("- 链接：${rec.issueUrl}")
                }
                appendLine()
            }
        }
    }

    /**
     * 保存一条反馈到本地离线记录匣，并在提供 Token 时直接调用 GitHub API 创建 Issue。
     */
    suspend fun submitFeedback(
        category: FeedbackCategory,
        title: String,
        detail: String,
        githubToken: String? = null
    ): FeedbackSubmitResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val initial = FeedbackRecord(
            id = "fb_${UUID.randomUUID().toString().take(8)}",
            category = category,
            title = title.trim().ifBlank { "${category.displayLabel}（未填标题）" },
            detail = detail.trim(),
            appVersion = appVersionProvider(),
            deviceInfo = deviceInfoProvider(),
            createdAtMs = now,
            status = FeedbackSyncStatus.LOCAL_ONLY
        )
        upsertRecord(initial)

        val prefilledUrl = buildPrefilledGitHubIssueUrl(initial)
        val cleanToken = githubToken?.trim().orEmpty()
        if (cleanToken.isBlank()) {
            return@withContext FeedbackSubmitResult.SavedLocally(
                record = initial,
                prefilledIssueUrl = prefilledUrl,
                message = "已保存到本地反馈匣！可点「打开 GitHub 提交」一键预填发布 Issue，或分享给开发者。"
            )
        }

        val apiResult = runCatching {
            postIssueToGitHubApi(initial, cleanToken)
        }
        apiResult.fold(
            onSuccess = { (issueNumber, issueUrl) ->
                val updated = initial.copy(
                    status = FeedbackSyncStatus.SUBMITTED_API,
                    issueNumber = issueNumber,
                    issueUrl = issueUrl
                )
                upsertRecord(updated)
                FeedbackSubmitResult.SubmittedToGitHub(
                    record = updated,
                    issueNumber = issueNumber,
                    issueUrl = issueUrl
                )
            },
            onFailure = { err ->
                FeedbackSubmitResult.SavedLocally(
                    record = initial,
                    prefilledIssueUrl = prefilledUrl,
                    message = "已保存到本地反馈匣（直推 GitHub API 失败：${err.message ?: "网络异常"}），可点下方「打开 GitHub 提交」或稍后导出。"
                )
            }
        )
    }

    fun markBrowserHandoff(recordId: String) {
        val list = loadRecords().map { rec ->
            if (rec.id == recordId && rec.status == FeedbackSyncStatus.LOCAL_ONLY) {
                rec.copy(status = FeedbackSyncStatus.BROWSER_HANDOFF)
            } else {
                rec
            }
        }
        writeRecordsAtomically(list)
    }

    private fun postIssueToGitHubApi(record: FeedbackRecord, token: String): Pair<Int, String> {
        val payload = JSONObject().apply {
            put("title", buildIssueTitle(record.category, record.title))
            put(
                "body",
                buildIssueBody(
                    category = record.category,
                    detail = record.detail,
                    appVersion = record.appVersion,
                    deviceInfo = record.deviceInfo,
                    createdAtMs = record.createdAtMs
                )
            )
            put("labels", JSONArray().put(record.category.githubLabel))
        }.toString()

        val conn = (URL("https://api.github.com/repos/$repoSlug/issues").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("User-Agent", "Zhenguoli-App-Feedback")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        }
        try {
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val msg = runCatching { JSONObject(body).optString("message") }.getOrNull().orEmpty()
                throw IllegalStateException("HTTP $code ${msg.ifBlank { "请求被拒绝" }}")
            }
            val obj = JSONObject(body)
            val number = obj.optInt("number", -1)
            val htmlUrl = obj.optString("html_url")
            if (number <= 0 || htmlUrl.isBlank()) {
                throw IllegalStateException("GitHub 返回缺少 Issue 编号")
            }
            return number to htmlUrl
        } finally {
            conn.disconnect()
        }
    }

    private fun upsertRecord(record: FeedbackRecord) = synchronized(lock) {
        val current = loadRecords().filterNot { it.id == record.id }
        writeRecordsAtomically((listOf(record) + current).take(MAX_STORED_RECORDS))
    }

    private fun writeRecordsAtomically(records: List<FeedbackRecord>) = synchronized(lock) {
        storageFile.parentFile?.mkdirs()
        val tmp = File(storageFile.parentFile, "${storageFile.name}.tmp")
        tmp.writeText(FeedbackJsonCodec.encodeList(records), Charsets.UTF_8)
        if (storageFile.exists() && !tmp.renameTo(storageFile)) {
            storageFile.delete()
            if (!tmp.renameTo(storageFile)) {
                tmp.copyTo(storageFile, overwrite = true)
                tmp.delete()
            }
        } else if (!storageFile.exists()) {
            if (!tmp.renameTo(storageFile)) {
                tmp.copyTo(storageFile, overwrite = true)
                tmp.delete()
            }
        }
    }

    companion object {
        const val DEFAULT_GITHUB_REPO = "Wanknight/Pearl-Learns"
        private const val MAX_STORED_RECORDS = 100
    }
}
