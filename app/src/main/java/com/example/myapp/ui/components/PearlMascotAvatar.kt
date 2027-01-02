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
import androidx.compose.foundation.layout.absoluteOffset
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.pearl.LocalPearlCompanion
import com.example.myapp.pearl.PEARL_CANVAS
import com.example.myapp.pearl.PearlAvatarResources
import com.example.myapp.pearl.PearlCompanionState
import com.example.myapp.pearl.PearlFriend
import com.example.myapp.pearl.HatSeat
import com.example.myapp.pearl.PinSeat
import com.example.myapp.pearl.pearlPose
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
 * - 每个伙伴和动作有独立着装原画，头饰和别针随姿态定位。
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

    val activeState = companion ?: LocalPearlCompanion.current
    val pose = remember(activeState.friend, mood) { pearlPose(activeState.friend, mood) }
    val layers = pose.dressed(activeState.equippedOutfitId)
    val bodyColorFilter = remember(activeState.equippedSkinId, activeState.friend) {
        PearlAvatarResources.fleeceColorFilter(activeState.skinPalette, activeState.friend)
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
        val ears = if (runAnim && activeState.friend == PearlFriend.RABBIT && size >= 72.dp) {
            Modifier.shellEars(mood, swayState)
        } else Modifier
        Box(Modifier.fillMaxSize().then(ears)) {
            if (showBorder) {
                Image(painterResource(layers.edge), null, Modifier.fillMaxSize())
            }
            Image(
                painterResource(layers.base),
                "${activeState.friend.title} · ${mood.label}",
                Modifier.fillMaxSize()
            )
            if (bodyColorFilter != null) {
                Image(
                    painterResource(layers.fleece), null, Modifier.fillMaxSize(),
                    colorFilter = bodyColorFilter
                )
            }
            PearlPin(pose.pin, activeState.equippedCharmId, size)
        }
        PearlHat(pose.hat, activeState, size)

        // Layer 7: 情绪小特效（仅在较大尺寸或需要情绪表达时轻柔点缀）
        if (showMoodFx && size >= 52.dp) {
            PearlMoodFxOverlay(mood = mood, size = size)
        }
    }
}

// Keep the ears' pivot at the root in the 448 px pose. Overlap the cut by 4 px
// so the wool, its recolour layer and the sticker edge move together without a seam.
private fun Modifier.shellEars(mood: PearlMood, sway: State<Float>) = drawWithCache {
    val unit = size.width / PEARL_CANVAS
    fun ear(x: Int, y: Int, swing: Float, vararg points: Int): Triple<Path, Offset, Float> {
        val mask = Path().apply {
            moveTo(points[0] * unit, points[1] * unit)
            for (i in 2 until points.size step 2) lineTo(points[i] * unit, points[i + 1] * unit)
            close()
        }
        return Triple(mask, Offset(x * unit, y * unit), swing)
    }
    val ears = when (mood) {
        PearlMood.WAVE -> listOf(ear(172, 161, 2.4f, 0,0, 448,0, 448,190, 268,189, 186,165, 95,134, 0,134))
        PearlMood.DANCE -> listOf(ear(191, 150, 0.9f, 0,0, 191,0, 191,281, 0,281))
        PearlMood.LISTEN -> listOf(
            ear(138, 172, 2.5f, 0,0, 138,0, 138,242, 0,242),
            ear(310, 173, -2.5f, 310,0, 448,0, 448,240, 310,240)
        )
        PearlMood.CHEER -> listOf(
            ear(153, 155, 1.9f, 0,0, 216,0, 216,142, 33,187, 0,187),
            ear(278, 155, -1.9f, 223,0, 448,0, 448,186, 223,141)
        )
        PearlMood.GUIDE -> listOf(ear(322, 171, -2.2f, 322,0, 448,0, 448,255, 322,255))
        PearlMood.THINK, PearlMood.SLEEP -> emptyList()
    }
    val cut = Path().apply {
        for ((mask, pivot) in ears) {
            val overlap = when (mood) {
                PearlMood.DANCE -> Offset(-6f, 0f)
                PearlMood.LISTEN, PearlMood.GUIDE -> Offset(if (pivot.x < size.width / 2) -4f else 4f, 0f)
                else -> Offset(0f, -4f)
            }
            addPath(mask, overlap * unit)
        }
    }
    onDrawWithContent {
        if (ears.isEmpty()) {
            drawContent()
        } else {
            for ((mask, pivot, swing) in ears) {
                rotate(swing * sway.value, pivot) {
                    clipPath(mask) { this@onDrawWithContent.drawContent() }
                }
            }
            clipPath(cut, ClipOp.Difference) { this@onDrawWithContent.drawContent() }
        }
    }
}

@Composable
private fun PearlHat(seat: HatSeat, state: PearlCompanionState, size: Dp) {
    val id = state.equippedHatId
    val hat = PearlAvatarResources.accessoryDrawableRes(id) ?: return
    val ribbon = id == "hat_bow" || id == "hat_bunny"
    val width = when (id) {
        "hat_straw" -> when (state.friend) {
            PearlFriend.RABBIT -> 159
            PearlFriend.JOEY -> 138
            PearlFriend.OTTER -> 146
        }
        "hat_crown" -> 108
        "hat_bunny" -> 86
        else -> 98
    }
    val x = if (ribbon) seat.ribbonX else seat.x
    val y = if (ribbon) seat.ribbonY - 8 else seat.y - 22
    PearlAccessory(hat, size, x, y, width, seat.tilt)
}

// Draw the pin inside the moving ear layer. A hat stays on the head.
@Composable
private fun PearlPin(seat: PinSeat, id: String, size: Dp) {
    val pin = PearlAvatarResources.accessoryDrawableRes(id) ?: return
    val width = if (id == "charm_star") 74 else 66
    PearlAccessory(pin, size, seat.x, seat.y, width, seat.tilt)
}

@Composable
private fun PearlAccessory(res: Int, size: Dp, x: Int, y: Int, width: Int, tilt: Int) {
    val unit = size / PEARL_CANVAS
    Box(Modifier.size(size)) {
        Image(
            painterResource(res), null,
            Modifier.absoluteOffset(unit * (x - width / 2f), unit * (y - width / 2f))
                .size(unit * width)
                .rotate(tilt.toFloat())
        )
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
                drawSparkleCross(Offset(w * 0.895f, h * 0.16f), w * 0.052f, Color(0xFFF6C644))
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
