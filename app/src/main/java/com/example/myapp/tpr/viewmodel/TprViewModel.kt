package com.example.myapp.tpr.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapp.database.DailyPlan
import com.example.myapp.database.LearningProgress
import com.example.myapp.database.WeekPlan
import com.example.myapp.model.MediaResource
import com.example.myapp.media.utils.MediaResourceManager
import com.example.myapp.tpr.repository.TprRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * TPR模块ViewModel
 * 管理UI状态和处理业务逻辑，连接Repository和UI层
 */
class TprViewModel(
    private val repository: TprRepository,
    private val mediaResourceManager: MediaResourceManager
) : ViewModel() {

    private fun getCurrentDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }
    // 周计划列表状态
    private val _weekPlans = MutableStateFlow<List<WeekPlan>>(emptyList())
    val weekPlans: StateFlow<List<WeekPlan>> = _weekPlans.asStateFlow()
    
    // 当前选中的周计划
    private val _currentWeekPlan = MutableStateFlow<WeekPlan?>(null)
    val currentWeekPlan: StateFlow<WeekPlan?> = _currentWeekPlan.asStateFlow()
    
    // 每日计划列表状态
    private val _dailyPlans = MutableStateFlow<List<DailyPlan>>(emptyList())
    val dailyPlans: StateFlow<List<DailyPlan>> = _dailyPlans.asStateFlow()
    
    // 学习进度状态
    private val _learningProgress = MutableStateFlow<LearningProgress?>(null)
    val learningProgress: StateFlow<LearningProgress?> = _learningProgress.asStateFlow()
    
    // 总学习进度
    private val _totalProgress = MutableStateFlow(0)
    val totalProgress: StateFlow<Int> = _totalProgress.asStateFlow()
    
    /**
     * 加载所有周计划
     */
    fun loadAllWeekPlans() {
        viewModelScope.launch {
            try {
                _weekPlans.value = repository.getAllWeekPlans()
                calculateTotalProgress()
            } catch (e: Exception) {
                Log.e("TprViewModel", "Failed to load all week plans: ${e.message}", e)
            }
        }
    }
    
    /**
     * 加载指定周计划的每日计划
     */
    fun loadDailyPlans(weekPlanId: Long) {
        viewModelScope.launch {
            try {
                _dailyPlans.value = repository.getDailyPlansByWeekPlanId(weekPlanId)
            } catch (e: Exception) {
                Log.e("TprViewModel", "Failed to load daily plans for week $weekPlanId: ${e.message}", e)
            }
        }
    }
    
    /**
     * 设置当前周计划
     */
    fun setCurrentWeekPlan(weekPlan: WeekPlan) {
        _currentWeekPlan.value = weekPlan
        loadDailyPlans(weekPlan.id)
    }
    
    /**
     * 开始周计划
     */
    fun startWeekPlan(weekPlanId: Long) {
        viewModelScope.launch {
            try {
                val weekPlan = repository.getWeekPlanById(weekPlanId)
                weekPlan?.let {
                    _currentWeekPlan.value = it
                    loadDailyPlans(it.id)
                }
            } catch (e: Exception) {
                Log.e("TprViewModel", "Failed to start week plan $weekPlanId: ${e.message}", e)
            }
        }
    }
    
    /**
     * 完成每日学习
     */
    fun completeDailyLearning(dailyPlanId: Long, studyDuration: Int) {
        viewModelScope.launch {
            try {
                // 获取当前日期
                val currentDate = getCurrentDateString()
                val currentWeekId = _currentWeekPlan.value?.id ?: return@launch
                
                // 创建学习进度记录
                val progress = LearningProgress(
                    weekPlanId = currentWeekId,
                    dailyPlanId = dailyPlanId,
                    isCompleted = true,
                    isSkipped = false,
                    studyDate = currentDate,
                    studyDuration = studyDuration
                )
                
                // 保存学习进度
                repository.insertLearningProgress(progress)
                
                // 更新当前学习进度状态
                _learningProgress.value = progress
                
                // 检查是否需要解锁下一天
                checkAndUnlockNextDay(dailyPlanId, currentWeekId)
                
                // 检查是否需要解锁下一周
                checkAndUnlockNextWeek(currentWeekId)
                
                // 更新总学习进度
                calculateTotalProgress()
            } catch (e: Exception) {
                Log.e("TprViewModel", "Failed to complete daily learning for plan $dailyPlanId: ${e.message}", e)
            }
        }
    }
    
    /**
     * 跳过每日学习
     */
    fun skipDailyLearning(dailyPlanId: Long) {
        viewModelScope.launch {
            try {
                // 获取当前日期
                val currentDate = getCurrentDateString()
                val currentWeekId = _currentWeekPlan.value?.id ?: return@launch
                
                // 创建学习进度记录（标记为跳过）
                val progress = LearningProgress(
                    weekPlanId = currentWeekId,
                    dailyPlanId = dailyPlanId,
                    isCompleted = false,
                    isSkipped = true,
                    studyDate = currentDate
                )
                
                // 保存学习进度
                repository.insertLearningProgress(progress)
                
                // 更新当前学习进度状态
                _learningProgress.value = progress
                
                // 检查是否需要解锁下一天
                checkAndUnlockNextDay(dailyPlanId, currentWeekId)
                
                // 检查是否需要解锁下一周
                checkAndUnlockNextWeek(currentWeekId)
                
                // 更新总学习进度
                calculateTotalProgress()
            } catch (e: Exception) {
                Log.e("TprViewModel", "Failed to skip daily learning for plan $dailyPlanId: ${e.message}", e)
            }
        }
    }
    
    /**
     * 顺延每日学习
     */
    fun extendDailyLearning(dailyPlanId: Long) {
        viewModelScope.launch {
            try {
                // 获取当前日期
                val currentDate = getCurrentDateString()
                val currentWeekId = _currentWeekPlan.value?.id ?: return@launch
                
                // 创建学习进度记录（标记为顺延）
                val progress = LearningProgress(
                    weekPlanId = currentWeekId,
                    dailyPlanId = dailyPlanId,
                    isCompleted = false,
                    isSkipped = false,
                    studyDate = currentDate,
                    isExtended = true
                )
                
                // 保存学习进度
                repository.insertLearningProgress(progress)
                
                // 更新当前学习进度状态
                _learningProgress.value = progress
            } catch (e: Exception) {
                Log.e("TprViewModel", "Failed to extend daily learning for plan $dailyPlanId: ${e.message}", e)
            }
        }
    }
    
    /**
     * 检查并解锁下一天
     */
    @Suppress("UNUSED_PARAMETER")
    private fun checkAndUnlockNextDay(dailyPlanId: Long, weekPlanId: Long) {
        viewModelScope.launch {
            try {
                val currentDailyPlan = repository.getDailyPlanById(dailyPlanId)
                if (currentDailyPlan != null) {
                    val nextDayNumber = currentDailyPlan.dayNumber + 1
                    
                    // 这里可以添加解锁下一天的逻辑
                    // 目前DailyPlan表中没有isLocked字段，我们假设下一天会自动解锁
                    Log.d("TprViewModel", "Checking unlock for next day: $nextDayNumber")
                }
            } catch (e: Exception) {
                Log.e("TprViewModel", "Failed to check and unlock next day: ${e.message}", e)
            }
        }
    }
    
    /**
     * 检查并解锁下一周
     */
    private fun checkAndUnlockNextWeek(currentWeekId: Long) {
        viewModelScope.launch {
            try {
                // 获取当前周计划
                val currentWeekPlan = repository.getWeekPlanById(currentWeekId)
                if (currentWeekPlan != null) {
                    // 获取当前周的所有每日计划
                    val dailyPlans = repository.getDailyPlansByWeekPlanId(currentWeekId)
                    // 获取当前周的所有学习进度
                    val progressList = repository.getLearningProgressByWeekPlanId(currentWeekId)
                    
                    // 检查是否所有每日计划都已完成或跳过
                    if (progressList.size == dailyPlans.size && progressList.all { it.isCompleted || it.isSkipped }) {
                        // 当前周已完成，解锁下一周
                        val nextWeekNumber = currentWeekPlan.weekNumber + 1
                        val nextWeekPlan = repository.getWeekPlanByWeekNumber(nextWeekNumber)
                        
                        if (nextWeekPlan != null && nextWeekPlan.isLocked) {
                            // 更新下一周的锁定状态
                            val updatedNextWeekPlan = nextWeekPlan.copy(isLocked = false)
                            repository.updateWeekPlan(updatedNextWeekPlan)
                            
                            // 重新加载周计划列表
                            _weekPlans.value = repository.getAllWeekPlans()
                            Log.d("TprViewModel", "Unlocked next week: $nextWeekNumber")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("TprViewModel", "Failed to check and unlock next week: ${e.message}", e)
            }
        }
    }
    
    /**
     * 计算总学习进度
     */
    private fun calculateTotalProgress() {
        viewModelScope.launch {
            try {
                val allWeekPlans = _weekPlans.value
                var totalPlans = 0
                var completedPlans = 0
                
                // 遍历所有周计划
                for (weekPlan in allWeekPlans) {
                    val dailyPlans = repository.getDailyPlansByWeekPlanId(weekPlan.id)
                    totalPlans += dailyPlans.size
                    
                    // 获取该周的学习进度
                    val progressList = repository.getLearningProgressByWeekPlanId(weekPlan.id)
                    completedPlans += progressList.count { it.isCompleted || it.isSkipped }
                }
                
                // 计算总进度百分比
                if (totalPlans > 0) {
                    _totalProgress.value = (completedPlans * 100) / totalPlans
                } else {
                    _totalProgress.value = 0
                }
            } catch (e: Exception) {
                Log.e("TprViewModel", "Failed to calculate total progress: ${e.message}", e)
            }
        }
    }
    
    /**
     * 根据文件名获取媒体资源
     * @param filename 文件名
     * @return 匹配的媒体资源，或null
     */
    fun getMediaResourceByFilename(filename: String): MediaResource? {
        return try {
            mediaResourceManager.getMediaResourceByFilename(filename)
        } catch (e: Exception) {
            Log.e("TprViewModel", "Failed to get media resource by filename '$filename': ${e.message}", e)
            null
        }
    }
    
    /**
     * 根据核心歌曲名获取媒体资源
     * @param coreSong 核心歌曲名
     * @return 匹配的媒体资源，或null
     */
    fun getMediaResourceByCoreSong(coreSong: String): MediaResource? {
        return try {
            mediaResourceManager.getMediaResourceByCoreSong(coreSong)
        } catch (e: Exception) {
            Log.e("TprViewModel", "Failed to get media resource by core song '$coreSong': ${e.message}", e)
            null
        }
    }
    
    /**
     * 根据标题和阶段获取媒体资源
     * @param title 资源标题
     * @param stage 资源阶段
     * @return 匹配的媒体资源，或null
     */
    fun getMediaResourceByTitleAndStage(title: String, stage: String): MediaResource? {
        return try {
            mediaResourceManager.getMediaResourceByTitleAndStage(title, stage)
        } catch (e: Exception) {
            Log.e("TprViewModel", "Failed to get media resource by title '$title' and stage '$stage': ${e.message}", e)
            null
        }
    }
}
