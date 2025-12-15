package com.example.myapp.tpr.repository

import com.example.myapp.database.AppDatabase
import com.example.myapp.database.DailyPlan
import com.example.myapp.database.LearningProgress
import com.example.myapp.database.MediaSegment
import com.example.myapp.database.WeekPlan

/**
 * TPR模块仓库类
 * 处理与数据库的交互，管理周计划、每日计划和学习进度的数据访问
 */
class TprRepository(private val database: AppDatabase) {
    // 周计划相关操作
    suspend fun insertWeekPlan(weekPlan: WeekPlan): Long {
        return database.weekPlanDao().insert(weekPlan)
    }
    
    suspend fun getAllWeekPlans(): List<WeekPlan> {
        return database.weekPlanDao().getAll()
    }

    suspend fun getWeekPlanById(id: Long): WeekPlan? {
        return database.weekPlanDao().getById(id)
    }
    
    suspend fun getWeekPlanByWeekNumber(weekNumber: Int): WeekPlan? {
        return database.weekPlanDao().getByWeekNumber(weekNumber)
    }
    
    suspend fun updateWeekPlan(weekPlan: WeekPlan) {
        database.weekPlanDao().update(weekPlan)
    }
    
    suspend fun updateWeekPlanLockStatus(id: Long, isLocked: Boolean) {
        database.weekPlanDao().updateLockStatus(id, isLocked)
    }

    // 每日计划相关操作
    suspend fun insertDailyPlan(dailyPlan: DailyPlan): Long {
        return database.dailyPlanDao().insert(dailyPlan)
    }
    
    suspend fun getDailyPlansByWeekPlanId(weekPlanId: Long): List<DailyPlan> {
        return database.dailyPlanDao().getByWeekPlanId(weekPlanId)
    }

    suspend fun getDailyPlanById(id: Long): DailyPlan? {
        return database.dailyPlanDao().getById(id)
    }
    
    suspend fun getDailyPlanByWeekPlanIdAndDayNumber(weekPlanId: Long, dayNumber: Int): DailyPlan? {
        return database.dailyPlanDao().getByWeekPlanIdAndDayNumber(weekPlanId, dayNumber)
    }
    
    // 每日计划媒体关联相关操作
    suspend fun getMediaSegmentsByDailyPlanId(dailyPlanId: Long): List<MediaSegment> {
        return database.dailyPlanMediaDao().getMediaSegmentsByDailyPlanId(dailyPlanId)
    }
    
    suspend fun getMediaSegmentIdsByDailyPlanId(dailyPlanId: Long): List<Long> {
        return database.dailyPlanMediaDao().getMediaSegmentIdsByDailyPlanId(dailyPlanId)
    }
    
    // 学习进度相关操作
    suspend fun insertLearningProgress(progress: LearningProgress): Long {
        return database.learningProgressDao().insert(progress)
    }
    
    suspend fun updateLearningProgress(progress: LearningProgress) {
        database.learningProgressDao().update(progress)
    }

    suspend fun getLearningProgressByWeekPlanId(weekPlanId: Long): List<LearningProgress> {
        return database.learningProgressDao().getByWeekPlanId(weekPlanId)
    }
    
    suspend fun getLatestLearningProgress(): LearningProgress? {
        return database.learningProgressDao().getLatestProgress()
    }
}
