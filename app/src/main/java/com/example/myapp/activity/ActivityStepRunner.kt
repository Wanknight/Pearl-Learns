package com.example.myapp.activity

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ActivityRunnerPhase {
    IDLE,
    PLAYING_AUDIO,
    WAITING_RESPONSE,
    PAUSED,
    COMPLETED,
    ERROR
}

enum class PauseReason {
    USER_PAUSE,
    BACKGROUND,
    EYE_REST,
    RESTORED_CHECKPOINT
}

data class ActivityRunnerState(
    val sessionId: String = "",
    val lesson: ActivityLessonSpec? = null,
    val isShort: Boolean = false,
    val steps: List<ActivityStepSpec> = emptyList(),
    val currentStepIndex: Int = 0,
    val phase: ActivityRunnerPhase = ActivityRunnerPhase.IDLE,
    val activeStepToken: Long = 0L,
    val remainingWaitMs: Long = 0L,
    val totalWaitMs: Long = 0L,
    val waitExtensionsUsed: Int = 0,
    val activePauseReasons: Set<PauseReason> = emptySet(),
    val pauseReason: PauseReason? = null,
    val pausedFromPhase: ActivityRunnerPhase? = null,
    val activeLessonMs: Long = 0L,
    val screenDemoMs: Long = 0L,
    val errorMessage: String? = null
) {
    val currentStep: ActivityStepSpec?
        get() = steps.getOrNull(currentStepIndex)

    val totalSteps: Int
        get() = steps.size

    val progressFraction: Float
        get() = if (steps.isEmpty()) 0f else ((currentStepIndex + 1).toFloat() / steps.size).coerceIn(0f, 1f)
}

/**
 * 纯 Kotlin 单轨自动陪玩课堂执行器（1A-2 核心引擎）。
 * 硬性不变式（对齐 OpenSpec `add-family-tpr-pilot` 与 Doc 05 §5.2）：
 * 1. 单轨执行、关闭默认循环；
 * 2. 仅当前步骤的首次 `onMediaEnded(activeStepToken)` 可推进，重复/迟到回调 100% 丢弃；
 * 3. 等待计时严格从语音/媒体结束事件开始，暂停/来电/护眼/切后台立即冻结；
 * 4. 跳过或重听立即递增 token 丢弃旧回调，且绝不标记“已掌握”；
 * 5. 缺音或解码失败进入 ERROR 提供重试或安全退出，绝不当作成功完成。
 */
class ActivityStepRunner {
    private val _state = MutableStateFlow(ActivityRunnerState())
    val state: StateFlow<ActivityRunnerState> = _state.asStateFlow()

    fun start(
        sessionId: String,
        lesson: ActivityLessonSpec,
        isShort: Boolean,
        includeOptionalPrompts: Boolean = true
    ): ActivityRunnerState {
        val resolved = lesson.resolveSteps(isShort = isShort, includeOptionalPrompts = includeOptionalPrompts)
        if (resolved.isEmpty()) {
            val err = ActivityRunnerState(
                sessionId = sessionId,
                lesson = lesson,
                isShort = isShort,
                phase = ActivityRunnerPhase.ERROR,
                errorMessage = "当前活动清单为空，无法开课"
            )
            _state.value = err
            return err
        }
        val firstStep = resolved.first()
        val initialPhase = initialPhaseForStep(firstStep)
        val initialWait = if (initialPhase == ActivityRunnerPhase.WAITING_RESPONSE) firstStep.waitAfterSpeechMs else 0L
        val next = ActivityRunnerState(
            sessionId = sessionId,
            lesson = lesson,
            isShort = isShort,
            steps = resolved,
            currentStepIndex = 0,
            phase = initialPhase,
            activeStepToken = 1L,
            remainingWaitMs = initialWait,
            totalWaitMs = initialWait,
            waitExtensionsUsed = 0
        )
        _state.value = next
        return next
    }

