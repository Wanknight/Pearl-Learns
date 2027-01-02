package com.example.myapp.tpr.ui

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.activity.ActivityAssetRepository
import com.example.myapp.activity.PilotCourseEntry
import com.example.myapp.pearl.PearlCompanionState
import com.example.myapp.pearl.PearlDressedAvatar
import com.example.myapp.profile.ChildProfile
import com.example.myapp.profile.ChildProfileStore
import com.example.myapp.tpr.viewmodel.HomeViewModel
import com.example.myapp.ui.components.ParentGateDialog
import com.example.myapp.ui.components.PearlMascotAvatar
import com.example.myapp.ui.components.PearlMood
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.components.SoundEffectManager
import com.example.myapp.ui.components.bouncyClickable
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.LocalAnimationsEnabled
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont
import java.util.Calendar

/**
 * 珍果粒首页 · 《耀西的手工世界》立体折纸手工风格（童趣丰盈但不杂乱）：
 * - 立体剪纸微缩场景背景（柔和蓝天剪纸云朵 + 底部叠层毛毡小山丘），把画面氛围做足但不抢前景；
 * - 极少文字：去掉大段说明、去掉旧日课冲突卡片、去掉冗余标签；
 * - 中央纸胶带立体绘本舞台：大号小珍珠 + 醒目歌名 + 手工车缝立体大按钮「一起玩」+ 轻巧时长切换；
 * - 底部 3 块手工糖果色积木入口（冒险岛 / 小书架 / 设置）。
 */
