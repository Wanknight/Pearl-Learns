package com.example.myapp.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.PearlBodyFont
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapp.R
import com.example.myapp.ui.theme.LocalAnimationsEnabled

enum class PearlMood {
    WAVE,
    DANCE,
    LISTEN,
    CHEER,
    SLEEP
}

/**
 * 品牌伴学 IP 角色「小珍珠 Pearl」统一组件
 * - 动画状态延后至 graphicsLayer 绘制阶段读取，零 60fps 组合阶段重排开销
 * - 尊重 LocalAnimationsEnabled 开关
 */
@Composable
fun PearlMascotAvatar(
    mood: PearlMood,
    size: Dp = 96.dp,
    modifier: Modifier = Modifier,
    showBorder: Boolean = true,
    animated: Boolean = true
) {
    val globalAnimEnabled = LocalAnimationsEnabled.current
    val runAnim = animated && globalAnimEnabled
    val density = LocalDensity.current

    val drawableRes = when (mood) {
        PearlMood.WAVE -> R.drawable.pearl_wave
        PearlMood.DANCE -> R.drawable.pearl_dance
        PearlMood.LISTEN -> R.drawable.pearl_listen
        PearlMood.CHEER -> R.drawable.pearl_dance
        PearlMood.SLEEP -> R.drawable.pearl_wave
    }

    val bobState: State<Float>
    val scaleState: State<Float>
    if (runAnim) {
        val transition = rememberInfiniteTransition(label = "pearlMascot")
        bobState = transition.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (mood == PearlMood.DANCE || mood == PearlMood.CHEER) 900 else 1800,
                    easing = EaseInOutSine
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pearlBob"
        )
        scaleState = transition.animateFloat(
            initialValue = 0.98f,
            targetValue = if (mood == PearlMood.CHEER) 1.05f else 1.02f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (mood == PearlMood.CHEER) 850 else 2000,
                    easing = EaseInOutSine
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pearlScale"
        )
    } else {
        bobState = remember { mutableFloatStateOf(0f) }
        scaleState = remember { mutableFloatStateOf(1f) }
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = with(density) { bobState.value.dp.toPx() }
                val s = scaleState.value
                scaleX = s
                scaleY = s
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = "小珍珠 Pearl",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = if (showBorder) 5.dp else 0.dp,
                    shape = CircleShape,
                    ambientColor = CraftedPalette.UmberShadow.copy(alpha = 0.25f),
                    spotColor = CraftedPalette.UmberShadow.copy(alpha = 0.25f)
                )
                .clip(CircleShape)
                .then(
                    if (showBorder) {
                        Modifier.border(
                            width = 3.5.dp,
                            color = Color.White,
                            shape = CircleShape
                        )
                    } else {
                        Modifier
                    }
                )
        )

        if (mood == PearlMood.CHEER) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = Color(0xFFFFC107),
                modifier = Modifier
                    .size(size * 0.28f)
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
            )
        } else if (mood == PearlMood.SLEEP) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CraftedPalette.LavenderPaper)
                    .border(1.5.dp, Color.White, RoundedCornerShape(10.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Zzz",
                    fontFamily = PearlBodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = CraftedPalette.InkPrimary
                )
            }
        }
    }
}
