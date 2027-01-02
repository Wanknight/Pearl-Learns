package com.example.myapp.farm

import com.example.myapp.activity.PauseReason

/** Only this controller advances the stage. Every asynchronous event belongs to one token. */
class FarmSessionController(
    private val initialRandomLeft: Boolean = true,
    restored: FarmSessionState = FarmSessionState()
) {
    var state: FarmSessionState = restored
        private set

    private fun update(next: FarmSessionState): FarmSessionState {
        state = next
        return next
    }

    fun startCourse(
        courseId: FarmCourseId,
        isReplay: Boolean = false,
        targetOnLeft: Boolean = initialRandomLeft,
        demonstrated: Set<String> = emptySet()
    ): FarmSessionState {
        val steps = FarmCourseCatalog.stepsFor(courseId, isReplay).map {
            if (it.targetId in demonstrated && it.targetId.startsWith("english_tpr:"))
                it.copy(isSameSessionAfterDemo = true) else it
        }
        return update(FarmSessionState(
            courseId = courseId, steps = steps, activeToken = state.activeToken + 1,
            isPlayingPrompt = true, initialLeft = targetOnLeft,
            targetOnLeft = targetOnLeft xor steps.first().layoutFlip,
            sessionId = state.sessionId
        ))
    }

    fun failPrompt(token: Long): FarmSessionState {
        if (state.activeToken != token || !state.isPlayingPrompt || state.isCompleted) return state
        return update(state.copy(error = true, activeToken = token + 1))
    }

    fun replayPrompt(): FarmSessionState {
        if (state.isPaused || state.isCompleted || state.revealState in listOf("FOUND", "TIMEOUT_REVEAL")) return state
        return update(state.copy(
            activeToken = state.activeToken + 1, error = false, isPlayingPrompt = true,
            waitingRemainingMs = 0, waitingTotalMs = 0
        ))
    }

    fun onPromptEnded(token: Long): FarmSessionState {
        if (token != state.activeToken || state.isPaused || state.isCompleted ||
            state.error || !state.isPlayingPrompt) return state
        val step = state.currentStep ?: return state
        var trials = state.trials
        if (step.isObservation && trials.none { it.stepId == step.stepId }) {
            trials = trials + FarmTrial(step.stepId, step.targetId, step.mode,
                step.isSameSessionAfterDemo, step.animalName)
        }
        val met = if (step.mode == FarmStageMode.INTRO_MEET || step.mode == FarmStageMode.FIND_IN_BUSH)
            state.metAnimals + step.targetAnimal else state.metAnimals
        update(state.copy(activeToken = token + 1, isPlayingPrompt = false, trials = trials, metAnimals = met,
            waitingRemainingMs = step.waitAfterMs, waitingTotalMs = step.waitAfterMs))
        if (step.waitAfterMs > 0 || step.mode in manualSteps) return state
        return advanceToNextStep()
    }

    fun tickWait(elapsedMs: Long, token: Long = state.activeToken): FarmSessionState {
        if (state.activeToken != token || !state.canInteract || elapsedMs <= 0 || state.waitingTotalMs == 0L) return state
        val rem = (state.waitingRemainingMs - elapsedMs).coerceAtLeast(0L)
        if (rem > 0) return update(state.copy(waitingRemainingMs = rem))
        if (state.currentStep?.isChoice == true && state.revealState in listOf("HIDDEN", "WRONG_POP")) {
            noteTap("TIMEOUT")
            // Reveal is a timed stage too. A cancelled Compose effect cannot strand the lesson.
            return update(state.copy(activeToken = token + 1, revealState = "TIMEOUT_REVEAL",
                waitingRemainingMs = 2600, waitingTotalMs = 2600))
        }
        return advanceToNextStep()
    }

    private fun noteTap(result: String) {
        if (state.firstAttemptResult != null) return
        val stepId = state.currentStep?.stepId
        update(state.copy(firstAttemptResult = result, trials = state.trials.map {
            if (it.stepId == stepId) it.copy(firstTap = result) else it
        }))
    }

    fun onBushTapped(tappedLeft: Boolean): String {
        if (state.currentStep?.isChoice != true || state.isPaused || state.isCompleted) return "IGNORED"
        if (state.isPlayingPrompt) return "EARLY_TAP"
        if (state.revealState in listOf("FOUND", "TIMEOUT_REVEAL")) return "ALREADY_FOUND"
        if (tappedLeft == state.targetOnLeft) {
            noteTap("CORRECT")
            update(state.copy(revealState = "FOUND", waitingRemainingMs = 2200, waitingTotalMs = 2200))
            return "CORRECT"
        }
        noteTap("WRONG")
        update(state.copy(revealState = "WRONG_POP"))
        return "WRONG"
    }

    fun selectBowl(index: Int): FarmSessionState {
        if (state.currentStep?.mode != FarmStageMode.BOWL_SHARE || !state.canInteract ||
            index !in 0..2 || index in state.usedBowls || state.assignedBowlCount == 2) return state
        return update(state.copy(selectedBowl = index))
    }

    fun assignBowlTo(animal: String, index: Int = state.selectedBowl ?: (0..2).first { it !in state.usedBowls }): Boolean {
        if (!state.canInteract || state.currentStep?.mode != FarmStageMode.BOWL_SHARE ||
            animal !in listOf("duck", "pig") || index !in 0..2 || index in state.usedBowls) return false
        if (if (animal == "duck") state.duckHasBowl else state.pigHasBowl) {
            noteTap("REPEATED")
            return false
        }
        val used = state.usedBowls + index
        if (used.size == 2) noteTap("PAIRED")
        update(state.copy(duckHasBowl = state.duckHasBowl || animal == "duck",
            pigHasBowl = state.pigHasBowl || animal == "pig", assignedBowlCount = used.size,
            selectedBowl = null, usedBowls = used))
        // The manual board has no running timer. Arm a new one when the last bowl lands.
        if (used.size == 2) update(state.copy(activeToken = state.activeToken + 1,
            waitingRemainingMs = 1700, waitingTotalMs = 1700))
        return used.size == 2
    }

    fun teacherPick(animal: String): FarmSessionState {
        val step = state.currentStep ?: return state
        if (state.isPaused || state.isCompleted || state.error || step.mode != FarmStageMode.TEACHER_BOARD ||
            animal !in step.boardAnimals) return state
        if (state.isPlayingPrompt) return update(state.copy(pendingTeacherPick = animal))
        return update(state.copy(teacherPicks = state.teacherPicks + animal,
            pendingTeacherPick = null, metAnimals = state.metAnimals + animal))
    }

    fun pause(reason: PauseReason): FarmSessionState {
        if (state.isCompleted || reason in state.activePauseReasons) return state
        return update(state.copy(activeToken = state.activeToken + 1,
            activePauseReasons = state.activePauseReasons + reason))
    }

    fun releasePause(reason: PauseReason): FarmSessionState =
        update(state.copy(activePauseReasons = state.activePauseReasons - reason))

    fun resume(): FarmSessionState {
        if (!state.isPaused || PauseReason.EYE_REST in state.activePauseReasons ||
            PauseReason.BACKGROUND in state.activePauseReasons) return state
        return update(state.copy(activeToken = state.activeToken + 1, activePauseReasons = emptySet()))
    }

    fun advanceToNextStep(): FarmSessionState {
        if (state.isPaused || state.isCompleted || state.error) return state
        val next = state.stepIndex + 1
        val step = state.steps.getOrNull(next) ?: return finish(false)
        return update(state.copy(
            stepIndex = next, activeToken = state.activeToken + 1, isPlayingPrompt = true,
            waitingRemainingMs = 0, waitingTotalMs = 0, revealState = "HIDDEN",
            firstAttemptResult = null, targetOnLeft = state.initialLeft xor step.layoutFlip
        ))
    }

    private fun finish(early: Boolean) = update(state.copy(
        activeToken = state.activeToken + 1, isPlayingPrompt = false, waitingRemainingMs = 0,
        waitingTotalMs = 0, activePauseReasons = emptySet(), isCompleted = true, error = false,
        earlyExit = early, settlementStatus = if (early && state.trials.isEmpty() && state.metAnimals.isEmpty()) "SKIPPED" else "SAVING"
    ))

    fun exitEarly(): FarmSessionState = if (state.isCompleted) state else finish(true)

    fun retrySave() = update(state.copy(settlementStatus = "SAVING"))

    fun countSecond() = if (state.isCompleted || state.isPaused || state.error) state
        else update(state.copy(elapsedMs = state.elapsedMs + 1000))

    fun markSettlementResult(success: Boolean): FarmSessionState =
        update(state.copy(settlementStatus = if (success) "SAVED" else "FAILED"))

    fun recordObservation(outcome: FarmOutcome): FarmSessionState {
        val id = state.trials.lastOrNull()?.stepId ?: return state
        return update(state.copy(trials = state.trials.map {
            if (it.stepId == id) it.copy(outcome = outcome) else it
        }))
    }

    companion object {
        private val manualSteps = setOf(FarmStageMode.BOWL_SHARE, FarmStageMode.TABLE_SETUP,
            FarmStageMode.TABLE_CHECK, FarmStageMode.TEACHER_BOARD)
    }
}
