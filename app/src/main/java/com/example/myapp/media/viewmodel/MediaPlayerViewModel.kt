package com.example.myapp.media.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapp.media.service.MediaPlayerService
import com.example.myapp.model.MediaResource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 媒体播放ViewModel
 * 管理媒体播放状态和业务逻辑，连接媒体播放服务和UI层
 */
class MediaPlayerViewModel(private val mediaPlayerService: MediaPlayerService) : ViewModel() {
    // 播放状态
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()
    
    // 播放位置
    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()
    
    // 媒体时长
    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()
    
    // 播放速度
    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()
    
    // 当前播放的媒体资源
    private val _currentMediaResource = MutableStateFlow<MediaResource?>(null)
    val currentMediaResource: StateFlow<MediaResource?> = _currentMediaResource.asStateFlow()
    
    // 加载状态
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // 错误信息
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    /**
     * 初始化播放器
     */
    fun initializePlayer() {
        mediaPlayerService.initializePlayer()
        // 监听播放状态变化
        observePlaybackState()
    }
    
    /**
     * 释放播放器
     */
    fun releasePlayer() {
        mediaPlayerService.releasePlayer()
    }
    
    /**
     * 获取ExoPlayer实例
     */
    fun getPlayer(): androidx.media3.exoplayer.ExoPlayer? {
        return mediaPlayerService.getPlayer()
    }

    /**
     * 从MediaResource播放媒体
     */
    fun playMediaFromResource(mediaResource: MediaResource) {
        _isLoading.value = true
        _error.value = null // 清除旧的错误
        val success = mediaPlayerService.setMediaItemFromResource(mediaResource)
        if (success) {
            mediaPlayerService.play()
            _currentMediaResource.value = mediaResource
        } else {
            _error.value = "无法播放该资源"
        }
        _isLoading.value = false
    }
    
    /**
     * 从MediaResource播放媒体片段
     */
    fun playMediaSegmentFromResource(mediaResource: MediaResource, startTime: Long, endTime: Long) {
        _isLoading.value = true
        val success = mediaPlayerService.setMediaItemFromResourceWithSegment(mediaResource, startTime, endTime)
        if (success) {
            mediaPlayerService.play()
            _currentMediaResource.value = mediaResource
        }
        _isLoading.value = false
    }
    
    /**
     * 播放媒体
     */
    fun playMedia(uri: String, subtitleUri: String? = null) {
        _isLoading.value = true
        val success = mediaPlayerService.setMediaItem(uri, subtitleUri)
        if (success) {
            mediaPlayerService.play()
        }
        _isLoading.value = false
    }
    
    /**
     * 播放媒体片段
     */
    fun playMediaSegment(uri: String, startTime: Long, endTime: Long, subtitleUri: String? = null) {
        _isLoading.value = true
        val success = mediaPlayerService.setMediaItemWithSegment(uri, startTime, endTime, subtitleUri)
        if (success) {
            mediaPlayerService.play()
        }
        _isLoading.value = false
    }
    
    /**
     * 开始/暂停播放
     */
    fun togglePlayPause() {
        if (_isPlaying.value) {
            mediaPlayerService.pause()
        } else {
            mediaPlayerService.play()
        }
    }
    
    /**
     * 停止播放
     */
    fun stopPlayback() {
        mediaPlayerService.stop()
        _currentMediaResource.value = null
    }
    
    /**
     * 快进
     */
    fun seekForward(millis: Long) {
        mediaPlayerService.seekForward(millis)
    }
    
    /**
     * 快退
     */
    fun seekBackward(millis: Long) {
        mediaPlayerService.seekBackward(millis)
    }
    
    /**
     * 设置音量
     */
    fun setVolume(volume: Float) {
        mediaPlayerService.setVolume(volume)
    }
    
    /**
     * 设置播放速度
     */
    fun setPlaybackSpeed(speed: Float) {
        mediaPlayerService.setPlaybackSpeed(speed)
    }
    
    /**
     * 监听播放状态变化
     */
    private fun observePlaybackState() {
        viewModelScope.launch {
            mediaPlayerService.playbackState.collectLatest {
                // 更新播放状态
                _isPlaying.value = it.isPlaying
                _currentPosition.value = it.currentPosition
                _duration.value = it.duration
                _playbackSpeed.value = it.playbackSpeed
                
                // 根据PlaybackStatus更新加载状态
                _isLoading.value = it.isLoading

                _error.value = it.errorMessage
            }
        }
    }
    
    /**
     * 清除错误信息
     */
    fun clearError() {
        _error.value = null
    }

    override fun onCleared() {
        super.onCleared()
        // 注意：ViewModel被销毁时不释放播放器资源，
        // 因为MediaPlayerService是单例，可能被其他组件使用
        // releasePlayer()
    }
}
