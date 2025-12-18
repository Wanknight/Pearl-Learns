package com.example.myapp.media.service

import android.util.Log
import com.arthenica.mobileffmpeg.FFmpeg

/**
 * FFmpeg服务类
 * 封装FFmpeg命令，提供音视频片段处理功能
 */
class FFmpegService {
    private val TAG = "FFmpegService"
    
    /**
     * 从完整音视频中提取指定时间段的片段
     * @param inputPath 输入文件路径
     * @param outputPath 输出文件路径
     * @param startTime 开始时间（毫秒）
     * @param endTime 结束时间（毫秒）
     * @param onSuccess 成功回调
     * @param onError 错误回调
     */
    fun extractSegment(
        inputPath: String,
        outputPath: String,
        startTime: Long,
        endTime: Long,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        // 将毫秒转换为FFmpeg时间格式：HH:MM:SS.mmm
        val startTimeStr = formatTime(startTime)
        val durationStr = formatTime(endTime - startTime)
        
        // 构建FFmpeg命令
        val command = arrayOf(
            "-i", inputPath,
            "-ss", startTimeStr,
            "-t", durationStr,
            "-c:v", "copy",
            "-c:a", "copy",
            "-y",
            outputPath
        )
        
        executeCommand(command, onSuccess, onError)
    }
    
    /**
     * 将多个片段合并为一个完整视频
     * @param inputPaths 输入文件路径列表
     * @param outputPath 输出文件路径
     * @param onSuccess 成功回调
     * @param onError 错误回调
     */
    fun mergeSegments(
        inputPaths: List<String>,
        outputPath: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        // 创建临时文件列表
        val tempFileListPath = createTempFileList(inputPaths)
        
        // 构建FFmpeg命令
        val command = arrayOf(
            "-f", "concat",
            "-safe", "0",
            "-i", tempFileListPath,
            "-c", "copy",
            "-y",
            outputPath
        )
        
        executeCommand(command, {
            // 删除临时文件列表
            deleteTempFile(tempFileListPath)
            onSuccess()
        }) { error ->
            // 删除临时文件列表
            deleteTempFile(tempFileListPath)
            onError(error)
        }
    }
    
    /**
     * 转换音视频格式
     * @param inputPath 输入文件路径
     * @param outputPath 输出文件路径
     * @param onSuccess 成功回调
     * @param onError 错误回调
     */
    fun convertFormat(
        inputPath: String,
        outputPath: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        // 构建FFmpeg命令
        val command = arrayOf(
            "-i", inputPath,
            "-c:v", "libx264",
            "-c:a", "aac",
            "-y",
            outputPath
        )
        
        executeCommand(command, onSuccess, onError)
    }
    
    /**
     * 调整音视频速度
     * @param inputPath 输入文件路径
     * @param outputPath 输出文件路径
     * @param speed 速度倍数（0.5-2.0）
     * @param onSuccess 成功回调
     * @param onError 错误回调
     */
    fun adjustSpeed(
        inputPath: String,
        outputPath: String,
        speed: Float,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        // 构建FFmpeg命令
        val command = arrayOf(
            "-i", inputPath,
            "-filter_complex", "[0:v]setpts=1/$speed*PTS[v];[0:a]atempo=$speed[a]",
            "-map", "[v]",
            "-map", "[a]",
            "-y",
            outputPath
        )
        
        executeCommand(command, onSuccess, onError)
    }
    
    /**
     * 执行FFmpeg命令
     * @param command FFmpeg命令数组
     * @param onSuccess 成功回调
     * @param onError 错误回调
     */
    private fun executeCommand(
        command: Array<String>,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        try {
            Log.d(TAG, "执行FFmpeg命令: ${command.joinToString(" ")}")
            
            // 执行FFmpeg命令
            val result = FFmpeg.execute(command)
            
            if (result == 0) {
                Log.d(TAG, "FFmpeg命令执行成功")
                onSuccess()
            } else {
                Log.e(TAG, "FFmpeg命令执行失败，结果码: $result")
                onError(Exception("FFmpeg命令执行失败，结果码: $result"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "FFmpeg命令执行异常: ${e.message}", e)
            onError(e)
        }
    }
    
    /**
     * 将毫秒转换为FFmpeg时间格式：HH:MM:SS.mmm
     * @param millis 毫秒数
     * @return FFmpeg时间格式字符串
     */
    private fun formatTime(millis: Long): String {
        val totalSeconds = millis / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        val milliseconds = millis % 1000
        
        return String.format("%02d:%02d:%02d.%03d", hours, minutes, seconds, milliseconds)
    }
    
    /**
     * 创建临时文件列表
     * @param inputPaths 输入文件路径列表
     * @return 临时文件列表路径
     */
    @Suppress("UNUSED_PARAMETER")
    private fun createTempFileList(_inputPaths: List<String>): String {
        // 注意：实际实现中需要创建一个临时文件并写入输入路径
        // 这里简化处理，直接返回一个示例路径
        // 在实际项目中，应该使用File.createTempFile()创建临时文件
        return "/sdcard/temp_file_list.txt"
    }
    
    /**
     * 删除临时文件
     * @param filePath 文件路径
     */
    @Suppress("UNUSED_PARAMETER")
    private fun deleteTempFile(_filePath: String) {
        // 注意：实际实现中需要删除临时文件
        // 这里简化处理，不做实际删除操作
    }
}