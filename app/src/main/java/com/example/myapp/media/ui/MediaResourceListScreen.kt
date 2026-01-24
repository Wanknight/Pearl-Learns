package com.example.myapp.media.ui

import androidx.compose.foundation.background
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.example.myapp.R
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.model.MediaResource
import com.example.myapp.ui.components.PictureBookBaseCard
import com.example.myapp.ui.components.PictureBookButton
import com.example.myapp.ui.components.PictureBookCard
import com.example.myapp.ui.components.PictureBookUiConstants

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 媒体资源列表界面 - 绘本风格
 * 展示媒体资源列表，提供分类筛选和搜索功能
 */
@Composable
fun MediaResourceListScreen(
    resources: List<MediaResource>,
    onResourceClick: (MediaResource, List<MediaResource>) -> Unit,
    onToggleFavorite: (MediaResource) -> Unit
) {
    // 状态管理
    val selectedStage = remember { mutableStateOf("全部阶段") }
    val selectedTabIndex = remember { mutableStateOf(0) }
    
    // 阶段列表
    val stages = listOf("全部阶段", "萌芽期", "联动期", "爆发期", "表达期")
    // 标签页标题
    val tabTitles = listOf("音频", "视频", "收藏")
    
    // 筛选资源
    val filteredResources = resources.filter { resource ->
        // 阶段筛选
        val stageMatch = selectedStage.value == "全部阶段" || resource.stage == selectedStage.value
        
        // 标签页筛选
        val tabMatch = when (selectedTabIndex.value) {
            0 -> resource.type == MediaResource.Type.AUDIO // 音频
            1 -> resource.type == MediaResource.Type.VIDEO // 视频
            2 -> resource.isFavorite // 收藏
            else -> true
        }
        
        stageMatch && tabMatch
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // 标题
        Text(
            text = "资源管理",
            fontSize = 28.sp,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = FontFamily.Cursive,
            modifier = Modifier.padding(bottom = 16.dp),
            textAlign = TextAlign.Center
        )

        // 标签页
        TabRow(
            selectedTabIndex = selectedTabIndex.value,
            containerColor = Color.Transparent,
            contentColor = PictureBookUiConstants.PRIMARY_COLOR,
            indicator = { tabPositions ->
                TabRowDefaults.Indicator(
                    Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex.value]),
                    color = PictureBookUiConstants.PRIMARY_COLOR
                )
            },
            divider = {},
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTabIndex.value == index,
                    onClick = { selectedTabIndex.value = index },
                    text = {
                        Text(
                            text = title,
                            fontFamily = FontFamily.Cursive,
                            fontSize = 16.sp,
                            fontWeight = if (selectedTabIndex.value == index) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal
                        )
                    },
                    selectedContentColor = PictureBookUiConstants.PRIMARY_COLOR,
                    unselectedContentColor = PictureBookUiConstants.TEXT_COLOR.copy(alpha = 0.6f)
                )
            }
        }
        
        // 分类筛选栏 (只保留阶段筛选)
        Column(modifier = Modifier.padding(bottom = 16.dp)) {
            // 阶段筛选
            FilterSection(
                title = "按阶段筛选:",
                options = stages,
                selectedOption = selectedStage.value,
                onOptionSelected = { selectedStage.value = it }
            )
        }
        
        // 资源数量统计
        Text(
            text = "共 ${filteredResources.size} 个资源",
            fontSize = 14.sp,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = FontFamily.Cursive,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        // 资源列表
        if (filteredResources.isEmpty()) {
            // 空状态
            EmptyState()
        } else {
            // 使用列表布局展示资源，音乐软件风格
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredResources) {
                    MediaResourceItem(
                        resource = it,
                        onClick = { onResourceClick(it, filteredResources) },
                        onToggleFavorite = onToggleFavorite
                    )
                }
            }
        }
    }
}

/**
 * 筛选部分组件
 */
