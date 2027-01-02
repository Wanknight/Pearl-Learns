package com.example.myapp.activity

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.content.MediaAssetResolver
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.myapp.media.service.MediaPlayerService
import com.example.myapp.media.ui.TimedTextScroller
import com.example.myapp.media.utils.TimedText
import com.example.myapp.media.utils.TimedTextUtils
import com.example.myapp.profile.ChildProfile
import com.example.myapp.profile.ChildProfileStore
import com.example.myapp.runtime.ActionIllustrationType
import com.example.myapp.runtime.CommandVisualMeta
import com.example.myapp.runtime.OrigamiVocabIllustration
import com.example.myapp.runtime.TprIllustrationResolver
import com.example.myapp.runtime.Week1ActionIllustration
import com.example.myapp.ui.components.ButtonSize
import com.example.myapp.ui.components.ConfettiOverlay
import com.example.myapp.ui.components.ParentGateDialog
import com.example.myapp.ui.components.PearlMascotAvatar
import com.example.myapp.ui.components.PearlMood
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

/**
 * 珍果粒 1A-2 手工立体互动陪玩课堂（兼具“零点击自动推进”与“触屏互动乐趣”）：
 * 1. 整曲环节默认直接播放高清动画 MV 视频 + 下方实时双语滚动歌词（可一键切「护眼纯听」）；
 * 2. 动作示范与口令环节呈现可点击弹跳的彩色动态手工动作卡（点一下冒星星+音效+重读口令），并支持一键看真视频片段；
 * 3. 「宝宝当小老师」支持点击双动作手工卡直接喊出对应英语口令让大人模仿；
 * 4. 「听辨留白」兼顾无屏自动推进（4s 后自动过）与有屏互动点选（点对欢呼亮星、点错零惩罚）；
 * 5. 来电/切后台/护眼弹窗统一冻结音视频与等待并落盘跨重启断点。
 */
