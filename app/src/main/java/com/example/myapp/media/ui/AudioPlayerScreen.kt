package com.example.myapp.media.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import androidx.compose.ui.res.painterResource
import com.example.myapp.R
import com.example.myapp.media.utils.TimedText
import com.example.myapp.media.viewmodel.PlaybackMode
import com.example.myapp.ui.components.PictureBookUiConstants

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape

/**
 * 音频播放专用页面
 * 采用绘本风格的音频播放界面布局
 */
@Composable
fun AudioPlayerScreen(
    title: String,
    timedText: List<TimedText>,
    isPlaying: Boolean,
    isLoading: Boolean,
    errorMessage: String? = null,
    currentPosition: Long,
    duration: Long,
    playbackSpeed: Float,
    volume: Float,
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
    
    Column(
        modifier = Modifier
            .fillMaxSize()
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
                text = "正在聆听",
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = FontFamily.Cursive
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

        // 封面图（绘本风格）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(RoundedCornerShape(PictureBookUiConstants.CARD_CORNER_RADIUS))
                .background(PictureBookUiConstants.PAPER_BACKGROUND),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 音频图标
                Icon(
                    painter = painterResource(id = R.drawable.ic_media_resources),
                    contentDescription = "Audio Icon",
                    modifier = Modifier.size(100.dp),
                    tint = PictureBookUiConstants.PRIMARY_COLOR
                )
                Spacer(modifier = Modifier.height(16.dp))
                // 歌曲标题
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PictureBookUiConstants.TEXT_COLOR,
                    textAlign = TextAlign.Center,
                    fontFamily = FontFamily.Cursive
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
                        .background(Color.Black.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = errorMessage,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(20.dp))

        // 歌词显示区域
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(PictureBookUiConstants.CARD_CORNER_RADIUS))
                .background(PictureBookUiConstants.PAPER_BACKGROUND.copy(alpha = 0.5f))
        ) {
            if (timedText.isNotEmpty()) {
                TimedTextScroller(
                    timedText = timedText,
                    currentPositionMs = currentPosition,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = "暂无歌词",
                    modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PictureBookUiConstants.TEXT_COLOR.copy(alpha = 0.5f)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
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
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // 音量和速度控制可以合在一个折叠区域或简单排列
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VolumeControl(
                volume = volume,
                onVolumeChange = onVolumeChange
            )
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        PlaybackSpeedControl(
            playbackSpeed = playbackSpeed,
            onPlaybackSpeedChange = onPlaybackSpeedChange
        )
    }
}
