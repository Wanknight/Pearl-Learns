package com.example.myapp.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/**
 * 每日计划媒体关联表DAO接口
 * 提供每日计划与媒体片段关联关系的数据访问和管理功能
 */
@Dao
interface DailyPlanMediaDao {
    /**
     * 插入每日计划媒体关联关系
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(dailyPlanMedia: DailyPlanMedia): Long
    
    /**
     * 插入多个每日计划媒体关联关系
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(dailyPlanMediaList: List<DailyPlanMedia>): List<Long>
    
    /**
     * 根据每日计划ID查询关联的媒体片段ID列表
     */
    @Query("SELECT mediaSegmentId FROM daily_plan_media WHERE dailyPlanId = :dailyPlanId ORDER BY playOrder")
    suspend fun getMediaSegmentIdsByDailyPlanId(dailyPlanId: Long): List<Long>
    
    /**
     * 根据每日计划ID查询关联的完整媒体片段信息
     */
    @Query("""
        SELECT ms.* FROM media_segments ms
        INNER JOIN daily_plan_media dpm ON ms.id = dpm.mediaSegmentId
        WHERE dpm.dailyPlanId = :dailyPlanId
        ORDER BY dpm.playOrder
    """)
    suspend fun getMediaSegmentsByDailyPlanId(dailyPlanId: Long): List<MediaSegment>
    
    /**
     * 根据每日计划ID和媒体片段ID查询关联关系
     */
    @Query("SELECT * FROM daily_plan_media WHERE dailyPlanId = :dailyPlanId ORDER BY playOrder")
    suspend fun getAllByDailyPlanId(dailyPlanId: Long): List<DailyPlanMedia>

    @Query("SELECT * FROM daily_plan_media WHERE dailyPlanId = :dailyPlanId AND mediaSegmentId = :mediaSegmentId")
    suspend fun getByDailyPlanIdAndMediaSegmentId(dailyPlanId: Long, mediaSegmentId: Long): DailyPlanMedia?
    
    /**
     * 根据每日计划ID删除所有关联关系
     */
    @Query("DELETE FROM daily_plan_media WHERE dailyPlanId = :dailyPlanId")
    suspend fun deleteByDailyPlanId(dailyPlanId: Long): Int
    
    /**
     * 根据媒体片段ID删除所有关联关系
     */
    @Query("DELETE FROM daily_plan_media WHERE mediaSegmentId = :mediaSegmentId")
    suspend fun deleteByMediaSegmentId(mediaSegmentId: Long): Int
    
    /**
     * 获取每日计划的媒体片段总数
     */
    @Query("SELECT COUNT(*) FROM daily_plan_media WHERE dailyPlanId = :dailyPlanId")
    suspend fun getMediaSegmentCountByDailyPlanId(dailyPlanId: Long): Int
}