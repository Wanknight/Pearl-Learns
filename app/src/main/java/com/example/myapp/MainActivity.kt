package com.example.myapp

import android.Manifest
import android.os.Bundle
import android.os.Build
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import android.util.Log
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import com.example.myapp.database.AppDatabase
import com.example.myapp.database.DatabaseInitializer
import com.example.myapp.media.ui.AudioPlayerScreen
import com.example.myapp.media.ui.MediaResourceListScreen
import com.example.myapp.media.ui.VideoPlayerScreen
import com.example.myapp.media.ui.MiniPlayerBar
import com.example.myapp.media.ui.PlaybackQueueDialog
import com.example.myapp.media.viewmodel.PlaybackUiState
import com.example.myapp.media.viewmodel.PlaybackMode
import com.example.myapp.database.WeekPlan
import com.example.myapp.media.repository.MediaResourceRepository
import com.example.myapp.media.service.MediaPlayerService
import com.example.myapp.media.viewmodel.MediaPlayerViewModel
import com.example.myapp.media.viewmodel.MediaResourceViewModel
import com.example.myapp.tpr.ui.DailyPlanDetailScreen
import com.example.myapp.tpr.ui.WeekLearningScreen
import com.example.myapp.tpr.ui.WeekPlanListScreen
import com.example.myapp.tpr.repository.TprRepository
import com.example.myapp.tpr.viewmodel.TprViewModel
import com.example.myapp.ui.components.PictureBookBackground
import com.example.myapp.ui.components.PictureBookButton
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.model.MediaResource
import com.example.myapp.ui.theme.EnglishLearningAppTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import com.example.myapp.notifications.DailyCourseReminderScheduler

// 导航路由常量
const val ROUTE_MAIN = "main"
const val ROUTE_TPR_WEEK_PLANS = "tpr_week_plans"
const val ROUTE_WEEK_LEARNING = "week_learning"
const val ROUTE_DAILY_PLAN_DETAIL = "daily_plan_detail"
const val ROUTE_MEDIA_RESOURCES = "media_resources"
const val ROUTE_MEDIA_PLAYER = "media_player"