    /**
     * 从持久化断点恢复（默认进入 PAUSED，等待家长主动点击继续，不自动抢播）。
     */
    fun restoreFromCheckpoint(
        checkpoint: ActivityCheckpoint,
        lesson: ActivityLessonSpec,
        includeOptionalPrompts: Boolean = true
    ): ActivityRunnerState {
        val resolved = lesson.resolveSteps(isShort = checkpoint.isShort, includeOptionalPrompts = includeOptionalPrompts)
        if (resolved.isEmpty()) return start(checkpoint.sessionId, lesson, checkpoint.isShort, includeOptionalPrompts)
        val idx = checkpoint.currentStepIndex.coerceIn(0, resolved.lastIndex)
        val step = resolved[idx]
        val restoredWait = checkpoint.remainingWaitMs.coerceAtLeast(0L)
        val resumedTargetPhase = if (restoredWait > 0L) {
            ActivityRunnerPhase.WAITING_RESPONSE
        } else {
            initialPhaseForStep(step)
        }
        val next = ActivityRunnerState(
            sessionId = checkpoint.sessionId,
            lesson = lesson,
            isShort = checkpoint.isShort,
            steps = resolved,
            currentStepIndex = idx,
            phase = ActivityRunnerPhase.PAUSED,
            activeStepToken = 1L,
            remainingWaitMs = restoredWait,
            totalWaitMs = maxOf(restoredWait, step.waitAfterSpeechMs),
            waitExtensionsUsed = 0,
            activePauseReasons = setOf(PauseReason.RESTORED_CHECKPOINT),
            pauseReason = PauseReason.RESTORED_CHECKPOINT,
            pausedFromPhase = resumedTargetPhase
        )
        _state.value = next
        return next
    }

    /**
     * 仅当前步骤的首次有效播放结束事件能触发推进或进入等待；重复/过期 token 直接忽略。
     */
    fun onMediaEnded(token: Long, playedMs: Long = 0L): ActivityRunnerState {
        val current = _state.value
        if (current.phase != ActivityRunnerPhase.PLAYING_AUDIO) return current
        if (token != current.activeStepToken) return current

        val step = current.currentStep ?: return current
        val safePlayed = playedMs.coerceAtLeast(0L)
        val isScreenDemo = step.visualMode == ActivityVisualMode.ACTION_DEMO ||
            step.visualMode == ActivityVisualMode.FULL_SONG
        val newActiveMs = current.activeLessonMs + safePlayed
        val newDemoMs = current.screenDemoMs + if (isScreenDemo) safePlayed else 0L

        if (step.waitAfterSpeechMs > 0L) {
            val updated = current.copy(
                phase = ActivityRunnerPhase.WAITING_RESPONSE,
                activeStepToken = current.activeStepToken + 1L, // 立即作废旧媒体回调 token，杜绝重复 STATE_ENDED
                remainingWaitMs = step.waitAfterSpeechMs,
                totalWaitMs = step.waitAfterSpeechMs,
                waitExtensionsUsed = 0,
                activeLessonMs = newActiveMs,
                screenDemoMs = newDemoMs
            )
            _state.value = updated
            return updated
        }

        return advanceToNextStep(
            current.copy(
                activeLessonMs = newActiveMs,
                screenDemoMs = newDemoMs
            )
        )
    }

    /**
     * 等待留白倒计时推进（仅在 WAITING_RESPONSE 时生效；暂停时完全冻结）。
     */
    fun tickWait(elapsedMs: Long): ActivityRunnerState {
        val current = _state.value
        if (current.phase != ActivityRunnerPhase.WAITING_RESPONSE || elapsedMs <= 0L) return current
        val remaining = (current.remainingWaitMs - elapsedMs).coerceAtLeast(0L)
        val newActiveMs = current.activeLessonMs + elapsedMs
        if (remaining > 0L) {
            val updated = current.copy(
                remainingWaitMs = remaining,
                activeLessonMs = newActiveMs
            )
            _state.value = updated
            return updated
        }
        return advanceToNextStep(
            current.copy(
                remainingWaitMs = 0L,
                activeLessonMs = newActiveMs
            )
        )
    }

    /**
     * 当宝宝在引导语音尚未播完时主动点击互动卡片：
     * 立即作废旧媒体回调 token 并切换进 WAITING_RESPONSE，彻底消除 `player.pause()` 导致的永久死锁。
     */
    fun interruptMediaToWait(minWaitMs: Long = 5500L): ActivityRunnerState {
        val current = _state.value
        if (current.phase != ActivityRunnerPhase.PLAYING_AUDIO) return current
        val step = current.currentStep ?: return current
        val targetWait = maxOf(step.waitAfterSpeechMs, minWaitMs).coerceAtMost(MAX_WAIT_CAP_MS)
        val updated = current.copy(
            phase = ActivityRunnerPhase.WAITING_RESPONSE,
            activeStepToken = current.activeStepToken + 1L,
            remainingWaitMs = targetWait,
            totalWaitMs = targetWait,
            waitExtensionsUsed = 0
        )
        _state.value = updated
        return updated
    }

