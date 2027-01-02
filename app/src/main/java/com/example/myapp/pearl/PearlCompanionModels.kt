package com.example.myapp.pearl

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

/**
 * 小珍珠视觉渲染层级（为后续换装、动态特效与外部贴图包预留统一 Z-Order）。
 */
enum class PearlLayerOrder {
    BACKDROP,
    EVOLUTION_AURA,
    OUTLINE,
    BODY,
    OUTFIT, // 服饰与身体共用一张穿衣原画
    FLEECE,
    CHARM,
    HAT,
    MOOD_FX,
    BADGE
}

/**
 * 小珍珠成长阶段（随等级进化外观光环与小徽章气氛，升级更有成就感）。
 */
enum class PearlGrowthStage(
    val title: String,
    val showStitchedHalo: Boolean,
    val showSparkles: Boolean,
    val showCrownGlow: Boolean
) {
    SPROUT("萌芽期", showStitchedHalo = false, showSparkles = false, showCrownGlow = false),
    EXPLORER("探索期", showStitchedHalo = true, showSparkles = true, showCrownGlow = false),
    STAR("闪耀期", showStitchedHalo = true, showSparkles = true, showCrownGlow = true);

    companion object {
        fun fromLevel(level: Int): PearlGrowthStage = when {
            level >= 5 -> STAR
            level >= 3 -> EXPLORER
            else -> SPROUT
        }
    }
}

/**
 * 皮肤着色配方（仅作用于可染色绒毛层 *_fleece，五官与贴纸白边永不变脏）。
 */
data class PearlSkinPalette(
    val rabbitHex: Long,
    val joeyHex: Long,
    val otterHex: Long,
    val tintStrength: Float,
    val auraHex: Long,
    val ringHex: Long
) {
    fun furColor(friend: PearlFriend): Color = when (friend) {
        PearlFriend.RABBIT -> Color(rabbitHex)
        PearlFriend.JOEY -> Color(joeyHex)
        PearlFriend.OTTER -> Color(otterHex)
    }
    val auraColor: Color get() = Color(auraHex)
    val ringColor: Color get() = Color(ringHex)
}

/**
 * 小珍珠在不同业务场景里的陪伴角色（课程指引 / 学习进度 / 情况测评 / 常见问题解惑）。
 */
enum class PearlGuideRole(val badgeText: String, val accentHex: Long) {
    COURSE_GUIDE("小珍珠指引", 0xFFD4ECDC),
    PROGRESS("成长小播报", 0xFFFFEEB8),
    ASSESSMENT("情况小测评", 0xFFE4F0F8),
    FAQ("小珍珠答疑", 0xFFFCE8E2);

    val accentColor: Color get() = Color(accentHex)
}

/**
 * 小珍珠成长等级（用获得的星星培养等级，只升不降，历史总星星 totalStars 永不减少）。
 */
data class PearlLevelSpec(
    val level: Int,
    val title: String,
    val upgradeCostStars: Int, // 升至下一级所需星星（满级为 0）
    val badgeEmoji: String,
    val auraColorHex: Long
) {
    val auraColor: Color get() = Color(auraColorHex)
    val growthStage: PearlGrowthStage get() = PearlGrowthStage.fromLevel(level)
}

enum class PearlCosmeticSlot(val label: String, val layer: PearlLayerOrder) {
    SKIN("皮肤", PearlLayerOrder.FLEECE),
    HAT("头饰", PearlLayerOrder.HAT),
    OUTFIT("服饰", PearlLayerOrder.OUTFIT),
    CHARM("配饰", PearlLayerOrder.CHARM),
    BACKDROP("背景", PearlLayerOrder.BACKDROP)
}

data class PearlCosmeticItem(
    val id: String,
    val slot: PearlCosmeticSlot,
    val name: String,
    val emoji: String,
    val costStars: Int,
    val previewColorHex: Long,
    val description: String,
    val renderKey: String = id,
    val unlockLevel: Int = 1,
    /** 预留：未来支持从 assets / OTA 下载的独立 WebP 图层路径。 */
    val assetPath: String? = null
) {
    val previewColor: Color get() = Color(previewColorHex)
    val isDefaultNone: Boolean
        get() = id == PearlCompanionCatalog.DEFAULT_HAT_ID ||
            id == PearlCompanionCatalog.OUTFIT_NONE_ID ||
            id == PearlCompanionCatalog.DEFAULT_CHARM_ID
}

