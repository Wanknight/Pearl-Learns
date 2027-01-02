package com.example.myapp.pearl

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.components.PearlMood
import com.example.myapp.ui.theme.CraftedPalette as Ink
import com.example.myapp.ui.theme.LocalAnimationsEnabled
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont

/**
 * 小珍珠成长阶段进化光环（随 Lv1~2 萌芽期 / Lv3~4 探索期 / Lv5~6 闪耀期逐级点亮）。
 */
@Composable
fun PearlEvolutionAura(
    companion: PearlCompanionState,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val animEnabled = LocalAnimationsEnabled.current
    val pulse = if (animEnabled) {
        rememberInfiniteTransition(label = "pearlEvoAura").animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "auraPulse"
        ).value
    } else 1f

    val stage = companion.growthStage
    val skin = companion.skinPalette
    val levelAura = companion.levelSpec.auraColor

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // 柔和羊毛毡皮肤底座光晕
            drawCircle(
                color = skin.auraColor.copy(alpha = 0.92f),
                radius = r * 0.92f,
                center = center
            )
            // 成长等级外环
            drawCircle(
                color = levelAura,
                radius = r * 0.94f,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )
            // 探索期 & 闪耀期：手缝虚线光环
            if (stage.showStitchedHalo) {
                drawCircle(
                    color = skin.ringColor.copy(alpha = 0.85f),
                    radius = r * 0.84f,
                    center = center,
                    style = Stroke(
                        width = 1.8.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )
            }
            // 闪耀期：双层暖金星芒光环
            if (stage.showCrownGlow) {
                drawCircle(
                    color = Color(0xFFF6C644).copy(alpha = 0.45f),
                    radius = r * 0.98f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            // 探索期及以上：两侧柔光小星点
            if (stage.showSparkles) {
                val starColor = if (stage.showCrownGlow) Color(0xFFF2B632) else Color(0xFFE6A57E)
                val starSize = r * 0.09f
                listOf(
                    Offset(center.x - r * 0.82f, center.y - r * 0.34f),
                    Offset(center.x + r * 0.82f, center.y - r * 0.34f)
                ).forEach { pt ->
                    drawLine(
                        color = starColor,
                        start = Offset(pt.x, pt.y - starSize),
                        end = Offset(pt.x, pt.y + starSize),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = starColor,
                        start = Offset(pt.x - starSize, pt.y),
                        end = Offset(pt.x + starSize, pt.y),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

/**
 * 衣橱卡片里的真实毛毡缩略图（替代生硬的系统 Emoji）。
 */
@Composable
fun PearlCosmeticThumbnail(
    item: PearlCosmeticItem,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val layers = remember { PearlAvatarResources.moodLayers(PearlMood.WAVE) }
    val accRes = remember(item.id) { PearlAvatarResources.accessoryDrawableRes(item.id) }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                if (item.slot == PearlCosmeticSlot.BACKDROP) item.previewColor
                else Ink.PaperSheetWarm
            )
            .border(2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when (item.slot) {
            PearlCosmeticSlot.SKIN -> {
                val palette = PearlCompanionCatalog.skinPaletteFor(item.id)
                val filter = remember(item.id) { PearlAvatarResources.skinBodyColorFilter(palette) }
                Box(modifier = Modifier.size(size * 0.94f)) {
                    Image(
                        painter = painterResource(id = layers.outlineRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    Image(
                        painter = painterResource(id = layers.bodyRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        colorFilter = filter,
                        modifier = Modifier.fillMaxSize()
                    )
                    Image(
                        painter = painterResource(id = layers.faceRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            PearlCosmeticSlot.HAT, PearlCosmeticSlot.OUTFIT, PearlCosmeticSlot.CHARM -> {
                if (accRes != null) {
                    // 放大裁切预览区域，让帽子/衣服/配饰在卡片里清晰饱满
                    Box(modifier = Modifier.size(size * 0.96f)) {
                        Image(
                            painter = painterResource(id = layers.bodyRes),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            alpha = 0.28f,
                            modifier = Modifier.fillMaxSize()
                        )
                        Image(
                            painter = painterResource(id = accRes),
                            contentDescription = item.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Text(item.emoji, fontSize = (size.value * 0.42f).sp)
                }
            }
            PearlCosmeticSlot.BACKDROP -> {
                Box(modifier = Modifier.size(size * 0.72f)) {
                    Image(
                        painter = painterResource(id = layers.outlineRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    Image(
                        painter = painterResource(id = layers.bodyRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    Image(
                        painter = painterResource(id = layers.faceRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

/**
 * 统一「小珍珠伴学引导卡」（课程指引 / 学习进度 / 情况测评 / 常见问题解惑 共用组件）。
 * 自动同步宝宝在成长屋中给小珍珠换上的皮肤、头饰、服饰、配饰与等级光环。
 */
@Composable
fun PearlGuideCard(
    role: PearlGuideRole,
    mood: PearlMood,
    message: String,
    companion: PearlCompanionState = PearlCompanionState(),
    title: String? = null,
    avatarSize: Dp = 74.dp,
    modifier: Modifier = Modifier,
    actionContent: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = shape,
                ambientColor = Ink.UmberShadow.copy(alpha = 0.16f),
                spotColor = Ink.UmberShadow.copy(alpha = 0.16f)
            )
            .clip(shape)
            .background(Ink.PaperSheetWarm)
            .border(1.5.dp, Ink.PaperFoldBack, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PearlDressedAvatar(
                mood = mood,
                companion = companion,
                size = avatarSize,
                showLevelBadge = false
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(role.accentColor)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${role.badgeText} · Lv.${companion.level}",
                        fontFamily = PearlDisplayFont,
                        fontSize = 11.sp,
                        color = Ink.InkPrimary
                    )
                }
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        fontFamily = PearlDisplayFont,
                        fontSize = 16.sp,
                        color = Ink.InkPrimary
                    )
                }
                Text(
                    text = message,
                    fontFamily = PearlBodyFont,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = Ink.InkSecondary,
                    textAlign = TextAlign.Start
                )
            }
        }
        actionContent?.invoke()
    }
}
