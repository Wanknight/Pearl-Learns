package com.example.myapp.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class DailyCourseTimeUtilsTest {
    @Test
    fun nextTriggerEpochMillis_returnsTodayWhenTargetAfterNow() {
        val zoneId = ZoneId.of("Asia/Shanghai")
        val now = java.time.LocalDateTime.of(2026, 1, 1, 10, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        val trigger = DailyCourseTimeUtils.nextTriggerEpochMillis(now, zoneId, 20, 0)
        val triggerLocal = java.time.Instant.ofEpochMilli(trigger).atZone(zoneId).toLocalDateTime()
        assertTrue(triggerLocal.year == 2026 && triggerLocal.monthValue == 1 && triggerLocal.dayOfMonth == 1)
        assertTrue(triggerLocal.hour == 20 && triggerLocal.minute == 0)
    }

    @Test
    fun nextTriggerEpochMillis_returnsTomorrowWhenTargetNotAfterNow() {
        val zoneId = ZoneId.of("Asia/Shanghai")
        val now = java.time.LocalDateTime.of(2026, 1, 1, 21, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        val trigger = DailyCourseTimeUtils.nextTriggerEpochMillis(now, zoneId, 20, 0)
        val triggerLocal = java.time.Instant.ofEpochMilli(trigger).atZone(zoneId).toLocalDateTime()
        assertTrue(triggerLocal.year == 2026 && triggerLocal.monthValue == 1 && triggerLocal.dayOfMonth == 2)
        assertTrue(triggerLocal.hour == 20 && triggerLocal.minute == 0)
    }

    @Test
    fun nextTriggerEpochMillis_advancesToTomorrowWhenWithinMinLeadWindow() {
        val zoneId = ZoneId.of("Asia/Shanghai")
        // Simulate Android waking the 20:00 alarm 5 seconds early at 19:59:55
        val now = java.time.LocalDateTime.of(2026, 1, 1, 19, 59, 55)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        val trigger = DailyCourseTimeUtils.nextTriggerEpochMillis(
            nowEpochMillis = now,
            zoneId = zoneId,
            hourOfDay = 20,
            minute = 0,
            minLeadMillis = 60_000L
        )
        val triggerLocal = java.time.Instant.ofEpochMilli(trigger).atZone(zoneId).toLocalDateTime()
        assertEquals(2, triggerLocal.dayOfMonth)
        assertEquals(20, triggerLocal.hour)
        assertEquals(0, triggerLocal.minute)
    }

    @Test
    fun formatTime_padsSingleDigits() {
        assertEquals("08:05", DailyCourseTimeUtils.formatTime(8, 5))
        assertEquals("20:00", DailyCourseTimeUtils.formatTime(20, 0))
    }
}
