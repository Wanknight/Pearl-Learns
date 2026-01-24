package com.example.myapp.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DailyCourseBootReceiver : BroadcastReceiver() {
    /**
     * 设备重启或应用更新后，恢复已启用的每日提醒。
     */
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action.orEmpty()
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        DailyCourseReminderScheduler.scheduleOrUpdate(context)
    }
}

