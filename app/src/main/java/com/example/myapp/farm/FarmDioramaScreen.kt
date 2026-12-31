package com.example.myapp.farm

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.myapp.activity.ActivityAssetRepository
import com.example.myapp.activity.PauseReason
import com.example.myapp.activity.VoiceManifest
import com.example.myapp.media.service.MediaPlayerService
import com.example.myapp.profile.ChildProfile
import com.example.myapp.profile.ChildProfileStore
import com.example.myapp.ui.components.ButtonSize
import com.example.myapp.ui.components.ConfettiOverlay
import com.example.myapp.ui.components.PictureBookButton
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.components.SoundEffectManager
import com.example.myapp.ui.components.WashiTapeBadge
import com.example.myapp.ui.components.bouncyClickable
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * 珍果粒 · 《耀西的手工世界》快乐农场分层纸偶剧场（R4 迭代一完整落地）：
 * 包含 4 个无缝切换的可玩农场活动（共享同一组 280KB WebP 分层纸偶贴图）：
 * 1. 小鸭子藏在哪儿（无歌主路径 A1-A5：躲草丛 → 探头初识 → 英语找鸭 → 摇摆走 → 游回池塘）
 * 2. 小猪躲猫猫（同剧场换主角）
 * 3. 农场开饭 · 分小碗（G02 一一对应认知：2 动物 + 3 空木碗，点或拖自动飞过去，无阿拉伯数字标签）
 * 4. 宝宝当小老师（B 可选自由互动板，常驻「玩好啦 ✓」零死锁）
 */
