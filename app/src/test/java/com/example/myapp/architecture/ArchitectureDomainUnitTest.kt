package com.example.myapp.architecture

import com.example.myapp.advisor.LocalGrowthAdvisor
import com.example.myapp.advisor.ParentingScenario
import com.example.myapp.media.catalog.MediaCatalogNormalizer
import com.example.myapp.profile.ChildProfile
import com.example.myapp.runtime.OrigamiArtKind
import com.example.myapp.runtime.TprIllustrationResolver
import com.example.myapp.tpr.ui.OrigamiStickerCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ArchitectureDomainUnitTest {

    @Test
    fun mediaCatalogNormalizer_stripsNumericPrefixesAndTrailingHashes() {
        assertEquals("Five Little Monkeys", MediaCatalogNormalizer.cleanDisplayTitle("001.Five Little Monkeys.mp3"))
        assertEquals("Open Shut Them", MediaCatalogNormalizer.cleanDisplayTitle("209.Open Shut Them #4"))
        assertEquals("Hello Hello!", MediaCatalogNormalizer.cleanDisplayTitle("213.Hello Hello!"))
        assertEquals("Head Shoulders Knees & Toes (Learn It)", MediaCatalogNormalizer.cleanDisplayTitle("013.Head Shoulders Knees & Toes (Learn It).mp4"))
    }

    @Test
    fun childProfile_derivesRecommendedStageAndRealWeekdayCheckmarks() {
        assertEquals("S1", ChildProfile(babyAgeMonths = 15).recommendedStageId)
        assertEquals("S2", ChildProfile(babyAgeMonths = 22).recommendedStageId)
        assertEquals("S3", ChildProfile(babyAgeMonths = 30).recommendedStageId)
        assertEquals("S4", ChildProfile(babyAgeMonths = 42).recommendedStageId)

        val wedCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 16, 10, 0, 0) // Wednesday 2026-12-16
        }
        val profile = ChildProfile(
            completedDatesIso = setOf("2026-12-16", "2026-12-19") // Wed (2) & Sat (5)
        )
        val hitDays = profile.completedWeekdaysInCurrentWeek(wedCal.timeInMillis)
        assertEquals(setOf(2, 5), hitDays)
        assertFalse(hitDays.contains(0))
    }

    @Test
    fun localGrowthAdvisor_returnsActionableAgeSpecificGuidanceWithoutNetwork() {
        val res = LocalGrowthAdvisor.analyze(
            ageMonths = 20,
            observation = "",
            scenario = ParentingScenario.SHY_SILENT
        )
        assertTrue(res.summary.contains("沉默吸收期"))
        assertEquals(3, res.actionSteps.size)
    }

    @Test
    fun origamiIllustrationResolver_mapsAnimalsClothesAndBodyPartsToDistinctOrigamiKinds() {
        val animals = listOf("cow", "pig", "duck", "sheep", "dog", "cat", "monkey", "five-monkeys")
        for (key in animals) {
            val meta = TprIllustrationResolver.resolveMeta(key)
            assertNotEquals("Animal $key fell back to NONE", OrigamiArtKind.NONE, meta.origamiKind)
            assertNotEquals("Animal $key fell back to generic MOTION_MOVE", OrigamiArtKind.MOTION_MOVE, meta.origamiKind)
        }
        assertEquals(OrigamiArtKind.CLOTH_SHOES, TprIllustrationResolver.resolveMeta("shoes").origamiKind)
        assertEquals(OrigamiArtKind.CLOTH_SCARF, TprIllustrationResolver.resolveMeta("scarf").origamiKind)
        assertEquals(OrigamiArtKind.BODY_FINGER, TprIllustrationResolver.resolveMeta("finger").origamiKind)
    }

    @Test
    fun origamiStickerCatalog_unlocksMatchingStageWeekStickers() {
        val emptyProfile = ChildProfile(totalStars = 0, unlockedStickers = emptySet())
        val firstSticker = OrigamiStickerCatalog.findForWeek("S1", 1)
        assertFalse(OrigamiStickerCatalog.isUnlocked(firstSticker, emptyProfile))

        val earnedProfile = ChildProfile(totalStars = 3, unlockedStickers = setOf("sticker_S3_w2"))
        val monkeySticker = OrigamiStickerCatalog.findForWeek("S3", 2)
        assertTrue(OrigamiStickerCatalog.isUnlocked(firstSticker, earnedProfile))
        assertTrue(OrigamiStickerCatalog.isUnlocked(monkeySticker, earnedProfile))
    }
}
