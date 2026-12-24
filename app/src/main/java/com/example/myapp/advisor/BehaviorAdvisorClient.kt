package com.example.myapp.advisor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class BehaviorAnalysisResult(
    val isOfflineFallback: Boolean,
    val summary: String,
    val psychologicalNeed: String,
    val actionSteps: List<String>,
    val recommendedFocus: String? = null
)

/**
 * 对接 child-behavior-agent 后端服务的轻量客户端
 * 服务不可达时自动降级为本地育儿建议，保证家长端始终可用
 */
class BehaviorAdvisorClient {

    suspend fun analyzeBehavior(
        serverBaseUrl: String,
        ageMonths: Int,
        observation: String
    ): BehaviorAnalysisResult = withContext(Dispatchers.IO) {
        val cleanUrl = serverBaseUrl.trimEnd('/')
        try {
            val url = URL("$cleanUrl/api/analyze")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5000
                readTimeout = 15000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            val payload = JSONObject().apply {
                put("message", "宝宝月龄 ${ageMonths} 个月。观察到的情况：$observation")
                put("ageMonths", ageMonths)
            }.toString()

            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            if (conn.responseCode in 200..299) {
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseAgentResponse(raw)
            } else {
                offlineFallback(ageMonths, observation)
            }
        } catch (_: Exception) {
            offlineFallback(ageMonths, observation)
        }
    }

    private fun parseAgentResponse(rawJson: String): BehaviorAnalysisResult {
        val obj = JSONObject(rawJson)
        val data = obj.optJSONObject("data") ?: obj
        val summary = data.optString("summary")
            .ifBlank { data.optString("analysis", "已完成行为分析") }
        val need = data.optString("psychologicalNeed")
            .ifBlank { data.optString("need", "安全感与自主探索需求") }
        val stepsArr = data.optJSONArray("actionSteps") ?: data.optJSONArray("suggestions")
        val steps = buildList {
            if (stepsArr != null) {
                for (i in 0 until stepsArr.length()) {
                    val item = stepsArr.optString(i)
                    if (item.isNotBlank()) add(item)
                }
            }
        }.ifEmpty { listOf("保持情绪平和，先共情接纳再做简短示范。") }

        return BehaviorAnalysisResult(
            isOfflineFallback = false,
            summary = summary,
            psychologicalNeed = need,
            actionSteps = steps,
            recommendedFocus = data.optString("recommendedFocus").takeIf { it.isNotBlank() }
        )
    }

    private fun offlineFallback(ageMonths: Int, observation: String): BehaviorAnalysisResult {
        val focusHint = when {
            observation.contains("坐不住") || observation.contains("走神") -> "focus_timer"
            observation.contains("抗拒") || observation.contains("不愿意") -> "tpr_audio_only"
            else -> null
        }
        return BehaviorAnalysisResult(
            isOfflineFallback = true,
            summary = "当前未连接到 child-behavior-agent 服务端，已启用本地发展建议（${ageMonths}月龄）。",
            psychologicalNeed = "0-3岁婴幼儿注意力窗口短，抗拒或分心通常是信号过载或需要家长陪伴安全感。",
            actionSteps = listOf(
                "将单次互动控制在 3~4 分钟以内，看到孩子转身或抗拒时立即温和收尾。",
                "优先使用纯音频磨耳朵 + 家长夸张肢体示范，不强迫孩子立即跟做或开口。",
                "若本地已启动 child-behavior-agent 服务，可在上方填入地址获取完整 AI 分析。"
            ),
            recommendedFocus = focusHint
        )
    }
}