@Composable
fun FilterSection(
    title: String,
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit
) {
    Column(modifier = Modifier.padding(bottom = 16.dp)) {
        Text(
            text = title,
            fontSize = 16.sp,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = FontFamily.Cursive,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        // 使用Row实现横向滚动的筛选按钮
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            options.forEach {
                PictureBookButton(
                    text = it,
                    onClick = { onOptionSelected(it) },
                    bgColor = if (selectedOption == it) 
                        PictureBookUiConstants.PRIMARY_COLOR 
                    else 
                        PictureBookUiConstants.SECONDARY_COLOR,
                    modifier = Modifier
                        .widthIn(min = 80.dp)
                )
            }
        }
    }
}

/**
 * 空状态组件
 */
@Composable
fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .wrapContentSize()
    ) {
        Text(
            text = "暂无资源",
            fontSize = 18.sp,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = FontFamily.Cursive,
            textAlign = TextAlign.Center
        )
        Text(
            text = "请尝试调整筛选条件",
            fontSize = 14.sp,
            color = PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.6f),
            fontFamily = FontFamily.Cursive,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

/**
 * 媒体资源列表项 - 音乐软件风格，横向列表设计
 */
@Composable
fun MediaResourceItem(
    resource: MediaResource,
    onClick: () -> Unit,
    onToggleFavorite: (MediaResource) -> Unit
) {
    PictureBookBaseCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 封面显示
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(
                        color = when (resource.type) {
                            MediaResource.Type.AUDIO -> {
                                // 音频文件使用卡通风格纯色封面
                                when (resource.stage) {
                                    "萌芽期" -> Color(0xFFF4A261) // 橙色
                                    "联动期" -> Color(0xFF2A9D8F) // 青色
                                    "爆发期" -> Color(0xFFE76F51) // 红色
                                    "表达期" -> Color(0xFF9B5DE5) // 紫色
                                    else -> Color(0xFFF1FAEE) // 浅灰色
                                }
                            }
                            MediaResource.Type.VIDEO -> {
                                // 视频文件使用关键帧作为封面图，这里先使用纯色占位
                                Color(0xFF1D3557) // 深蓝色
                            }
                        },
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = if (resource.type == MediaResource.Type.AUDIO) R.drawable.ic_media_resources else R.drawable.ic_play),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = Color.White
                )
            }
            
            // 资源信息，占据主要空间
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.Center
            ) {
                // 资源标题和类型
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = resource.name,
                        fontSize = 16.sp,
                        color = PictureBookUiConstants.TEXT_COLOR,
                        fontFamily = FontFamily.Cursive,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = resource.type.name,
                        fontSize = 12.sp,
                        color = PictureBookUiConstants.SECONDARY_COLOR,
                        fontFamily = FontFamily.Cursive
                    )
                }
                
                // 歌手/创作者信息和主题
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = resource.theme,
                        fontSize = 14.sp,
                        color = PictureBookUiConstants.TEXT_COLOR.copy(alpha = 0.8f),
                        fontFamily = FontFamily.Cursive,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = resource.stage,
                        fontSize = 12.sp,
                        color = PictureBookUiConstants.TEXT_COLOR.copy(alpha = 0.8f),
                        fontFamily = FontFamily.Cursive
                    )
                }
            }
            
            // 时长和收藏状态
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.End
            ) {
                // 时长
                Text(
                    text = formatDuration(resource.duration),
                    fontSize = 14.sp,
                    color = PictureBookUiConstants.TEXT_COLOR,
                    fontFamily = FontFamily.Cursive
                )
                
                // 收藏状态
                IconButton(
                    onClick = { onToggleFavorite(resource) },
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(40.dp)
                ) {
                    Icon(
                        painter = painterResource(id = if (resource.isFavorite) R.drawable.ic_favorite_filled else R.drawable.ic_favorite),
                        contentDescription = if (resource.isFavorite) "已收藏" else "收藏",
                        modifier = Modifier.size(20.dp),
                        tint = Color.Unspecified
                    )
                }
            }
        }
    }
}

/**
 * 格式化时长（秒）为 MM:SS 格式
 */
fun formatDuration(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format("%d:%02d", mins, secs)
}

/**
 * 格式化时间戳
 */
fun formatCreateTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
