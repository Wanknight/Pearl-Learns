package com.example.myapp.tpr.ui

import com.example.myapp.ui.theme.PearlDisplayFont

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.components.PictureBookButton
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.utils.UserPreferences

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningGoalsScreen(
    userPreferences: UserPreferences,
    onBack: () -> Unit
) {
    var dailyGoalMinutes by remember { mutableStateOf(userPreferences.dailyGoalMinutes) }
    var weeklyGoalDays by remember { mutableStateOf(userPreferences.weeklyGoalDays) }
    var totalVocabularyGoal by remember { mutableStateOf(userPreferences.totalVocabularyGoal) }
    
    val dailyOptions = listOf(4, 5, 10, 15, 20)
    val weeklyOptions = listOf(3, 4, 5, 6, 7)
    val vocabularyOptions = listOf(50, 100, 150, 200, 300)
    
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
                text = "学习目标",
                fontSize = PictureBookUiConstants.TEXT_H1_SIZE,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlDisplayFont,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                GoalSection(
                    title = "每日学习时长",
                    icon = "⏱️",
                    options = dailyOptions.map { "${it} 分钟" },
                    selectedIndex = dailyOptions.indexOf(dailyGoalMinutes).coerceAtLeast(0),
                    onOptionSelected = { index ->
                        dailyGoalMinutes = dailyOptions[index]
                    }
                )
            }
            
            item {
                GoalSection(
                    title = "每周学习天数",
                    icon = "📅",
                    options = weeklyOptions.map { "${it} 天" },
                    selectedIndex = weeklyOptions.indexOf(weeklyGoalDays).coerceAtLeast(0),
                    onOptionSelected = { index ->
                        weeklyGoalDays = weeklyOptions[index]
                    }
                )
            }
            
            item {
                GoalSection(
                    title = "词汇掌握目标",
                    icon = "📚",
                    options = vocabularyOptions.map { "${it} 个" },
                    selectedIndex = vocabularyOptions.indexOf(totalVocabularyGoal).coerceAtLeast(0),
                    onOptionSelected = { index ->
                        totalVocabularyGoal = vocabularyOptions[index]
                    }
                )
            }
            
            item {
                Spacer(modifier = Modifier.height(16.dp))
                
                PictureBookButton(
                    text = "保存目标",
                    onClick = {
                        userPreferences.dailyGoalMinutes = dailyGoalMinutes
                        userPreferences.weeklyGoalDays = weeklyGoalDays
                        userPreferences.totalVocabularyGoal = totalVocabularyGoal
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun GoalSection(
    title: String,
    icon: String,
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = icon,
                fontSize = 24.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                fontSize = PictureBookUiConstants.TEXT_H2_SIZE,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlDisplayFont
            )
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = index == selectedIndex
                
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(PictureBookUiConstants.CARD_CORNER_RADIUS))
                        .clickable { onOptionSelected(index) }
                        .then(
                            if (isSelected) {
                                Modifier.background(PictureBookUiConstants.PRIMARY_COLOR)
                            } else {
                                Modifier.background(PictureBookUiConstants.PAPER_BACKGROUND)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        fontSize = PictureBookUiConstants.TEXT_CAPTION_SIZE,
                        color = if (isSelected) 
                            androidx.compose.ui.graphics.Color.White 
                        else 
                            PictureBookUiConstants.TEXT_COLOR,
                        fontFamily = PearlDisplayFont
                    )
                }
            }
        }
    }
}

@Composable
fun LearningGoalsProgressView(
    userPreferences: UserPreferences,
    todayMinutes: Int = 0,
    weekDays: Int = 0,
    totalVocabulary: Int = 0
) {
    val dailyGoal = userPreferences.dailyGoalMinutes
    val weeklyGoal = userPreferences.weeklyGoalDays
    val vocabularyGoal = userPreferences.totalVocabularyGoal
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            text = "🎯 学习目标",
            fontSize = PictureBookUiConstants.TEXT_H2_SIZE,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = PearlDisplayFont
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        GoalProgressBar(
            label = "今日学习",
            current = todayMinutes,
            goal = dailyGoal,
            unit = "分钟"
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        GoalProgressBar(
            label = "本周学习",
            current = weekDays,
            goal = weeklyGoal,
            unit = "天"
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        GoalProgressBar(
            label = "词汇掌握",
            current = totalVocabulary,
            goal = vocabularyGoal,
            unit = "个"
        )
    }
}

@Composable
private fun GoalProgressBar(
    label: String,
    current: Int,
    goal: Int,
    unit: String
) {
    val progress = if (goal > 0) (current.toFloat() / goal).coerceIn(0f, 1f) else 0f
    val isCompleted = current >= goal
    
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontSize = PictureBookUiConstants.TEXT_BODY_SMALL,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlDisplayFont
            )
            Text(
                text = "$current / $goal $unit${if (isCompleted) " ✓" else ""}",
                fontSize = PictureBookUiConstants.TEXT_CAPTION_SIZE,
                color = if (isCompleted) PictureBookUiConstants.SUCCESS_COLOR else PictureBookUiConstants.TEXT_COLOR.copy(alpha = 0.7f),
                fontFamily = PearlDisplayFont
            )
        }
        
        Spacer(modifier = Modifier.height(4.dp))
        
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = if (isCompleted) PictureBookUiConstants.SUCCESS_COLOR else PictureBookUiConstants.PRIMARY_COLOR,
            trackColor = PictureBookUiConstants.SECONDARY_COLOR.copy(alpha = 0.3f)
        )
    }
}
