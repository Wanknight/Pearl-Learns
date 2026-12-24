package com.example.myapp.notifications

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

object DailyCourseTimeUtils {
    /**
     * 计算下一次提醒触发时间（epoch millis）。
     *
     * @param nowEpochMillis 当前时间（毫秒）
     * @param zoneId 时区（一般使用设备默认时区）
     * @param hourOfDay 触发小时（0-23）
     * @param minute 触发分钟（0-59）
     * @param minLeadMillis 最小提前量（毫秒）。用于闹钟触发后重排次日提醒，防止系统提前数秒唤醒导致同日重复触发。
     */
    fun nextTriggerEpochMillis(
        nowEpochMillis: Long,
        zoneId: ZoneId,
        hourOfDay: Int,
        minute: Int,
        minLeadMillis: Long = 0L
    ): Long {
        val safeHour = hourOfDay.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val now = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowEpochMillis), zoneId)
        val threshold = LocalDateTime.ofInstant(
            Instant.ofEpochMilli(nowEpochMillis + minLeadMillis.coerceAtLeast(0L)),
            zoneId
        )
        val todayTarget = now
            .withHour(safeHour)
            .withMinute(safeMinute)
            .withSecond(0)
            .withNano(0)
        val target = if (todayTarget.isAfter(threshold)) todayTarget else todayTarget.plusDays(1)
        return target.atZone(zoneId).toInstant().toEpochMilli()
    }

    fun formatTime(hourOfDay: Int, minute: Int): String {
        val h = hourOfDay.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        return String.format("%02d:%02d", h, m)
    }
}
