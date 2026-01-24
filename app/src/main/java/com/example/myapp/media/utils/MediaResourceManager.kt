package com.example.myapp.media.utils

import android.content.Context
import android.util.Log
import com.example.myapp.model.MediaResource

/**
 * 媒体资源管理工具类
 * 负责扫描和管理所有音视频资源，包括assets、raw和外部存储
 * 返回统一的MediaResource模型
 */
class MediaResourceManager(
    private val context: Context,
    private val includeExternalFiles: Boolean = false
) {
    private val TAG = "MediaResourceManager"
    private var cachedResources: List<MediaResource> = emptyList()
    private var isScanned = false

    private val assetsScanner = AssetsMediaScanner(context)
    private val externalFilesScanner = ExternalFilesMediaScanner(context)
    
    /**
     * 扫描所有媒体资源
     * @return 统一的MediaResource模型列表
     */
    fun scanMediaResources(): List<MediaResource> {
        Log.i(TAG, "开始扫描所有媒体资源")

        val resources = buildList {
            addAll(assetsScanner.scan())
            if (includeExternalFiles) {
                addAll(externalFilesScanner.scan())
            }
        }

        val deduped = resources
            .distinctBy { "${it.type.name}|${it.uri}" }
            .sortedWith(compareBy<MediaResource>({ it.stage }, { it.type.name }, { it.name }))

        cachedResources = deduped
        isScanned = true

        Log.i(TAG, "扫描完成，共找到 ${deduped.size} 个媒体资源")
        return deduped
    }
    
    /**
     * 获取缓存的媒体资源列表
     * 如果未扫描过，则先扫描
     * @return 统一的MediaResource模型列表
     */
    fun getMediaResources(): List<MediaResource> {
        if (!isScanned) {
            return scanMediaResources()
        }
        return cachedResources
    }
    
    /**
     * 根据文件名查找媒体资源
     * @param filename 文件名
     * @return 匹配的统一MediaResource模型，或null
     */
    fun getMediaResourceByFilename(filename: String): MediaResource? {
        val resources = getMediaResources()
        return resources.find { it.uri.endsWith(filename) }
    }
    
    /**
     * 根据标题和阶段查找媒体资源
     * @param title 资源标题
     * @param stage 资源阶段
     * @return 匹配的统一MediaResource模型，或null
     */
    fun getMediaResourceByTitleAndStage(title: String, stage: String): MediaResource? {
        val resources = getMediaResources()
        
        // 先尝试精确匹配标题和阶段
        var resource = resources.find { 
            it.name == title && it.stage == stage 
        }
        
        // 如果没有找到，尝试匹配标题（不包含扩展名）和阶段
        if (resource == null) {
            val titleWithoutExt = title.substringBeforeLast('.')
            resource = resources.find { 
                it.name.substringBeforeLast('.') == titleWithoutExt && it.stage == stage
            }
        }
        
        return resource
    }
    
    /**
     * 根据核心歌曲名查找媒体资源
     * @param coreSong 核心歌曲名
     * @return 匹配的统一MediaResource模型，或null
     */
    fun getMediaResourceByCoreSong(coreSong: String): MediaResource? {
        val resources = getMediaResources()
        
        // 先尝试通过URI匹配文件名
        var resource = resources.find { it.uri.endsWith(coreSong) }
        
        // 如果没有找到，尝试匹配文件名（不包含扩展名）
        if (resource == null) {
            val coreSongWithoutExt = coreSong.substringBeforeLast('.')
            resource = resources.find { 
                it.uri.endsWith(coreSongWithoutExt) || 
                it.uri.endsWith("$coreSongWithoutExt.") ||
                it.uri.endsWith("/$coreSongWithoutExt")
            }
        }
        
        // 如果还是没有找到，尝试匹配名称
        if (resource == null) {
            resource = resources.find { it.name == coreSong }
        }
        
        return resource
    }
    
    /**
     * 根据类型获取媒体资源
     * @param type 资源类型：AUDIO/VIDEO
     * @return 统一的MediaResource模型列表
     */
    fun getMediaResourcesByType(type: MediaResource.Type): List<MediaResource> {
        val resources = getMediaResources()
        return resources.filter { it.type == type }
    }
    
    /**
     * 根据来源获取媒体资源
     * @param source 资源来源：ASSETS/RAW
     * @return 统一的MediaResource模型列表
     */
    fun getMediaResourcesBySource(source: MediaResource.Source): List<MediaResource> {
        val resources = getMediaResources()
        return resources.filter { it.source == source }
    }
    
    /**
     * 根据阶段获取媒体资源
     * @param stage 阶段：萌芽期、联动期、爆发期、表达期
     * @return 统一的MediaResource模型列表
     */
    fun getMediaResourcesByStage(stage: String): List<MediaResource> {
        val resources = getMediaResources()
        return resources.filter { it.stage == stage }
    }
    
    /**
     * 搜索媒体资源
     * @param keyword 搜索关键词
     * @return 匹配的统一MediaResource模型列表
     */
    fun searchMediaResources(keyword: String): List<MediaResource> {
        if (keyword.isEmpty()) {
            return getMediaResources()
        }
        
        val resources = getMediaResources()
        val lowerKeyword = keyword.lowercase()
        return resources.filter { 
            it.name.lowercase().contains(lowerKeyword) || 
            it.uri.lowercase().contains(lowerKeyword) ||
            it.stage.lowercase().contains(lowerKeyword)
        }
    }
    
    /**
     * 刷新媒体资源列表
     * @return 刷新后的统一MediaResource模型列表
     */
    fun refreshMediaResources(): List<MediaResource> {
        isScanned = false
        return scanMediaResources()
    }

    fun releaseResources() {
        cachedResources = emptyList()
        isScanned = false
    }
}
