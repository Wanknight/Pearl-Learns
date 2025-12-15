package com.example.myapp.media.utils

import android.content.Context
import android.media.MediaMetadataRetriever
import android.os.Environment
import android.util.Log
import java.io.File

/**
 * 媒体资源信息数据类
 */
data class MediaResourceInfo(
    val title: String,
    val type: String, // audio/video
    val path: String,
    val duration: Int,
    val stage: String, // 萌芽期、联动期、爆发期、表达期
    val filename: String
)

/**
 * 媒体资源管理工具类
 * 负责扫描和管理外部存储中的音视频资源
 */
class MediaResourceManager(private val context: Context) {
    private val TAG = "MediaResourceManager"
    private var cachedResources: List<MediaResourceInfo> = emptyList()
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
     * 扫描所有媒体资源
     * @return 媒体资源列表
     */
    fun scanMediaResources(): List<MediaResourceInfo> {
        val resources = mutableListOf<MediaResourceInfo>()
        
        // 扫描音频资源
        scanAudioResources(resources)
        
        // 扫描视频资源
        scanVideoResources(resources)
        
        cachedResources = resources
        isScanned = true
        
        Log.i(TAG, "Scanned ${resources.size} media resources")
        return resources
    }
    
    /**
     * 获取缓存的媒体资源列表
     * 如果未扫描过，则先扫描
     * @return 媒体资源列表
     */
    fun getMediaResources(): List<MediaResourceInfo> {
        if (!isScanned) {
            return scanMediaResources()
        }
        return cachedResources
    }
    
    /**
     * 扫描音频资源
     */
    private fun scanAudioResources(resources: MutableList<MediaResourceInfo>) {
        val audioDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
        if (audioDir == null || !audioDir.exists()) {
            Log.w(TAG, "Audio directory not found: ${audioDir?.absolutePath}")
            return
        }
        
        scanDirectory(audioDir, "audio", resources)
    }
    
    /**
     * 扫描视频资源
     */
    private fun scanVideoResources(resources: MutableList<MediaResourceInfo>) {
        val videoDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
        if (videoDir == null || !videoDir.exists()) {
            Log.w(TAG, "Video directory not found: ${videoDir?.absolutePath}")
            return
        }
        
        scanDirectory(videoDir, "video", resources)
    }
    
    /**
     * 扫描目录下的媒体资源
     */
    private fun scanDirectory(dir: File, type: String, resources: MutableList<MediaResourceInfo>) {
        // 获取目录下的所有子目录（阶段目录）
        val stageDirs = dir.listFiles { file -> file.isDirectory }
        if (stageDirs.isNullOrEmpty()) {
            Log.w(TAG, "No stage directories found in ${dir.absolutePath}")
            return
        }
        
        stageDirs.forEach { stageDir ->
            val stage = stageMapping[stageDir.name] ?: "未知"
            
            // 获取阶段目录下的所有媒体文件
            val mediaFiles = stageDir.listFiles { file ->
                file.isFile && isSupportedMediaFile(file, type)
            }
            
            mediaFiles?.forEach { file ->
                val resourceInfo = createMediaResourceInfo(file, type, stage)
                resourceInfo?.let { resources.add(it) }
            }
        }
    }
    
    /**
     * 检查文件是否为支持的媒体文件
     */
    private fun isSupportedMediaFile(file: File, type: String): Boolean {
        val extension = file.extension.lowercase()
        return when (type) {
            "audio" -> extension in listOf("mp3", "wav", "aac", "m4a")
            "video" -> extension in listOf("mp4", "avi", "mkv", "mov")
            else -> false
        }
    }
    
