package com.example.myapp.farm

import com.example.myapp.activity.PauseReason

enum class FarmCourseId(
    val unitId: String,
    val title: String,
    val emoji: String,
    val badgeId: String,
    val badgeTitle: String
) {
    DUCK_HIDE_SEEK("farm_duck_hide_seek", "小鸭子藏在哪儿", "🦆", "sticker_pilot_016", "🦆 找小鸭奖章"),
    PIG_HIDE_SEEK("farm_pig_hide_seek", "小猪躲猫猫", "🐷", "sticker_pilot_016_pig", "🐷 找小猪奖章"),
    BOWL_SHARE("farm_bowl_share", "农场开饭 · 分小碗", "🥣", "sticker_pilot_016_bowl", "🥣 分小碗奖章"),
    TEACHER_BOARD("farm_teacher_board", "宝宝当小老师", "🌟", "sticker_pilot_016", "🌟 农场小老师")
}

enum class FarmStageMode {
    OPEN_HIDE,      // A1: 草丛晃动开场
    INTRO_MEET,     // A2: 动物探头初识 + 动作示范
    FIND_IN_BUSH,   // A3: 两丛一样的草丛听英语找朋友（无答案暗示）
    WADDLE_WALK,    // A4: 摇摆走路动作模仿
    POND_HOME,      // A5: 纯故事收尾（扑通游回池塘，零提星/零提保存）
    BOWL_SHARE,     // G02: 两只动物 + 三个空碗（一一对应，不显示阿拉伯数字 2/3）
    TEACHER_BOARD   // B: 自由点动物当小老师（常驻「玩好啦 ✓」）
}

data class FarmStepSpec(
    val stepId: String,
    val mode: FarmStageMode,
    val targetAnimal: String,         // "duck" | "pig"
    val targetId: String,             // "english_tpr:duck" | "cognition:one_to_one"
    val displayTitle: String,
    val caregiverHint: String,
    val voiceId: String,
    val followUpVoiceId: String? = null,
    val waitAfterMs: Long = 0L,
    val isSameSessionAfterDemo: Boolean = false
)

enum class FarmOutcome {
    INDEPENDENT,
    PROMPTED,
    TRY_AGAIN,
    NOT_OBSERVED,
    UNKNOWN
}

data class FarmObservationRecord(
    val targetId: String,
    val domain: String,               // "english" | "cognition"
    val task: String,
    val instructionLanguage: String,  // "en" | "zh"
    val sameSessionDemoShown: Boolean,
    val outcome: FarmOutcome,
    val recordedAtMs: Long
)

data class FarmSessionState(
    val courseId: FarmCourseId = FarmCourseId.DUCK_HIDE_SEEK,
    val steps: List<FarmStepSpec> = emptyList(),
    val stepIndex: Int = 0,
    val activeToken: Long = 1L,
    val isPlayingPrompt: Boolean = false,
    val waitingRemainingMs: Long = 0L,
    val waitingTotalMs: Long = 0L,
    val targetOnLeft: Boolean = true,
    val revealState: String = "HIDDEN", // HIDDEN | WRONG_POP | FOUND | TIMEOUT_REVEAL
    val assignedBowlCount: Int = 0,
    val duckHasBowl: Boolean = false,
    val pigHasBowl: Boolean = false,
    val activePauseReasons: Set<PauseReason> = emptySet(),
    val isCompleted: Boolean = false,
    val settlementStatus: String = "IDLE", // IDLE | SAVING | SAVED | FAILED
    val earlyExit: Boolean = false,
    val firstAttemptResult: String? = null, // null | "CORRECT" | "WRONG" | "TIMEOUT"
    val lastObservation: FarmObservationRecord? = null
) {
    val currentStep: FarmStepSpec? get() = steps.getOrNull(stepIndex)
    val isPaused: Boolean get() = activePauseReasons.isNotEmpty()
    val progressFraction: Float
        get() = if (steps.isEmpty()) 0f else ((stepIndex + 1).toFloat() / steps.size).coerceIn(0f, 1f)
}

