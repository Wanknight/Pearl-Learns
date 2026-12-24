package com.example.myapp.tpr.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.R
import com.example.myapp.database.WeekPlan
import com.example.myapp.media.catalog.MediaCatalogNormalizer
import com.example.myapp.runtime.TprIllustrationResolver
import com.example.myapp.tpr.mapping.TprClipMapping
import com.example.myapp.ui.components.PearlMascotAvatar
import com.example.myapp.ui.components.PearlMood
import com.example.myapp.ui.components.PictureBookButton
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.components.bouncyClickable
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont

private val CachedMapDashEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f)

/**
 * 绘本风 S 型曲线冒险地图（支持多阶段独立切换 S1/S2/S3...）
 * - 精准按阶段分组渲染，避免多阶段周次交错混排
 * - 曲线路径端点与节点实际 dp 中心精确对齐（手机与平板全适配）
 */
@Composable
fun WeekPlanListScreen(
    weekPlans: List<WeekPlan>,
    selectedWeekPlan: WeekPlan?,
    weekProgressMap: Map<Long, Int> = emptyMap(),
    onWeekPlanClick: (WeekPlan) -> Unit,
    onStartWeek: (WeekPlan) -> Unit,
    onCloseDialog: () -> Unit,
    onBack: () -> Unit
) {
    val stages = remember(weekPlans) {
        weekPlans.map { it.stageId }.distinct().ifEmpty { listOf("S1") }
    }
    val initialStage = remember(weekPlans, stages) {
        weekPlans.lastOrNull { !it.isLocked }?.stageId ?: stages.first()
    }
    var selectedStage by remember(initialStage) { mutableStateOf(initialStage) }
    var lockedHintText by remember { mutableStateOf<String?>(null) }

    val stageWeeks = remember(weekPlans, selectedStage) {
        weekPlans.filter { it.stageId == selectedStage }.sortedBy { it.weekNumber }
    }

    // 活跃周：当前阶段第一个已解锁且未满 7 天的周，或最后一个已解锁周
    val activeWeekId = remember(stageWeeks, weekProgressMap) {
        val unlocked = stageWeeks.filter { !it.isLocked }
        unlocked.firstOrNull { (weekProgressMap[it.id] ?: 0) < 7 }?.id ?: unlocked.lastOrNull()?.id
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = PictureBookUiConstants.TEXT_COLOR
                )
            }
            Column(modifier = Modifier.padding(start = 6.dp)) {
                Text(
                    text = "周计划地图",
                    fontSize = 26.sp,
                    color = PictureBookUiConstants.TEXT_COLOR,
                    fontFamily = PearlDisplayFont
                )
                Text(
                    text = "${TprClipMapping.stageNameForStageId(selectedStage)} · 冒险路线（共 ${stageWeeks.size} 周）",
                    fontSize = 14.sp,
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                    fontFamily = PearlBodyFont
                )
            }
        }

        // 阶段切换胶囊（仅存在多个阶段时显示）
        if (stages.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                items(stages) { stageId ->
                    val isSelected = stageId == selectedStage
                    Box(
                        modifier = Modifier
                            .bouncyClickable { selectedStage = stageId }
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (isSelected) PictureBookUiConstants.HERO_COLOR
                                else PictureBookUiConstants.CARD_SURFACE
                            )
                            .border(
                                1.dp,
                                if (isSelected) PictureBookUiConstants.HERO_LIP_COLOR
                                else PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.25f),
                                RoundedCornerShape(18.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = "${TprClipMapping.stageNameForStageId(stageId)}岛",
                            fontFamily = PearlDisplayFont,
                            fontSize = 15.sp,
                            color = if (isSelected) Color.White else PictureBookUiConstants.TEXT_COLOR
                        )
                    }
                }
            }
        }

        lockedHintText?.let { hint ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFFF0C2))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = hint,
                    fontFamily = PearlBodyFont,
                    fontSize = 13.sp,
                    color = PictureBookUiConstants.TEXT_COLOR
                )
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                contentPadding = PaddingValues(top = 10.dp, bottom = 36.dp),
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxSize()
            ) {
                itemsIndexed(stageWeeks, key = { _, item -> item.id }) { index, weekPlan ->
                    val completedDays = (weekProgressMap[weekPlan.id] ?: 0).coerceIn(0, 7)
                    val isReviewWeek = isReviewWeekPlan(weekPlan)
                    val isActive = weekPlan.id == activeWeekId
                    val hasNext = index < stageWeeks.lastIndex

                    val alignment = when (index % 4) {
                        0 -> Alignment.CenterStart
                        1 -> Alignment.Center
                        2 -> Alignment.CenterEnd
                        else -> Alignment.Center
                    }
                    val nextAlignment = when ((index + 1) % 4) {
                        0 -> Alignment.CenterStart
                        1 -> Alignment.Center
                        2 -> Alignment.CenterEnd
                        else -> Alignment.Center
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            contentAlignment = alignment
                        ) {
                            AdventureWeekNode(
                                weekPlan = weekPlan,
                                completedDays = completedDays,
                                isReviewWeek = isReviewWeek,
                                isActive = isActive,
                                onClick = {
                                    if (weekPlan.isLocked) {
                                        lockedHintText = "完成第 ${weekPlan.weekNumber - 1} 周核心课程后将自动解锁第 ${weekPlan.weekNumber} 周哦！"
                                    } else {
                                        lockedHintText = null
                                        onWeekPlanClick(weekPlan)
                                    }
                                }
                            )
                        }

                        if (hasNext) {
                            CurvedPathConnector(
                                fromAlign = alignment,
                                toAlign = nextAlignment,
                                isUnlockedPath = !stageWeeks[index + 1].isLocked
                            )
                        }
                    }
                }
            }
        }
    }

    if (selectedWeekPlan != null) {
        WeekPlanDetailBottomSheet(
            weekPlan = selectedWeekPlan,
            completedDays = (weekProgressMap[selectedWeekPlan.id] ?: 0).coerceIn(0, 7),
            onStart = { onStartWeek(selectedWeekPlan) },
            onClose = onCloseDialog
        )
    }
}