@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel,
    childProfile: ChildProfile,
    onToggleKidLock: (Boolean) -> Unit,
    onStartLearning: () -> Unit,
    onWeekPlanClick: () -> Unit,
    onMediaLibraryClick: () -> Unit,
    onStickerBookClick: () -> Unit = {},
    onPearlCompanionClick: () -> Unit = onStickerBookClick,
    onSettingsClick: () -> Unit,
    pilotTitle: String = "Hello Hello! · 今天谁来打招呼",
    pilotPostureHint: String = "坐着或站着都能玩 · 不用准备东西",
    pilotHandoffHint: String? = null,
    onOpenFarmBook: () -> Unit = {},
    pilotCourses: List<PilotCourseEntry> = ActivityAssetRepository.ALL_PILOT_COURSES,
    selectedPilotCourseKey: String = ActivityAssetRepository.COURSE_213,
    onSelectPilotCourse: (String) -> Unit = {},
    preferShortPilot: Boolean = false,
    onTogglePreferShort: (Boolean) -> Unit = {},
    onStartPilotPlay: (isShort: Boolean) -> Unit = { onStartLearning() }
) {
    val uiState by homeViewModel.uiState.collectAsState()
    var showParentGateForUnlock by remember { mutableStateOf(false) }

    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val isNight = hour >= 20 || hour < 6
    val isCompletedToday = childProfile.isCompletedOnDate(ChildProfileStore.todayIso())

    val heroSongTitle = remember(pilotTitle) {
        pilotTitle.substringBefore(" · ").trim().ifBlank { pilotTitle }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. 耀西手工世界风格：低饱和度剪纸微缩背景（暖阳 + 剪纸云 + 叠层毛毡山丘）
        CraftedDioramaBackdrop(
            isNight = isNight,
            modifier = Modifier.fillMaxSize()
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            val isLandscape = maxWidth > maxHeight && maxHeight < 520.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 2. 清爽手工顶栏：只留 2 个圆润贴纸徽章，绝不堆字
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 左侧：手写风问候纸条
                    CraftStickerChip(
                        text = "${uiState.greeting}，${childProfile.babyNickname}",
                        bgColor = CraftedPalette.PaperSheetWarm,
                        onClick = null
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CraftStickerChip(
                            text = if (childProfile.isKidLockEnabled) "🔒" else "🔓",
                            bgColor = if (childProfile.isKidLockEnabled) CraftedPalette.PeachPaper else CraftedPalette.MintFelt,
                            onClick = {
                                if (childProfile.isKidLockEnabled) {
                                    showParentGateForUnlock = true
                                } else {
                                    onToggleKidLock(true)
                                }
                            }
                        )
                        CraftStickerChip(
                            text = "⭐ ${childProfile.pearlCompanion.spendableStars(childProfile.totalStars)}",
                            bgColor = CraftedPalette.ButterTape,
                            onClick = onPearlCompanionClick
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isLandscape) {
                    // 横屏对开立体书
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        CraftStageCard(
                            songTitle = heroSongTitle,
                            isCompletedToday = isCompletedToday,
                            isNight = isNight,
                            mascotSize = 112.dp,
                            companion = childProfile.pearlCompanion,
                            onAvatarClick = onPearlCompanionClick,
                            pilotCourses = pilotCourses,
                            selectedPilotCourseKey = selectedPilotCourseKey,
                            onSelectPilotCourse = onSelectPilotCourse,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Spacer(modifier = Modifier.height(2.dp))
                            if (uiState.isLoading) {
                                CircularProgressIndicator(
                                    color = CraftedPalette.TerracottaHero,
                                    modifier = Modifier.size(48.dp)
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    StitchedFeltPlayButton(
                                        label = "一起玩",
                                        onClick = { onStartPilotPlay(preferShortPilot) },
                                        size = 128.dp
                                    )
                                    CraftDurationToggle(
                                        isShort = preferShortPilot,
                                        isFarmSelected = selectedPilotCourseKey == ActivityAssetRepository.COURSE_016,
                                        onFarmBook = onOpenFarmBook,
                                        onToggle = onTogglePreferShort
                                    )
                                }
                            }
                            CraftWoodBlockNavBar(
                                onWeekPlanClick = onWeekPlanClick,
                                onMediaLibraryClick = onMediaLibraryClick,
                                onSettingsClick = onSettingsClick
                            )
                        }
                    }
                } else {
                    // 竖屏：中央立体手工舞台 + 醒目缝线毛毡「一起玩」大按钮 + 底部手工积木栏
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CraftStageCard(
                            songTitle = heroSongTitle,
                            isCompletedToday = isCompletedToday,
                            isNight = isNight,
                            mascotSize = 142.dp,
                            companion = childProfile.pearlCompanion,
                            onAvatarClick = onPearlCompanionClick,
                            hint = if (selectedPilotCourseKey == ActivityAssetRepository.COURSE_016)
                                pilotHandoffHint?.let { "上次 · $it" } ?: pilotPostureHint else null,
                            pilotCourses = pilotCourses,
                            selectedPilotCourseKey = selectedPilotCourseKey,
                            onSelectPilotCourse = onSelectPilotCourse,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                color = CraftedPalette.TerracottaHero,
                                modifier = Modifier.size(48.dp)
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StitchedFeltPlayButton(
                                    label = "一起玩",
                                    onClick = { onStartPilotPlay(preferShortPilot) },
                                    size = 148.dp
                                )
                                CraftDurationToggle(
                                    isShort = preferShortPilot,
                                    isFarmSelected = selectedPilotCourseKey == ActivityAssetRepository.COURSE_016,
                                    onFarmBook = onOpenFarmBook,
                                    onToggle = onTogglePreferShort
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 3. 底部三块糖果色手工积木入口（图标为主，极简 2–3 字）
                    CraftWoodBlockNavBar(
                        onWeekPlanClick = onWeekPlanClick,
                        onMediaLibraryClick = onMediaLibraryClick,
                        onSettingsClick = onSettingsClick
                    )
                }
            }
        }
    }

    if (showParentGateForUnlock) {
        ParentGateDialog(
            title = "切换为家长模式",
            subtitle = "解锁后可退出应用、自由跳过课程步骤或进入设置：",
            onVerified = {
                onToggleKidLock(false)
                showParentGateForUnlock = false
            },
            onDismiss = { showParentGateForUnlock = false }
        )
    }
}

/**
 * 《耀西的手工世界》剪纸微缩场景背景：
 * 柔和暖纸底 + 两朵立体剪纸云 + 角落毛毡太阳/月亮 + 底部双层剪纸草坡（低对比度，烘托童趣而不干扰视觉）
 */
@Composable
private fun CraftedDioramaBackdrop(
    isNight: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 柔和纸感天空渐变
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    CraftedPalette.SkyPaper.copy(alpha = 0.32f),
                    CraftedPalette.CardboardBase.copy(alpha = 0.25f),
                    CraftedPalette.MintFelt.copy(alpha = 0.28f)
                )
            )
        )

        // 右上角毛毡小太阳 / 暖月亮（带虚线缝边）
        val sunCenter = Offset(w * 0.86f, h * 0.13f)
        val sunRadius = 32.dp.toPx()
        drawCircle(
            color = if (isNight) CraftedPalette.ButterTape.copy(alpha = 0.7f) else CraftedPalette.ButterTape.copy(alpha = 0.85f),
            radius = sunRadius,
            center = sunCenter
        )
        drawCircle(
            color = CraftedPalette.StitchThread.copy(alpha = 0.35f),
            radius = sunRadius - 5.dp.toPx(),
            center = sunCenter,
            style = Stroke(
                width = 1.6.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
        )

        // 左上角剪纸云朵（带纸片微投影）
        drawPaperCloud(center = Offset(w * 0.18f, h * 0.16f), scale = 1.0f)
        drawPaperCloud(center = Offset(w * 0.78f, h * 0.27f), scale = 0.72f)

        // 底部远山（柔和薄荷毛毡层）
        val backHill = Path().apply {
            moveTo(0f, h * 0.80f)
            quadraticBezierTo(w * 0.28f, h * 0.70f, w * 0.58f, h * 0.79f)
            quadraticBezierTo(w * 0.84f, h * 0.86f, w, h * 0.76f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(backHill, color = CraftedPalette.MintFelt.copy(alpha = 0.55f))

        // 底部近山（暖奶纸层 + 缝线山脊）
        val frontHill = Path().apply {
            moveTo(0f, h * 0.87f)
            quadraticBezierTo(w * 0.38f, h * 0.80f, w * 0.74f, h * 0.87f)
            quadraticBezierTo(w * 0.90f, h * 0.90f, w, h * 0.86f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(frontHill, color = CraftedPalette.PeachPaper.copy(alpha = 0.42f))
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPaperCloud(
    center: Offset,
    scale: Float
) {
    val r = 20.dp.toPx() * scale
    val shadowOffset = Offset(2.dp.toPx(), 4.dp.toPx())
    val cloudColor = CraftedPalette.PaperSheetWarm.copy(alpha = 0.85f)
    val shadowColor = CraftedPalette.UmberShadow.copy(alpha = 0.08f)

    // 投影层
    drawCircle(shadowColor, r * 0.85f, center + Offset(-r * 0.9f, r * 0.2f) + shadowOffset)
    drawCircle(shadowColor, r * 1.15f, center + shadowOffset)
    drawCircle(shadowColor, r * 0.85f, center + Offset(r * 0.95f, r * 0.2f) + shadowOffset)

    // 纸片主体
    drawCircle(cloudColor, r * 0.85f, center + Offset(-r * 0.9f, r * 0.2f))
    drawCircle(cloudColor, r * 1.15f, center)
    drawCircle(cloudColor, r * 0.85f, center + Offset(r * 0.95f, r * 0.2f))
}

/**
 * 中央纸胶带立体绘本舞台（大主角 + 仅一行歌名，留白充足、立体感强）
 */
@Composable
private fun CraftStageCard(
    songTitle: String,
    isCompletedToday: Boolean,
    isNight: Boolean,
    mascotSize: Dp,
    companion: PearlCompanionState = PearlCompanionState(),
    onAvatarClick: () -> Unit = {},
    hint: String? = null,
    pilotCourses: List<PilotCourseEntry> = emptyList(),
    selectedPilotCourseKey: String = "",
    onSelectPilotCourse: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(top = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        // 手工立体厚纸卡片（带底部厚纸阴影边 + 内圈虚线车缝）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(30.dp),
                    ambientColor = CraftedPalette.UmberShadow.copy(alpha = 0.24f),
                    spotColor = CraftedPalette.UmberShadow.copy(alpha = 0.24f)
                )
                .clip(RoundedCornerShape(30.dp))
                .background(CraftedPalette.UmberShadow.copy(alpha = 0.16f))
                .padding(bottom = 5.dp) // 模拟立体厚纸板底边厚度
                .clip(RoundedCornerShape(28.dp))
                .background(companion.backdropItem.previewColor)
                .border(
                    width = 2.dp,
                    color = CraftedPalette.UmberShadow.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(28.dp)
                )
        ) {
            // 卡片内圈手工棉线虚线缝边
            Canvas(modifier = Modifier.matchParentSize().padding(9.dp)) {
                drawRoundRect(
                    color = CraftedPalette.StitchThread.copy(alpha = 0.35f),
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 小珍珠站在柔软薄荷草垫上
                Box(contentAlignment = Alignment.BottomCenter) {
                    Box(
                        modifier = Modifier
                            .width(mascotSize * 1.1f)
                            .height(26.dp)
                            .clip(RoundedCornerShape(50))
                            .background(CraftedPalette.MintFelt.copy(alpha = 0.72f))
                    )
                    PearlDressedAvatar(
                        mood = when {
                            isCompletedToday -> PearlMood.CHEER
                            isNight -> PearlMood.SLEEP
                            else -> PearlMood.WAVE
                        },
                        companion = companion,
                        size = mascotSize,
                        modifier = Modifier.padding(bottom = 6.dp),
                        onClick = onAvatarClick
                    )
                }

                // 仅保留 1 行大号清晰歌名（干净聚焦，零多余解释段落）
                Text(
                    text = songTitle,
                    fontFamily = PearlDisplayFont,
                    fontSize = 25.sp,
                    color = PictureBookUiConstants.TEXT_COLOR,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!hint.isNullOrBlank()) {
                    Text(hint, fontFamily = PearlBodyFont, fontSize = 14.sp, color = CraftedPalette.InkSecondary,
                        textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                // 亲子活动切换
                if (pilotCourses.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        pilotCourses.forEach { course ->
                            val selected = course.courseKey == selectedPilotCourseKey
                            Box(
                                modifier = Modifier
                                    .bouncyClickable(onClickLabel = course.shortTabLabel) {
                                        onSelectPilotCourse(course.courseKey)
                                    }
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (selected) CraftedPalette.ButterTape
                                        else CraftedPalette.CardboardBase.copy(alpha = 0.55f)
                                    )
                                    .border(
                                        width = if (selected) 1.6.dp else 1.dp,
                                        color = if (selected) CraftedPalette.TerracottaHero.copy(alpha = 0.65f)
                                        else CraftedPalette.UmberShadow.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${course.emoji} ${course.shortTabLabel}",
                                    fontFamily = if (selected) PearlDisplayFont else PearlBodyFont,
                                    fontSize = 13.sp,
                                    color = if (selected) PictureBookUiConstants.TEXT_COLOR
                                    else PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 卡片顶部斜贴一块半透明手工和纸胶带（耀西手工感点睛之笔）
        Box(
            modifier = Modifier
                .offset(y = (-10).dp)
                .rotate(-2.5f)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    if (isCompletedToday) CraftedPalette.MintFelt
                    else CraftedPalette.ButterTape
                )
                .border(
                    width = 1.dp,
                    color = CraftedPalette.UmberShadow.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (isCompletedToday) "✨ 今日已玩" else "🎵 今日陪玩",
                fontFamily = PearlDisplayFont,
                fontSize = 13.sp,
                color = PictureBookUiConstants.TEXT_COLOR
            )
        }
    }
}

/**
 * 手工毛毡立体大圆纽扣按钮（「一起玩」唯一主视觉行动点，带呼吸感、厚底边按压回弹与白线车缝环）
 */
@Composable
private fun StitchedFeltPlayButton(
    label: String,
    onClick: () -> Unit,
    size: Dp
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val animEnabled = LocalAnimationsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val breatheScale = if (animEnabled) {
        val transition = rememberInfiniteTransition(label = "craftPlayBreathe")
        transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breathe"
        ).value
    } else 1.0f

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "press"
    )

    // 外层立体厚纽扣底座
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                val s = breatheScale * pressScale
                scaleX = s
                scaleY = s
            }
            .shadow(
                elevation = if (isPressed) 4.dp else 12.dp,
                shape = CircleShape,
                ambientColor = CraftedPalette.UmberShadow.copy(alpha = 0.35f),
                spotColor = CraftedPalette.UmberShadow.copy(alpha = 0.35f)
            )
            .clip(CircleShape)
            .background(Color(0xFF9F422D)) // 立体厚纽扣底边
            .padding(bottom = if (isPressed) 2.dp else 6.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFFD96F56), CraftedPalette.TerracottaHero)
                )
            )
            .border(3.5.dp, CraftedPalette.PaperSheetWarm.copy(alpha = 0.92f), CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = label
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                SoundEffectManager.playTap(context)
                onClick()
            }
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val inset = 5.dp.toPx()
            drawCircle(
                color = Color.White.copy(alpha = 0.50f),
                radius = (this.size.minDimension / 2f - inset).coerceAtLeast(10f),
                style = Stroke(
                    width = 1.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(11f, 8f), 0f)
                )
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(46.dp),
                tint = Color.White
            )
            Text(
                text = label,
                fontFamily = PearlDisplayFont,
                fontSize = 21.sp,
                color = Color.White
            )
        }
    }
}

/**
 * 轻巧的课长小切换（传统样板课显示短/标准；农场纸偶剧场改为“不用道具 · 随时可停”，不再硬编码误导 5/7 分钟）
 */
@Composable
private fun CraftDurationToggle(
    isShort: Boolean,
    isFarmSelected: Boolean = false,
    onFarmBook: () -> Unit = {},
    onToggle: (Boolean) -> Unit
) {
    if (isFarmSelected) {
        Box(
            modifier = Modifier
                .bouncyClickable(onClickLabel = "打开农场玩法和图鉴", onClick = onFarmBook)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(CraftedPalette.PaperSheetWarm.copy(alpha = 0.92f))
                .border(1.5.dp, CraftedPalette.UmberShadow.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "选玩法 · 地图 · 图鉴  ›",
                fontFamily = PearlDisplayFont,
                fontSize = 13.sp,
                color = PictureBookUiConstants.TEXT_COLOR
            )
        }
        return
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(CraftedPalette.PaperSheetWarm.copy(alpha = 0.92f))
            .border(1.5.dp, CraftedPalette.UmberShadow.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        DurationPill(label = "标准版", selected = !isShort, onClick = { onToggle(false) })
        DurationPill(label = "精简版", selected = isShort, onClick = { onToggle(true) })
    }
}

@Composable
private fun DurationPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .bouncyClickable(onClickLabel = label, onClick = onClick)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) CraftedPalette.ButterTape else Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = if (selected) PearlDisplayFont else PearlBodyFont,
            fontSize = 13.sp,
            color = if (selected) PictureBookUiConstants.TEXT_COLOR else PictureBookUiConstants.TEXT_COLOR_SECONDARY
        )
    }
}

