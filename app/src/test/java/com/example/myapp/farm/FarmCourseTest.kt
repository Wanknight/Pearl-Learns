package com.example.myapp.farm

import com.example.myapp.activity.ActivitySpecParser
import com.example.myapp.activity.ActivityStepRunner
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
            "char_duck_idle",
            "char_duck_happy",
            "char_pig_idle",
            "char_pig_happy",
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
