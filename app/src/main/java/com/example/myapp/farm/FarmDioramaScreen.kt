package com.example.myapp.farm

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.components.bouncyClickable
import com.example.myapp.ui.theme.CraftedPalette as Ink
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.TextUnit
import com.example.myapp.profile.ChildProfile
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.myapp.activity.ActivityAssetRepository
import com.example.myapp.activity.PauseReason
import com.example.myapp.media.service.MediaPlayerService
import com.example.myapp.profile.ChildProfileStore
import com.example.myapp.ui.components.ConfettiOverlay
import com.example.myapp.ui.components.SoundEffectManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.random.Random

@Composable
fun FarmDioramaScreen(
    initialCourseId: FarmCourseId,
    openBook: Boolean,
    profile: ChildProfile,
    profileStore: ChildProfileStore,
    assetRepository: ActivityAssetRepository,
    mediaPlayerService: MediaPlayerService,
    isEyeRestPaused: Boolean,
    onBackToHome: () -> Unit
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var state by rememberSaveable {
        mutableStateOf(FarmSessionController().startCourse(initialCourseId,
            isReplay = initialCourseId.badgeId in profile.unlockedStickers, targetOnLeft = Random.nextBoolean()))
    }
    val controller = remember { FarmSessionController(restored = state) }
    var page by rememberSaveable { mutableStateOf(if (openBook) FarmPage.COURSES else null) }
    var fromHome by rememberSaveable { mutableStateOf(openBook) }
    var song by remember { mutableStateOf(false) }
    var songPaused by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var feedback by remember(state.visitId, state.stepIndex) { mutableStateOf<String?>(null) }
    var heard by rememberSaveable { mutableStateOf(listOf<String>()) }
    var localSeenGuides by rememberSaveable { mutableStateOf(profile.farmJournal.seenGuides.toList()) }
    var manualGuide by remember { mutableStateOf<FarmGameType?>(null) }
    val manifest = remember { runCatching { assetRepository.loadVoiceManifest() }.getOrNull() }
    val audio = remember { FarmAudio(context) }
    val bg = remember { FarmSpriteLoader.load(context, "farm_bg_meadow") }
    val saving = state.settlementStatus == "SAVING"
    val allSeenGuides = remember(localSeenGuides, profile.farmJournal.seenGuides) {
        profile.farmJournal.seenGuides + localSeenGuides
    }
    val autoGuide = if (
        page == null && !song && !isEyeRestPaused &&
        !state.isCompleted && !state.isPaused && !state.error
    ) {
        val stepGuide = state.currentStep?.mode?.gameType
        if (stepGuide != null && stepGuide.id !in allSeenGuides) stepGuide else null
    } else null
    val activeGuide = manualGuide ?: autoGuide
    val busy = page != null || song || isEyeRestPaused || activeGuide != null

    LaunchedEffect(activeGuide) {
        if (activeGuide != null) audio.stop()
    }
    fun dismissGuide() {
        val shown = activeGuide ?: return
        manualGuide = null
        if (shown.id !in allSeenGuides) {
            localSeenGuides = (localSeenGuides + shown.id).distinct()
            profileStore.markFarmGuideSeen(shown.id)
        }
    }

    fun pause(reason: PauseReason = PauseReason.USER_PAUSE) {
        if (song) {
            audio.pauseSong()
            songPaused = true
        } else audio.stop()
        if (!controller.state.isCompleted) {
            controller.pause(PauseReason.USER_PAUSE)
            state = controller.pause(reason)
        }
    }
    fun open(pageToOpen: FarmPage) {
        pause()
        page = pageToOpen
    }
    fun leaveBook() {
        audio.stop()
        if (fromHome) onBackToHome() else page = null
    }
    fun openSong() {
        pause()
        song = true
        songPaused = false
        audio.song { ok ->
            song = false
            if (!ok) message = "暂时找不到儿歌，可以继续玩"
        }
    }
    fun closeSong() {
        audio.stop()
        song = false
    }
    fun launch(course: FarmCourseId, replay: Boolean = false) {
        if (saving || isEyeRestPaused) return
        audio.stop()
        if (!state.isCompleted && (state.trials.isNotEmpty() || state.metAnimals.isNotEmpty())) {
            val unfinished = FarmVisit.from(state.copy(isCompleted = true, earlyExit = true), ChildProfileStore.todayIso())
            if (!profileStore.recordFarmVisit(unfinished)) {
                message = "这一段还没保存，请再试一次"
                return
            }
        }
        page = null
        fromHome = false
        val previous = profileStore.profile.value.farmJournal.visits.filter { it.session == state.sessionId }
        val demonstrated = previous.flatMap { it.trials }.map { it.targetId }.toSet() + heard
        state = controller.startCourse(course, replay || course.badgeId in profile.unlockedStickers,
            Random.nextBoolean(), demonstrated)
    }
    fun exit() {
        audio.stop()
        state = controller.exitEarly()
    }
    val observe: Observe = { visit, step, outcome ->
        if (!profileStore.observeFarm(visit, step, outcome)) message = "这次观察还没存好，请再点一次"
    }
    fun back() {
        when {
            saving || isEyeRestPaused -> Unit
            activeGuide != null -> dismissGuide()
            song -> closeSong()
            page != null -> leaveBook()
            state.isCompleted -> onBackToHome()
            state.isPaused -> exit()
            else -> pause()
        }
    }
    BackHandler { back() }

    DisposableEffect(owner, audio) {
        mediaPlayerService.pause()
        val window = (context as? android.app.Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val listener = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> pause(PauseReason.BACKGROUND)
                Lifecycle.Event.ON_RESUME -> state = controller.releasePause(PauseReason.BACKGROUND)
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(listener)
        onDispose {
            owner.lifecycle.removeObserver(listener)
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            audio.release()
        }
    }
    LaunchedEffect(isEyeRestPaused) {
        if (isEyeRestPaused) pause(PauseReason.EYE_REST)
        else state = controller.releasePause(PauseReason.EYE_REST)
    }

    fun speakAnimal(id: String) {
        val info = findFarmAnimal(id)
        heard = (heard + "english_tpr:$id").distinct()
        audio.animalCue(manifest, assetRepository.findOptionalSfxAsset(id), info.wordVoice)
        feedback = "大人来学${info.name}，${info.action}"
    }

    // Each complete utterance (including its follow-up) shares one immutable token.
    LaunchedEffect(state.activeToken, busy, state.waitingTotalMs > 0L) {
        val current = controller.state
        val step = current.currentStep ?: return@LaunchedEffect
        if (busy || current.isPaused || current.isCompleted || current.error) return@LaunchedEffect
        val token = current.activeToken
        if (current.isPlayingPrompt) {
            val ids = listOfNotNull(step.voiceId, step.followUpVoiceId)
            audio.voices(manifest, ids, prompt = true) { ok ->
                if (controller.state.activeToken != token) return@voices
                if (ok && step.mode in listOf(FarmStageMode.INTRO_MEET, FarmStageMode.WADDLE_WALK)) heard = (heard + step.targetId).distinct()
                state = if (ok) controller.onPromptEnded(token) else controller.failPrompt(token)
                if (ok) {
                    feedback = null
                    state.pendingTeacherPick?.let { id ->
                        state = controller.teacherPick(id)
                        speakAnimal(id)
                    }
                }
            }
            delay(ids.sumOf { manifest?.find(it)?.durationMs ?: 0L } + 6000L)
            if (controller.state.activeToken == token && controller.state.isPlayingPrompt) {
                audio.stop()
                state = controller.failPrompt(token)
            }
        } else if (current.waitingTotalMs > 0) {
            if (current.revealState == "TIMEOUT_REVEAL") {
                audio.animalCue(
                    manifest,
                    assetRepository.findOptionalSfxAsset(step.targetAnimal),
                    animalWordVoice(step.targetAnimal)
                )
            }
            while (controller.state.activeToken == token && controller.state.canInteract) {
                delay(100)
                state = controller.tickWait(100, token)
            }
        }
    }

    LaunchedEffect(state.visitId, busy, state.isCompleted, state.isPaused, state.error) {
        if (!busy && !state.isPaused && !state.isCompleted && !state.error) {
            while (true) {
                delay(1000)
                state = controller.countSecond()
            }
        }
    }
    val date = rememberSaveable(state.visitId, state.isCompleted) { ChildProfileStore.todayIso() }
    suspend fun save() {
        val visit = FarmVisit.from(controller.state, date)
        val ok = withContext(Dispatchers.IO) { profileStore.recordFarmVisit(visit) }
        if (controller.state.visitId == visit.id) {
            state = controller.markSettlementResult(ok)
            if (ok && !state.earlyExit && !isEyeRestPaused &&
                owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) SoundEffectManager.playCelebrate(context)
        }
    }
    LaunchedEffect(state.visitId, saving) {
        if (saving) {
            audio.stop()
            save()
        }
    }
    LaunchedEffect(message) {
        if (message != null) {
            delay(2800)
            message = null
        }
    }

    Box(Modifier.fillMaxSize().background(Ink.MintFelt), contentAlignment = Alignment.Center) {
        if (bg != null) Image(bg, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp), contentAlignment = Alignment.Center) {
            val bookPage = page
            when {
                song -> PaperPanel {
                    PaperSprite("char_duck_happy", Modifier.size(130.dp))
                    FarmText("快乐农场 · 一起听儿歌", true)
                    FarmText("Old MacDonald Had a Farm")
                    FarmButton(if (songPaused) "继续听" else "暂停", Modifier.fillMaxWidth()) {
                        if (songPaused) audio.resumeSong() else audio.pauseSong()
                        songPaused = !songPaused
                    }
                    FarmButton("回到农场", Modifier.fillMaxWidth(), Ink.MintFelt) { closeSong() }
                }
                bookPage != null -> FarmBook(bookPage, profile,
                    onPage = { audio.stop(); page = it },
                    onCourse = { launch(it) },
                    onAnimal = { animal, demo ->
                        if (demo) {
                            audio.voices(manifest, listOf(animal.demoVoice)) {
                                if (!it) message = "暂时没有这条语音"
                            }
                        } else {
                            audio.animalCue(
                                manifest,
                                assetRepository.findOptionalSfxAsset(animal.id),
                                animal.wordVoice
                            ) {
                                if (!it) message = "暂时没有这条语音"
                            }
                        }
                    },
                    onObserve = observe, onSong = { openSong() }, onClose = { leaveBook() })
                state.isCompleted -> FarmSummary(state, profile, observe,
                    onRetry = { state = controller.retrySave() },
                    onCourse = { launch(it, it == state.courseId) }, onPage = { open(it) },
                    onSong = { openSong() }, onHome = onBackToHome)
                state.isPaused || state.error -> PaperPanel {
                    FarmText(if (state.error) "这句语音暂时播不了" else "歇一会儿", true)
                    FarmText(state.courseId.title)
                    FarmButton(if (state.error) "重试这一句" else "接着玩", Modifier.fillMaxWidth()) {
                        state = controller.resume()
                        if (state.error) state = controller.replayPrompt()
                    }
                    FarmButton("换个玩法", Modifier.fillMaxWidth(), Ink.MintFelt) { open(FarmPage.COURSES) }
                    FarmButton("听整首儿歌", Modifier.fillMaxWidth(), Ink.SkyPaper) { openSong() }
                    FarmButton("今天到这里", Modifier.fillMaxWidth(), Ink.PaperSheetWarm) { exit() }
                }
                activeGuide != null -> FarmGameGuideCard(
                    guide = activeGuide,
                    primaryLabel = if (manualGuide != null) "我知道啦，继续玩" else "看懂啦，开始！",
                    onDismiss = { dismissGuide() }
                )
                else -> FarmPlay(state, profile.animationsEnabled, feedback,
                    onPause = { pause() },
                    onGuide = {
                        audio.stop()
                        manualGuide = state.currentStep?.mode?.gameType
                    },
                    onBook = { open(FarmPage.COURSES) },
                    onExit = { exit() },
                    onReplay = { feedback = null; state = controller.replayPrompt() },
                    onNext = { if (controller.state.canInteract) state = controller.advanceToNextStep() },
                    onChoice = { left ->
                        when (controller.onBushTapped(left)) {
                            "EARLY_TAP" -> feedback = "先听完，再指一指"
                            "WRONG" -> {
                                feedback = "是另一位朋友，再找找看"
                                SoundEffectManager.playWrongSoft(context)
                            }
                            "CORRECT" -> {
                                val targetAnimal = state.currentStep?.targetAnimal ?: "duck"
                                feedback = "找到${state.currentStep?.animalName}啦！"
                                SoundEffectManager.playCorrectChime(context)
                                audio.animalCue(
                                    manifest,
                                    assetRepository.findOptionalSfxAsset(targetAnimal),
                                    animalWordVoice(targetAnimal)
                                )
                            }
                        }
                        state = controller.state
                    },
                    onBowl = { index, animal ->
                        if (animal == null) {
                            state = controller.selectBowl(index)
                            feedback = "送给哪位朋友？点一点它"
                        } else if (index < 0) feedback = "先点下面的碗，再送给朋友"
                        else {
                            val count = state.assignedBowlCount
                            controller.assignBowlTo(animal, index)
                            state = controller.state
                            feedback = if (state.assignedBowlCount == count) "这位已经有碗啦" else {
                                SoundEffectManager.playCorrectChime(context)
                                if (state.assignedBowlCount == 2) "一人一个，多的留下" else "还有谁没有碗？"
                            }
                        }
                    },
                    onAnimal = { id ->
                        state = controller.teacherPick(id)
                        if (state.canInteract) speakAnimal(id)
                        else feedback = "等说完，就轮到宝宝啦"
                    })
            }
            message?.let { FarmLabel(it, Ink.PeachPaper, Modifier.align(Alignment.BottomCenter)) }
        }
    }
}

