package com.example.myapp.media.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.R
import com.example.myapp.media.catalog.MediaCatalogNormalizer
import com.example.myapp.media.utils.SongLyrics
import com.example.myapp.media.utils.TimedText
import com.example.myapp.media.viewmodel.PlaybackMode
import com.example.myapp.ui.components.CardSize
import com.example.myapp.ui.components.ParentGateDialog
import com.example.myapp.ui.components.PearlMascotAvatar
import com.example.myapp.ui.components.PearlMood
import com.example.myapp.ui.components.PictureBookBaseCard
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont

@Composable
fun AudioPlayerScreen(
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
    var progress by remember {
        mutableFloatStateOf(if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f)
    }
    var isSeeking by remember { mutableStateOf(false) }

    LaunchedEffect(currentPosition, duration, isSeeking) {
        if (!isSeeking) {
            progress = if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f
        }
    }

    var isParentMode by remember { mutableStateOf(false) }
    var showParentGate by remember { mutableStateOf(false) }
    val cleanTitle = remember(title) { MediaCatalogNormalizer.cleanDisplayTitle(title) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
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
                text = "绘本儿歌磨耳朵",
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlDisplayFont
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

        PictureBookBaseCard(
            size = CardSize.LARGE,
            paperColor = CraftedPalette.PaperSheetWarm,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PearlMascotAvatar(
                        mood = if (isPlaying) PearlMood.DANCE else PearlMood.LISTEN,
                        size = 112.dp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = cleanTitle,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = PictureBookUiConstants.TEXT_COLOR,
                        textAlign = TextAlign.Center,
                        fontFamily = PearlBodyFont
                    )
                }

                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(56.dp),
                        color = PictureBookUiConstants.HERO_COLOR
                    )
                }

                if (errorMessage != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black.copy(alpha = 0.68f))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = errorMessage,
                            color = Color.White,
                            fontFamily = PearlBodyFont,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (timedText.isNotEmpty() || songLyrics != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(PictureBookUiConstants.CARD_SURFACE)
                    .border(1.dp, PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
            ) {
                if (timedText.isNotEmpty()) {
                    TimedTextScroller(
                        timedText = timedText,
                        currentPositionMs = currentPosition,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (songLyrics != null) {
                    SimpleLyricsView(
                        lyrics = songLyrics,
                        modifier = Modifier.fillMaxSize(),
                        currentPosition = currentPosition,
                        duration = duration,
                        isPlaying = isPlaying
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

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

        Spacer(modifier = Modifier.height(14.dp))

        PlaybackControls(
            isPlaying = isPlaying,
            onPlayPause = onPlayPause,
            onStop = onStop,
            onNext = onNext,
            onPrevious = onPrevious
        )

        if (isParentMode) {
            Spacer(modifier = Modifier.height(14.dp))
            VolumeControl(
                volume = volume,
                onVolumeChange = onVolumeChange
            )
            Spacer(modifier = Modifier.height(10.dp))
            PlaybackSpeedControl(
                playbackSpeed = playbackSpeed,
                onPlaybackSpeedChange = onPlaybackSpeedChange
            )
        }
    }

    if (showParentGate) {
        ParentGateDialog(
            title = "解锁播放器家长控制",
            subtitle = "展开循环切换、播放队列、音量与倍速面板，请家长验证：",
            onVerified = {
                showParentGate = false
                isParentMode = true
            },
            onDismiss = { showParentGate = false }
        )
    }
}
