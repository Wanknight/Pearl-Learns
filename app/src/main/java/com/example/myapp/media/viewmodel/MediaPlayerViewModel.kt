package com.example.myapp.media.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapp.media.service.MediaPlayerService
import com.example.myapp.media.utils.LyricsParser
import com.example.myapp.media.utils.SongLyrics
import com.example.myapp.media.utils.TimedText
import com.example.myapp.model.MediaResource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Random
import kotlin.collections.ArrayDeque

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

    private val _volume = MutableStateFlow(1.0f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _playbackQueue = MutableStateFlow(PlaybackQueue())
    val playbackQueue: StateFlow<PlaybackQueue> = _playbackQueue.asStateFlow()

    private val _playbackMode = MutableStateFlow(PlaybackMode.LIST_REPEAT)
    val playbackMode: StateFlow<PlaybackMode> = _playbackMode.asStateFlow()

    // 当前播放的媒体资源
    private val _currentMediaResource = MutableStateFlow<MediaResource?>(null)
    val currentMediaResource: StateFlow<MediaResource?> = _currentMediaResource.asStateFlow()
    
    // 加载状态
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // 错误信息
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // 播放 UI 状态
    private val _uiState = MutableStateFlow(PlaybackUiState.NONE)
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private val _timedText = MutableStateFlow<List<TimedText>>(emptyList())
    val timedText: StateFlow<List<TimedText>> = _timedText.asStateFlow()

    private val _songLyrics = MutableStateFlow<SongLyrics?>(null)
    val songLyrics: StateFlow<SongLyrics?> = _songLyrics.asStateFlow()

    private var lyricsLoaded = false
    private var observersStarted = false

    private var lastPlaybackStatus: MediaPlayerService.PlaybackStatus? = null
    private val shuffleHistory = ArrayDeque<Int>()
    private val shuffleRandom = Random()
    
    /**
     * 初始化播放器
     */
    fun initializePlayer() {
        mediaPlayerService.initializePlayer()
        if (!observersStarted) {
            observersStarted = true
            observePlaybackState()
            observeTimedText()
        }
    }

    fun loadLyrics(context: Context) {
        if (lyricsLoaded) return
        viewModelScope.launch {
            LyricsParser.loadLyrics(context)
            lyricsLoaded = true
        }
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
    fun playMediaFromResource(mediaResource: MediaResource, uiStateAfterStart: PlaybackUiState? = PlaybackUiState.DETAIL) {
        _playbackQueue.value = PlaybackQueue.single(mediaResource)
        shuffleHistory.clear()
        startPlayback(mediaResource, uiStateAfterStart)
    }

    fun playFromList(resources: List<MediaResource>, selected: MediaResource) {
        _playbackQueue.value = PlaybackQueue.fromSelection(resources, selected)
        shuffleHistory.clear()
        _playbackQueue.value.currentOrNull()?.let { startPlayback(it, PlaybackUiState.DETAIL) }
    }

    /**
     * 首页「一键磨耳朵」：在后台以循环模式播放本周主题儿歌及歌单，不打断当前页面
     */
    fun startQuickEarTraining(resources: List<MediaResource>, preferredSongKeyword: String?) {
        val audioList = resources.filter { it.type == MediaResource.Type.AUDIO }
        if (audioList.isEmpty()) return
        val keyword = preferredSongKeyword.orEmpty()
            .replace(Regex("^\\d+\\.?"), "")
            .trim()
        val matched = if (keyword.isNotBlank()) {
            audioList.firstOrNull {
                it.name.contains(keyword, ignoreCase = true) ||
                    keyword.contains(it.name.replace(Regex("^\\d+\\.?"), "").trim(), ignoreCase = true)
            }
        } else {
            null
        } ?: audioList.first()

        _playbackMode.value = if (audioList.size == 1) PlaybackMode.SINGLE_REPEAT else PlaybackMode.LIST_REPEAT
        _playbackQueue.value = PlaybackQueue.fromSelection(audioList, matched)
        shuffleHistory.clear()
        _playbackQueue.value.currentOrNull()?.let { startPlayback(it, PlaybackUiState.MINI) }
    }

    fun togglePlaybackMode() {
        _playbackMode.value = when (_playbackMode.value) {
            PlaybackMode.SINGLE_REPEAT -> PlaybackMode.LIST_REPEAT
            PlaybackMode.LIST_REPEAT -> PlaybackMode.SHUFFLE
            PlaybackMode.SHUFFLE -> PlaybackMode.SINGLE_REPEAT
        }
    }

    fun playAt(index: Int) {
        val item = _playbackQueue.value.itemAtOrNull(index) ?: return
        _playbackQueue.value = _playbackQueue.value.withIndex(index)
        startPlayback(item, uiStateAfterStart = null)
    }

    private fun startPlayback(mediaResource: MediaResource, uiStateAfterStart: PlaybackUiState?) {
        _isLoading.value = true
        _error.value = null
        val success = mediaPlayerService.setMediaItemFromResource(mediaResource)
        if (success) {
            mediaPlayerService.play()
            _currentMediaResource.value = mediaResource
            if (uiStateAfterStart != null) {
                _uiState.value = uiStateAfterStart
            }
            loadLyricsForMedia(mediaResource.name)
        } else {
            _error.value = "无法播放该资源"
        }
        _isLoading.value = false
    }

    private fun loadLyricsForMedia(mediaName: String) {
        val cleanName = mediaName
            .replace(Regex("^\\d+\\.\\s*"), "")
            .removeSuffix(".mp3")
            .removeSuffix(".mp4")
            .removeSuffix(" (Animated Version)")
            .removeSuffix(" (Speeding Up)")
            .removeSuffix(" #4")
            .trim()
        
        _songLyrics.value = LyricsParser.getLyrics(cleanName)
    }

    /**
     * 设置 UI 状态
     */
    fun setUiState(state: PlaybackUiState) {
        _uiState.value = state
    }

    /**
     * 展开播放详情页
     */
    fun expandPlayer() {
        if (_currentMediaResource.value != null) {
            _uiState.value = PlaybackUiState.DETAIL
        }
    }

    /**
     * 切换到迷你播放模式
     */
    fun minimizePlayer() {
        if (_currentMediaResource.value != null) {
            _uiState.value = PlaybackUiState.MINI
        }
    }

    /**
     * 关闭播放器
     */
    fun closePlayer() {
        mediaPlayerService.stop()
        _currentMediaResource.value = null
        _uiState.value = PlaybackUiState.NONE
    }
    
    /**
     * 从MediaResource播放媒体片段
     */
    fun playMediaSegmentFromResource(mediaResource: MediaResource, startTime: Long, endTime: Long) {
        _isLoading.value = true
        _error.value = null
        _playbackQueue.value = PlaybackQueue.single(mediaResource)
        shuffleHistory.clear()
        val success = mediaPlayerService.setMediaItemFromResourceWithSegment(mediaResource, startTime, endTime)
        if (success) {
            mediaPlayerService.play()
            _currentMediaResource.value = mediaResource
            _uiState.value = PlaybackUiState.DETAIL
            loadLyricsForMedia(mediaResource.name)
        } else {
            _error.value = "无法播放该媒体片段"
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

    fun stopAndReset() {
        mediaPlayerService.pause()
        mediaPlayerService.seekTo(0)
    }
    
    /**
     * 停止播放
     */
    fun stopPlayback() {
        mediaPlayerService.stop()
        _currentMediaResource.value = null
    }

    fun playNext(auto: Boolean = false) {
        val queue = _playbackQueue.value
        if (queue.items.isEmpty()) return

        when (_playbackMode.value) {
            PlaybackMode.SHUFFLE -> {
                val nextIndex = queue.randomNextIndex(shuffleRandom)
                if (nextIndex == queue.currentIndex) {
                    mediaPlayerService.seekTo(0)
                    mediaPlayerService.play()
                    return
                }
                shuffleHistory.addLast(queue.currentIndex)
                _playbackQueue.value = queue.withIndex(nextIndex)
                queue.itemAtOrNull(nextIndex)?.let { startPlayback(it, uiStateAfterStart = null) }
            }
            PlaybackMode.SINGLE_REPEAT,
            PlaybackMode.LIST_REPEAT -> {
                val nextIndex = when (_playbackMode.value) {
                    PlaybackMode.LIST_REPEAT -> queue.nextIndexListRepeat()
                    else -> queue.nextIndexOrNull() ?: -1
                }
                if (nextIndex !in queue.items.indices) {
                    if (auto) {
                        mediaPlayerService.pause()
                    }
                    return
                }
                _playbackQueue.value = queue.withIndex(nextIndex)
                queue.itemAtOrNull(nextIndex)?.let { startPlayback(it, uiStateAfterStart = null) }
            }
        }
    }

    fun playPrevious(restartThresholdMs: Long = 5000) {
        val currentPosition = _currentPosition.value
        if (currentPosition > restartThresholdMs) {
            mediaPlayerService.seekTo(0)
            mediaPlayerService.play()
            return
        }

        val queue = _playbackQueue.value
        if (queue.items.isEmpty()) return

        val previousIndex = when (_playbackMode.value) {
            PlaybackMode.SHUFFLE -> shuffleHistory.removeLastOrNull() ?: queue.previousIndexOrNull() ?: -1
            PlaybackMode.LIST_REPEAT -> queue.previousIndexListRepeat()
            PlaybackMode.SINGLE_REPEAT -> queue.previousIndexOrNull() ?: -1
        }

        if (previousIndex !in queue.items.indices) {
            mediaPlayerService.seekTo(0)
            mediaPlayerService.play()
            return
        }

        _playbackQueue.value = queue.withIndex(previousIndex)
        queue.itemAtOrNull(previousIndex)?.let { startPlayback(it, uiStateAfterStart = null) }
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
                _volume.value = it.volume
                
                // 根据PlaybackStatus更新加载状态
                _isLoading.value = it.isLoading

                _error.value = it.errorMessage

                val previousStatus = lastPlaybackStatus
                lastPlaybackStatus = it.status
                if (it.status == MediaPlayerService.PlaybackStatus.ENDED && previousStatus != MediaPlayerService.PlaybackStatus.ENDED) {
                    when (_playbackMode.value) {
                        PlaybackMode.SINGLE_REPEAT -> {
                            mediaPlayerService.seekTo(0)
                            mediaPlayerService.play()
                        }
                        PlaybackMode.LIST_REPEAT,
                        PlaybackMode.SHUFFLE -> playNext(auto = true)
                    }
                }
            }
        }
    }

    private fun observeTimedText() {
        viewModelScope.launch {
            mediaPlayerService.timedText.collectLatest {
                _timedText.value = it
            }
        }
    }
    
    fun seekTo(position: Long) {
        mediaPlayerService.seekTo(position)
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

/**
 * 播放 UI 状态
 */
enum class PlaybackUiState {
    NONE,       // 无播放
    DETAIL,     // 详情页播放
    MINI,       // 底部迷你播放条
    FULLSCREEN  // 视频全屏
}
