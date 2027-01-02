package com.example.myapp.ui.components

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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.pearl.PearlAvatarResources
import com.example.myapp.pearl.PearlCompanionState
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.LocalAnimationsEnabled
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont

enum class PearlMood(val label: String) {
    WAVE("挥手"),
    DANCE("跳舞"),
    LISTEN("倾听"),
    CHEER("开心"),
    SLEEP("晚安"),
    THINK("思考"),
    GUIDE("指引")
}

/**
 * 品牌伴学 IP 角色「小珍珠 Pearl」统一分层渲染组件
 * - 采用与农场毛毡贴图一致的手工羊毛毡 + 暖奶白剪纸贴纸风格
 * - 三层分离渲染：暖白剪纸外框 / 独立可换肤身体层 / 独立五官缝线层 + 可插拔服饰头饰配饰层
 * - 动画状态延后至 graphicsLayer 绘制阶段读取，零 60fps 组合阶段重排开销
 * - 尊重 LocalAnimationsEnabled 开关
 */
@Composable
fun PearlMascotAvatar(
    mood: PearlMood,
    size: Dp = 96.dp,
    modifier: Modifier = Modifier,
    showBorder: Boolean = true,
    animated: Boolean = true,
    companion: PearlCompanionState? = null,
    showMoodFx: Boolean = true
) {
    val globalAnimEnabled = LocalAnimationsEnabled.current
    val runAnim = animated && globalAnimEnabled
    val density = LocalDensity.current

    val layers = remember(mood) { PearlAvatarResources.moodLayers(mood) }
    val activeState = companion ?: PearlCompanionState()
    val bodyColorFilter = remember(activeState.equippedSkinId) {
        PearlAvatarResources.skinBodyColorFilter(activeState.skinPalette)
    }
    val outfitRes = remember(activeState.equippedOutfitId) {
        PearlAvatarResources.accessoryDrawableRes(activeState.equippedOutfitId)
    }
    val hatRes = remember(activeState.equippedHatId) {
        PearlAvatarResources.accessoryDrawableRes(activeState.equippedHatId)
    }
    val charmRes = remember(activeState.equippedCharmId) {
        PearlAvatarResources.accessoryDrawableRes(activeState.equippedCharmId)
    }

    val bobState: State<Float>
    val scaleState: State<Float>
    val swayState: State<Float>
    if (runAnim) {
        val transition = rememberInfiniteTransition(label = "pearlMascot")
        bobState = transition.animateFloat(
            initialValue = -2.5f,
            targetValue = if (mood == PearlMood.CHEER || mood == PearlMood.DANCE) 4f else 2.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (mood == PearlMood.DANCE || mood == PearlMood.CHEER) 820 else 1900,
                    easing = EaseInOutSine
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pearlBob"
        )
        scaleState = transition.animateFloat(
            initialValue = 0.985f,
            targetValue = if (mood == PearlMood.CHEER) 1.045f else 1.02f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (mood == PearlMood.CHEER) 820 else 2100,
                    easing = EaseInOutSine
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pearlScale"
        )
        swayState = transition.animateFloat(
            initialValue = if (mood == PearlMood.DANCE) -3.5f else -1.2f,
            targetValue = if (mood == PearlMood.DANCE) 3.5f else 1.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (mood == PearlMood.DANCE) 780 else 2400,
                    easing = EaseInOutSine
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pearlSway"
        )
    } else {
        bobState = remember { mutableFloatStateOf(0f) }
        scaleState = remember { mutableFloatStateOf(1f) }
        swayState = remember { mutableFloatStateOf(0f) }
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = with(density) { bobState.value.dp.toPx() }
                val s = scaleState.value
                scaleX = s
                scaleY = s
                rotationZ = swayState.value
            },
        contentAlignment = Alignment.Center
    ) {
        // Layer 1: 暖奶白剪纸贴纸外轮廓 + 柔和底影（永不被皮肤染色）
        if (showBorder) {
            Image(
                painter = painterResource(id = layers.outlineRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Layer 2: 纯粹可换肤羊毛毡身体层（无白边，换肤丝滑无噪点）
        Image(
            painter = painterResource(id = layers.bodyRes),
            contentDescription = "小珍珠 Pearl",
            contentScale = ContentScale.Fit,
            colorFilter = bodyColorFilter,
            modifier = Modifier.fillMaxSize()
        )

        // Layer 3: 独立五官表情与手缝线层（深可可纽扣眼与双高光始终锐利通透）
        Image(
            painter = painterResource(id = layers.faceRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )

        // 服装与头饰共享姿态旋转矩阵（与身体倾角及轻微上下浮动严格对齐）
        val accessoryModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0.52f)
                rotationZ = layers.accessoryRotationDeg
                translationY = this.size.height * layers.bodyOffsetYFraction
            }

        // Layer 4: 服饰层（如针织蓝围巾、园丁背带裤、手作围裙、勇者披风）
        outfitRes?.let { res ->
            Image(
                painter = painterResource(id = res),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = accessoryModifier
            )
        }

        // Layer 5: 头饰层（如小草帽、红结发箍、兔耳发箍、小皇冠）
        hatRes?.let { res ->
            Image(
                painter = painterResource(id = res),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = accessoryModifier
            )
        }

        // Layer 6: 小配饰层（如向日葵、迷你绘本、牧场小铃铛、星星魔法棒）
        charmRes?.let { res ->
            Image(
                painter = painterResource(id = res),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Layer 7: 情绪小特效（仅在较大尺寸或需要情绪表达时轻柔点缀）
        if (showMoodFx && size >= 52.dp) {
            PearlMoodFxOverlay(mood = mood, size = size)
        }
    }
}

@Composable
private fun PearlMoodFxOverlay(
    mood: PearlMood,
    size: Dp
) {
    when (mood) {
        PearlMood.CHEER -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                drawSparkleCross(Offset(w * 0.14f, h * 0.24f), w * 0.055f, Color(0xFFF6C644))
                drawSparkleCross(Offset(w * 0.86f, h * 0.22f), w * 0.065f, Color(0xFFEC8472))
                drawCircle(Color(0xFF88C8E0), radius = w * 0.022f, center = Offset(w * 0.88f, h * 0.36f))
            }
        }
        PearlMood.DANCE -> {
            Box(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "♪",
                    fontFamily = PearlDisplayFont,
                    fontSize = (size.value * 0.20f).coerceIn(11f, 24f).sp,
                    color = CraftedPalette.TerracottaHero.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (size * 0.06f), y = (size * 0.08f))
                )
            }
        }
        PearlMood.LISTEN -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = (w * 0.022f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
                drawArc(
                    color = Color(0xFF7CB4C9).copy(alpha = 0.78f),
                    startAngle = 140f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(w * 0.03f, h * 0.26f),
                    size = androidx.compose.ui.geometry.Size(w * 0.18f, h * 0.28f),
                    style = stroke
                )
                drawArc(
                    color = Color(0xFF7CB4C9).copy(alpha = 0.50f),
                    startAngle = 140f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(-w * 0.02f, h * 0.21f),
                    size = androidx.compose.ui.geometry.Size(w * 0.24f, h * 0.38f),
                    style = stroke
                )
            }
        }
        PearlMood.SLEEP -> {
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CraftedPalette.LavenderPaper)
                        .border(1.5.dp, Color.White, RoundedCornerShape(10.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Zzz",
                        fontFamily = PearlBodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = (size.value * 0.11f).coerceIn(9f, 13f).sp,
                        color = CraftedPalette.InkPrimary
                    )
                }
            }
        }
        PearlMood.THINK -> {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = 4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(CraftedPalette.ButterTape)
                        .border(1.5.dp, Color.White, RoundedCornerShape(50))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "?",
                        fontFamily = PearlDisplayFont,
                        fontSize = (size.value * 0.14f).coerceIn(10f, 18f).sp,
                        color = CraftedPalette.InkPrimary
                    )
                }
            }
        }
        PearlMood.GUIDE -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                drawSparkleCross(Offset(w * 0.89f, h * 0.34f), w * 0.052f, Color(0xFFF6C644))
            }
        }
        PearlMood.WAVE -> Unit
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSparkleCross(
    center: Offset,
    radius: Float,
    color: Color
) {
    drawLine(
        color = color,
        start = Offset(center.x, center.y - radius),
        end = Offset(center.x, center.y + radius),
        strokeWidth = (radius * 0.42f).coerceAtLeast(2f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(center.x - radius, center.y),
        end = Offset(center.x + radius, center.y),
        strokeWidth = (radius * 0.42f).coerceAtLeast(2f),
        cap = StrokeCap.Round
    )
}
