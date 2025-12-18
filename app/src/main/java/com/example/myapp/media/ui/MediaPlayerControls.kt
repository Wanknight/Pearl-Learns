package com.example.myapp.media.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import com.example.myapp.R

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
    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = progress,
            onValueChange = onProgressChange,
            onValueChangeFinished = { onProgressChangeFinished(progress) },
            modifier = Modifier.fillMaxWidth(),
            enabled = duration > 0
        )
        
        // 播放时间显示
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDuration(currentPosition),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = formatDuration(duration),
                style = MaterialTheme.typography.bodyMedium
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
    onSeekForward: () -> Unit,
    onSeekBackward: () -> Unit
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
            // 快退按钮
            IconButton(onClick = onSeekBackward) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_backward),
                    contentDescription = "快退",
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
            
            // 快进按钮
            IconButton(onClick = onSeekForward) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_forward),
                    contentDescription = "快进",
                    modifier = Modifier.size(48.dp),
                    tint = Color.Unspecified
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // 停止按钮
        IconButton(
            onClick = onStop,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_stop),
                contentDescription = "停止播放",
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
    // 音量状态
    var isMuted by remember { mutableStateOf(volume == 0f) }
    var displayVolume by remember { mutableStateOf(if (isMuted) 0f else volume) }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { isMuted = !isMuted }) {
            Icon(
                painter = painterResource(id = if (isMuted) R.drawable.ic_volume_mute else R.drawable.ic_volume_up),
                contentDescription = if (isMuted) "取消静音" else "静音",
                tint = Color.Unspecified
            )
        }
        Slider(
            value = if (isMuted) 0f else displayVolume,
            onValueChange = { 
                displayVolume = it
                if (isMuted && it > 0) isMuted = false
                onVolumeChange(if (isMuted) 0f else it)
            },
            modifier = Modifier.weight(1f),
            valueRange = 0f..1f
        )
        Text(
            text = "${(if (isMuted) 0f else displayVolume * 100).toInt()}%",
            style = MaterialTheme.typography.bodyMedium,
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
        // 播放速度控制
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "播放速度: ",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(end = 8.dp)
            )
            Row(
                modifier = Modifier,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                speedOptions.forEach { speed ->
                    androidx.compose.material3.Button(
                        onClick = { onPlaybackSpeedChange(speed) },
                        modifier = Modifier.size(56.dp),
                        enabled = speed != playbackSpeed,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(text = "${speed}x", fontSize = 12.sp)
                    }
                }
            }
        }
        
        // 当前播放速度显示
        Text(
            text = "当前速度: ${playbackSpeed}x",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
