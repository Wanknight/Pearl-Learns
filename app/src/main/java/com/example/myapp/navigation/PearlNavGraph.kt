package com.example.myapp.navigation

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.myapp.ROUTE_ACTIVITY_PILOT
import com.example.myapp.ROUTE_DAILY_PLAN_DETAIL
import com.example.myapp.ROUTE_FARM_DIORAMA
import com.example.myapp.ROUTE_LEARNING_GOALS
import com.example.myapp.ROUTE_LEARNING_REPORT
import com.example.myapp.ROUTE_LESSON_COMPLETE
import com.example.myapp.ROUTE_MAIN
import com.example.myapp.ROUTE_MEDIA_PLAYER
import com.example.myapp.ROUTE_MEDIA_RESOURCES
import com.example.myapp.ROUTE_PARENT_ADVISOR
import com.example.myapp.ROUTE_PEARL_COMPANION
import com.example.myapp.ROUTE_SETTINGS
import com.example.myapp.ROUTE_STICKER_BOOK
import com.example.myapp.ROUTE_TPR_WEEK_PLANS
import com.example.myapp.ROUTE_WEEK_LEARNING
import com.example.myapp.activity.ActivityAssetRepository
import com.example.myapp.activity.ActivityPilotPlayerScreen
import com.example.myapp.advisor.ParentAdvisorScreen
import com.example.myapp.farm.FarmDioramaScreen
import com.example.myapp.pearl.PearlCompanionScreen
import com.example.myapp.core.AppContainer
import com.example.myapp.database.WeekPlan
import com.example.myapp.media.ui.AudioPlayerScreen
import com.example.myapp.media.ui.MediaResourceListScreen
import com.example.myapp.media.ui.MiniPlayerBar
import com.example.myapp.media.ui.PlaybackQueueDialog
import com.example.myapp.media.ui.VideoPlayerScreen
import com.example.myapp.media.viewmodel.MediaPlayerViewModel
import com.example.myapp.media.viewmodel.MediaResourceViewModel
import com.example.myapp.media.viewmodel.PlaybackUiState
import com.example.myapp.model.MediaResource
import com.example.myapp.runtime.CoursePlayerScreen
import com.example.myapp.runtime.CourseSessionViewModel
import com.example.myapp.tpr.ui.DailyPlanDetailScreen
import com.example.myapp.tpr.ui.HomeScreen
import com.example.myapp.tpr.ui.LearningGoalsScreen
import com.example.myapp.tpr.ui.LearningReportScreen
import com.example.myapp.tpr.ui.LessonCompleteScreen
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.BoxScope
import com.example.myapp.pearl.LocalPearlCompanion
import com.example.myapp.pearl.PearlCompanionState
import com.example.myapp.tpr.ui.OnboardingScreen
import com.example.myapp.tpr.ui.SettingsScreen
import com.example.myapp.tpr.ui.StickerBookScreen
import com.example.myapp.tpr.ui.WeekPlanListScreen
import com.example.myapp.tpr.ui.WeeklyReport
import com.example.myapp.tpr.viewmodel.HomeViewModel
import com.example.myapp.tpr.viewmodel.TprViewModel
import com.example.myapp.ui.components.EyeRestReminderDialog
import com.example.myapp.ui.components.ParentGateDialog
import com.example.myapp.ui.components.PictureBookBackground
import com.example.myapp.ui.components.PictureBookButton
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.theme.LocalAnimationsEnabled
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont
import kotlinx.coroutines.launch

