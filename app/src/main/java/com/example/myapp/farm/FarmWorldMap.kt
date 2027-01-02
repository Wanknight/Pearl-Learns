package com.example.myapp.farm

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.myapp.profile.ChildProfile
import com.example.myapp.ui.components.bouncyClickable
import com.example.myapp.ui.theme.CraftedPalette as Ink
import com.example.myapp.ui.theme.LocalAnimationsEnabled
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont

/** 农场 4 大分区（驱动图鉴筛选与农场大地图坐标分布）。 */
enum class FarmHabitat(val id: String, val label: String, val emoji: String) {
    POND("pond", "池塘边", "💧"),
    MEADOW("meadow", "青草地", "🌾"),
    BARN("barn", "红谷仓", "🏠"),
    YARD("yard", "小院子", "🌼")
}

/** 动物图鉴 3 级解锁状态。 */
enum class FarmMasteryTier(val label: String) {
    LOCKED("未遇见"),
    MET("已遇见"),
    FRIEND("好朋友")
}

fun FarmAnimal.masteryTier(profile: ChildProfile): FarmMasteryTier = when {
    soloCourse.badgeId in profile.unlockedStickers -> FarmMasteryTier.FRIEND
    id in profile.farmJournal.discovered -> FarmMasteryTier.MET
    else -> FarmMasteryTier.LOCKED
}

private data class MapPin(
    val animalId: String,
    val xFraction: Float,
    val yFraction: Float
)

private val farmMapPins = listOf(
    // 💧 池塘边（左下）
    MapPin("duck", 0.22f, 0.72f),
    MapPin("frog", 0.41f, 0.80f),
    // 🌾 青草地（中左/中央）
    MapPin("cow", 0.22f, 0.36f),
    MapPin("horse", 0.46f, 0.30f),
    MapPin("pig", 0.36f, 0.52f),
    // 🏠 红谷仓（右上）
    MapPin("sheep", 0.62f, 0.39f),
    MapPin("rooster", 0.84f, 0.47f),
    // 🌼 小院子（右下）
    MapPin("dog", 0.70f, 0.72f),
    MapPin("cat", 0.85f, 0.82f)
)

/**
 * 农场动物大地图（复用手作 WebP 分层场景 + 虚线小路 + 根据图鉴进度实时点亮动物）。
 */
