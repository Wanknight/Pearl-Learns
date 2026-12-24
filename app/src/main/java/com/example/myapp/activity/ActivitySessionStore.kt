package com.example.myapp.activity

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

enum class ObservationLevel {
    INDEPENDENT,   // 自己做了
    FOLLOWED,      // 跟着做了
    NOT_OBSERVED,  // 没观察到（不记错、不推断为未掌握）
    UNKNOWN        // 未填
}

data class ActivityCheckpoint(
    val sessionId: String,
    val subjectId: String,
    val activityUnitId: String,
    val contentVersion: Int,
    val isShort: Boolean,
    val currentStepIndex: Int,
    val remainingWaitMs: Long,
    val updatedAtMs: Long
)

data class PendingSettlement(
    val sessionId: String,
    val eventId: String,
    val rewardKey: String?,
    val subjectId: String,
    val activityUnitId: String,
    val contentVersion: Int,
    val studyDateIso: String,
    val lessonSeconds: Int,
    val screenDemoSeconds: Int,
    val observation: ObservationLevel = ObservationLevel.UNKNOWN,
    val interestTag: String? = null,
    val targetIds: List<String> = emptyList(),
    val createdAtMs: Long,
    val attemptCount: Int = 0
)

data class CompletedActivitySession(
    val sessionId: String,
    val eventId: String,
    val subjectId: String,
    val activityUnitId: String,
    val contentVersion: Int,
    val studyDateIso: String,
    val lessonSeconds: Int,
    val screenDemoSeconds: Int,
    val observation: ObservationLevel,
    val interestTag: String?,
    val targetIds: List<String>,
    val completedAtMs: Long
)

data class HandoffCard(
    val subjectId: String,
    val activityUnitId: String,
    val lastPlayedSummary: String,
    val nextSuggestion: String,
    val observation: ObservationLevel,
    val updatedAtMs: Long
)

data class SettlementReplayResult(
    val appliedCount: Int,
    val failedCount: Int,
    val skippedDuplicateCount: Int
)

/**
 * Wave 1A（Room v4 阶段）应用私有原子文件会话与结算存储。
 * 对齐 Doc 02 §4 与 OpenSpec `add-family-tpr-pilot`：
 * - 跨进程重启保存断点、待结算意图、已应用 eventId/sessionId 与次日交接卡；
 * - 独立样板结算计入当日 `STUDY_DATE` 打卡与有效学习时长，不推进正式日课、不发正式日课星星或贴纸；
 * - 写入失败时保留待重试记录且不标记已保存，重启后按原 eventId/sessionId 幂等重放。
 */
