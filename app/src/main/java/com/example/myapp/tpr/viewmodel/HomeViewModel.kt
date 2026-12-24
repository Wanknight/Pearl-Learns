package com.example.myapp.tpr.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapp.database.DailyPlan
import com.example.myapp.database.WeekPlan
import com.example.myapp.tpr.repository.TprRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val greeting: String = "今天一起学英语",
    val subtitle: String = "每天 5 分钟 · 轻松磨耳朵",
    val currentWeekPlan: WeekPlan? = null,
    val currentDailyPlan: DailyPlan? = null,
    val unitTotalDays: Int = 10,
    val isExtendedDay: Boolean = false,
    val totalProgress: Int = 0,
    val hasInProgressLesson: Boolean = false,
    val error: String? = null
)

class HomeViewModel(
    private val repository: TprRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    
    init {
        loadHomeData()
    }
    
    fun loadHomeData() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)
                
                val allWeekPlans = repository.getAllWeekPlans()
                val unlockedWeeks = allWeekPlans.filter { !it.isLocked }
                
                var totalPlans = 0
                var completedPlans = 0
                var activeWeek: WeekPlan? = null
                var activeDaily: DailyPlan? = null
                var activeWeekTotalDays = 10
                var activeDayIsExtended = false

                for (week in allWeekPlans) {
                    val dailyPlans = repository.getDailyPlansByWeekPlanId(week.id)
                    totalPlans += dailyPlans.size
                    val progressList = repository.getLearningProgressByWeekPlanId(week.id)
                    val completedIds = progressList.filter { it.isCompleted || it.isSkipped }
                        .map { it.dailyPlanId }.toSet()
                    completedPlans += dailyPlans.count { completedIds.contains(it.id) }

                    // 优先选择第一个已解锁且仍有未完成日课的周计划（不再永远卡在第1周）
                    if (!week.isLocked && activeWeek == null) {
                        val nextUnfinished = dailyPlans.firstOrNull { !completedIds.contains(it.id) }
                        if (nextUnfinished != null) {
                            activeWeek = week
                            activeDaily = nextUnfinished
                            activeWeekTotalDays = dailyPlans.size.coerceAtLeast(1)
                            activeDayIsExtended = progressList.any {
                                it.dailyPlanId == nextUnfinished.id && it.isExtended && !it.isCompleted
                            }
                        }
                    }
                }

                // 若所有已解锁周均已完成，则落到最后一个已解锁周的最后一天
                if (activeWeek == null && unlockedWeeks.isNotEmpty()) {
                    activeWeek = unlockedWeeks.last()
                    val lastWeekDays = repository.getDailyPlansByWeekPlanId(activeWeek.id)
                    activeDaily = lastWeekDays.lastOrNull()
                    activeWeekTotalDays = lastWeekDays.size.coerceAtLeast(1)
                }
                
                val progress = if (totalPlans > 0) (completedPlans * 100) / totalPlans else 0
                
                _uiState.value = HomeUiState(
                    isLoading = false,
                    currentWeekPlan = activeWeek,
                    currentDailyPlan = activeDaily,
                    unitTotalDays = activeWeekTotalDays,
                    isExtendedDay = activeDayIsExtended,
                    totalProgress = progress,
                    hasInProgressLesson = activeWeek != null,
                    greeting = getGreeting(),
                    subtitle = if (activeWeek != null) "继续第 ${activeWeek.weekNumber} 单元学习" else "开始你的英语启蒙之旅"
                )
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to load home data: ${e.message}", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "加载失败，请重试"
                )
            }
        }
    }
    
    private fun getGreeting(): String {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "早上好"
            hour < 18 -> "下午好"
            else -> "晚上好"
        }
    }
    
    fun refresh() {
        loadHomeData()
    }
}