@Composable
fun FarmWorldMap(
    profile: ChildProfile,
    onSelectAnimal: (FarmAnimal) -> Unit,
    onPlayCourse: (FarmCourseId) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bg = remember { FarmSpriteLoader.load(context, "farm_bg_meadow") }
    val animEnabled = LocalAnimationsEnabled.current
    val bob = if (animEnabled) {
        rememberInfiniteTransition(label = "mapBob").animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(tween(1700, easing = EaseInOutSine), RepeatMode.Reverse),
            label = "bob"
        ).value
    } else 0f

    val metCount = farmAnimals.count { it.masteryTier(profile) != FarmMasteryTier.LOCKED }
    val friendCount = farmAnimals.count { it.masteryTier(profile) == FarmMasteryTier.FRIEND }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Ink.ButterTape.copy(alpha = 0.85f))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "🗺️ 点亮 $metCount / ${farmAnimals.size} 只",
                fontFamily = PearlDisplayFont,
                fontSize = 14.sp,
                color = Ink.InkPrimary
            )
            Text(
                "⭐ 好朋友 $friendCount / ${farmAnimals.size}",
                fontFamily = PearlDisplayFont,
                fontSize = 14.sp,
                color = Ink.InkPrimary
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(440.dp)
                .shadow(4.dp, RoundedCornerShape(26.dp))
                .clip(RoundedCornerShape(26.dp))
                .background(Ink.MintFelt)
                .border(2.dp, Ink.PaperSheetCream, RoundedCornerShape(26.dp))
        ) {
            val mapW = maxWidth
            val mapH = maxHeight

            // 背景：柔和手作草坡
            if (bg != null) {
                Image(bg, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            // 分区色块 + 虚线手绘小路
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // 柔和分区垫色
                drawCircle(Color(0xFFCCE6F2).copy(alpha = 0.62f), w * 0.28f, Offset(w * 0.26f, h * 0.78f)) // 池塘
                drawCircle(Color(0xFFE3F2E5).copy(alpha = 0.55f), w * 0.31f, Offset(w * 0.34f, h * 0.39f)) // 草地
                drawCircle(Color(0xFFF6DFCF).copy(alpha = 0.55f), w * 0.26f, Offset(w * 0.79f, h * 0.36f)) // 谷仓
                drawCircle(Color(0xFFFAF0D7).copy(alpha = 0.60f), w * 0.26f, Offset(w * 0.77f, h * 0.78f)) // 小院

                // 串起四大分区的奶白虚线小路
                val path = Path().apply {
                    moveTo(w * 0.24f, h * 0.72f)
                    cubicTo(w * 0.28f, h * 0.52f, w * 0.36f, h * 0.45f, w * 0.48f, h * 0.34f)
                    cubicTo(w * 0.62f, h * 0.26f, w * 0.70f, h * 0.30f, w * 0.77f, h * 0.40f)
                    cubicTo(w * 0.80f, h * 0.56f, w * 0.78f, h * 0.66f, w * 0.76f, h * 0.78f)
                    cubicTo(w * 0.58f, h * 0.82f, w * 0.46f, h * 0.80f, w * 0.36f, h * 0.76f)
                }
                drawPath(
                    path = path,
                    color = Ink.PaperSheetCream.copy(alpha = 0.92f),
                    style = Stroke(
                        width = 6.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
                    )
                )
            }

            // 装饰道具贴图（池塘 + 红谷仓 + 花草丛）
            PaperSprite(
                "prop_pond",
                Modifier
                    .size(124.dp)
                    .offset(x = mapW * 0.08f, y = mapH * 0.67f)
                    .alpha(0.92f)
            )
            PaperSprite(
                "prop_barn_front",
                Modifier
                    .size(98.dp)
                    .offset(x = mapW * 0.65f, y = mapH * 0.14f)
                    .alpha(0.96f)
            )
            PaperSprite(
                "prop_bush_front",
                Modifier
                    .size(86.dp)
                    .offset(x = mapW * 0.05f, y = mapH * 0.43f)
                    .alpha(0.90f)
            )
            PaperSprite(
                "prop_bush_front",
                Modifier
                    .size(72.dp)
                    .offset(x = mapW * 0.53f, y = mapH * 0.79f)
                    .alpha(0.85f)
            )

            // 4 个分区纸胶带标签
            MapZoneLabel("💧 池塘边", Modifier.offset(x = mapW * 0.06f, y = mapH * 0.88f))
            MapZoneLabel("🌾 青草地", Modifier.offset(x = mapW * 0.08f, y = mapH * 0.14f))
            MapZoneLabel("🏠 红谷仓", Modifier.offset(x = mapW * 0.64f, y = mapH * 0.07f))
            MapZoneLabel("🌼 小院子", Modifier.offset(x = mapW * 0.64f, y = mapH * 0.88f))

            // 9 只动物贴图点位（按图鉴状态解锁）
            farmMapPins.forEachIndexed { idx, pin ->
                val animal = findFarmAnimal(pin.animalId)
                val tier = animal.masteryTier(profile)
                val pinSize = 72.dp
                val offsetX = (mapW * pin.xFraction) - pinSize / 2
                val offsetY = (mapH * pin.yFraction) - pinSize / 2

                Box(
                    modifier = Modifier
                        .offset(x = offsetX, y = offsetY)
                        .size(pinSize)
                        .graphicsLayer {
                            if (tier == FarmMasteryTier.FRIEND && animEnabled) {
                                translationY = if (idx % 2 == 0) bob else -bob
                            }
                        }
                        .bouncyClickable(onClickLabel = animal.name, playSound = false) {
                            onSelectAnimal(animal)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val ringColor = when (tier) {
                        FarmMasteryTier.FRIEND -> Ink.ButterTape
                        FarmMasteryTier.MET -> Ink.PaperSheetCream
                        FarmMasteryTier.LOCKED -> Ink.PaperSheetWarm.copy(alpha = 0.72f)
                    }
                    val borderColor = when (tier) {
                        FarmMasteryTier.FRIEND -> Ink.TerracottaHero
                        FarmMasteryTier.MET -> Ink.MintFelt
                        FarmMasteryTier.LOCKED -> Ink.InkSecondary.copy(alpha = 0.35f)
                    }
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .shadow(if (tier == FarmMasteryTier.LOCKED) 1.dp else 4.dp, CircleShape)
                            .clip(CircleShape)
                            .background(ringColor)
                            .border(2.dp, borderColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (tier == FarmMasteryTier.LOCKED) {
                            Text("?", fontFamily = PearlDisplayFont, fontSize = 24.sp, color = Ink.InkSecondary)
                        } else {
                            PaperSprite(
                                "char_${animal.id}_" + if (tier == FarmMasteryTier.FRIEND) "happy" else "idle",
                                Modifier.size(52.dp),
                                animal.name
                            )
                        }
                    }
                    if (tier == FarmMasteryTier.FRIEND) {
                        Text(
                            "⭐",
                            fontSize = 14.sp,
                            modifier = Modifier.align(Alignment.TopEnd).offset(x = (-2).dp, y = 2.dp)
                        )
                    }
                    Text(
                        text = if (tier == FarmMasteryTier.LOCKED) "待解锁" else animal.name,
                        fontFamily = PearlDisplayFont,
                        fontSize = 10.sp,
                        color = if (tier == FarmMasteryTier.LOCKED) Ink.InkSecondary else Ink.InkPrimary,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Ink.PaperSheetCream.copy(alpha = 0.92f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }

        val nextLocked = farmAnimals.firstOrNull { it.masteryTier(profile) == FarmMasteryTier.LOCKED }
            ?: farmAnimals.firstOrNull { it.masteryTier(profile) != FarmMasteryTier.FRIEND }
        if (nextLocked != null) {
            val isMystery = nextLocked.masteryTier(profile) == FarmMasteryTier.LOCKED
            FarmButton(
                if (isMystery) "▶ 去点亮下一位神秘朋友"
                else "▶ 去成为好朋友：${nextLocked.name}（${nextLocked.soloCourse.title}）",
                Modifier.fillMaxWidth(),
                Ink.MintFelt
            ) { onPlayCourse(nextLocked.soloCourse) }
        } else {
            FarmLabel("🎉 哇！整个农场 9 位朋友全部点亮啦！", Ink.ButterTape, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun MapZoneLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontFamily = PearlDisplayFont,
        fontSize = 11.sp,
        color = Ink.InkPrimary,
        modifier = modifier
            .shadow(2.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(Ink.PaperSheetCream.copy(alpha = 0.92f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

/**
 * 动物图鉴详情卡（图鉴页 & 农场大地图共用）。
 */
@Composable
internal fun FarmAnimalDetailDialog(
    animal: FarmAnimal,
    tier: FarmMasteryTier,
    onPlaySound: () -> Unit,
    onPlayDemo: () -> Unit,
    onStartCourse: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(6.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(Ink.PaperSheetCream)
                .border(2.dp, if (tier == FarmMasteryTier.FRIEND) Ink.ButterTape else Ink.MintFelt, RoundedCornerShape(28.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${animal.habitat.emoji} ${animal.habitat.label}",
                    fontFamily = PearlBodyFont,
                    fontSize = 12.sp,
                    color = Ink.InkSecondary,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Ink.PaperSheetWarm).padding(horizontal = 8.dp, vertical = 3.dp)
                )
                Text(
                    if (tier == FarmMasteryTier.FRIEND) "⭐ ${tier.label}" else tier.label,
                    fontFamily = PearlDisplayFont,
                    fontSize = 12.sp,
                    color = Ink.InkPrimary,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(
                        if (tier == FarmMasteryTier.FRIEND) Ink.ButterTape else Ink.MintFelt
                    ).padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            if (tier == FarmMasteryTier.LOCKED) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .background(Ink.PaperSheetWarm)
                        .border(2.dp, Ink.InkSecondary.copy(alpha = 0.30f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("?", fontFamily = PearlDisplayFont, fontSize = 48.sp, color = Ink.InkSecondary)
                }
                Text(
                    "神秘农场朋友",
                    fontFamily = PearlDisplayFont,
                    fontSize = 20.sp,
                    color = Ink.InkPrimary
                )
                Text(
                    "去玩这一节神秘课程就能点亮 TA 哦！",
                    fontFamily = PearlBodyFont,
                    fontSize = 14.sp,
                    color = Ink.InkSecondary,
                    textAlign = TextAlign.Center
                )
                FarmButton("▶ 去玩神秘课程", Modifier.fillMaxWidth(), Ink.MintFelt, onClick = onStartCourse)
                FarmButton("关 闭", Modifier.fillMaxWidth(), Ink.PaperSheetWarm, onClick = onDismiss)
            } else {
                PaperSprite(
                    "char_${animal.id}_" + if (tier == FarmMasteryTier.FRIEND) "happy" else "idle",
                    Modifier.size(128.dp),
                    animal.name
                )
                Text(
                    "${animal.english} · ${animal.name}",
                    fontFamily = PearlDisplayFont,
                    fontSize = 22.sp,
                    color = Ink.InkPrimary
                )
                Text(
                    "亲子动作：${animal.action}",
                    fontFamily = PearlBodyFont,
                    fontSize = 14.sp,
                    color = Ink.InkSecondary,
                    textAlign = TextAlign.Center
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FarmButton("🔊 听叫声+英语", Modifier.weight(1f), Ink.ButterTape, onClick = onPlaySound)
                    FarmButton("🤲 听动作示范", Modifier.weight(1f), Ink.SkyPaper, onClick = onPlayDemo)
                }
                FarmButton("▶ 再玩「${animal.soloCourse.title}」", Modifier.fillMaxWidth(), Ink.MintFelt, onClick = onStartCourse)
                FarmButton("关 闭", Modifier.fillMaxWidth(), Ink.PaperSheetWarm, onClick = onDismiss)
            }
        }
    }
}
