package com.example.myapp.tpr.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.profile.ChildProfile
import com.example.myapp.runtime.ActionIllustrationType
import com.example.myapp.runtime.OrigamiVocabIllustration
import com.example.myapp.runtime.TprIllustrationResolver
import com.example.myapp.runtime.Week1ActionIllustration
import com.example.myapp.ui.components.CardSize
import com.example.myapp.ui.components.PictureBookBaseCard
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.components.SoundEffectManager
import com.example.myapp.ui.components.WashiTapeBadge
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont

data class OrigamiStickerSpec(
    val stickerId: String,
    val legacyAliasId: String,
    val stageLabel: String,
    val weekNumber: Int,
    val commandKey: String,
    val titleZh: String,
    val phraseEn: String
)

object OrigamiStickerCatalog {
    val allStickers: List<OrigamiStickerSpec> = listOf(
        OrigamiStickerSpec("sticker_S1_w1", "sticker_w1", "萌芽岛", 1, "clap", "开心拍手印章", "Clap your hands!"),
        OrigamiStickerSpec("sticker_S1_w2", "sticker_w2", "萌芽岛", 2, "finger", "灵巧小手指", "One little finger!"),
        OrigamiStickerSpec("sticker_S1_w3", "sticker_w3", "萌芽岛", 3, "head", "摸摸小脑袋", "Head, shoulders, knees & toes!"),
        OrigamiStickerSpec("sticker_S1_w4", "sticker_w4", "萌芽岛", 4, "turn-around", "旋转小陀螺", "Turn around!"),
        OrigamiStickerSpec("sticker_S1_w5", "sticker_w5", "萌芽岛", 5, "shoes", "穿鞋出门啦", "Put on your shoes!"),
        OrigamiStickerSpec("sticker_S1_w6", "sticker_w6", "萌芽岛", 6, "bath", "泡泡洗香香", "Can you wash your hair?"),
        OrigamiStickerSpec("sticker_S1_w7", "sticker_w7", "萌芽岛", 7, "hat", "黄色小礼帽", "Put on your hat!"),
        OrigamiStickerSpec("sticker_S1_w8", "sticker_w8", "萌芽岛", 8, "walk", "快乐小脚丫", "Walking, walking, hop hop hop!"),
        OrigamiStickerSpec("sticker_S1_w9", "sticker_w9", "萌芽岛", 9, "open", "小手开花啦", "Open, shut them!"),
        OrigamiStickerSpec("sticker_S2_w1", "sticker_w10", "联动岛", 1, "stamp", "跟着小队长", "Follow me! 1, 2, 3!"),
        OrigamiStickerSpec("sticker_S2_w2", "sticker_w11", "联动岛", 2, "scarf", "温暖蓝围巾", "Put on your scarf!"),
        OrigamiStickerSpec("sticker_S3_w1", "sticker_w12", "爆发岛", 1, "cow", "农场折纸小牛", "With a moo moo here!"),
        OrigamiStickerSpec("sticker_S3_w2", "sticker_w13", "爆发岛", 2, "monkey", "蹦跳小猴子", "Five little monkeys!"),
        OrigamiStickerSpec("sticker_S3_w3", "sticker_w14", "爆发岛", 3, "duck", "嘎嘎黄小鸭", "With a quack quack here!"),
        OrigamiStickerSpec("sticker_S4_w1", "sticker_w15", "表达岛", 1, "circle", "手拉手圆圈", "Make a circle, big big big!"),
        OrigamiStickerSpec("sticker_S4_w2", "sticker_w16", "表达岛", 2, "apple", "脆脆红苹果", "Yummy red apple!")
    )

    fun isUnlocked(spec: OrigamiStickerSpec, profile: ChildProfile): Boolean {
        if (profile.unlockedStickers.any {
                it.equals(spec.stickerId, ignoreCase = true) ||
                    it.equals(spec.legacyAliasId, ignoreCase = true)
            }
        ) {
            return true
        }
        return spec.stickerId == "sticker_S1_w1" && profile.totalStars > 0
    }

    fun findForWeek(stageId: String, weekNumber: Int): OrigamiStickerSpec {
        val exactId = "sticker_${stageId.uppercase()}_w$weekNumber"
        return allStickers.firstOrNull { it.stickerId.equals(exactId, ignoreCase = true) }
            ?: allStickers.firstOrNull { it.weekNumber == weekNumber }
            ?: allStickers.first()
    }
}

