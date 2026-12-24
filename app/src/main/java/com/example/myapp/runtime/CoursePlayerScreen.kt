package com.example.myapp.runtime

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.mp3.Mp3Extractor
import androidx.media3.ui.PlayerView
import com.example.myapp.media.service.MediaPlayerService
import com.example.myapp.media.ui.TimedTextScroller
import com.example.myapp.media.utils.TimedText
import com.example.myapp.media.utils.TimedTextUtils
import com.example.myapp.profile.ChildProfileStore
import com.example.myapp.tpr.viewmodel.TprViewModel
import com.example.myapp.ui.components.ButtonSize
import com.example.myapp.ui.components.CardSize
import com.example.myapp.ui.components.ParentGateDialog
import com.example.myapp.ui.components.PearlMascotAvatar
import com.example.myapp.ui.components.PearlMood
import com.example.myapp.ui.components.PictureBookBaseCard
import com.example.myapp.ui.components.PictureBookButton
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.components.SoundEffectManager
import com.example.myapp.ui.components.bouncyClickable
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont
import com.example.myapp.ui.theme.findActivity
import kotlinx.coroutines.delay

private data class SceneRenderSnapshot(
    val scene: CourseScene,
    val item: SceneItem?,
    val itemIndex: Int,
    val starsEarned: Int,
    val completedItemIds: Set<String>,
    val hasPrev: Boolean,
    val hasNext: Boolean
)

private fun buildClassroomMediaItem(uri: String, startMs: Long, endMs: Long): MediaItem {
    val builder = MediaItem.Builder().setUri(uri)
    val safeStart = startMs.coerceAtLeast(0L)
    val hasExplicitEnd = endMs in (safeStart + 1L) until Long.MAX_VALUE
    if (safeStart > 0L || hasExplicitEnd) {
        val safeEnd = if (hasExplicitEnd) endMs else C.TIME_END_OF_SOURCE
        builder.setClippingConfiguration(
            MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(safeStart)
                .setEndPositionMs(safeEnd)
                .build()
        )
    }
    return builder.build()
}

/**
 * 通用沉浸式课堂外壳（Pearl Course Runtime Player）
 * - 使用课堂专属 ExoPlayer（彻底隔离小书架背景队列与前台通知栏，杜绝切歌劫持与僵尸通知）
 * - 支持多阶段课程加载（buildLesson(stageId, ...)）、多词绘本闪卡轮播、覆盖式示范视频与防误触退出
 */
