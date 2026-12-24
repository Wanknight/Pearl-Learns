package com.example.myapp.runtime

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.components.CardSize
import com.example.myapp.ui.components.PictureBookBaseCard
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.components.WashiTapeBadge
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.LocalAnimationsEnabled
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont

private val CachedCardDashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)

/**
 * 绘本水彩印章闪卡：
 * - graphicsLayer 绘制阶段缩放，零 60fps 组合阶段重排
 * - 精准内缩虚线描边与 28dp 圆角完全对齐，无边缘裁切
 */
@Composable
fun PictureBookFlashCard(
    item: SceneItem,
    isPlaying: Boolean,
    isCompleted: Boolean = false,
    bilingualLyric: String? = null,
    modifier: Modifier = Modifier
) {
    val meta = remember(item.commandKey) { TprIllustrationResolver.resolveMeta(item.commandKey) }
    val animationsEnabled = LocalAnimationsEnabled.current

    val iconScaleState: State<Float> = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "flashCardPulse")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = if (isPlaying) 1.08f else 1.02f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isPlaying) 700 else 1800,
                    easing = EaseInOutSine
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "flashIconScale"
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    PictureBookBaseCard(
        modifier = modifier.fillMaxWidth(),
        size = CardSize.LARGE,
        paperColor = CraftedPalette.PaperSheetWarm,
        showDogEar = true
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isCompleted) {
                WashiTapeBadge(
                    text = "⭐ 已掌握",
                    tapeColor = CraftedPalette.MintFelt,
                    inkColor = PictureBookUiConstants.SUCCESS_TEXT_COLOR,
                    modifier = Modifier.align(Alignment.End)
                )
            }

            if (meta.illustrationType != ActionIllustrationType.NONE) {
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .clip(CircleShape)
                        .background(meta.accentColor.copy(alpha = 0.72f))
                        .border(3.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Week1ActionIllustration(
                        type = meta.illustrationType,
                        isPlaying = isPlaying,
                        size = 152.dp
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .graphicsLayer {
                            val s = iconScaleState.value
                            scaleX = s
                            scaleY = s
                        }
                        .clip(CircleShape)
                        .background(meta.accentColor.copy(alpha = 0.75f))
                        .border(3.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    OrigamiVocabIllustration(
                        kind = meta.origamiKind,
                        isPlaying = isPlaying,
                        size = 144.dp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = item.title,
                fontFamily = PearlBodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                color = PictureBookUiConstants.TEXT_COLOR,
                textAlign = TextAlign.Center
            )

            if (item.subtitleCn.isNotBlank()) {
                Text(
                    text = item.subtitleCn,
                    fontFamily = PearlDisplayFont,
                    fontSize = 19.sp,
                    color = PictureBookUiConstants.ACCENT_TEXT_COLOR,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            val resolvedLyric = remember(bilingualLyric, item.lyricLine, item.subtitleCn) {
                val raw = bilingualLyric?.takeIf { it.isNotBlank() }
                if (raw != null) {
                    val lines = raw.lines().map { it.trim() }.filter { it.isNotBlank() }
                    val en = lines.firstOrNull().orEmpty()
                    val zh = lines.drop(1).joinToString(" ").ifBlank { item.subtitleCn }
                    en to zh
                } else if (item.lyricLine.isNotBlank()) {
                    item.lyricLine to item.subtitleCn
                } else {
                    "" to ""
                }
            }

            if (resolvedLyric.first.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(PictureBookUiConstants.SECONDARY_COLOR.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = resolvedLyric.first,
                        fontFamily = PearlBodyFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = PictureBookUiConstants.TEXT_COLOR,
                        textAlign = TextAlign.Center
                    )
                    if (resolvedLyric.second.isNotBlank()) {
                        Text(
                            text = resolvedLyric.second,
                            fontFamily = PearlBodyFont,
                            fontSize = 14.sp,
                            color = PictureBookUiConstants.ACCENT_TEXT_COLOR,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            if (item.parentHint.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(PictureBookUiConstants.PAPER_BACKGROUND)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "💡 ${item.parentHint}",
                        fontFamily = PearlBodyFont,
                        fontSize = 14.sp,
                        color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