object FarmCourseCatalog {
    fun stepsFor(courseId: FarmCourseId, isReplay: Boolean = false): List<FarmStepSpec> = when (courseId) {
        FarmCourseId.DUCK_HIDE_SEEK -> buildList {
            if (!isReplay) {
                add(
                    FarmStepSpec(
                        stepId = "duck_a1_open",
                        mode = FarmStageMode.OPEN_HIDE,
                        targetAnimal = "duck",
                        targetId = "english_tpr:duck",
                        displayTitle = "小鸭子藏在哪儿？",
                        caregiverHint = "手机放稳，陪宝宝一起看晃动的小草丛",
                        voiceId = "farm_a1_open_zh",
                        waitAfterMs = 1000L
                    )
                )
            }
            add(
                FarmStepSpec(
                    stepId = "duck_a2_meet",
                    mode = FarmStageMode.INTRO_MEET,
                    targetAnimal = "duck",
                    targetId = "english_tpr:duck",
                    displayTitle = "Duck! · 小鸭子",
                    caregiverHint = "两手合拢当鸭嘴开合，点小鸭它会跳哦",
                    voiceId = "farm_a2_meet_zh",
                    followUpVoiceId = "c_016_duck_en_cue",
                    waitAfterMs = 3500L
                )
            )
            add(
                FarmStepSpec(
                    stepId = "duck_a3_find",
                    mode = FarmStageMode.FIND_IN_BUSH,
                    targetAnimal = "duck",
                    targetId = "english_tpr:duck",
                    displayTitle = "Find the duck!",
                    caregiverHint = "听完英语先停 2 秒，让宝宝自己指或戳草丛",
                    voiceId = "farm_a3_find_en",
                    waitAfterMs = 5000L,
                    isSameSessionAfterDemo = true
                )
            )
            add(
                FarmStepSpec(
                    stepId = "duck_a4_walk",
                    mode = FarmStageMode.WADDLE_WALK,
                    targetAnimal = "duck",
                    targetId = "english_tpr:duck",
                    displayTitle = "Walk like a duck!",
                    caregiverHint = "和宝宝原地摇摇摆摆走两步（坐着晃身体也行）",
                    voiceId = "farm_a4_walk_en",
                    followUpVoiceId = "farm_a4_walk_zh",
                    waitAfterMs = 4500L
                )
            )
            add(
                FarmStepSpec(
                    stepId = "duck_a5_pond",
                    mode = FarmStageMode.POND_HOME,
                    targetAnimal = "duck",
                    targetId = "english_tpr:duck",
                    displayTitle = "小鸭子游回池塘啦",
                    caregiverHint = "挥挥小手跟小鸭说拜拜吧",
                    voiceId = "farm_a5_pond_zh",
                    waitAfterMs = 1200L
                )
            )
        }

        FarmCourseId.PIG_HIDE_SEEK -> listOf(
            FarmStepSpec(
                stepId = "pig_open",
                mode = FarmStageMode.OPEN_HIDE,
                targetAnimal = "pig",
                targetId = "english_tpr:pig",
                displayTitle = "小猪躲猫猫",
                caregiverHint = "先听一听，猜猜粉粉的小猪躲在哪边",
                voiceId = "farm_pig_open_zh",
                waitAfterMs = 1000L
            ),
            FarmStepSpec(
                stepId = "pig_meet",
                mode = FarmStageMode.INTRO_MEET,
                targetAnimal = "pig",
                targetId = "english_tpr:pig",
                displayTitle = "Pig! · 小猪",
                caregiverHint = "用手指轻轻顶起鼻尖，学可爱的小猪哼哼",
                voiceId = "c_016_pig_zh_demo",
                followUpVoiceId = "c_016_pig_en_cue",
                waitAfterMs = 3500L
            ),
            FarmStepSpec(
                stepId = "pig_find",
                mode = FarmStageMode.FIND_IN_BUSH,
                targetAnimal = "pig",
                targetId = "english_tpr:pig",
                displayTitle = "Find the pig!",
                caregiverHint = "等宝宝自己找小猪，找到就抱一抱",
                voiceId = "farm_pig_find_en",
                waitAfterMs = 5000L,
                isSameSessionAfterDemo = true
            ),
            FarmStepSpec(
                stepId = "pig_walk",
                mode = FarmStageMode.WADDLE_WALK,
                targetAnimal = "pig",
                targetId = "english_tpr:pig",
                displayTitle = "Wiggle like a pig!",
                caregiverHint = "扭一扭屁股学小猪快乐散步",
                voiceId = "farm_pig_walk_en",
                waitAfterMs = 4500L
            ),
            FarmStepSpec(
                stepId = "pig_home",
                mode = FarmStageMode.POND_HOME,
                targetAnimal = "pig",
                targetId = "english_tpr:pig",
                displayTitle = "小猪开心挥手啦",
                caregiverHint = "和宝宝击掌说拜拜",
                voiceId = "common_goodbye_saved",
                waitAfterMs = 800L
            )
        )

        FarmCourseId.BOWL_SHARE -> listOf(
            FarmStepSpec(
                stepId = "bowl_intro",
                mode = FarmStageMode.BOWL_SHARE,
                targetAnimal = "duck",
                targetId = "cognition:one_to_one",
                displayTitle = "农场开饭 · 分小碗",
                caregiverHint = "点或拖木碗送到动物面前，留着多余的空碗",
                voiceId = "farm_bowl_intro_zh",
                waitAfterMs = 0L
            ),
            FarmStepSpec(
                stepId = "bowl_done",
                mode = FarmStageMode.POND_HOME,
                targetAnimal = "duck",
                targetId = "cognition:one_to_one",
                displayTitle = "每个朋友都有一个碗！",
                caregiverHint = "家里也能拿两个玩偶和三个真碗试一试",
                voiceId = "farm_bowl_done_zh",
                waitAfterMs = 900L
            )
        )

        FarmCourseId.TEACHER_BOARD -> listOf(
            FarmStepSpec(
                stepId = "teacher_play",
                mode = FarmStageMode.TEACHER_BOARD,
                targetAnimal = "duck",
                targetId = "english_tpr:duck",
                displayTitle = "宝宝当农场小老师！",
                caregiverHint = "宝宝点哪只，大人就夸张学那只走路和叫声",
                voiceId = "farm_b_teacher_zh",
                waitAfterMs = 0L
            )
        )
    }
}

