package com.example.myapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import com.example.myapp.ui.theme.EnglishLearningAppTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

// 导航路由常量
const val ROUTE_MAIN = "main"
const val ROUTE_TPR_WEEK_PLANS = "tpr_week_plans"
const val ROUTE_WEEK_LEARNING = "week_learning"
const val ROUTE_DAILY_PLAN_DETAIL = "daily_plan_detail"
const val ROUTE_MEDIA_RESOURCES = "media_resources"
const val ROUTE_MEDIA_PLAYER = "media_player"

// 导航参数常量
const val ARG_MEDIA_TITLE = "media_title"
const val ARG_MEDIA_PATH = "media_path"
const val ARG_WEEK_PLAN = "week_plan"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 初始化数据库，添加默认数据
        DatabaseInitializer.initializeDatabase(this)
        
        // 获取数据库实例
        val database = AppDatabase.getInstance(this)
        
        // 创建Repository实例
        val tprRepository = TprRepository(database)
        val mediaResourceRepository = MediaResourceRepository(database)
        
        // 创建MediaResourceManager实例
        val mediaResourceManager = com.example.myapp.media.utils.MediaResourceManager(this)
        
        // 创建MediaPlayerService实例
        val mediaPlayerService = MediaPlayerService(this)
        
        // 创建ViewModel实例
        val tprViewModelFactory = TprViewModelFactory(tprRepository, mediaResourceManager)
        val tprViewModel = ViewModelProvider(this, tprViewModelFactory)[TprViewModel::class.java]
        
        val mediaResourceViewModelFactory = MediaResourceViewModelFactory(mediaResourceRepository, mediaResourceManager)
        val mediaResourceViewModel = ViewModelProvider(this, mediaResourceViewModelFactory)[MediaResourceViewModel::class.java]
        
        // 创建MediaPlayerViewModel实例
        val mediaPlayerViewModel = MediaPlayerViewModel(mediaPlayerService)
        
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
            }
        }
        
        setContent {
            EnglishLearningAppTheme {
                // 使用绘本风背景
                PictureBookBackground {
                    val navController = rememberNavController()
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
                                onResourceClick = { mediaResource ->
                                    // 导航到媒体播放器，传递媒体资源信息
                                    Log.d("MainActivity", "Media resource clicked: ${mediaResource.title}")
                                    navController.navigate(
                                        "$ROUTE_MEDIA_PLAYER?${ARG_MEDIA_TITLE}=${mediaResource.title}&${ARG_MEDIA_PATH}=${mediaResource.path}"
                                    )
                                }
                            )
                        }
                        composable(ROUTE_DAILY_PLAN_DETAIL) {
                            // 每日计划详情页面
                            // 这里需要从ViewModel获取实际数据
                            Text("每日计划详情页面")
                        }
                        composable("$ROUTE_MEDIA_PLAYER?${ARG_MEDIA_TITLE}={${ARG_MEDIA_TITLE}}&${ARG_MEDIA_PATH}={${ARG_MEDIA_PATH}}") { backStackEntry ->
                            // 获取导航参数
                            val mediaTitle = backStackEntry.arguments?.getString(ARG_MEDIA_TITLE) ?: "媒体播放器"
                            val mediaPath = backStackEntry.arguments?.getString(ARG_MEDIA_PATH) ?: ""
                            
                            // 初始化播放器
                            if (mediaPath.isNotEmpty()) {
                                mediaPlayerViewModel.initializePlayer()
                                mediaPlayerViewModel.playMedia(mediaPath)
                            }
                            
                            // 收集媒体播放器状态
                            val isPlaying by mediaPlayerViewModel.isPlaying.collectAsState()
                            val currentPosition by mediaPlayerViewModel.currentPosition.collectAsState()
                            val duration by mediaPlayerViewModel.duration.collectAsState()
                            
                            // 收集播放速度状态
                            val playbackSpeed by mediaPlayerViewModel.playbackSpeed.collectAsState()
                            
                            // 根据媒体类型选择不同的播放页面
                            val isVideo = mediaPath.endsWith(".mp4")
                            if (isVideo) {
                                // 视频播放页面
                                VideoPlayerScreen(
                                    title = mediaTitle,
                                    isPlaying = isPlaying,
                                    currentPosition = currentPosition,
                                    duration = duration,
                                    playbackSpeed = playbackSpeed,
                                    volume = 1.0f,
                                    player = null,
                                    onPlayPause = {
                                        mediaPlayerViewModel.togglePlayPause()
                                    },
                                    onStop = {
                                        mediaPlayerViewModel.stopPlayback()
                                    },
                                    onSeekForward = {
                                        mediaPlayerViewModel.seekForward(10000) // 快进10秒
                                    },
                                    onSeekBackward = {
                                        mediaPlayerViewModel.seekBackward(10000) // 快退10秒
                                    },
                                    onSeek = { /* 处理进度条拖动 */ },
                                    onVolumeChange = { volume ->
                                        mediaPlayerViewModel.setVolume(volume)
                                    },
                                    onPlaybackSpeedChange = { speed ->
                                        mediaPlayerViewModel.setPlaybackSpeed(speed)
                                    }
                                )
                            } else {
                                // 音频播放页面
                                AudioPlayerScreen(
                                    title = mediaTitle,
                                    isPlaying = isPlaying,
                                    currentPosition = currentPosition,
                                    duration = duration,
                                    playbackSpeed = playbackSpeed,
                                    volume = 1.0f,
                                    onPlayPause = {
                                        mediaPlayerViewModel.togglePlayPause()
                                    },
                                    onStop = {
                                        mediaPlayerViewModel.stopPlayback()
                                    },
                                    onSeekForward = {
                                        mediaPlayerViewModel.seekForward(10000) // 快进10秒
                                    },
                                    onSeekBackward = {
                                        mediaPlayerViewModel.seekBackward(10000) // 快退10秒
                                    },
                                    onSeek = { /* 处理进度条拖动 */ },
                                    onVolumeChange = { volume ->
                                        mediaPlayerViewModel.setVolume(volume)
                                    },
                                    onPlaybackSpeedChange = { speed ->
                                        mediaPlayerViewModel.setPlaybackSpeed(speed)
                                    }
                                )
                            }
                        }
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
            modifier = Modifier
                .padding(bottom = 16.dp)
        )
        
        // 绘本风格按钮 - 资源管理
        PictureBookButton(
            text = "资源管理",
            onClick = { navController.navigate(ROUTE_MEDIA_RESOURCES) },
            bgColor = PictureBookUiConstants.SECONDARY_COLOR
        )
    }
}
