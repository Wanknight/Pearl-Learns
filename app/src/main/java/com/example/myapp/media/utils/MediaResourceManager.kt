package com.example.myapp.media.utils

import android.content.Context
import android.content.res.AssetManager
import android.content.res.Resources
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.util.Log
import com.example.myapp.model.MediaResource
import java.io.File
import java.io.IOException

/**
 * 媒体资源管理工具类
 * 负责扫描和管理所有音视频资源，包括assets、raw和外部存储
 * 返回统一的MediaResource模型
 */
class MediaResourceManager(private val context: Context) {
    private val TAG = "MediaResourceManager"
    private var cachedResources: List<MediaResource> = emptyList()
    private var isScanned = false
    
    /**
     * 阶段映射，用于从目录名获取阶段
     */
    private val stageMapping = mapOf(
        "萌芽期" to "萌芽期",
        "联动期" to "联动期",
        "爆发期" to "爆发期",
        "表达期" to "表达期"
    )
    
    /**
     * 音频文件扩展名
     */
    private val audioExtensions = listOf("mp3", "wav", "aac", "m4a")
    
    /**
     * 视频文件扩展名
     */
    private val videoExtensions = listOf("mp4", "avi", "mkv", "mov")
    
    /**
     * 扫描所有媒体资源
     * @return 统一的MediaResource模型列表
     */
    fun scanMediaResources(): List<MediaResource> {
        val resources = mutableListOf<MediaResource>()
        
        Log.i(TAG, "开始扫描所有媒体资源")
        
        // 扫描assets目录下的资源
        scanAssetsResources(resources)
        
        // 扫描raw目录下的资源
        scanRawResources(resources)
        
        // 扫描外部存储中的资源（兼容现有逻辑）
        scanExternalStorageResources(resources)
        
        cachedResources = resources
        isScanned = true
        
        Log.i(TAG, "扫描完成，共找到 ${resources.size} 个媒体资源")
        return resources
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
     * 扫描assets目录下的所有资源
     */
    private fun scanAssetsResources(resources: MutableList<MediaResource>) {
        val assetManager = context.assets
        val stages = listOf("萌芽期", "联动期", "爆发期", "表达期")
        
        // 扫描assets中的音频资源
        stages.forEach { stage ->
            scanAssetsDirectory(assetManager, "audio/$stage", MediaResource.Type.AUDIO, stage, resources)
        }
        
        // 扫描assets中的视频资源
        stages.forEach { stage ->
            scanAssetsDirectory(assetManager, "video/$stage", MediaResource.Type.VIDEO, stage, resources)
        }
    }
    
    /**
     * 扫描assets目录下的特定文件夹
     */
    private fun scanAssetsDirectory(
        assetManager: AssetManager,
        assetPath: String,
        type: MediaResource.Type,
        stage: String,
        resources: MutableList<MediaResource>
    ) {
        try {
            val files = assetManager.list(assetPath)
            if (files.isNullOrEmpty()) {
                Log.w(TAG, "assets/$assetPath 目录下未找到文件")
                return
            }
            
            files.forEach { fileName ->
                val fullAssetPath = "$assetPath/$fileName"
                val extension = fileName.substringAfterLast('.', "").lowercase()
                
                // 验证文件类型
                if (!isSupportedMediaFile(extension, type)) {
                    return@forEach
                }
                
                // 创建assets资源的URI
                val uri = "asset:///$fullAssetPath"
                val name = fileName.substringBeforeLast('.')
                
                // 创建统一的MediaResource模型
                val resource = MediaResource(
                    id = uri,
                    name = name,
                    type = type,
                    uri = uri,
                    source = MediaResource.Source.ASSETS,
                    stage = stage
                )
                
                resources.add(resource)
                Log.i(TAG, "找到assets资源: $fullAssetPath")
            }
        } catch (e: IOException) {
            Log.e(TAG, "扫描assets目录失败: $assetPath, 错误: ${e.message}", e)
        }
    }
    
    /**
     * 扫描raw目录下的所有资源
     */
    private fun scanRawResources(resources: MutableList<MediaResource>) {
        val resourcesObj = context.resources
        val packageName = context.packageName
        
        try {
            // 获取raw目录下所有资源的ID和名称
            val rawResources = resourcesObj.assets.list("raw")?.filterNotNull() ?: emptyList()
            
            rawResources.forEach { resourceName ->
                val resourceId = resourcesObj.getIdentifier(resourceName, "raw", packageName)
                if (resourceId == 0) {
                    Log.w(TAG, "未找到raw资源: $resourceName")
                    return@forEach
                }
                
                // 创建raw资源的URI
                val uri = Uri.parse("android.resource://$packageName/raw/$resourceName").toString()
                val extension = resourceName.substringAfterLast('.', "").lowercase()
                
                // 判断资源类型
                val type = when {
                    audioExtensions.contains(extension) -> MediaResource.Type.AUDIO
                    videoExtensions.contains(extension) -> MediaResource.Type.VIDEO
                    else -> {
                        Log.w(TAG, "未知资源类型: $resourceName, 扩展名: $extension")
                        return@forEach
                    }
                }
                
                // 从资源名称中提取阶段信息
                val stage = extractStageFromResourceName(resourceName)
                val name = resourceName.substringAfter('_', resourceName).substringBeforeLast('.')
                
                // 创建统一的MediaResource模型
                val resource = MediaResource(
                    id = uri,
                    name = name,
                    type = type,
                    uri = uri,
                    source = MediaResource.Source.RAW,
                    stage = stage
                )
                
                resources.add(resource)
                Log.i(TAG, "找到raw资源: $resourceName, URI: $uri")
            }
        } catch (e: Exception) {
            Log.e(TAG, "扫描raw目录失败: ${e.message}", e)
        }
    }
    
    /**
     * 从资源名称中提取阶段信息
     */
    private fun extractStageFromResourceName(resourceName: String): String {
        return when {
            resourceName.startsWith("萌芽期_") -> "萌芽期"
            resourceName.startsWith("联动期_") -> "联动期"
            resourceName.startsWith("爆发期_") -> "爆发期"
            resourceName.startsWith("表达期_") -> "表达期"
            else -> ""
        }
    }
    
    /**
     * 扫描外部存储中的资源（兼容现有逻辑）
     */
    private fun scanExternalStorageResources(resources: MutableList<MediaResource>) {
        // 扫描音频资源
        scanAudioResources(resources)
        
        // 扫描视频资源
        scanVideoResources(resources)
    }
    
    /**
     * 扫描外部存储中的音频资源
     */
    private fun scanAudioResources(resources: MutableList<MediaResource>) {
        val audioDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
        if (audioDir == null || !audioDir.exists()) {
            Log.w(TAG, "外部音频目录未找到: ${audioDir?.absolutePath}")
            return
        }
        
        scanDirectory(audioDir, MediaResource.Type.AUDIO, resources)
    }
    
    /**
     * 扫描外部存储中的视频资源
     */
    private fun scanVideoResources(resources: MutableList<MediaResource>) {
        val videoDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
        if (videoDir == null || !videoDir.exists()) {
            Log.w(TAG, "外部视频目录未找到: ${videoDir?.absolutePath}")
            return
        }
        
        scanDirectory(videoDir, MediaResource.Type.VIDEO, resources)
    }
    
    /**
     * 扫描目录下的媒体资源
     */
    private fun scanDirectory(
        dir: File,
        type: MediaResource.Type,
        resources: MutableList<MediaResource>
    ) {
        // 获取目录下的所有子目录（阶段目录）
        val stageDirs = dir.listFiles { file -> file.isDirectory }
        if (stageDirs.isNullOrEmpty()) {
            Log.w(TAG, "${dir.absolutePath} 目录下未找到阶段子目录")
            return
        }
        
        stageDirs.forEach { stageDir ->
            val stage = stageMapping[stageDir.name] ?: "未知"
            
            // 获取阶段目录下的所有媒体文件
            val mediaFiles = stageDir.listFiles { file ->
                file.isFile && isSupportedMediaFile(file.extension.lowercase(), type)
            }
            
            mediaFiles?.forEach { file ->
                val resource = createExternalStorageMediaResource(file, type, stage)
                resource?.let { resources.add(it) }
            }
        }
    }
    
    /**
     * 检查文件是否为支持的媒体文件
     */
    private fun isSupportedMediaFile(extension: String, type: MediaResource.Type): Boolean {
        return when (type) {
            MediaResource.Type.AUDIO -> audioExtensions.contains(extension)
            MediaResource.Type.VIDEO -> videoExtensions.contains(extension)
        }
    }
    
    /**
     * 创建外部存储媒体资源的统一模型
     */
    private fun createExternalStorageMediaResource(
        file: File,
        type: MediaResource.Type,
        stage: String
    ): MediaResource? {
        try {
            val filename = file.name
            val name = filename.substringBeforeLast(".")
            val duration = getMediaDuration(file.absolutePath)
            val uri = Uri.fromFile(file).toString()
            
            return MediaResource(
                id = uri,
                name = name,
                type = type,
                uri = uri,
                source = MediaResource.Source.RAW,
                duration = duration,
                stage = stage,
                createTime = file.lastModified()
            )
        } catch (e: Exception) {
            Log.e(TAG, "创建外部存储媒体资源失败: ${file.absolutePath}, 错误: ${e.message}", e)
            return null
        }
    }
    
    /**
     * 获取媒体文件时长（秒）
     */
    private fun getMediaDuration(filePath: String): Int {
        val retriever = MediaMetadataRetriever()
        try {
            // 根据不同来源设置数据源
            when {
                filePath.startsWith("asset://") -> {
                    // 处理assets资源的时长获取
                    // 注意：直接获取assets资源时长需要特殊处理，这里暂时返回0
                    return 0
                }
                filePath.startsWith("android.resource://") -> {
                    // 处理raw资源的时长获取
                    val uri = Uri.parse(filePath)
                    retriever.setDataSource(context, uri)
                }
                else -> {
                    // 处理本地文件资源
                    retriever.setDataSource(filePath)
                }
            }
            
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val durationMs = durationStr?.toLongOrNull() ?: 0
            return (durationMs / 1000).toInt()
        } catch (e: Exception) {
            Log.e(TAG, "获取媒体时长失败: $filePath, 错误: ${e.message}", e)
            return 0
        } finally {
            retriever.release()
        }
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