    /**
     * 互动延长等待（有总次数上限保护，防止宝宝连续点卡导致课程永远无法自然结束）。
     */
    fun extendWait(minRemainingMs: Long, maxExtensions: Int = MAX_WAIT_EXTENSIONS): ActivityRunnerState {
        val current = _state.value
        if (current.phase != ActivityRunnerPhase.WAITING_RESPONSE || minRemainingMs <= 0L) return current
        if (current.waitExtensionsUsed >= maxExtensions) return current
        val nextRemaining = maxOf(current.remainingWaitMs, minRemainingMs).coerceAtMost(MAX_WAIT_CAP_MS)
        if (nextRemaining == current.remainingWaitMs) return current
        val updated = current.copy(
            remainingWaitMs = nextRemaining,
            totalWaitMs = maxOf(current.totalWaitMs, nextRemaining),
            waitExtensionsUsed = current.waitExtensionsUsed + 1
        )
        _state.value = updated
        return updated
    }

    /**
     * 用户/家长在互动页主动点击「玩好啦，下一步」，平滑推进到下一步或结算页。
     */
    fun completeCurrentStep(): ActivityRunnerState = skipCurrentStep()

    fun pause(reason: PauseReason = PauseReason.USER_PAUSE): ActivityRunnerState {
        val current = _state.value
        if (current.phase == ActivityRunnerPhase.PAUSED) {
            // 多重暂停原因叠加：保留全部阻断原因（例如 EYE_REST 弹窗中切后台不会覆盖掉 EYE_REST）
            val merged = current.activePauseReasons + reason
            if (merged == current.activePauseReasons) return current
            val updated = current.copy(activePauseReasons = merged)
            _state.value = updated
            return updated
        }
        if (current.phase != ActivityRunnerPhase.PLAYING_AUDIO &&
            current.phase != ActivityRunnerPhase.WAITING_RESPONSE
        ) {
            return current
        }
        val updated = current.copy(
            phase = ActivityRunnerPhase.PAUSED,
            activeStepToken = current.activeStepToken + 1L, // 暂停瞬间使迟到回调失效
            activePauseReasons = setOf(reason),
            pauseReason = reason,
            pausedFromPhase = current.phase
        )
        _state.value = updated
        return updated
    }

    /**
     * 解除单个阻断原因（如护眼弹窗结束），但不自动抢播；全部解除后仍须由家长显式 resume() 继续。
     */
    fun releasePauseReason(reason: PauseReason): ActivityRunnerState {
        val current = _state.value
        if (current.phase != ActivityRunnerPhase.PAUSED) return current
        val remaining = current.activePauseReasons - reason
        if (remaining == current.activePauseReasons) return current
        val updated = current.copy(
            activePauseReasons = remaining,
            pauseReason = remaining.firstOrNull()
        )
        _state.value = updated
        return updated
    }

    /**
     * 家长主动继续：
     * - 若仍存在外部阻断（如 EYE_REST 未解除），拒绝抢播；
     * - 若在等待期间暂停且仍有剩余等待，继续剩余等待；
     * - 若在播音期间暂停，从当前完整口令或自然乐句起点重新播放。
     */
    fun resume(): ActivityRunnerState {
        val current = _state.value
        if (current.phase != ActivityRunnerPhase.PAUSED) return current
        if (PauseReason.EYE_REST in current.activePauseReasons) return current
        val step = current.currentStep ?: return current
        val targetPhase = if (current.pausedFromPhase == ActivityRunnerPhase.WAITING_RESPONSE && current.remainingWaitMs > 0L) {
            ActivityRunnerPhase.WAITING_RESPONSE
        } else {
            initialPhaseForStep(step)
        }
        val updated = current.copy(
            phase = targetPhase,
            activeStepToken = current.activeStepToken + 1L,
            activePauseReasons = emptySet(),
            pauseReason = null,
            pausedFromPhase = null
        )
        _state.value = updated
        return updated
    }

