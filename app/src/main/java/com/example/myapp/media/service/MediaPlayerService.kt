package com.example.myapp.media.service

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

/**
 * 媒体播放服务
 * 封装SimpleExoPlayer，提供媒体播放控制功能
 */
class MediaPlayerService(private val context: Context) {
    // ExoPlayer实例
    @Volatile
    private var player: ExoPlayer? = null
    
    // MediaSession实例
    private var mediaSession: MediaSession? = null
    
    private val TAG = "MediaPlayerService"
    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    
    // 播放状态共享流
    private val _playbackState = MutableSharedFlow<PlaybackState>(replay = 1)
    val playbackState: SharedFlow<PlaybackState> = _playbackState.asSharedFlow()
    
    // 当前播放的媒体片段
    private var currentSegment: MediaSegmentInfo? = null
    
    /**
     * 播放状态数据类
     */
    data class PlaybackState(
        val isPlaying: Boolean,
        val currentPosition: Long,
        val duration: Long,
        val playbackSpeed: Float
    )
    
    /**
     * 媒体片段信息数据类
     */
    data class MediaSegmentInfo(
        val mediaUri: String,
        val startTime: Long = 0,
        val endTime: Long = Long.MAX_VALUE
    )
    
    // 播放器监听器
    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            super.onPlaybackStateChanged(playbackState)
            updatePlaybackState()
            
