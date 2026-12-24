package com.example.myapp.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

/**
 * 学习进度DAO接口
 * 定义学习进度相关的数据库操作方法
 */
@Dao
interface LearningProgressDao {
    // 插入学习进度
    @Insert
    suspend fun insert(progress: LearningProgress): Long
    
    // 插入多个学习进度
    @Insert
    suspend fun insertAll(progresses: List<LearningProgress>): List<Long>
    
    // 根据ID查询学习进度
    @Query("SELECT * FROM learning_progress WHERE id = :id")
    suspend fun getById(id: Long): LearningProgress?
    
    // 根据周计划ID查询所有学习进度
    @Query("SELECT * FROM learning_progress WHERE weekPlanId = :weekPlanId ORDER BY studyDate ASC")
    suspend fun getByWeekPlanId(weekPlanId: Long): List<LearningProgress>
    
    // 根据每日计划ID查询学习进度
    @Query("SELECT * FROM learning_progress WHERE dailyPlanId = :dailyPlanId")
    suspend fun getByDailyPlanId(dailyPlanId: Long): List<LearningProgress>
    
    // 根据日期查询学习进度
    @Query("SELECT * FROM learning_progress WHERE studyDate = :studyDate")
    suspend fun getByStudyDate(studyDate: String): List<LearningProgress>

    @Query("SELECT * FROM learning_progress WHERE studyDate = :studyDate AND dailyPlanId = :dailyPlanId LIMIT 1")
    suspend fun getByStudyDateAndDailyPlanId(studyDate: String, dailyPlanId: Long): LearningProgress?
    
    // 更新学习进度
    @Update
    suspend fun update(progress: LearningProgress)
    
    // 更新学习进度的完成状态
    @Query("UPDATE learning_progress SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun updateCompletionStatus(id: Long, isCompleted: Boolean)
    
    // 查询最近的学习进度
    @Query("SELECT * FROM learning_progress ORDER BY studyDate DESC, updatedAt DESC, id DESC LIMIT 1")
    suspend fun getLatestProgress(): LearningProgress?

    // 根据周计划ID和每日计划ID查询学习进度
    @Query("SELECT * FROM learning_progress WHERE weekPlanId = :weekPlanId AND dailyPlanId = :dailyPlanId LIMIT 1")
    suspend fun getByWeekPlanIdAndDailyPlanId(weekPlanId: Long, dailyPlanId: Long): LearningProgress?

    @Query("DELETE FROM learning_progress")
    suspend fun deleteAll()
}
