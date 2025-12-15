package com.example.myapp.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

/**
 * 每日计划DAO接口
 * 定义每日计划相关的数据库操作方法
 */
@Dao
interface DailyPlanDao {
    // 插入每日计划
    @Insert
    suspend fun insert(dailyPlan: DailyPlan): Long
    
    // 插入多个每日计划
    @Insert
    suspend fun insertAll(dailyPlans: List<DailyPlan>): List<Long>
    
    // 根据ID查询每日计划
    @Query("SELECT * FROM daily_plans WHERE id = :id")
    suspend fun getById(id: Long): DailyPlan?
    
    // 根据周计划ID查询所有每日计划
    @Query("SELECT * FROM daily_plans WHERE weekPlanId = :weekPlanId ORDER BY dayNumber ASC")
    suspend fun getByWeekPlanId(weekPlanId: Long): List<DailyPlan>
    
    // 根据周计划ID和周内天数查询每日计划
    @Query("SELECT * FROM daily_plans WHERE weekPlanId = :weekPlanId AND dayNumber = :dayNumber")
    suspend fun getByWeekPlanIdAndDayNumber(weekPlanId: Long, dayNumber: Int): DailyPlan?
    
    // 更新每日计划
    @Update
    suspend fun update(dailyPlan: DailyPlan)
}
