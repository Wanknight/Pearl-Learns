package com.example.myapp.media.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.media.utils.SongLyrics
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.theme.PearlBodyFont

@Composable
fun SimpleLyricsView(
    lyrics: SongLyrics?,
    modifier: Modifier = Modifier,
    currentPosition: Long = 0,
    duration: Long = 0,
    isPlaying: Boolean = false
) {
    val lines = remember(lyrics) {
        lyrics?.lyrics?.lines()?.filter { it.isNotBlank() } ?: emptyList()
    }

    val listState = rememberLazyListState()
    val currentLineIndex = remember { mutableStateListOf(0) }

    val progress = if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f
    val targetLine = if (lines.isEmpty()) {
        0
    } else {
        ((lines.size - 1) * progress).toInt().coerceIn(0, lines.size - 1)
    }

    LaunchedEffect(targetLine, isPlaying) {
        if (isPlaying && lines.isNotEmpty() && targetLine != currentLineIndex[0]) {
            currentLineIndex[0] = targetLine
            listState.animateScrollToItem(
                index = targetLine,
                scrollOffset = -200
            )
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(PictureBookUiConstants.CARD_CORNER_RADIUS))
            .background(PictureBookUiConstants.CARD_SURFACE)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (lyrics != null && lines.isNotEmpty()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize()
            ) {
                items(lines.size) { index ->
                    val isActive = index == targetLine
                    Text(
                        text = lines[index],
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isActive) {
                            PictureBookUiConstants.ACCENT_TEXT_COLOR
                        } else {
                            PictureBookUiConstants.TEXT_COLOR
                        },
                        fontFamily = PearlBodyFont,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                        fontSize = if (isActive) 20.sp else 17.sp,
                        lineHeight = 26.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Text(
                text = "暂无歌词",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                fontFamily = PearlBodyFont,
                textAlign = TextAlign.Center
            )
        }
    }
}
