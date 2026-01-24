package com.example.myapp.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.content.getSystemService
import java.time.ZoneId

object DailyCourseReminderScheduler {
    private const val PREFS_NAME = "daily_course_reminder"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_HOUR = "hour"
    private const val KEY_MINUTE = "minute"
    private const val DEFAULT_HOUR = 20
    private const val DEFAULT_MINUTE = 0
    private const val REQUEST_CODE = 2001

    /**
     * 启用每日课程提醒（默认每日 20:00）。
     */
    fun enable(context: Context, hourOfDay: Int = DEFAULT_HOUR, minute: Int = DEFAULT_MINUTE) {
        persist(context, enabled = true, hourOfDay = hourOfDay, minute = minute)
        scheduleOrUpdate(context)
    }

    /**
     * 关闭每日课程提醒。
     */
    fun disable(context: Context) {
        persist(context, enabled = false, hourOfDay = getHour(context), minute = getMinute(context))
        cancel(context)
    }

    /**
     * 重新调度（用于开机/应用升级后恢复提醒）。
     */
    fun scheduleOrUpdate(context: Context) {
        if (!isEnabled(context)) return
        val alarmManager = context.getSystemService<AlarmManager>() ?: return
        val pendingIntent = buildPendingIntent(context)

        val now = System.currentTimeMillis()
        val triggerAt = DailyCourseTimeUtils.nextTriggerEpochMillis(
            nowEpochMillis = now,
            zoneId = ZoneId.systemDefault(),
            hourOfDay = getHour(context),
            minute = getMinute(context)
        )

        alarmManager.cancel(pendingIntent)
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    /**
     * 取消当前已注册的提醒闹钟。
     */
    fun cancel(context: Context) {
        val alarmManager = context.getSystemService<AlarmManager>() ?: return
        val pendingIntent = buildPendingIntent(context)
        alarmManager.cancel(pendingIntent)
    }

    /**
     * 当前是否启用。
     */
    fun isEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_ENABLED, false)
    }

    fun getHour(context: Context): Int {
        return prefs(context).getInt(KEY_HOUR, DEFAULT_HOUR)
    }

    fun getMinute(context: Context): Int {
        return prefs(context).getInt(KEY_MINUTE, DEFAULT_MINUTE)
    }

    private fun persist(context: Context, enabled: Boolean, hourOfDay: Int, minute: Int) {
        prefs(context)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .putInt(KEY_HOUR, hourOfDay.coerceIn(0, 23))
            .putInt(KEY_MINUTE, minute.coerceIn(0, 59))
            .apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyCourseReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