    /**
     * 重听本轮：只重复当前步骤，递增 token 丢弃旧回调。
     */
    fun replayCurrentStep(): ActivityRunnerState {
        val current = _state.value
        if (current.phase == ActivityRunnerPhase.IDLE || current.phase == ActivityRunnerPhase.COMPLETED) {
            return current
        }
        val step = current.currentStep ?: return current
        val phase = initialPhaseForStep(step)
        val updated = current.copy(
            phase = phase,
            activeStepToken = current.activeStepToken + 1L,
            remainingWaitMs = if (phase == ActivityRunnerPhase.WAITING_RESPONSE) step.waitAfterSpeechMs else 0L,
            totalWaitMs = if (phase == ActivityRunnerPhase.WAITING_RESPONSE) step.waitAfterSpeechMs else 0L,
            waitExtensionsUsed = 0,
            activePauseReasons = emptySet(),
            pauseReason = null,
            pausedFromPhase = null,
            errorMessage = null
        )
        _state.value = updated
        return updated
    }

    /**
     * 跳过本步：递增 token 丢弃旧回调，直接进入下一步（不标记掌握）。
     */
    fun skipCurrentStep(): ActivityRunnerState {
        val current = _state.value
        if (current.phase == ActivityRunnerPhase.IDLE || current.phase == ActivityRunnerPhase.COMPLETED) {
            return current
        }
        return advanceToNextStep(
            current.copy(
                pauseReason = null,
                pausedFromPhase = null,
                errorMessage = null
            )
        )
    }

    /**
     * 缺音或解码失败：进入 ERROR，绝不当作成功完成。
     */
    fun onMediaError(token: Long, message: String): ActivityRunnerState {
        val current = _state.value
        if (current.phase != ActivityRunnerPhase.PLAYING_AUDIO || token != current.activeStepToken) {
            return current
        }
        val updated = current.copy(
            phase = ActivityRunnerPhase.ERROR,
            activeStepToken = current.activeStepToken + 1L,
            errorMessage = message
        )
        _state.value = updated
        return updated
    }

    fun retryFromError(): ActivityRunnerState {
        val current = _state.value
        if (current.phase != ActivityRunnerPhase.ERROR) return current
        return replayCurrentStep()
    }

    fun toCheckpoint(nowMs: Long = System.currentTimeMillis()): ActivityCheckpoint? {
        val current = _state.value
        val lesson = current.lesson ?: return null
        if (current.phase == ActivityRunnerPhase.IDLE || current.phase == ActivityRunnerPhase.COMPLETED) {
            return null
        }
        return ActivityCheckpoint(
            sessionId = current.sessionId,
            subjectId = lesson.subjectId,
            activityUnitId = lesson.activityUnitId,
            contentVersion = lesson.contentVersion,
            isShort = current.isShort,
            currentStepIndex = current.currentStepIndex,
            remainingWaitMs = current.remainingWaitMs,
            updatedAtMs = nowMs
        )
    }

    private fun advanceToNextStep(current: ActivityRunnerState): ActivityRunnerState {
        val nextIndex = current.currentStepIndex + 1
        if (nextIndex >= current.steps.size) {
            val finished = current.copy(
                phase = ActivityRunnerPhase.COMPLETED,
                activeStepToken = current.activeStepToken + 1L,
                remainingWaitMs = 0L,
                pauseReason = null,
                pausedFromPhase = null
            )
            _state.value = finished
            return finished
        }
        val nextStep = current.steps[nextIndex]
        val nextPhase = initialPhaseForStep(nextStep)
        val updated = current.copy(
            currentStepIndex = nextIndex,
            phase = nextPhase,
            activeStepToken = current.activeStepToken + 1L,
            remainingWaitMs = if (nextPhase == ActivityRunnerPhase.WAITING_RESPONSE) nextStep.waitAfterSpeechMs else 0L,
            totalWaitMs = if (nextPhase == ActivityRunnerPhase.WAITING_RESPONSE) nextStep.waitAfterSpeechMs else 0L,
            waitExtensionsUsed = 0,
            activePauseReasons = emptySet(),
            pauseReason = null,
            pausedFromPhase = null,
            errorMessage = null
        )
        _state.value = updated
        return updated
    }

    private fun initialPhaseForStep(step: ActivityStepSpec): ActivityRunnerPhase {
        val hasAudio = !step.voiceId.isNullOrBlank() || !step.mediaAssetPath.isNullOrBlank()
        return if (hasAudio) ActivityRunnerPhase.PLAYING_AUDIO else ActivityRunnerPhase.WAITING_RESPONSE
    }

    companion object {
        const val MAX_WAIT_EXTENSIONS = 3
        const val MAX_WAIT_CAP_MS = 18_000L
    }
}
