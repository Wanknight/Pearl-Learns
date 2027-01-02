package com.example.myapp.pearl

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.profile.ChildProfile
import com.example.myapp.profile.ChildProfileStore
import com.example.myapp.ui.components.ConfettiOverlay
import com.example.myapp.ui.components.PearlMascotAvatar
import com.example.myapp.ui.components.PearlMood
import com.example.myapp.ui.components.SoundEffectManager
import com.example.myapp.ui.components.bouncyClickable
import com.example.myapp.ui.theme.CraftedPalette as Ink
import com.example.myapp.ui.theme.LocalAnimationsEnabled
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont

/**
 * 穿着已装备「皮肤 + 头饰 + 服饰 + 配饰 + 成长光环」的小珍珠统一头像组件
 * （首页、成长屋、课程指引、学习进度、情况测评、常见问题解惑共用）。
 */
@Composable
fun PearlDressedAvatar(
    mood: PearlMood,
    companion: PearlCompanionState,
    size: Dp = 128.dp,
    modifier: Modifier = Modifier,
    showLevelBadge: Boolean = true,
    showMoodFx: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .size(size + 22.dp)
            .then(
                if (onClick != null) Modifier.bouncyClickable(onClickLabel = "小珍珠成长屋", onClick = onClick)
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        // 成长阶段进化光环 + 皮肤柔彩底圈
        PearlEvolutionAura(
            companion = companion,
            size = size + 14.dp
        )

        // 模块化分层毛毡小珍珠（真实穿戴皮肤/头饰/服饰/配饰，告别生硬悬浮 Emoji）
        PearlMascotAvatar(
            mood = mood,
            size = size,
            showBorder = true,
            companion = companion,
            showMoodFx = showMoodFx
        )

        // 等级小徽章（左下角）
        if (showLevelBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = 2.dp, y = (-4).dp)
                    .shadow(2.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(Ink.ButterTape)
                    .border(1.5.dp, Color.White, RoundedCornerShape(12.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Lv.${companion.level}",
                    fontFamily = PearlDisplayFont,
                    fontSize = 11.sp,
                    color = Ink.InkPrimary
                )
            }
        }
    }
}

/**
 * 小珍珠成长屋：用星星升级小珍珠等级、兑换与更换皮肤/头饰/服饰/配饰/背景气氛，
 * 并可即时切换 7 种表情预览装扮效果。
 */
