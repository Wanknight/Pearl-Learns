package com.example.myapp.tpr.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.components.CardSize
import com.example.myapp.pearl.PearlFriendPicker
import com.example.myapp.pearl.PearlFriend
import com.example.myapp.pearl.PearlCompanionState
import com.example.myapp.ui.components.PearlMascotAvatar
import com.example.myapp.ui.components.PearlMood
import com.example.myapp.ui.components.PictureBookBackground
import com.example.myapp.ui.components.PictureBookBaseCard
import com.example.myapp.ui.components.PictureBookButton
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.components.bouncyClickable
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont

data class OnboardingPage(
    val title: String,
    val description: String,
    val mood: PearlMood
)

val onboardingPages = listOf(
    OnboardingPage(
        title = "欢迎来到珍果粒！",
        description = "点一下，跟着中文提示陪宝宝玩\n玩一小段就能停，想继续再接着玩",
        mood = PearlMood.WAVE
    ),
    OnboardingPage(
        title = "听英语，用动作回答",
        description = "大人先做一遍，下次听到口令先等一等\n宝宝指一指、动一动就好，不用跟读",
        mood = PearlMood.DANCE
    ),
    OnboardingPage(
        title = "定制宝宝专属成长档案",
        description = "告诉小珍珠宝宝的小名和月龄段，匹配最舒服的启蒙节奏：",
        mood = PearlMood.CHEER
    )
)

private data class AgePreset(val label: String, val months: Int)

private val AgePresets = listOf(
    AgePreset("1~1.5岁 萌芽", 15),
    AgePreset("1.5~2岁 联动", 21),
    AgePreset("2~3岁 爆发", 30),
    AgePreset("3岁+ 表达", 40)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialNickname: String = "小珍珠",
    initialAgeMonths: Int = 18,
    companion: PearlCompanionState,
    onPickFriend: (PearlFriend) -> Unit,
    onComplete: (nickname: String, ageMonths: Int) -> Unit,
    onSkip: () -> Unit
) {
    var currentPage by rememberSaveable { mutableIntStateOf(0) }
    var nickname by rememberSaveable { mutableStateOf(initialNickname) }
    var selectedAgeMonths by rememberSaveable { mutableIntStateOf(initialAgeMonths) }
    val pageCount = onboardingPages.size

    PictureBookBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val page = onboardingPages[currentPage]

                PearlMascotAvatar(
                    mood = page.mood,
                    companion = companion,
                    size = 132.dp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = page.title,
                    fontSize = 26.sp,
                    color = PictureBookUiConstants.TEXT_COLOR,
                    fontFamily = PearlDisplayFont,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = page.description,
                    fontSize = 17.sp,
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                    fontFamily = PearlBodyFont,
                    textAlign = TextAlign.Center,
                    lineHeight = 25.sp
                )

                if (currentPage == 0) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("选一个伙伴，陪你一起学", fontFamily = PearlDisplayFont,
                        color = PictureBookUiConstants.TEXT_COLOR, fontSize = 17.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    PearlFriendPicker(companion.friend, onPickFriend)
                }
                if (currentPage == pageCount - 1) {
                    Spacer(modifier = Modifier.height(18.dp))
                    PictureBookBaseCard(
                        size = CardSize.MEDIUM,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = nickname,
                                onValueChange = { nickname = it.take(12) },
                                label = { Text("宝宝亲昵小名", fontFamily = PearlBodyFont) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "选择宝宝当前阶段：",
                                fontFamily = PearlBodyFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = PictureBookUiConstants.TEXT_COLOR
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AgePresets.forEach { preset ->
                                    val selected = kotlin.math.abs(selectedAgeMonths - preset.months) <= 3
                                    Box(
                                        modifier = Modifier
                                            .bouncyClickable { selectedAgeMonths = preset.months }
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (selected) PictureBookUiConstants.HERO_COLOR
                                                else PictureBookUiConstants.PAPER_BACKGROUND
                                            )
                                            .border(
                                                1.dp,
                                                PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.25f),
                                                RoundedCornerShape(14.dp)
                                            )
                                            .padding(horizontal = 14.dp, vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = preset.label,
                                            fontFamily = PearlDisplayFont,
                                            fontSize = 14.sp,
                                            color = if (selected) Color.White else PictureBookUiConstants.TEXT_COLOR
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(pageCount) { index ->
                        Box(
                            modifier = Modifier
                                .size(width = if (index == currentPage) 24.dp else 9.dp, height = 9.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (index == currentPage) PictureBookUiConstants.HERO_COLOR
                                    else PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.28f)
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (currentPage < pageCount - 1) {
                        PictureBookButton(
                            text = "跳过",
                            onClick = onSkip,
                            bgColor = PictureBookUiConstants.SECONDARY_COLOR,
                            modifier = Modifier.weight(1f)
                        )
                        PictureBookButton(
                            text = "下一步",
                            onClick = { currentPage++ },
                            bgColor = PictureBookUiConstants.HERO_COLOR,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        PictureBookButton(
                            text = "开启今日小课堂",
                            onClick = {
                                onComplete(nickname.ifBlank { "小宝贝" }, selectedAgeMonths)
                            },
                            bgColor = PictureBookUiConstants.HERO_COLOR,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
