package com.example.myapp.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.myapp.farm.FarmJournal
import com.example.myapp.farm.FarmVisit
import com.example.myapp.pearl.PearlCompanionState

class UserPreferences internal constructor(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )
    
    var hasCompletedOnboarding: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, value).apply()
    
    var fontSizeScale: Float
        get() = prefs.getFloat(KEY_FONT_SIZE_SCALE, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_FONT_SIZE_SCALE, value).apply()
    
    var isDarkMode: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_DARK_MODE, value).apply()
    
    var isEyeProtectionMode: Boolean
        get() = prefs.getBoolean(KEY_EYE_PROTECTION, false)
        set(value) = prefs.edit().putBoolean(KEY_EYE_PROTECTION, value).apply()

    var soundEffectsEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND_EFFECTS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_SOUND_EFFECTS_ENABLED, value).apply()

    var animationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_ANIMATIONS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ANIMATIONS_ENABLED, value).apply()

    var babyNickname: String
        get() = prefs.getString(KEY_BABY_NICKNAME, "小宝贝") ?: "小宝贝"
        set(value) = prefs.edit().putString(KEY_BABY_NICKNAME, value).apply()

    var babyAgeMonths: Int
        get() = prefs.getInt(KEY_BABY_AGE_MONTHS, 15)
        set(value) = prefs.edit().putInt(KEY_BABY_AGE_MONTHS, value).apply()

    var activeSubjectId: String
        get() = prefs.getString(KEY_ACTIVE_SUBJECT_ID, "english_tpr") ?: "english_tpr"
        set(value) = prefs.edit().putString(KEY_ACTIVE_SUBJECT_ID, value).apply()

    val completedStudyDatesIso: Set<String>
        get() = prefs.getStringSet(KEY_COMPLETED_STUDY_DATES, emptySet())?.toSet().orEmpty()

    val unlockedStickers: Set<String>
        get() = prefs.getStringSet(KEY_UNLOCKED_STICKERS, emptySet())?.toSet().orEmpty()

    fun recordStudyDateIso(dateIso: String) {
        if (dateIso.isBlank()) return
        val updated = (completedStudyDatesIso + dateIso).toSortedSet()
        prefs.edit().putStringSet(KEY_COMPLETED_STUDY_DATES, updated).apply()
    }

    fun unlockSticker(stickerId: String) {
        if (stickerId.isBlank()) return
        val updated = unlockedStickers + stickerId
        prefs.edit().putStringSet(KEY_UNLOCKED_STICKERS, updated).apply()
    }

    fun clearStudyHistory() {
        prefs.edit()
            .remove(KEY_COMPLETED_STUDY_DATES)
            .remove(KEY_UNLOCKED_STICKERS)
            .remove(KEY_FARM_JOURNAL)
            .remove(KEY_APPLIED_PILOT_REWARD_KEYS)
            .apply()
    }

    var preferShortActivityLesson: Boolean
        get() = prefs.getBoolean(KEY_PREFER_SHORT_ACTIVITY, false)
        set(value) = prefs.edit().putBoolean(KEY_PREFER_SHORT_ACTIVITY, value).apply()

    var otaManifestUrl: String
        get() = prefs.getString(KEY_OTA_MANIFEST_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_OTA_MANIFEST_URL, value.trim()).apply()

    var mediaManifestUrl: String
        get() = prefs.getString(KEY_MEDIA_MANIFEST_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_MEDIA_MANIFEST_URL, value.trim()).apply()

    var otaMirrorPrefix: String
        get() = prefs.getString(KEY_OTA_MIRROR_PREFIX, "") ?: ""
        set(value) = prefs.edit().putString(KEY_OTA_MIRROR_PREFIX, value.trim()).apply()

    /** 可选：开发者本机填入的 Fine-grained GitHub Token（仅限本机存储，用于应用内直推 Issue API） */
    var githubFeedbackToken: String
        get() = prefs.getString(KEY_GITHUB_FEEDBACK_TOKEN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_GITHUB_FEEDBACK_TOKEN, value.trim()).apply()

    var isKidLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_KID_LOCK_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_KID_LOCK_ENABLED, value).apply()
    
    var dailyGoalMinutes: Int
        get() = prefs.getInt(KEY_DAILY_GOAL_MINUTES, 10)
        set(value) = prefs.edit().putInt(KEY_DAILY_GOAL_MINUTES, value).apply()
    
    var weeklyGoalDays: Int
        get() = prefs.getInt(KEY_WEEKLY_GOAL_DAYS, 5)
        set(value) = prefs.edit().putInt(KEY_WEEKLY_GOAL_DAYS, value).apply()
    
    var totalVocabularyGoal: Int
        get() = prefs.getInt(KEY_TOTAL_VOCABULARY_GOAL, 100)
        set(value) = prefs.edit().putInt(KEY_TOTAL_VOCABULARY_GOAL, value).apply()
    
    var totalStars: Int
        get() = prefs.getInt(KEY_TOTAL_STARS, 0)
        set(value) = prefs.edit().putInt(KEY_TOTAL_STARS, value).apply()
    
    var consecutiveDays: Int
        get() = prefs.getInt(KEY_CONSECUTIVE_DAYS, 0)
        set(value) = prefs.edit().putInt(KEY_CONSECUTIVE_DAYS, value).apply()
    
    var lastStudyDate: Long
        get() = prefs.getLong(KEY_LAST_STUDY_DATE, 0)
        set(value) = prefs.edit().putLong(KEY_LAST_STUDY_DATE, value).apply()

    var curriculumSeedVersion: Int
        get() = prefs.getInt(KEY_CURRICULUM_SEED_VERSION, 0)
        set(value) = prefs.edit().putInt(KEY_CURRICULUM_SEED_VERSION, value).apply()
    
    fun addStars(count: Int) {
        totalStars = totalStars + count
    }
    
    fun updateConsecutiveDays() {
        val today = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis

        val lastDate = lastStudyDate
        if (lastDate == 0L) {
            consecutiveDays = 1
            lastStudyDate = today
            return
        }

        // 计算自然日差值，避免同一天重复累加以及隔天未重置的边界问题
        val oneDayMs = 24 * 60 * 60 * 1000L
        val diffDays = kotlin.math.round((today - lastDate).toDouble() / oneDayMs).toLong()

        when {
            diffDays == 0L -> {
                // 同一天再次学习，不重复增加连续天数
            }
            diffDays == 1L -> {
                consecutiveDays++
            }
            diffDays > 1L -> {
                consecutiveDays = 1
            }
        }

        lastStudyDate = today
    }
    
    /**
     * 原子同步提交陪玩奖励（单一 commit() 确认落盘，含 rewardKey 幂等去重，防止重放双倍加星）。
     * 返回 true 表示本次写入已确认落盘或已应用过该 rewardKey；false 表示磁盘写入失败。
     */
    @Synchronized
    fun commitPilotRewardIdempotent(
        rewardKey: String,
        starsAwarded: Int,
        stickerId: String?,
        studyDateIso: String,
        farmVisit: FarmVisit? = null
    ): Boolean {
        val applied = (prefs.getStringSet(KEY_APPLIED_PILOT_REWARD_KEYS, emptySet()) ?: emptySet()).toMutableSet()
        val awarded = rewardKey !in applied
        val editor = prefs.edit()
        if (farmVisit != null) {
            val journal = farmJournal
            if (journal.visits.any { it.id == farmVisit.id }) return true
            val visit = farmVisit.copy(stars = if (awarded && farmVisit.completed) starsAwarded else 0)
            val changed = journal.copy(
                visits = (listOf(visit) + journal.visits).take(100),
                discovered = journal.discovered + visit.metAnimals
            )
            editor.putString(KEY_FARM_JOURNAL, changed.encode())
            if (!visit.completed) return commitWithRollback(editor)
        } else if (!awarded) {
            return true
        }
        applied.add(rewardKey)
        val dates = completedStudyDatesIso.toMutableSet()
        if (studyDateIso.isNotBlank()) dates.add(studyDateIso)
        val stickers = unlockedStickers.toMutableSet()
        if (!stickerId.isNullOrBlank()) stickers.add(stickerId)
        val nextStars = totalStars + if (awarded) starsAwarded.coerceAtLeast(1) else 0
        val nextConsecutive = computeNextConsecutiveDays()
        val todayZeroMs = currentDayZeroMillis()
        return commitWithRollback(editor
            .putStringSet(KEY_APPLIED_PILOT_REWARD_KEYS, applied)
            .putInt(KEY_TOTAL_STARS, nextStars)
            .putStringSet(KEY_COMPLETED_STUDY_DATES, dates)
            .putStringSet(KEY_UNLOCKED_STICKERS, stickers)
            .putInt(KEY_CONSECUTIVE_DAYS, nextConsecutive)
            .putLong(KEY_LAST_STUDY_DATE, todayZeroMs))
    }

    val farmJournal: FarmJournal
        get() = FarmJournal.decode(prefs.getString(KEY_FARM_JOURNAL, null))

    val pearlCompanion: PearlCompanionState
        get() = PearlCompanionState.decode(prefs.getString(KEY_PEARL_COMPANION, null))

    @Synchronized
    fun editPearlCompanion(edit: (PearlCompanionState) -> PearlCompanionState?): Boolean {
        val next = edit(pearlCompanion) ?: return false
        return prefs.edit().putString(KEY_PEARL_COMPANION, next.encode()).commit()
    }

    @Synchronized
    fun editFarmJournal(edit: (FarmJournal) -> FarmJournal): Boolean {
        val old = farmJournal
        val next = edit(old)
        return old == next || commitWithRollback(prefs.edit().putString(KEY_FARM_JOURNAL, next.encode()))
    }

    // SharedPreferences mutates its process cache even on a failed disk write.
    // Restore that cache so a retry cannot mistake an uncommitted id for a receipt.
    private fun commitWithRollback(editor: SharedPreferences.Editor): Boolean {
        val rollback = prefs.edit()
            .putString(KEY_FARM_JOURNAL, prefs.getString(KEY_FARM_JOURNAL, null))
            .putStringSet(KEY_APPLIED_PILOT_REWARD_KEYS, prefs.getStringSet(KEY_APPLIED_PILOT_REWARD_KEYS, emptySet()))
            .putInt(KEY_TOTAL_STARS, totalStars)
            .putStringSet(KEY_COMPLETED_STUDY_DATES, completedStudyDatesIso)
            .putStringSet(KEY_UNLOCKED_STICKERS, unlockedStickers)
            .putInt(KEY_CONSECUTIVE_DAYS, consecutiveDays)
            .putLong(KEY_LAST_STUDY_DATE, lastStudyDate)
        if (editor.commit()) return true
        rollback.commit()
        return false
    }

    private fun currentDayZeroMillis(): Long = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun computeNextConsecutiveDays(): Int {
        val today = currentDayZeroMillis()
        val lastDate = lastStudyDate
        if (lastDate == 0L) return 1
        val oneDayMs = 24 * 60 * 60 * 1000L
        val diffDays = kotlin.math.round((today - lastDate).toDouble() / oneDayMs).toLong()
        return when {
            diffDays == 0L -> consecutiveDays.coerceAtLeast(1)
            diffDays == 1L -> consecutiveDays + 1
            else -> 1
        }
    }

    companion object {
        private const val PREFS_NAME = "user_preferences"
        private const val KEY_APPLIED_PILOT_REWARD_KEYS = "applied_pilot_reward_keys"
        private const val KEY_FARM_JOURNAL = "farm_journal_v1"
        private const val KEY_PEARL_COMPANION = "pearl_companion_v1"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_FONT_SIZE_SCALE = "font_size_scale"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_EYE_PROTECTION = "eye_protection"
        private const val KEY_SOUND_EFFECTS_ENABLED = "sound_effects_enabled"
        private const val KEY_ANIMATIONS_ENABLED = "animations_enabled"
        private const val KEY_BABY_NICKNAME = "baby_nickname"
        private const val KEY_BABY_AGE_MONTHS = "baby_age_months"
        private const val KEY_KID_LOCK_ENABLED = "kid_lock_enabled"
        private const val KEY_DAILY_GOAL_MINUTES = "daily_goal_minutes"
        private const val KEY_WEEKLY_GOAL_DAYS = "weekly_goal_days"
        private const val KEY_TOTAL_VOCABULARY_GOAL = "total_vocabulary_goal"
        private const val KEY_TOTAL_STARS = "total_stars"
        private const val KEY_CONSECUTIVE_DAYS = "consecutive_days"
        private const val KEY_LAST_STUDY_DATE = "last_study_date"
        private const val KEY_CURRICULUM_SEED_VERSION = "curriculum_seed_version"
        private const val KEY_ACTIVE_SUBJECT_ID = "active_subject_id"
        private const val KEY_COMPLETED_STUDY_DATES = "completed_study_dates_iso"
        private const val KEY_UNLOCKED_STICKERS = "unlocked_stickers"
        private const val KEY_PREFER_SHORT_ACTIVITY = "prefer_short_activity_lesson"
        private const val KEY_OTA_MANIFEST_URL = "ota_manifest_url"
        private const val KEY_MEDIA_MANIFEST_URL = "media_manifest_url"
        private const val KEY_OTA_MIRROR_PREFIX = "ota_mirror_prefix"
        private const val KEY_GITHUB_FEEDBACK_TOKEN = "github_feedback_token"
        
        @Volatile
        private var INSTANCE: UserPreferences? = null
        
        fun getInstance(context: Context): UserPreferences {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: UserPreferences(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