enum class PearlFriend(val id: String, val title: String) {
    RABBIT("rabbit", "贝音兔"),
    JOEY("joey", "珊跳跳"),
    OTTER("otter", "浪卷卷");

    companion object {
        fun fromId(id: String) = entries.firstOrNull { it.id == id } ?: RABBIT
    }
}

data class PearlCompanionState(
    val level: Int = 1,
    val spentStars: Int = 0,
    val ownedItems: Set<String> = DEFAULT_OWNED_ITEMS,
    val equippedSkinId: String = DEFAULT_SKIN_ID,
    val equippedHatId: String = DEFAULT_HAT_ID,
    val equippedOutfitId: String = DEFAULT_OUTFIT_ID,
    val equippedCharmId: String = DEFAULT_CHARM_ID,
    val equippedBackdropId: String = DEFAULT_BACKDROP_ID,
    val friend: PearlFriend = PearlFriend.RABBIT
) {
    val levelSpec: PearlLevelSpec
        get() = PearlCompanionCatalog.levelFor(level)

    val growthStage: PearlGrowthStage
        get() = levelSpec.growthStage

    val nextLevelSpec: PearlLevelSpec?
        get() = PearlCompanionCatalog.levels.firstOrNull { it.level == level + 1 }

    val skinItem: PearlCosmeticItem
        get() = PearlCompanionCatalog.findItem(equippedSkinId) ?: PearlCompanionCatalog.findItem(DEFAULT_SKIN_ID)!!

    val skinPalette: PearlSkinPalette
        get() = PearlCompanionCatalog.skinPaletteFor(skinItem.id)

    val hatItem: PearlCosmeticItem
        get() = PearlCompanionCatalog.findItem(equippedHatId) ?: PearlCompanionCatalog.findItem(DEFAULT_HAT_ID)!!

    val outfitItem: PearlCosmeticItem
        get() = PearlCompanionCatalog.findItem(equippedOutfitId) ?: PearlCompanionCatalog.findItem(DEFAULT_OUTFIT_ID)!!

    val charmItem: PearlCosmeticItem
        get() = PearlCompanionCatalog.findItem(equippedCharmId) ?: PearlCompanionCatalog.findItem(DEFAULT_CHARM_ID)!!

    val backdropItem: PearlCosmeticItem
        get() = PearlCompanionCatalog.findItem(equippedBackdropId) ?: PearlCompanionCatalog.findItem(DEFAULT_BACKDROP_ID)!!

    fun spendableStars(totalStars: Int): Int = (totalStars - spentStars).coerceAtLeast(0)

    fun canUpgrade(totalStars: Int): Boolean {
        val next = nextLevelSpec ?: return false
        return spendableStars(totalStars) >= levelSpec.upgradeCostStars && next.level == level + 1
    }

    fun isLevelUnlocked(item: PearlCosmeticItem): Boolean = level >= item.unlockLevel

    fun isOwned(itemId: String): Boolean = itemId in ownedItems || itemId in DEFAULT_OWNED_ITEMS

    fun isEquipped(item: PearlCosmeticItem): Boolean = when (item.slot) {
        PearlCosmeticSlot.SKIN -> equippedSkinId == item.id
        PearlCosmeticSlot.HAT -> equippedHatId == item.id
        PearlCosmeticSlot.OUTFIT -> equippedOutfitId == item.id
        PearlCosmeticSlot.CHARM -> equippedCharmId == item.id
        PearlCosmeticSlot.BACKDROP -> equippedBackdropId == item.id
    }

    /** 购买装扮或皮肤；已拥有、等级未达标或余额不足时返回 null（幂等且不扣负）。 */
    fun buyItem(itemId: String, totalStars: Int): PearlCompanionState? {
        val item = PearlCompanionCatalog.findItem(itemId) ?: return null
        if (isOwned(itemId)) return null
        if (!isLevelUnlocked(item)) return null
        if (spendableStars(totalStars) < item.costStars) return null
        return copy(
            spentStars = spentStars + item.costStars,
            ownedItems = ownedItems + itemId
        ).equipItem(itemId)
    }

    /** 替换已拥有的装扮或皮肤。 */
    fun equipItem(itemId: String): PearlCompanionState? {
        val item = PearlCompanionCatalog.findItem(itemId) ?: return null
        if (!isOwned(itemId)) return null
        return when (item.slot) {
            PearlCosmeticSlot.SKIN -> copy(equippedSkinId = item.id)
            PearlCosmeticSlot.HAT -> copy(equippedHatId = item.id)
            PearlCosmeticSlot.OUTFIT -> copy(equippedOutfitId = item.id)
            PearlCosmeticSlot.CHARM -> copy(equippedCharmId = item.id)
            PearlCosmeticSlot.BACKDROP -> copy(equippedBackdropId = item.id)
        }
    }

    /** 消耗星星升级小珍珠等级；满级或星星不足返回 null。 */
    fun upgradeLevel(totalStars: Int): PearlCompanionState? {
        if (!canUpgrade(totalStars)) return null
        return copy(
            level = level + 1,
            spentStars = spentStars + levelSpec.upgradeCostStars
        )
    }

    fun encode(): String = JSONObject().apply {
        put("version", 3)
        put("friend", friend.id)
        put("level", level)
        put("spentStars", spentStars)
        put("ownedItems", JSONArray(ownedItems.toList()))
        put("skin", equippedSkinId)
        put("hat", equippedHatId)
        put("outfit", equippedOutfitId)
        put("charm", equippedCharmId)
        put("backdrop", equippedBackdropId)
    }.toString()

    companion object {
        const val DEFAULT_SKIN_ID = "skin_cream"
        const val DEFAULT_HAT_ID = "hat_none"
        const val OUTFIT_NONE_ID = "outfit_none"
        const val DEFAULT_OUTFIT_ID = OUTFIT_NONE_ID
        const val CLASSIC_SCARF_ID = "outfit_scarf"
        const val DEFAULT_CHARM_ID = "charm_none"
        const val DEFAULT_BACKDROP_ID = "bg_workshop"

        val DEFAULT_OWNED_ITEMS = setOf(
            DEFAULT_SKIN_ID,
            DEFAULT_HAT_ID,
            DEFAULT_OUTFIT_ID,
            CLASSIC_SCARF_ID,
            DEFAULT_CHARM_ID,
            DEFAULT_BACKDROP_ID
        )

        fun decode(raw: String?): PearlCompanionState {
            if (raw.isNullOrBlank()) return PearlCompanionState()
            val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return PearlCompanionState()
            val owned = obj.optJSONArray("ownedItems")?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }.toSet()
            }.orEmpty() + DEFAULT_OWNED_ITEMS

            val rawCharm = obj.optString("charm", DEFAULT_CHARM_ID)
            val rawOutfit = obj.optString("outfit", "")
            // 平滑兼容 v1 存档：旧版默认 "charm_scarf" 自动迁移到服饰槽的经典小围巾
            val migratedOutfit = when {
                rawOutfit in owned && PearlCompanionCatalog.findItem(rawOutfit)?.slot == PearlCosmeticSlot.OUTFIT -> rawOutfit
                rawCharm == "charm_scarf" || obj.optInt("version", 1) < 3 -> CLASSIC_SCARF_ID
                else -> DEFAULT_OUTFIT_ID
            }
            val migratedCharm = when {
                rawCharm == "charm_scarf" -> DEFAULT_CHARM_ID
                rawCharm in owned && PearlCompanionCatalog.findItem(rawCharm)?.slot == PearlCosmeticSlot.CHARM -> rawCharm
                else -> DEFAULT_CHARM_ID
            }

            return PearlCompanionState(
                friend = PearlFriend.fromId(obj.optString("friend")),
                level = obj.optInt("level", 1).coerceIn(1, PearlCompanionCatalog.levels.size),
                spentStars = obj.optInt("spentStars", 0).coerceAtLeast(0),
                ownedItems = owned,
                equippedSkinId = obj.optString("skin", DEFAULT_SKIN_ID).takeIf { it in owned } ?: DEFAULT_SKIN_ID,
                equippedHatId = obj.optString("hat", DEFAULT_HAT_ID).takeIf { it in owned } ?: DEFAULT_HAT_ID,
                equippedOutfitId = migratedOutfit,
                equippedCharmId = migratedCharm,
                equippedBackdropId = obj.optString("backdrop", DEFAULT_BACKDROP_ID).takeIf { it in owned } ?: DEFAULT_BACKDROP_ID
            )
        }
    }
}

