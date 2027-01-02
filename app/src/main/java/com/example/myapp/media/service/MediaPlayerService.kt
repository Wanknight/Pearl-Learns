package com.example.myapp.media.service

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import com.example.myapp.content.MediaAssetResolver
import com.example.myapp.media.utils.TimedText
import com.example.myapp.media.utils.TimedTextUtils
import com.example.myapp.model.MediaResource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import androidx.media3.common.PlaybackException
import java.io.File

/**
 * 媒体播放服务
 * 封装ExoPlayer，提供媒体播放控制功能
 * 单例模式，确保全局只有一个ExoPlayer实例
 */
class MediaPlayerService private constructor(private val context: Context) {
    // ExoPlayer实例
    @Volatile
    private var player: ExoPlayer? = null
    
    // MediaSession实例
    private var mediaSession: MediaSession? = null
    
    private val TAG = "MediaPlayerService"
    private val mediaAssetResolver = MediaAssetResolver.getInstance(context)
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var pollingJob: Job? = null
    private var timedTextJob: Job? = null
    
    // 播放状态共享流（支持无阻塞 tryEmit，避免每 100ms 创建协程）
    private val _playbackState = MutableSharedFlow<PlaybackState>(
        replay = 1,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val playbackState: SharedFlow<PlaybackState> = _playbackState.asSharedFlow()

    private val _timedText = MutableStateFlow<List<TimedText>>(emptyList())
    val timedText: StateFlow<List<TimedText>> = _timedText.asStateFlow()
    
    // 当前播放的媒体资源
    private var currentMediaResource: MediaResource? = null
    
    // 当前播放的媒体片段
    private var currentSegment: MediaSegmentInfo? = null
    
    /**
     * 播放状态枚举
     * 明确定义所有可能的播放状态
     */
    enum class PlaybackStatus {
        IDLE,      // 空闲状态，播放器已创建但未设置媒体资源
        READY,     // 媒体资源已加载，准备就绪
        PLAYING,   // 正在播放
        PAUSED,    // 已暂停
        ENDED      // 播放结束
    }
    
    /**
     * 播放状态数据类
     * 包含完整的播放状态信息
     */
    data class PlaybackState(
        val status: PlaybackStatus,      // 播放状态
        val isPlaying: Boolean,          // 是否正在播放（兼容现有逻辑）
        val currentPosition: Long,       // 当前播放位置（毫秒）
        val duration: Long,              // 媒体总时长（毫秒）
        val playbackSpeed: Float,        // 播放速度
        val volume: Float,              // 音量（0.0-1.0）
        val isLoading: Boolean = false,  // 是否正在加载
        val errorMessage: String? = null // 错误信息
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
            if (playbackState == Player.STATE_BUFFERING && pollingJob?.isActive != true) {
                startPeriodicStateUpdates()
            }
            
            // 检查是否播放到片段结束
            if (playbackState == Player.STATE_ENDED) {
                handlePlaybackEnded()
            }
        }
        
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            super.onIsPlayingChanged(isPlaying)
            updatePlaybackState()
            if (isPlaying && pollingJob?.isActive != true) {
                startPeriodicStateUpdates()
            }
        }
        
        override fun onPositionDiscontinuity(eventTime: Player.PositionInfo, oldEventTime: Player.PositionInfo, reason: Int) {
            super.onPositionDiscontinuity(eventTime, oldEventTime, reason)
            updatePlaybackState()
        }

