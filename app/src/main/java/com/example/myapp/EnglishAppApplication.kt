package com.example.myapp

import android.app.Application
import com.example.myapp.core.AppContainer
import com.example.myapp.notifications.DailyCourseReminderScheduler
import com.example.myapp.ui.components.SoundEffectManager

class EnglishAppApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        SoundEffectManager.init(this)
        DailyCourseReminderScheduler.ensureChannel(this)
        DailyCourseReminderScheduler.scheduleOrUpdate(this)
    }
}
