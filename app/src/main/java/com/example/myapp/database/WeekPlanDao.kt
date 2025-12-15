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
    
    // 查询所有周计划
    @Query("SELECT * FROM week_plans ORDER BY weekNumber ASC")
    suspend fun getAll(): List<WeekPlan>
    
    // 根据周数查询周计划
    @Query("SELECT * FROM week_plans WHERE weekNumber = :weekNumber")
    suspend fun getByWeekNumber(weekNumber: Int): WeekPlan?
    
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