        override fun onPlayerError(error: PlaybackException) {
            super.onPlayerError(error)
            Log.e(TAG, "播放器错误: ${error.message}", error)
            updatePlaybackState(errorMessage = error.message)
        }
    }
    
    /**
     * 初始化播放器
     */
    fun initializePlayer() {
        if (player == null) {
            player = ExoPlayer.Builder(context)
                .setHandleAudioBecomingNoisy(true)
                .build()
            player?.addListener(playerListener)

            val audioAttributes = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()
            player?.setAudioAttributes(audioAttributes, true)
            player?.volume = 1.0f
            
            // 初始化MediaSession
            mediaSession = MediaSession.Builder(context, player!!).build()
            
            Log.d(TAG, "ExoPlayer实例已创建")
        }
    }
    
    /**
     * 释放播放器资源
     */
    @OptIn(UnstableApi::class)
    fun releasePlayer() {
        _timedText.value = emptyList()

        // 释放MediaSession资源
        mediaSession?.release()
        mediaSession = null
        
        player?.removeListener(playerListener)
        player?.release()
        player = null
        // 仅取消子协程，保留单例 serviceScope 以便后续重新初始化播放器
        serviceScope.coroutineContext.cancelChildren()
        
        Log.d(TAG, "ExoPlayer实例已释放")
    }
    
    /**
     * 获取播放器实例，确保已初始化
     */
    fun getPlayer(): ExoPlayer? {
        if (player == null) {
            initializePlayer()
        }
        return player
    }

    fun getMediaSessionOrNull(): MediaSession? {
        if (player == null) {
            initializePlayer()
        }
        return mediaSession
    }
    
    /**
     * 检查播放器是否已初始化
     */
    fun isPlayerInitialized(): Boolean {
        return player != null
    }
    
    /**
     * 从MediaResource设置媒体资源
     * @param mediaResource 统一的媒体资源模型
     * @return 是否成功设置媒体资源
     */
    fun setMediaItemFromResource(mediaResource: MediaResource): Boolean {
        return setMediaItemFromResourceWithSegment(mediaResource, 0, Long.MAX_VALUE)
    }
    
    /**
     * 从MediaResource设置媒体资源和播放片段
     * @param mediaResource 统一的媒体资源模型
     * @param startTime 片段开始时间（毫秒）
     * @param endTime 片段结束时间（毫秒）
     * @return 是否成功设置媒体资源和片段
     */
    fun setMediaItemFromResourceWithSegment(
        mediaResource: MediaResource,
        startTime: Long = 0,
        endTime: Long = Long.MAX_VALUE
    ): Boolean {
        try {
            val player = getPlayer() ?: return false
            
            // 处理不同来源的资源URI
            val mediaUri = processResourceUri(mediaResource)
            val resourceName = mediaResource.name
            
            val mediaItemBuilder = MediaItem.Builder().setUri(mediaUri)
            
            // 设置标题和媒体ID
            mediaItemBuilder.setMediaId(mediaResource.id)
            mediaItemBuilder.setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder()
                    .setTitle(resourceName)
                    .build()
            )
            
            // 如果是片段播放，使用安全的 ClippingConfiguration（Long.MAX_VALUE 映射为 C.TIME_END_OF_SOURCE 避免微秒溢出）
            buildSafeClippingConfiguration(startTime, endTime)?.let {
                mediaItemBuilder.setClippingConfiguration(it)
            }

            val subtitleConfig = mediaResource.subtitleUri
                ?.takeIf { it.endsWith(".vtt", ignoreCase = true) }
                ?.let { subtitleUriString ->
                    val subtitleUri = buildMediaUri(subtitleUriString)
                    MediaItem.SubtitleConfiguration.Builder(subtitleUri)
                        .setMimeType(MimeTypes.TEXT_VTT)
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                }
            if (subtitleConfig != null) {
                mediaItemBuilder.setSubtitleConfigurations(listOf(subtitleConfig))
            }
            
            // 先保存当前媒体与片段信息，再 prepare & updatePlaybackState 避免旧值竞争
            currentMediaResource = mediaResource
            currentSegment = MediaSegmentInfo(mediaUri.toString(), startTime.coerceAtLeast(0L), endTime)

            // 设置媒体项
            player.setMediaItem(mediaItemBuilder.build())
            player.prepare()
            updatePlaybackState()

            loadTimedTextForResource(mediaResource)
            
            Log.d(TAG, "已从MediaResource设置媒体资源: ${mediaResource.name}, URI: $mediaUri, 来源: ${mediaResource.source}, 片段: $startTime-$endTime")
            return true
        } catch (e: Exception) {
            Log.e(TAG, "从MediaResource设置媒体资源失败: ${e.message}", e)
            return false
        }
    }

    private fun loadTimedTextForResource(mediaResource: MediaResource) {
        timedTextJob?.cancel()
        val uriString = when (mediaResource.type) {
            MediaResource.Type.AUDIO -> mediaResource.lyricUri
            MediaResource.Type.VIDEO -> mediaResource.subtitleUri
        } ?: run {
            _timedText.value = emptyList()
            return
        }
        timedTextJob = serviceScope.launch {
            _timedText.value = TimedTextUtils.loadTimedText(context, uriString)
        }
    }

    /**
     * 处理不同来源的资源URI
     * @param mediaResource 统一的媒体资源模型
     * @return 处理后的媒体URI
     */
    private fun processResourceUri(mediaResource: MediaResource): Uri {
        return when (mediaResource.source) {
            MediaResource.Source.ASSETS -> {
                mediaAssetResolver.resolvePlayableUri(normalizeAssetUri(mediaResource.uri))
            }
            MediaResource.Source.RAW -> {
                if (mediaResource.uri.startsWith("rawresource://")) {
                    Uri.parse(mediaResource.uri)
                } else if (mediaResource.uri.startsWith("android.resource://")) {
                    val resourceName = mediaResource.uri.substringAfterLast('/').substringBeforeLast('.')
                    val resId = context.resources.getIdentifier(resourceName, "raw", context.packageName)
                    if (resId != 0) {
                        Uri.parse("rawresource://${context.packageName}/$resId")
                    } else {
                        Uri.parse(mediaResource.uri)
                    }
                } else if (mediaResource.uri.startsWith("/") || mediaResource.uri.startsWith("\\")) {
                    Uri.fromFile(File(mediaResource.uri))
                } else {
                    Uri.parse(mediaResource.uri)
                }
            }
        }
    }

    private fun normalizeAssetUri(input: String): String {
        val assetPath = when {
            input.startsWith("asset:///") -> input.removePrefix("asset:///")
            input.startsWith("asset:/") -> input.removePrefix("asset:/")
            else -> input
        }.trimStart('/')
        return "asset:///$assetPath"
    }

    private fun buildMediaUri(resourcePath: String): Uri {
        return when {
            resourcePath.startsWith("asset:///") || resourcePath.startsWith("asset:/") -> {
                mediaAssetResolver.resolvePlayableUri(normalizeAssetUri(resourcePath))
            }
            resourcePath.startsWith("audio/") || resourcePath.startsWith("video/") -> {
                mediaAssetResolver.resolvePlayableUri("asset:///${resourcePath.trimStart('/')}")
            }
            resourcePath.startsWith("rawresource://") ||
                resourcePath.startsWith("android.resource://") ||
                resourcePath.startsWith("file://") ||
                resourcePath.startsWith("content://") ||
                resourcePath.startsWith("http://") ||
                resourcePath.startsWith("https://") -> {
                Uri.parse(resourcePath)
            }
            resourcePath.startsWith("/") || resourcePath.startsWith("\\") -> {
                Uri.fromFile(File(resourcePath))
            }
            else -> {
                Uri.parse(resourcePath)
            }
        }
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
    @Suppress("UNUSED_PARAMETER")
    fun setMediaItemWithSegment(
        resourcePath: String,
        startTime: Long = 0,
        endTime: Long = Long.MAX_VALUE,
        _subtitleUri: String? = null
    ): Boolean {
        try {
            val player = getPlayer() ?: return false

            _timedText.value = emptyList()
            
            // 处理不同类型的资源路径
            val mediaUri = buildMediaUri(resourcePath)
            
            val resourceFullName = resourcePath.substringAfterLast('/')
            
            val mediaItemBuilder = MediaItem.Builder().setUri(mediaUri)
            
            // 设置标题和媒体ID
            mediaItemBuilder.setMediaId(resourceFullName)
            mediaItemBuilder.setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder()
                    .setTitle(resourceFullName)
                    .build()
            )
            
            buildSafeClippingConfiguration(startTime, endTime)?.let {
                mediaItemBuilder.setClippingConfiguration(it)
            }

            currentSegment = MediaSegmentInfo(mediaUri.toString(), startTime.coerceAtLeast(0L), endTime)
            player.setMediaItem(mediaItemBuilder.build())
            player.prepare()
            updatePlaybackState()
            
            Log.d(TAG, "已设置媒体资源: $resourcePath, 使用URI: $mediaUri, 片段: $startTime-$endTime")
            return true
        } catch (e: Exception) {
            Log.e(TAG, "设置媒体资源失败: ${e.message}", e)
            return false
        }
    }
    
    /**
     * 获取当前播放的媒体资源
     */
    fun getCurrentMediaResource(): MediaResource? {
        return currentMediaResource
    }
    
    // 单例实现
    companion object {
        @Volatile
        private var INSTANCE: MediaPlayerService? = null
        
        /**
         * 获取MediaPlayerService实例
         * @param context 上下文
         * @return MediaPlayerService实例
         */
        fun getInstance(context: Context): MediaPlayerService {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: MediaPlayerService(context.applicationContext).also { INSTANCE = it }
            }
        }
        
        /**
         * 销毁MediaPlayerService实例
         * 释放所有资源
         */
        fun destroyInstance() {
            INSTANCE?.releasePlayer()
            INSTANCE = null
        }
    }
    
    /**
     * 开始播放
     */
    fun play() {
        ensureForegroundService()
        getPlayer()?.let {
            if (it.playbackState == Player.STATE_ENDED) {
                it.seekTo(0)
            }
            it.play()
        }
        updatePlaybackState()
        startPeriodicStateUpdates()
    }
    
    /**
     * 暂停播放
     */
    fun pause() {
        getPlayer()?.pause()
        updatePlaybackState()
    }
    
    /**
     * 停止播放
     */
    fun stop() {
        getPlayer()?.stop()
        updatePlaybackState()
        stopForegroundService()
    }

    private fun ensureForegroundService() {
        val intent = android.content.Intent(context, MediaPlaybackForegroundService::class.java)
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: Exception) {
            // Android 12+ 后台自动切歌触发前台服务受限时安全降级，不崩溃
            Log.w(TAG, "无法拉起前台播放服务（可能处于后台）: ${e.message}")
        }
    }

    private fun stopForegroundService() {
        val intent = android.content.Intent(context, MediaPlaybackForegroundService::class.java)
        context.stopService(intent)
    }
    
    /**
     * 快进
     * @param millis 快进的毫秒数
     */
    fun seekForward(millis: Long) {
        getPlayer()?.let {
            val currentPosition = it.currentPosition
            val duration = it.duration
            val newPosition = if (duration != C.TIME_UNSET && duration > 0L) {
                minOf(currentPosition + millis, duration)
            } else {
                currentPosition + millis
            }
            it.seekTo(newPosition)
            updatePlaybackState()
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
            updatePlaybackState()
        }
    }
    
    /**
     * 设置音量
     * @param volume 音量大小，范围0.0-1.0
     */
    fun setVolume(volume: Float) {
        getPlayer()?.volume = volume
        updatePlaybackState()
    }
    
    /**
     * 设置播放速度
     * @param speed 播放速度，默认1.0
     */
    fun setPlaybackSpeed(speed: Float) {
        getPlayer()?.setPlaybackSpeed(speed)
        updatePlaybackState()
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
     * 跳转到指定位置
     * @param position 目标位置（毫秒）
     */
    fun seekTo(position: Long) {
        getPlayer()?.seekTo(position)
        updatePlaybackState()
    }
    
    /**
     * 更新播放状态
     */
    private fun updatePlaybackState(errorMessage: String? = null) {
        player?.let {
            // 根据ExoPlayer状态确定PlaybackStatus
            val status = when {
                errorMessage != null -> PlaybackStatus.IDLE // 错误时重置为IDLE
                it.playbackState == Player.STATE_IDLE -> PlaybackStatus.IDLE
                it.playbackState == Player.STATE_ENDED -> PlaybackStatus.ENDED
                it.isPlaying -> PlaybackStatus.PLAYING
                it.playbackState == Player.STATE_READY -> PlaybackStatus.PAUSED
                else -> PlaybackStatus.IDLE
            }
            
            // 创建包含完整状态的PlaybackState对象
            val state = PlaybackState(
                status = status,
                isPlaying = it.isPlaying,
                currentPosition = it.currentPosition,
                duration = it.duration,
                playbackSpeed = it.playbackParameters.speed,
                volume = it.volume,
                isLoading = it.playbackState == Player.STATE_BUFFERING,
                errorMessage = errorMessage
            )
            
            _playbackState.tryEmit(state)
        }
    }

    private fun buildSafeClippingConfiguration(
        startTime: Long,
        endTime: Long
    ): MediaItem.ClippingConfiguration? {
        val safeStart = startTime.coerceAtLeast(0L)
        val hasExplicitEnd = endTime in (safeStart + 1L) until Long.MAX_VALUE
        if (safeStart == 0L && !hasExplicitEnd) return null
        val safeEnd = if (hasExplicitEnd) endTime else C.TIME_END_OF_SOURCE
        return MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(safeStart)
            .setEndPositionMs(safeEnd)
            .build()
    }
    
    /**
     * 开始定期更新播放状态，确保进度条实时更新
     */
    private fun startPeriodicStateUpdates() {
        pollingJob?.cancel()
        pollingJob = serviceScope.launch(Dispatchers.Main) {
            while (true) {
                val currentPlayer = player ?: break
                val shouldUpdate = currentPlayer.isPlaying || currentPlayer.playbackState == Player.STATE_BUFFERING
                if (!shouldUpdate) {
                    break
                }
                updatePlaybackState()
                kotlinx.coroutines.delay(100)
            }
        }
    }
    
    /**
     * 片段边界由 Media3 ClippingConfiguration 原生精确终止（STATE_ENDED），无需手动 seek 轮询
     */
    private fun checkSegmentEnd(currentPosition: Long) {
        // no-op: handled natively by ExoPlayer ClippingConfiguration
    }
    
    /**
     * 处理播放结束
     */
    private fun handlePlaybackEnded() {
        updatePlaybackState()
    }
}
