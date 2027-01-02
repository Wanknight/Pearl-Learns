package com.example.myapp.pearl

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PearlCompanionTest {

    @Test
    fun upgradeAndCosmetics_spendSafelyAndPreserveTotalStars() {
        val initial = PearlCompanionState()
        assertEquals(1, initial.level)
        assertEquals(PearlGrowthStage.SPROUT, initial.growthStage)
        assertEquals(0, initial.spendableStars(0))
        assertNull("Cannot upgrade without stars", initial.upgradeLevel(1))
        assertNull("Cannot buy expensive crown with 2 stars", initial.buyItem("hat_crown", 2))

        // Earn 12 stars -> upgrade Lv1 -> Lv2 (2) -> buy peach skin (2) -> buy straw hat (2) -> buy overalls (3)
        val totalStars = 12
        val upgraded = requireNotNull(initial.upgradeLevel(totalStars))
        assertEquals(2, upgraded.level)
        assertEquals(2, upgraded.spentStars)
        assertEquals(10, upgraded.spendableStars(totalStars))

        val withSkin = requireNotNull(upgraded.buyItem("skin_peach", totalStars))
        assertEquals("skin_peach", withSkin.equippedSkinId)
        assertTrue(withSkin.isOwned("skin_peach"))
        assertEquals(8, withSkin.spendableStars(totalStars))
        assertNull("Cannot double-buy owned item", withSkin.buyItem("skin_peach", totalStars))

        val withHat = requireNotNull(withSkin.buyItem("hat_straw", totalStars))
        assertEquals("hat_straw", withHat.equippedHatId)
        assertEquals(6, withHat.spendableStars(totalStars))

        val withOutfit = requireNotNull(withHat.buyItem("outfit_overalls", totalStars))
        assertEquals("outfit_overalls", withOutfit.equippedOutfitId)
        assertEquals(3, withOutfit.spendableStars(totalStars))

        // Swap back to default skin for free without spending more stars
        val swapped = requireNotNull(withOutfit.equipItem(PearlCompanionCatalog.DEFAULT_SKIN_ID))
        assertEquals(PearlCompanionCatalog.DEFAULT_SKIN_ID, swapped.equippedSkinId)
        assertEquals(3, swapped.spendableStars(totalStars))

        // Cannot equip unowned item
        assertNull(swapped.equipItem("hat_crown"))

        // Round-trip JSON persistence
        val decoded = PearlCompanionState.decode(swapped.encode())
        assertEquals(swapped, decoded)
        assertEquals(PearlCompanionState(), PearlCompanionState.decode("{bad-json"))
        assertFalse(decoded.canUpgrade(totalStars))
    }

    @Test
    fun legacyV1Save_migratesClassicScarfIntoOutfitSlot() {
        val v1Json = """
            {"version":1,"level":3,"spentStars":4,"ownedItems":["skin_cream","hat_none","charm_scarf","bg_workshop","skin_peach"],
            "skin":"skin_peach","hat":"hat_none","charm":"charm_scarf","backdrop":"bg_workshop"}
        """.trimIndent()
        val migrated = PearlCompanionState.decode(v1Json)
        assertEquals(3, migrated.level)
        assertEquals(PearlGrowthStage.EXPLORER, migrated.growthStage)
        assertEquals("skin_peach", migrated.equippedSkinId)
        assertEquals("outfit_scarf", migrated.equippedOutfitId)
        assertEquals(PearlCompanionCatalog.DEFAULT_CHARM_ID, migrated.equippedCharmId)
    }

    @Test
    fun partnerChoicePersistsAcrossDressUpAndKeepsV2Wallet() {
        val legacy = PearlCompanionState.decode(
            """{"version":2,"level":4,"spentStars":7,"hat":"hat_bow","ownedItems":["hat_bow"],"outfit":"outfit_scarf"}"""
        )
        assertEquals(PearlFriend.RABBIT, legacy.friend)
        assertEquals("outfit_scarf", legacy.equippedOutfitId)
        assertEquals(PearlFriend.RABBIT, PearlCompanionState.decode("""{"friend":"unknown"}""").friend)
        for (friend in PearlFriend.entries) {
            val chosen = PearlCompanionState.decode(legacy.copy(friend = friend).encode())
            assertEquals(friend, chosen.friend)
            assertEquals(legacy, chosen.copy(friend = PearlFriend.RABBIT))
            assertEquals(7, chosen.spentStars)
            assertEquals(4, chosen.level)
            assertEquals("hat_bow", chosen.equippedHatId)
            assertEquals(friend, chosen.buyItem("bg_starry", 20)?.friend)
        }
    }

    @Test
    fun catalogHasAllSlotsAndMaxLevel() {
        PearlCosmeticSlot.entries.forEach { slot ->
            val items = PearlCompanionCatalog.itemsFor(slot)
            assertTrue("Slot $slot must have at least 3 options", items.size >= 3)
            assertTrue("Slot $slot must have a free default", items.any { it.costStars == 0 })
        }
        val max = PearlCompanionCatalog.levels.maxBy { it.level }
        assertEquals(0, max.upgradeCostStars)
        assertEquals(PearlGrowthStage.STAR, max.growthStage)
        assertNotNull(PearlCompanionCatalog.levelFor(max.level))
        val maxedState = PearlCompanionState(level = max.level)
        assertNull(maxedState.upgradeLevel(999))
    }
}
