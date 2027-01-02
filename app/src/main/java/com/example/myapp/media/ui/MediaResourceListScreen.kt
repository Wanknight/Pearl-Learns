package com.example.myapp.media.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.media.catalog.MediaCatalogNormalizer
import com.example.myapp.model.MediaResource
import com.example.myapp.ui.components.ParentGateDialog
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.components.bouncyClickable
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont

@Composable
fun MediaResourceListScreen(
    resources: List<MediaResource>,
    isKidLockEnabled: Boolean = false,
    onResourceClick: (MediaResource, List<MediaResource>) -> Unit,
    onToggleFavorite: (MediaResource) -> Unit,
    onBack: () -> Unit
) {
    var selectedStage by remember { mutableStateOf("全部阶段") }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var videoUnlockedInSession by remember(isKidLockEnabled) { mutableStateOf(!isKidLockEnabled) }
    var showParentGateForVideo by remember { mutableStateOf(false) }

    val stages = listOf("全部阶段", "萌芽期", "联动期", "爆发期", "表达期")
    val tabTitles = listOf(
        "儿歌磨耳朵",
        if (isKidLockEnabled && !videoUnlockedInSession) "🔒 动作视频" else "动作视频",
        "我的收藏"
    )

    val filteredResources = remember(resources, selectedStage, selectedTabIndex) {
        resources.filter { resource ->
            val stageMatch = selectedStage == "全部阶段" || resource.stage == selectedStage
            val tabMatch = when (selectedTabIndex) {
                0 -> resource.type == MediaResource.Type.AUDIO
                1 -> resource.type == MediaResource.Type.VIDEO
                2 -> resource.isFavorite
                else -> true
            }
            stageMatch && tabMatch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = PictureBookUiConstants.TEXT_COLOR
                )
            }
            Text(
                text = "我的绘本小书架",
                fontSize = 24.sp,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlDisplayFont,
                modifier = Modifier.padding(start = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        BookmarkTabRow(
            titles = tabTitles,
            selectedIndex = selectedTabIndex,
            onSelect = { targetIndex ->
                if (targetIndex == 1 && isKidLockEnabled && !videoUnlockedInSession) {
                    showParentGateForVideo = true
                } else {
                    selectedTabIndex = targetIndex
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        StageFilterBar(
            stages = stages,
            selectedStage = selectedStage,
            onStageSelected = { selectedStage = it }
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "共 ${filteredResources.size} 首精选曲目",
            fontSize = 14.sp,
            color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
            fontFamily = PearlBodyFont,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        if (filteredResources.isEmpty()) {
            EmptyBookshelfState(isSlimAndEmpty = resources.isEmpty())
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize()
                ) {
                    items(filteredResources, key = { it.id }) { resource ->
                        BookshelfItem(
                            resource = resource,
                            onClick = { onResourceClick(resource, filteredResources) },
                            onToggleFavorite = onToggleFavorite
                        )
                    }
                }
            }
        }
    }

    if (showParentGateForVideo) {
        ParentGateDialog(
            title = "解锁动作视频书架",
            subtitle = "儿童锁开启中：日常推荐用纯音频磨耳朵呵护视力，如需观看动作视频请家长验证：",
            onVerified = {
                videoUnlockedInSession = true
                showParentGateForVideo = false
                selectedTabIndex = 1
            },
            onDismiss = { showParentGateForVideo = false }
        )
    }
}

@Composable
private fun BookmarkTabRow(
    titles: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        titles.forEachIndexed { index, title ->
            val isSelected = index == selectedIndex
            val backgroundColor = if (isSelected) {
                PictureBookUiConstants.HERO_COLOR
            } else {
                PictureBookUiConstants.CARD_SURFACE
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .bouncyClickable { onSelect(index) }
                    .clip(RoundedCornerShape(14.dp))
                    .background(backgroundColor)
                    .border(
                        width = 1.2.dp,
                        color = if (isSelected) PictureBookUiConstants.HERO_LIP_COLOR else PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    color = if (isSelected) Color.White else PictureBookUiConstants.TEXT_COLOR,
                    fontFamily = PearlDisplayFont,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StageFilterBar(
    stages: List<String>,
    selectedStage: String,
    onStageSelected: (String) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        stages.forEach { stage ->
            val isSelected = stage == selectedStage
            val backgroundColor = if (isSelected) {
                CraftedPalette.ButterTape
            } else {
                PictureBookUiConstants.CARD_SURFACE
            }
            val label = when (stage) {
                "全部阶段" -> "全部"
                "萌芽期" -> "萌芽"
                "联动期" -> "联动"
                "爆发期" -> "爆发"
                "表达期" -> "表达"
                else -> stage
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .bouncyClickable { onStageSelected(stage) }
                    .clip(RoundedCornerShape(12.dp))
                    .background(backgroundColor)
                    .border(
                        width = if (isSelected) 1.6.dp else 1.dp,
                        color = if (isSelected) PictureBookUiConstants.ACCENT_TEXT_COLOR.copy(alpha = 0.6f)
                        else PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 14.sp,
                    maxLines = 1,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = PictureBookUiConstants.TEXT_COLOR,
                    fontFamily = PearlDisplayFont
                )
            }
        }
    }
}

@Composable
private fun BookshelfItem(
    resource: MediaResource,
    onClick: () -> Unit,
    onToggleFavorite: (MediaResource) -> Unit
) {
    val spineColor = when (resource.stage) {
        "萌芽期" -> CraftedPalette.PeachPaper
        "联动期" -> CraftedPalette.MintFelt
        "爆发期" -> CraftedPalette.ButterTape
        "表达期" -> CraftedPalette.LavenderPaper
        else -> CraftedPalette.SkyPaper
    }
    val displayTitle = remember(resource.name) {
        MediaCatalogNormalizer.cleanDisplayTitle(resource.name)
    }
    val displayTheme = remember(displayTitle, resource.theme) {
        MediaCatalogNormalizer.inferThemeLabel(displayTitle, resource.theme)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .shadow(
                    elevation = 3.dp,
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
                    ambientColor = CraftedPalette.UmberShadow.copy(alpha = 0.16f),
                    spotColor = CraftedPalette.UmberShadow.copy(alpha = 0.16f)
                )
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                .background(PictureBookUiConstants.CARD_SURFACE)
                .border(
                    1.dp,
                    PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.18f),
                    RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
                )
                .clickable(onClick = onClick)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                        .background(spineColor)
                )

                // 方形绘本唱片封套（音频露出半截黑胶纹路，视频带折角胶片框）
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .padding(horizontal = 8.dp, vertical = 9.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (resource.type == MediaResource.Type.AUDIO) {
                        Canvas(
                            modifier = Modifier
                                .size(46.dp)
                                .align(Alignment.CenterEnd)
                        ) {
                            drawCircle(
                                color = Color(0xFF3E352F),
                                radius = size.minDimension * 0.48f,
                                center = Offset(size.width * 0.56f, size.height * 0.5f)
                            )
                            drawCircle(
                                color = spineColor,
                                radius = size.minDimension * 0.18f,
                                center = Offset(size.width * 0.56f, size.height * 0.5f)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(spineColor.copy(alpha = 0.85f))
                            .border(1.2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (resource.type == MediaResource.Type.AUDIO) {
                                Icons.Default.MusicNote
                            } else {
                                Icons.Default.Videocam
                            },
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = PictureBookUiConstants.TEXT_COLOR
                        )
                    }
                }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = displayTitle,
                    fontSize = 17.sp,
                    color = PictureBookUiConstants.TEXT_COLOR,
                    fontFamily = PearlBodyFont,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                val metaText = buildList {
                    if (displayTheme.isNotBlank()) add(displayTheme)
                    if (resource.stage.isNotBlank()) add(resource.stage)
                }.joinToString(" · ")

                Text(
                    text = metaText,
                    fontSize = 14.sp,
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                    fontFamily = PearlBodyFont,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(end = 8.dp)
            ) {
                val durationLabel = if (resource.duration > 0) {
                    formatShelfDuration(resource.duration)
                } else if (resource.type == MediaResource.Type.VIDEO) {
                    "动作短片"
                } else {
                    "童谣音频"
                }
                Text(
                    text = durationLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                    fontFamily = PearlBodyFont,
                    modifier = Modifier.padding(end = 8.dp)
                )

                IconButton(
                    onClick = { onToggleFavorite(resource) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (resource.isFavorite) {
                            Icons.Default.Favorite
                        } else {
                            Icons.Default.FavoriteBorder
                        },
                        contentDescription = if (resource.isFavorite) "已收藏" else "收藏",
                        modifier = Modifier.size(24.dp),
                        tint = if (resource.isFavorite) {
                            PictureBookUiConstants.ACCENT_TEXT_COLOR
                        } else {
                            PictureBookUiConstants.TEXT_COLOR_SECONDARY
                        }
                    )
                }
            }
        }
        }
        // 绘本木纹书架托板横梁（立体托举感）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                .background(Color(0xFFD6BA94))
                .border(
                    width = 0.8.dp,
                    color = CraftedPalette.UmberShadow.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)
                )
        )
    }
}

@Composable
private fun EmptyBookshelfState(isSlimAndEmpty: Boolean = false) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.MusicNote,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = PictureBookUiConstants.TEXT_COLOR_SECONDARY.copy(alpha = 0.45f)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = if (isSlimAndEmpty) "当前为轻量版，尚未下载儿歌/视频" else "当前书架分类还没有曲目",
            fontSize = 20.sp,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = PearlDisplayFont,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isSlimAndEmpty) "可前往「设置 › 音视频资源包」按需下载，\n或先带宝宝畅玩内置的快乐农场互动课！"
            else "试试切换其他阶段或点击心形收藏喜欢的儿歌",
            fontSize = 15.sp,
            color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
            fontFamily = PearlBodyFont,
            textAlign = TextAlign.Center
        )
    }
}

private fun formatShelfDuration(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format("%d:%02d", mins, secs)
}
