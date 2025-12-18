package com.example.myapp.tpr.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.example.myapp.R
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.database.WeekPlan
import com.example.myapp.ui.components.PictureBookButton
import com.example.myapp.ui.components.PictureBookCard
import com.example.myapp.ui.components.PictureBookUiConstants

/**
 * 周计划列表界面 - 绘本风格
 * 展示所有周计划，用户可以选择和开始周计划
 */
@Composable
fun WeekPlanListScreen(
    weekPlans: List<WeekPlan>,
    selectedWeekPlan: WeekPlan?,
    onWeekPlanClick: (WeekPlan) -> Unit,
    onStartWeek: (WeekPlan) -> Unit,
    onCloseDialog: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "周计划",
            fontSize = 28.sp,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = FontFamily.Cursive,
            modifier = Modifier.padding(bottom = 24.dp),
            textAlign = TextAlign.Center
        )
        
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(weekPlans) {
                WeekPlanItem(
                    weekPlan = it,
                    onClick = { onWeekPlanClick(it) }
                )
            }
        }
    }
    
    // 周计划详情弹窗
    if (selectedWeekPlan != null) {
        WeekPlanDetailDialog(
            weekPlan = selectedWeekPlan,
            onStart = { onStartWeek(selectedWeekPlan) },
            onClose = onCloseDialog
        )
    }
}

/**
 * 周计划列表项 - 绘本风格，关卡式设计
 */
@Composable
fun WeekPlanItem(
    weekPlan: WeekPlan,
    onClick: () -> Unit
) {
    PictureBookCard(
        title = "第${weekPlan.weekNumber}周",
        modifier = Modifier
            .height(180.dp)
            .fillMaxWidth()
            .clickable(
                enabled = !weekPlan.isLocked,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 周数显示
            Column(
                modifier = Modifier
                    .size(80.dp)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "周",
                    fontSize = 18.sp,
                    color = PictureBookUiConstants.TEXT_COLOR,
                    fontFamily = FontFamily.Cursive
                )
                Text(
                    text = weekPlan.weekNumber.toString(),
                    fontSize = 36.sp,
                    color = PictureBookUiConstants.PRIMARY_COLOR,
                    fontFamily = FontFamily.Cursive,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            }
            
            // 周数文本
            Text(
                text = "第${weekPlan.weekNumber}周",
                fontSize = 18.sp,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = FontFamily.Cursive,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            // 锁定状态文本
            if (weekPlan.isLocked) {
                androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.week_plan_locked),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = Color.Unspecified
                    )
                    Text(
                        text = " 锁定",
                        fontSize = 16.sp,
                        color = PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.6f),
                        fontFamily = FontFamily.Cursive
                    )
                }
            } else {
                androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.week_plan_unlocked),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = Color.Unspecified
                    )
                    Text(
                        text = " 已解锁",
                        fontSize = 16.sp,
                        color = PictureBookUiConstants.PRIMARY_COLOR,
                        fontFamily = FontFamily.Cursive
                    )
                }
            }
        }
    }
}

/**
 * 周计划详情弹窗 - 绘本风格
 */
@Composable
fun WeekPlanDetailDialog(
    weekPlan: WeekPlan,
    onStart: () -> Unit,
    onClose: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = {
            Text(
                text = "第${weekPlan.weekNumber}周计划",
                fontSize = 24.sp,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = FontFamily.Cursive,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 核心目标
                PlanDetailSection(
                    title = "核心目标",
                    content = weekPlan.coreGoal
                )
                
                // 核心词汇
                PlanDetailSection(
                    title = "核心词汇",
                    content = weekPlan.coreVocabulary
                )
                
                // 核心歌曲
                PlanDetailSection(
                    title = "核心歌曲",
                    content = weekPlan.coreSong
                )
            }
        },
        confirmButton = {
            PictureBookButton(
                onClick = onStart,
                text = "开始"
            )
        },
        dismissButton = {
            PictureBookButton(
                onClick = onClose,
                text = "返回"
            )
        },
        containerColor = PictureBookUiConstants.PAPER_BACKGROUND,
        modifier = Modifier.width(360.dp)
    )
}

/**
 * 计划详情部分组件
 */
@Composable
fun PlanDetailSection(
    title: String,
    content: String
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            fontSize = 18.sp,
            color = PictureBookUiConstants.PRIMARY_COLOR,
            fontFamily = FontFamily.Cursive,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = content,
            fontSize = 14.sp,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = FontFamily.Cursive,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}