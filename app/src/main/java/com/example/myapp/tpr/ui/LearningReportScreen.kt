package com.example.myapp.tpr.ui

import com.example.myapp.ui.theme.PearlDisplayFont

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.pearl.PearlCompanionState
import com.example.myapp.pearl.PearlGuideCard
import com.example.myapp.pearl.PearlGuideRole
import com.example.myapp.ui.components.PearlMood
import com.example.myapp.ui.components.PictureBookButton
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.utils.UserPreferences
import java.util.*

data class WeeklyReport(
    val weekNumber: Int,
    val studyDays: Int,
    val totalMinutes: Int,
    val vocabularyLearned: Int,
    val consecutiveDays: Int,
    val starsEarned: Int,
    val completedWeekdayIndices: Set<Int> = emptySet(),
    val unlockedStickersCount: Int = 0
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningReportScreen(
    userPreferences: UserPreferences,
    weeklyReport: WeeklyReport,
    pearlCompanion: PearlCompanionState = PearlCompanionState(),
    onBack: () -> Unit,
    onShare: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = PictureBookUiConstants.TEXT_COLOR
                )
            }
            Text(
                text = "📊 学习报告",
                fontSize = PictureBookUiConstants.TEXT_H1_SIZE,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlDisplayFont,
                modifier = Modifier.padding(start = 8.dp)
            )
            
            Spacer(modifier = Modifier.weight(1f))
            
            IconButton(onClick = onShare) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "分享",
                    tint = PictureBookUiConstants.TEXT_COLOR
                )
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ReportHeader(report = weeklyReport)
            }
            
            item {
                ReportStatsGrid(report = weeklyReport)
            }
            
            item {
                WeeklyCalendarView(
                    studyDays = weeklyReport.studyDays,
                    completedWeekdayIndices = weeklyReport.completedWeekdayIndices
                )
            }
            
            item {
                AchievementSection(
                    consecutiveDays = userPreferences.consecutiveDays,
                    totalStars = userPreferences.totalStars
                )
            }
            
            item {
                EncouragementMessage(
                    report = weeklyReport,
                    pearlCompanion = pearlCompanion
                )
            }
            
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PictureBookButton(
                        text = "分享给家人",
                        onClick = onShare,
                        modifier = Modifier.weight(1f),
                        bgColor = PictureBookUiConstants.SECONDARY_COLOR
                    )
                    
                    PictureBookButton(
                        text = "继续学习",
                        onClick = onBack,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportHeader(report: WeeklyReport) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "第 ${report.weekNumber} 周学习报告",
            fontSize = PictureBookUiConstants.TEXT_H2_SIZE,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = PearlDisplayFont
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = if (report.studyDays >= 5) "太棒了！继续保持！" else "继续加油！",
            fontSize = PictureBookUiConstants.TEXT_BODY_SIZE,
            color = PictureBookUiConstants.ACCENT_TEXT_COLOR,
            fontFamily = PearlDisplayFont
        )
    }
}

@Composable
private fun ReportStatsGrid(report: WeeklyReport) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            icon = "📅",
            label = "学习天数",
            value = "${report.studyDays} 天",
            modifier = Modifier.weight(1f)
        )
        
        StatCard(
            icon = "⏱️",
            label = "学习时长",
            value = "${report.totalMinutes} 分钟",
            modifier = Modifier.weight(1f)
        )
    }
    
    Spacer(modifier = Modifier.height(12.dp))
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            icon = "📚",
            label = "掌握词汇",
            value = "${report.vocabularyLearned} 个",
            modifier = Modifier.weight(1f)
        )
        
        StatCard(
            icon = "⭐",
            label = "获得星星",
            value = "${report.starsEarned} 颗",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatCard(
    icon: String,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(PictureBookUiConstants.CARD_CORNER_RADIUS))
            .background(PictureBookUiConstants.CARD_SURFACE)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = icon, fontSize = 32.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            fontSize = PictureBookUiConstants.TEXT_H2_SIZE,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = PearlDisplayFont
        )
        Text(
            text = label,
            fontSize = PictureBookUiConstants.TEXT_CAPTION_SIZE,
            color = PictureBookUiConstants.TEXT_COLOR.copy(alpha = 0.7f),
            fontFamily = PearlDisplayFont
        )
    }
}