object PearlCompanionCatalog {
    const val DEFAULT_SKIN_ID = PearlCompanionState.DEFAULT_SKIN_ID
    const val DEFAULT_HAT_ID = PearlCompanionState.DEFAULT_HAT_ID
    const val DEFAULT_OUTFIT_ID = PearlCompanionState.DEFAULT_OUTFIT_ID
    const val OUTFIT_NONE_ID = PearlCompanionState.OUTFIT_NONE_ID
    const val DEFAULT_CHARM_ID = PearlCompanionState.DEFAULT_CHARM_ID
    const val DEFAULT_BACKDROP_ID = PearlCompanionState.DEFAULT_BACKDROP_ID

    val levels: List<PearlLevelSpec> = listOf(
        PearlLevelSpec(1, "萌芽小珍珠", 2, "🌱", 0xFFE6F4E8),
        PearlLevelSpec(2, "挥手小伙伴", 4, "👋", 0xFFE4F1FA),
        PearlLevelSpec(3, "农场小探险", 6, "🧭", 0xFFFFF1C7),
        PearlLevelSpec(4, "动物好朋友", 8, "🐾", 0xFFFCE3DC),
        PearlLevelSpec(5, "绘本小画家", 12, "🎨", 0xFFEDE6FA),
        PearlLevelSpec(6, "闪亮大明星", 0, "👑", 0xFFFFEA9E)
    )

