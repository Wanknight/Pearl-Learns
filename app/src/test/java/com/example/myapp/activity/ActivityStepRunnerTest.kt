package com.example.myapp.activity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityStepRunnerTest {

    private fun sampleLesson(): ActivityLessonSpec = ActivityLessonSpec(
        schemaVersion = 1,
        subjectId = "english_tpr",
        activityUnitId = "hello_clap_stamp_a1",
        contentVersion = 1,
        sourceUnitId = "S1-W01",
        title = "Hello Hello!",
        postureAndProps = "坐着或站着都能玩",
        estimatedStandardMinutes = 7,
        estimatedShortMinutes = 5,
        targetIds = listOf("english_tpr:clap", "english_tpr:stamp"),
        steps = listOf(
            ActivityStepSpec(
                stepId = "s1_cue",
                stepType = ActivityStepType.SPOKEN_CUE,
                title = "Clap your hands!",
                voiceId = "a_213_clap_en_cue",
                waitAfterSpeechMs = 4000L,
                visualMode = ActivityVisualMode.ACTION_DEMO,
                targetId = "english_tpr:clap"
            ),
            ActivityStepSpec(
                stepId = "s2_role_swap",
                stepType = ActivityStepType.INTERACT_TURN,
                title = "角色互换",
                voiceId = "common_your_turn_teacher",
                waitAfterSpeechMs = 0L,
                visualMode = ActivityVisualMode.ROLE_SWAP,
                includeInShort = false
            ),
            ActivityStepSpec(
                stepId = "s3_closure",
                stepType = ActivityStepType.CLOSURE,
                title = "告别",
                voiceId = "common_goodbye_saved",
                waitAfterSpeechMs = 0L,
                visualMode = ActivityVisualMode.GOODBYE
            )
        )
    )

    @Test
    fun duplicateAndStaleEndedCallbacks_areStrictlyIgnored() {
        val runner = ActivityStepRunner()
        val s0 = runner.start("sess_1", sampleLesson(), isShort = true)
        assertEquals(2, s0.totalSteps) // short omits s2_role_swap
        assertEquals(ActivityRunnerPhase.PLAYING_AUDIO, s0.phase)
        val firstToken = s0.activeStepToken

        // First STATE_ENDED moves into WAITING_RESPONSE (4000ms) and invalidates firstToken
        val s1 = runner.onMediaEnded(firstToken, playedMs = 2500L)
        assertEquals(ActivityRunnerPhase.WAITING_RESPONSE, s1.phase)
        assertEquals(4000L, s1.remainingWaitMs)
        assertNotEquals(firstToken, s1.activeStepToken)

        // Duplicate STATE_ENDED with same firstToken must NOT advance or alter state
        val s1Dup = runner.onMediaEnded(firstToken, playedMs = 2500L)
        assertEquals(s1, s1Dup)

        // Wait ticks down to 0 and auto-advances to s3_closure
        val sWaitMid = runner.tickWait(1500L)
        assertEquals(2500L, sWaitMid.remainingWaitMs)
        val s2 = runner.tickWait(2500L)
        assertEquals(1, s2.currentStepIndex)
        assertEquals("s3_closure", s2.currentStep?.stepId)
        assertEquals(ActivityRunnerPhase.PLAYING_AUDIO, s2.phase)

        // Closure finishes -> COMPLETED
        val done = runner.onMediaEnded(s2.activeStepToken, playedMs = 3000L)
        assertEquals(ActivityRunnerPhase.COMPLETED, done.phase)
        assertTrue(done.activeLessonMs >= 9500L)
    }

    @Test
    fun eyeRestPauseDuringWait_freezesTimerAndDropsLateCallbacks() {
        val runner = ActivityStepRunner()
        val s0 = runner.start("sess_2", sampleLesson(), isShort = false)
        val s1 = runner.onMediaEnded(s0.activeStepToken, playedMs = 2000L)
        val sTicked = runner.tickWait(1200L)
        assertEquals(2800L, sTicked.remainingWaitMs)

        // Eye rest triggers during wait
        val paused = runner.pause(PauseReason.EYE_REST)
        assertEquals(ActivityRunnerPhase.PAUSED, paused.phase)
        assertEquals(PauseReason.EYE_REST, paused.pauseReason)

        // Tick and late callback while paused do nothing
        assertEquals(paused, runner.tickWait(5000L))
        assertEquals(paused, runner.onMediaEnded(s0.activeStepToken, playedMs = 100L))
        assertEquals(2800L, runner.state.value.remainingWaitMs)

        // Cannot resume while EYE_REST blocker is still active
        assertEquals(ActivityRunnerPhase.PAUSED, runner.resume().phase)

        // Release EYE_REST blocker -> explicit resume continues remaining 2800ms wait
        runner.releasePauseReason(PauseReason.EYE_REST)
        val resumed = runner.resume()
        assertEquals(ActivityRunnerPhase.WAITING_RESPONSE, resumed.phase)
        assertEquals(2800L, resumed.remainingWaitMs)
    }

    @Test
    fun replayAndSkip_invalidateOldTokensAndMediaErrorNeverCompletes() {
        val runner = ActivityStepRunner()
        val s0 = runner.start("sess_3", sampleLesson(), isShort = false)
        val oldToken = s0.activeStepToken

        // Replay invalidates oldToken
        val replayed = runner.replayCurrentStep()
        assertEquals(0, replayed.currentStepIndex)
        assertNotEquals(oldToken, replayed.activeStepToken)
        assertEquals(replayed, runner.onMediaEnded(oldToken))

        // Media error moves to ERROR (not COMPLETED), retry recovers
        val err = runner.onMediaError(replayed.activeStepToken, "Audio decode failed")
        assertEquals(ActivityRunnerPhase.ERROR, err.phase)
        val retried = runner.retryFromError()
        assertEquals(ActivityRunnerPhase.PLAYING_AUDIO, retried.phase)

        // Skip advances to step 1 without completing
        val skipped = runner.skipCurrentStep()
        assertEquals(1, skipped.currentStepIndex)
        assertEquals("s2_role_swap", skipped.currentStep?.stepId)
    }

    @Test
    fun checkpointRestore_resumesInPausedStateWithExactRemainingWait() {
        val runner = ActivityStepRunner()
        val lesson = sampleLesson()
        val s0 = runner.start("sess_4", lesson, isShort = false)
        runner.onMediaEnded(s0.activeStepToken, playedMs = 2000L)
        runner.tickWait(1000L)
        val cp = runner.toCheckpoint(nowMs = 12345L)!!
        assertEquals(0, cp.currentStepIndex)
        assertEquals(3000L, cp.remainingWaitMs)

        val freshRunner = ActivityStepRunner()
        val restored = freshRunner.restoreFromCheckpoint(cp, lesson)
        assertEquals(ActivityRunnerPhase.PAUSED, restored.phase)
        assertEquals(PauseReason.RESTORED_CHECKPOINT, restored.pauseReason)
        assertEquals(3000L, restored.remainingWaitMs)

        val resumed = freshRunner.resume()
        assertEquals(ActivityRunnerPhase.WAITING_RESPONSE, resumed.phase)
        assertEquals(3000L, resumed.remainingWaitMs)

        // Interactive tap extends wait without cutting off the child
        val extended = freshRunner.extendWait(5500L)
        assertEquals(5500L, extended.remainingWaitMs)
    }

    @Test
    fun interruptMediaToWait_preventsDeadlockAndCapsExtensions() {
        val runner = ActivityStepRunner()
        val s0 = runner.start("sess_5", sampleLesson(), isShort = false)
        assertEquals(ActivityRunnerPhase.PLAYING_AUDIO, s0.phase)
        val staleToken = s0.activeStepToken

        // Child taps interactive card BEFORE guide audio finishes -> transitions to WAITING_RESPONSE safely
        val waiting = runner.interruptMediaToWait(minWaitMs = 5500L)
        assertEquals(ActivityRunnerPhase.WAITING_RESPONSE, waiting.phase)
        assertEquals(5500L, waiting.remainingWaitMs)
        assertNotEquals(staleToken, waiting.activeStepToken)

        // Late STATE_ENDED from interrupted player is ignored
        assertEquals(waiting, runner.onMediaEnded(staleToken))

        // Extensions are strictly capped at MAX_WAIT_EXTENSIONS so lesson can always finish
        repeat(ActivityStepRunner.MAX_WAIT_EXTENSIONS + 3) {
            runner.tickWait(1000L)
            runner.extendWait(5500L)
        }
        assertEquals(ActivityStepRunner.MAX_WAIT_EXTENSIONS, runner.state.value.waitExtensionsUsed)

        // User can always exit ROLE_SWAP / current step cleanly
        val advanced = runner.completeCurrentStep()
        assertEquals(1, advanced.currentStepIndex)
        assertEquals("s2_role_swap", advanced.currentStep?.stepId)
    }
}