private fun isReviewWeekPlan(weekPlan: WeekPlan): Boolean {
    return weekPlan.title.contains("复习") ||
        weekPlan.coreGoal.contains("复习") ||
        (weekPlan.stageId.equals("S1", ignoreCase = true) && (weekPlan.weekNumber == 4 || weekPlan.weekNumber == 9))
}

@Composable
private fun AdventureWeekNode(
    weekPlan: WeekPlan,
    completedDays: Int,
    isReviewWeek: Boolean,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val isCompleted = completedDays >= 7
    val nodeBgColor = when {
        weekPlan.isLocked -> Color(0xFFEDE6D6)
        isCompleted -> PictureBookUiConstants.SUCCESS_COLOR.copy(alpha = 0.45f)
        isReviewWeek -> Color(0xFFFFE7A0)
        else -> Color.White
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(140.dp)
            .bouncyClickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.size(112.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(106.dp)) {
                val strokeWidth = 9.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val gapDegrees = 8f
                val segmentDegrees = (360f - gapDegrees * 7f) / 7f

                for (day in 0 until 7) {
                    val startAngle = -90f + day * (segmentDegrees + gapDegrees)
                    val color = when {
                        weekPlan.isLocked -> PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.14f)
                        day < completedDays -> PictureBookUiConstants.PRIMARY_COLOR
                        else -> PictureBookUiConstants.SECONDARY_COLOR.copy(alpha = 0.3f)
                    }
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = segmentDegrees,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(82.dp)
                    .shadow(if (weekPlan.isLocked) 0.dp else 6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(nodeBgColor)
                    .border(
                        width = if (isActive) 3.dp else 1.5.dp,
                        color = if (isActive) PictureBookUiConstants.PRIMARY_COLOR else PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.3f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                // 双孔手工纽扣内凹环与棉线穿孔细节（耀西手工质感）
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val innerRadius = size.minDimension * 0.42f
                    drawCircle(
                        color = PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.14f),
                        radius = innerRadius,
                        style = Stroke(width = 1.2.dp.toPx(), pathEffect = CachedMapDashEffect)
                    )
                    val holeY = size.height * 0.20f
                    val holeOffset = 4.5.dp.toPx()
                    val leftHole = Offset(size.width * 0.5f - holeOffset, holeY)
                    val rightHole = Offset(size.width * 0.5f + holeOffset, holeY)
                    drawCircle(
                        color = PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.26f),
                        radius = 2.dp.toPx(),
                        center = leftHole
                    )
                    drawCircle(
                        color = PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.26f),
                        radius = 2.dp.toPx(),
                        center = rightHole
                    )
                    drawLine(
                        color = PictureBookUiConstants.HERO_COLOR.copy(alpha = if (weekPlan.isLocked) 0.25f else 0.72f),
                        start = leftHole,
                        end = rightHole,
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = "${weekPlan.weekNumber}",
                        fontFamily = PearlDisplayFont,
                        fontSize = 26.sp,
                        color = if (weekPlan.isLocked) {
                            PictureBookUiConstants.TEXT_COLOR_SECONDARY
                        } else {
                            PictureBookUiConstants.TEXT_COLOR
                        }
                    )
                    Text(
                        text = if (weekPlan.isLocked) "待解锁" else "$completedDays/7天",
                        fontFamily = PearlBodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (weekPlan.isLocked) {
                            PictureBookUiConstants.TEXT_COLOR_SECONDARY
                        } else {
                            PictureBookUiConstants.ACCENT_TEXT_COLOR
                        }
                    )
                }
            }

            if (weekPlan.isLocked) {
                Icon(
                    painter = painterResource(id = R.drawable.week_plan_locked),
                    contentDescription = "锁定",
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(26.dp),
                    tint = Color.Unspecified
                )
            } else if (isReviewWeek) {
                Icon(
                    painter = painterResource(id = R.drawable.tpr_progress_crown),
                    contentDescription = "复习周",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = (-2).dp)
                        .size(28.dp),
                    tint = Color.Unspecified
                )
            } else if (isCompleted) {
                Icon(
                    painter = painterResource(id = R.drawable.tpr_progress_star_filled),
                    contentDescription = "已完成",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(26.dp),
                    tint = Color.Unspecified
                )
            }

            if (isActive) {
                PearlMascotAvatar(
                    mood = PearlMood.WAVE,
                    size = 44.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-6).dp, y = (-6).dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isReviewWeek) "第${weekPlan.weekNumber}周 · 复习关" else "第${weekPlan.weekNumber}周",
            fontFamily = PearlDisplayFont,
            fontSize = 16.sp,
            color = if (weekPlan.isLocked) {
                PictureBookUiConstants.TEXT_COLOR_SECONDARY
            } else {
                PictureBookUiConstants.TEXT_COLOR
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = MediaCatalogNormalizer.cleanDisplayTitle(weekPlan.coreSong).ifBlank { weekPlan.coreGoal },
            fontFamily = PearlBodyFont,
            fontSize = 14.sp,
            color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CurvedPathConnector(
    fromAlign: Alignment,
    toAlign: Alignment,
    isUnlockedPath: Boolean
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
    ) {
        // 与 AdventureWeekNode(width = 140.dp) 在 padding(horizontal = 18.dp) 下的真实中心 X 精准对齐
        val edgeCenterOffset = 18.dp.toPx() + 70.dp.toPx()
        fun xFor(align: Alignment): Float = when (align) {
            Alignment.CenterStart -> edgeCenterOffset.coerceAtMost(size.width * 0.5f)
            Alignment.CenterEnd -> (size.width - edgeCenterOffset).coerceAtLeast(size.width * 0.5f)
            else -> size.width * 0.5f
        }
        val startX = xFor(fromAlign)
        val endX = xFor(toAlign)
        val path = Path().apply {
            moveTo(startX, 0f)
            cubicTo(
                startX, size.height * 0.55f,
                endX, size.height * 0.45f,
                endX, size.height
            )
        }
        drawPath(
            path = path,
            color = CraftedPalette.UmberShadow.copy(alpha = 0.16f),
            style = Stroke(
                width = 6.dp.toPx(),
                cap = StrokeCap.Round
            )
        )
        drawPath(
            path = path,
            color = if (isUnlockedPath) {
                PictureBookUiConstants.HERO_COLOR.copy(alpha = 0.78f)
            } else {
                PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.35f)
            },
            style = Stroke(
                width = 4.2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = CachedMapDashEffect
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WeekPlanDetailBottomSheet(
    weekPlan: WeekPlan,
    completedDays: Int = 0,
    onStart: () -> Unit,
    onClose: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val words = remember(weekPlan.coreVocabulary) {
        weekPlan.coreVocabulary
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = PictureBookUiConstants.PAPER_BACKGROUND
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PearlMascotAvatar(mood = PearlMood.DANCE, size = 56.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "${TprClipMapping.stageNameForStageId(weekPlan.stageId)} · 第 ${weekPlan.weekNumber} 周",
                        fontSize = 22.sp,
                        color = PictureBookUiConstants.TEXT_COLOR,
                        fontFamily = PearlDisplayFont
                    )
                    Text(
                        text = "本周进度：$completedDays / 7 天",
                        fontSize = 14.sp,
                        color = PictureBookUiConstants.ACCENT_TEXT_COLOR,
                        fontFamily = PearlBodyFont,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (day in 1..7) {
                    val done = day <= completedDays
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (done) PictureBookUiConstants.HERO_COLOR
                                    else PictureBookUiConstants.CARD_SURFACE
                                )
                                .border(
                                    1.5.dp,
                                    if (done) PictureBookUiConstants.HERO_LIP_COLOR
                                    else PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.25f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (done) "✓" else "$day",
                                fontFamily = PearlBodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (done) Color.White else PictureBookUiConstants.TEXT_COLOR_SECONDARY
                            )
                        }
                        Text(
                            text = "${day}天",
                            fontSize = 13.sp,
                            fontFamily = PearlBodyFont,
                            color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = "核心目标：${weekPlan.coreGoal}",
                fontSize = 16.sp,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlBodyFont
            )

            if (words.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    words.forEach { word ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .border(
                                    1.dp,
                                    PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.2f),
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = TprIllustrationResolver.resolveMeta(word).englishDisplay,
                                fontSize = 15.sp,
                                fontFamily = PearlBodyFont,
                                fontWeight = FontWeight.Bold,
                                color = PictureBookUiConstants.TEXT_COLOR
                            )
                        }
                    }
                }
            }

            if (weekPlan.coreSong.isNotBlank()) {
                Text(
                    text = "🎵 主题歌谣：${MediaCatalogNormalizer.cleanDisplayTitle(weekPlan.coreSong)}",
                    fontSize = 15.sp,
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                    fontFamily = PearlBodyFont
                )
            }

            PictureBookButton(
                text = "开始第 ${weekPlan.weekNumber} 周学习",
                bgColor = PictureBookUiConstants.HERO_COLOR,
                onClick = onStart,
                modifier = Modifier.fillMaxWidth()
            )

            TextButton(
                onClick = onClose,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "先看看别的",
                    fontSize = 15.sp,
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                    fontFamily = PearlBodyFont
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