class ActivitySessionStore(
    private val stateFile: File
) {
    constructor(context: Context) : this(
        File(File(context.applicationContext.filesDir, "activity_sessions"), "state_v1.json")
    )

    private val lock = Any()

    data class Snapshot(
        val schemaVersion: Int = SCHEMA_VERSION,
        val resetEpoch: Long = 0L,
        val checkpoint: ActivityCheckpoint? = null,
        val pendingSettlements: List<PendingSettlement> = emptyList(),
        val completedSessions: List<CompletedActivitySession> = emptyList(),
        val appliedEventIds: Set<String> = emptySet(),
        val appliedRewardKeys: Set<String> = emptySet(),
        val handoffCards: Map<String, HandoffCard> = emptyMap()
    )

    fun readSnapshot(): Snapshot = synchronized(lock) {
        if (!stateFile.exists()) return Snapshot()
        val raw = stateFile.readText(Charsets.UTF_8)
        if (raw.isBlank()) return Snapshot()
        decodeSnapshot(JSONObject(raw))
    }

    fun saveCheckpoint(checkpoint: ActivityCheckpoint) = synchronized(lock) {
        val current = readSnapshot()
        writeSnapshotAtomically(current.copy(checkpoint = checkpoint))
    }

    fun clearCheckpoint() = synchronized(lock) {
        val current = readSnapshot()
        if (current.checkpoint != null) {
            writeSnapshotAtomically(current.copy(checkpoint = null))
        }
    }

    /**
     * 先持久化待结算意图，避免跨存储写入前崩溃导致丢失或重复提交。
     */
    fun enqueueSettlement(settlement: PendingSettlement) = synchronized(lock) {
        val current = readSnapshot()
        if (settlement.eventId in current.appliedEventIds) return
        if (current.pendingSettlements.any { it.eventId == settlement.eventId }) return
        writeSnapshotAtomically(
            current.copy(
                checkpoint = if (current.checkpoint?.sessionId == settlement.sessionId) null else current.checkpoint,
                pendingSettlements = current.pendingSettlements + settlement
            )
        )
    }

    /**
     * 幂等重放全部待结算记录。
     * @param onRecordStudyDate 将 `studyDateIso` 写入日历打卡（抛出异常即模拟/触发写入失败，保留待重试状态）
     * @param buildHandoff 生成次日交接卡摘要与建议
     */
    fun replayPendingSettlements(
        nowMs: Long = System.currentTimeMillis(),
        onRecordStudyDate: (String) -> Unit,
        buildHandoff: (PendingSettlement) -> HandoffCard = { defaultHandoffCard(it, nowMs) }
    ): SettlementReplayResult = synchronized(lock) {
        val current = readSnapshot()
        if (current.pendingSettlements.isEmpty()) {
            return SettlementReplayResult(0, 0, 0)
        }

        val remainingPending = mutableListOf<PendingSettlement>()
        val completed = current.completedSessions.toMutableList()
        val appliedEvents = current.appliedEventIds.toMutableSet()
        val appliedRewards = current.appliedRewardKeys.toMutableSet()
        val handoffs = current.handoffCards.toMutableMap()

        var appliedCount = 0
        var failedCount = 0
        var skippedDuplicateCount = 0

        for (pending in current.pendingSettlements) {
            if (pending.eventId in appliedEvents || completed.any { it.sessionId == pending.sessionId }) {
                skippedDuplicateCount++
                continue
            }
            val sideEffectOk = runCatching {
                onRecordStudyDate(pending.studyDateIso)
            }.isSuccess

            if (!sideEffectOk) {
                failedCount++
                remainingPending += pending.copy(attemptCount = pending.attemptCount + 1)
                continue
            }

            appliedEvents += pending.eventId
            if (!pending.rewardKey.isNullOrBlank()) {
                appliedRewards += pending.rewardKey
            }
            completed += CompletedActivitySession(
                sessionId = pending.sessionId,
                eventId = pending.eventId,
                subjectId = pending.subjectId,
                activityUnitId = pending.activityUnitId,
                contentVersion = pending.contentVersion,
                studyDateIso = pending.studyDateIso,
                lessonSeconds = pending.lessonSeconds.coerceAtLeast(0),
                screenDemoSeconds = pending.screenDemoSeconds.coerceIn(0, pending.lessonSeconds.coerceAtLeast(0)),
                observation = pending.observation,
                interestTag = pending.interestTag,
                targetIds = pending.targetIds,
                completedAtMs = nowMs
            )
            val key = ActivityUnitKey(pending.subjectId, pending.activityUnitId).canonicalKey
            handoffs[key] = buildHandoff(pending)
            appliedCount++
        }

        writeSnapshotAtomically(
            current.copy(
                pendingSettlements = remainingPending,
                completedSessions = completed,
                appliedEventIds = appliedEvents,
                appliedRewardKeys = appliedRewards,
                handoffCards = handoffs
            )
        )

        SettlementReplayResult(
            appliedCount = appliedCount,
            failedCount = failedCount,
            skippedDuplicateCount = skippedDuplicateCount
        )
    }

    fun resetAll(newResetEpoch: Long = System.currentTimeMillis()) = synchronized(lock) {
        writeSnapshotAtomically(Snapshot(resetEpoch = newResetEpoch))
    }

    private fun defaultHandoffCard(pending: PendingSettlement, nowMs: Long): HandoffCard {
        val nextSuggestion = when (pending.observation) {
            ObservationLevel.INDEPENDENT -> "上次能独立完成，下次可以换顺序或换生活场景再玩。"
            ObservationLevel.FOLLOWED -> "上次跟着做得很投入，下次保留同一目标、减少一次示范。"
            ObservationLevel.NOT_OBSERVED, ObservationLevel.UNKNOWN -> "上次已体验本课，下次可以先听歌或自由换首熟歌。"
        }
        return HandoffCard(
            subjectId = pending.subjectId,
            activityUnitId = pending.activityUnitId,
            lastPlayedSummary = "已玩过 ${pending.activityUnitId}（${pending.studyDateIso}）",
            nextSuggestion = nextSuggestion,
            observation = pending.observation,
            updatedAtMs = nowMs
        )
    }

    private fun writeSnapshotAtomically(snapshot: Snapshot) {
        val parent = stateFile.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val tmpFile = File(parent ?: File("."), "${stateFile.name}.tmp")
        tmpFile.writeText(encodeSnapshot(snapshot).toString(2), Charsets.UTF_8)
        runCatching {
            Files.move(
                tmpFile.toPath(),
                stateFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            )
        }.onFailure {
            Files.move(
                tmpFile.toPath(),
                stateFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING
            )
        }
    }

    private fun encodeSnapshot(s: Snapshot): JSONObject = JSONObject().apply {
        put("schemaVersion", s.schemaVersion)
        put("resetEpoch", s.resetEpoch)
        if (s.checkpoint != null) {
            put("checkpoint", JSONObject().apply {
                put("sessionId", s.checkpoint.sessionId)
                put("subjectId", s.checkpoint.subjectId)
                put("activityUnitId", s.checkpoint.activityUnitId)
                put("contentVersion", s.checkpoint.contentVersion)
                put("isShort", s.checkpoint.isShort)
                put("currentStepIndex", s.checkpoint.currentStepIndex)
                put("remainingWaitMs", s.checkpoint.remainingWaitMs)
                put("updatedAtMs", s.checkpoint.updatedAtMs)
            })
        }
        put("pendingSettlements", JSONArray().apply {
            s.pendingSettlements.forEach { p ->
                put(JSONObject().apply {
                    put("sessionId", p.sessionId)
                    put("eventId", p.eventId)
                    put("rewardKey", p.rewardKey ?: JSONObject.NULL)
                    put("subjectId", p.subjectId)
                    put("activityUnitId", p.activityUnitId)
                    put("contentVersion", p.contentVersion)
                    put("studyDateIso", p.studyDateIso)
                    put("lessonSeconds", p.lessonSeconds)
                    put("screenDemoSeconds", p.screenDemoSeconds)
                    put("observation", p.observation.name)
                    put("interestTag", p.interestTag ?: JSONObject.NULL)
                    put("targetIds", JSONArray(p.targetIds))
                    put("createdAtMs", p.createdAtMs)
                    put("attemptCount", p.attemptCount)
                })
            }
        })
        put("completedSessions", JSONArray().apply {
            s.completedSessions.forEach { c ->
                put(JSONObject().apply {
                    put("sessionId", c.sessionId)
                    put("eventId", c.eventId)
                    put("subjectId", c.subjectId)
                    put("activityUnitId", c.activityUnitId)
                    put("contentVersion", c.contentVersion)
                    put("studyDateIso", c.studyDateIso)
                    put("lessonSeconds", c.lessonSeconds)
                    put("screenDemoSeconds", c.screenDemoSeconds)
                    put("observation", c.observation.name)
                    put("interestTag", c.interestTag ?: JSONObject.NULL)
                    put("targetIds", JSONArray(c.targetIds))
                    put("completedAtMs", c.completedAtMs)
                })
            }
        })
        put("appliedEventIds", JSONArray(s.appliedEventIds.sorted()))
        put("appliedRewardKeys", JSONArray(s.appliedRewardKeys.sorted()))
        put("handoffCards", JSONObject().apply {
            s.handoffCards.forEach { (k, card) ->
                put(k, JSONObject().apply {
                    put("subjectId", card.subjectId)
                    put("activityUnitId", card.activityUnitId)
                    put("lastPlayedSummary", card.lastPlayedSummary)
                    put("nextSuggestion", card.nextSuggestion)
                    put("observation", card.observation.name)
                    put("updatedAtMs", card.updatedAtMs)
                })
            }
        })
    }

    private fun decodeSnapshot(root: JSONObject): Snapshot {
        val cpObj = root.optJSONObject("checkpoint")
        val checkpoint = cpObj?.let {
            ActivityCheckpoint(
                sessionId = it.getString("sessionId"),
                subjectId = it.getString("subjectId"),
                activityUnitId = it.getString("activityUnitId"),
                contentVersion = it.optInt("contentVersion", 1),
                isShort = it.optBoolean("isShort", false),
                currentStepIndex = it.optInt("currentStepIndex", 0),
                remainingWaitMs = it.optLong("remainingWaitMs", 0L),
                updatedAtMs = it.optLong("updatedAtMs", 0L)
            )
        }

        val pendingArr = root.optJSONArray("pendingSettlements") ?: JSONArray()
        val pendingList = buildList {
            for (i in 0 until pendingArr.length()) {
                val p = pendingArr.getJSONObject(i)
                add(
                    PendingSettlement(
                        sessionId = p.getString("sessionId"),
                        eventId = p.getString("eventId"),
                        rewardKey = p.optString("rewardKey", "").takeIf { it.isNotBlank() && it != "null" },
                        subjectId = p.getString("subjectId"),
                        activityUnitId = p.getString("activityUnitId"),
                        contentVersion = p.optInt("contentVersion", 1),
                        studyDateIso = p.getString("studyDateIso"),
                        lessonSeconds = p.optInt("lessonSeconds", 0),
                        screenDemoSeconds = p.optInt("screenDemoSeconds", 0),
                        observation = runCatching {
                            ObservationLevel.valueOf(p.optString("observation", ObservationLevel.UNKNOWN.name))
                        }.getOrDefault(ObservationLevel.UNKNOWN),
                        interestTag = p.optString("interestTag", "").takeIf { it.isNotBlank() && it != "null" },
                        targetIds = decodeStringList(p.optJSONArray("targetIds")),
                        createdAtMs = p.optLong("createdAtMs", 0L),
                        attemptCount = p.optInt("attemptCount", 0)
                    )
                )
            }
        }

        val completedArr = root.optJSONArray("completedSessions") ?: JSONArray()
        val completedList = buildList {
            for (i in 0 until completedArr.length()) {
                val c = completedArr.getJSONObject(i)
                add(
                    CompletedActivitySession(
                        sessionId = c.getString("sessionId"),
                        eventId = c.getString("eventId"),
                        subjectId = c.getString("subjectId"),
                        activityUnitId = c.getString("activityUnitId"),
                        contentVersion = c.optInt("contentVersion", 1),
                        studyDateIso = c.getString("studyDateIso"),
                        lessonSeconds = c.optInt("lessonSeconds", 0),
                        screenDemoSeconds = c.optInt("screenDemoSeconds", 0),
                        observation = runCatching {
                            ObservationLevel.valueOf(c.optString("observation", ObservationLevel.UNKNOWN.name))
                        }.getOrDefault(ObservationLevel.UNKNOWN),
                        interestTag = c.optString("interestTag", "").takeIf { it.isNotBlank() && it != "null" },
                        targetIds = decodeStringList(c.optJSONArray("targetIds")),
                        completedAtMs = c.optLong("completedAtMs", 0L)
                    )
                )
            }
        }

        val handoffObj = root.optJSONObject("handoffCards") ?: JSONObject()
        val handoffs = mutableMapOf<String, HandoffCard>()
        val keys = handoffObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val h = handoffObj.getJSONObject(k)
            handoffs[k] = HandoffCard(
                subjectId = h.getString("subjectId"),
                activityUnitId = h.getString("activityUnitId"),
                lastPlayedSummary = h.optString("lastPlayedSummary", ""),
                nextSuggestion = h.optString("nextSuggestion", ""),
                observation = runCatching {
                    ObservationLevel.valueOf(h.optString("observation", ObservationLevel.UNKNOWN.name))
                }.getOrDefault(ObservationLevel.UNKNOWN),
                updatedAtMs = h.optLong("updatedAtMs", 0L)
            )
        }

        return Snapshot(
            schemaVersion = root.optInt("schemaVersion", SCHEMA_VERSION),
            resetEpoch = root.optLong("resetEpoch", 0L),
            checkpoint = checkpoint,
            pendingSettlements = pendingList,
            completedSessions = completedList,
            appliedEventIds = decodeStringList(root.optJSONArray("appliedEventIds")).toSet(),
            appliedRewardKeys = decodeStringList(root.optJSONArray("appliedRewardKeys")).toSet(),
            handoffCards = handoffs
        )
    }

    private fun decodeStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val v = arr.optString(i, "")
                if (v.isNotBlank()) add(v)
            }
        }
    }

    companion object {
        const val SCHEMA_VERSION = 1
    }
}
