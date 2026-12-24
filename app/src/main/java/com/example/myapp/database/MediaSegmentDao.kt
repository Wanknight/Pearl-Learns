package com.example.myapp.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

/**
 * 媒体片段DAO接口
 * 提供媒体片段数据的访问和管理功能
 */
@Dao
interface MediaSegmentDao {
    /**
     * 插入媒体片段
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(segment: MediaSegment): Long
    
    /**
     * 插入多个媒体片段
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(segments: List<MediaSegment>): List<Long>
    
    /**
     * 根据ID查询媒体片段
     */
    @Query("SELECT * FROM media_segments WHERE id = :id")
    suspend fun getById(id: Long): MediaSegment?
    
    /**
     * 根据媒体资源ID查询所有片段
     */
    @Query("SELECT * FROM media_segments WHERE mediaResourceId = :mediaResourceId ORDER BY orderIndex")
    suspend fun getByMediaResourceId(mediaResourceId: Long): List<MediaSegment>

    @Query("""
        SELECT * FROM media_segments
        WHERE mediaResourceId = :mediaResourceId
          AND startTime = :startTime
          AND endTime = :endTime
        LIMIT 1
    """)
    suspend fun getByResourceAndTimes(mediaResourceId: Long, startTime: Long, endTime: Long): MediaSegment?
    
    /**
     * 查询所有媒体片段
     */
    @Query("SELECT * FROM media_segments ORDER BY id")
    suspend fun getAll(): List<MediaSegment>
    
    /**
     * 更新媒体片段
     */
    @Update
    suspend fun update(segment: MediaSegment): Int
    
    /**
     * 根据ID删除媒体片段
     */
    @Query("DELETE FROM media_segments WHERE id = :id")
    suspend fun deleteById(id: Long): Int
    
    /**
     * 根据媒体资源ID删除所有片段
     */
    @Query("DELETE FROM media_segments WHERE mediaResourceId = :mediaResourceId")
    suspend fun deleteByMediaResourceId(mediaResourceId: Long): Int
}