// 导航参数常量
const val ARG_MEDIA_RESOURCE = "media_resource"
const val ARG_WEEK_PLAN = "week_plan"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
            }
        }
        
        // 初始化数据库，添加默认数据
        DatabaseInitializer.initializeDatabase(this)
        
        // 获取数据库实例
        val database = AppDatabase.getInstance(this)
        
        // 创建Repository实例
        val tprRepository = TprRepository(database)
        val mediaResourceRepository = MediaResourceRepository(database)
        
        // 创建MediaResourceManager实例
        val mediaResourceManager = com.example.myapp.media.utils.MediaResourceManager(this)
        
        // 获取MediaPlayerService实例
        val mediaPlayerService = MediaPlayerService.getInstance(this)
        
        // 创建ViewModel实例
        val tprViewModelFactory = TprViewModelFactory(tprRepository, mediaResourceManager)
        val tprViewModel = ViewModelProvider(this, tprViewModelFactory)[TprViewModel::class.java]
        
        val mediaResourceViewModelFactory = MediaResourceViewModelFactory(mediaResourceRepository, mediaResourceManager)
        val mediaResourceViewModel = ViewModelProvider(this, mediaResourceViewModelFactory)[MediaResourceViewModel::class.java]
        
        // 创建MediaPlayerViewModel实例
        val mediaPlayerViewModel = MediaPlayerViewModel(mediaPlayerService)
        mediaPlayerViewModel.initializePlayer()
        
        // 注册数据库初始化完成回调
        DatabaseInitializer.registerInitializationCallback {
            Log.d("MainActivity", "Database initialized, loading data...")
            // 数据库初始化完成后加载数据
            tprViewModel.loadAllWeekPlans()
            mediaResourceViewModel.loadAllMediaResources()
            
            // 刷新媒体资源列表，确保资源提取完成后能获取到最新的资源
            lifecycleScope.launch {
                Log.d("MainActivity", "Refreshing media resources...")
                mediaResourceManager.refreshMediaResources()
                Log.d("MainActivity", "Media resources refreshed")
                mediaResourceViewModel.loadAllMediaResources()
            }
        }
        
        setContent {
            EnglishLearningAppTheme {
                // 使用绘本风背景
                PictureBookBackground {
                    val navController = rememberNavController()
                    val uiState by mediaPlayerViewModel.uiState.collectAsState()
                    val currentMediaResource by mediaPlayerViewModel.currentMediaResource.collectAsState()
                    val isPlaying by mediaPlayerViewModel.isPlaying.collectAsState()
                    val playbackQueue by mediaPlayerViewModel.playbackQueue.collectAsState()
                    val playbackMode by mediaPlayerViewModel.playbackMode.collectAsState()
                    var isPlaybackQueueDialogVisible by remember { mutableStateOf(false) }

                    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_MAIN
                        ) {
                            composable(ROUTE_MAIN) {
                                MainScreen(navController)
                            }
                            composable(ROUTE_TPR_WEEK_PLANS) {
                                // 收集周计划数据
                                val weekPlans by tprViewModel.weekPlans.collectAsState()
                                var selectedWeekPlan by remember { mutableStateOf<WeekPlan?>(null) }
                                WeekPlanListScreen(
                                    weekPlans = weekPlans,
                                    selectedWeekPlan = selectedWeekPlan,
                                    onWeekPlanClick = { weekPlan ->
                                        selectedWeekPlan = weekPlan
                                    },
                                    onStartWeek = { weekPlan ->
                                        // 导航到周详细学习页面
                                        Log.d("MainActivity", "Start week plan: ${weekPlan.weekNumber}")
                                        navController.navigate(ROUTE_WEEK_LEARNING)
                                        selectedWeekPlan = null
                                    },
                                    onCloseDialog = {
                                        selectedWeekPlan = null
                                    }
                                )
                            }
                            
                            composable(ROUTE_WEEK_LEARNING) {
                                // 学习周计划页面
                                WeekLearningScreen()
                            }
                            composable(ROUTE_MEDIA_RESOURCES) {
                                // 收集媒体资源数据
                                val mediaResources by mediaResourceViewModel.mediaResources.collectAsState()
                                MediaResourceListScreen(
                                    resources = mediaResources,
                                    onResourceClick = { mediaResource, currentList ->
                                        // 导航到媒体播放器，传递媒体资源信息
                                        Log.d("MainActivity", "Media resource clicked: ${mediaResource.name}")
                                        // 直接传递完整的MediaResource对象到ViewModel，避免复杂的序列化
                                        mediaPlayerViewModel.playFromList(currentList, mediaResource)
                                        // 导航到播放页面
                                        navController.navigate(ROUTE_MEDIA_PLAYER)
                                    },
                                    onToggleFavorite = { mediaResource ->
                                        mediaResourceViewModel.toggleFavorite(mediaResource)
                                    }
                                )
                            }
                            composable(ROUTE_DAILY_PLAN_DETAIL) {
                                // 每日计划详情页面
                                // 这里需要从ViewModel获取实际数据
                                Text("每日计划详情页面")
                            }
                            composable(ROUTE_MEDIA_PLAYER) { 
                                // 收集媒体播放器状态
                                val isPlayingLocal by mediaPlayerViewModel.isPlaying.collectAsState()
                                val currentPosition by mediaPlayerViewModel.currentPosition.collectAsState()
                                val duration by mediaPlayerViewModel.duration.collectAsState()
                                val playbackSpeed by mediaPlayerViewModel.playbackSpeed.collectAsState()
                                val volume by mediaPlayerViewModel.volume.collectAsState()
                                val currentMediaResourceLocal by mediaPlayerViewModel.currentMediaResource.collectAsState()
                                val isLoading by mediaPlayerViewModel.isLoading.collectAsState()
                                val error by mediaPlayerViewModel.error.collectAsState()
                                val timedText by mediaPlayerViewModel.timedText.collectAsState()
                                
                                // 获取ExoPlayer实例
                                val player = mediaPlayerViewModel.getPlayer()
                                
                                // 获取当前播放的媒体资源
                                val mediaResource = currentMediaResourceLocal
                                
                                if (mediaResource != null) {
                                    // 根据媒体类型选择不同的播放页面
                                    when (mediaResource.type) {
                                        MediaResource.Type.VIDEO -> {
                                            // 视频播放页面
                                            VideoPlayerScreen(
                                                title = mediaResource.name,
                                                timedText = timedText,
                                                isPlaying = isPlayingLocal,
                                                isLoading = isLoading,
                                                errorMessage = error,
                                                currentPosition = currentPosition,
                                                duration = duration,
                                                playbackSpeed = playbackSpeed,
                                                volume = volume,
                                                player = player,
                                                onPlayPause = {
                                                    mediaPlayerViewModel.togglePlayPause()
                                                },
                                                onStop = {
                                                    mediaPlayerViewModel.stopAndReset()
                                                },
                                                onNext = { mediaPlayerViewModel.playNext() },
                                                onPrevious = { mediaPlayerViewModel.playPrevious() },
                                                onSeek = { progress ->
                                                    // 处理进度条拖动
                                                    val newPosition = (progress * duration).toLong()
                                                    mediaPlayerService.seekTo(newPosition)
                                                },
                                                onVolumeChange = { newVolume ->
                                                    mediaPlayerViewModel.setVolume(newVolume)
                                                },
                                                onPlaybackSpeedChange = { speed ->
                                                    mediaPlayerViewModel.setPlaybackSpeed(speed)
                                                },
                                                playbackMode = playbackMode,
                                                onTogglePlaybackMode = { mediaPlayerViewModel.togglePlaybackMode() },
                                                onShowPlaylist = { isPlaybackQueueDialogVisible = true },
                                                onBack = {
                                                    mediaPlayerViewModel.minimizePlayer()
                                                    navController.popBackStack()
                                                }
                                            )
                                        }
                                        MediaResource.Type.AUDIO -> {
                                            // 音频播放页面
                                            AudioPlayerScreen(
                                                title = mediaResource.name,
                                                timedText = timedText,
                                                isPlaying = isPlayingLocal,
                                                isLoading = isLoading,
                                                errorMessage = error,
                                                currentPosition = currentPosition,
                                                duration = duration,
                                                playbackSpeed = playbackSpeed,
                                                volume = volume,
                                                onPlayPause = {
                                                    mediaPlayerViewModel.togglePlayPause()
                                                },
                                                onStop = {
                                                    mediaPlayerViewModel.stopAndReset()
                                                },
                                                onNext = { mediaPlayerViewModel.playNext() },
                                                onPrevious = { mediaPlayerViewModel.playPrevious() },
                                                onSeek = { progress ->
                                                    // 处理进度条拖动
                                                    val newPosition = (progress * duration).toLong()
                                                    mediaPlayerService.seekTo(newPosition)
                                                },
                                                onVolumeChange = { newVolume ->
                                                    mediaPlayerViewModel.setVolume(newVolume)
                                                },
                                                onPlaybackSpeedChange = { speed ->
                                                    mediaPlayerViewModel.setPlaybackSpeed(speed)
                                                },
                                                playbackMode = playbackMode,
                                                onTogglePlaybackMode = { mediaPlayerViewModel.togglePlaybackMode() },
                                                onShowPlaylist = { isPlaybackQueueDialogVisible = true },
                                                onBack = {
                                                    mediaPlayerViewModel.minimizePlayer()
                                                    navController.popBackStack()
                                                }
                                            )
                                        }
                                    }
                                } else {
                                    // 如果没有媒体资源，显示错误信息
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("未选择媒体资源")
                                        PictureBookButton(
                                            text = "返回",
                                            onClick = { navController.popBackStack() }
                                        )
                                    }
                                }
                            }
                        }

                        // 迷你播放条 - 仅在非详情页且有资源播放时显示
                        MiniPlayerBar(
                            isVisible = uiState == PlaybackUiState.MINI,
                            resource = currentMediaResource,
                            isPlaying = isPlaying,
                            onTogglePlayPause = { mediaPlayerViewModel.togglePlayPause() },
                            onClick = { 
                                mediaPlayerViewModel.expandPlayer()
                                navController.navigate(ROUTE_MEDIA_PLAYER)
                            },
                            playbackMode = playbackMode,
                            onTogglePlaybackMode = { mediaPlayerViewModel.togglePlaybackMode() },
                            onShowPlaylist = { isPlaybackQueueDialogVisible = true },
                            onNext = { mediaPlayerViewModel.playNext() },
                            onPrevious = { mediaPlayerViewModel.playPrevious() },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                        )

                        PlaybackQueueDialog(
                            isVisible = isPlaybackQueueDialogVisible,
                            queue = playbackQueue,
                            onDismiss = { isPlaybackQueueDialogVisible = false },
                            onSelectIndex = { mediaPlayerViewModel.playAt(it) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * TPR ViewModel工厂类
 */
class TprViewModelFactory(
    private val repository: TprRepository,
    private val mediaResourceManager: com.example.myapp.media.utils.MediaResourceManager
) : ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TprViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TprViewModel(repository, mediaResourceManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

/**
 * 媒体资源ViewModel工厂类
 */
class MediaResourceViewModelFactory(
    private val repository: MediaResourceRepository,
    private val mediaResourceManager: com.example.myapp.media.utils.MediaResourceManager
) : ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MediaResourceViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MediaResourceViewModel(repository, mediaResourceManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

/**
 * 主界面 - 绘本风格
 */
@Composable
fun MainScreen(navController: NavHostController) {
    val context = LocalContext.current
    var dailyEnabled by remember { mutableStateOf(DailyCourseReminderScheduler.isEnabled(context)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 绘本标题（手绘字体+纸纹）
        Text(
            text = "英语启蒙软件",
            fontSize = 28.sp,
            color = PictureBookUiConstants.TEXT_COLOR,
            fontFamily = FontFamily.Cursive,
            modifier = Modifier.padding(24.dp)
        )
        
        // 绘本风格按钮 - TPR阶段教学
        PictureBookButton(
            text = "TPR阶段教学",
            onClick = { navController.navigate(ROUTE_TPR_WEEK_PLANS) },
            iconPainter = painterResource(id = R.drawable.ic_tpr_teaching),
            modifier = Modifier
                .width(200.dp)
                .padding(bottom = 16.dp)
        )
        
        // 绘本风格按钮 - 资源管理
        PictureBookButton(
            text = "资源管理",
            onClick = { navController.navigate(ROUTE_MEDIA_RESOURCES) },
            iconPainter = painterResource(id = R.drawable.ic_media_resources),
            bgColor = PictureBookUiConstants.SECONDARY_COLOR,
            modifier = Modifier.width(200.dp)
        )

        PictureBookButton(
            text = if (dailyEnabled) stringResource(id = R.string.daily_course_toggle_disable) else stringResource(id = R.string.daily_course_toggle_enable),
            onClick = {
                if (dailyEnabled) {
                    DailyCourseReminderScheduler.disable(context)
                } else {
                    DailyCourseReminderScheduler.enable(context)
                }
                dailyEnabled = !dailyEnabled
            },
            iconPainter = painterResource(id = R.drawable.ic_daily_plan),
            bgColor = PictureBookUiConstants.PRIMARY_COLOR,
            modifier = Modifier
                .width(200.dp)
                .padding(top = 16.dp)
        )
    }
}
