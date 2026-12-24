package com.example.myapp.tpr.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapp.database.DailyPlan
import com.example.myapp.database.LearningProgress
import com.example.myapp.database.MediaSegment
import com.example.myapp.database.WeekPlan
import com.example.myapp.model.MediaResource
import com.example.myapp.media.utils.MediaResourceManager
import com.example.myapp.tpr.config.TprManifestLoader
import com.example.myapp.tpr.mapping.TprClipMapping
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
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
    // 周计划列表状态
    private val _weekPlans = MutableStateFlow<List<WeekPlan>>(emptyList())
    val weekPlans: StateFlow<List<WeekPlan>> = _weekPlans.asStateFlow()
    
    // 当前选中的周计划
    private val _currentWeekPlan = MutableStateFlow<WeekPlan?>(null)
    val currentWeekPlan: StateFlow<WeekPlan?> = _currentWeekPlan.asStateFlow()
    
    // 当前日计划
    private val _currentDailyPlan = MutableStateFlow<DailyPlan?>(null)
    val currentDailyPlan: StateFlow<DailyPlan?> = _currentDailyPlan.asStateFlow()
    
    // 每日计划列表状态
    private val _dailyPlans = MutableStateFlow<List<DailyPlan>>(emptyList())
    val dailyPlans: StateFlow<List<DailyPlan>> = _dailyPlans.asStateFlow()

    private val _dailyPlanDetailMediaSegments = MutableStateFlow<List<MediaSegment>>(emptyList())
    val dailyPlanDetailMediaSegments: StateFlow<List<MediaSegment>> = _dailyPlanDetailMediaSegments.asStateFlow()
    
    // 学习进度状态
    private val _learningProgress = MutableStateFlow<LearningProgress?>(null)
    val learningProgress: StateFlow<LearningProgress?> = _learningProgress.asStateFlow()
    
    // 总学习进度
    private val _totalProgress = MutableStateFlow(0)
    val totalProgress: StateFlow<Int> = _totalProgress.asStateFlow()

    // 每周已完成天数映射（weekPlanId -> completedDaysCount）
    private val _weekProgressMap = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val weekProgressMap: StateFlow<Map<Long, Int>> = _weekProgressMap.asStateFlow()

    fun selectDailyPlan(dailyPlan: DailyPlan) {
        _currentDailyPlan.value = dailyPlan
    }
    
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
     * 开始周计划（原子化清空旧日课并从 Room 加载本周首个未完成日课，避免跨周错配与冷启动回退 D1）
     */
    fun startWeekPlan(weekPlanId: Long) {
        viewModelScope.launch {
            try {
                _currentDailyPlan.value = null
                val weekPlan = repository.getWeekPlanById(weekPlanId) ?: return@launch
                val plans = repository.getDailyPlansByWeekPlanId(weekPlan.id)
                val progressList = repository.getLearningProgressByWeekPlanId(weekPlan.id)
                val completedIds = progressList.filter { it.isCompleted || it.isSkipped }
                    .map { it.dailyPlanId }.toSet()
                val nextDaily = plans.firstOrNull { !completedIds.contains(it.id) }
                    ?: plans.minByOrNull { it.dayNumber }
                _currentWeekPlan.value = weekPlan
                _dailyPlans.value = plans
                _learningProgress.value = progressList.lastOrNull()
                _currentDailyPlan.value = nextDaily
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
            val currentWeekId = _currentWeekPlan.value?.id ?: return@launch
            completeDailyLearningAndWait(currentWeekId, dailyPlanId, studyDuration)
        }
    }

    /**
     * 挂起完成每日学习（确保数据库落库并刷新总进度后，调用方再跳转或刷新首页）
     */
    suspend fun completeDailyLearningAndWait(weekPlanId: Long, dailyPlanId: Long, studyDuration: Int) {
        try {
            val currentDate = getCurrentDateString()
            val progress = repository.upsertTodayProgress(
                weekPlanId = weekPlanId,
                dailyPlanId = dailyPlanId,
                studyDate = currentDate,
                isCompleted = true,
                isSkipped = false,
                studyDuration = studyDuration
            )
            _learningProgress.value = progress
            checkAndUnlockNextDay(dailyPlanId, weekPlanId)
            checkAndUnlockNextWeek(weekPlanId)
            recalculateProgressSync()
        } catch (e: Exception) {
            Log.e("TprViewModel", "Failed to complete daily learning for plan $dailyPlanId: ${e.message}", e)
        }
    }

    fun startTodayLesson() {
        viewModelScope.launch {
            try {
                _currentDailyPlan.value = null
                val allWeekPlans = repository.getAllWeekPlans()
                val unlocked = allWeekPlans.filter { !it.isLocked }
                var selectedWeek: WeekPlan? = null
                var selectedPlans: List<DailyPlan> = emptyList()
                var selectedDaily: DailyPlan? = null
                var latestProgress: LearningProgress? = null

                for (week in unlocked) {
                    val plans = repository.getDailyPlansByWeekPlanId(week.id)
                    val progressList = repository.getLearningProgressByWeekPlanId(week.id)
                    val completedIds = progressList.filter { it.isCompleted || it.isSkipped }
                        .map { it.dailyPlanId }.toSet()
                    val unfinished = plans.firstOrNull { !completedIds.contains(it.id) }
                    if (unfinished != null) {
                        selectedWeek = week
                        selectedPlans = plans
                        selectedDaily = unfinished
                        latestProgress = progressList.lastOrNull()
                        break
                    }
                }

                if (selectedWeek == null && unlocked.isNotEmpty()) {
                    selectedWeek = unlocked.last()
                    selectedPlans = repository.getDailyPlansByWeekPlanId(selectedWeek.id)
                    selectedDaily = selectedPlans.lastOrNull()
                    latestProgress = repository.getLearningProgressByWeekPlanId(selectedWeek.id).lastOrNull()
                }

                if (selectedWeek != null) {
                    _currentWeekPlan.value = selectedWeek
                    _dailyPlans.value = selectedPlans
                    _learningProgress.value = latestProgress
                    _currentDailyPlan.value = selectedDaily
                }
            } catch (e: Exception) {
                Log.e("TprViewModel", "Failed to start today lesson: ${e.message}", e)
            }
        }
    }

    fun resetAllProgress(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.resetAllProgress()
                _currentDailyPlan.value = null
                _learningProgress.value = null
                _weekPlans.value = repository.getAllWeekPlans()
                recalculateProgressSync()
                onDone()
            } catch (e: Exception) {
                Log.e("TprViewModel", "Failed to reset progress: ${e.message}", e)
            }
        }
    }

    private suspend fun recalculateProgressSync() {
        val allWeekPlans = repository.getAllWeekPlans()
        _weekPlans.value = allWeekPlans
        var totalPlans = 0
        var completedPlans = 0
        val perWeekMap = mutableMapOf<Long, Int>()
        for (weekPlan in allWeekPlans) {
            val dailyPlans = repository.getDailyPlansByWeekPlanId(weekPlan.id)
            totalPlans += dailyPlans.size
            val progressList = repository.getLearningProgressByWeekPlanId(weekPlan.id)
            val completedIds = progressList.filter { it.isCompleted || it.isSkipped }
                .map { it.dailyPlanId }.toSet()
            val weekDone = dailyPlans.count { completedIds.contains(it.id) }
            perWeekMap[weekPlan.id] = weekDone
            completedPlans += weekDone
        }
        _weekProgressMap.value = perWeekMap
        _totalProgress.value = if (totalPlans > 0) (completedPlans * 100) / totalPlans else 0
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

                val progress = repository.upsertTodayProgress(
                    weekPlanId = currentWeekId,
                    dailyPlanId = dailyPlanId,
                    studyDate = currentDate,
                    isCompleted = false,
                    isSkipped = true
                )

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

                val progress = repository.upsertTodayProgress(
                    weekPlanId = currentWeekId,
                    dailyPlanId = dailyPlanId,
                    studyDate = currentDate,
                    isCompleted = false,
                    isSkipped = false,
                    isExtended = true
                )

                _learningProgress.value = progress
            } catch (e: Exception) {
                Log.e("TprViewModel", "Failed to extend daily learning for plan $dailyPlanId: ${e.message}", e)
            }
        }
    }

    /**
     * 结算页「明天再巩固一天」：保留已获得的星星与连续打卡，将当天重置为待巩固状态，明天自动重练今天内容
     */
    suspend fun markDayForExtraPracticeAndWait(weekPlanId: Long, dailyPlanId: Long) {
        try {
            val currentDate = getCurrentDateString()
            val progress = repository.upsertTodayProgress(
                weekPlanId = weekPlanId,
                dailyPlanId = dailyPlanId,
                studyDate = currentDate,
                isCompleted = false,
                isSkipped = false,
                isExtended = true
            )
            _learningProgress.value = progress
            recalculateProgressSync()
        } catch (e: Exception) {
            Log.e("TprViewModel", "Failed to mark extra practice for plan $dailyPlanId: ${e.message}", e)
        }
    }

    fun loadDailyPlanDetailMedia(context: Context, dailyPlan: DailyPlan) {
        viewModelScope.launch {
            try {
                val weekPlan = repository.getWeekPlanById(dailyPlan.weekPlanId) ?: run {
                    _dailyPlanDetailMediaSegments.value = emptyList()
                    return@launch
                }
                val loader = TprManifestLoader(context)
                val manifest = loader.loadWeekManifest(weekPlan.stageId, weekPlan.weekNumber)
                val clipsForDay = manifest.clips.filter { it.dayNo == dailyPlan.dayNumber }
                val seeds = clipsForDay.mapIndexed { index, clip ->
                    TprClipMapping.toMediaSeed(clip, index)
                }

                // 若清单存在片段，始终按最新清单同步（确保显示清晰的英文+中文词名与准确时间区间）
                if (seeds.isNotEmpty()) {
                    _dailyPlanDetailMediaSegments.value = repository.ensureDailyPlanMediaFromSeeds(dailyPlan.id, seeds)
                } else {
                    _dailyPlanDetailMediaSegments.value = repository.getMediaSegmentsByDailyPlanId(dailyPlan.id)
                }
            } catch (e: Exception) {
                Log.e("TprViewModel", "Failed to load daily plan media: ${e.message}", e)
                _dailyPlanDetailMediaSegments.value = emptyList()
            }
        }
    }

    suspend fun getMediaResourceForId(mediaResourceId: Long): MediaResource? {
        val entity = repository.getMediaResourceEntityById(mediaResourceId) ?: return null
        return with(com.example.myapp.media.catalog.MediaCatalogNormalizer) { entity.toDomainModel() }
    }

    suspend fun loadWeeklyReport(profile: com.example.myapp.profile.ChildProfile): com.example.myapp.tpr.ui.WeeklyReport {
        val targetWeek = _currentWeekPlan.value ?: _weekPlans.value.firstOrNull() ?: repository.getAllWeekPlans().firstOrNull()
        val progressList = targetWeek?.let {
            repository.getLearningProgressByWeekPlanId(it.id)
        }.orEmpty()
        val completedCount = progressList.count { it.isCompleted }
        val totalMins = progressList.sumOf { it.studyDuration.coerceAtLeast(0) }
        val vocabCount = targetWeek?.coreVocabulary
            ?.split(',')
            ?.count { it.isNotBlank() } ?: 0
        return com.example.myapp.tpr.ui.WeeklyReport(
            weekNumber = targetWeek?.weekNumber ?: 1,
            studyDays = completedCount,
            totalMinutes = totalMins,
            vocabularyLearned = if (completedCount > 0) vocabCount else 0,
            consecutiveDays = profile.consecutiveDays,
            starsEarned = profile.totalStars,
            completedWeekdayIndices = profile.completedWeekdaysInCurrentWeek(),
            unlockedStickersCount = profile.unlockedStickers.size
        )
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
                    
                    val pushDailyPlanIds = dailyPlans.filter { it.isKeyDay }.map { it.id }.toSet()
                    val completedDailyPlanIds = progressList.filter { it.isCompleted || it.isSkipped }.map { it.dailyPlanId }.toSet()

                    if (pushDailyPlanIds.isNotEmpty() && completedDailyPlanIds.containsAll(pushDailyPlanIds)) {
                        // 当前周已完成，按同阶段解锁下一周
                        val nextWeekNumber = currentWeekPlan.weekNumber + 1
                        val nextWeekPlan = repository.getWeekPlanByStageAndWeekNumber(
                            currentWeekPlan.subjectId,
                            currentWeekPlan.stageId,
                            nextWeekNumber
                        ) ?: repository.getWeekPlanByWeekNumber(nextWeekNumber)
                        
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
                val perWeekMap = mutableMapOf<Long, Int>()
                
                // 遍历所有周计划
                for (weekPlan in allWeekPlans) {
                    val dailyPlans = repository.getDailyPlansByWeekPlanId(weekPlan.id)
                    totalPlans += dailyPlans.size
                    
                    // 获取该周的学习进度
                    val progressList = repository.getLearningProgressByWeekPlanId(weekPlan.id)
                    val completedDailyPlanIds = progressList.filter { it.isCompleted || it.isSkipped }.map { it.dailyPlanId }.toSet()
                    val weekDone = dailyPlans.count { completedDailyPlanIds.contains(it.id) }
                    perWeekMap[weekPlan.id] = weekDone
                    completedPlans += weekDone
                }
                _weekProgressMap.value = perWeekMap
                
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
