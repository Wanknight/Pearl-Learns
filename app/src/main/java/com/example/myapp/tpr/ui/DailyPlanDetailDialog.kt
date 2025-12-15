package com.example.myapp.tpr.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.database.DailyPlan
import com.example.myapp.ui.components.PictureBookButton
import com.example.myapp.ui.components.PictureBookUiConstants

/**
 * 天计划详情弹窗 - 绘本风格
 */
@Composable
fun DailyPlanDetailDialog(
    dailyPlan: DailyPlan,
    onStart: () -> Unit,
    onExtend: () -> Unit,
    onSkip: () -> Unit,
    onExit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onExit,
        title = {
            Text(
                text = "第${dailyPlan.dayNumber}天学习计划",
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
                // 学习内容
                Text(
                    text = "学习内容",
                    fontSize = 18.sp,
                    color = PictureBookUiConstants.PRIMARY_COLOR,
                    fontFamily = FontFamily.Cursive,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = dailyPlan.content,
                    fontSize = 16.sp,
                    color = PictureBookUiConstants.TEXT_COLOR,
                    fontFamily = FontFamily.Cursive,
                    modifier = Modifier.padding(start = 16.dp)
                )
                
                // 学习提示
                Text(
                    text = "学习提示",
                    fontSize = 18.sp,
                    color = PictureBookUiConstants.PRIMARY_COLOR,
                    fontFamily = FontFamily.Cursive,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = "请按照计划认真完成当天的学习任务，保持良好的学习习惯。",
                    fontSize = 14.sp,
                    color = PictureBookUiConstants.TEXT_COLOR,
                    fontFamily = FontFamily.Cursive,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PictureBookButton(
                    onClick = onStart,
                    text = "开始",
                    modifier = Modifier.width(80.dp)
                )
                
                PictureBookButton(
                    onClick = onExtend,
                    text = "顺延",
                    modifier = Modifier.width(80.dp)
                )
                
                PictureBookButton(
                    onClick = onSkip,
                    text = "跳过",
                    modifier = Modifier.width(80.dp)
                )
                
                PictureBookButton(
                    onClick = onExit,
                    text = "返回",
                    modifier = Modifier.width(80.dp)
                )
            }
        },
        containerColor = PictureBookUiConstants.PAPER_BACKGROUND,
        modifier = Modifier.width(360.dp)
    )
}