@Composable
fun CoursePlayerScreen(
    tprViewModel: TprViewModel,
    courseSessionViewModel: CourseSessionViewModel,
    profileStore: ChildProfileStore,
    mediaPlayerService: MediaPlayerService,
    isEyeRestPaused: Boolean = false,
    onOpenDailyPlanDetail: () -> Unit,
    onBack: () -> Unit,
    onLessonComplete: (weekNumber: Int, dayNumber: Int, studyMinutes: Int) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val weekPlan by tprViewModel.currentWeekPlan.collectAsState()
    val currentDailyPlan by tprViewModel.currentDailyPlan.collectAsState()
    val profile by profileStore.profile.collectAsState()

    val lessonStartTimeMs = rememberSaveable { System.currentTimeMillis() }
    val sessionState by courseSessionViewModel.state.collectAsState()
    val isKidLockEnabled = profile.isKidLockEnabled
    var showExitConfirm by remember { mutableStateOf(false) }
    var showParentGateForExit by remember { mutableStateOf(false) }
    var lastAchieveTapMs by remember { mutableLongStateOf(0L) }
    var hasNavigatedComplete by remember { mutableStateOf(false) }
    var stepCooldownSeconds by remember { mutableIntStateOf(0) }
    var isSegmentLoopEnabled by remember { mutableStateOf(true) }
    var useChallengeVersion by remember { mutableStateOf(false) }
    var currentVttLyrics by remember { mutableStateOf<List<TimedText>>(emptyList()) }
    var loadedVttUri by remember { mutableStateOf<String?>(null) }

    // 课堂专属轻量音频播放器（使用索引精准寻址替代 CBR 估算，避免 VBR MP3 深偏移漂移）
    val courseAudioPlayer = remember(context) {
        val extractorsFactory = DefaultExtractorsFactory()
            .setMp3ExtractorFlags(Mp3Extractor.FLAG_ENABLE_INDEX_SEEKING)
        ExoPlayer.Builder(context.applicationContext)
            .setMediaSourceFactory(DefaultMediaSourceFactory(context.applicationContext, extractorsFactory))
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                    true
                )
            }
    }

    var isPlaying by remember { mutableStateOf(false) }
    var currentPos by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var activeVideoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }

    // 监听课堂音频播放器状态
    DisposableEffect(courseAudioPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && courseAudioPlayer.duration > 0L) {
                    duration = courseAudioPlayer.duration
                } else if (playbackState == Player.STATE_ENDED) {
                    isPlaying = false
                }
            }
        }
        courseAudioPlayer.addListener(listener)
        onDispose {
            courseAudioPlayer.removeListener(listener)
            courseAudioPlayer.release()
        }
    }

    // 进度条平滑轮询
    LaunchedEffect(courseAudioPlayer, isPlaying) {
        while (isPlaying) {
            currentPos = courseAudioPlayer.currentPosition.coerceAtLeast(0L)
            if (courseAudioPlayer.duration > 0L) {
                duration = courseAudioPlayer.duration
            }
            delay(150)
        }
    }

    // 进入课堂时暂停小书架音频并保持屏幕常亮
    DisposableEffect(Unit) {
        mediaPlayerService.pause()
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            courseAudioPlayer.pause()
            activeVideoPlayer?.pause()
        }
    }

    // 护眼弹窗接管：立即暂停课堂局部音视频播放器
    LaunchedEffect(isEyeRestPaused) {
        if (isEyeRestPaused) {
            courseAudioPlayer.pause()
            activeVideoPlayer?.pause()
        }
    }

    // 切后台自动暂停音视频
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                courseAudioPlayer.pause()
                activeVideoPlayer?.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 防儿童误触退出：儿童锁开启时必须通过家长算术门禁才能退出课堂
    BackHandler {
        if (isKidLockEnabled) {
            showParentGateForExit = true
        } else if (sessionState.currentSceneIndex == 0) {
            courseAudioPlayer.pause()
            onBack()
        } else {
            showExitConfirm = true
        }
    }

    LaunchedEffect(weekPlan?.id, currentDailyPlan?.id) {
        val wp = weekPlan ?: return@LaunchedEffect
        val dp = currentDailyPlan ?: return@LaunchedEffect
        if (dp.weekPlanId != wp.id) return@LaunchedEffect
        courseSessionViewModel.ensureSessionLoaded(wp, dp)
    }

    // 当前词卡变化时在课堂专属播放器中加载精准切片，并启动儿童防乱点冷却保护
    val currentScene = sessionState.currentScene
    val currentItem = sessionState.currentItem
    LaunchedEffect(currentScene?.sceneId, currentItem?.itemId, isKidLockEnabled) {
        if (!isKidLockEnabled || currentScene == null) {
            stepCooldownSeconds = 0
        } else {
            stepCooldownSeconds = when (currentScene.type) {
                CourseSceneType.FULL_SONG_LISTEN -> 5
                CourseSceneType.TPR_TEACHING -> 3
                CourseSceneType.TPR_PRACTICE -> 2
                else -> 0
            }
        }
    }

    LaunchedEffect(currentScene?.sceneId) {
        useChallengeVersion = false
    }

    LaunchedEffect(stepCooldownSeconds) {
        if (stepCooldownSeconds > 0) {
            delay(1000L)
            stepCooldownSeconds--
        }
    }

    LaunchedEffect(currentItem?.vttUri) {
        val vttUri = currentItem?.vttUri
        if (vttUri.isNullOrBlank()) {
            loadedVttUri = null
            currentVttLyrics = emptyList()
        } else if (vttUri != loadedVttUri) {
            loadedVttUri = vttUri
            currentVttLyrics = TimedTextUtils.loadTimedText(context, vttUri)
        }
    }

    LaunchedEffect(currentScene?.sceneId, currentItem?.itemId, useChallengeVersion) {
        val useChallenge = currentScene?.type == CourseSceneType.FULL_SONG_LISTEN &&
            useChallengeVersion &&
            !currentItem?.challengeAudioUri.isNullOrBlank()
        val uri = if (useChallenge) currentItem?.challengeAudioUri else currentItem?.audioUri
        val startMs = if (useChallenge) currentItem?.challengeStartMs ?: 0L else currentItem?.audioStartMs ?: 0L
        val endMs = if (useChallenge) currentItem?.challengeEndMs ?: Long.MAX_VALUE else currentItem?.audioEndMs ?: Long.MAX_VALUE
        currentPos = 0L
        duration = 0L
        val shouldPlayAudio = uri != null && (
            currentScene?.type == CourseSceneType.FULL_SONG_LISTEN ||
                currentScene?.type == CourseSceneType.TPR_TEACHING ||
                currentScene?.type == CourseSceneType.TPR_PRACTICE
            )
        if (shouldPlayAudio && uri != null) {
            runCatching {
                courseAudioPlayer.repeatMode = if (
                    currentScene?.type != CourseSceneType.FULL_SONG_LISTEN && isSegmentLoopEnabled
                ) {
                    Player.REPEAT_MODE_ONE
                } else {
                    Player.REPEAT_MODE_OFF
                }
                courseAudioPlayer.setMediaItem(
                    buildClassroomMediaItem(uri, startMs, endMs)
                )
                courseAudioPlayer.prepare()
                courseAudioPlayer.playWhenReady = true
            }
        } else {
            courseAudioPlayer.pause()
        }
    }

    LaunchedEffect(isSegmentLoopEnabled, currentScene?.type) {
        courseAudioPlayer.repeatMode = if (
            currentScene?.type != CourseSceneType.FULL_SONG_LISTEN && isSegmentLoopEnabled
        ) {
            Player.REPEAT_MODE_ONE
        } else {
            Player.REPEAT_MODE_OFF
        }
    }

    // 课堂完成：严格等待数据库写入完成后再刷新首页并跳转结算页（杜绝竞态）
    LaunchedEffect(sessionState.isFinished) {
        if (sessionState.isFinished && !hasNavigatedComplete) {
            hasNavigatedComplete = true
            courseAudioPlayer.pause()
            activeVideoPlayer?.pause()
            SoundEffectManager.playCelebrate(context)
            val studyMinutes = ((System.currentTimeMillis() - lessonStartTimeMs) / 60_000L)
                .toInt()
                .coerceAtLeast(1)
            val wp = weekPlan
            val dp = currentDailyPlan
            if (wp != null && dp != null && dp.weekPlanId == wp.id) {
                tprViewModel.completeDailyLearningAndWait(wp.id, dp.id, studyMinutes)
            }
            profileStore.recordLessonCompletion(
                starsAwarded = sessionState.starsEarned.coerceAtLeast(3),
                stickerId = "sticker_${sessionState.stageId}_w${sessionState.weekNumber}"
            )
            onLessonComplete(sessionState.weekNumber, sessionState.dayNumber, studyMinutes)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
    Column(
        modifier = Modifier
            .widthIn(max = 580.dp)
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // 顶部进度与防误触返回栏
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    if (isKidLockEnabled) {
                        showParentGateForExit = true
                    } else if (sessionState.currentSceneIndex == 0) {
                        courseAudioPlayer.pause()
                        onBack()
                    } else {
                        showExitConfirm = true
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = PictureBookUiConstants.TEXT_COLOR
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until sessionState.totalScenes.coerceAtLeast(4)) {
                    val active = i == sessionState.currentSceneIndex
                    val passed = i < sessionState.currentSceneIndex
                    Box(
                        modifier = Modifier
                            .height(10.dp)
                            .width(if (active) 32.dp else 14.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                when {
                                    active -> PictureBookUiConstants.PRIMARY_COLOR
                                    passed -> PictureBookUiConstants.SUCCESS_COLOR
                                    else -> PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.2f)
                                }
                            )
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.9f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(text = "⭐", fontSize = 15.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${sessionState.starsEarned}",
                    fontFamily = PearlBodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = PictureBookUiConstants.TEXT_COLOR
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "第 ${sessionState.weekNumber} 周 · 第 ${sessionState.dayNumber} 天",
            fontFamily = PearlBodyFont,
            fontSize = 14.sp,
            color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Text(
            text = currentScene?.title ?: "正在准备小课堂...",
            fontFamily = PearlDisplayFont,
            fontSize = 24.sp,
            color = PictureBookUiConstants.TEXT_COLOR,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 2.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 中央可滚动内容区（兼容 360x640 小屏与横屏不裁切）
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center
        ) {
            if (currentScene == null) {
                CircularProgressIndicator(color = PictureBookUiConstants.PRIMARY_COLOR)
            } else {
                val snapshot = SceneRenderSnapshot(
                    scene = currentScene,
                    item = currentItem,
                    itemIndex = sessionState.currentItemIndex,
                    starsEarned = sessionState.starsEarned,
                    completedItemIds = sessionState.completedItemIds,
                    hasPrev = sessionState.hasPreviousItemInScene,
                    hasNext = sessionState.hasNextItemInScene
                )
                AnimatedContent(
                    targetState = snapshot,
                    contentKey = { "${it.scene.sceneId}:${it.item?.itemId}" },
                    transitionSpec = {
                        (slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(220)) { -it / 3 } + fadeOut(tween(180)))
                    },
                    label = "sceneContent"
                ) { target ->
                    val customRenderer = SceneRendererRegistry.get(target.scene.type)
                    if (customRenderer != null) {
                        customRenderer(
                            target.scene,
                            sessionState,
                            isPlaying,
                            {
                                if (courseAudioPlayer.isPlaying) {
                                    courseAudioPlayer.pause()
                                } else {
                                    if (courseAudioPlayer.playbackState == Player.STATE_ENDED) {
                                        courseAudioPlayer.seekTo(0L)
                                    }
                                    courseAudioPlayer.play()
                                }
                            },
                            {
                                courseAudioPlayer.seekTo(0L)
                                courseAudioPlayer.play()
                            },
                            { courseSessionViewModel.selectItemIndex(it) },
                            { courseSessionViewModel.markCurrentItemAchievedAndAdvance() }
                        )
                    } else {
                        when (target.scene.type) {
                            CourseSceneType.WARMUP -> WarmupSceneContent(scene = target.scene)
                            CourseSceneType.FULL_SONG_LISTEN -> FullSongListenSceneContent(
                                scene = target.scene,
                                isPlaying = isPlaying,
                                currentPos = currentPos,
                                duration = duration,
                                vttLyrics = currentVttLyrics,
                                useChallengeVersion = useChallengeVersion,
                                onToggleChallengeVersion = { useChallengeVersion = !useChallengeVersion },
                                onTogglePlay = {
                                    if (courseAudioPlayer.isPlaying) {
                                        courseAudioPlayer.pause()
                                    } else {
                                        if (courseAudioPlayer.playbackState == Player.STATE_ENDED) {
                                            courseAudioPlayer.seekTo(0L)
                                        }
                                        courseAudioPlayer.play()
                                    }
                                },
                                onReplay = {
                                    courseAudioPlayer.seekTo(0L)
                                    courseAudioPlayer.play()
                                }
                            )
                            CourseSceneType.CLOSURE -> ClosureSceneContent(
                                scene = target.scene,
                                starsEarned = target.starsEarned
                            )
                            CourseSceneType.TPR_TEACHING,
                            CourseSceneType.TPR_PRACTICE -> TprMediaSceneContent(
                                snapshot = target,
                                isPlaying = isPlaying,
                                currentPos = currentPos,
                                duration = duration,
                                vttLyrics = currentVttLyrics,
                                isSegmentLoopEnabled = isSegmentLoopEnabled,
                                onToggleSegmentLoop = { isSegmentLoopEnabled = !isSegmentLoopEnabled },
                                onTogglePlay = {
                                    if (target.item?.audioUri == null) return@TprMediaSceneContent
                                    if (courseAudioPlayer.isPlaying) {
                                        courseAudioPlayer.pause()
                                    } else {
                                        if (courseAudioPlayer.playbackState == Player.STATE_ENDED) {
                                            courseAudioPlayer.seekTo(0L)
                                        }
                                        courseAudioPlayer.play()
                                    }
                                },
                                onReplay = {
                                    if (target.item?.audioUri == null) return@TprMediaSceneContent
                                    courseAudioPlayer.seekTo(0L)
                                    courseAudioPlayer.play()
                                },
                                onPrevItem = {
                                    if (courseSessionViewModel.previousItemInCurrentScene()) {
                                        SoundEffectManager.playFlip(context)
                                    }
                                },
                                onNextItem = {
                                    if (courseSessionViewModel.nextItemInCurrentScene()) {
                                        SoundEffectManager.playFlip(context)
                                    }
                                },
                                onPauseAudioForVideo = { courseAudioPlayer.pause() },
                                onVideoPlayerChanged = { activeVideoPlayer = it },
                                babyAgeMonths = profile.babyAgeMonths,
                                onPracticeSolvedAndAdvance = {
                                    courseSessionViewModel.markCurrentItemAchievedAndAdvance()
                                }
                            )
                            else -> SceneRendererRegistry.RenderFallbackScene(target.scene)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 底部统一操作区（单语义音效，无双重叠音）
        if (currentScene?.type == CourseSceneType.TPR_PRACTICE && currentItem != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PictureBookButton(
                    text = "再听一遍",
                    onClick = {
                        if (currentItem.audioUri != null) {
                            courseAudioPlayer.seekTo(0L)
                            courseAudioPlayer.play()
                        }
                    },
                    bgColor = PictureBookUiConstants.SECONDARY_COLOR,
                    size = ButtonSize.SMALL,
                    modifier = Modifier.weight(1f)
                )
                PictureBookButton(
                    text = if (stepCooldownSeconds > 0) "先听指令 (${stepCooldownSeconds}s)" else "做到了 ✨",
                    enabled = stepCooldownSeconds == 0,
                    onClick = {
                        val now = System.currentTimeMillis()
                        if (now - lastAchieveTapMs < 350L) return@PictureBookButton
                        lastAchieveTapMs = now
                        SoundEffectManager.playSparkle(context)
                        courseSessionViewModel.markCurrentItemAchievedAndAdvance()
                    },
                    bgColor = PictureBookUiConstants.HERO_COLOR,
                    size = ButtonSize.SMALL,
                    playDefaultSound = false,
                    modifier = Modifier.weight(1.2f)
                )
            }
        } else {
            val isClosure = currentScene?.type == CourseSceneType.CLOSURE
            val primaryLabel = when {
                stepCooldownSeconds > 0 -> "先跟做 (${stepCooldownSeconds}s)"
                currentScene?.type == CourseSceneType.WARMUP -> "开始跟做"
                currentScene?.type == CourseSceneType.FULL_SONG_LISTEN -> if (sessionState.hasNextScene) "进入下一环节" else "领取星星奖励"
                isClosure -> "领取星星奖励"
                sessionState.hasNextItemInScene -> "下一个动作词"
                else -> "进入下一环节"
            }
            PictureBookButton(
                text = primaryLabel,
                enabled = currentScene != null && stepCooldownSeconds == 0,
                bgColor = PictureBookUiConstants.HERO_COLOR,
                playDefaultSound = false,
                onClick = {
                    if (!isClosure) {
                        SoundEffectManager.playFlip(context)
                    }
                    courseSessionViewModel.nextStep()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!isKidLockEnabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(onClick = {
                    courseAudioPlayer.pause()
                    onOpenDailyPlanDetail()
                }) {
                    Text(
                        text = "家长详情与片段列表",
                        fontFamily = PearlBodyFont,
                        fontSize = 14.sp,
                        color = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                    )
                }
            }
        }
    }
    }

    if (showParentGateForExit) {
        ParentGateDialog(
            title = "退出当前课堂",
            subtitle = "宝宝正在上课，为防止误触中断或跳过流程，请家长完成验证：",
            onVerified = {
                showParentGateForExit = false
                courseAudioPlayer.pause()
                activeVideoPlayer?.pause()
                onBack()
            },
            onDismiss = { showParentGateForExit = false }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("要暂停今天的小课堂吗？", fontFamily = PearlDisplayFont) },
            text = { Text("再坚持一会儿就能拿到小珍珠的星星奖励啦！", fontFamily = PearlBodyFont) },
            confirmButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text("继续上课", fontFamily = PearlDisplayFont)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showExitConfirm = false
                    courseAudioPlayer.pause()
                    onBack()
                }) {
                    Text("先退出", color = PictureBookUiConstants.TEXT_COLOR_SECONDARY)
                }
            }
        )
    }
}

@Composable
private fun WarmupSceneContent(scene: CourseScene) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PearlMascotAvatar(mood = PearlMood.WAVE, size = 152.dp)
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "Hello! 小珍珠来陪你玩啦",
            fontFamily = PearlDisplayFont,
            fontSize = 24.sp,
            color = PictureBookUiConstants.TEXT_COLOR,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = scene.subtitle,
            fontFamily = PearlBodyFont,
            fontSize = 16.sp,
            color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullSongListenSceneContent(
    scene: CourseScene,
    isPlaying: Boolean,
    currentPos: Long,
    duration: Long,
    vttLyrics: List<TimedText>,
    useChallengeVersion: Boolean,
    onToggleChallengeVersion: () -> Unit,
    onTogglePlay: () -> Unit,
    onReplay: () -> Unit
) {
    val item = scene.items.firstOrNull()
    val keys = remember(item?.commandKey) {
        item?.commandKey.orEmpty().split(",").map { it.trim() }.filter { it.isNotBlank() }
    }
    val hasChallenge = !item?.challengeAudioUri.isNullOrBlank()
    val startMs = if (useChallengeVersion && hasChallenge) item?.challengeStartMs ?: 0L else item?.audioStartMs ?: 0L
    val endMs = if (useChallengeVersion && hasChallenge) item?.challengeEndMs ?: Long.MAX_VALUE else item?.audioEndMs ?: Long.MAX_VALUE
    val clipLyrics = remember(vttLyrics, startMs, endMs) {
        if (vttLyrics.isEmpty()) {
            emptyList()
        } else {
            vttLyrics.filter { it.timeMs in (startMs - 1000L).coerceAtLeast(0L)..endMs }
                .ifEmpty { vttLyrics }
        }
    }
    val absolutePosMs = startMs + currentPos
    val timelineMap = item?.timelineHighlights.orEmpty()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PearlMascotAvatar(mood = PearlMood.DANCE, size = 124.dp)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "🎵 ${item?.title ?: scene.title}",
            fontFamily = PearlDisplayFont,
            fontSize = 20.sp,
            color = PictureBookUiConstants.TEXT_COLOR,
            textAlign = TextAlign.Center
        )
        Text(
            text = scene.subtitle.ifBlank { "跟着双语歌词和亮起的动作词一起摇摆吧" },
            fontFamily = PearlBodyFont,
            fontSize = 14.sp,
            color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
        )

        if (hasChallenge) {
            Box(
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .bouncyClickable(onClick = onToggleChallengeVersion)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (useChallengeVersion) PictureBookUiConstants.PRIMARY_COLOR
                        else PictureBookUiConstants.SECONDARY_COLOR.copy(alpha = 0.25f)
                    )
                    .border(
                        1.dp,
                        PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.2f),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (useChallengeVersion) "⚡ 加速挑战版（点击切回原速）" else "🐢 原速版（点击切换加速挑战）",
                    fontFamily = PearlBodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (useChallengeVersion) Color.White else PictureBookUiConstants.TEXT_COLOR
                )
            }
        }

        if (keys.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                keys.forEach { key ->
                    val meta = TprIllustrationResolver.resolveMeta(key)
                    val windows = timelineMap[key].orEmpty()
                    val isCurrentAction = !useChallengeVersion && isPlaying && windows.any { (wStart, wEnd) ->
                        absolutePosMs in wStart..wEnd
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isCurrentAction) PictureBookUiConstants.PRIMARY_COLOR
                                else meta.accentColor.copy(alpha = 0.65f)
                            )
                            .border(
                                width = if (isCurrentAction) 2.dp else 1.dp,
                                color = if (isCurrentAction) Color(0xFFFFD54F) else Color.White,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isCurrentAction) "✨ ${meta.englishDisplay} · ${meta.chineseLabel}"
                            else "${meta.englishDisplay} · ${meta.chineseLabel}",
                            fontFamily = PearlBodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (isCurrentAction) Color.White else PictureBookUiConstants.TEXT_COLOR
                        )
                    }
                }
            }
        }

        if (clipLyrics.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.85f))
                    .border(1.dp, PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
            ) {
                TimedTextScroller(
                    timedText = clipLyrics,
                    currentPositionMs = absolutePosMs,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .bouncyClickable(onClickLabel = "重听全曲", onClick = onReplay)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.dp, PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Replay,
                    contentDescription = "重听全曲",
                    tint = PictureBookUiConstants.TEXT_COLOR
                )
            }
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .bouncyClickable(onClickLabel = if (isPlaying) "暂停" else "播放", onClick = onTogglePlay)
                    .clip(CircleShape)
                    .background(PictureBookUiConstants.HERO_COLOR),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "暂停" else "播放",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        if (duration > 0L) {
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { (currentPos.toFloat() / duration.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = PictureBookUiConstants.PRIMARY_COLOR,
                trackColor = PictureBookUiConstants.SECONDARY_COLOR.copy(alpha = 0.3f)
            )
        }
    }
}