@Composable
fun StickerBookScreen(
    childProfile: ChildProfile,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var activeSticker by remember { mutableStateOf<OrigamiStickerSpec?>(null) }

    val unlockedCount = remember(childProfile) {
        OrigamiStickerCatalog.allStickers.count { OrigamiStickerCatalog.isUnlocked(it, childProfile) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        tint = PictureBookUiConstants.TEXT_COLOR
                    )
                }
                Column(modifier = Modifier.padding(start = 4.dp)) {
                    Text(
                        text = "${childProfile.babyNickname}的折纸贴纸册",
                        fontSize = 23.sp,
                        fontFamily = PearlDisplayFont,
                        color = PictureBookUiConstants.TEXT_COLOR
                    )
                    Text(
                        text = "每完成一节小课堂，就能收集新折纸徽章",
                        fontSize = 14.sp,
                        fontFamily = PearlBodyFont,
                        color = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                    )
                }
            }

            WashiTapeBadge(
                text = "已集 $unlockedCount/${OrigamiStickerCatalog.allStickers.size}",
                tapeColor = CraftedPalette.ButterTape
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            contentPadding = PaddingValues(bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(OrigamiStickerCatalog.allStickers, key = { it.stickerId }) { spec ->
                val unlocked = OrigamiStickerCatalog.isUnlocked(spec, childProfile)
                val meta = remember(spec.commandKey) { TprIllustrationResolver.resolveMeta(spec.commandKey) }

                PictureBookBaseCard(
                    size = CardSize.MEDIUM,
                    paperColor = if (unlocked) CraftedPalette.PaperSheetWarm else CraftedPalette.PaperFoldBack.copy(alpha = 0.65f),
                    onClick = if (unlocked) {
                        {
                            SoundEffectManager.playSparkle(context, ascendingStep = 2)
                            activeSticker = spec
                        }
                    } else null
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(
                                    if (unlocked) meta.accentColor.copy(alpha = 0.8f)
                                    else CraftedPalette.CardboardFlute
                                )
                                .border(3.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (unlocked) {
                                if (meta.illustrationType != ActionIllustrationType.NONE) {
                                    Week1ActionIllustration(
                                        type = meta.illustrationType,
                                        isPlaying = false,
                                        size = 86.dp
                                    )
                                } else {
                                    OrigamiVocabIllustration(
                                        kind = meta.origamiKind,
                                        isPlaying = false,
                                        size = 84.dp
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "未解锁",
                                    tint = PictureBookUiConstants.TEXT_COLOR_SECONDARY.copy(alpha = 0.55f),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = spec.titleZh,
                            fontFamily = PearlDisplayFont,
                            fontSize = 16.sp,
                            color = PictureBookUiConstants.TEXT_COLOR,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.alpha(if (unlocked) 1f else 0.65f)
                        )

                        Text(
                            text = if (unlocked) spec.phraseEn else "${spec.stageLabel} · 第${spec.weekNumber}周解锁",
                            fontFamily = PearlBodyFont,
                            fontWeight = if (unlocked) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 14.sp,
                            color = if (unlocked) PictureBookUiConstants.ACCENT_TEXT_COLOR else PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }

    activeSticker?.let { spec ->
        val meta = TprIllustrationResolver.resolveMeta(spec.commandKey)
        AlertDialog(
            onDismissRequest = { activeSticker = null },
            containerColor = PictureBookUiConstants.CARD_SURFACE,
            title = {
                Text(
                    text = spec.titleZh,
                    fontFamily = PearlDisplayFont,
                    color = PictureBookUiConstants.TEXT_COLOR
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .clip(CircleShape)
                            .background(meta.accentColor)
                            .border(3.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (meta.illustrationType != ActionIllustrationType.NONE) {
                            Week1ActionIllustration(
                                type = meta.illustrationType,
                                isPlaying = true,
                                size = 118.dp
                            )
                        } else {
                            OrigamiVocabIllustration(
                                kind = meta.origamiKind,
                                isPlaying = true,
                                size = 116.dp
                            )
                        }
                    }
                    Text(
                        text = spec.phraseEn,
                        fontFamily = PearlBodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = PictureBookUiConstants.ACCENT_TEXT_COLOR,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "亲子小互动：${meta.parentTip}",
                        fontFamily = PearlBodyFont,
                        fontSize = 15.sp,
                        color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { activeSticker = null }) {
                    Text("太棒啦", fontFamily = PearlDisplayFont, color = PictureBookUiConstants.ACCENT_TEXT_COLOR)
                }
            }
        )
    }
}
