package com.example.myapp.media.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.R
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.theme.PearlBodyFont

/**
 * 格式化时长（毫秒）为 HH:MM:SS 或 MM:SS 格式
 */
fun formatDuration(millis: Long): String {
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}

/**
 * 播放进度条组件
 */
@Composable
fun PlaybackProgressBar(
    currentPosition: Long,
    duration: Long,
    progress: Float,
    onProgressChange: (Float) -> Unit,
    onProgressChangeFinished: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Slider(
            value = progress,
            onValueChange = onProgressChange,
            onValueChangeFinished = { onProgressChangeFinished(progress) },
            modifier = Modifier.fillMaxWidth(),
            enabled = duration > 0,
            colors = SliderDefaults.colors(
                thumbColor = PictureBookUiConstants.PRIMARY_COLOR,
                activeTrackColor = PictureBookUiConstants.PRIMARY_COLOR,
                inactiveTrackColor = PictureBookUiConstants.SECONDARY_COLOR.copy(alpha = 0.3f)
            )
        )
        
        // 播放时间显示
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDuration(currentPosition),
                fontSize = PictureBookUiConstants.TEXT_CAPTION_SIZE,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlBodyFont
            )
            Text(
                text = formatDuration(duration),
                fontSize = PictureBookUiConstants.TEXT_CAPTION_SIZE,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlBodyFont
            )
        }
    }
}

/**
 * 播放控制按钮组件
 */
@Composable
fun PlaybackControls(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onStop: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 播放控制按钮（播放/暂停、快进、快退）
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_backward),
                    contentDescription = "上一首",
                    modifier = Modifier.size(48.dp),
                    tint = Color.Unspecified
                )
            }
            
            Spacer(modifier = Modifier.padding(horizontal = 16.dp))
            
            // 播放/暂停按钮
            IconButton(
                onClick = onPlayPause,
                modifier = Modifier.size(72.dp)
            ) {
                Icon(
                    painter = painterResource(id = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                    contentDescription = if (isPlaying) "暂停" else "播放",
                    modifier = Modifier.size(72.dp),
                    tint = Color.Unspecified
                )
            }
            
            Spacer(modifier = Modifier.padding(horizontal = 16.dp))
            
            IconButton(
                onClick = onNext,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_forward),
                    contentDescription = "下一首",
                    modifier = Modifier.size(48.dp),
                    tint = Color.Unspecified
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // 停止按钮
        IconButton(
            onClick = onStop,
            modifier = Modifier.size(72.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_stop),
                contentDescription = "停止播放",
                modifier = Modifier.size(56.dp),
                tint = Color.Unspecified
            )
        }
    }
}

/**
 * 音量控制组件
 */
@Composable
fun VolumeControl(
    volume: Float,
    onVolumeChange: (Float) -> Unit
) {
    val isMuted = volume <= 0f
    var lastNonZeroVolume by remember { mutableStateOf(1.0f) }
    LaunchedEffect(volume) {
        if (volume > 0f) {
            lastNonZeroVolume = volume
        }
    }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { 
            if (isMuted) {
                onVolumeChange(lastNonZeroVolume.coerceAtLeast(0.1f))
            } else {
                onVolumeChange(0f)
            }
        }) {
            Icon(
                painter = painterResource(id = if (isMuted) R.drawable.ic_volume_mute else R.drawable.ic_volume_up),
                contentDescription = if (isMuted) "取消静音" else "静音",
                tint = Color.Unspecified
            )
        }
        Slider(
            value = volume.coerceIn(0f, 1f),
            onValueChange = { 
                onVolumeChange(it)
            },
            modifier = Modifier.weight(1f),
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = PictureBookUiConstants.SECONDARY_COLOR,
                activeTrackColor = PictureBookUiConstants.SECONDARY_COLOR,
                inactiveTrackColor = PictureBookUiConstants.SECONDARY_COLOR.copy(alpha = 0.3f)
            )
        )
        Text(
            text = "${(volume.coerceIn(0f, 1f) * 100).toInt()}%",
            style = MaterialTheme.typography.bodySmall,
            color = PictureBookUiConstants.TEXT_COLOR,
            modifier = Modifier.padding(start = 16.dp, end = 8.dp)
        )
    }
}

/**
 * 播放速度控制组件
 */
@Composable
fun PlaybackSpeedControl(
    playbackSpeed: Float,
    onPlaybackSpeedChange: (Float) -> Unit
) {
    // 播放速度选项
    val speedOptions = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "播放速度",
            style = MaterialTheme.typography.titleSmall,
            color = PictureBookUiConstants.TEXT_COLOR,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            speedOptions.forEach { speed ->
                val isSelected = speed == playbackSpeed
                Box(
                    modifier = Modifier
                        .size(width = 52.dp, height = 42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) PictureBookUiConstants.HERO_COLOR 
                            else PictureBookUiConstants.CARD_SURFACE
                        )
                        .clickable { onPlaybackSpeedChange(speed) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${speed}x",
                        fontSize = 14.sp,
                        color = if (isSelected) Color.White else PictureBookUiConstants.TEXT_COLOR,
                        fontFamily = PearlBodyFont,
                        fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium
                    )
                }
            }
        }
    }
}
