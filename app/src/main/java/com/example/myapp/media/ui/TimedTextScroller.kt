package com.example.myapp.media.ui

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.myapp.media.utils.TimedText
import com.example.myapp.ui.components.PictureBookUiConstants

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
            timedText.indexOfLast { it.timeMs <= currentPositionMs }.coerceAtLeast(0)
        }
    }

    LaunchedEffect(currentIndex) {
        if (currentIndex >= 0) {
            listState.animateScrollToItem(currentIndex)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
    ) {
        itemsIndexed(timedText) { index, item ->
            val alpha = when {
                index == currentIndex -> 1.0f
                kotlin.math.abs(index - currentIndex) <= 2 -> 0.6f
                else -> 0.35f
            }
            val color = if (index == currentIndex) {
                PictureBookUiConstants.PRIMARY_COLOR
            } else {
                PictureBookUiConstants.TEXT_COLOR
            }

            Text(
                text = item.text,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 16.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
                color = color.copy(alpha = alpha),
                fontFamily = FontFamily.Cursive,
                fontWeight = if (index == currentIndex) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