@Composable
fun PearlAppShell(
    container: AppContainer,
    homeViewModel: HomeViewModel,
    tprViewModel: TprViewModel,
    mediaResourceViewModel: MediaResourceViewModel,
    mediaPlayerViewModel: MediaPlayerViewModel,
    onExitApp: () -> Unit
) {
    val context = LocalContext.current
    val profileStore = container.childProfileStore
    val childProfile by profileStore.profile.collectAsState()
    val animationsEnabled = LocalAnimationsEnabled.current

    if (!childProfile.hasCompletedOnboarding) {
        OnboardingScreen(
            initialNickname = childProfile.babyNickname,
            companion = childProfile.pearlCompanion,
            onPickFriend = profileStore::selectPearlFriend,
            initialAgeMonths = childProfile.babyAgeMonths,
            onComplete = { nickname, ageMonths ->
                profileStore.completeOnboarding(nickname, ageMonths)
            },
            onSkip = {
                profileStore.completeOnboarding()
            }
        )
        return
    }

    CompanionBackground(childProfile.pearlCompanion) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route

        val uiState by mediaPlayerViewModel.uiState.collectAsState()
        val currentMediaResource by mediaPlayerViewModel.currentMediaResource.collectAsState()
        val isPlaying by mediaPlayerViewModel.isPlaying.collectAsState()
        val playbackQueue by mediaPlayerViewModel.playbackQueue.collectAsState()
        val playbackMode by mediaPlayerViewModel.playbackMode.collectAsState()

        var isPlaybackQueueDialogVisible by remember { mutableStateOf(false) }
        var lastCompletedWeek by rememberSaveable { mutableIntStateOf(1) }
        var lastCompletedDay by rememberSaveable { mutableIntStateOf(1) }
        var lastStudyMinutes by rememberSaveable { mutableIntStateOf(4) }
        var importDialogMessage by remember { mutableStateOf<String?>(null) }
        var parentGateTarget by remember { mutableStateOf<String?>(null) }
        var activeUseSeconds by rememberSaveable { mutableIntStateOf(0) }
        var showEyeRestDialog by rememberSaveable { mutableStateOf(false) }
        var selectedPilotCourseKey by rememberSaveable { mutableStateOf(ActivityAssetRepository.COURSE_016) }
        var openFarmBook by rememberSaveable { mutableStateOf(false) }
        var activePilotUnitId by rememberSaveable { mutableStateOf(ActivityAssetRepository.UNIT_HELLO_A1) }
        var activePilotIsShort by rememberSaveable { mutableStateOf(container.userPreferences.preferShortActivityLesson) }

        LaunchedEffect(showEyeRestDialog) {
            while (!showEyeRestDialog) {
                kotlinx.coroutines.delay(1000L)
                activeUseSeconds++
                if (activeUseSeconds >= 15 * 60) {
                    if (isPlaying) {
                        mediaPlayerViewModel.togglePlayPause()
                    }
                    showEyeRestDialog = true
                }
            }
        }

        val appScope = rememberCoroutineScope()
        val zipPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                appScope.launch {
                    importDialogMessage = runCatching {
                        val res = container.coursePackageImporter.importZip(uri)
                        tprViewModel.loadAllWeekPlans()
                        homeViewModel.loadHomeData()
                        mediaResourceViewModel.loadAllMediaResources()
                        "导入成功：${res.subjectName}（${res.importedWeeks} 周 / ${res.importedDays} 天）"
                    }.getOrElse { e ->
                        "导入失败：${e.message ?: "未知格式错误"}"
                    }
                }
            }
        }

        val showMiniPlayer = uiState == PlaybackUiState.MINI &&
            currentMediaResource != null &&
            currentRoute != ROUTE_WEEK_LEARNING &&
            currentRoute != ROUTE_ACTIVITY_PILOT &&
            currentRoute != ROUTE_FARM_DIORAMA &&
            currentRoute != ROUTE_LESSON_COMPLETE &&
            currentRoute != ROUTE_MEDIA_PLAYER
        val miniPlayerHeightDp = 96.dp

        val transitionDuration = if (animationsEnabled) 260 else 0

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_MAIN,
                enterTransition = {
                    if (animationsEnabled) {
                        slideInHorizontally(
                            initialOffsetX = { fullWidth -> fullWidth / 4 },
                            animationSpec = tween(transitionDuration)
                        ) + fadeIn(animationSpec = tween(transitionDuration))
                    } else {
                        fadeIn(tween(0))
                    }
                },
                exitTransition = {
                    if (animationsEnabled) {
                        slideOutHorizontally(
                            targetOffsetX = { fullWidth -> -fullWidth / 6 },
                            animationSpec = tween(220)
                        ) + fadeOut(animationSpec = tween(180))
                    } else {
                        fadeOut(tween(0))
                    }
                },
                popEnterTransition = {
                    if (animationsEnabled) {
                        slideInHorizontally(
                            initialOffsetX = { fullWidth -> -fullWidth / 4 },
                            animationSpec = tween(240)
                        ) + fadeIn(animationSpec = tween(200))
                    } else {
                        fadeIn(tween(0))
                    }
                },
                popExitTransition = {
                    if (animationsEnabled) {
                        slideOutHorizontally(
                            targetOffsetX = { fullWidth -> fullWidth / 4 },
                            animationSpec = tween(220)
                        ) + fadeOut(animationSpec = tween(180))
                    } else {
                        fadeOut(tween(0))
                    }
                },
                modifier = Modifier.padding(
                    bottom = if (showMiniPlayer) miniPlayerHeightDp else 0.dp
                )
            ) {
                composable(ROUTE_MAIN) {
                    BackHandler(enabled = childProfile.isKidLockEnabled) {
                        parentGateTarget = "exit_app"
                    }
                    val pilotSnap = remember(currentRoute, childProfile.completedDatesIso.size) {
                        container.activitySessionStore.readSnapshot()
                    }
                    val recommendedPilotId = remember(pilotSnap, selectedPilotCourseKey) {
                        container.activityAssetRepository.resolveUnitIdForCourse(selectedPilotCourseKey, pilotSnap)
                    }
                    val recommendedPilotSpec = remember(recommendedPilotId) {
                        runCatching { container.activityAssetRepository.loadLessonSpec(recommendedPilotId) }.getOrNull()
                    }
                    val latestHandoff = pilotSnap.handoffCards.values.maxByOrNull { it.updatedAtMs }

                    HomeScreen(
                        homeViewModel = homeViewModel,
                        childProfile = childProfile,
                        onToggleKidLock = { profileStore.setKidLockEnabled(it) },
                        onStartLearning = {
                            tprViewModel.startTodayLesson()
                            navController.navigate(ROUTE_WEEK_LEARNING) {
                                launchSingleTop = true
                            }
                        },
                        onWeekPlanClick = {
                            navController.navigate(ROUTE_TPR_WEEK_PLANS) { launchSingleTop = true }
                        },
                        onMediaLibraryClick = {
                            navController.navigate(ROUTE_MEDIA_RESOURCES) { launchSingleTop = true }
                        },
                        onStickerBookClick = {
                            navController.navigate(ROUTE_STICKER_BOOK) { launchSingleTop = true }
                        },
                        onPearlCompanionClick = {
                            navController.navigate(ROUTE_PEARL_COMPANION) { launchSingleTop = true }
                        },
                        onSettingsClick = {
                            if (childProfile.isKidLockEnabled) {
                                parentGateTarget = "settings"
                            } else {
                                navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true }
                            }
                        },
                        pilotTitle = if (selectedPilotCourseKey == ActivityAssetRepository.COURSE_016) {
                            childProfile.farmJournal.recommend().title + " · 快乐农场"
                        } else {
                            recommendedPilotSpec?.title ?: "Hello Hello! · 今天谁来打招呼"
                        },
                        pilotPostureHint = if (selectedPilotCourseKey == ActivityAssetRepository.COURSE_016) {
                            childProfile.farmJournal.recommend().goal
                        } else {
                            recommendedPilotSpec?.postureAndProps ?: "坐着或站着都能玩 · 不用准备东西"
                        },
                        pilotHandoffHint = if (selectedPilotCourseKey == ActivityAssetRepository.COURSE_016)
                            childProfile.farmJournal.handoff() else latestHandoff?.nextSuggestion,
                        onOpenFarmBook = {
                            openFarmBook = true
                            navController.navigate(ROUTE_FARM_DIORAMA) { launchSingleTop = true }
                        },
                        pilotCourses = ActivityAssetRepository.ALL_PILOT_COURSES,
                        selectedPilotCourseKey = selectedPilotCourseKey,
                        onSelectPilotCourse = { selectedPilotCourseKey = it },
                        preferShortPilot = activePilotIsShort,
                        onTogglePreferShort = { useShort ->
                            activePilotIsShort = useShort
                            container.userPreferences.preferShortActivityLesson = useShort
                        },
                        onStartPilotPlay = { useShort ->
                            activePilotIsShort = useShort
                            container.userPreferences.preferShortActivityLesson = useShort
                            if (selectedPilotCourseKey == ActivityAssetRepository.COURSE_016) {
                                openFarmBook = false
                                navController.navigate(ROUTE_FARM_DIORAMA) {
                                    launchSingleTop = true
                                }
                            } else {
                                activePilotUnitId = recommendedPilotId
                                navController.navigate(ROUTE_ACTIVITY_PILOT) {
                                    launchSingleTop = true
                                }
                            }
                        }
                    )
                }

                composable(ROUTE_FARM_DIORAMA) {
                    FarmDioramaScreen(
                        initialCourseId = childProfile.farmJournal.recommend(),
                        openBook = openFarmBook,
                        profile = childProfile,
                        profileStore = profileStore,
                        assetRepository = container.activityAssetRepository,
                        mediaPlayerService = container.mediaPlayerService,
                        isEyeRestPaused = showEyeRestDialog,
                        onBackToHome = {
                            homeViewModel.loadHomeData()
                            navController.popBackStack()
                        }
                    )
                }

                composable(ROUTE_PEARL_COMPANION) {
                    PearlCompanionScreen(
                        profile = childProfile,
                        profileStore = profileStore,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_ACTIVITY_PILOT) {
                    ActivityPilotPlayerScreen(
                        activityUnitId = activePilotUnitId,
                        isShort = activePilotIsShort,
                        profile = childProfile,
                        profileStore = profileStore,
                        assetRepository = container.activityAssetRepository,
                        sessionStore = container.activitySessionStore,
                        mediaPlayerService = container.mediaPlayerService,
                        isEyeRestPaused = showEyeRestDialog,
                        onBackToHome = {
                            homeViewModel.loadHomeData()
                            navController.popBackStack()
                        }
                    )
                }

                composable(ROUTE_TPR_WEEK_PLANS) {
                    val weekPlans by tprViewModel.weekPlans.collectAsState()
                    val weekProgressMap by tprViewModel.weekProgressMap.collectAsState()
                    var selectedWeekPlan by remember { mutableStateOf<WeekPlan?>(null) }
                    WeekPlanListScreen(
                        weekPlans = weekPlans,
                        selectedWeekPlan = selectedWeekPlan,
                        weekProgressMap = weekProgressMap,
                        onWeekPlanClick = { selectedWeekPlan = it },
                        onStartWeek = { weekPlan ->
                            tprViewModel.startWeekPlan(weekPlan.id)
                            navController.navigate(ROUTE_WEEK_LEARNING)
                            selectedWeekPlan = null
                        },
                        onCloseDialog = { selectedWeekPlan = null },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_WEEK_LEARNING) { entry ->
                    val courseSessionViewModel: CourseSessionViewModel = viewModel(
                        viewModelStoreOwner = entry,
                        factory = remember(entry) { container.courseSessionViewModelFactory(entry) }
                    )
                    CoursePlayerScreen(
                        tprViewModel = tprViewModel,
                        courseSessionViewModel = courseSessionViewModel,
                        profileStore = profileStore,
                        mediaPlayerService = container.mediaPlayerService,
                        isEyeRestPaused = showEyeRestDialog,
                        onOpenDailyPlanDetail = { navController.navigate(ROUTE_DAILY_PLAN_DETAIL) },
                        onBack = { navController.popBackStack() },
                        onLessonComplete = { weekNo, dayNo, minutes ->
                            lastCompletedWeek = weekNo
                            lastCompletedDay = dayNo
                            lastStudyMinutes = minutes
                            homeViewModel.loadHomeData()
                            navController.navigate(ROUTE_LESSON_COMPLETE) {
                                popUpTo(ROUTE_WEEK_LEARNING) { inclusive = true }
                            }
                        }
                    )
                }

                composable(ROUTE_MEDIA_RESOURCES) {
                    val mediaResources by mediaResourceViewModel.mediaResources.collectAsState()
                    MediaResourceListScreen(
                        resources = mediaResources,
                        isKidLockEnabled = childProfile.isKidLockEnabled,
                        onResourceClick = { mediaResource, currentList ->
                            mediaPlayerViewModel.playFromList(currentList, mediaResource)
                            navController.navigate(ROUTE_MEDIA_PLAYER)
                        },
                        onToggleFavorite = { mediaResource ->
                            mediaResourceViewModel.toggleFavorite(mediaResource)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_STICKER_BOOK) {
                    StickerBookScreen(
                        childProfile = childProfile,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_LESSON_COMPLETE) {
                    val currentDailyPlan by tprViewModel.currentDailyPlan.collectAsState()
                    val currentWeekPlan by tprViewModel.currentWeekPlan.collectAsState()
                    LessonCompleteScreen(
                        weekNumber = lastCompletedWeek,
                        dayNumber = lastCompletedDay,
                        studyDuration = lastStudyMinutes,
                        stageId = currentWeekPlan?.stageId ?: childProfile.recommendedStageId,
                        onBackToHome = {
                            navController.navigate(ROUTE_MAIN) {
                                popUpTo(ROUTE_MAIN) { inclusive = true }
                            }
                        },
                        onOpenStickerBook = {
                            navController.navigate(ROUTE_STICKER_BOOK) {
                                popUpTo(ROUTE_MAIN) { inclusive = false }
                            }
                        },
                        onPracticeAgainTomorrow = currentDailyPlan?.let { dp ->
                            {
                                tprViewModel.extendDailyLearning(dp.id)
                                homeViewModel.loadHomeData()
                                navController.navigate(ROUTE_MAIN) {
                                    popUpTo(ROUTE_MAIN) { inclusive = true }
                                }
                            }
                        }
                    )
                }

                composable(ROUTE_SETTINGS) {
                    SettingsScreen(
                        profileStore = profileStore,
                        otaUpdateManager = container.otaUpdateManager,
                        contentPackManager = container.contentPackManager,
                        feedbackManager = container.feedbackManager,
                        userPreferences = container.userPreferences,
                        onBack = { navController.popBackStack() },
                        onClearData = {
                            tprViewModel.resetAllProgress {
                                homeViewModel.loadHomeData()
                            }
                        },
                        onLearningGoals = { navController.navigate(ROUTE_LEARNING_GOALS) },
                        onLearningReport = { navController.navigate(ROUTE_LEARNING_REPORT) },
                        onParentAdvisor = { navController.navigate(ROUTE_PARENT_ADVISOR) },
                        onImportCoursePackage = {
                            zipPickerLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                        },
                        onContentResourcesChanged = {
                            appScope.launch {
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    container.mediaResourceManager.refreshMediaResources()
                                }
                                mediaResourceViewModel.loadAllMediaResources()
                            }
                        }
                    )
                }

                composable(ROUTE_PARENT_ADVISOR) {
                    ParentAdvisorScreen(
                        initialAgeMonths = childProfile.babyAgeMonths,
                        pearlCompanion = childProfile.pearlCompanion,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_DAILY_PLAN_DETAIL) {
                    val dailyPlans by tprViewModel.dailyPlans.collectAsState()
                    val currentDailyPlan by tprViewModel.currentDailyPlan.collectAsState()
                    val dailyPlan = currentDailyPlan ?: dailyPlans.firstOrNull()
                    val mediaSegments by tprViewModel.dailyPlanDetailMediaSegments.collectAsState()
                    val coroutineScope = rememberCoroutineScope()

                    if (dailyPlan == null) {
                        Text("暂无每日计划")
                    } else {
                        LaunchedEffect(dailyPlan.id) {
                            tprViewModel.loadDailyPlanDetailMedia(context, dailyPlan)
                        }
                        DailyPlanDetailScreen(
                            dailyPlan = dailyPlan,
                            mediaSegments = mediaSegments,
                            onPlaySegment = { segment ->
                                coroutineScope.launch {
                                    val resource = tprViewModel.getMediaResourceForId(segment.mediaResourceId)
                                    if (resource != null) {
                                        mediaPlayerViewModel.playMediaSegmentFromResource(
                                            mediaResource = resource,
                                            startTime = segment.startTime,
                                            endTime = segment.endTime
                                        )
                                        navController.navigate(ROUTE_MEDIA_PLAYER)
                                    }
                                }
                            },
                            onComplete = {
                                coroutineScope.launch {
                                    val weekNo = tprViewModel.currentWeekPlan.value?.weekNumber ?: 1
                                    tprViewModel.completeDailyLearningAndWait(dailyPlan.weekPlanId, dailyPlan.id, 4)
                                    profileStore.recordLessonCompletion(
                                        starsAwarded = 3,
                                        stickerId = "sticker_w$weekNo"
                                    )
                                    homeViewModel.loadHomeData()
                                    lastCompletedWeek = weekNo
                                    lastCompletedDay = dailyPlan.dayNumber
                                    lastStudyMinutes = 4
                                    navController.navigate(ROUTE_LESSON_COMPLETE) {
                                        popUpTo(ROUTE_MAIN) { inclusive = false }
                                    }
                                }
                            },
                            onSkip = {
                                tprViewModel.skipDailyLearning(dailyPlan.id)
                                homeViewModel.loadHomeData()
                                navController.popBackStack()
                            },
                            onExtend = {
                                tprViewModel.extendDailyLearning(dailyPlan.id)
                                navController.popBackStack()
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                composable(ROUTE_MEDIA_PLAYER) {
                    BackHandler {
                        mediaPlayerViewModel.minimizePlayer()
                        navController.popBackStack()
                    }
                    val isPlayingLocal by mediaPlayerViewModel.isPlaying.collectAsState()
                    val currentPosition by mediaPlayerViewModel.currentPosition.collectAsState()
                    val duration by mediaPlayerViewModel.duration.collectAsState()
                    val playbackSpeed by mediaPlayerViewModel.playbackSpeed.collectAsState()
                    val volume by mediaPlayerViewModel.volume.collectAsState()
                    val mediaResource by mediaPlayerViewModel.currentMediaResource.collectAsState()
                    val isLoading by mediaPlayerViewModel.isLoading.collectAsState()
                    val error by mediaPlayerViewModel.error.collectAsState()
                    val timedText by mediaPlayerViewModel.timedText.collectAsState()
                    val songLyrics by mediaPlayerViewModel.songLyrics.collectAsState()
                    val player = mediaPlayerViewModel.getPlayer()

                    val current = mediaResource
                    if (current != null) {
                        when (current.type) {
                            MediaResource.Type.VIDEO -> VideoPlayerScreen(
                                title = current.name,
                                timedText = timedText,
                                songLyrics = songLyrics,
                                isPlaying = isPlayingLocal,
                                isLoading = isLoading,
                                errorMessage = error,
                                currentPosition = currentPosition,
                                duration = duration,
                                playbackSpeed = playbackSpeed,
                                volume = volume,
                                player = player,
                                onPlayPause = { mediaPlayerViewModel.togglePlayPause() },
                                onStop = { mediaPlayerViewModel.stopAndReset() },
                                onNext = { mediaPlayerViewModel.playNext() },
                                onPrevious = { mediaPlayerViewModel.playPrevious() },
                                onSeek = { progress ->
                                    mediaPlayerViewModel.seekTo((progress * duration).toLong())
                                },
                                onVolumeChange = { mediaPlayerViewModel.setVolume(it) },
                                onPlaybackSpeedChange = { mediaPlayerViewModel.setPlaybackSpeed(it) },
                                playbackMode = playbackMode,
                                onTogglePlaybackMode = { mediaPlayerViewModel.togglePlaybackMode() },
                                onShowPlaylist = { isPlaybackQueueDialogVisible = true },
                                onBack = {
                                    mediaPlayerViewModel.minimizePlayer()
                                    navController.popBackStack()
                                }
                            )
                            MediaResource.Type.AUDIO -> AudioPlayerScreen(
                                title = current.name,
                                timedText = timedText,
                                songLyrics = songLyrics,
                                isPlaying = isPlayingLocal,
                                isLoading = isLoading,
                                errorMessage = error,
                                currentPosition = currentPosition,
                                duration = duration,
                                playbackSpeed = playbackSpeed,
                                volume = volume,
                                onPlayPause = { mediaPlayerViewModel.togglePlayPause() },
                                onStop = { mediaPlayerViewModel.stopAndReset() },
                                onNext = { mediaPlayerViewModel.playNext() },
                                onPrevious = { mediaPlayerViewModel.playPrevious() },
                                onSeek = { progress ->
                                    mediaPlayerViewModel.seekTo((progress * duration).toLong())
                                },
                                onVolumeChange = { mediaPlayerViewModel.setVolume(it) },
                                onPlaybackSpeedChange = { mediaPlayerViewModel.setPlaybackSpeed(it) },
                                playbackMode = playbackMode,
                                onTogglePlaybackMode = { mediaPlayerViewModel.togglePlaybackMode() },
                                onShowPlaylist = { isPlaybackQueueDialogVisible = true },
                                onBack = {
                                    mediaPlayerViewModel.minimizePlayer()
                                    navController.popBackStack()
                                }
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("未选择媒体资源", fontFamily = PearlBodyFont)
                            PictureBookButton(
                                text = "返回",
                                onClick = { navController.popBackStack() }
                            )
                        }
                    }
                }

                composable(ROUTE_LEARNING_GOALS) {
                    LearningGoalsScreen(
                        userPreferences = container.userPreferences,
                        onBack = {
                            profileStore.refresh()
                            navController.popBackStack()
                        }
                    )
                }

                composable(ROUTE_LEARNING_REPORT) {
                    val weekPlan by tprViewModel.currentWeekPlan.collectAsState()
                    val weekPlans by tprViewModel.weekPlans.collectAsState()
                    var reportState by remember {
                        mutableStateOf(
                            WeeklyReport(
                                weekNumber = weekPlan?.weekNumber ?: 1,
                                studyDays = 0,
                                totalMinutes = 0,
                                vocabularyLearned = 0,
                                consecutiveDays = childProfile.consecutiveDays,
                                starsEarned = childProfile.totalStars,
                                completedWeekdayIndices = childProfile.completedWeekdaysInCurrentWeek(),
                                unlockedStickersCount = childProfile.unlockedStickers.size
                            )
                        )
                    }
                    LaunchedEffect(weekPlan?.id, weekPlans.size, childProfile) {
                        reportState = tprViewModel.loadWeeklyReport(childProfile)
                    }
                    LearningReportScreen(
                        userPreferences = container.userPreferences,
                        weeklyReport = reportState,
                        pearlCompanion = childProfile.pearlCompanion,
                        onBack = { navController.popBackStack() },
                        onShare = {
                            val shareText = "${childProfile.babyNickname}第 ${reportState.weekNumber} 周已完成 ${reportState.studyDays} 天 TPR 英语启蒙（共 ${reportState.totalMinutes} 分钟），累计收获 ${reportState.starsEarned} 颗星星！"
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, "分享学习周报"))
                            }
                        }
                    )
                }
            }

            MiniPlayerBar(
                isVisible = showMiniPlayer,
                resource = currentMediaResource,
                isPlaying = isPlaying,
                onTogglePlayPause = { mediaPlayerViewModel.togglePlayPause() },
                onClick = {
                    mediaPlayerViewModel.expandPlayer()
                    navController.navigate(ROUTE_MEDIA_PLAYER) { launchSingleTop = true }
                },
                playbackMode = playbackMode,
                onTogglePlaybackMode = { mediaPlayerViewModel.togglePlaybackMode() },
                onShowPlaylist = { isPlaybackQueueDialogVisible = true },
                onNext = { mediaPlayerViewModel.playNext() },
                onPrevious = { mediaPlayerViewModel.playPrevious() },
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            PlaybackQueueDialog(
                isVisible = isPlaybackQueueDialogVisible,
                queue = playbackQueue,
                onDismiss = { isPlaybackQueueDialogVisible = false },
                onSelectIndex = { mediaPlayerViewModel.playAt(it) }
            )

            importDialogMessage?.let { msg ->
                AlertDialog(
                    onDismissRequest = { importDialogMessage = null },
                    containerColor = PictureBookUiConstants.CARD_SURFACE,
                    title = { Text("课程包导入", fontFamily = PearlDisplayFont) },
                    text = { Text(msg, fontFamily = PearlBodyFont) },
                    confirmButton = {
                        TextButton(onClick = { importDialogMessage = null }) {
                            Text("确定", fontFamily = PearlDisplayFont)
                        }
                    }
                )
            }

            parentGateTarget?.let { target ->
                val (gateTitle, gateSubtitle) = when (target) {
                    "exit_app" -> "退出应用确认" to "当前处于儿童守护模式，如需退出 App 请完成家长验证："
                    "settings" -> "进入家长设置" to "设置页包含档案编辑与课程重置，请先完成家长验证："
                    else -> "解锁家长模式" to "解锁后可自由切换或跳过课堂流程，请先完成家长验证："
                }
                ParentGateDialog(
                    title = gateTitle,
                    subtitle = gateSubtitle,
                    onVerified = {
                        val action = target
                        parentGateTarget = null
                        when (action) {
                            "exit_app" -> onExitApp()
                            "settings" -> navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true }
                        }
                    },
                    onDismiss = { parentGateTarget = null }
                )
            }
            if (showEyeRestDialog) {
                EyeRestReminderDialog(
                    onRestComplete = {
                        activeUseSeconds = 0
                        showEyeRestDialog = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CompanionBackground(
    companion: PearlCompanionState,
    content: @Composable BoxScope.() -> Unit
) {
    CompositionLocalProvider(LocalPearlCompanion provides companion) {
        PictureBookBackground(content = content)
    }
}
