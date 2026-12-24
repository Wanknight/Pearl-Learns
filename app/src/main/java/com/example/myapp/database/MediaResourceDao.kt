package com.example.myapp.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

/**
 * 媒体资源DAO接口
 * 定义媒体资源相关的数据库操作方法
 */
@Dao
interface MediaResourceDao {
    // 插入媒体资源
    @Insert
    suspend fun insert(resource: MediaResourceEntity): Long
    
    // 插入多个媒体资源
    @Insert
    suspend fun insertAll(resources: List<MediaResourceEntity>): List<Long>
    
    // 根据ID查询媒体资源
    @Query("SELECT * FROM media_resources WHERE id = :id")
    suspend fun getById(id: Long): MediaResourceEntity?
    
    // 查询所有媒体资源
    @Query("SELECT * FROM media_resources ORDER BY title ASC")
    suspend fun getAll(): List<MediaResourceEntity>
    
    // 根据类型查询媒体资源
    @Query("SELECT * FROM media_resources WHERE type = :type ORDER BY title ASC")
    suspend fun getByType(type: String): List<MediaResourceEntity>
    
    // 根据来源查询媒体资源
    @Query("SELECT * FROM media_resources WHERE source = :source ORDER BY title ASC")
    suspend fun getBySource(source: String): List<MediaResourceEntity>
    
    // 根据主题查询媒体资源
    @Query("SELECT * FROM media_resources WHERE theme = :theme ORDER BY title ASC")
    suspend fun getByTheme(theme: String): List<MediaResourceEntity>
    
    // 根据阶段查询媒体资源
    @Query("SELECT * FROM media_resources WHERE stage = :stage ORDER BY title ASC")
    suspend fun getByStage(stage: String): List<MediaResourceEntity>
    
    // 查询收藏的媒体资源
    @Query("SELECT * FROM media_resources WHERE isFavorite = 1 ORDER BY title ASC")
    suspend fun getFavorites(): List<MediaResourceEntity>
    
    // 更新媒体资源
    @Update
    suspend fun update(resource: MediaResourceEntity)
    
    // 更新媒体资源的收藏状态
    @Query("UPDATE media_resources SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavoriteStatus(id: Long, isFavorite: Boolean)

    // 根据标题、阶段、类型查询媒体资源
    @Query("SELECT * FROM media_resources WHERE title = :title AND stage = :stage AND type = :type LIMIT 1")
    suspend fun getByTitleStageType(title: String, stage: String, type: String): MediaResourceEntity?

    // 根据标题、阶段、类型更新收藏状态
    @Query("UPDATE media_resources SET isFavorite = :isFavorite WHERE title = :title AND stage = :stage AND type = :type")
    suspend fun updateFavoriteStatusByKey(title: String, stage: String, type: String, isFavorite: Boolean): Int

    @Query("SELECT * FROM media_resources WHERE path = :path LIMIT 1")
    suspend fun getByPath(path: String): MediaResourceEntity?
    
    // 根据关键词搜索媒体资源
    @Query("SELECT * FROM media_resources WHERE title LIKE '%' || :keyword || '%' OR source LIKE '%' || :keyword || '%' OR theme LIKE '%' || :keyword || '%' OR stage LIKE '%' || :keyword || '%' ORDER BY title ASC")
    suspend fun search(keyword: String): List<MediaResourceEntity>
}
