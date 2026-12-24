package com.example.myapp.media.ui

import com.example.myapp.ui.theme.PearlDisplayFont

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import com.example.myapp.ui.components.ParentGateDialog
import com.example.myapp.ui.theme.PearlBodyFont
import kotlinx.coroutines.delay
import androidx.media3.ui.PlayerView
import com.example.myapp.R
import com.example.myapp.media.utils.SongLyrics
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
    songLyrics: SongLyrics?,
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

    var isParentMode by remember { mutableStateOf(false) }
    var showParentGate by remember { mutableStateOf(false) }
    var isFullScreen by remember { mutableStateOf(false) }
    var showFullScreenOverlay by remember { mutableStateOf(true) }

    LaunchedEffect(isFullScreen, showFullScreenOverlay, isPlaying) {
        if (isFullScreen && showFullScreenOverlay && isPlaying) {
            delay(3500L)
            showFullScreenOverlay = false
        }
    }

    BackHandler(enabled = isFullScreen) {
        isFullScreen = false
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isFullScreen) Color.Black else PictureBookUiConstants.PAPER_BACKGROUND)
            .then(if (isFullScreen) Modifier else Modifier.verticalScroll(rememberScrollState()))
            .padding(if (isFullScreen) 0.dp else 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!isFullScreen) {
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
                fontFamily = PearlDisplayFont,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isParentMode) PictureBookUiConstants.SUCCESS_COLOR
                        else PictureBookUiConstants.CARD_SURFACE
                    )
                    .border(1.dp, PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                    .clickable {
                        if (isParentMode) {
                            isParentMode = false
                        } else {
                            showParentGate = true
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isParentMode) "收起调速" else "家长调速",
                    fontFamily = PearlDisplayFont,
                    color = PictureBookUiConstants.TEXT_COLOR,
                    style = MaterialTheme.typography.labelMedium
                )
            }

            if (isParentMode) {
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
                    IconButton(onClick = onTogglePlaybackMode, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = modeIcon,
                            contentDescription = modeDescription,
                            tint = PictureBookUiConstants.TEXT_COLOR
                        )
                    }
                    IconButton(onClick = onShowPlaylist, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                            contentDescription = "播放列表",
                            tint = PictureBookUiConstants.TEXT_COLOR
                        )
                    }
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
            fontFamily = PearlDisplayFont,
            fontWeight = FontWeight.ExtraBold
        )
        }
        
        // 视频播放区域（全屏与内联复用同一 PlayerView，避免跨 Window 切换黑屏）
        Box(
            modifier = if (isFullScreen) {
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(PictureBookUiConstants.CARD_CORNER_RADIUS))
                    .background(Color.Black)
            },
            contentAlignment = Alignment.Center
        ) {
            if (player != null) {
                androidx.compose.ui.viewinterop.AndroidView(
                    factory = { context ->
                        PlayerView(context).apply {
                            this.player = player
                            useController = false
                        }
                    },
                    update = {
                        if (it.player !== player) {
                            it.player = player
                        }
                        it.useController = false
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable {
                            if (isFullScreen) {
                                showFullScreenOverlay = !showFullScreenOverlay
                            }
                        }
                )
            }

            if (!isFullScreen || showFullScreenOverlay) {
                IconButton(
                    onClick = {
                        isFullScreen = !isFullScreen
                        showFullScreenOverlay = true
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(if (isFullScreen) 16.dp else 8.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = if (isFullScreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                        contentDescription = if (isFullScreen) "退出全屏" else "全屏",
                        tint = Color.White
                    )
                }
            }

            if (isFullScreen && showFullScreenOverlay) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.Black.copy(alpha = 0.62f))
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    IconButton(onClick = onPrevious) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "上一集", tint = Color.White)
                    }
                    IconButton(
                        onClick = onPlayPause,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(PictureBookUiConstants.HERO_COLOR)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "暂停" else "播放",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "下一集", tint = Color.White)
                    }
                    Text(
                        text = "${formatDuration(currentPosition)} / ${formatDuration(duration)}",
                        color = Color.White,
                        fontFamily = PearlBodyFont,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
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
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp),
                        fontFamily = PearlDisplayFont
                    )
                }
            }
        }

        if (!isFullScreen) {
        Spacer(modifier = Modifier.height(16.dp))

        if (isParentMode) {
            if (timedText.isNotEmpty()) {
                TimedTextScroller(
                    timedText = timedText,
                    currentPositionMs = currentPosition,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                )
            } else if (songLyrics != null) {
                SimpleLyricsView(
                    lyrics = songLyrics,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    currentPosition = currentPosition,
                    duration = duration,
                    isPlaying = isPlaying
                )
            }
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
        
        if (isParentMode) {
            VolumeControl(
                volume = volume,
                onVolumeChange = onVolumeChange
            )

            Spacer(modifier = Modifier.height(16.dp))

            PlaybackSpeedControl(
                playbackSpeed = playbackSpeed,
                onPlaybackSpeedChange = onPlaybackSpeedChange
            )
        }
        }
    }

    if (showParentGate) {
        ParentGateDialog(
            title = "解锁播放器家长控制",
            subtitle = "展开字幕滚动、音量与倍速调节面板，请家长确认：",
            onVerified = {
                showParentGate = false
                isParentMode = true
            },
            onDismiss = { showParentGate = false }
        )
    }
}