@Composable
private fun FarmPlay(
    state: FarmSessionState, animate: Boolean, feedback: String?,
    onPause: () -> Unit, onGuide: () -> Unit, onBook: () -> Unit, onExit: () -> Unit, onReplay: () -> Unit, onNext: () -> Unit,
    onChoice: (Boolean) -> Unit, onBowl: (Int, String?) -> Unit, onAnimal: (String) -> Unit
) {
    val step = state.currentStep ?: return
    val reveal = state.revealState == "TIMEOUT_REVEAL"
    val hint = when {
        state.isPlayingPrompt && step.mode == FarmStageMode.BOWL_SHARE -> "先听一听，等说完再送碗"
        reveal -> "看，${step.animalName}在这里。一起指一指吧"
        feedback != null -> feedback
        else -> step.caregiverHint
    }
    val manual = when (step.mode) {
        FarmStageMode.TABLE_SETUP -> "准备好，开饭"
        FarmStageMode.TABLE_CHECK, FarmStageMode.TEACHER_BOARD -> "玩好啦"
        else -> null
    }
    BoxWithConstraints(Modifier.widthIn(max = 740.dp).fillMaxSize()) {
        val wide = maxWidth > maxHeight && maxWidth > 520.dp
        val buttons: @Composable () -> Unit = {
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)) {
                FarmLabel(hint, Ink.ButterTape, Modifier.fillMaxWidth())
                if (manual != null) FarmButton(manual, Modifier.fillMaxWidth(), Ink.MintFelt,
                    enabled = state.canInteract) {
                    if (step.mode == FarmStageMode.TEACHER_BOARD && !state.readyToFinish) onExit() else onNext()
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FarmButton("再听", Modifier.weight(1f), Ink.SkyPaper,
                        !reveal && state.revealState != "FOUND" && state.assignedBowlCount < 2, onReplay)
                    FarmButton("换玩法", Modifier.weight(1f), Ink.PaperSheetWarm, onClick = onBook)
                    FarmButton("今天到这", Modifier.weight(1.25f), Ink.PaperSheetWarm, onClick = onExit)
                }
            }
        }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FarmButton("暂停", color = Ink.PaperSheetWarm, onClick = onPause)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Ink.PaperSheetWarm)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "第 ${state.stepIndex + 1}/${state.steps.size} 节 · ${step.mode.sectionName}",
                        fontFamily = PearlBodyFont,
                        fontSize = 11.sp,
                        color = Ink.InkSecondary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = step.displayTitle,
                        fontFamily = PearlDisplayFont,
                        fontSize = 16.sp,
                        color = Ink.InkPrimary,
                        textAlign = TextAlign.Center
                    )
                }
                FarmButton("? 玩法", color = Ink.SkyPaper, onClick = onGuide)
            }
            FarmStepBoundaryBar(state.steps, state.stepIndex)
            Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(24.dp))) {
                    key(state.visitId, step.stepId) {
                        FarmStage(state, animate, onChoice, onBowl, onAnimal)
                    }
                }
                if (wide) Box(Modifier.width(280.dp).verticalScroll(rememberScrollState())) { buttons() }
            }
            if (state.waitingTotalMs > 0 && !wide) LinearProgressIndicator(
                progress = { state.waitingRemainingMs.toFloat() / state.waitingTotalMs.coerceAtLeast(1L) },
                modifier = Modifier.fillMaxWidth(.7f).height(5.dp),
                color = Ink.InkSuccessForest, trackColor = Ink.PaperSheetWarm)
            if (!wide) buttons()
        }
    }
}