    /**
     * 创建媒体资源信息对象
     */
    private fun createMediaResourceInfo(file: File, type: String, stage: String): MediaResourceInfo? {
        try {
            val filename = file.name
            val title = filename.substringBeforeLast(".")
            val duration = getMediaDuration(file.absolutePath)
            
            return MediaResourceInfo(
                title = title,
                type = type,
                path = file.absolutePath,
                duration = duration,
                stage = stage,
                filename = filename
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create MediaResourceInfo for ${file.absolutePath}: ${e.message}", e)
            return null
        }
    }
    
    /**
     * 获取媒体文件时长（秒）
     */
    private fun getMediaDuration(filePath: String): Int {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(filePath)
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val durationMs = durationStr?.toLongOrNull() ?: 0
            return (durationMs / 1000).toInt()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get duration for $filePath: ${e.message}", e)
            return 0
        } finally {
            retriever.release()
        }
    }
    
    /**
     * 根据文件名查找媒体资源
     * @param filename 文件名
     * @return 匹配的媒体资源，或null
     */
    fun getMediaResourceByFilename(filename: String): MediaResourceInfo? {
        val resources = getMediaResources()
        return resources.find { it.filename == filename }
    }
    
    /**
     * 根据标题和阶段查找媒体资源
     * @param title 资源标题
     * @param stage 资源阶段
     * @return 匹配的媒体资源，或null
     */
    fun getMediaResourceByTitleAndStage(title: String, stage: String): MediaResourceInfo? {
        val resources = getMediaResources()
        
        // 先尝试精确匹配文件名（标题 + 扩展名）
        var resource = resources.find { 
            it.title == title && it.stage == stage 
        }
        
        // 如果没有找到，尝试匹配文件名（不包含扩展名）
        if (resource == null) {
            val titleWithoutExt = title.substringBeforeLast('.')
            resource = resources.find { 
                it.title.substringBeforeLast('.') == titleWithoutExt && it.stage == stage
            }
        }
        
        return resource
    }
    
    /**
     * 根据核心歌曲名查找媒体资源
     * @param coreSong 核心歌曲名
     * @return 匹配的媒体资源，或null
     */
    fun getMediaResourceByCoreSong(coreSong: String): MediaResourceInfo? {
        val resources = getMediaResources()
        
        // 先尝试精确匹配
        var resource = resources.find { it.filename == coreSong }
        
        // 如果没有找到，尝试匹配文件名（不包含扩展名）
        if (resource == null) {
            val coreSongWithoutExt = coreSong.substringBeforeLast('.')
            resource = resources.find { it.filename.substringBeforeLast('.') == coreSongWithoutExt }
        }
        
        // 如果还是没有找到，尝试匹配标题
        if (resource == null) {
            resource = resources.find { it.title == coreSong }
        }
        
        return resource
    }
    
    /**
     * 根据类型获取媒体资源
     * @param type 资源类型：audio/video
     * @return 媒体资源列表
     */
    fun getMediaResourcesByType(type: String): List<MediaResourceInfo> {
        val resources = getMediaResources()
        return resources.filter { it.type == type }
    }
    
    /**
     * 根据阶段获取媒体资源
     * @param stage 阶段：萌芽期、联动期、爆发期、表达期
     * @return 媒体资源列表
     */
    fun getMediaResourcesByStage(stage: String): List<MediaResourceInfo> {
        val resources = getMediaResources()
        return resources.filter { it.stage == stage }
    }
    
    /**
     * 搜索媒体资源
     * @param keyword 搜索关键词
     * @return 匹配的媒体资源列表
     */
    fun searchMediaResources(keyword: String): List<MediaResourceInfo> {
        if (keyword.isEmpty()) {
            return getMediaResources()
        }
        
        val resources = getMediaResources()
        val lowerKeyword = keyword.lowercase()
        return resources.filter { 
            it.title.lowercase().contains(lowerKeyword) || 
            it.filename.lowercase().contains(lowerKeyword) ||
            it.stage.lowercase().contains(lowerKeyword)
        }
    }
    
    /**
     * 刷新媒体资源列表
     * @return 刷新后的媒体资源列表
     */
    fun refreshMediaResources(): List<MediaResourceInfo> {
        isScanned = false
        return scanMediaResources()
    }
}