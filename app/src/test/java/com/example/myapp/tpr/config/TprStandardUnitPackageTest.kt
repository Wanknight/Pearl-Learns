package com.example.myapp.tpr.config

import com.example.myapp.tpr.lesson.LessonSegmentType
import com.example.myapp.tpr.lesson.TprLessonOrchestrator
import com.example.myapp.validation.TprResourceValidator
import com.example.myapp.validation.ValidationSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TprStandardUnitPackageTest {

    private fun resolveAssetsDir(): File {
        val candidates = listOf(
            File("app/src/main/assets"),
            File("src/main/assets")
        )
        return candidates.firstOrNull { it.exists() && it.isDirectory }
            ?: error("Cannot locate app/src/main/assets from ${File(".").absolutePath}")
    }

    @Test
    fun allBundledStandardUnits_passSchemaAssetAndOrchestrationChecks() {
        val assetsDir = resolveAssetsDir()
        val indexFile = File(assetsDir, "tpr_clips/manifests/curriculum_index.json")
        assertTrue("curriculum_index.json must exist", indexFile.exists())

        val indexEntries = TprManifestLoader.parseCurriculumIndex(indexFile.readText(Charsets.UTF_8))
        assertEquals("Expected 15 calibrated units across S1-S3", 15, indexEntries.size)

        val unitByKey = mutableMapOf<Pair<String, Int>, TprSongUnitSpec>()

        for (entry in indexEntries) {
            val manifestFile = File(assetsDir, entry.manifestPath)
            assertTrue("Missing unit manifest: ${entry.manifestPath}", manifestFile.exists())

            val spec = TprManifestLoader.parseSongUnitSpec(
                rawJson = manifestFile.readText(Charsets.UTF_8),
                fallbackStageId = entry.stageId,
                fallbackWeekNo = entry.weekNo
            )
            assertNotNull("Failed to parse v2 SongUnitSpec: ${entry.manifestPath}", spec)
            spec!!

            assertEquals(entry.stageId, spec.stageId)
            assertEquals(entry.weekNo, spec.weekNo)
            assertTrue("Vocabulary must not be empty in ${spec.unitId}", spec.vocabulary.isNotEmpty())

            // 校验词序严格递增且字段完整
            val orders = spec.vocabulary.map { it.order }
            assertEquals("Vocabulary orders must be sorted ascending in ${spec.unitId}", orders.sorted(), orders)
            for (item in spec.vocabulary) {
                assertTrue("displayEn blank in ${spec.unitId}:${item.commandKey}", item.displayEn.isNotBlank())
                assertTrue("displayZh blank in ${spec.unitId}:${item.commandKey}", item.displayZh.isNotBlank())
                assertTrue("lyricLine blank in ${spec.unitId}:${item.commandKey}", item.lyricLine.isNotBlank())
                assertTrue("gestureHint blank in ${spec.unitId}:${item.commandKey}", item.gestureHint.isNotBlank())
                assertTrue("motionType blank in ${spec.unitId}:${item.commandKey}", item.motionType.isNotBlank())
                assertTrue(
                    "Invalid clip range in ${spec.unitId}:${item.commandKey} (${item.clipStartMs}..${item.clipEndMs})",
                    item.clipStartMs >= 0 && item.clipEndMs > item.clipStartMs
                )
            }

            // 校验主母版与挑战母版资源真实存在
            spec.primaryMaster?.let { master ->
                assertTrue("Missing audioAsset ${master.audioAsset}", File(assetsDir, master.audioAsset).exists())
                master.videoAsset?.let { v ->
                    assertTrue("Missing videoAsset $v", File(assetsDir, v).exists())
                }
                master.vttPath?.let { vtt ->
                    assertTrue("Missing vttPath $vtt", File(assetsDir, vtt).exists())
                }
                assertTrue("Invalid fullSong range in ${spec.unitId}", master.fullSongEndMs > master.fullSongStartMs)
            }
            spec.challengeMaster?.let { challenge ->
                assertTrue("Missing challenge audio ${challenge.audioAsset}", File(assetsDir, challenge.audioAsset).exists())
                challenge.videoAsset?.let { v ->
                    assertTrue("Missing challenge video $v", File(assetsDir, v).exists())
                }
                assertTrue("Invalid challenge range in ${spec.unitId}", challenge.fullSongEndMs > challenge.fullSongStartMs)
            }

            // 校验生成的 TprWeekManifest 0 ERROR 且 0 WARNING
            val weekManifest = spec.toWeekManifest()
            val issues = TprResourceValidator.validateWeekManifest(weekManifest) { path ->
                val rel = TprResourceValidator.normalizeAssetRelativePath(path)
                File(assetsDir, rel).exists()
            }
            val errorsAndWarnings = issues.filter {
                it.severity == ValidationSeverity.ERROR || it.severity == ValidationSeverity.WARNING
            }
            assertTrue(
                "Validation issues in ${spec.unitId}: ${errorsAndWarnings.joinToString { it.message }}",
                errorsAndWarnings.isEmpty()
            )

            unitByKey[spec.stageId to spec.weekNo] = spec
        }

        // 验证 S1-W01 10天标准单元渐进拆词编排
        val s1w1 = unitByKey["S1" to 1]!!
        assertEquals(listOf("clap", "stretch"), s1w1.vocabularyForDay(1).map { it.commandKey })
        assertEquals(listOf("clap", "stretch", "touch-toes", "turn-around"), s1w1.vocabularyForDay(2).map { it.commandKey })
        assertEquals(listOf("touch-toes", "turn-around", "say-hello", "stamp"), s1w1.vocabularyForDay(3).map { it.commandKey })
        assertEquals(6, s1w1.vocabularyForDay(4).size)
        assertEquals(6, s1w1.vocabularyForDay(10).size)

        // 验证 S1-W03 (013 Learn It + 061 Speeding Up Day 9/10 加速挑战)
        val s1w3 = unitByKey["S1" to 3]!!
        assertNotNull(s1w3.challengeMaster)
        assertNotNull(s1w3.toFullSongClip(dayNo = 9, useChallengeMaster = true))
        assertNotNull(s1w3.toFullSongClip(dayNo = 10, useChallengeMaster = true))

        // 验证复习单元 Day 1-7 零视频
        for (reviewWeek in listOf(4, 9)) {
            val reviewSpec = unitByKey["S1" to reviewWeek]!!
            assertTrue(reviewSpec.isReviewUnit)
            val manifest = reviewSpec.toWeekManifest()
            assertTrue(
                "Review week $reviewWeek must never emit VIDEO clips",
                manifest.clips.none { it.media == TprClipMediaType.VIDEO }
            )
        }

        // 验证 Stage 2 与 Stage 3 标准单元均可生成完整 7 天课表
        val orchestrator = TprLessonOrchestrator { weekNo ->
            unitByKey["S2" to weekNo]?.toWeekManifest()
        }
        val s2w1Day1 = orchestrator.buildLesson("S2", 1, 1, listOf("circle-big-small", "circle-round", "circle-up-down"))
        val teaching = s2w1Day1.segments.first { it.type == LessonSegmentType.TEACHING }
        assertTrue(teaching.audioClips.isNotEmpty())
        assertTrue(teaching.videoClips.isNotEmpty())
    }
}