@Composable
fun ActivityPilotPlayerScreen(
    activityUnitId: String,
    isShort: Boolean,
    profile: ChildProfile,
    profileStore: ChildProfileStore,
    assetRepository: ActivityAssetRepository,
    sessionStore: ActivitySessionStore,
    mediaPlayerService: MediaPlayerService,
    isEyeRestPaused: Boolean,
    onBackToHome: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    val runner = remember { ActivityStepRunner() }
    val state by runner.state.collectAsState()

    var voiceManifest by remember { mutableStateOf<VoiceManifest?>(null) }
    var showParentGateForExit by remember { mutableStateOf(false) }
    var selectedObservation by rememberSaveable { mutableStateOf(ObservationLevel.UNKNOWN.name) }
    var settlementStatus by rememberSaveable { mutableStateOf("IDLE") } // IDLE | SAVED | FAILED
    var handoffPreview by remember { mutableStateOf<HandoffCard?>(null) }
    var currentStepStartWallMs by remember { mutableLongStateOf(0L) }
    var currentEventId by rememberSaveable { mutableStateOf("") }

    var isAudioPlaying by remember { mutableStateOf(false) }
    var isVideoPlaying by remember { mutableStateOf(false) }
    var mediaPositionMs by remember { mutableLongStateOf(0L) }
    var vttLyrics by remember { mutableStateOf<List<TimedText>>(emptyList()) }
    var loadedVttPath by remember { mutableStateOf<String?>(null) }
    var showVideoDemo by remember { mutableStateOf(false) }

    // 触屏互动即时正反馈状态（点动作卡 / 当小老师出题 / 听辨点选）
    var tapSparkleCount by remember { mutableIntStateOf(0) }
    var lastBurstKey by remember { mutableStateOf("") }
    var lastQuizOutcome by remember { mutableStateOf<String?>(null) } // null | "CORRECT" | "RETRY"
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    // 1. 初始化加载离线清单与断点恢复
    LaunchedEffect(activityUnitId, isShort) {
        val loaded = runCatching {
            val manifest = assetRepository.loadVoiceManifest()
            val spec = assetRepository.loadLessonSpec(activityUnitId)
            manifest to spec
        }
        if (loaded.isFailure) return@LaunchedEffect
        val (manifest, spec) = loaded.getOrThrow()
        voiceManifest = manifest

        val existingCheckpoint = sessionStore.readSnapshot().checkpoint
        if (existingCheckpoint != null &&
            existingCheckpoint.activityUnitId == spec.activityUnitId &&
            existingCheckpoint.contentVersion == spec.contentVersion &&
            existingCheckpoint.isShort == isShort
        ) {
            runner.restoreFromCheckpoint(existingCheckpoint, spec)
        } else {
            val sessionId = "act_${UUID.randomUUID()}"
            runner.start(sessionId = sessionId, lesson = spec, isShort = isShort)
        }
    }

    // 2. 主音频单轨播放器（不使用 CBR 估算寻址，默认 REPEAT_MODE_OFF）
    val player = remember(context) {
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

    // 3. 动画 MV / 动作示范视频播放器（与主音频互斥，绝不叠播）
    val videoPlayer = remember(context) {
        ExoPlayer.Builder(context.applicationContext)
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
                repeatMode = Player.REPEAT_MODE_OFF
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    true
                )
            }
    }

    // 4. 互动小口令播放器（供「宝宝当小老师」点卡发声用）
    val cueTapPlayer = remember(context) {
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

    DisposableEffect(player, videoPlayer, cueTapPlayer) {
        val audioListener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isAudioPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    isAudioPlaying = false
                    val snap = runner.state.value
                    val played = (System.currentTimeMillis() - currentStepStartWallMs).coerceAtLeast(0L)
                    runner.onMediaEnded(token = snap.activeStepToken, playedMs = played)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isAudioPlaying = false
                val snap = runner.state.value
                runner.onMediaError(
                    token = snap.activeStepToken,
                    message = "语音播放遇到问题（${error.errorCodeName}），可重试或安全退出"
                )
            }
        }
        val videoListener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isVideoPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && showVideoDemo) {
                    isVideoPlaying = false
                    val currentStep = runner.state.value.currentStep
                    val played = (System.currentTimeMillis() - currentStepStartWallMs).coerceAtLeast(0L)
                    showVideoDemo = false
                    if (currentStep?.stepType == ActivityStepType.SONG_PLAY) {
                        runner.onMediaEnded(token = runner.state.value.activeStepToken, playedMs = played)
                    } else {
                        runner.resume()
                    }
                }
            }
        }
        player.addListener(audioListener)
        videoPlayer.addListener(videoListener)
        onDispose {
            player.removeListener(audioListener)
            videoPlayer.removeListener(videoListener)
            player.release()
            videoPlayer.release()
            cueTapPlayer.release()
        }
    }

    // 5. 实时轮询播放进度，驱动整曲 .vtt 双语歌词高亮滚动（视频或音频均同步，并补偿切片偏移）
    LaunchedEffect(player, videoPlayer, isAudioPlaying, isVideoPlaying, showVideoDemo, state.currentStep?.stepId) {
        while (isAudioPlaying || isVideoPlaying) {
            val step = runner.state.value.currentStep
            mediaPositionMs = if (showVideoDemo) {
                val baseOffset = step?.videoStartMs ?: 0L
                baseOffset + videoPlayer.currentPosition.coerceAtLeast(0L)
            } else {
                val baseOffset = step?.mediaStartMs ?: 0L
                baseOffset + player.currentPosition.coerceAtLeast(0L)
            }
            delay(100L)
        }
    }

    // 6. 步骤切换：整曲环节若带视频默认直接播动画 MV；其他环节重置反馈与 .vtt
    val currentStep = state.currentStep
    LaunchedEffect(currentStep?.stepId) {
        feedbackBanner = null
        lastQuizOutcome = null
        lastBurstKey = ""
        mediaPositionMs = 0L
        cueTapPlayer.pause()

        val defaultVideoOn = currentStep?.stepType == ActivityStepType.SONG_PLAY &&
            !currentStep.videoAssetPath.isNullOrBlank() &&
            MediaAssetResolver.getInstance(context).existsAnywhere(currentStep.videoAssetPath)
        showVideoDemo = defaultVideoOn
        if (!defaultVideoOn) {
            videoPlayer.pause()
        }

        val vttPath = currentStep?.vttAssetPath
        if (vttPath.isNullOrBlank()) {
            loadedVttPath = null
            vttLyrics = emptyList()
        } else if (vttPath != loadedVttPath) {
            loadedVttPath = vttPath
            vttLyrics = TimedTextUtils.loadTimedText(context, "asset:///$vttPath")
        }
    }

    // 7. 进入课堂暂停小书架 + 屏幕常亮
    DisposableEffect(Unit) {
        mediaPlayerService.pause()
        val activity = context as? android.app.Activity
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            runner.toCheckpoint()?.let { sessionStore.saveCheckpoint(it) }
            player.pause()
            videoPlayer.pause()
            cueTapPlayer.pause()
        }
    }

    // 8. 切后台/来电冻结媒体与等待计时，并落盘跨重启断点
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                player.pause()
                videoPlayer.pause()
                cueTapPlayer.pause()
                runner.pause(PauseReason.BACKGROUND)
                runner.toCheckpoint()?.let { sessionStore.saveCheckpoint(it) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 9. 护眼休息弹窗接管：立即冻结全部音视频与等待；弹窗解除后仅移除阻断，等待家长显式继续
    LaunchedEffect(isEyeRestPaused) {
        if (isEyeRestPaused) {
            player.pause()
            videoPlayer.pause()
            cueTapPlayer.pause()
            runner.pause(PauseReason.EYE_REST)
            runner.toCheckpoint()?.let { sessionStore.saveCheckpoint(it) }
        } else {
            runner.releasePauseReason(PauseReason.EYE_REST)
        }
    }

    // 10. 统一驱动当前步骤的视频或主音频播放（严格互斥，零叠播）
    LaunchedEffect(state.phase, state.activeStepToken, showVideoDemo) {
        val step = state.currentStep
        if (state.phase != ActivityRunnerPhase.PLAYING_AUDIO || step == null) {
            player.pause()
            val keepManualDemoVideoPlaying = showVideoDemo &&
                step != null &&
                step.stepType != ActivityStepType.SONG_PLAY &&
                state.phase == ActivityRunnerPhase.PAUSED &&
                state.pauseReason == PauseReason.USER_PAUSE
            if (!keepManualDemoVideoPlaying && (state.phase == ActivityRunnerPhase.PAUSED || state.phase == ActivityRunnerPhase.COMPLETED)) {
                videoPlayer.pause()
            }
            return@LaunchedEffect
        }

        if (showVideoDemo && !step.videoAssetPath.isNullOrBlank()) {
            val resolver = MediaAssetResolver.getInstance(context)
            if (resolver.existsAnywhere(step.videoAssetPath)) {
                player.pause()
                val itemBuilder = MediaItem.Builder().setUri(resolver.resolvePlayableUri("asset:///${step.videoAssetPath}"))
                if (step.videoStartMs > 0L || step.videoEndMs != null) {
                    val clip = MediaItem.ClippingConfiguration.Builder().setStartPositionMs(step.videoStartMs)
                    if (step.videoEndMs != null) clip.setEndPositionMs(step.videoEndMs)
                    itemBuilder.setClippingConfiguration(clip.build())
                }
                currentStepStartWallMs = System.currentTimeMillis()
                runCatching {
                    videoPlayer.stop()
                    videoPlayer.setMediaItem(itemBuilder.build())
                    videoPlayer.prepare()
                    videoPlayer.playWhenReady = true
                }
                return@LaunchedEffect
            } else {
                showVideoDemo = false
                feedbackBanner = "示范视频未下载，可在「家长中心 → 音视频资源包管理」按需下载"
            }
        }

        videoPlayer.pause()
        val manifest = voiceManifest
        val assetPath = when {
            !step.voiceId.isNullOrBlank() -> manifest?.find(step.voiceId)?.assetPath
            !step.mediaAssetPath.isNullOrBlank() -> step.mediaAssetPath
            else -> null
        }
        val resolver = MediaAssetResolver.getInstance(context)
        if (assetPath.isNullOrBlank()) {
            runner.onMediaError(state.activeStepToken, "缺少语音素材（${step.voiceId ?: step.stepId}）")
            return@LaunchedEffect
        }
        if (!resolver.existsAnywhere(assetPath)) {
            runner.onMediaError(state.activeStepToken, "音视频资源尚未下载，请前往「家长中心 → 音视频资源包管理」下载")
            return@LaunchedEffect
        }
        val itemBuilder = MediaItem.Builder().setUri(resolver.resolvePlayableUri("asset:///$assetPath"))
        if (step.mediaStartMs > 0L || step.mediaEndMs != null) {
            val clip = MediaItem.ClippingConfiguration.Builder().setStartPositionMs(step.mediaStartMs)
            if (step.mediaEndMs != null) clip.setEndPositionMs(step.mediaEndMs)
            itemBuilder.setClippingConfiguration(clip.build())
        }
        currentStepStartWallMs = System.currentTimeMillis()
        runCatching {
            player.stop()
            player.setMediaItem(itemBuilder.build())
            player.prepare()
            player.playWhenReady = true
        }.onFailure { err ->
            runner.onMediaError(state.activeStepToken, err.message ?: "播放器启动失败")
        }
    }

    // 11. 静默等待倒计时（仅在 WAITING_RESPONSE 时推进）
    LaunchedEffect(state.phase, state.activeStepToken) {
        while (runner.state.value.phase == ActivityRunnerPhase.WAITING_RESPONSE) {
            delay(150L)
            runner.tickWait(150L)
        }
    }

    fun playInteractiveVoiceCue(
        voiceId: String,
        bannerText: String,
        sfxAssetPath: String? = null,
        burstKey: String = "",
        interruptMainAudioToWait: Boolean = false,
        playDefaultSparkle: Boolean = true
    ) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (playDefaultSparkle) {
            SoundEffectManager.playSparkle(context, ascendingStep = (tapSparkleCount % 3) + 1)
        }
        tapSparkleCount++
        lastBurstKey = burstKey
        feedbackBanner = bannerText
        // 核心防死锁：若宝宝在引导语播放期间抢先点击卡片，显式推进状态机进入 WAITING_RESPONSE，
        // 绝不再裸调 player.pause() 掐断 STATE_ENDED 回调造成永久卡死！
        if (interruptMainAudioToWait && runner.state.value.phase == ActivityRunnerPhase.PLAYING_AUDIO) {
            player.pause()
            runner.interruptMediaToWait(minWaitMs = 5500L)
        } else if (runner.state.value.phase == ActivityRunnerPhase.WAITING_RESPONSE) {
            runner.extendWait(minRemainingMs = 4500L)
        }
        val path = sfxAssetPath?.takeIf { it.isNotBlank() }
            ?: voiceManifest?.find(voiceId)?.assetPath
            ?: return
        runCatching {
            cueTapPlayer.stop()
            cueTapPlayer.setMediaItem(MediaItem.fromUri(MediaAssetResolver.getInstance(context).resolvePlayableUri("asset:///$path")))
            cueTapPlayer.prepare()
            cueTapPlayer.playWhenReady = true
        }
    }

    fun toggleVideoDemo(step: ActivityStepSpec) {
        val videoPath = step.videoAssetPath ?: return
        val resolver = MediaAssetResolver.getInstance(context)
        if (showVideoDemo) {
            videoPlayer.pause()
            showVideoDemo = false
            if (state.phase == ActivityRunnerPhase.PAUSED) {
                runner.resume()
            }
        } else {
            if (!resolver.existsAnywhere(videoPath)) {
                feedbackBanner = "示范视频未下载，可在「家长中心 → 音视频资源包管理」按需下载"
                return
            }
            player.pause()
            if (step.stepType != ActivityStepType.SONG_PLAY && state.phase != ActivityRunnerPhase.PAUSED) {
                runner.pause(PauseReason.USER_PAUSE)
            }
            val itemBuilder = MediaItem.Builder().setUri(resolver.resolvePlayableUri("asset:///$videoPath"))
            if (step.videoStartMs > 0L || step.videoEndMs != null) {
                val clip = MediaItem.ClippingConfiguration.Builder().setStartPositionMs(step.videoStartMs)
                if (step.videoEndMs != null) clip.setEndPositionMs(step.videoEndMs)
                itemBuilder.setClippingConfiguration(clip.build())
            }
            currentStepStartWallMs = System.currentTimeMillis()
            runCatching {
                videoPlayer.stop()
                videoPlayer.setMediaItem(itemBuilder.build())
                videoPlayer.prepare()
                videoPlayer.playWhenReady = true
                showVideoDemo = true
            }
        }
    }

    fun triggerSettlement(obs: ObservationLevel) {
        val lesson = state.lesson ?: return
        val eventId = currentEventId.ifBlank {
            "evt_${state.sessionId}".also { currentEventId = it }
        }
        val pending = PendingSettlement(
            sessionId = state.sessionId,
            eventId = eventId,
            rewardKey = null,
            subjectId = lesson.subjectId,
            activityUnitId = lesson.activityUnitId,
            contentVersion = lesson.contentVersion,
            studyDateIso = ChildProfileStore.todayIso(),
            lessonSeconds = (state.activeLessonMs / 1000L).toInt().coerceAtLeast(1),
            screenDemoSeconds = (state.screenDemoMs / 1000L).toInt().coerceAtLeast(0),
            observation = obs,
            interestTag = null,
            targetIds = lesson.targetIds,
            createdAtMs = System.currentTimeMillis()
        )
        sessionStore.enqueueSettlement(pending)
        val badgeId = assetRepository.badgeStickerIdForUnit(lesson.activityUnitId)
        val result = sessionStore.replayPendingSettlements(
            onRecordStudyDate = { dateIso ->
                profileStore.recordPilotCompletion(
                    starsAwarded = 2,
                    stickerId = badgeId,
                    dateIso = dateIso
                )
            }
        )
        if (result.failedCount > 0) {
            settlementStatus = "FAILED"
        } else {
            settlementStatus = "SAVED"
            handoffPreview = sessionStore.readSnapshot().handoffCards[lesson.key.canonicalKey]
        }
    }

    LaunchedEffect(state.phase) {
        if (state.phase == ActivityRunnerPhase.COMPLETED && settlementStatus == "IDLE") {
            SoundEffectManager.playCelebrate(context)
            triggerSettlement(ObservationLevel.UNKNOWN)
        }
    }

    BackHandler {
        if (state.phase == ActivityRunnerPhase.COMPLETED) {
            onBackToHome()
        } else if (profile.isKidLockEnabled) {
            player.pause()
            videoPlayer.pause()
            runner.pause(PauseReason.USER_PAUSE)
            showParentGateForExit = true
        } else {
            runner.toCheckpoint()?.let { sessionStore.saveCheckpoint(it) }
            onBackToHome()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 顶部栏
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        if (state.phase == ActivityRunnerPhase.COMPLETED || !profile.isKidLockEnabled) {
                            runner.toCheckpoint()?.let { sessionStore.saveCheckpoint(it) }
                            onBackToHome()
                        } else {
                            player.pause()
                            videoPlayer.pause()
                            runner.pause(PauseReason.USER_PAUSE)
                            showParentGateForExit = true
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回首页",
                        tint = PictureBookUiConstants.TEXT_COLOR
                    )
                }

                WashiTapeBadge(
                    text = if (isShort) "短课 · 约 ${state.lesson?.estimatedShortMinutes ?: 5} 分钟"
                    else "标准课 · 约 ${state.lesson?.estimatedStandardMinutes ?: 7} 分钟",
                    tapeColor = CraftedPalette.SkyPaper
                )

                Text(
                    text = if (state.totalSteps > 0) "${(state.currentStepIndex + 1).coerceAtMost(state.totalSteps)}/${state.totalSteps}" else "",
                    fontFamily = PearlDisplayFont,
                    fontSize = 15.sp,
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                )
            }

            LinearProgressIndicator(
                progress = { if (state.phase == ActivityRunnerPhase.COMPLETED) 1f else state.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = CraftedPalette.TerracottaHero,
                trackColor = CraftedPalette.ButterTape.copy(alpha = 0.45f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            when (state.phase) {
                ActivityRunnerPhase.COMPLETED -> {
                    val lesson = state.lesson
                    val badgeLabel = lesson?.let { assetRepository.badgeTitleForUnit(it.activityUnitId) } ?: "🌟 陪玩闪亮奖章"
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(26.dp))
                                .background(CraftedPalette.PaperSheetWarm)
                                .border(1.5.dp, CraftedPalette.UmberShadow.copy(alpha = 0.22f), RoundedCornerShape(26.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            PearlMascotAvatar(mood = PearlMood.CHEER, size = 124.dp)
                            Text(
                                text = "${profile.babyNickname}太棒啦！",
                                fontFamily = PearlDisplayFont,
                                fontSize = 27.sp,
                                color = PictureBookUiConstants.TEXT_COLOR
                            )

                            // 孩子专属可见奖励（+2 小星星 + 歌曲小奖章，点一下冒音效！）
                            Box(
                                modifier = Modifier
                                    .bouncyClickable(onClickLabel = badgeLabel) {
                                        SoundEffectManager.playCorrectChime(context)
                                    }
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(CraftedPalette.ButterTape)
                                    .border(2.dp, CraftedPalette.TerracottaHero.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "⭐ +2 颗闪亮星星",
                                        fontFamily = PearlDisplayFont,
                                        fontSize = 20.sp,
                                        color = PictureBookUiConstants.TEXT_COLOR
                                    )
                                    Text(
                                        text = "解锁 $badgeLabel",
                                        fontFamily = PearlBodyFont,
                                        fontSize = 13.sp,
                                        color = PictureBookUiConstants.ACCENT_TEXT_COLOR
                                    )
                                }
                            }

                            if (settlementStatus == "FAILED") {
                                Text(
                                    text = "保存尚未完成，请点下方重试（不会重复记奖）。",
                                    fontFamily = PearlBodyFont,
                                    fontSize = 13.sp,
                                    color = CraftedPalette.InkErrorBerry,
                                    textAlign = TextAlign.Center
                                )
                                PictureBookButton(
                                    text = "重试保存",
                                    bgColor = CraftedPalette.TerracottaHero,
                                    size = ButtonSize.SMALL,
                                    onClick = {
                                        triggerSettlement(
                                            runCatching { ObservationLevel.valueOf(selectedObservation) }
                                                .getOrDefault(ObservationLevel.UNKNOWN)
                                        )
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PictureBookButton(
                                    text = "再玩一次",
                                    bgColor = CraftedPalette.MintFelt,
                                    size = ButtonSize.SMALL,
                                    onClick = {
                                        lesson?.let {
                                            settlementStatus = "IDLE"
                                            currentEventId = ""
                                            runner.start("act_${UUID.randomUUID()}", it, isShort)
                                        }
                                    },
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

                            // 家长可选轻记录（收在孩子欢呼下面，不打扰孩子的胜利仪式）
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "家长随手记（可选）：",
                                    fontFamily = PearlBodyFont,
                                    fontSize = 12.sp,
                                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        ObservationLevel.INDEPENDENT to "自己做了",
                                        ObservationLevel.FOLLOWED to "跟着做了",
                                        ObservationLevel.NOT_OBSERVED to "再观察"
                                    ).forEach { (level, label) ->
                                        val isSelected = selectedObservation == level.name
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .bouncyClickable(onClickLabel = label) {
                                                    selectedObservation = level.name
                                                    if (lesson != null) {
                                                        handoffPreview = HandoffCard(
                                                            subjectId = lesson.subjectId,
                                                            activityUnitId = lesson.activityUnitId,
                                                            lastPlayedSummary = "已玩过 ${lesson.title}",
                                                            nextSuggestion = when (level) {
                                                                ObservationLevel.INDEPENDENT -> "下次可以换顺序或换生活场景再玩！"
                                                                ObservationLevel.FOLLOWED -> "下次保留同一目标、减少一次示范。"
                                                                else -> "未观察不算失败，下次可先看短片段再玩。"
                                                            },
                                                            observation = level,
                                                            updatedAtMs = System.currentTimeMillis()
                                                        )
                                                    }
                                                }
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (isSelected) CraftedPalette.MintFelt else CraftedPalette.PeachPaper.copy(alpha = 0.7f))
                                                .border(
                                                    width = if (isSelected) 1.6.dp else 1.dp,
                                                    color = CraftedPalette.UmberShadow.copy(alpha = 0.2f),
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                fontFamily = if (isSelected) PearlDisplayFont else PearlBodyFont,
                                                fontSize = 12.sp,
                                                color = PictureBookUiConstants.TEXT_COLOR
                                            )
                                        }
                                    }
                                }
                                handoffPreview?.let { card ->
                                    Text(
                                        text = "💡 ${card.nextSuggestion}",
                                        fontFamily = PearlBodyFont,
                                        fontSize = 12.sp,
                                        color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        ConfettiOverlay(modifier = Modifier.fillMaxSize())
                    }
                }

                ActivityRunnerPhase.ERROR -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(CraftedPalette.PaperSheetWarm)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        PearlMascotAvatar(mood = PearlMood.SLEEP, size = 120.dp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = state.errorMessage ?: "当前语音片段暂不可用",
                            fontFamily = PearlDisplayFont,
                            fontSize = 18.sp,
                            color = CraftedPalette.InkErrorBerry,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PictureBookButton(
                                text = "重试这一步",
                                bgColor = PictureBookUiConstants.HERO_COLOR,
                                size = ButtonSize.SMALL,
                                onClick = { runner.retryFromError() }
                            )
                            PictureBookButton(
                                text = "安全退出",
                                bgColor = CraftedPalette.PeachPaper,
                                size = ButtonSize.SMALL,
                                onClick = onBackToHome
                            )
                        }
                    }
                }

                else -> {
                    val step = state.currentStep
                    val commandKey = step?.targetId?.substringAfter(':')?.takeIf { it.isNotBlank() }
                    val visualMeta = remember(commandKey) {
                        commandKey?.let { TprIllustrationResolver.resolveMeta(it) }
                    }
                    val interactiveTiles = remember(state.lesson?.targetIds) {
                        val keys = state.lesson?.targetIds.orEmpty()
                            .map { it.substringAfter(':') }
                            .filter { it.isNotBlank() }
                            .take(2)
                            .ifEmpty { listOf("clap", "stamp") }
                        keys.mapIndexed { idx, key -> resolveInteractiveTargetTile(key, idx) }
                    }
                    val spokenSubtitle = remember(step?.voiceId, voiceManifest) {
                        step?.voiceId?.let { voiceManifest?.find(it)?.text }.orEmpty()
                    }
                    val canWatchVideo = !step?.videoAssetPath.isNullOrBlank()
                    val cardBounceScale by animateFloatAsState(
                        targetValue = if (tapSparkleCount % 2 == 1) 1.12f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "cardBounce"
                    )

                    // 手工立体纸板主舞台（带厚纸底边 + 内圈棉线虚线缝边）
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = CraftedPalette.UmberShadow.copy(alpha = 0.22f))
                            .clip(RoundedCornerShape(28.dp))
                            .background(CraftedPalette.UmberShadow.copy(alpha = 0.16f))
                            .padding(bottom = 5.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(CraftedPalette.PaperSheetWarm)
                            .border(1.8.dp, CraftedPalette.UmberShadow.copy(alpha = 0.20f), RoundedCornerShape(26.dp))
                    ) {
                        Canvas(modifier = Modifier.matchParentSize().padding(8.dp)) {
                            drawRoundRect(
                                color = CraftedPalette.StitchThread.copy(alpha = 0.28f),
                                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                                style = Stroke(
                                    width = 1.4.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                )
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // 大标题（中英对照）
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = step?.displayEn?.ifBlank { step.title } ?: "正在准备…",
                                    fontFamily = PearlDisplayFont,
                                    fontSize = 24.sp,
                                    color = PictureBookUiConstants.TEXT_COLOR,
                                    textAlign = TextAlign.Center
                                )
                                if (!step?.displayZh.isNullOrBlank()) {
                                    Text(
                                        text = step!!.displayZh,
                                        fontFamily = PearlBodyFont,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PictureBookUiConstants.ACCENT_TEXT_COLOR,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            // 中央互动舞台：默认 MV 视频 + 滚动双语歌词 / 可点弹跳动态动作卡 / 宝宝小老师双卡出题器 / 听辨双卡互动
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    showVideoDemo -> {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(16f / 9f)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .border(2.dp, CraftedPalette.UmberShadow.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                                            ) {
                                                AndroidView(
                                                    factory = { ctx ->
                                                        PlayerView(ctx).apply {
                                                            this.player = videoPlayer
                                                            useController = true
                                                        }
                                                    },
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            if (vttLyrics.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(CraftedPalette.CardboardBase.copy(alpha = 0.55f))
                                                ) {
                                                    TimedTextScroller(
                                                        timedText = vttLyrics,
                                                        currentPositionMs = mediaPositionMs,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    step?.stepType == ActivityStepType.SONG_PLAY && vttLyrics.isNotEmpty() -> {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            PearlMascotAvatar(
                                                mood = if (isAudioPlaying) PearlMood.DANCE else PearlMood.WAVE,
                                                size = 92.dp
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(CraftedPalette.CardboardBase.copy(alpha = 0.55f))
                                            ) {
                                                TimedTextScroller(
                                                    timedText = vttLyrics,
                                                    currentPositionMs = mediaPositionMs,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }

                                    step?.visualMode == ActivityVisualMode.ROLE_SWAP -> {
                                        // 宝宝当小老师：双卡点发声 + 绝不死锁 + 常驻「玩好啦 ✓」按钮
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                interactiveTiles.forEach { tile ->
                                                    InteractiveCraftActionTile(
                                                        meta = tile.meta,
                                                        emojiBadge = tile.emojiBadge,
                                                        enLabel = "${tile.meta.englishDisplay}!",
                                                        bgColor = tile.bgColor,
                                                        showTapHint = true,
                                                        highlightState = if (lastBurstKey == tile.targetKey) "CORRECT" else null,
                                                        burstToken = if (lastBurstKey == tile.targetKey) tapSparkleCount else 0,
                                                        onClick = {
                                                            val sfx = assetRepository.findOptionalSfxAsset(tile.targetKey)
                                                            playInteractiveVoiceCue(
                                                                voiceId = tile.cueVoiceId.orEmpty(),
                                                                bannerText = "✨ 小老师出题：${tile.meta.englishDisplay} · ${tile.meta.chineseLabel}",
                                                                sfxAssetPath = sfx,
                                                                burstKey = tile.targetKey,
                                                                interruptMainAudioToWait = true
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                            PictureBookButton(
                                                text = "玩好啦，下一步 ✓",
                                                bgColor = CraftedPalette.MintFelt,
                                                size = ButtonSize.SMALL,
                                                onClick = {
                                                    player.pause()
                                                    cueTapPlayer.pause()
                                                    feedbackBanner = null
                                                    lastQuizOutcome = null
                                                    runner.completeCurrentStep()
                                                }
                                            )
                                        }
                                    }

                                    step?.visualMode == ActivityVisualMode.LISTENING_WAIT && commandKey != null -> {
                                        // 听辨回合：答对大绿光+三音木琴+爆星，答错柔和木音+轻晃不挫败
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            PearlMascotAvatar(
                                                mood = if (lastQuizOutcome == "CORRECT") PearlMood.CHEER else PearlMood.LISTEN,
                                                size = 84.dp
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                interactiveTiles.forEach { tile ->
                                                    val tileHighlight = when {
                                                        lastBurstKey == tile.targetKey && lastQuizOutcome == "CORRECT" -> "CORRECT"
                                                        lastBurstKey == tile.targetKey && lastQuizOutcome == "RETRY" -> "RETRY"
                                                        else -> null
                                                    }
                                                    InteractiveCraftActionTile(
                                                        meta = tile.meta,
                                                        emojiBadge = tile.emojiBadge,
                                                        enLabel = tile.meta.englishDisplay,
                                                        bgColor = tile.bgColor,
                                                        showTapHint = state.phase == ActivityRunnerPhase.WAITING_RESPONSE,
                                                        highlightState = tileHighlight,
                                                        burstToken = if (lastBurstKey == tile.targetKey && lastQuizOutcome == "CORRECT") tapSparkleCount else 0,
                                                        onClick = {
                                                            tapSparkleCount++
                                                            lastBurstKey = tile.targetKey
                                                            if (commandKey == tile.targetKey) {
                                                                lastQuizOutcome = "CORRECT"
                                                                SoundEffectManager.playCorrectChime(context)
                                                                feedbackBanner = "🎉 选对啦！${tile.meta.chineseLabel} ${tile.meta.englishDisplay}!"
                                                                if (runner.state.value.phase == ActivityRunnerPhase.PLAYING_AUDIO) {
                                                                    player.pause()
                                                                    runner.interruptMediaToWait(minWaitMs = 2200L)
                                                                }
                                                            } else {
                                                                lastQuizOutcome = "RETRY"
                                                                SoundEffectManager.playWrongSoft(context)
                                                                feedbackBanner = "👂 再听一次哦～"
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    step?.visualMode == ActivityVisualMode.ACTION_DEMO && visualMeta != null -> {
                                        // 可点击弹跳的彩色动态手工动作卡（点一下大弹跳+爆星+播英文词/真实音效，绝不卡死主轨！）
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(204.dp)
                                                    .graphicsLayer {
                                                        scaleX = cardBounceScale
                                                        scaleY = cardBounceScale
                                                    }
                                                    .shadow(6.dp, RoundedCornerShape(30.dp), ambientColor = CraftedPalette.UmberShadow.copy(alpha = 0.22f))
                                                    .bouncyClickable(onClickLabel = "点一点听声音跟着做") {
                                                        val key = commandKey ?: "clap"
                                                        val cueId = resolveInteractiveTargetTile(key, 0).cueVoiceId
                                                            ?: step.voiceId
                                                            ?: "a_213_clap_en_cue"
                                                        val sfx = step.sfxAssetPath ?: assetRepository.findOptionalSfxAsset(key)
                                                        playInteractiveVoiceCue(
                                                            voiceId = cueId,
                                                            bannerText = "⭐ ${visualMeta.englishDisplay} · ${visualMeta.chineseLabel}",
                                                            sfxAssetPath = sfx,
                                                            burstKey = key,
                                                            interruptMainAudioToWait = true
                                                        )
                                                    }
                                                    .clip(RoundedCornerShape(30.dp))
                                                    .background(visualMeta.accentColor.copy(alpha = 0.72f))
                                                    .border(2.5.dp, CraftedPalette.PaperSheetWarm, RoundedCornerShape(30.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (visualMeta.illustrationType != ActionIllustrationType.NONE) {
                                                    Week1ActionIllustration(
                                                        type = visualMeta.illustrationType,
                                                        isPlaying = true,
                                                        size = 172.dp
                                                    )
                                                } else {
                                                    OrigamiVocabIllustration(
                                                        kind = visualMeta.origamiKind,
                                                        isPlaying = true,
                                                        size = 164.dp
                                                    )
                                                }
                                                if (lastBurstKey == (commandKey ?: "") && tapSparkleCount > 0) {
                                                    CardStarBurst(trigger = tapSparkleCount, modifier = Modifier.matchParentSize())
                                                }
                                            }
                                            Text(
                                                text = "👆 点一点小卡片听声音！",
                                                fontFamily = PearlBodyFont,
                                                fontSize = 12.sp,
                                                color = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                                            )
                                        }
                                    }

                                    else -> {
                                        val mood = when (step?.visualMode) {
                                            ActivityVisualMode.LISTENING_WAIT -> PearlMood.LISTEN
                                            ActivityVisualMode.GOODBYE -> PearlMood.CHEER
                                            ActivityVisualMode.FULL_SONG -> PearlMood.DANCE
                                            else -> PearlMood.WAVE
                                        }
                                        PearlMascotAvatar(mood = mood, size = 164.dp)
                                    }
                                }
                            }

                            // 底部：老人陪玩提示 + 互动反馈条 + 独立可视倒计时（绝不互斥遮挡！）+ 音视频一键切换
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                if (!step?.caregiverHint.isNullOrBlank() && !showVideoDemo) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(CraftedPalette.ButterTape.copy(alpha = 0.55f))
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "💡 大人这样带：${step!!.caregiverHint}",
                                            fontFamily = PearlDisplayFont,
                                            fontSize = 13.sp,
                                            color = PictureBookUiConstants.TEXT_COLOR,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2
                                        )
                                    }
                                }

                                if (!feedbackBanner.isNullOrBlank()) {
                                    WashiTapeBadge(
                                        text = feedbackBanner!!,
                                        tapeColor = if (lastQuizOutcome == "CORRECT") CraftedPalette.MintFelt else CraftedPalette.ButterTape
                                    )
                                }

                                if (state.phase == ActivityRunnerPhase.WAITING_RESPONSE && step != null && state.totalWaitMs >= 2000L) {
                                    val waitFraction = (state.remainingWaitMs.toFloat() / state.totalWaitMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(CraftedPalette.MintFelt.copy(alpha = 0.58f))
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "⏱ 互动时间… ${String.format("%.1f", state.remainingWaitMs / 1000f)}s",
                                            fontFamily = PearlDisplayFont,
                                            fontSize = 12.sp,
                                            color = PictureBookUiConstants.TEXT_COLOR
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { waitFraction },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = CraftedPalette.InkSuccessForest,
                                            trackColor = CraftedPalette.PaperSheetWarm
                                        )
                                    }
                                } else if (feedbackBanner.isNullOrBlank() && spokenSubtitle.isNotBlank() && !showVideoDemo) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(CraftedPalette.SkyPaper.copy(alpha = 0.42f))
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "“$spokenSubtitle”",
                                            fontFamily = PearlBodyFont,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            color = PictureBookUiConstants.TEXT_COLOR,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                if (canWatchVideo && step != null) {
                                    Box(
                                        modifier = Modifier
                                            .height(40.dp)
                                            .bouncyClickable(onClickLabel = if (showVideoDemo) "切为护眼纯听" else "观看示范视频") {
                                                toggleVideoDemo(step)
                                            }
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(if (showVideoDemo) CraftedPalette.MintFelt.copy(alpha = 0.78f) else CraftedPalette.SkyPaper.copy(alpha = 0.78f))
                                            .border(1.2.dp, PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (showVideoDemo) Icons.Default.Headphones else Icons.Default.Videocam,
                                                contentDescription = null,
                                                tint = PictureBookUiConstants.TEXT_COLOR,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (showVideoDemo) "切为护眼纯听" else "观看示范视频",
                                                fontFamily = PearlDisplayFont,
                                                fontSize = 14.sp,
                                                color = PictureBookUiConstants.TEXT_COLOR
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 底部极简控制区
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TextButton(onClick = {
                            videoPlayer.pause()
                            cueTapPlayer.pause()
                            feedbackBanner = null
                            runner.replayCurrentStep()
                        }) {
                            Icon(
                                imageVector = Icons.Default.Replay,
                                contentDescription = "重听这一步",
                                tint = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                            )
                            Text(
                                text = " 重听",
                                fontFamily = PearlBodyFont,
                                color = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                            )
                        }

                        val isPaused = state.phase == ActivityRunnerPhase.PAUSED
                        PictureBookButton(
                            text = if (isPaused) "继续陪玩" else "暂停一下",
                            bgColor = if (isPaused) PictureBookUiConstants.HERO_COLOR else CraftedPalette.PeachPaper,
                            size = ButtonSize.SMALL,
                            onClick = {
                                if (isPaused) {
                                    runner.resume()
                                } else {
                                    player.pause()
                                    videoPlayer.pause()
                                    cueTapPlayer.pause()
                                    runner.pause(PauseReason.USER_PAUSE)
                                    runner.toCheckpoint()?.let { sessionStore.saveCheckpoint(it) }
                                }
                            },
                            modifier = Modifier.widthIn(min = 148.dp)
                        )

                        TextButton(onClick = {
                            videoPlayer.pause()
                            cueTapPlayer.pause()
                            feedbackBanner = null
                            runner.skipCurrentStep()
                        }) {
                            Text(
                                text = "跳过 ",
                                fontFamily = PearlBodyFont,
                                color = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                            )
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "跳过这一步",
                                tint = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                            )
                        }
                    }
                }
            }
        }
    }

    if (showParentGateForExit) {
        ParentGateDialog(
            title = "家长确认退出",
            subtitle = "提前结束会保留当前进度，随时可以回来接着玩：",
            onVerified = {
                showParentGateForExit = false
                runner.toCheckpoint()?.let { sessionStore.saveCheckpoint(it) }
                onBackToHome()
            },
            onDismiss = { showParentGateForExit = false }
        )
    }
}

private data class InteractiveTargetTileSpec(
    val targetKey: String,
    val meta: CommandVisualMeta,
    val emojiBadge: String,
    val cueVoiceId: String?,
    val bgColor: Color
)

private fun resolveInteractiveTargetTile(targetKey: String, index: Int): InteractiveTargetTileSpec {
    val key = targetKey.trim().lowercase()
    val meta = TprIllustrationResolver.resolveMeta(key)
    val emoji = when (key) {
        "clap" -> "👏"
        "stamp", "stomp" -> "🦶"
        "head" -> "🗣️"
        "nose" -> "👃"
        "pig" -> "🐷"
        "duck" -> "🦆"
        "cow" -> "🐮"
        "sheep" -> "🐑"
        "horse" -> "🐴"
        else -> "✨"
    }
    val cueVoiceId = when (key) {
        "clap" -> "a_213_clap_en_cue"
        "stamp", "stomp" -> "a_213_stamp_en_cue"
        "head" -> "b_023_head_en_cue"
        "nose" -> "b_023_nose_en_cue"
        "pig" -> "c_016_pig_en_cue"
        "duck" -> "c_016_duck_en_cue"
        else -> null
    }
    val bgColor = if (index % 2 == 0) CraftedPalette.PeachPaper else CraftedPalette.SkyPaper
    return InteractiveTargetTileSpec(
        targetKey = key,
        meta = meta,
        emojiBadge = emoji,
        cueVoiceId = cueVoiceId,
        bgColor = bgColor
    )
}

@Composable
private fun CardStarBurst(
    trigger: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 520, easing = EaseInOutSine))
    }
    val p = progress.value
    if (p <= 0f || p >= 1f) return
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = size.minDimension * 0.56f
        val colors = listOf(CraftedPalette.ButterTape, CraftedPalette.TerracottaHero, CraftedPalette.MintFelt, CraftedPalette.SkyPaper)
        for (i in 0 until 10) {
            val angle = (i * 36.0) * (Math.PI / 180.0)
            val dist = maxR * (0.28f + 0.72f * p)
            val px = cx + (kotlin.math.cos(angle) * dist).toFloat()
            val py = cy + (kotlin.math.sin(angle) * dist).toFloat()
            val r = (9.dp.toPx() * (1f - p * 0.75f)).coerceAtLeast(2f)
            drawCircle(
                color = colors[i % colors.size].copy(alpha = (1f - p).coerceIn(0f, 1f)),
                radius = r,
                center = androidx.compose.ui.geometry.Offset(px, py)
            )
        }
    }
}

@Composable
private fun InteractiveCraftActionTile(
    meta: CommandVisualMeta,
    emojiBadge: String,
    enLabel: String,
    bgColor: Color,
    showTapHint: Boolean = false,
    highlightState: String? = null, // null | "CORRECT" | "RETRY"
    burstToken: Int = 0,
    onClick: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "tilePulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (showTapHint) 1.05f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val fingerOffsetY by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = -6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fingerBounce"
    )
    val feedbackScale by animateFloatAsState(
        targetValue = when (highlightState) {
            "CORRECT" -> 1.12f
            "RETRY" -> 0.94f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "tileFeedbackScale"
    )
    val borderColor = when (highlightState) {
        "CORRECT" -> CraftedPalette.InkSuccessForest
        "RETRY" -> CraftedPalette.InkErrorBerry.copy(alpha = 0.65f)
        else -> if (showTapHint) CraftedPalette.TerracottaHero.copy(alpha = 0.72f) else CraftedPalette.PaperSheetWarm
    }
    val tileFill = when (highlightState) {
        "CORRECT" -> CraftedPalette.MintFelt.copy(alpha = 0.95f)
        else -> bgColor.copy(alpha = 0.92f)
    }

    Box(
        modifier = Modifier
            .width(146.dp)
            .graphicsLayer {
                val s = pulseScale * feedbackScale
                scaleX = s
                scaleY = s
            }
            .shadow(6.dp, RoundedCornerShape(24.dp), ambientColor = CraftedPalette.UmberShadow.copy(alpha = 0.24f))
            .bouncyClickable(onClickLabel = enLabel, onClick = onClick)
            .clip(RoundedCornerShape(24.dp))
            .background(CraftedPalette.UmberShadow.copy(alpha = 0.18f))
            .padding(bottom = 5.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(tileFill)
            .border(
                width = if (highlightState != null) 3.4.dp else if (showTapHint) 2.8.dp else 2.dp,
                color = borderColor,
                shape = RoundedCornerShape(22.dp)
            )
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = if (highlightState == "CORRECT") "⭐" else emojiBadge, fontSize = 24.sp)
            if (meta.illustrationType != ActionIllustrationType.NONE) {
                Week1ActionIllustration(
                    type = meta.illustrationType,
                    isPlaying = true,
                    size = 104.dp
                )
            } else {
                OrigamiVocabIllustration(
                    kind = meta.origamiKind,
                    isPlaying = true,
                    size = 100.dp
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = enLabel,
                    fontFamily = PearlDisplayFont,
                    fontSize = 17.sp,
                    color = PictureBookUiConstants.TEXT_COLOR
                )
                if (showTapHint) {
                    Text(
                        text = "👆",
                        fontSize = 16.sp,
                        modifier = Modifier.graphicsLayer { translationY = fingerOffsetY }
                    )
                }
            }
        }
        if (burstToken > 0) {
            CardStarBurst(trigger = burstToken, modifier = Modifier.matchParentSize())
        }
    }
}
