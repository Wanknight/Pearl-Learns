package com.example.myapp.media.repository

import com.example.myapp.database.AppDatabase
import com.example.myapp.database.MediaResourceEntity
import com.example.myapp.model.MediaResource

/**
 * 媒体资源仓库类
 * 处理与数据库的交互，管理媒体资源的增删改查和分类查询
 */
class MediaResourceRepository(private val database: AppDatabase) {
    // 将MediaResourceEntity转换为MediaResource模型
    private fun MediaResourceEntity.toModel(): MediaResource {
        return MediaResource(
            id = this.id.toString(),
            name = this.title,
            type = when (this.type.lowercase()) {
                "audio" -> MediaResource.Type.AUDIO
                "video" -> MediaResource.Type.VIDEO
                else -> MediaResource.Type.AUDIO
            },
            uri = this.path,
            source = MediaResource.Source.RAW, // 默认来源为raw
            duration = this.duration,
            theme = this.theme,
            stage = this.stage,
            isFavorite = this.isFavorite,
            subtitleUri = this.subtitlePath
        )
    }
    
    // 将MediaResource模型转换为MediaResourceEntity
    private fun MediaResource.toEntity(): MediaResourceEntity {
        return MediaResourceEntity(
            id = this.id.toLongOrNull() ?: 0,
            title = this.name,
            type = this.type.name.lowercase(),
            path = this.uri,
            duration = this.duration,
            source = "", // 来源字段暂时未使用
            theme = this.theme,
            stage = this.stage,
            isFavorite = this.isFavorite,
            subtitlePath = this.subtitleUri
        )
    }
    
    // 插入媒体资源
    suspend fun insertMediaResource(resource: MediaResource): Long {
        return database.mediaResourceDao().insert(resource.toEntity())
    }
    
    // 插入多个媒体资源
    suspend fun insertAllMediaResources(resources: List<MediaResource>): List<Long> {
        return database.mediaResourceDao().insertAll(resources.map { it.toEntity() })
    }
    
    // 根据ID查询媒体资源
    suspend fun getMediaResourceById(id: Long): MediaResource? {
        return database.mediaResourceDao().getById(id)?.toModel()
    }
    
    // 查询所有媒体资源
    suspend fun getAllMediaResources(): List<MediaResource> {
        return database.mediaResourceDao().getAll().map { it.toModel() }
    }
    
    // 根据类型查询媒体资源
    suspend fun getMediaResourcesByType(type: String): List<MediaResource> {
        return database.mediaResourceDao().getByType(type).map { it.toModel() }
    }
    
    // 根据来源查询媒体资源
    suspend fun getMediaResourcesBySource(source: String): List<MediaResource> {
        return database.mediaResourceDao().getBySource(source).map { it.toModel() }
    }
    
    // 根据主题查询媒体资源
    suspend fun getMediaResourcesByTheme(theme: String): List<MediaResource> {
        return database.mediaResourceDao().getByTheme(theme).map { it.toModel() }
    }
    
    // 根据阶段查询媒体资源
    suspend fun getMediaResourcesByStage(stage: String): List<MediaResource> {
        return database.mediaResourceDao().getByStage(stage).map { it.toModel() }
    }
    
    // 查询收藏的媒体资源
    suspend fun getFavoriteMediaResources(): List<MediaResource> {
        return database.mediaResourceDao().getFavorites().map { it.toModel() }
    }
    
    // 更新媒体资源
    suspend fun updateMediaResource(resource: MediaResource) {
        database.mediaResourceDao().update(resource.toEntity())
    }
    
    // 更新媒体资源的收藏状态
    suspend fun updateFavoriteStatus(id: Long, isFavorite: Boolean) {
        database.mediaResourceDao().updateFavoriteStatus(id, isFavorite)
    }

    suspend fun setFavoriteStatus(resource: MediaResource, isFavorite: Boolean) {
        val dao = database.mediaResourceDao()
        val type = resource.type.name.lowercase()
        val existing = dao.getByTitleStageType(resource.name, resource.stage, type)
        if (existing != null) {
            dao.updateFavoriteStatus(existing.id, isFavorite)
            return
        }

        dao.insert(
            MediaResourceEntity(
                title = resource.name,
                type = type,
                path = resource.uri,
                duration = resource.duration,
                source = resource.source.name.lowercase(),
                theme = resource.theme,
                stage = resource.stage,
                isFavorite = isFavorite,
                subtitlePath = resource.subtitleUri
            )
        )
    }
    
    // 搜索媒体资源
    suspend fun searchMediaResources(keyword: String): List<MediaResource> {
        return database.mediaResourceDao().search(keyword).map { it.toModel() }
    }
}