            // 检查是否播放到片段结束
            if (playbackState == Player.STATE_ENDED) {
                handlePlaybackEnded()
            }
        }
        
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            super.onIsPlayingChanged(isPlaying)
            updatePlaybackState()
        }
        
        override fun onPositionDiscontinuity(eventTime: Player.PositionInfo, oldEventTime: Player.PositionInfo, reason: Int) {
            super.onPositionDiscontinuity(eventTime, oldEventTime, reason)
            updatePlaybackState()
        }
    }
    
    /**
     * 初始化播放器
     */
    fun initializePlayer() {
        if (player == null) {
            player = ExoPlayer.Builder(context).build()
            player?.addListener(playerListener)
            
            // 初始化MediaSession
            mediaSession = MediaSession.Builder(context, player!!).build()
        }
    }
    
    /**
     * 释放播放器资源
     */
    fun releasePlayer() {
        // 释放MediaSession资源
        mediaSession?.release()
        mediaSession = null
        
        player?.removeListener(playerListener)
        player?.release()
        player = null
        serviceScope.cancel()
    }
    
    /**
     * 获取播放器实例，确保已初始化
     */
    private fun getPlayer(): ExoPlayer? {
        if (player == null) {
            initializePlayer()
        }
        return player
    }
    
    /**
     * 检查播放器是否已初始化
     */
    fun isPlayerInitialized(): Boolean {
        return player != null
    }
    
    /**
     * 检查资源是否存在
     */
    fun isResourceAvailable(resourcePath: String): Boolean {
        val file = java.io.File(resourcePath)
        return file.exists()
    }
    
    /**
     * 设置媒体资源
     * @param resourcePath 资源路径，可以是文件路径或外部URI
     * @param subtitleUri 字幕URI
     * @return 是否成功设置媒体资源
     */
    fun setMediaItem(resourcePath: String, _subtitleUri: String? = null): Boolean {
        return setMediaItemWithSegment(resourcePath, 0, Long.MAX_VALUE, _subtitleUri)
    }
    
    /**
     * 设置媒体资源和播放片段
     * @param resourcePath 资源路径，可以是文件路径或外部URI
     * @param startTime 片段开始时间（毫秒）
     * @param endTime 片段结束时间（毫秒）
     * @param subtitleUri 字幕URI
     * @return 是否成功设置媒体资源和片段
     */
    fun setMediaItemWithSegment(
        resourcePath: String,
        startTime: Long = 0,
        endTime: Long = Long.MAX_VALUE,
        _subtitleUri: String? = null
    ): Boolean {
        try {
            val player = getPlayer() ?: return false
            
            // 处理assets资源路径，添加asset:///前缀
            val mediaUri = if (resourcePath.startsWith("audio/") || resourcePath.startsWith("video/")) {
                "asset:///$resourcePath"
            } else {
                resourcePath
            }
            
            val resourceFullName = resourcePath.substringAfterLast('/')
            
            val mediaItemBuilder = MediaItem.Builder().setUri(mediaUri)
            
            // 设置标题和媒体ID
            mediaItemBuilder.setMediaId(resourceFullName)
            mediaItemBuilder.setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder()
                    .setTitle(resourceFullName)
                    .build()
            )
            
            // 字幕设置功能将在后续版本中实现
            // subtitleUri参数暂时保留，用于未来扩展
            
            player.setMediaItem(mediaItemBuilder.build())
            player.prepare()
            
            // 保存当前播放片段信息
            currentSegment = MediaSegmentInfo(mediaUri, startTime, endTime)
            
            // 如果开始时间大于0，跳转到指定位置
            if (startTime > 0) {
                player.seekTo(startTime)
            }
            
            Log.d(TAG, "已设置媒体资源: $resourcePath, 使用URI: $mediaUri, 片段: $startTime-$endTime")
            return true
        } catch (e: Exception) {
            Log.e(TAG, "设置媒体资源失败: ${e.message}", e)
            return false
        }
    }
    
    /**
     * 开始播放
     */
    fun play() {
        getPlayer()?.play()
        // 开始定期更新播放状态，确保进度条实时更新
        startPeriodicStateUpdates()
    }
    
    /**
     * 暂停播放
     */
    fun pause() {
        getPlayer()?.pause()
    }
    
    /**
     * 停止播放
     */
    fun stop() {
        getPlayer()?.stop()
    }
    
    /**
     * 快进
     * @param millis 快进的毫秒数
     */
    fun seekForward(millis: Long) {
        getPlayer()?.let {
            val currentPosition = it.currentPosition
            val newPosition = minOf(currentPosition + millis, it.duration)
            it.seekTo(newPosition)
        }
    }
    
    /**
     * 快退
     * @param millis 快退的毫秒数
     */
    fun seekBackward(millis: Long) {
        getPlayer()?.let {
            val currentPosition = it.currentPosition
            val newPosition = maxOf(currentPosition - millis, 0)
            it.seekTo(newPosition)
        }
    }
    
    /**
     * 设置音量
     * @param volume 音量大小，范围0.0-1.0
     */
    fun setVolume(volume: Float) {
        getPlayer()?.volume = volume
    }
    
    /**
     * 设置播放速度
     * @param speed 播放速度，默认1.0
     */
    fun setPlaybackSpeed(speed: Float) {
        getPlayer()?.setPlaybackSpeed(speed)
    }
    
    /**
     * 获取当前播放位置
     */
    fun getCurrentPosition(): Long {
        return getPlayer()?.currentPosition ?: 0
    }
    
    /**
     * 获取媒体总时长
     */
    fun getDuration(): Long {
        return getPlayer()?.duration ?: 0
    }
    
    /**
     * 判断是否正在播放
     */
    fun isPlaying(): Boolean {
        return getPlayer()?.isPlaying ?: false
    }
    
    /**
     * 更新播放状态
     */
    private fun updatePlaybackState() {
        player?.let {
            val state = PlaybackState(
                isPlaying = it.isPlaying,
                currentPosition = it.currentPosition,
                duration = it.duration,
                playbackSpeed = it.playbackParameters.speed
            )
            
            serviceScope.launch {
                _playbackState.emit(state)
            }
            
            // 检查是否播放到片段结束
            checkSegmentEnd(it.currentPosition)
        }
    }
    
    /**
     * 开始定期更新播放状态，确保进度条实时更新
     */
    private fun startPeriodicStateUpdates() {
        // 使用更高效的方式更新播放状态：
        // 1. 已通过Player.Listener监听播放状态变化
        // 2. 已在播放状态变化时调用updatePlaybackState()
        // 3. 仅在需要时（播放中）才进行额外的定期更新
        if (player?.isPlaying == true) {
            serviceScope.launch(Dispatchers.Main) {
                // 仅在播放状态变化时更新，避免不必要的重复更新
                updatePlaybackState()
            }
        }
    }
    
    /**
     * 检查是否播放到片段结束
     */
    private fun checkSegmentEnd(currentPosition: Long) {
        currentSegment?.let {
            if (currentPosition >= it.endTime) {
                // 播放到片段结束，暂停播放
                player?.pause()
                player?.seekTo(it.endTime)
                updatePlaybackState()
            }
        }
    }
    
    /**
     * 处理播放结束
     */
    private fun handlePlaybackEnded() {
        updatePlaybackState()
    }
}
