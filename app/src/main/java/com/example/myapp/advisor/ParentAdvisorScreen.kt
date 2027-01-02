package com.example.myapp.advisor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.pearl.PearlCompanionState
import com.example.myapp.pearl.PearlGuideCard
import com.example.myapp.pearl.PearlGuideRole
import com.example.myapp.ui.components.CardSize
import com.example.myapp.ui.components.PearlMood
import com.example.myapp.ui.components.PictureBookBaseCard
import com.example.myapp.ui.components.PictureBookButton
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.components.bouncyClickable
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParentAdvisorScreen(
    initialAgeMonths: Int = 18,
    pearlCompanion: PearlCompanionState = PearlCompanionState(),
    onBack: () -> Unit
) {
    var selectedScenario by remember { mutableStateOf<ParentingScenario?>(ParentingScenario.RESTLESS) }
    var ageMonthsText by remember(initialAgeMonths) { mutableStateOf(initialAgeMonths.toString()) }
    var observation by remember { mutableStateOf("") }
    var result by remember {
        mutableStateOf(
            LocalGrowthAdvisor.analyze(
                ageMonths = initialAgeMonths,
                observation = "",
                scenario = ParentingScenario.RESTLESS
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = PictureBookUiConstants.TEXT_COLOR
                )
            }
            Text(
                text = "亲子启蒙成长锦囊",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlDisplayFont
            )
        }

        PearlGuideCard(
            role = PearlGuideRole.FAQ,
            mood = PearlMood.GUIDE,
            companion = pearlCompanion,
            title = "小珍珠来帮爸爸妈妈解惑啦",
            message = "点选家里常见的启蒙困扰，即刻获取贴合宝宝月龄的零焦虑引导方法~"
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ParentingScenario.entries.forEach { scenario ->
                val isSelected = selectedScenario == scenario
                Box(
                    modifier = Modifier
                        .bouncyClickable {
                            selectedScenario = scenario
                            result = LocalGrowthAdvisor.analyze(
                                ageMonths = ageMonthsText.toIntOrNull() ?: initialAgeMonths,
                                observation = observation,
                                scenario = scenario
                            )
                        }
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isSelected) PictureBookUiConstants.PRIMARY_COLOR
                            else Color(0xFFFFFDF8)
                        )
                        .border(
                            1.5.dp,
                            if (isSelected) PictureBookUiConstants.PRIMARY_COLOR
                            else PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.3f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = scenario.title,
                        fontFamily = PearlDisplayFont,
                        fontSize = 15.sp,
                        color = if (isSelected) Color.White else PictureBookUiConstants.TEXT_COLOR
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = ageMonthsText,
                onValueChange = { ageMonthsText = it.filter(Char::isDigit).take(2) },
                label = { Text("宝宝月龄（月）", fontFamily = PearlBodyFont) },
                singleLine = true,
                modifier = Modifier.weight(0.42f)
            )
            OutlinedTextField(
                value = observation,
                onValueChange = { observation = it },
                label = { Text("补充具体表现（可选）", fontFamily = PearlBodyFont) },
                singleLine = true,
                modifier = Modifier.weight(0.58f)
            )
        }

        PictureBookButton(
            text = "更新专属引导建议",
            onClick = {
                result = LocalGrowthAdvisor.analyze(
                    ageMonths = ageMonthsText.toIntOrNull() ?: initialAgeMonths,
                    observation = observation,
                    scenario = selectedScenario
                )
            },
            modifier = Modifier.fillMaxWidth()
        )

        PictureBookBaseCard(
            modifier = Modifier.fillMaxWidth(),
            size = CardSize.LARGE
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "发展规律解读",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PearlDisplayFont,
                    color = PictureBookUiConstants.ACCENT_TEXT_COLOR
                )
                Text(
                    text = result.summary,
                    fontFamily = PearlBodyFont,
                    fontSize = 16.sp,
                    lineHeight = 23.sp,
                    color = PictureBookUiConstants.TEXT_COLOR
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "宝宝内心需求：${result.psychologicalNeed}",
                    fontFamily = PearlBodyFont,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "实操三步锦囊",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PearlDisplayFont,
                    color = PictureBookUiConstants.TEXT_COLOR
                )
                result.actionSteps.forEachIndexed { idx, step ->
                    Text(
                        text = "${idx + 1}. $step",
                        fontFamily = PearlBodyFont,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = PictureBookUiConstants.TEXT_COLOR
                    )
                }
            }
        }
    }
}
