package com.example.myapp.media.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.media.utils.TimedText
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.theme.PearlBodyFont

@Composable
fun TimedTextScroller(
    timedText: List<TimedText>,
    currentPositionMs: Long,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val currentIndex by remember(timedText, currentPositionMs) {
        derivedStateOf {
            if (timedText.isEmpty()) return@derivedStateOf -1
            timedText.indexOfLast { it.timeMs <= currentPositionMs }
        }
    }

    LaunchedEffect(currentIndex) {
        if (currentIndex >= 0) {
            listState.animateScrollToItem((currentIndex - 1).coerceAtLeast(0))
        } else if (timedText.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
    ) {
        itemsIndexed(timedText) { index, item ->
            val isActive = index == currentIndex
            val alpha = when {
                isActive -> 1.0f
                kotlin.math.abs(index - currentIndex) <= 2 -> 0.65f
                else -> 0.38f
            }
            val primaryColor = if (isActive) {
                PictureBookUiConstants.ACCENT_TEXT_COLOR
            } else {
                PictureBookUiConstants.TEXT_COLOR
            }
            val lines = remember(item.text) {
                item.text.lines().map { it.trim() }.filter { it.isNotBlank() }
            }
            val englishLine = lines.firstOrNull().orEmpty()
            val chineseLine = lines.drop(1).joinToString(" ")

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (englishLine.isNotEmpty()) {
                    Text(
                        text = englishLine,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge,
                        color = primaryColor.copy(alpha = alpha),
                        fontFamily = PearlBodyFont,
                        fontSize = if (isActive) 18.sp else 16.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                    )
                }
                if (chineseLine.isNotEmpty()) {
                    Text(
                        text = chineseLine,
                        modifier = Modifier.padding(top = 2.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PictureBookUiConstants.TEXT_COLOR_SECONDARY.copy(alpha = alpha),
                        fontFamily = PearlBodyFont,
                        fontSize = if (isActive) 15.sp else 13.sp,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

