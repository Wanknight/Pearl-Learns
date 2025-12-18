package com.example.myapp.media.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.media3.ui.PlayerView

/**
 * 视频播放专用页面
 * 采用行业通用的视频播放界面布局
 */
@Composable
fun VideoPlayerScreen(
    title: String,
    isPlaying: Boolean,
    isLoading: Boolean,
    errorMessage: String? = null,
    currentPosition: Long,
    duration: Long,
    playbackSpeed: Float,
    volume: Float,
    player: androidx.media3.exoplayer.ExoPlayer?,
    onPlayPause: () -> Unit,
    onStop: () -> Unit,
    onSeekForward: () -> Unit,
    onSeekBackward: () -> Unit,
    onSeek: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit
) {
    // 播放进度状态
    var progress by remember {
        mutableStateOf(if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f)
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 视频标题
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp),
            textAlign = TextAlign.Center
        )
        
        // 视频播放区域（16:9宽屏布局）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
                .padding(bottom = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            if (player != null) {
                androidx.compose.ui.viewinterop.AndroidView(
                    factory = { context ->
                        PlayerView(context).apply {
                            this.player = player
                            useController = false // 禁用默认控制器，使用自定义Compose控制器
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            
            // 加载指示器
            if (isLoading) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(64.dp),
                    color = androidx.compose.material3.MaterialTheme.colorScheme.primary
                )
            }
            
            // 错误提示
            if (errorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = errorMessage,
                        color = Color.Red,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
        
        // 播放进度条
        PlaybackProgressBar(
            currentPosition = currentPosition,
            duration = duration,
            progress = progress,
            onProgressChange = { progress = it },
            onProgressChangeFinished = { onSeek(progress) }
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // 播放控制按钮
        PlaybackControls(
            isPlaying = isPlaying,
            onPlayPause = onPlayPause,
            onStop = onStop,
            onSeekForward = onSeekForward,
            onSeekBackward = onSeekBackward
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // 音量控制
        VolumeControl(
            volume = volume,
            onVolumeChange = onVolumeChange
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // 播放速度控制
        PlaybackSpeedControl(
            playbackSpeed = playbackSpeed,
            onPlaybackSpeedChange = onPlaybackSpeedChange
        )
    }
}