    private val skinPalettes: Map<String, PearlSkinPalette> = mapOf(
        "skin_cream" to PearlSkinPalette(0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0.0f, 0xFFFFFBF2, 0xFFF5E6C8),
        "skin_peach" to PearlSkinPalette(0xFFFFB9AA, 0xFFFF8C8A, 0xFFCC7991, 0.95f, 0xFFFCE2DA, 0xFFF2B6A6),
        "skin_mint" to PearlSkinPalette(0xFFACEACE, 0xFF7AD9BE, 0xFF49CDB7, 0.95f, 0xFFDEF5E6, 0xFF9ED4B4),
        "skin_honey" to PearlSkinPalette(0xFFFFDE8A, 0xFFFFC351, 0xFFEBA956, 0.96f, 0xFFFFF2C8, 0xFFF2CB74),
        "skin_lavender" to PearlSkinPalette(0xFFDBBFFF, 0xFFCCA0F6, 0xFF9E85E9, 0.96f, 0xFFF0E6FC, 0xFFC6ACE8)
    )

    val items: List<PearlCosmeticItem> = listOf(
        // 皮肤（独立着色可染色绒毛层，五官腮红与暖白贴纸边保持清晰通透）
        PearlCosmeticItem("skin_cream", PearlCosmeticSlot.SKIN, "伙伴原色", "🤍", 0, 0xFFFFFDF7, "伙伴天生的毛色"),
        PearlCosmeticItem("skin_peach", PearlCosmeticSlot.SKIN, "蜜桃暖粉", "🍑", 2, 0xFFF9D4C8, "软乎乎的蜜桃绒绒色"),
        PearlCosmeticItem("skin_mint", PearlCosmeticSlot.SKIN, "薄荷晴空", "🌿", 4, 0xFFCDEBD7, "清清爽爽的春日薄荷"),
        PearlCosmeticItem("skin_honey", PearlCosmeticSlot.SKIN, "奶油金芒", "🍯", 6, 0xFFFAE29A, "暖阳照耀的小金豆"),
        PearlCosmeticItem("skin_lavender", PearlCosmeticSlot.SKIN, "芋泥星空", "🔮", 10, 0xFFE2D4F6, "温柔安静的晚安芋泥"),

        // 头饰（贴合圆脑袋轮廓的手作毛毡头饰）
        PearlCosmeticItem("hat_none", PearlCosmeticSlot.HAT, "自然发型", "✨", 0, 0xFFF7F2E8, "露出伙伴的小耳朵"),
        PearlCosmeticItem("hat_straw", PearlCosmeticSlot.HAT, "农场小草帽", "👒", 2, 0xFFF4DC8E, "带扇贝扣的遮阳草帽"),
        PearlCosmeticItem("hat_bow", PearlCosmeticSlot.HAT, "甜美红结", "🎀", 3, 0xFFF2B2A6, "俏皮的手缝珊瑚蝴蝶结"),
        PearlCosmeticItem("hat_bunny", PearlCosmeticSlot.HAT, "兔耳小结", "🐰", 5, 0xFFF6D6E0, "粉色兔耳和薄荷绒扣"),
        PearlCosmeticItem("hat_crown", PearlCosmeticSlot.HAT, "闪亮小皇冠", "👑", 8, 0xFFFAD86E, "缀着宝石的手工小皇冠"),

        // 服饰（独立穿戴层，未来可持续扩充套装/节日服饰）
        PearlCosmeticItem("outfit_scarf", PearlCosmeticSlot.OUTFIT, "蓝蓝小围巾", "🧣", 0, 0xFFC4E4F2, "绣着小浪花的蓝围巾"),
        PearlCosmeticItem("outfit_none", PearlCosmeticSlot.OUTFIT, "自然装", "🫧", 0, 0xFFF8F1E5, "露出柔软的绒毛"),
        PearlCosmeticItem("outfit_overalls", PearlCosmeticSlot.OUTFIT, "园丁背带裤", "🌿", 3, 0xFFC6E6D0, "木纽扣和小雏菊刺绣"),
        PearlCosmeticItem("outfit_apron", PearlCosmeticSlot.OUTFIT, "手作小围裙", "🧁", 4, 0xFFF8D6CA, "草莓格纹和爱心口袋"),
        PearlCosmeticItem("outfit_cape", PearlCosmeticSlot.OUTFIT, "勇者小披风", "🦸", 6, 0xFFE8A496, "别着金星星徽章的小披风"),

        // 毛毡饰针，沿用旧道具的存档 ID
        PearlCosmeticItem("charm_none", PearlCosmeticSlot.CHARM, "轻装上阵", "✨", 0, 0xFFF7F2E8, "收起身上的小别针"),
        PearlCosmeticItem("charm_sunflower", PearlCosmeticSlot.CHARM, "向日葵别针", "🌻", 3, 0xFFFCE492, "每天开心面向小太阳"),
        PearlCosmeticItem("charm_book", PearlCosmeticSlot.CHARM, "绘本别针", "📖", 4, 0xFFC6E4F2, "随身带着的故事小书"),
        PearlCosmeticItem("charm_bell", PearlCosmeticSlot.CHARM, "铃铛别针", "🔔", 5, 0xFFF8D49E, "走到哪儿都叮当响"),
        PearlCosmeticItem("charm_star", PearlCosmeticSlot.CHARM, "流星别针", "⭐", 7, 0xFFFFEC96, "星星拖着海蓝色尾巴"),

        // 首页与成长屋舞台背景气氛
        PearlCosmeticItem("bg_workshop", PearlCosmeticSlot.BACKDROP, "海边工坊", "📜", 0, 0xFFFBF6EE, "贝壳和毛线的小屋"),
        PearlCosmeticItem("bg_meadow", PearlCosmeticSlot.BACKDROP, "灯塔草地", "🌼", 4, 0xFFE3F2E5, "带青草香味的明亮舞台"),
        PearlCosmeticItem("bg_barn", PearlCosmeticSlot.BACKDROP, "海岛谷仓", "🏡", 6, 0xFFE4F0F8, "清爽明亮的蓝色晴空"),
        PearlCosmeticItem("bg_starry", PearlCosmeticSlot.BACKDROP, "星月海湾", "🌙", 8, 0xFFECE5F8, "温柔安静的睡前伴读色")
    )

    fun levelFor(level: Int): PearlLevelSpec =
        levels.firstOrNull { it.level == level } ?: levels.first()

    fun skinPaletteFor(skinId: String): PearlSkinPalette =
        skinPalettes[skinId] ?: skinPalettes[DEFAULT_SKIN_ID]!!

    fun itemsFor(slot: PearlCosmeticSlot): List<PearlCosmeticItem> =
        items.filter { it.slot == slot }

    fun findItem(id: String): PearlCosmeticItem? =
        items.firstOrNull { it.id == id }
}
