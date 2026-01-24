package com.example.myapp.media.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.ui.PlayerView
import com.example.myapp.R
import com.example.myapp.media.utils.TimedText
import com.example.myapp.media.viewmodel.PlaybackMode
import com.example.myapp.ui.components.PictureBookUiConstants

/**
 * 视频播放专用页面
 * 采用行业通用的视频播放界面布局
 */
@Composable
fun VideoPlayerScreen(
    title: String,
    timedText: List<TimedText>,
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
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    playbackMode: PlaybackMode,
    onTogglePlaybackMode: () -> Unit,
    onShowPlaylist: () -> Unit,
    onBack: () -> Unit = {}
) {
    // 播放进度状态
    var progress by remember {
        mutableStateOf(if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f)
    }

    var isSeeking by remember { mutableStateOf(false) }

    LaunchedEffect(currentPosition, duration, isSeeking) {
        if (!isSeeking) {
            progress = if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f
        }
    }

    var isFullScreen by remember { mutableStateOf(false) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PictureBookUiConstants.PAPER_BACKGROUND)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 顶部条
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_back),
                    contentDescription = "返回",
                    modifier = Modifier.size(32.dp),
                    tint = Color.Unspecified
                )
            }
            Text(
                text = "正在播放视频",
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = FontFamily.Cursive,
                fontWeight = FontWeight.Bold
            )
            val modeIcon = when (playbackMode) {
                PlaybackMode.SINGLE_REPEAT -> Icons.Filled.RepeatOne
                PlaybackMode.LIST_REPEAT -> Icons.Filled.Repeat
                PlaybackMode.SHUFFLE -> Icons.Filled.Shuffle
            }
            val modeDescription = when (playbackMode) {
                PlaybackMode.SINGLE_REPEAT -> "单曲循环"
                PlaybackMode.LIST_REPEAT -> "列表循环"
                PlaybackMode.SHUFFLE -> "随机播放"
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onTogglePlaybackMode, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = modeIcon,
                        contentDescription = modeDescription,
                        tint = PictureBookUiConstants.TEXT_COLOR
                    )
                }
                IconButton(onClick = onShowPlaylist, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Filled.PlaylistPlay,
                        contentDescription = "播放列表",
                        tint = PictureBookUiConstants.TEXT_COLOR
                    )
                }
            }
        }

        // 视频标题
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 12.dp),
            textAlign = TextAlign.Center,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = FontFamily.Cursive,
            fontWeight = FontWeight.ExtraBold
        )
        
        // 视频播放区域（16:9宽屏布局，绘本风格圆角）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(PictureBookUiConstants.CARD_CORNER_RADIUS))
                .background(Color.Black)
                .padding(bottom = 0.dp),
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
                    update = {
                        it.player = player
                        it.useController = false
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            IconButton(
                onClick = { isFullScreen = true },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Fullscreen,
                    contentDescription = "全屏",
                    tint = Color.White
                )
            }
            
            // 加载指示器
            if (isLoading) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(64.dp),
                    color = PictureBookUiConstants.PRIMARY_COLOR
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
                        modifier = Modifier.padding(16.dp),
                        fontFamily = FontFamily.Cursive
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isFullScreen && player != null) {
            Dialog(
                onDismissRequest = { isFullScreen = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    androidx.compose.ui.viewinterop.AndroidView(
                        factory = { context ->
                            PlayerView(context).apply {
                                this.player = player
                                useController = false
                            }
                        },
                        update = {
                            it.player = player
                            it.useController = false
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    IconButton(
                        onClick = { isFullScreen = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FullscreenExit,
                            contentDescription = "退出全屏",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        if (timedText.isNotEmpty()) {
            TimedTextScroller(
                timedText = timedText,
                currentPositionMs = currentPosition,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
        
        // 播放进度条
        PlaybackProgressBar(
            currentPosition = currentPosition,
            duration = duration,
            progress = progress,
            onProgressChange = {
                isSeeking = true
                progress = it
            },
            onProgressChangeFinished = {
                isSeeking = false
                onSeek(progress)
            }
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // 播放控制按钮
        PlaybackControls(
            isPlaying = isPlaying,
            onPlayPause = onPlayPause,
            onStop = onStop,
            onNext = onNext,
            onPrevious = onPrevious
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
