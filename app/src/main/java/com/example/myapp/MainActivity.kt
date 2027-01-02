package com.example.myapp

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.myapp.database.DatabaseInitializer
import com.example.myapp.media.viewmodel.MediaPlayerViewModel
import com.example.myapp.media.viewmodel.MediaResourceViewModel
import com.example.myapp.navigation.PearlAppShell
import com.example.myapp.tpr.viewmodel.HomeViewModel
import com.example.myapp.tpr.viewmodel.TprViewModel
import com.example.myapp.ui.theme.EnglishLearningAppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val ROUTE_MAIN = "main"
const val ROUTE_TPR_WEEK_PLANS = "tpr_week_plans"
const val ROUTE_WEEK_LEARNING = "week_learning"
const val ROUTE_ACTIVITY_PILOT = "activity_pilot"
const val ROUTE_FARM_DIORAMA = "farm_diorama"
const val ROUTE_DAILY_PLAN_DETAIL = "daily_plan_detail"
const val ROUTE_LESSON_COMPLETE = "lesson_complete"
const val ROUTE_MEDIA_RESOURCES = "media_resources"
const val ROUTE_MEDIA_PLAYER = "media_player"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_ONBOARDING = "onboarding"
const val ROUTE_LEARNING_GOALS = "learning_goals"
const val ROUTE_LEARNING_REPORT = "learning_report"
const val ROUTE_PARENT_ADVISOR = "parent_advisor"
const val ROUTE_STICKER_BOOK = "sticker_book"
const val ROUTE_PEARL_COMPANION = "pearl_companion"

const val ARG_MEDIA_RESOURCE = "media_resource"
const val ARG_WEEK_PLAN = "week_plan"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableImmersiveFullscreen()

        val appContainer = (applicationContext as EnglishAppApplication).container

        val tprViewModel = ViewModelProvider(this, appContainer.tprViewModelFactory)[TprViewModel::class.java]
        val homeViewModel = ViewModelProvider(this, appContainer.homeViewModelFactory)[HomeViewModel::class.java]
        val mediaResourceViewModel = ViewModelProvider(this, appContainer.mediaResourceViewModelFactory)[MediaResourceViewModel::class.java]
        val mediaPlayerViewModel = ViewModelProvider(this, appContainer.mediaPlayerViewModelFactory)[MediaPlayerViewModel::class.java]

        mediaPlayerViewModel.initializePlayer()
        mediaPlayerViewModel.loadLyrics(applicationContext)

        DatabaseInitializer.initializeDatabase(applicationContext)
        DatabaseInitializer.registerInitializationCallback {
            homeViewModel.loadHomeData()
            tprViewModel.loadAllWeekPlans()
            mediaResourceViewModel.loadAllMediaResources()

            lifecycleScope.launch {
                withContext(Dispatchers.IO) {
                    appContainer.mediaResourceManager.refreshMediaResources()
                }
                mediaResourceViewModel.loadAllMediaResources()
            }
        }

        setContent {
            EnglishLearningAppTheme {
                PearlAppShell(
                    container = appContainer,
                    homeViewModel = homeViewModel,
                    tprViewModel = tprViewModel,
                    mediaResourceViewModel = mediaResourceViewModel,
                    mediaPlayerViewModel = mediaPlayerViewModel,
                    onExitApp = { finish() }
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enableImmersiveFullscreen()
        }
    }

    private fun enableImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