@Composable
private fun ClosureSceneContent(scene: CourseScene, starsEarned: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PearlMascotAvatar(mood = PearlMood.CHEER, size = 156.dp)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "太棒了！Give me five! ✋",
            fontFamily = PearlDisplayFont,
            fontSize = 24.sp,
            color = PictureBookUiConstants.ACCENT_TEXT_COLOR,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = scene.subtitle.ifBlank { "本节已收集 $starsEarned 颗互动星星，点击下方领取通关奖励" },
            fontFamily = PearlBodyFont,
            fontSize = 16.sp,
            color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TprMediaSceneContent(
    snapshot: SceneRenderSnapshot,
    isPlaying: Boolean,
    currentPos: Long,
    duration: Long,
    vttLyrics: List<TimedText>,
    isSegmentLoopEnabled: Boolean,
    onToggleSegmentLoop: () -> Unit,
    onTogglePlay: () -> Unit,
    onReplay: () -> Unit,
    onPrevItem: () -> Unit,
    onNextItem: () -> Unit,
    onPauseAudioForVideo: () -> Unit,
    onVideoPlayerChanged: (ExoPlayer?) -> Unit,
    babyAgeMonths: Int = 18,
    onPracticeSolvedAndAdvance: () -> Unit = {}
) {
    val context = LocalContext.current
    val scene = snapshot.scene
    val item = snapshot.item
    val isPracticeChallenge = scene.type == CourseSceneType.TPR_PRACTICE
    var showVideo by remember(item?.itemId) { mutableStateOf(false) }
    var videoPlayer by remember(item?.videoUri, item?.videoStartMs, item?.videoEndMs) { mutableStateOf<ExoPlayer?>(null) }

    DisposableEffect(item?.videoUri, item?.videoStartMs, item?.videoEndMs) {
        onDispose {
            val releasing = videoPlayer
            videoPlayer = null
            onVideoPlayerChanged(null)
            releasing?.release()
            showVideo = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (scene.items.size > 1) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                IconButton(onClick = onPrevItem, enabled = snapshot.hasPrev) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "上一个词",
                        tint = if (snapshot.hasPrev) PictureBookUiConstants.TEXT_COLOR else PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.25f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    scene.items.forEachIndexed { idx, sItem ->
                        val active = idx == snapshot.itemIndex
                        val done = snapshot.completedItemIds.contains(sItem.itemId)
                        Box(
                            modifier = Modifier
                                .size(if (active) 12.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active -> PictureBookUiConstants.PRIMARY_COLOR
                                        done -> PictureBookUiConstants.SUCCESS_COLOR
                                        else -> PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.25f)
                                    }
                                )
                        )
                    }
                }
                IconButton(onClick = onNextItem, enabled = snapshot.hasNext) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "下一个词",
                        tint = if (snapshot.hasNext) PictureBookUiConstants.TEXT_COLOR else PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.25f)
                    )
                }
            }
        }

        if (item != null) {
            val activeBilingualLyric = remember(vttLyrics, item.itemId, item.lyricLine, item.audioStartMs, item.audioEndMs, currentPos) {
                if (item.lyricLine.isNotBlank()) {
                    null
                } else {
                    val clipCues = vttLyrics.filter {
                        it.timeMs in item.audioStartMs..item.audioEndMs
                    }
                    if (clipCues.isNotEmpty()) {
                        val absPos = item.audioStartMs + currentPos
                        (clipCues.lastOrNull { it.timeMs <= absPos } ?: clipCues.first()).text
                    } else {
                        null
                    }
                }
            }
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (isPracticeChallenge) {
                    TprListeningChallengeCard(
                        scene = scene,
                        item = item,
                        babyAgeMonths = babyAgeMonths,
                        isPlaying = isPlaying,
                        isCompleted = snapshot.completedItemIds.contains(item.itemId),
                        onReplayAudio = onReplay,
                        onSolvedAndAdvance = onPracticeSolvedAndAdvance
                    )
                } else {
                    PictureBookFlashCard(
                        item = item,
                        isPlaying = isPlaying,
                        isCompleted = snapshot.completedItemIds.contains(item.itemId),
                        bilingualLyric = activeBilingualLyric
                    )
                }

                val vp = videoPlayer
                if (showVideo && vp != null) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(28.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = false
                                    player = vp
                                }
                            },
                            update = { if (it.player !== vp) it.player = vp },
                            onRelease = { it.player = null },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        } else {
            PearlMascotAvatar(
                mood = if (scene.type == CourseSceneType.TPR_PRACTICE) PearlMood.LISTEN else PearlMood.DANCE,
                size = 140.dp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        val hasAudio = item?.audioUri != null
        val canWatchDemo = scene.allowVideo && item?.videoUri != null
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .bouncyClickable(enabled = hasAudio, onClickLabel = "重播", onClick = onReplay)
                    .clip(CircleShape)
                    .background(if (hasAudio) PictureBookUiConstants.CARD_SURFACE else PictureBookUiConstants.CARD_SURFACE.copy(alpha = 0.5f))
                    .border(1.dp, PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Replay,
                    contentDescription = "重播",
                    tint = if (hasAudio) PictureBookUiConstants.TEXT_COLOR else PictureBookUiConstants.TEXT_COLOR_SECONDARY.copy(alpha = 0.4f)
                )
            }

            Box(
                modifier = Modifier
                    .size(62.dp)
                    .bouncyClickable(
                        enabled = hasAudio,
                        onClickLabel = if (isPlaying) "暂停" else "播放",
                        onClick = {
                            if (showVideo) {
                                videoPlayer?.pause()
                                showVideo = false
                            }
                            onTogglePlay()
                        }
                    )
                    .clip(CircleShape)
                    .background(if (hasAudio) PictureBookUiConstants.HERO_COLOR else PictureBookUiConstants.HERO_COLOR.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "暂停" else "播放",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }

            Box(
                modifier = Modifier
                    .height(48.dp)
                    .bouncyClickable(enabled = hasAudio, onClick = onToggleSegmentLoop)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        if (isSegmentLoopEnabled) CraftedPalette.MintFelt
                        else PictureBookUiConstants.CARD_SURFACE
                    )
                    .border(1.dp, PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.24f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isSegmentLoopEnabled) "🔁 单句循环" else "1️⃣ 单次播放",
                    fontFamily = PearlDisplayFont,
                    fontSize = 14.sp,
                    color = PictureBookUiConstants.TEXT_COLOR
                )
            }
        }

        if (canWatchDemo && item != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .bouncyClickable(onClickLabel = if (showVideo) "回到动作词卡" else "观看动作示范") {
                        if (showVideo) {
                            runCatching { videoPlayer?.pause() }
                            showVideo = false
                            onReplay()
                        } else {
                            onPauseAudioForVideo()
                            val vp = videoPlayer ?: runCatching {
                                ExoPlayer.Builder(context.applicationContext)
                                    .setHandleAudioBecomingNoisy(true)
                                    .build().apply {
                                        setAudioAttributes(
                                            AudioAttributes.Builder()
                                                .setUsage(C.USAGE_MEDIA)
                                                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                                                .build(),
                                            true
                                        )
                                        setMediaItem(
                                            buildClassroomMediaItem(item.videoUri!!, item.videoStartMs, item.videoEndMs)
                                        )
                                        repeatMode = Player.REPEAT_MODE_ONE
                                        prepare()
                                    }
                            }.getOrNull()?.also {
                                videoPlayer = it
                                onVideoPlayerChanged(it)
                            }
                            if (vp != null) {
                                vp.seekTo(0L)
                                vp.playWhenReady = true
                                showVideo = true
                            }
                        }
                    }
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (showVideo) CraftedPalette.ButterTape else CraftedPalette.SkyPaper.copy(alpha = 0.65f))
                    .border(1.2.dp, PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = "动作示范视频",
                        tint = PictureBookUiConstants.TEXT_COLOR,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (showVideo) "关闭示范 · 回到词卡" else "点击看真人动作示范（解放双手跟做）",
                        fontFamily = PearlDisplayFont,
                        fontSize = 15.sp,
                        color = PictureBookUiConstants.TEXT_COLOR
                    )
                }
            }
        }

        if (duration > 0L) {
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (currentPos.toFloat() / duration.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = PictureBookUiConstants.PRIMARY_COLOR,
                trackColor = PictureBookUiConstants.SECONDARY_COLOR.copy(alpha = 0.3f)
            )
        }
    }
}