@Composable
private fun CraftStickerChip(
    text: String,
    bgColor: Color,
    onClick: (() -> Unit)?
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 38.dp)
            .then(
                if (onClick != null) Modifier.bouncyClickable(onClickLabel = text, onClick = onClick)
                else Modifier
            )
            .shadow(2.dp, RoundedCornerShape(19.dp), ambientColor = CraftedPalette.UmberShadow.copy(alpha = 0.18f))
            .clip(RoundedCornerShape(19.dp))
            .background(bgColor)
            .border(1.5.dp, CraftedPalette.UmberShadow.copy(alpha = 0.20f), RoundedCornerShape(19.dp))
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = PearlDisplayFont,
            fontSize = 14.sp,
            color = PictureBookUiConstants.TEXT_COLOR,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 底部 3 块手工糖果色积木导航块（厚实底边 + 明亮糖果色 + 图标突出）
 */
@Composable
private fun CraftWoodBlockNavBar(
    onWeekPlanClick: () -> Unit,
    onMediaLibraryClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CraftNavBlock(
            icon = Icons.Default.Explore,
            label = "冒险岛",
            faceColor = CraftedPalette.PeachPaper,
            lipColor = Color(0xFFD6A08C),
            onClick = onWeekPlanClick,
            modifier = Modifier.weight(1f)
        )
        CraftNavBlock(
            icon = Icons.AutoMirrored.Filled.MenuBook,
            label = "小书架",
            faceColor = CraftedPalette.SkyPaper,
            lipColor = Color(0xFF9AC0D4),
            onClick = onMediaLibraryClick,
            modifier = Modifier.weight(1f)
        )
        CraftNavBlock(
            icon = Icons.Default.Settings,
            label = "设置",
            faceColor = CraftedPalette.MintFelt,
            lipColor = Color(0xFF9BC2A8),
            onClick = onSettingsClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CraftNavBlock(
    icon: ImageVector,
    label: String,
    faceColor: Color,
    lipColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(20.dp), ambientColor = CraftedPalette.UmberShadow.copy(alpha = 0.22f))
            .bouncyClickable(onClickLabel = label, onClick = onClick)
            .clip(RoundedCornerShape(20.dp))
            .background(lipColor)
            .padding(bottom = 4.dp) // 立体积木厚底边
            .clip(RoundedCornerShape(18.dp))
            .background(faceColor)
            .border(1.5.dp, CraftedPalette.PaperSheetWarm.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(26.dp),
                tint = PictureBookUiConstants.TEXT_COLOR
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontFamily = PearlDisplayFont,
                fontSize = 14.sp,
                color = PictureBookUiConstants.TEXT_COLOR
            )
        }
    }
}
