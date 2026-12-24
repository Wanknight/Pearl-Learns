package com.example.myapp.tpr.ui

import com.example.myapp.ui.theme.PearlDisplayFont

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import com.example.myapp.R
import com.example.myapp.database.DailyPlan
import com.example.myapp.database.MediaSegment
import com.example.myapp.media.viewmodel.MediaPlayerViewModel
import com.example.myapp.ui.components.PictureBookBackground
import com.example.myapp.ui.components.PictureBookButton
import com.example.myapp.ui.components.PictureBookUiConstants
import androidx.compose.material.icons.filled.PlayArrow

/**
 * 每日计划详情界面 - 绘本风格
 * 展示每日学习计划的详细内容和完成情况
 */
@Composable
fun DailyPlanDetailScreen(
    dailyPlan: DailyPlan,
    mediaSegments: List<MediaSegment>,
    onPlaySegment: (MediaSegment) -> Unit,
    onComplete: () -> Unit,
    onSkip: () -> Unit,
    onExtend: () -> Unit,
    onBack: () -> Unit = {},
    onStartClassroom: (() -> Unit)? = null
) {
    var actionFeedback by remember { mutableStateOf<String?>(null) }

    PictureBookBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        tint = PictureBookUiConstants.TEXT_COLOR
                    )
                }
                Text(
                    text = "第 ${dailyPlan.dayNumber} 天 · 家长详情与片段",
                    fontSize = 22.sp,
                    color = PictureBookUiConstants.TEXT_COLOR,
                    fontFamily = PearlDisplayFont
                )
            }

            if (onStartClassroom != null) {
                PictureBookButton(
                    text = "▶ 进入今日沉浸课堂",
                    onClick = onStartClassroom,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
            
            // 计划内容
            Text(
                text = "今日学习内容：",
                fontSize = 18.sp,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlDisplayFont,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            Text(
                text = dailyPlan.content,
                fontSize = 16.sp,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlDisplayFont,
                modifier = Modifier.padding(bottom = 16.dp, start = 16.dp)
            )
            
            // 相关媒体资源
            if (mediaSegments.isNotEmpty()) {
                Text(
                    text = "相关媒体资源：",
                    fontSize = 18.sp,
                    color = PictureBookUiConstants.TEXT_COLOR,
                    fontFamily = PearlDisplayFont,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                // 媒体资源列表
                mediaSegments.forEachIndexed { index, segment ->
                    Column(
                        modifier = Modifier
                            .padding(bottom = 12.dp, start = 16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 播放按钮
                            IconButton(
                                onClick = {
                                    onPlaySegment(segment)
                                },
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_play),
                                    contentDescription = "播放媒体片段",
                                    tint = PictureBookUiConstants.PRIMARY_COLOR
                                )
                            }
                            
                            // 媒体片段信息
                            Text(
                                text = "${segment.title ?: "媒体片段 ${index + 1}"} (${formatDuration(segment.startTime)} - ${formatDuration(segment.endTime)})",
                                fontSize = 16.sp,
                                color = PictureBookUiConstants.TEXT_COLOR,
                                fontFamily = PearlDisplayFont
                            )
                        }
                        
                        // 媒体片段描述
                        if (!segment.description.isNullOrEmpty()) {
                            Text(
                                text = segment.description,
                                fontSize = 14.sp,
                                color = PictureBookUiConstants.TEXT_COLOR.copy(alpha = 0.8f),
                                fontFamily = PearlDisplayFont,
                                modifier = Modifier.padding(start = 48.dp, top = 4.dp)
                            )
                        }
                    }
                }
            }
            
            actionFeedback?.let { msg ->
                Text(
                    text = msg,
                    fontSize = 15.sp,
                    color = PictureBookUiConstants.PRIMARY_COLOR,
                    fontFamily = PearlDisplayFont,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            // 操作按钮
            PictureBookButton(
                text = "标记为已完成",
                onClick = {
                    actionFeedback = "已标记第 ${dailyPlan.dayNumber} 天完成！正在返回..."
                    onComplete()
                },
                modifier = Modifier.padding(bottom = 8.dp),
                iconPainter = painterResource(id = R.drawable.ic_success)
            )
            
            PictureBookButton(
                text = "跳过",
                onClick = {
                    actionFeedback = "已跳过今天，进度已记录"
                    onSkip()
                },
                modifier = Modifier.padding(bottom = 8.dp),
                bgColor = PictureBookUiConstants.SECONDARY_COLOR
            )
            
            PictureBookButton(
                text = "顺延",
                onClick = {
                    actionFeedback = "已顺延今天的学习计划"
                    onExtend()
                },
                modifier = Modifier.padding(bottom = 8.dp),
                bgColor = PictureBookUiConstants.SECONDARY_COLOR
            )
        }
    }
}

/**
 * 格式化时长（毫秒）为 HH:MM:SS 或 MM:SS 格式
 */
fun formatDuration(millis: Long): String {
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}
