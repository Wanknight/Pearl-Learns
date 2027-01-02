package com.example.myapp.farm

import com.example.myapp.activity.ActivitySpecParser
import com.example.myapp.activity.PauseReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FarmCourseTest {

    private fun resolveAssetsRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val moduleRoot = if (File(cwd, "src/main/assets").exists()) cwd else File(cwd, "app")
        return File(moduleRoot, "src/main/assets")
    }

    @Test
    fun allFarmSpritesAndVoiceIds_existInAssetsAndManifest() {
        val assetsRoot = resolveAssetsRoot()
        val requiredSprites = listOf(
            "farm_bg_meadow",
            "prop_bush_front",
            "prop_barn_front",
            "char_duck_idle",
            "char_duck_happy",
            "char_pig_idle",
            "char_pig_happy",
            "char_cow_idle",
            "char_cow_happy",
            "char_horse_idle",
            "char_horse_happy",
            "char_sheep_idle",
            "char_sheep_happy",
            "char_rooster_idle",
            "char_rooster_happy",
            "prop_wood_bowl",
            "prop_pond"
        )
        requiredSprites.forEach { id ->
            val file = File(assetsRoot, "sprites/farm/$id.webp")
            assertTrue("Missing sprite ${file.absolutePath}", file.exists() && file.length() > 1000L)
        }

        val manifest = ActivitySpecParser.parseVoiceManifest(
            File(assetsRoot, "voices/voice_manifest.json").readText(Charsets.UTF_8)
        )
        val allVoices = farmAnimals.flatMap { listOf(it.wordVoice, it.demoVoice) } +
            FarmCourseId.entries.flatMap { id ->
                FarmCourseCatalog.stepsFor(id).flatMap { listOfNotNull(it.voiceId, it.followUpVoiceId) }
            }
        allVoices.distinct().forEach { id ->
            val entry = requireNotNull(manifest.find(id)) { id }
            assertTrue(id, File(assetsRoot, entry.assetPath).length() > 1000L)
            assertTrue(id, entry.durationMs > 250)
        }
        FarmCourseId.entries.forEach { courseId ->
            val steps = FarmCourseCatalog.stepsFor(courseId)
            assertTrue("Course $courseId must have steps", steps.isNotEmpty())
            steps.forEach { step ->
                assertTrue(
                    "Course $courseId/${step.stepId} references missing voiceId ${step.voiceId}",
                    manifest.find(step.voiceId) != null
                )
                step.followUpVoiceId?.let { follow ->
                    assertTrue(
                        "Course $courseId/${step.stepId} references missing followUpVoiceId $follow",
                        manifest.find(follow) != null
                    )
                }
            }
        }
    }

    @Test
    fun farmSession_handlesEarlyTapMultiPauseTimeoutAndSameSessionDemoFlag() {
        val controller = FarmSessionController(initialRandomLeft = true)
        controller.startCourse(FarmCourseId.DUCK_HIDE_SEEK, isReplay = true, targetOnLeft = true)
        // Replay skips A1 -> starts at A2 (INTRO_MEET)
        assertEquals(FarmStageMode.INTRO_MEET, controller.state.currentStep?.mode)
        val tok = controller.state.activeToken
        controller.onPromptEnded(tok)
        controller.advanceToNextStep()
        assertEquals(FarmStageMode.FIND_IN_BUSH, controller.state.currentStep?.mode)

        // Early tap during prompt does NOT record attempt or deadlock
        assertEquals("EARLY_TAP", controller.onBushTapped(true))
        assertEquals(null, controller.state.firstAttemptResult)

        // Multi-pause stacking: EYE_REST + BACKGROUND -> releasing BACKGROUND keeps EYE_REST active
        controller.pause(PauseReason.EYE_REST)
        controller.pause(PauseReason.BACKGROUND)
        controller.releasePause(PauseReason.BACKGROUND)
        assertTrue(controller.state.isPaused)
        controller.resume()
        assertTrue("Must NOT resume while EYE_REST is still active", controller.state.isPaused)
        controller.releasePause(PauseReason.EYE_REST)
        controller.resume()
        assertFalse(controller.state.isPaused)

        // Finish prompt -> enter waiting -> tap correct bush -> mark observation keeps sameSessionDemoShown=true
        controller.onPromptEnded(controller.state.activeToken)
        assertEquals("CORRECT", controller.onBushTapped(true))
        assertEquals("FOUND", controller.state.revealState)
        controller.recordObservation(FarmOutcome.INDEPENDENT)
        assertTrue(controller.state.lastObservation?.sameSessionDemoShown == true)
        assertEquals("english", controller.state.lastObservation?.domain)

        // Settlement must stay non-SAVED until markSettlementResult(true) is explicitly confirmed
        controller.advanceToNextStep() // WADDLE_WALK
        controller.advanceToNextStep() // POND_HOME
        controller.advanceToNextStep() // complete
        assertTrue(controller.state.isCompleted)
        assertEquals("SAVING", controller.state.settlementStatus)
        controller.markSettlementResult(false)
        assertEquals("FAILED", controller.state.settlementStatus)
        controller.markSettlementResult(true)
        assertEquals("SAVED", controller.state.settlementStatus)
    }

    @Test
    fun allCoursesHaveNaturalEnds_withNoTapsOutsideManualGames() {
        assertEquals(16, FarmCourseId.entries.size)
        assertEquals(16, FarmCourseId.entries.map { it.badgeId }.toSet().size)
        FarmWeek.entries.forEach { week ->
            assertEquals("Week $week must have 4 lessons", 4, FarmCourseId.entries.count { it.week == week })
        }
        val allPropsUsed = FarmCourseId.entries.flatMap { FarmCourseCatalog.stepsFor(it).map { s -> s.propType } }.toSet()
        assertTrue(allPropsUsed.contains(FarmPropType.BUSH))
        assertTrue(allPropsUsed.contains(FarmPropType.BARN))
        val teacherAnimals = FarmCourseCatalog.stepsFor(FarmCourseId.TEACHER_BOARD).single().boardAnimals
        assertEquals(setOf("duck", "pig", "cow", "horse", "sheep", "rooster"), teacherAnimals.toSet())
        FarmCourseId.entries.forEach { id ->
            val game = FarmSessionController()
            game.startCourse(id)
            var budget = 80
            while (!game.state.isCompleted && budget-- > 0) {
                val current = game.state
                when {
                    current.isPlayingPrompt -> game.onPromptEnded(current.activeToken)
                    current.waitingTotalMs > 0 -> game.tickWait(current.waitingRemainingMs)
                    current.currentStep?.mode == FarmStageMode.BOWL_SHARE -> {
                        game.assignBowlTo("pig", 2)
                        game.assignBowlTo("duck", 0)
                    }
                    current.currentStep?.mode == FarmStageMode.TEACHER_BOARD -> {
                        game.teacherPick("rooster")
                        assertTrue(game.state.readyToFinish)
                        game.advanceToNextStep()
                    }
                    current.currentStep?.mode in listOf(FarmStageMode.TABLE_SETUP, FarmStageMode.TABLE_CHECK) ->
                        game.advanceToNextStep()
                    else -> error("Stalled in $id / ${current.currentStep}")
                }
            }
            assertTrue(id.name, game.state.isCompleted)
            assertEquals("SAVING", game.state.settlementStatus)
            assertTrue(game.state.trials.all { it.outcome == null })
            assertEquals(game.state.steps.count { it.isObservation }, game.state.trials.size)
        }
    }

    @Test
    fun wrongThenTimeout_freezesDuringRest_andNeverReplacesTheFirstChoice() {
        val game = FarmSessionController()
        game.startCourse(FarmCourseId.LISTEN_MIX)
        game.onPromptEnded(game.state.activeToken)
        game.onPromptEnded(game.state.activeToken)
        val before = game.state.activeToken
        repeat(6) { game.onBushTapped(!game.state.targetOnLeft) }
        game.tickWait(9000)
        assertEquals("TIMEOUT_REVEAL", game.state.revealState)
        game.pause(PauseReason.EYE_REST)
        game.tickWait(3000)
        game.releasePause(PauseReason.EYE_REST)
        game.tickWait(3000, before)
        assertEquals("TIMEOUT_REVEAL", game.state.revealState)
        game.tickWait(3000)
        assertEquals("WRONG", game.state.trials.single().firstTap)
        assertEquals(null, game.state.firstAttemptResult)
        game.onPromptEnded(game.state.activeToken)
        game.onBushTapped(game.state.targetOnLeft)
        assertEquals(listOf("WRONG", "CORRECT"), game.state.trials.map { it.firstTap })
    }

    @Test
    fun memoryRevealsSamePositionsThenSwaps_withoutEnglishEvidence() {
        val game = FarmSessionController()
        game.startCourse(FarmCourseId.MEMORY)
        val first = game.state.duckOnLeft
        for (expected in listOf(first, !first)) {
            assertEquals(FarmStageMode.MEMORY_PEEK, game.state.currentStep?.mode)
            assertEquals(expected, game.state.duckOnLeft)
            game.onPromptEnded(game.state.activeToken)
            game.tickWait(3000)
            assertEquals(expected, game.state.duckOnLeft)
            game.onPromptEnded(game.state.activeToken)
            game.onBushTapped(game.state.targetOnLeft)
            game.tickWait(3000)
        }
        assertTrue(game.state.trials.all { it.domain == "cognition" && it.instructionLanguage == "zh" })
    }

    @Test
    fun failedAndLateAudioCannotAdvance_orMintAdditionalTrialsOnRepeat() {
        val game = FarmSessionController()
        val prior = game.startCourse(FarmCourseId.PIG_HIDE_SEEK).activeToken
        game.startCourse(FarmCourseId.BOWL_SHARE)
        game.onPromptEnded(prior)
        assertTrue(game.state.isPlayingPrompt)
        assertFalse(game.assignBowlTo("pig", 2))
        assertTrue(game.state.usedBowls.isEmpty())
        game.failPrompt(game.state.activeToken)
        assertTrue(game.state.error)
        repeat(2) {
            game.replayPrompt()
            game.onPromptEnded(game.state.activeToken)
        }
        game.selectBowl(2)
        game.assignBowlTo("pig")
        game.assignBowlTo("pig", 0)
        game.assignBowlTo("duck", 2)
        assertEquals(setOf(2), game.state.usedBowls)
        assertTrue(game.assignBowlTo("duck", 0))
        assertEquals(setOf(0, 2), game.state.usedBowls)
        assertEquals("REPEATED", game.state.trials.single().firstTap)
    }

    @Test
    fun journalRoundTrip_filtersDemonstratedAndUnobserved_andRecommendsWithoutScoringTaps() {
        val trial = FarmTrial("find", "english_tpr:duck", FarmStageMode.FIND_IN_BUSH, false, "小鸭", "CORRECT")
        val visits = listOf(trial, trial.copy(sameSessionDemoShown = true, outcome = FarmOutcome.INDEPENDENT),
            trial.copy(outcome = FarmOutcome.NOT_OBSERVED), trial.copy(outcome = FarmOutcome.TRY_AGAIN))
            .mapIndexed { i, t -> FarmVisit("v$i", "s", FarmCourseId.LISTEN_MIX, "2026-12-24", true, 20, listOf(t)) }
        val journal = FarmJournal(visits, setOf("cow", "pig"))
        assertEquals(journal, FarmJournal.decode(journal.encode()))
        assertEquals(0 to 1, journal.evidence(trial.targetId, trial.task))
        assertEquals(FarmCourseId.DUCK_HIDE_SEEK, journal.recommend())
        assertEquals(FarmJournal(), FarmJournal.decode("{"))
    }

    @Test
    fun bowlShare_requiresBothAnimalsAndSeparatesCognitionDomain() {
        val controller = FarmSessionController()
        controller.startCourse(FarmCourseId.BOWL_SHARE)
        controller.onPromptEnded(controller.state.activeToken)
        assertFalse(controller.assignBowlTo("duck"))
        assertTrue(controller.assignBowlTo("pig"))
        controller.recordObservation(FarmOutcome.INDEPENDENT)
        assertEquals("cognition", controller.state.lastObservation?.domain)
        assertEquals("cognition:one_to_one", controller.state.lastObservation?.targetId)
    }
}