/**
 * 纯 Kotlin 农场剧场状态机：
 * - 多重暂停原因集合（EYE_REST 叠加 BACKGROUND 不丢失）；
 * - Token 守卫防止迟到/重复回调推进；
 * - 早点击不会掐断语音引发死锁；
 * - 显式确认磁盘提交成功后才把 settlementStatus 置为 SAVED（无虚报发星）。
 */
class FarmSessionController(
    private val initialRandomLeft: Boolean = true
) {
    var state: FarmSessionState = FarmSessionState()
        private set

    fun startCourse(
        courseId: FarmCourseId,
        isReplay: Boolean = false,
        targetOnLeft: Boolean = initialRandomLeft
    ): FarmSessionState {
        val steps = FarmCourseCatalog.stepsFor(courseId, isReplay = isReplay)
        state = FarmSessionState(
            courseId = courseId,
            steps = steps,
            stepIndex = 0,
            activeToken = state.activeToken + 1L,
            isPlayingPrompt = steps.firstOrNull()?.voiceId?.isNotBlank() == true,
            targetOnLeft = targetOnLeft,
            revealState = "HIDDEN"
        )
        return state
    }

    fun onPromptEnded(token: Long): FarmSessionState {
        if (state.isPaused || state.isCompleted) return state
        if (token != state.activeToken) return state
        val step = state.currentStep ?: return state
        if (step.waitAfterMs > 0L) {
            state = state.copy(
                activeToken = state.activeToken + 1L,
                isPlayingPrompt = false,
                waitingRemainingMs = step.waitAfterMs,
                waitingTotalMs = step.waitAfterMs
            )
            return state
        }
        if (step.mode == FarmStageMode.BOWL_SHARE || step.mode == FarmStageMode.TEACHER_BOARD) {
            state = state.copy(activeToken = state.activeToken + 1L, isPlayingPrompt = false)
            return state
        }
        return advanceToNextStep()
    }

    fun tickWait(elapsedMs: Long): FarmSessionState {
        if (state.isPaused || state.isCompleted || state.isPlayingPrompt || elapsedMs <= 0L) return state
        if (state.waitingTotalMs <= 0L) return state
        val rem = (state.waitingRemainingMs - elapsedMs).coerceAtLeast(0L)
        if (rem > 0L) {
            state = state.copy(waitingRemainingMs = rem)
            return state
        }
        val step = state.currentStep ?: return state
        if (step.mode == FarmStageMode.FIND_IN_BUSH && state.revealState == "HIDDEN") {
            state = state.copy(
                waitingRemainingMs = 0L,
                waitingTotalMs = 0L,
                revealState = "TIMEOUT_REVEAL",
                firstAttemptResult = state.firstAttemptResult ?: "TIMEOUT"
            )
            return state
        }
        return advanceToNextStep()
    }

    /**
     * 找动物草丛点击：
     * - 引导语音仍在播报时抢点：仅标记为提示前误触，不截断主轨、不计独立成功、不死锁；
     * - 语音结束后点击：记录首次选择结果，答对触发开心揭晓，答错温和歪头。
     */
    fun onBushTapped(tappedLeft: Boolean): String {
        val step = state.currentStep ?: return "IGNORED"
        if (step.mode != FarmStageMode.FIND_IN_BUSH || state.isPaused) return "IGNORED"
        if (state.isPlayingPrompt) return "EARLY_TAP"
        if (state.revealState == "FOUND" || state.revealState == "TIMEOUT_REVEAL") return "ALREADY_FOUND"

        val isCorrect = tappedLeft == state.targetOnLeft
        val firstRes = state.firstAttemptResult ?: if (isCorrect) "CORRECT" else "WRONG"
        state = state.copy(
            revealState = if (isCorrect) "FOUND" else "WRONG_POP",
            firstAttemptResult = firstRes,
            waitingRemainingMs = if (isCorrect) 1800L else maxOf(state.waitingRemainingMs, 3000L),
            waitingTotalMs = if (isCorrect) 1800L else maxOf(state.waitingTotalMs, 3000L)
        )
        return if (isCorrect) "CORRECT" else "WRONG"
    }

    /**
     * 农场开饭一一对应分碗：仅记录主动分配给某只动物的行为，第三只碗留空即自然完成！
     */
    fun assignBowlTo(animal: String): Boolean {
        val step = state.currentStep ?: return false
        if (step.mode != FarmStageMode.BOWL_SHARE || state.isPaused) return false
        val already = if (animal == "duck") state.duckHasBowl else state.pigHasBowl
        if (already) return false
        val duck = if (animal == "duck") true else state.duckHasBowl
        val pig = if (animal == "pig") true else state.pigHasBowl
        val count = (if (duck) 1 else 0) + (if (pig) 1 else 0)
        state = state.copy(
            duckHasBowl = duck,
            pigHasBowl = pig,
            assignedBowlCount = count
        )
        return duck && pig
    }

    fun pause(reason: PauseReason): FarmSessionState {
        if (state.isCompleted) return state
        state = state.copy(
            activeToken = state.activeToken + 1L,
            activePauseReasons = state.activePauseReasons + reason
        )
        return state
    }

    fun releasePause(reason: PauseReason): FarmSessionState {
        state = state.copy(activePauseReasons = state.activePauseReasons - reason)
        return state
    }

    fun resume(): FarmSessionState {
        if (!state.isPaused) return state
        if (PauseReason.EYE_REST in state.activePauseReasons) return state
        state = state.copy(
            activeToken = state.activeToken + 1L,
            activePauseReasons = emptySet(),
            isPlayingPrompt = state.waitingTotalMs <= 0L && (state.currentStep?.voiceId?.isNotBlank() == true)
        )
        return state
    }

    fun advanceToNextStep(): FarmSessionState {
        val next = state.stepIndex + 1
        if (next >= state.steps.size) {
            state = state.copy(
                activeToken = state.activeToken + 1L,
                isPlayingPrompt = false,
                waitingRemainingMs = 0L,
                waitingTotalMs = 0L,
                isCompleted = true,
                settlementStatus = if (state.earlyExit) "SAVED" else "SAVING"
            )
            return state
        }
        val nextStep = state.steps[next]
        state = state.copy(
            stepIndex = next,
            activeToken = state.activeToken + 1L,
            isPlayingPrompt = nextStep.voiceId.isNotBlank(),
            waitingRemainingMs = 0L,
            waitingTotalMs = 0L,
            revealState = "HIDDEN",
            assignedBowlCount = 0,
            duckHasBowl = false,
            pigHasBowl = false
        )
        return state
    }

    fun exitEarly(): FarmSessionState {
        state = state.copy(
            activeToken = state.activeToken + 1L,
            isPlayingPrompt = false,
            waitingRemainingMs = 0L,
            waitingTotalMs = 0L,
            activePauseReasons = emptySet(),
            earlyExit = true,
            isCompleted = true,
            settlementStatus = "SAVED"
        )
        return state
    }

    fun markSettlementResult(success: Boolean): FarmSessionState {
        state = state.copy(settlementStatus = if (success) "SAVED" else "FAILED")
        return state
    }

    fun recordObservation(outcome: FarmOutcome, nowMs: Long = System.currentTimeMillis()): FarmSessionState {
        val step = state.steps.firstOrNull {
            it.mode == FarmStageMode.FIND_IN_BUSH || it.mode == FarmStageMode.BOWL_SHARE
        } ?: state.currentStep ?: return state
        val isCognition = step.targetId.startsWith("cognition:")
        val obs = FarmObservationRecord(
            targetId = step.targetId,
            domain = if (isCognition) "cognition" else "english",
            task = step.mode.name,
            instructionLanguage = if (isCognition) "zh" else "en",
            sameSessionDemoShown = step.isSameSessionAfterDemo,
            outcome = outcome,
            recordedAtMs = nowMs
        )
        state = state.copy(lastObservation = obs)
        return state
    }
}
