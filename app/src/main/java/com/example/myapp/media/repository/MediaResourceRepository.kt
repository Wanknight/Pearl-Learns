package com.example.myapp.media.repository

import com.example.myapp.database.AppDatabase
import com.example.myapp.database.MediaResource

/**
 * 媒体资源仓库类
 * 处理与数据库的交互，管理媒体资源的增删改查和分类查询
 */
class MediaResourceRepository(private val database: AppDatabase) {
    // 插入媒体资源
    suspend fun insertMediaResource(resource: MediaResource): Long {
        return database.mediaResourceDao().insert(resource)
    }
    
    // 插入多个媒体资源
    suspend fun insertAllMediaResources(resources: List<MediaResource>): List<Long> {
        return database.mediaResourceDao().insertAll(resources)
    }
    
    // 根据ID查询媒体资源
    suspend fun getMediaResourceById(id: Long): MediaResource? {
        return database.mediaResourceDao().getById(id)
    }
    
    // 查询所有媒体资源
    suspend fun getAllMediaResources(): List<MediaResource> {
        return database.mediaResourceDao().getAll()
    }
    
    // 根据类型查询媒体资源
    suspend fun getMediaResourcesByType(type: String): List<MediaResource> {
        return database.mediaResourceDao().getByType(type)
    }
    
    // 根据来源查询媒体资源
    suspend fun getMediaResourcesBySource(source: String): List<MediaResource> {
        return database.mediaResourceDao().getBySource(source)
    }
    
    // 根据主题查询媒体资源
    suspend fun getMediaResourcesByTheme(theme: String): List<MediaResource> {
        return database.mediaResourceDao().getByTheme(theme)
    }
    
    // 根据阶段查询媒体资源
    suspend fun getMediaResourcesByStage(stage: String): List<MediaResource> {
        return database.mediaResourceDao().getByStage(stage)
    }
    
    // 查询收藏的媒体资源
    suspend fun getFavoriteMediaResources(): List<MediaResource> {
        return database.mediaResourceDao().getFavorites()
    }
    
    // 更新媒体资源
    suspend fun updateMediaResource(resource: MediaResource) {
        database.mediaResourceDao().update(resource)
    }
    
    // 更新媒体资源的收藏状态
    suspend fun updateFavoriteStatus(id: Long, isFavorite: Boolean) {
        database.mediaResourceDao().updateFavoriteStatus(id, isFavorite)
    }
    
    // 搜索媒体资源
    suspend fun searchMediaResources(keyword: String): List<MediaResource> {
        return database.mediaResourceDao().search(keyword)
    }
}
