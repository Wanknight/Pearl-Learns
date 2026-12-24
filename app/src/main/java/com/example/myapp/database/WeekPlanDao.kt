package com.example.myapp.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

/**
 * 周计划DAO接口
 * 定义周计划相关的数据库操作方法
 */
@Dao
interface WeekPlanDao {
    // 插入周计划
    @Insert
    suspend fun insert(weekPlan: WeekPlan): Long
    
    // 插入多个周计划
    @Insert
    suspend fun insertAll(weekPlans: List<WeekPlan>): List<Long>
    
    // 根据ID查询周计划
    @Query("SELECT * FROM week_plans WHERE id = :id")
    suspend fun getById(id: Long): WeekPlan?
    
    // 查询所有周计划（按学科、阶段、周次有序排列，避免多阶段交叉混排）
    @Query("SELECT * FROM week_plans ORDER BY subjectId ASC, stageId ASC, weekNumber ASC")
    suspend fun getAll(): List<WeekPlan>

    // 按学科查询周计划
    @Query("SELECT * FROM week_plans WHERE subjectId = :subjectId ORDER BY weekNumber ASC")
    suspend fun getBySubject(subjectId: String): List<WeekPlan>

    // 按学科与阶段查询周计划
    @Query("SELECT * FROM week_plans WHERE subjectId = :subjectId AND stageId = :stageId ORDER BY weekNumber ASC")
    suspend fun getBySubjectAndStage(subjectId: String, stageId: String): List<WeekPlan>
    
    // 根据周数查询周计划
    @Query("SELECT * FROM week_plans WHERE weekNumber = :weekNumber LIMIT 1")
    suspend fun getByWeekNumber(weekNumber: Int): WeekPlan?

    @Query("SELECT * FROM week_plans WHERE subjectId = :subjectId AND weekNumber = :weekNumber LIMIT 1")
    suspend fun getBySubjectAndWeekNumber(subjectId: String, weekNumber: Int): WeekPlan?

    @Query("SELECT * FROM week_plans WHERE subjectId = :subjectId AND stageId = :stageId AND weekNumber = :weekNumber LIMIT 1")
    suspend fun getBySubjectStageAndWeekNumber(subjectId: String, stageId: String, weekNumber: Int): WeekPlan?
    
    // 更新周计划
    @Update
    suspend fun update(weekPlan: WeekPlan)
    
    // 更新周计划的锁定状态
    @Query("UPDATE week_plans SET isLocked = :isLocked WHERE id = :id")
    suspend fun updateLockStatus(id: Long, isLocked: Boolean)
    
    // 更新周计划的已使用顺延次数
    @Query("UPDATE week_plans SET usedExtensions = :usedExtensions WHERE id = :id")
    suspend fun updateUsedExtensions(id: Long, usedExtensions: Int)
}
