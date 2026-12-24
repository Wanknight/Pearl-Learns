package com.example.myapp.tpr.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.components.ConfettiOverlay
import com.example.myapp.ui.components.PearlMascotAvatar
import com.example.myapp.ui.components.PearlMood
import com.example.myapp.ui.components.PictureBookButton
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.components.SoundEffectManager
import com.example.myapp.ui.components.WashiTapeBadge
import com.example.myapp.ui.components.bouncyClickable
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.LocalAnimationsEnabled
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont
import com.example.myapp.utils.UserPreferences
import kotlinx.coroutines.delay

/**
 * 绘本风日课通关庆祝页
 * - 支持小屏与横屏滚动不裁切，响应全局动画开关
 */
@Composable
fun LessonCompleteScreen(
    weekNumber: Int,
    dayNumber: Int,
    studyDuration: Int,
    stageId: String = "S1",
    onBackToHome: () -> Unit,
    onOpenStickerBook: (() -> Unit)? = null,
    onPracticeAgainTomorrow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val animationsEnabled = LocalAnimationsEnabled.current
    val prefs = remember(context) { UserPreferences.getInstance(context) }
    val encouragement = remember { getEncouragementMessage() }
    var visibleStars by remember { mutableIntStateOf(if (animationsEnabled) 0 else 3) }

    LaunchedEffect(animationsEnabled) {
        if (!animationsEnabled) {
            visibleStars = 3
            return@LaunchedEffect
        }
        for (i in 1..3) {
            delay(220)
            visibleStars = i
            SoundEffectManager.playSparkle(context, ascendingStep = i)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ConfettiOverlay()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            PearlMascotAvatar(
                mood = PearlMood.CHEER,
                size = 148.dp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (starIndex in 1..3) {
                    val popped = starIndex <= visibleStars
                    val starScaleState = animateFloatAsState(
                        targetValue = if (popped) 1f else 0.1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "popStar$starIndex"
                    )
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        modifier = Modifier
                            .size(if (starIndex == 2) 56.dp else 44.dp)
                            .graphicsLayer {
                                val s = starScaleState.value
                                scaleX = s
                                scaleY = s
                            },
                        tint = if (popped) Color(0xFFFFC107) else PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.2f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "今天的学习完成了！",
                fontSize = 28.sp,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlDisplayFont,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.95f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ProgressInfoItem(
                        label = "本次课程",
                        value = "第${weekNumber}周·第${dayNumber}天"
                    )
                    ProgressInfoItem(
                        label = "学习时长",
                        value = formatDuration(studyDuration)
                    )
                    ProgressInfoItem(
                        label = "连续打卡",
                        value = "${prefs.consecutiveDays} 天"
                    )
                }
            }

            if (onOpenStickerBook != null) {
                val earnedSticker = remember(stageId, weekNumber) {
                    OrigamiStickerCatalog.findForWeek(stageId, weekNumber)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .bouncyClickable(onClickLabel = "查看折纸贴纸册", onClick = onOpenStickerBook)
                ) {
                    WashiTapeBadge(
                        text = "🎁 已解锁「${earnedSticker.titleZh}」· 点击翻阅贴纸册",
                        tapeColor = CraftedPalette.ButterTape
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = encouragement,
                fontSize = 16.sp,
                color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                fontFamily = PearlBodyFont,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            PictureBookButton(
                text = "掌握不错，明天继续下一天",
                onClick = onBackToHome,
                bgColor = PictureBookUiConstants.HERO_COLOR,
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(60.dp)
            )

            if (onPracticeAgainTomorrow != null) {
                Spacer(modifier = Modifier.height(12.dp))
                PictureBookButton(
                    text = "还想多玩玩，明天再巩固今天 🔁",
                    onClick = onPracticeAgainTomorrow,
                    bgColor = PictureBookUiConstants.SECONDARY_COLOR,
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(54.dp)
                )
                Text(
                    text = "不扣星星、不标红，按宝宝自己的节奏轻松磨透",
                    fontSize = 14.sp,
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                    fontFamily = PearlBodyFont,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ProgressInfoItem(
    label: String,
    value: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
            fontFamily = PearlBodyFont
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 17.sp,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = PearlDisplayFont,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun formatDuration(minutes: Int): String {
    return when {
        minutes < 1 -> "1分钟"
        minutes < 60 -> "${minutes}分钟"
        else -> "${minutes / 60}小时${minutes % 60}分钟"
    }
}

private fun getEncouragementMessage(): String {
    val messages = listOf(
        "太棒了！小珍珠为你鼓掌，明天继续一起玩！",
        "每天 5 分钟，英语悄悄住进小脑袋里！",
        "每一次拍手和跳跃，都是成长的闪亮脚印！",
        "宝宝今天表现超级棒，给家长也点个赞！"
    )
    return messages.random()
}
