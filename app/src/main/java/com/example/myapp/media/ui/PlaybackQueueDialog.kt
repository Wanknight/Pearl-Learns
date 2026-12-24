package com.example.myapp.media.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.media.viewmodel.PlaybackQueue
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont

@Composable
fun PlaybackQueueDialog(
    isVisible: Boolean,
    queue: PlaybackQueue,
    onDismiss: () -> Unit,
    onSelectIndex: (Int) -> Unit
) {
    if (!isVisible) return

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PictureBookUiConstants.CARD_SURFACE,
        title = {
            Text(
                text = "播放列表",
                fontSize = 22.sp,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlDisplayFont,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (queue.items.isEmpty()) {
                Text(
                    text = "暂无播放列表",
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                    fontFamily = PearlBodyFont,
                    fontSize = 15.sp
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(queue.items) { index, item ->
                        val isCurrent = index == queue.currentIndex
                        val titleColor = if (isCurrent) {
                            PictureBookUiConstants.ACCENT_TEXT_COLOR
                        } else {
                            PictureBookUiConstants.TEXT_COLOR
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectIndex(index)
                                    onDismiss()
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isCurrent) "▶" else " ",
                                    color = titleColor,
                                    fontFamily = PearlBodyFont,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Text(
                                    text = item.name,
                                    color = titleColor,
                                    fontFamily = PearlBodyFont,
                                    fontSize = 16.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (item.type.name == "VIDEO") "视频" else "音频",
                                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                                    fontFamily = PearlDisplayFont,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(start = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "关闭",
                    color = PictureBookUiConstants.ACCENT_TEXT_COLOR,
                    fontFamily = PearlDisplayFont,
                    fontSize = 16.sp
                )
            }
        }
    )
}