@Composable
private fun FarmSummary(
    state: FarmSessionState, profile: ChildProfile, observe: Observe, onRetry: () -> Unit,
    onCourse: (FarmCourseId) -> Unit, onPage: (FarmPage) -> Unit, onSong: () -> Unit, onHome: () -> Unit
) {
    val visit = profile.farmJournal.visits.firstOrNull { it.id == state.visitId }
    val saved = state.settlementStatus == "SAVED" && visit != null
    var expand by rememberSaveable(state.visitId) { mutableStateOf(false) }
    PaperPanel {
        val hero = state.teacherPicks.lastOrNull() ?: state.courseId.heroAnimal
        PaperSprite("char_${hero}_happy", Modifier.size(108.dp))
        FarmText(if (state.earlyExit) "今天先玩到这里" else "${profile.babyNickname}，真棒！", true)
        when (state.settlementStatus) {
            "SAVING" -> FarmText("正在保存…")
            "FAILED" -> {
                FarmText("还没保存到手机。现在离开可能丢失这一段。")
                FarmButton("重试保存", onClick = onRetry)
            }
            else -> {
                if (saved && !state.earlyExit) {
                    val bonus = if (visit?.stars == 2) "⭐ +2  ·  " else ""
                    FarmLabel("$bonus${state.courseId.emoji} ${state.courseId.title}", Ink.ButterTape)
                }
                FarmButton("今天到这里，回首页", Modifier.fillMaxWidth(), Ink.MintFelt, onClick = onHome)
                if (saved && visit != null && visit.trials.isNotEmpty()) {
                    FarmButton(if (expand) "收起家长记录" else "家长记一下（可选）", Modifier.fillMaxWidth(),
                        Ink.PaperSheetWarm) { expand = !expand }
                    if (expand) ObservationCard(visit, observe)
                }
                val next = profile.farmJournal.recommend()
                if (next != state.courseId) FarmButton("接着玩 · ${next.title}", Modifier.fillMaxWidth()) { onCourse(next) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FarmButton("再玩一次", Modifier.weight(1f), Ink.SkyPaper) { onCourse(state.courseId) }
                    FarmButton("换个玩法", Modifier.weight(1f), Ink.PeachPaper) { onPage(FarmPage.COURSES) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FarmButton("动物图鉴", Modifier.weight(1f), Ink.PaperSheetWarm) { onPage(FarmPage.FRIENDS) }
                    FarmButton("听整首儿歌", Modifier.weight(1f), Ink.PaperSheetWarm, onClick = onSong)
                }
            }
        }
        if (state.settlementStatus == "FAILED") FarmButton("离开", color = Ink.PaperSheetWarm, onClick = onHome)
    }
    if (saved && !state.earlyExit && profile.animationsEnabled) ConfettiOverlay(Modifier.fillMaxSize())
}
