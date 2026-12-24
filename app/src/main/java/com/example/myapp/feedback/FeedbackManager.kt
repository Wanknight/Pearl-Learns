package com.example.myapp.feedback

import android.content.Context
import android.os.Build
import com.example.myapp.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * 家长区极简问题反馈管理器（飞书群机器人一键直达 + 本地离线兜底）：
 * - 用户在 App 内只需选分类、写内容、点「提交」，零登录、零跳转；
 * - Webhook 地址通过 local.properties -> BuildConfig 注入，绝不暴露到公开 Git 仓库；
 * - 断网时自动保存在本地反馈匣，联网后可一键重发。
 */
class FeedbackManager(
    private val storageFile: File,
    private val webhookUrlProvider: () -> String = { BuildConfig.FEEDBACK_WEBHOOK_URL },
    private val appVersionProvider: () -> String = { "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})" },
    private val deviceInfoProvider: () -> String = {
        "${Build.MANUFACTURER} ${Build.MODEL} / Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
    }
) {
    constructor(context: Context) : this(
        storageFile = File(File(context.applicationContext.filesDir, "feedback"), "feedback_history.json")
    )

    private val lock = Any()

    fun isWebhookConfigured(): Boolean = webhookUrlProvider().trim().startsWith("https://")

    fun loadRecords(): List<FeedbackRecord> = synchronized(lock) {
        if (!storageFile.exists()) return emptyList()
        runCatching {
            FeedbackJsonCodec.decodeList(storageFile.readText(Charsets.UTF_8))
                .sortedByDescending { it.createdAtMs }
        }.getOrDefault(emptyList())
    }

    fun buildFeishuPostPayload(record: FeedbackRecord): String {
        val timeText = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(record.createdAtMs))
        val lines = JSONArray().apply {
            put(JSONArray().put(JSONObject().put("tag", "text").put("text", record.detail.ifBlank { record.title })))
            put(JSONArray().put(JSONObject().put("tag", "text").put("text", "————————————")))
            put(JSONArray().put(JSONObject().put("tag", "text").put("text", "分类：${record.category.emoji} ${record.category.displayLabel}")))
            put(JSONArray().put(JSONObject().put("tag", "text").put("text", "版本：${record.appVersion}")))
            put(JSONArray().put(JSONObject().put("tag", "text").put("text", "设备：${record.deviceInfo}")))
            put(JSONArray().put(JSONObject().put("tag", "text").put("text", "时间：$timeText")))
        }
        val zhCn = JSONObject()
            .put("title", "【珍果粒反馈】${record.category.emoji} ${record.title}")
            .put("content", lines)
        val post = JSONObject().put("zh_cn", zhCn)
        return JSONObject()
            .put("msg_type", "post")
            .put("content", JSONObject().put("post", post))
            .toString()
    }

    suspend fun submitFeedback(
        category: FeedbackCategory,
        title: String,
        detail: String
    ): FeedbackSubmitResult = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim().ifBlank { detail.trim().take(24).ifBlank { category.displayLabel } }
        val record = FeedbackRecord(
            id = "fb_${UUID.randomUUID().toString().take(8)}",
            category = category,
            title = cleanTitle,
            detail = detail.trim(),
            appVersion = appVersionProvider(),
            deviceInfo = deviceInfoProvider(),
            createdAtMs = System.currentTimeMillis(),
            status = FeedbackSyncStatus.LOCAL_ONLY
        )
        upsertRecord(record)
        deliverRecord(record)
    }

    suspend fun retryRecord(recordId: String): FeedbackSubmitResult = withContext(Dispatchers.IO) {
        val record = loadRecords().firstOrNull { it.id == recordId }
            ?: return@withContext FeedbackSubmitResult.SavedLocallyOnly(
                record = FeedbackRecord(
                    id = recordId,
                    category = FeedbackCategory.BUG,
                    title = "未找到记录",
                    detail = "",
                    appVersion = appVersionProvider(),
                    deviceInfo = deviceInfoProvider(),
                    createdAtMs = System.currentTimeMillis()
                ),
                reason = "未找到对应反馈记录"
            )
        deliverRecord(record)
    }

    private fun deliverRecord(record: FeedbackRecord): FeedbackSubmitResult {
        val webhook = webhookUrlProvider().trim()
        if (!webhook.startsWith("https://")) {
            return FeedbackSubmitResult.SavedLocallyOnly(
                record = record,
                reason = "已保存在本机反馈匣（当前安装包尚未绑定飞书机器人地址）"
            )
        }
        val result = runCatching { postToFeishuWebhook(webhook, record) }
        return result.fold(
            onSuccess = {
                val updated = record.copy(status = FeedbackSyncStatus.SENT_TO_FEISHU)
                upsertRecord(updated)
                FeedbackSubmitResult.SentSuccess(updated)
            },
            onFailure = { err ->
                FeedbackSubmitResult.SavedLocallyOnly(
                    record = record,
                    reason = "网络暂不可用，已先保存在本机（${err.message ?: "请稍后点重发"}）"
                )
            }
        )
    }

    private fun postToFeishuWebhook(webhookUrl: String, record: FeedbackRecord) {
        val payload = buildFeishuPostPayload(record)
        val conn = (URL(webhookUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("User-Agent", "Zhenguoli-Feedback")
        }
        try {
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            if (body.isNotBlank()) {
                val obj = JSONObject(body)
                val statusCode = if (obj.has("code")) obj.optInt("code", 0) else obj.optInt("StatusCode", 0)
                if (statusCode != 0) {
                    val msg = obj.optString("msg").ifBlank { obj.optString("StatusMessage", "飞书返回错误 $statusCode") }
                    throw IllegalStateException(msg)
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    fun exportAllAsMarkdown(): String {
        val list = loadRecords()
        if (list.isEmpty()) return "暂无反馈记录。"
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
        return buildString {
            appendLine("# 珍果粒 App 反馈记录（共 ${list.size} 条）")
            appendLine()
            list.forEachIndexed { idx, rec ->
                appendLine("## ${idx + 1}. [${rec.category.displayLabel}] ${rec.title}（${rec.status.displayLabel}）")
                appendLine("- 时间：${fmt.format(Date(rec.createdAtMs))} | 版本：${rec.appVersion}")
                appendLine("- 设备：${rec.deviceInfo}")
                appendLine("- 详情：${rec.detail}")
                appendLine()
            }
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
        private const val MAX_STORED_RECORDS = 100
    }
}
