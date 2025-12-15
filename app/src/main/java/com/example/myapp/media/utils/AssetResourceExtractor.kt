package com.example.myapp.media.utils

import android.content.Context
import android.content.res.AssetManager
import android.os.Environment
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * 资源提取工具类
 * 负责将assets目录中的音视频资源复制到外部存储
 */
class AssetResourceExtractor(private val context: Context) {
    private val assetManager: AssetManager = context.assets
    private val TAG = "AssetResourceExtractor"
    
    /**
     * 阶段列表
     */
    private val stages = listOf("萌芽期", "联动期", "爆发期", "表达期")
    
    /**
     * 将所有资源从assets复制到外部存储
     * @return 复制是否成功
     */
    fun extractAllResources(): Boolean {
        try {
            extractAudioResources()
            extractVideoResources()
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to extract all resources: ${e.message}", e)
            return false
        }
    }
    
    /**
     * 提取音频资源
     */
    private fun extractAudioResources() {
        val targetDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
        if (targetDir == null) {
            Log.e(TAG, "External music directory not available")
            return
        }
        
        stages.forEach { stage ->
            extractResourcesFromAssets("audio/$stage", File(targetDir, stage))
        }
    }
    
    /**
     * 提取视频资源
     */
    private fun extractVideoResources() {
        val targetDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
        if (targetDir == null) {
            Log.e(TAG, "External movies directory not available")
            return
        }
        
        stages.forEach { stage ->
            extractResourcesFromAssets("video/$stage", File(targetDir, stage))
        }
    }
    
    /**
     * 从assets特定目录复制资源到目标目录
     * @param assetPath assets中的源路径
     * @param targetDir 外部存储的目标目录
     */
    private fun extractResourcesFromAssets(assetPath: String, targetDir: File) {
        try {
            // 创建目标目录
            if (!targetDir.exists()) {
                targetDir.mkdirs()
            }
            
            // 获取assets目录下的所有文件
            val files = assetManager.list(assetPath)
            if (files.isNullOrEmpty()) {
                Log.w(TAG, "No files found in assets/$assetPath")
                return
            }
            
            // 复制每个文件
            files.forEach { fileName ->
                val sourceFilePath = "$assetPath/$fileName"
                val targetFile = File(targetDir, fileName)
                
                // 跳过已存在的文件
                if (targetFile.exists()) {
                    Log.i(TAG, "File already exists: ${targetFile.absolutePath}")
                    return@forEach
                }
                
                // 复制文件
                copyAssetFile(sourceFilePath, targetFile)
                Log.i(TAG, "Copied file: $sourceFilePath to ${targetFile.absolutePath}")
            }
        } catch (e: IOException) {
            Log.e(TAG, "Failed to extract resources from $assetPath: ${e.message}", e)
        }
    }
    
    /**
     * 复制单个asset文件到目标位置
     * @param assetFilePath assets中的文件路径
     * @param targetFile 目标文件
     */
    private fun copyAssetFile(assetFilePath: String, targetFile: File) {
        var inputStream: InputStream? = null
        var outputStream: FileOutputStream? = null
        
        try {
            inputStream = assetManager.open(assetFilePath)
            outputStream = FileOutputStream(targetFile)
            
            val buffer = ByteArray(4096)
            var bytesRead: Int
            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                outputStream.write(buffer, 0, bytesRead)
            }
            
            outputStream.flush()
        } catch (e: IOException) {
            Log.e(TAG, "Failed to copy $assetFilePath to ${targetFile.absolutePath}: ${e.message}", e)
            // 如果复制失败，删除不完整的文件
            if (targetFile.exists()) {
                targetFile.delete()
            }
            throw e
        } finally {
            inputStream?.close()
            outputStream?.close()
        }
    }
    
    /**
     * 检查资源是否已提取
     * @return 是否已提取
     */
    fun isResourcesExtracted(): Boolean {
        val audioDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
        val videoDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
        
        if (audioDir == null || videoDir == null) {
            return false
        }
        
        // 检查每个阶段的目录是否存在且有文件
        for (stage in stages) {
            val audioStageDir = File(audioDir, stage)
            val videoStageDir = File(videoDir, stage)
            
            if (!audioStageDir.exists() || audioStageDir.listFiles()?.isEmpty() != false) {
                return false
            }
            
            if (!videoStageDir.exists() || videoStageDir.listFiles()?.isEmpty() != false) {
                return false
            }
        }
        
        return true
    }
    
    /**
     * 等待资源提取完成
     * @param timeoutMs 超时时间，单位毫秒
     * @return 是否已提取完成
     */
    fun waitForResourcesExtracted(timeoutMs: Long = 30000): Boolean {
        val startTime = System.currentTimeMillis()
        
        while (!isResourcesExtracted()) {
            if (System.currentTimeMillis() - startTime > timeoutMs) {
                return false
            }
            
            try {
                Thread.sleep(1000)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                return false
            }
        }
        
        return true
    }
}