@Composable
private fun WeeklyCalendarView(
    studyDays: Int,
    completedWeekdayIndices: Set<Int>
) {
    val days = listOf("一", "二", "三", "四", "五", "六", "日")
    
    Column {
        Text(
            text = "📈 本周打卡日历",
            fontSize = PictureBookUiConstants.TEXT_BODY_SIZE,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = PearlDisplayFont
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            days.forEachIndexed { index, day ->
                val hasStudied = if (completedWeekdayIndices.isNotEmpty()) {
                    completedWeekdayIndices.contains(index)
                } else {
                    index < studyDays
                }
                
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (hasStudied) PictureBookUiConstants.HERO_COLOR
                                else PictureBookUiConstants.CARD_SURFACE
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasStudied) {
                            Text(
                                text = "✓",
                                color = androidx.compose.ui.graphics.Color.White,
                                fontSize = 18.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = day,
                        fontSize = PictureBookUiConstants.TEXT_CAPTION_SIZE,
                        color = PictureBookUiConstants.TEXT_COLOR.copy(alpha = 0.7f),
                        fontFamily = PearlDisplayFont
                    )
                }
            }
        }
    }
}

@Composable
private fun AchievementSection(
    consecutiveDays: Int,
    totalStars: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PictureBookUiConstants.CARD_CORNER_RADIUS))
            .background(PictureBookUiConstants.CARD_SURFACE)
            .padding(16.dp)
    ) {
        Text(
            text = "🏆 成就",
            fontSize = PictureBookUiConstants.TEXT_BODY_SIZE,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = PearlDisplayFont
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            AchievementBadge(
                icon = "🔥",
                label = "连续学习",
                value = "$consecutiveDays 天"
            )
            
            AchievementBadge(
                icon = "⭐",
                label = "累计星星",
                value = "$totalStars 颗"
            )
        }
    }
}

@Composable
private fun AchievementBadge(
    icon: String,
    label: String,
    value: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = icon, fontSize = 36.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = PictureBookUiConstants.TEXT_BODY_SIZE,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = PearlDisplayFont
        )
        Text(
            text = label,
            fontSize = PictureBookUiConstants.TEXT_CAPTION_SIZE,
            color = PictureBookUiConstants.TEXT_COLOR.copy(alpha = 0.7f),
            fontFamily = PearlDisplayFont
        )
    }
}

@Composable
private fun EncouragementMessage(
    report: WeeklyReport,
    pearlCompanion: PearlCompanionState
) {
    val (mood, title, message) = when {
        report.studyDays >= 6 -> Triple(
            PearlMood.CHEER,
            "太厉害啦！本周学习小达人",
            "已经坚持 ${report.studyDays} 天啦，小珍珠给你大大的拥抱和掌声！"
        )
        report.studyDays >= 4 -> Triple(
            PearlMood.DANCE,
            "好棒的节奏，继续保持哦",
            "本周累计学习 ${report.totalMinutes} 分钟，轻松玩着就积累了很多表达~"
        )
        report.studyDays >= 2 -> Triple(
            PearlMood.GUIDE,
            "很温暖的开始！",
            "不用着急打卡，每天陪宝宝听一首、拍拍手，就已经很棒啦。"
        )
        else -> Triple(
            PearlMood.WAVE,
            "新的一周，我们一起玩吧！",
            "随时点开「一起玩」，小珍珠会陪着宝宝从打招呼开始。"
        )
    }

    PearlGuideCard(
        role = PearlGuideRole.PROGRESS,
        mood = mood,
        companion = pearlCompanion,
        title = title,
        message = message
    )
}
