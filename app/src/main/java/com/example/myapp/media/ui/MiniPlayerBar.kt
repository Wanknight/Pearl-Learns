package com.example.myapp.media.ui

import com.example.myapp.ui.theme.PearlDisplayFont

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.R
import com.example.myapp.media.viewmodel.PlaybackMode
import com.example.myapp.model.MediaResource
import com.example.myapp.ui.components.PictureBookUiConstants

/**
 * 迷你播放条组件
 * 悬浮在界面底部，展示当前播放的资源并提供基础控制
 * 
 * @param isVisible 是否可见
 * @param resource 当前播放的媒体资源
 * @param isPlaying 是否正在播放
 * @param onTogglePlayPause 播放/暂停切换回调
 * @param onClick 点击迷你播放条回调（通常用于展开详情页）
 */
@Composable
fun MiniPlayerBar(
    isVisible: Boolean,
    resource: MediaResource?,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onClick: () -> Unit,
    playbackMode: PlaybackMode,
    onTogglePlaybackMode: () -> Unit,
    onShowPlaylist: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isVisible && resource != null,
        modifier = modifier,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        if (resource != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(PictureBookUiConstants.CARD_CORNER_RADIUS)
                    )
                    .clip(RoundedCornerShape(PictureBookUiConstants.CARD_CORNER_RADIUS))
                    .background(PictureBookUiConstants.PAPER_BACKGROUND)
                    .clickable { onClick() }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // 封面图
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PictureBookUiConstants.SECONDARY_COLOR.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (resource.type == MediaResource.Type.VIDEO) R.drawable.ic_play
                                else R.drawable.ic_media_resources
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp).align(Alignment.Center),
                            tint = PictureBookUiConstants.SECONDARY_COLOR
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // 标题和类型
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = resource.name,
                            fontSize = 18.sp,
                            color = PictureBookUiConstants.TEXT_COLOR,
                            fontFamily = PearlDisplayFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (resource.type == MediaResource.Type.VIDEO) "正在播放视频" else "正在播放音频",
                            fontSize = 12.sp,
                            color = PictureBookUiConstants.TEXT_COLOR.copy(alpha = 0.6f)
                        )
                    }

                    // 精简迷你条按钮，保证窄屏下歌名完整显示且热区 >= 48dp
                    IconButton(onClick = onShowPlaylist, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Filled.PlaylistPlay,
                            contentDescription = "播放列表",
                            tint = PictureBookUiConstants.TEXT_COLOR
                        )
                    }
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                            ),
                            contentDescription = if (isPlaying) "暂停" else "播放",
                            modifier = Modifier.size(32.dp),
                            tint = Color.Unspecified
                        )
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_forward),
                            contentDescription = "下一曲",
                            tint = Color.Unspecified
                        )
                    }
                }
            }
        }
    }
}
