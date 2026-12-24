package com.example.myapp.notifications

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DailyCourseBootReceiver : BroadcastReceiver() {
    /**
     * 设备重启、应用更新、系统时间/时区变化或精准闹钟权限变更后，自动恢复已启用的每日打卡提醒。
     */
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action.orEmpty()
        val allowedActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
        if (action !in allowedActions) return
        DailyCourseReminderScheduler.ensureChannel(context)
        DailyCourseReminderScheduler.scheduleOrUpdate(context)
    }
}