@Composable
fun FarmDioramaScreen(
    initialCourseId: FarmCourseId = FarmCourseId.DUCK_HIDE_SEEK,
    profile: ChildProfile,
    profileStore: ChildProfileStore,
    assetRepository: ActivityAssetRepository,
    mediaPlayerService: MediaPlayerService,
    isEyeRestPaused: Boolean,
    onOpenFullFarmSong: () -> Unit,
    onBackToHome: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    val controller = remember { FarmSessionController() }
    var state by remember { mutableStateOf(controller.startCourse(initialCourseId, targetOnLeft = Random.nextBoolean())) }
    var currentSessionKey by remember { mutableStateOf("farm_${UUID.randomUUID().toString().take(8)}") }
    var voiceManifest by remember { mutableStateOf<VoiceManifest?>(null) }

    var leafBurstLeft by remember { mutableIntStateOf(0) }
    var leafBurstRight by remember { mutableIntStateOf(0) }
    var pondRippleCount by remember { mutableIntStateOf(0) }
    var animalBounceCount by remember { mutableIntStateOf(0) }
    var showEarlyExitConfirm by remember { mutableStateOf(false) }
    var showSongHintBanner by remember { mutableStateOf<String?>(null) }

    val bgMeadow = remember(context) { FarmSpriteLoader.load(context, "farm_bg_meadow") }
    val bushSprite = remember(context) { FarmSpriteLoader.load(context, "prop_bush_front") }
    val duckIdle = remember(context) { FarmSpriteLoader.load(context, "char_duck_idle") }
    val duckHappy = remember(context) { FarmSpriteLoader.load(context, "char_duck_happy") }
    val pigIdle = remember(context) { FarmSpriteLoader.load(context, "char_pig_idle") }
    val pigHappy = remember(context) { FarmSpriteLoader.load(context, "char_pig_happy") }
    val bowlSprite = remember(context) { FarmSpriteLoader.load(context, "prop_wood_bowl") }
    val pondSprite = remember(context) { FarmSpriteLoader.load(context, "prop_pond") }

    LaunchedEffect(Unit) {
        voiceManifest = runCatching { assetRepository.loadVoiceManifest() }.getOrNull()
    }

    // 单轨主音频播放器 + 互动小口令播放器
    val promptPlayer = remember(context) {
        ExoPlayer.Builder(context.applicationContext)
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
                repeatMode = Player.REPEAT_MODE_OFF
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                        .build(),
                    true
                )
            }
    }
    val cuePlayer = remember(context) {
        ExoPlayer.Builder(context.applicationContext)
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
                repeatMode = Player.REPEAT_MODE_OFF
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                        .build(),
                    true
                )
            }
    }

    var followUpQueuedForToken by remember { mutableStateOf<Long?>(null) }

    DisposableEffect(promptPlayer, cuePlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    val cur = controller.state
                    val step = cur.currentStep
                    if (step?.followUpVoiceId != null && followUpQueuedForToken != cur.activeToken) {
                        val nextPath = voiceManifest?.find(step.followUpVoiceId)?.assetPath
                        if (!nextPath.isNullOrBlank()) {
                            followUpQueuedForToken = cur.activeToken
                            runCatching {
                                promptPlayer.stop()
                                promptPlayer.setMediaItem(MediaItem.fromUri("asset:///$nextPath"))
                                promptPlayer.prepare()
                                promptPlayer.playWhenReady = true
                            }.onFailure {
                                state = controller.onPromptEnded(cur.activeToken)
                            }
                            return
                        }
                    }
                    state = controller.onPromptEnded(cur.activeToken)
                }
            }
        }
        promptPlayer.addListener(listener)
        onDispose {
            promptPlayer.removeListener(listener)
            promptPlayer.release()
            cuePlayer.release()
        }
    }

    fun playCue(voiceId: String, sfxKey: String? = null) {
        val path = sfxKey?.let { assetRepository.findOptionalSfxAsset(it) }
            ?: voiceManifest?.find(voiceId)?.assetPath
            ?: return
        runCatching {
            cuePlayer.stop()
            cuePlayer.setMediaItem(MediaItem.fromUri("asset:///$path"))
            cuePlayer.prepare()
            cuePlayer.playWhenReady = true
        }
    }

    fun launchCourse(courseId: FarmCourseId, isReplay: Boolean = false) {
        promptPlayer.pause()
        cuePlayer.pause()
        followUpQueuedForToken = null
        showSongHintBanner = null
        currentSessionKey = "farm_${UUID.randomUUID().toString().take(8)}"
        state = controller.startCourse(courseId, isReplay = isReplay, targetOnLeft = Random.nextBoolean())
    }

    // 切后台与进入常亮
    DisposableEffect(Unit) {
        mediaPlayerService.pause()
        val activity = context as? android.app.Activity
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            promptPlayer.pause()
            cuePlayer.pause()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                promptPlayer.pause()
                cuePlayer.pause()
                state = controller.pause(PauseReason.BACKGROUND)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isEyeRestPaused) {
        if (isEyeRestPaused) {
            promptPlayer.pause()
            cuePlayer.pause()
            state = controller.pause(PauseReason.EYE_REST)
        } else if (PauseReason.EYE_REST in controller.state.activePauseReasons) {
            state = controller.releasePause(PauseReason.EYE_REST)
        }
    }

    // 驱动当前步骤语音播报（严格基于 activeToken）
    LaunchedEffect(state.activeToken, state.isPlayingPrompt, state.isPaused, state.isCompleted, voiceManifest) {
        val step = state.currentStep
        if (!state.isPlayingPrompt || state.isPaused || state.isCompleted || step == null) {
            if (state.isPaused || state.isCompleted) promptPlayer.pause()
            return@LaunchedEffect
        }
        val manifest = voiceManifest ?: return@LaunchedEffect
        val path = manifest.find(step.voiceId)?.assetPath
        if (path.isNullOrBlank()) {
            state = controller.onPromptEnded(state.activeToken)
            return@LaunchedEffect
        }
        if (step.mode == FarmStageMode.POND_HOME) {
            pondRippleCount++
        }
        runCatching {
            promptPlayer.stop()
            promptPlayer.setMediaItem(MediaItem.fromUri("asset:///$path"))
            promptPlayer.prepare()
            promptPlayer.playWhenReady = true
        }.onFailure {
            state = controller.onPromptEnded(state.activeToken)
        }
    }

    // 等待倒计时
    LaunchedEffect(state.activeToken, state.waitingTotalMs, state.isPaused, state.isPlayingPrompt) {
        while (!controller.state.isPaused && !controller.state.isCompleted && !controller.state.isPlayingPrompt && controller.state.waitingTotalMs > 0L) {
            delay(150L)
            val prevReveal = controller.state.revealState
            state = controller.tickWait(150L)
            if (prevReveal == "HIDDEN" && state.revealState == "TIMEOUT_REVEAL") {
                SoundEffectManager.playSparkle(context, 2)
                playCue("farm_a3_timeout_zh")
                delay(2800L)
                state = controller.advanceToNextStep()
            }
        }
    }

    // 只有真正落盘 commit() 成功后，才置 SAVED 并播放 +2 星欢呼（绝不虚报到账！）
    LaunchedEffect(state.isCompleted, state.settlementStatus) {
        if (state.isCompleted && state.settlementStatus == "SAVING" && !state.earlyExit) {
            val saved = profileStore.recordPilotCompletion(
                starsAwarded = 2,
                stickerId = state.courseId.badgeId,
                dateIso = ChildProfileStore.todayIso(),
                rewardKey = "pilot_farm_${currentSessionKey}"
            )
            state = controller.markSettlementResult(saved)
            if (saved) {
                SoundEffectManager.playCelebrate(context)
            }
        }
    }

    BackHandler {
        if (state.isCompleted) {
            onBackToHome()
        } else {
            promptPlayer.pause()
            cuePlayer.pause()
            state = controller.pause(PauseReason.USER_PAUSE)
        }
    }

    val infinite = rememberInfiniteTransition(label = "dioramaMotion")
    val swayDeg by infinite.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(tween(900, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "bushSway"
    )
    val waddleDeg by infinite.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(tween(420, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "waddle"
    )
    val walkOffsetX by infinite.animateFloat(
        initialValue = -42f,
        targetValue = 42f,
        animationSpec = infiniteRepeatable(tween(1700, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "walkX"
    )
    val bouncePop by animateFloatAsState(
        targetValue = if (animalBounceCount % 2 == 1) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "animalPop"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // 第 1 层：全屏手工毛毡草坡背景（复用所有农场课程）
        if (bgMeadow != null) {
            Image(
                bitmap = bgMeadow,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(CraftedPalette.MintFelt))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 顶栏（极简：返回/暂停 + 当前活动贴纸 + 进度）
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        if (state.isCompleted) {
                            onBackToHome()
                        } else {
                            promptPlayer.pause()
                            cuePlayer.pause()
                            state = controller.pause(PauseReason.USER_PAUSE)
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "暂停并返回",
                        tint = PictureBookUiConstants.TEXT_COLOR
                    )
                }

                WashiTapeBadge(
                    text = "${state.courseId.emoji} ${state.courseId.title}",
                    tapeColor = CraftedPalette.ButterTape
                )

                IconButton(
                    onClick = {
                        promptPlayer.pause()
                        cuePlayer.pause()
                        if (state.isPaused) {
                            state = controller.resume()
                        } else {
                            state = controller.pause(PauseReason.USER_PAUSE)
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (state.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = if (state.isPaused) "继续" else "暂停",
                        tint = PictureBookUiConstants.TEXT_COLOR
                    )
                }
            }

            if (!state.isCompleted) {
                LinearProgressIndicator(
                    progress = { state.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp)
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = CraftedPalette.TerracottaHero,
                    trackColor = CraftedPalette.PaperSheetWarm.copy(alpha = 0.72f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (state.isCompleted) {
                // 安静、不自动跳走的结算与续玩台（仅在 commit 确认后显示 +2 星与撒花！）
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .shadow(8.dp, RoundedCornerShape(28.dp))
                            .clip(RoundedCornerShape(28.dp))
                            .background(CraftedPalette.PaperSheetWarm.copy(alpha = 0.96f))
                            .border(2.dp, CraftedPalette.UmberShadow.copy(alpha = 0.22f), RoundedCornerShape(28.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val heroImg = when {
                            state.courseId == FarmCourseId.PIG_HIDE_SEEK -> pigHappy ?: pigIdle
                            else -> duckHappy ?: duckIdle
                        }
                        heroImg?.let {
                            Image(
                                bitmap = it,
                                contentDescription = null,
                                modifier = Modifier.size(116.dp)
                            )
                        }

                        Text(
                            text = when {
                                state.earlyExit -> "今天先玩到这里啦，真棒！"
                                state.settlementStatus == "FAILED" -> "还没保存到手机，请点重试"
                                else -> "${profile.babyNickname}太棒啦！"
                            },
                            fontFamily = PearlDisplayFont,
                            fontSize = 24.sp,
                            color = if (state.settlementStatus == "FAILED") CraftedPalette.InkErrorBerry else PictureBookUiConstants.TEXT_COLOR,
                            textAlign = TextAlign.Center
                        )

                        if (!state.earlyExit && state.settlementStatus == "SAVED") {
                            Box(
                                modifier = Modifier
                                    .bouncyClickable(onClickLabel = "领奖") { SoundEffectManager.playCorrectChime(context) }
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(CraftedPalette.ButterTape)
                                    .border(1.8.dp, CraftedPalette.TerracottaHero.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                                    .padding(horizontal = 18.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "⭐ +2 颗星星 · ${state.courseId.badgeTitle}",
                                    fontFamily = PearlDisplayFont,
                                    fontSize = 15.sp,
                                    color = PictureBookUiConstants.TEXT_COLOR
                                )
                            }
                        } else if (state.settlementStatus == "FAILED") {
                            PictureBookButton(
                                text = "重试保存",
                                bgColor = CraftedPalette.TerracottaHero,
                                size = ButtonSize.SMALL,
                                onClick = {
                                    val saved = profileStore.recordPilotCompletion(
                                        starsAwarded = 2,
                                        stickerId = state.courseId.badgeId,
                                        dateIso = ChildProfileStore.todayIso(),
                                        rewardKey = "pilot_farm_${currentSessionKey}"
                                    )
                                    state = controller.markSettlementResult(saved)
                                    if (saved) SoundEffectManager.playCelebrate(context)
                                }
                            )
                        }

                        // 续玩选择（全部留在本剧场，不强制退出、不自动跳走）
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniFarmChip("🌟 小老师", CraftedPalette.PeachPaper, Modifier.weight(1f)) {
                                launchCourse(FarmCourseId.TEACHER_BOARD)
                            }
                            MiniFarmChip("🥣 分小碗", CraftedPalette.MintFelt, Modifier.weight(1f)) {
                                launchCourse(FarmCourseId.BOWL_SHARE)
                            }
                            MiniFarmChip("🐷 找小猪", CraftedPalette.SkyPaper, Modifier.weight(1f)) {
                                launchCourse(FarmCourseId.PIG_HIDE_SEEK)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PictureBookButton(
                                text = "🎵 听农场儿歌",
                                bgColor = CraftedPalette.SkyPaper,
                                size = ButtonSize.SMALL,
                                onClick = onOpenFullFarmSong,
                                modifier = Modifier.weight(1f)
                            )
                            PictureBookButton(
                                text = "回到首页",
                                bgColor = PictureBookUiConstants.HERO_COLOR,
                                size = ButtonSize.SMALL,
                                onClick = onBackToHome,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // 可选家长轻记录（显式标记 sameSessionDemoShown，不混入延迟独立分母）
                        if (!state.earlyExit && (state.courseId == FarmCourseId.DUCK_HIDE_SEEK || state.courseId == FarmCourseId.PIG_HIDE_SEEK || state.courseId == FarmCourseId.BOWL_SHARE)) {
                            Text(
                                text = if (state.courseId == FarmCourseId.BOWL_SHARE) "家长可选记录：每只朋友分到一个碗了吗？"
                                else "家长可选记录：刚才听到英语找到它了吗？",
                                fontFamily = PearlBodyFont,
                                fontSize = 12.sp,
                                color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    FarmOutcome.INDEPENDENT to "自己找到",
                                    FarmOutcome.PROMPTED to "提示后找到",
                                    FarmOutcome.NOT_OBSERVED to "没看清"
                                ).forEach { (out, label) ->
                                    val selected = state.lastObservation?.outcome == out
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .bouncyClickable(onClickLabel = label) {
                                                state = controller.recordObservation(out)
                                            }
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) CraftedPalette.MintFelt else CraftedPalette.CardboardBase.copy(alpha = 0.7f))
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontFamily = if (selected) PearlDisplayFont else PearlBodyFont,
                                            fontSize = 12.sp,
                                            color = PictureBookUiConstants.TEXT_COLOR
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!state.earlyExit && state.settlementStatus == "SAVED") {
                        ConfettiOverlay(modifier = Modifier.fillMaxSize())
                    }
                }
            } else {
                val step = state.currentStep!!
                val isPig = step.targetAnimal == "pig"
                val idleSprite = if (isPig) pigIdle else duckIdle
                val happySprite = (if (isPig) pigHappy else duckHappy) ?: idleSprite

                // 顶部标题贴纸
                Text(
                    text = step.displayTitle,
                    fontFamily = PearlDisplayFont,
                    fontSize = 26.sp,
                    color = PictureBookUiConstants.TEXT_COLOR,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(CraftedPalette.PaperSheetWarm.copy(alpha = 0.85f))
                        .padding(horizontal = 18.dp, vertical = 5.dp)
                )

                // 中央纸偶剧场主舞台
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (step.mode) {
                        FarmStageMode.OPEN_HIDE -> {
                            // A1: 一丛晃动的毛毡草丛，动物偷偷藏在背后
                            Box(
                                modifier = Modifier
                                    .size(260.dp)
                                    .bouncyClickable(onClickLabel = "晃一晃草丛") {
                                        leafBurstLeft++
                                        SoundEffectManager.playFlip(context)
                                    },
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                idleSprite?.let {
                                    Image(
                                        bitmap = it,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(140.dp)
                                            .offset(y = (-52).dp)
                                            .graphicsLayer { rotationZ = swayDeg * 0.6f }
                                    )
                                }
                                bushSprite?.let {
                                    Image(
                                        bitmap = it,
                                        contentDescription = "晃动草丛",
                                        modifier = Modifier
                                            .fillMaxWidth(0.95f)
                                            .graphicsLayer { rotationZ = swayDeg }
                                    )
                                }
                                LeafPuffOverlay(trigger = leafBurstLeft, modifier = Modifier.matchParentSize())
                            }
                        }

                        FarmStageMode.INTRO_MEET -> {
                            // A2: 动物从草丛弹性探出头！点一下切换开心脸 + 喊英语词
                            val peekOffset by animateFloatAsState(
                                targetValue = if (animalBounceCount % 2 == 1) -148f else -112f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                                label = "peekY"
                            )
                            Box(
                                modifier = Modifier.size(280.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                val shown = if (animalBounceCount > 0) happySprite else idleSprite
                                shown?.let {
                                    Image(
                                        bitmap = it,
                                        contentDescription = step.displayTitle,
                                        modifier = Modifier
                                            .size(175.dp)
                                            .graphicsLayer {
                                                translationY = peekOffset
                                                scaleX = bouncePop
                                                scaleY = bouncePop
                                            }
                                            .bouncyClickable(onClickLabel = step.displayTitle) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                animalBounceCount++
                                                leafBurstLeft++
                                                SoundEffectManager.playSparkle(context, 2)
                                                playCue(
                                                    voiceId = if (isPig) "c_016_pig_en_cue" else "c_016_duck_en_cue",
                                                    sfxKey = step.targetAnimal
                                                )
                                            }
                                    )
                                }
                                bushSprite?.let {
                                    Image(
                                        bitmap = it,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .fillMaxWidth(0.90f)
                                            .graphicsLayer { rotationZ = swayDeg * 0.45f }
                                    )
                                }
                                LeafPuffOverlay(trigger = leafBurstLeft, modifier = Modifier.matchParentSize())
                            }
                        }

                        FarmStageMode.FIND_IN_BUSH -> {
                            // A3: 两丛一模一样的草丛（位置每次随机，语音完前不暗示答案！）
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                listOf(true, false).forEach { isLeft ->
                                    val isTarget = isLeft == state.targetOnLeft
                                    val animalImg = when {
                                        isTarget && (state.revealState == "FOUND" || state.revealState == "TIMEOUT_REVEAL") -> happySprite
                                        !isTarget && state.revealState == "WRONG_POP" -> if (isPig) duckIdle else pigIdle
                                        else -> null
                                    }
                                    val bushSway = if (!state.isPlayingPrompt && isTarget && state.revealState == "TIMEOUT_REVEAL") {
                                        swayDeg * 1.6f
                                    } else {
                                        swayDeg * 0.4f
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(168.dp)
                                            .bouncyClickable(onClickLabel = if (isLeft) "左边草丛" else "右边草丛") {
                                                val res = controller.onBushTapped(isLeft)
                                                state = controller.state
                                                if (isLeft) leafBurstLeft++ else leafBurstRight++
                                                when (res) {
                                                    "EARLY_TAP" -> {
                                                        SoundEffectManager.playFlip(context)
                                                        showSongHintBanner = "先听完英语再找哦～"
                                                    }
                                                    "CORRECT" -> {
                                                        showSongHintBanner = "🎉 找到啦！${if (isPig) "Pig!" else "Duck!"}"
                                                        SoundEffectManager.playCorrectChime(context)
                                                        playCue(
                                                            voiceId = if (isPig) "c_016_pig_en_cue" else "c_016_duck_en_cue",
                                                            sfxKey = step.targetAnimal
                                                        )
                                                    }
                                                    "WRONG" -> {
                                                        showSongHintBanner = "咦，这边躲的是另一位朋友～再找找！"
                                                        SoundEffectManager.playWrongSoft(context)
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        animalImg?.let {
                                            Image(
                                                bitmap = it,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(124.dp)
                                                    .offset(y = (-68).dp)
                                                    .graphicsLayer {
                                                        scaleX = if (isTarget && state.revealState == "FOUND") 1.12f else 1f
                                                        scaleY = if (isTarget && state.revealState == "FOUND") 1.12f else 1f
                                                    }
                                            )
                                        }
                                        bushSprite?.let {
                                            Image(
                                                bitmap = it,
                                                contentDescription = "小草丛",
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .graphicsLayer { rotationZ = bushSway }
                                            )
                                        }
                                        LeafPuffOverlay(
                                            trigger = if (isLeft) leafBurstLeft else leafBurstRight,
                                            modifier = Modifier.matchParentSize()
                                        )
                                    }
                                }
                            }
                        }

                        FarmStageMode.WADDLE_WALK -> {
                            // A4: 摇摆走路动效（摆锤 + 碎步位移）
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                (happySprite ?: idleSprite)?.let {
                                    Image(
                                        bitmap = it,
                                        contentDescription = step.displayTitle,
                                        modifier = Modifier
                                            .size(210.dp)
                                            .graphicsLayer {
                                                translationX = walkOffsetX
                                                rotationZ = waddleDeg
                                                scaleX = bouncePop
                                                scaleY = bouncePop
                                            }
                                            .bouncyClickable(onClickLabel = "一起摇摆走") {
                                                animalBounceCount++
                                                SoundEffectManager.playSparkle(context, 3)
                                                playCue(
                                                    voiceId = if (isPig) "c_016_pig_en_cue" else "c_016_duck_en_cue",
                                                    sfxKey = step.targetAnimal
                                                )
                                            }
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .width(120.dp)
                                        .height(14.dp)
                                        .graphicsLayer { translationX = walkOffsetX * 0.9f }
                                        .clip(RoundedCornerShape(50))
                                        .background(CraftedPalette.UmberShadow.copy(alpha = 0.22f))
                                )
                            }
                        }

                        FarmStageMode.POND_HOME -> {
                            // A5: 扑通游回蓝蓝的小池塘（纸片水波纹荡开！）
                            Box(
                                modifier = Modifier
                                    .size(300.dp)
                                    .bouncyClickable(onClickLabel = "扑通玩水") {
                                        pondRippleCount++
                                        SoundEffectManager.playSparkle(context, 2)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                pondSprite?.let {
                                    Image(
                                        bitmap = it,
                                        contentDescription = "小池塘",
                                        modifier = Modifier
                                            .width(260.dp)
                                            .offset(y = 58.dp)
                                    )
                                }
                                PondRippleOverlay(trigger = pondRippleCount, modifier = Modifier.matchParentSize())
                                happySprite?.let {
                                    Image(
                                        bitmap = it,
                                        contentDescription = "开心的小动物",
                                        modifier = Modifier
                                            .size(156.dp)
                                            .offset(y = (-8).dp)
                                            .graphicsLayer { rotationZ = waddleDeg * 0.5f }
                                    )
                                }
                            }
                        }

                        FarmStageMode.BOWL_SHARE -> {
                            // G02: 两只朋友 + 三个空木碗（点一下或拖拽飞入！无阿拉伯数字 2/3 标签）
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    BowlAnimalSlot(
                                        sprite = if (state.duckHasBowl) duckHappy ?: duckIdle else duckIdle,
                                        bowlSprite = bowlSprite,
                                        hasBowl = state.duckHasBowl,
                                        onClick = {
                                            val done = controller.assignBowlTo("duck")
                                            state = controller.state
                                            SoundEffectManager.playCorrectChime(context)
                                            if (done) state = controller.advanceToNextStep()
                                        }
                                    )
                                    BowlAnimalSlot(
                                        sprite = if (state.pigHasBowl) pigHappy ?: pigIdle else pigIdle,
                                        bowlSprite = bowlSprite,
                                        hasBowl = state.pigHasBowl,
                                        onClick = {
                                            val done = controller.assignBowlTo("pig")
                                            state = controller.state
                                            SoundEffectManager.playCorrectChime(context)
                                            if (done) state = controller.advanceToNextStep()
                                        }
                                    )
                                }

                                // 底部 3 个空木碗（点任一个自动飞给下一只没碗的朋友，最后一个明显空置！）
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    repeat(3) { idx ->
                                        val isLeftover = idx == 2 && state.duckHasBowl && state.pigHasBowl
                                        val isGiven = idx < state.assignedBowlCount
                                        var dragX by remember { mutableStateOf(0f) }
                                        var dragY by remember { mutableStateOf(0f) }
                                        Box(
                                            modifier = Modifier
                                                .size(90.dp)
                                                .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
                                                .then(
                                                    if (!isGiven) {
                                                        Modifier
                                                            .pointerInput(state.duckHasBowl, state.pigHasBowl) {
                                                                detectDragGestures(
                                                                    onDragEnd = {
                                                                        if (dragY < -60f) {
                                                                            val target = if (!state.duckHasBowl) "duck" else "pig"
                                                                            val done = controller.assignBowlTo(target)
                                                                            state = controller.state
                                                                            SoundEffectManager.playCorrectChime(context)
                                                                            if (done) state = controller.advanceToNextStep()
                                                                        }
                                                                        dragX = 0f
                                                                        dragY = 0f
                                                                    },
                                                                    onDragCancel = { dragX = 0f; dragY = 0f },
                                                                    onDrag = { change, amount ->
                                                                        change.consume()
                                                                        dragX += amount.x
                                                                        dragY += amount.y
                                                                    }
                                                                )
                                                            }
                                                            .bouncyClickable(onClickLabel = "分一个小碗") {
                                                                val target = if (!state.duckHasBowl) "duck" else "pig"
                                                                val done = controller.assignBowlTo(target)
                                                                state = controller.state
                                                                SoundEffectManager.playCorrectChime(context)
                                                                if (done) state = controller.advanceToNextStep()
                                                            }
                                                    } else Modifier
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!isGiven) {
                                                bowlSprite?.let {
                                                    Image(
                                                        bitmap = it,
                                                        contentDescription = if (isLeftover) "多出来的空碗" else "空木碗",
                                                        modifier = Modifier.size(82.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        FarmStageMode.TEACHER_BOARD -> {
                            // B: 宝宝当农场小老师（自由点动物出声摇摆 + 常驻「玩好啦 ✓」）
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    TeacherAnimalCard(
                                        sprite = duckHappy ?: duckIdle,
                                        label = "Duck!",
                                        bg = CraftedPalette.ButterTape,
                                        onClick = {
                                            animalBounceCount++
                                            showSongHintBanner = "🦆 小老师喊：Duck! 大人学鸭子走～"
                                            SoundEffectManager.playSparkle(context, 3)
                                            playCue("c_016_duck_en_cue", "duck")
                                        }
                                    )
                                    TeacherAnimalCard(
                                        sprite = pigHappy ?: pigIdle,
                                        label = "Pig!",
                                        bg = CraftedPalette.PeachPaper,
                                        onClick = {
                                            animalBounceCount++
                                            showSongHintBanner = "🐷 小老师喊：Pig! 大人学小猪扭一扭～"
                                            SoundEffectManager.playSparkle(context, 2)
                                            playCue("c_016_pig_en_cue", "pig")
                                        }
                                    )
                                }
                                PictureBookButton(
                                    text = "玩好啦，下一步 ✓",
                                    bgColor = CraftedPalette.MintFelt,
                                    size = ButtonSize.SMALL,
                                    onClick = {
                                        promptPlayer.pause()
                                        cuePlayer.pause()
                                        state = controller.advanceToNextStep()
                                    }
                                )
                            }
                        }
                    }
                }

                // 底部：醒目老人陪玩提示 + 互动轻反馈 + 独立倒计时（绝不遮挡！）+ 快捷操作
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 620.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!showSongHintBanner.isNullOrBlank()) {
                        WashiTapeBadge(text = showSongHintBanner!!, tapeColor = CraftedPalette.MintFelt)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CraftedPalette.ButterTape.copy(alpha = 0.88f))
                            .border(1.dp, CraftedPalette.UmberShadow.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "💡 大人这样带：${step.caregiverHint}",
                            fontFamily = PearlDisplayFont,
                            fontSize = 14.sp,
                            color = PictureBookUiConstants.TEXT_COLOR,
                            textAlign = TextAlign.Center
                        )
                    }
                    if (!state.isPlayingPrompt && state.waitingTotalMs >= 2000L) {
                        LinearProgressIndicator(
                            progress = { (state.waitingRemainingMs.toFloat() / state.waitingTotalMs.coerceAtLeast(1L)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = CraftedPalette.InkSuccessForest,
                            trackColor = CraftedPalette.PaperSheetWarm.copy(alpha = 0.8f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = {
                            followUpQueuedForToken = null
                            showSongHintBanner = null
                            state = controller.startCourse(state.courseId, isReplay = true, targetOnLeft = Random.nextBoolean())
                        }) {
                            Icon(Icons.Default.Replay, contentDescription = "重玩", tint = PictureBookUiConstants.TEXT_COLOR)
                            Text(" 重玩", fontFamily = PearlBodyFont, color = PictureBookUiConstants.TEXT_COLOR)
                        }
                        TextButton(onClick = onOpenFullFarmSong) {
                            Icon(Icons.Default.MusicNote, contentDescription = "听农场儿歌", tint = PictureBookUiConstants.TEXT_COLOR)
                            Text(" 听整首儿歌", fontFamily = PearlBodyFont, color = PictureBookUiConstants.TEXT_COLOR)
                        }
                        TextButton(onClick = { showEarlyExitConfirm = true }) {
                            Text("今天到这里", fontFamily = PearlDisplayFont, color = PictureBookUiConstants.ACCENT_TEXT_COLOR)
                        }
                    }
                }
            }
        }

        // 柔和暂停层（免数学题，老人 1 秒就能继续或今天到这里）
        if (state.isPaused && !isEyeRestPaused && !state.isCompleted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x993E3328)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(CraftedPalette.PaperSheetWarm)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("休息一下啦", fontFamily = PearlDisplayFont, fontSize = 22.sp, color = PictureBookUiConstants.TEXT_COLOR)
                    PictureBookButton(
                        text = "接着玩",
                        bgColor = PictureBookUiConstants.HERO_COLOR,
                        onClick = { state = controller.resume() },
                        modifier = Modifier.fillMaxWidth()
                    )
                    PictureBookButton(
                        text = "今天到这里",
                        bgColor = CraftedPalette.PeachPaper,
                        size = ButtonSize.SMALL,
                        onClick = { showEarlyExitConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showEarlyExitConfirm) {
        AlertDialog(
            onDismissRequest = { showEarlyExitConfirm = false },
            containerColor = CraftedPalette.PaperSheetWarm,
            title = { Text("今天先玩到这里吗？", fontFamily = PearlDisplayFont) },
            text = { Text("没关系，随时都可以回来接着玩小鸭子和小猪哦。", fontFamily = PearlBodyFont) },
            confirmButton = {
                TextButton(onClick = {
                    showEarlyExitConfirm = false
                    promptPlayer.pause()
                    cuePlayer.pause()
                    state = controller.exitEarly()
                }) {
                    Text("先结束", fontFamily = PearlDisplayFont, color = PictureBookUiConstants.ACCENT_TEXT_COLOR)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEarlyExitConfirm = false }) {
                    Text("再玩一会儿", fontFamily = PearlBodyFont, color = PictureBookUiConstants.TEXT_COLOR_SECONDARY)
                }
            }
        )
    }
}

@Composable
private fun BowlAnimalSlot(
    sprite: ImageBitmap?,
    bowlSprite: ImageBitmap?,
    hasBowl: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.bouncyClickable(onClickLabel = "给它一个碗", onClick = onClick)
    ) {
        sprite?.let {
            Image(bitmap = it, contentDescription = null, modifier = Modifier.size(132.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(width = 86.dp, height = 64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (hasBowl) Color.Transparent else CraftedPalette.PaperSheetWarm.copy(alpha = 0.55f))
                .border(
                    width = 1.5.dp,
                    color = if (hasBowl) Color.Transparent else CraftedPalette.StitchThread.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (hasBowl && bowlSprite != null) {
                Image(bitmap = bowlSprite, contentDescription = "已有碗", modifier = Modifier.size(72.dp))
            } else {
                Text("碗放这里", fontFamily = PearlBodyFont, fontSize = 11.sp, color = PictureBookUiConstants.TEXT_COLOR_SECONDARY)
            }
        }
    }
}

@Composable
private fun TeacherAnimalCard(
    sprite: ImageBitmap?,
    label: String,
    bg: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(148.dp)
            .shadow(6.dp, RoundedCornerShape(26.dp))
            .bouncyClickable(onClickLabel = label, onClick = onClick)
            .clip(RoundedCornerShape(26.dp))
            .background(bg.copy(alpha = 0.94f))
            .border(2.5.dp, CraftedPalette.PaperSheetWarm, RoundedCornerShape(26.dp))
            .padding(12.dp)
    ) {
        sprite?.let {
            Image(bitmap = it, contentDescription = label, modifier = Modifier.size(116.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "$label 👆",
            fontFamily = PearlDisplayFont,
            fontSize = 18.sp,
            color = PictureBookUiConstants.TEXT_COLOR
        )
    }
}

@Composable
private fun MiniFarmChip(
    text: String,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .bouncyClickable(onClickLabel = text, onClick = onClick)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.2.dp, CraftedPalette.UmberShadow.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = PearlDisplayFont,
            fontSize = 12.sp,
            color = PictureBookUiConstants.TEXT_COLOR,
            maxLines = 1
        )
    }
}
