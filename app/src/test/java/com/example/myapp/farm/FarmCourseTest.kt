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
            "char_dog_idle",
            "char_cat_idle",
            "char_frog_idle",
            "prop_wood_bowl",
            "prop_pond"
        )
        requiredSprites.forEach { id ->
            val file = File(assetsRoot, "sprites/farm/$id.webp")
            assertTrue("Missing sprite ${file.absolutePath}", file.exists() && file.length() > 1000L)
        }
        farmAnimals.forEach { animal ->
            val sfx = File(assetsRoot, "sfx/animals/${animal.id}.mp3")
            assertTrue("Missing real SFX ${sfx.absolutePath}", sfx.exists() && sfx.length() > 5000L)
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
        assertEquals(21, FarmCourseId.entries.size)
        assertEquals(21, FarmCourseId.entries.map { it.badgeId }.toSet().size)
        assertEquals(9, farmAnimals.size)
        assertEquals(FarmHabitat.entries.toSet(), farmAnimals.map { it.habitat }.toSet())
        assertEquals(4, FarmCourseId.entries.count { it.week == FarmWeek.W1 })
        assertEquals(4, FarmCourseId.entries.count { it.week == FarmWeek.W2 })
        assertEquals(4, FarmCourseId.entries.count { it.week == FarmWeek.W3 })
        assertEquals(5, FarmCourseId.entries.count { it.week == FarmWeek.W4 })
        assertEquals(4, FarmCourseId.entries.count { it.week == FarmWeek.W5 })
        val allPropsUsed = FarmCourseId.entries.flatMap { FarmCourseCatalog.stepsFor(it).map { s -> s.propType } }.toSet()
        assertTrue(allPropsUsed.contains(FarmPropType.BUSH))
        assertTrue(allPropsUsed.contains(FarmPropType.BARN))
        val teacherAnimals = FarmCourseCatalog.stepsFor(FarmCourseId.TEACHER_BOARD).single().boardAnimals
        assertEquals(farmAnimals.map { it.id }.toSet(), teacherAnimals.toSet())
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
        val manualToken = game.state.activeToken
        assertTrue(game.assignBowlTo("duck", 0))
        assertTrue(game.state.activeToken > manualToken)
        assertEquals(setOf(0, 2), game.state.usedBowls)
        assertEquals("REPEATED", game.state.trials.single().firstTap)
        game.tickWait(1800, manualToken)
        assertEquals(FarmStageMode.BOWL_SHARE, game.state.currentStep?.mode)
        game.tickWait(1800)
        assertEquals(FarmStageMode.GOODBYE, game.state.currentStep?.mode)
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
    fun allSixAnimalsHaveCorrectAudioChoicesAndFollowUpReview() {
        val assets = resolveAssetsRoot()
        val manifest = ActivitySpecParser.parseVoiceManifest(
            File(assets, "voices/voice_manifest.json").readText(Charsets.UTF_8)
        )
        val ids = farmAnimals.map { it.id }.toSet()
        val quiz = FarmCourseCatalog.stepsFor(FarmCourseId.BIG_FRIENDS_QUIZ).filter { it.isChoice }
        assertEquals(ids, quiz.map { it.targetAnimal }.toSet())
        assertEquals(4, quiz.count { it.layoutFlip })
        for (course in FarmCourseId.entries) {
            val steps = FarmCourseCatalog.stepsFor(course)
            assertEquals(steps.size, steps.map { it.stepId }.distinct().size)
            steps.filter { it.mode == FarmStageMode.FIND_IN_BUSH }.forEach { step ->
                assertTrue(step.targetAnimal in ids && step.distractorAnimal in ids)
                assertFalse(step.targetAnimal == step.distractorAnimal)
                assertEquals("Find the ${step.targetAnimal}!", manifest.find(step.voiceId)?.text)
            }
            steps.filter { it.mode == FarmStageMode.INTRO_MEET }.forEach { step ->
                assertEquals(animalWordVoice(step.targetAnimal), step.followUpVoiceId)
            }
        }
        for (course in listOf(FarmCourseId.PARADE, FarmCourseId.PARTY_PARADE)) {
            val guided = FarmCourseCatalog.stepsFor(course)
            val review = FarmCourseCatalog.stepsFor(course, isReplay = true)
            assertTrue(guided.any { it.mode == FarmStageMode.WADDLE_WALK })
            assertTrue(review.none { it.mode == FarmStageMode.WADDLE_WALK })
            assertTrue(review.filter { it.mode == FarmStageMode.LISTEN_MOVE }.all { !it.isSameSessionAfterDemo })
        }
    }

    @Test
    fun firstContactAndTeacherClicksAreDiscoveries_withoutUnderstandingOrExtraStars() {
        val game = FarmSessionController()
        game.startCourse(FarmCourseId.HORSE_HIDE_SEEK, isReplay = true)
        game.onPromptEnded(game.state.activeToken)
        game.exitEarly()
        val visit = FarmVisit.from(game.state, "2026-12-25")
        assertEquals(setOf("horse"), visit.metAnimals)
        assertFalse(visit.completed)
        assertTrue(visit.trials.isEmpty())
        assertEquals("SAVING", game.state.settlementStatus)
        assertEquals(visit, FarmJournal.decode(FarmJournal(listOf(visit)).encode()).visits.single())
        game.startCourse(FarmCourseId.TEACHER_BOARD)
        game.teacherPick("pig")
        game.teacherPick("cow")
        assertEquals("cow", game.state.pendingTeacherPick)
        assertTrue(game.state.teacherPicks.isEmpty())
        game.onPromptEnded(game.state.activeToken)
        game.teacherPick(requireNotNull(game.state.pendingTeacherPick))
        repeat(4) { game.teacherPick("cow") }
        assertEquals(setOf("cow"), game.state.metAnimals)
        assertTrue(game.state.trials.isEmpty())
        assertTrue(game.state.readyToFinish)
    }

    @Test
    fun previouslyShownTargetsInSameOuting_areNotFreshTrials() {
        val game = FarmSessionController()
        game.startCourse(FarmCourseId.BIG_FRIENDS_QUIZ, demonstrated = setOf("english_tpr:rooster"))
        assertEquals("rooster", game.state.steps.single { it.isSameSessionAfterDemo }.targetAnimal)
        val trial = FarmTrial("find", "english_tpr:sheep", FarmStageMode.FIND_IN_BUSH, false,
            "绵羊", outcome = FarmOutcome.TRY_AGAIN)
        val journal = FarmJournal(listOf(FarmVisit("v", "s", FarmCourseId.BARN_MIX, "2026-12-24", true, 24, listOf(trial))))
        assertEquals(FarmCourseId.SHEEP_BARN_SEEK, journal.recommend())
    }

    @Test
    fun allGameModesHaveGuidesAndSeenGuidesRoundTrip() {
        FarmStageMode.entries.forEach { mode ->
            val guide = mode.gameType
            assertTrue(guide.title.isNotBlank())
            assertTrue(guide.kidTip.isNotBlank())
            assertTrue(guide.parentTip.isNotBlank())
            assertEquals(3, guide.flow.size)
            assertTrue(mode.shortPillLabel.isNotBlank())
            assertTrue(mode.sectionName.isNotBlank())
        }
        FarmCourseId.entries.forEach { course ->
            assertTrue("Missing preview flow for $course", course.previewFlowLabel().contains("节 ·"))
        }
        val journal = FarmJournal(seenGuides = setOf(FarmGameType.HIDE_AND_SEEK.id, FarmGameType.BOWL_SHARE.id))
        val decoded = FarmJournal.decode(journal.encode())
        assertEquals(journal.seenGuides, decoded.seenGuides)
        // Backward compatible when old JSON has no seenGuides field
        val legacy = FarmJournal.decode("""{"version":1,"discovered":["duck"],"visits":[]}""")
        assertTrue(legacy.seenGuides.isEmpty())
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
