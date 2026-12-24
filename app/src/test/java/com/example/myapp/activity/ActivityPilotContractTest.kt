package com.example.myapp.activity

import android.content.SharedPreferences
import com.example.myapp.utils.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ActivityPilotContractTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun resolveAssetsRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val moduleRoot = if (File(cwd, "src/main/assets").exists()) cwd else File(cwd, "app")
        return File(moduleRoot, "src/main/assets")
    }

    @Test
    fun voiceManifestAndSampleLesson_parseAndValidateAgainstRealAssets() {
        val assetsRoot = resolveAssetsRoot()
        val manifestFile = File(assetsRoot, "voices/voice_manifest.json")
        val lessonFiles = listOf(
            File(assetsRoot, "activity_lessons/english_tpr/hello_clap_stamp.json"),
            File(assetsRoot, "activity_lessons/english_tpr/hello_clap_stamp_a2.json"),
            File(assetsRoot, "activity_lessons/english_tpr/finger_head_nose_b1.json"),
            File(assetsRoot, "activity_lessons/english_tpr/farm_pig_duck_c1.json")
        )

        assertTrue("Expected voice_manifest.json at ${manifestFile.absolutePath}", manifestFile.exists())
        lessonFiles.forEach { file ->
            assertTrue("Expected lesson json at ${file.absolutePath}", file.exists())
        }

        val voiceManifest = ActivitySpecParser.parseVoiceManifest(manifestFile.readText(Charsets.UTF_8))
        assertTrue("VoiceManifest must have at least 22 entries", voiceManifest.entries.size >= 22)
        for (entry in voiceManifest.entries) {
            val mp3 = File(assetsRoot, entry.assetPath)
            assertTrue("Missing voice mp3 for ${entry.voiceId}: ${mp3.absolutePath}", mp3.exists() && mp3.length() > 100L)
        }

        val parsedSpecs = lessonFiles.map { file ->
            val spec = ActivitySpecParser.parseLessonSpec(file.readText(Charsets.UTF_8))
            val errors = ActivitySpecParser.validateAgainstManifest(spec, voiceManifest)
            assertTrue("${file.name} validation errors: $errors", errors.isEmpty())
            // Verify all referenced media/video/vtt assets actually exist
            spec.steps.forEach { step ->
                listOfNotNull(step.mediaAssetPath, step.videoAssetPath, step.vttAssetPath).forEach { rel ->
                    val assetFile = File(assetsRoot, rel)
                    assertTrue("Missing asset $rel referenced by ${file.name}/${step.stepId}", assetFile.exists())
                }
            }
            spec
        }

        val lessonSpec = parsedSpecs.first()

        val standardSteps = lessonSpec.resolveSteps(isShort = false, includeOptionalPrompts = true)
        val shortSteps = lessonSpec.resolveSteps(isShort = true, includeOptionalPrompts = true)
        val conciseShortSteps = lessonSpec.resolveSteps(isShort = true, includeOptionalPrompts = false)

        assertTrue("Short variant should have fewer steps than standard", shortSteps.size < standardSteps.size)
        assertTrue("Concise mode should omit optional prompts", conciseShortSteps.size < shortSteps.size)
        assertEquals("english_tpr/hello_clap_stamp_a1", lessonSpec.key.canonicalKey)
    }

    @Test
    fun atomicSessionStore_persistsCheckpointAcrossRestartAndHandlesFailureRetryIdempotently() {
        val stateFile = File(tempFolder.root, "activity_sessions/state_v1.json")
        val storeBeforeCrash = ActivitySessionStore(stateFile)

        // 1. Save mid-lesson checkpoint (survives process kill, unlike SavedStateHandle)
        storeBeforeCrash.saveCheckpoint(
            ActivityCheckpoint(
                sessionId = "sess_001",
                subjectId = "english_tpr",
                activityUnitId = "hello_clap_stamp_a1",
                contentVersion = 1,
                isShort = true,
                currentStepIndex = 4,
                remainingWaitMs = 2650L,
                updatedAtMs = 1_700_000_000_000L
            )
        )

        // Simulate cold process restart by instantiating a brand-new store on the same file
        val storeAfterRestart = ActivitySessionStore(stateFile)
        val restored = storeAfterRestart.readSnapshot().checkpoint
        assertNotNull(restored)
        assertEquals("sess_001", restored?.sessionId)
        assertEquals(4, restored?.currentStepIndex)
        assertEquals(2650L, restored?.remainingWaitMs)

        // 2. Enqueue settlement & simulate write failure
        val pending = PendingSettlement(
            sessionId = "sess_001",
            eventId = "evt_001",
            rewardKey = null,
            subjectId = "english_tpr",
            activityUnitId = "hello_clap_stamp_a1",
            contentVersion = 1,
            studyDateIso = "2026-12-24",
            lessonSeconds = 290,
            screenDemoSeconds = 95,
            observation = ObservationLevel.FOLLOWED,
            interestTag = "liked",
            targetIds = listOf("english_tpr:clap", "english_tpr:stamp"),
            createdAtMs = 1_700_000_300_000L
        )
        storeAfterRestart.enqueueSettlement(pending)
        assertNull("Checkpoint for settled session should be cleared", storeAfterRestart.readSnapshot().checkpoint)

        val failedResult = storeAfterRestart.replayPendingSettlements(
            nowMs = 1_700_000_305_000L,
            onRecordStudyDate = { throw IllegalStateException("Simulated disk full") }
        )
        assertEquals(0, failedResult.appliedCount)
        assertEquals(1, failedResult.failedCount)

        val snapAfterFail = storeAfterRestart.readSnapshot()
        assertEquals(1, snapAfterFail.pendingSettlements.size)
        assertEquals(1, snapAfterFail.pendingSettlements.first().attemptCount)
        assertTrue("Failed settlement must not appear in completedSessions", snapAfterFail.completedSessions.isEmpty())

        // 3. Restart again and retry -> succeeds once, records STUDY_DATE, builds handoff card
        val recordedDates = mutableListOf<String>()
        val storeRetry = ActivitySessionStore(stateFile)
        val okResult = storeRetry.replayPendingSettlements(
            nowMs = 1_700_000_310_000L,
            onRecordStudyDate = { dateIso -> recordedDates += dateIso }
        )
        assertEquals(1, okResult.appliedCount)
        assertEquals(0, okResult.failedCount)
        assertEquals(listOf("2026-12-24"), recordedDates)

        // 4. Duplicate submission of the exact same eventId is ignored (idempotent)
        storeRetry.enqueueSettlement(pending)
        val dupResult = storeRetry.replayPendingSettlements(
            nowMs = 1_700_000_320_000L,
            onRecordStudyDate = { dateIso -> recordedDates += dateIso }
        )
        assertEquals(0, dupResult.appliedCount)
        assertEquals(listOf("2026-12-24"), recordedDates)

        // 5. Second real play on the same day with a new sessionId/eventId preserves both sessions
        storeRetry.enqueueSettlement(
            pending.copy(
                sessionId = "sess_002",
                eventId = "evt_002",
                observation = ObservationLevel.INDEPENDENT
            )
        )
        val secondPlayResult = storeRetry.replayPendingSettlements(
            nowMs = 1_700_000_400_000L,
            onRecordStudyDate = { dateIso -> recordedDates += dateIso }
        )
        assertEquals(1, secondPlayResult.appliedCount)
        val finalSnap = storeRetry.readSnapshot()
        assertEquals(2, finalSnap.completedSessions.size)
        assertEquals(
            ObservationLevel.INDEPENDENT,
            finalSnap.handoffCards["english_tpr/hello_clap_stamp_a1"]?.observation
        )
    }

    @Test
    fun userPreferences_retainsMoreThan366StudyDatesWithoutTruncation() {
        val prefs = UserPreferences(InMemorySharedPreferences())
        for (i in 1..400) {
            val year = 2025 + (i - 1) / 365
            val dayOfYear = ((i - 1) % 365) + 1
            prefs.recordStudyDateIso(String.format("%04d-D%03d", year, dayOfYear))
        }
        assertEquals(400, prefs.completedStudyDatesIso.size)
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val map = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = map.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = map[key] as? String ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (map[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = map[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = map[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = map[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = map[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = map.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val staged = mutableMapOf<String, Any?>()
            private val removals = mutableSetOf<String>()
            private var clearAll = false

            override fun putString(key: String?, value: String?) = apply { if (key != null) staged[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply {
                if (key != null) staged[key] = values?.toSet()
            }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) staged[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) staged[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) staged[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) staged[key] = value }
            override fun remove(key: String?) = apply { if (key != null) removals += key }
            override fun clear() = apply { clearAll = true }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (clearAll) map.clear()
                removals.forEach { map.remove(it) }
                map.putAll(staged)
            }
        }
    }
}
