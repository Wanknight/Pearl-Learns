package com.example.myapp.utils

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class UserPreferencesTest {
    private lateinit var userPreferences: UserPreferences
    private lateinit var fakePrefs: InMemorySharedPreferences

    @Before
    fun setup() {
        fakePrefs = InMemorySharedPreferences()
        userPreferences = UserPreferences(fakePrefs)
    }

    @Test
    fun defaultValues_areCorrect() {
        assertFalse(userPreferences.hasCompletedOnboarding)
        assertEquals(1.0f, userPreferences.fontSizeScale)
        assertFalse(userPreferences.isDarkMode)
        assertFalse(userPreferences.isEyeProtectionMode)
        assertEquals(10, userPreferences.dailyGoalMinutes)
        assertEquals(5, userPreferences.weeklyGoalDays)
        assertEquals(100, userPreferences.totalVocabularyGoal)
        assertEquals(0, userPreferences.totalStars)
        assertEquals(0, userPreferences.consecutiveDays)
    }

    @Test
    fun canSetOnboardingCompleted() {
        userPreferences.hasCompletedOnboarding = true
        assertTrue(userPreferences.hasCompletedOnboarding)
    }

    @Test
    fun canAddStars() {
        val initialStars = userPreferences.totalStars
        userPreferences.addStars(5)
        assertEquals(initialStars + 5, userPreferences.totalStars)
    }

    @Test
    fun canSetFontSizeScale() {
        userPreferences.fontSizeScale = 1.2f
        assertEquals(1.2f, userPreferences.fontSizeScale)
    }

    @Test
    fun canSetDailyGoal() {
        userPreferences.dailyGoalMinutes = 15
        assertEquals(15, userPreferences.dailyGoalMinutes)
    }

    @Test
    fun consecutiveDays_sameDayDoesNotDoubleIncrement() {
        userPreferences.updateConsecutiveDays()
        assertEquals(1, userPreferences.consecutiveDays)

        // 同一天再次调用不应重复累加
        userPreferences.updateConsecutiveDays()
        assertEquals(1, userPreferences.consecutiveDays)
    }

    @Test
    fun consecutiveDays_nextDayIncrementsAndGapResets() {
        val oneDayMs = 24 * 60 * 60 * 1000L
        val today = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis

        // 模拟昨天已连续学习 3 天
        userPreferences.consecutiveDays = 3
        userPreferences.lastStudyDate = today - oneDayMs
        userPreferences.updateConsecutiveDays()
        assertEquals(4, userPreferences.consecutiveDays)

        // 模拟间隔 2 天未学习，应重置为 1
        userPreferences.lastStudyDate = today - oneDayMs * 2
        userPreferences.updateConsecutiveDays()
        assertEquals(1, userPreferences.consecutiveDays)
    }
}

private class InMemorySharedPreferences : SharedPreferences {
    private val data = mutableMapOf<String, Any?>()

    override fun getAll(): MutableMap<String, *> = data.toMutableMap()
    override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        (data[key] as? Set<String>)?.toMutableSet() ?: defValues
    override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
    override fun contains(key: String?): Boolean = data.containsKey(key)
    override fun edit(): SharedPreferences.Editor = Editor()
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

    private inner class Editor : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        private var clearRequested = false

        override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
        override fun putStringSet(key: String?, values: MutableSet<String>?) = apply {
            if (key != null) pending[key] = values?.toSet()
        }
        override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
        override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
        override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
        override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
        override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
        override fun clear() = apply { clearRequested = true }

        override fun commit(): Boolean {
            apply()
            return true
        }

        override fun apply() {
            if (clearRequested) {
                data.clear()
                clearRequested = false
            }
            for ((k, v) in pending) {
                if (v == null) data.remove(k) else data[k] = v
            }
            pending.clear()
        }
    }
}