@Composable
fun PearlCompanionScreen(
    profile: ChildProfile,
    profileStore: ChildProfileStore,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val companion = profile.pearlCompanion
    val spendable = companion.spendableStars(profile.totalStars)
    var activeSlot by rememberSaveable { mutableStateOf(PearlCosmeticSlot.SKIN) }
    var previewMood by rememberSaveable { mutableStateOf(PearlMood.WAVE) }
    var celebrate by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(toast) {
        if (toast != null) {
            kotlinx.coroutines.delay(2200)
            toast = null
        }
    }
    LaunchedEffect(celebrate) {
        if (celebrate) {
            kotlinx.coroutines.delay(2400)
            celebrate = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(companion.backdropItem.previewColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 顶栏
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Ink.PaperSheetWarm)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Ink.InkPrimary)
                }
                Text(
                    text = "小珍珠成长屋",
                    fontFamily = PearlDisplayFont,
                    fontSize = 21.sp,
                    color = Ink.InkPrimary
                )
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Ink.ButterTape)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("⭐ $spendable", fontFamily = PearlDisplayFont, fontSize = 15.sp, color = Ink.InkPrimary)
                    Text("总 ${profile.totalStars}", fontFamily = PearlBodyFont, fontSize = 10.sp, color = Ink.InkSecondary)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 主舞台：实时预览装扮、表情与成长阶段
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(28.dp))
                        .clip(RoundedCornerShape(28.dp))
                        .background(Ink.PaperSheetCream)
                        .padding(bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(Modifier.fillMaxWidth().height(186.dp), contentAlignment = Alignment.Center) {
                        PearlScene(companion.equippedBackdropId, Modifier.matchParentSize())
                        PearlDressedAvatar(
                            mood = if (celebrate) PearlMood.CHEER else previewMood,
                            companion = companion,
                            size = 158.dp
                        )
                    }
                    PearlFriendPicker(companion.friend, profileStore::selectPearlFriend)

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${companion.levelSpec.badgeEmoji} Lv.${companion.level} · ${companion.levelSpec.title}",
                            fontFamily = PearlDisplayFont,
                            fontSize = 18.sp,
                            color = Ink.InkPrimary
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(companion.levelSpec.auraColor)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = companion.growthStage.title,
                                fontFamily = PearlBodyFont,
                                fontSize = 11.sp,
                                color = Ink.InkPrimary
                            )
                        }
                    }

                    // 7 种动作表情试穿切换条（同步预览指引/思考/晚安等全部姿态）
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PearlMood.entries.forEach { mood ->
                            val selected = previewMood == mood
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) Ink.SkyPaper else Ink.PaperSheetWarm)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) Ink.SkyPaperLip else Ink.PaperFoldBack,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .bouncyClickable(onClickLabel = mood.label) {
                                        previewMood = mood
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = mood.label,
                                    fontFamily = if (selected) PearlDisplayFont else PearlBodyFont,
                                    fontSize = 12.sp,
                                    color = Ink.InkPrimary
                                )
                            }
                        }
                    }

                    val next = companion.nextLevelSpec
                    if (next != null) {
                        val cost = companion.levelSpec.upgradeCostStars
                        val canUp = companion.canUpgrade(profile.totalStars)
                        Text(
                            text = if (canUp) "星星够啦，可以升级为「${next.title}」！"
                            else "还差 ${cost - spendable} 颗星星就能升级到「${next.title}」",
                            fontFamily = PearlBodyFont,
                            fontSize = 13.sp,
                            color = Ink.InkSecondary,
                            textAlign = TextAlign.Center
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (canUp) Ink.MintFelt else Ink.PaperFoldBack)
                                .bouncyClickable(enabled = canUp, onClickLabel = "升级小珍珠") {
                                    if (profileStore.upgradePearlLevel()) {
                                        celebrate = true
                                        SoundEffectManager.playCelebrate(context)
                                        toast = "耶！小珍珠升到 Lv.${companion.level + 1} 啦！"
                                    }
                                }
                                .padding(vertical = 10.dp, horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✨ 花 $cost ⭐ 升级成长",
                                fontFamily = PearlDisplayFont,
                                fontSize = 16.sp,
                                color = if (canUp) Ink.InkPrimary else Ink.InkSecondary
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Ink.ButterTape)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("👑 已达到最高等级 · 闪亮大明星！", fontFamily = PearlDisplayFont, fontSize = 14.sp, color = Ink.InkPrimary)
                        }
                    }
                }

                // 分类标签（5 个可扩展槽位）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    PearlCosmeticSlot.entries.forEach { slot ->
                        val selected = activeSlot == slot
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) Ink.ButterTape else Ink.PaperSheetWarm)
                                .bouncyClickable(onClickLabel = slot.label) { activeSlot = slot }
                                .padding(horizontal = 2.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = slot.label,
                                fontFamily = if (selected) PearlDisplayFont else PearlBodyFont,
                                fontSize = 12.sp,
                                color = Ink.InkPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // 衣橱网格（2列 + 真实毛毡缩略图）
                val slotItems = PearlCompanionCatalog.itemsFor(activeSlot)
                slotItems.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { item ->
                            val owned = companion.isOwned(item.id)
                            val equipped = companion.isEquipped(item)
                            val affordable = spendable >= item.costStars
                            val unlocked = companion.isLevelUnlocked(item)
                            val shape = RoundedCornerShape(22.dp)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(shape)
                                    .background(if (equipped) Ink.ButterTape.copy(alpha = 0.85f) else Ink.PaperSheetCream)
                                    .border(
                                        width = if (equipped) 2.5.dp else 1.dp,
                                        color = if (equipped) Ink.TerracottaHero else Ink.PaperFoldBack,
                                        shape = shape
                                    )
                                    .bouncyClickable(onClickLabel = item.name) {
                                        when {
                                            equipped -> toast = "已经装扮「${item.name}」啦"
                                            owned -> {
                                                if (profileStore.equipPearlItem(item.id)) {
                                                    SoundEffectManager.playCorrectChime(context)
                                                    toast = "已换上「${item.name}」！"
                                                }
                                            }
                                            !unlocked -> toast = "升到 Lv.${item.unlockLevel} 后即可解锁"
                                            affordable -> {
                                                if (profileStore.buyPearlItem(item.id)) {
                                                    celebrate = true
                                                    SoundEffectManager.playCelebrate(context)
                                                    toast = "获得并换上「${item.name}」！"
                                                }
                                            }
                                            else -> toast = "还差 ${item.costStars - spendable} ⭐，再去玩一节课吧"
                                        }
                                    }
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PearlCosmeticThumbnail(
                                    item = item,
                                    size = 64.dp
                                )
                                Text(item.name, fontFamily = PearlDisplayFont, fontSize = 15.sp, color = Ink.InkPrimary)
                                Text(
                                    item.description,
                                    fontFamily = PearlBodyFont,
                                    fontSize = 11.sp,
                                    color = Ink.InkSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            when {
                                                equipped -> Ink.MintFelt
                                                owned -> Ink.SkyPaper
                                                !unlocked -> Ink.PaperFoldBack
                                                affordable -> Ink.ButterTape
                                                else -> Ink.PaperSheetWarm
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = when {
                                            equipped -> "✓ 已装扮"
                                            owned -> "换上"
                                            !unlocked -> "Lv.${item.unlockLevel} 解锁"
                                            else -> "${item.costStars} ⭐ 兑换"
                                        },
                                        fontFamily = PearlDisplayFont,
                                        fontSize = 12.sp,
                                        color = if (!owned && (!affordable || !unlocked)) Ink.InkSecondary else Ink.InkPrimary
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        toast?.let { msg ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp)
                    .shadow(4.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(Ink.PaperSheetCream)
                    .border(1.5.dp, Ink.ButterTape, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(msg, fontFamily = PearlDisplayFont, fontSize = 14.sp, color = Ink.InkPrimary)
            }
        }
        if (celebrate && LocalAnimationsEnabled.current) {
            ConfettiOverlay(Modifier.fillMaxSize())
        }
    }
}

@Composable
fun PearlFriendPicker(current: PearlFriend, onPick: (PearlFriend) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PearlFriend.entries.forEach { friend ->
            val active = friend == current
            val shape = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier.weight(1f)
                    .clip(shape)
                    .background(if (active) Ink.MintFelt else Ink.PaperSheetWarm)
                    .border(if (active) 2.dp else 1.dp, if (active) Ink.InkPrimary else Ink.PaperFoldBack, shape)
                    .semantics { selected = active }
                    .bouncyClickable(onClickLabel = "选择${friend.title}") { if (!active) onPick(friend) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PearlMascotAvatar(
                    PearlMood.WAVE, 56.dp, animated = false, showBorder = false,
                    companion = PearlCompanionState(friend = friend, equippedOutfitId = PearlCompanionState.OUTFIT_NONE_ID)
                )
                Text(friend.title, fontFamily = PearlDisplayFont, fontSize = 14.sp, color = Ink.InkPrimary)
            }
        }
    }
}
