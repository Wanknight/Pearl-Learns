package com.example.myapp.profile

import com.example.myapp.utils.UserPreferences
import com.example.myapp.farm.FarmJournal
import com.example.myapp.farm.FarmVisit
import com.example.myapp.farm.FarmOutcome
import com.example.myapp.pearl.PearlCompanionState
import com.example.myapp.pearl.PearlFriend
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ChildProfile(
    val babyNickname: String = "小珍珠",
    val babyAgeMonths: Int = 18,
    val activeSubjectId: String = "english_tpr",
    val hasCompletedOnboarding: Boolean = false,
    val isKidLockEnabled: Boolean = true,
    val isEyeProtectionMode: Boolean = false,
    val fontSizeScale: Float = 1.0f,
    val soundEffectsEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val dailyGoalMinutes: Int = 10,
    val weeklyGoalDays: Int = 5,
    val totalVocabularyGoal: Int = 100,
    val consecutiveDays: Int = 0,
    val totalStars: Int = 0,
    val completedDatesIso: Set<String> = emptySet(),
    val unlockedStickers: Set<String> = emptySet(),
    val farmJournal: FarmJournal = FarmJournal(),
    val pearlCompanion: PearlCompanionState = PearlCompanionState()
) {
    val recommendedStageId: String
        get() = when {
            babyAgeMonths < 18 -> "S1"
            babyAgeMonths <= 24 -> "S2"
            babyAgeMonths <= 36 -> "S3"
            else -> "S4"
        }

    fun isCompletedOnDate(dateIso: String): Boolean = completedDatesIso.contains(dateIso)

    fun completedWeekdaysInCurrentWeek(nowMillis: Long = System.currentTimeMillis()): Set<Int> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val offsetFromMonday = if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
        cal.add(Calendar.DAY_OF_YEAR, -offsetFromMonday)

        val hitIndices = mutableSetOf<Int>()
        for (idx in 0..6) {
            val iso = fmt.format(cal.time)
            if (completedDatesIso.contains(iso)) {
                hitIndices.add(idx)
            }
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return hitIndices
    }
}

class ChildProfileStore(
    private val preferences: UserPreferences
) {
    private val _profile = MutableStateFlow(readSnapshot())
    val profile: StateFlow<ChildProfile> = _profile.asStateFlow()

    fun refresh() {
        _profile.value = readSnapshot()
    }

    fun completeOnboarding(nickname: String? = null, ageMonths: Int? = null) {
        if (!nickname.isNullOrBlank()) {
            preferences.babyNickname = nickname.trim()
        }
        if (ageMonths != null && ageMonths in 6..84) {
            preferences.babyAgeMonths = ageMonths
        }
        preferences.hasCompletedOnboarding = true
        refresh()
    }

    fun updateChildIdentity(nickname: String, ageMonths: Int) {
        val cleanName = nickname.trim().ifBlank { "小宝贝" }.take(12)
        preferences.babyNickname = cleanName
        preferences.babyAgeMonths = ageMonths.coerceIn(6, 84)
        refresh()
    }

    fun setActiveSubject(subjectId: String) {
        if (subjectId.isNotBlank()) {
            preferences.activeSubjectId = subjectId.trim()
            refresh()
        }
    }

    fun setKidLockEnabled(enabled: Boolean) {
        preferences.isKidLockEnabled = enabled
        refresh()
    }

    fun setEyeProtectionMode(enabled: Boolean) {
        preferences.isEyeProtectionMode = enabled
        refresh()
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        preferences.soundEffectsEnabled = enabled
        refresh()
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        preferences.animationsEnabled = enabled
        refresh()
    }

    fun setFontSizeScale(scale: Float) {
        preferences.fontSizeScale = scale.coerceIn(0.85f, 1.35f)
        refresh()
    }

    fun updateGoals(dailyMinutes: Int, weeklyDays: Int, totalVocab: Int) {
        preferences.dailyGoalMinutes = dailyMinutes.coerceIn(3, 60)
        preferences.weeklyGoalDays = weeklyDays.coerceIn(1, 7)
        preferences.totalVocabularyGoal = totalVocab.coerceIn(10, 1000)
        refresh()
    }

    fun recordLessonCompletion(
        starsAwarded: Int,
        stickerId: String? = null,
        dateIso: String = todayIso()
    ) {
        preferences.updateConsecutiveDays()
        preferences.addStars(starsAwarded.coerceAtLeast(1))
        preferences.recordStudyDateIso(dateIso)
        if (!stickerId.isNullOrBlank()) {
            preferences.unlockSticker(stickerId)
        }
        refresh()
    }

    /**
     * 独立陪玩活动打卡（计入当日 `STUDY_DATE` 与连续天数，不发放正式日课星星或第 10 天贴纸）。
     */
    fun recordStudyDateOnly(dateIso: String = todayIso()) {
        preferences.updateConsecutiveDays()
        preferences.recordStudyDateIso(dateIso)
        refresh()
    }

    /**
     * 陪玩样板课完成激励（同步 commit + rewardKey 幂等确认；失败时返回 false，绝不虚报到账）。
     */
    fun recordPilotCompletion(
        starsAwarded: Int = 2,
        stickerId: String? = null,
        dateIso: String = todayIso(),
        rewardKey: String? = null
    ): Boolean {
        val ok = if (!rewardKey.isNullOrBlank()) {
            preferences.commitPilotRewardIdempotent(
                rewardKey = rewardKey,
                starsAwarded = starsAwarded,
                stickerId = stickerId,
                studyDateIso = dateIso
            )
        } else {
            preferences.updateConsecutiveDays()
            preferences.addStars(starsAwarded.coerceAtLeast(1))
            preferences.recordStudyDateIso(dateIso)
            if (!stickerId.isNullOrBlank()) {
                preferences.unlockSticker(stickerId)
            }
            true
        }
        if (ok) refresh()
        return ok
    }

    fun recordFarmVisit(visit: FarmVisit): Boolean {
        val saved = preferences.commitPilotRewardIdempotent(
            "pilot_farm_${visit.session}", 2, visit.course.badgeId, visit.date, visit
        )
        if (saved) refresh()
        return saved
    }

    fun observeFarm(visitId: String, stepId: String, outcome: FarmOutcome?): Boolean {
        val ok = preferences.editFarmJournal { it.updateObservation(visitId, stepId, outcome) }
        if (ok) refresh()
        return ok
    }

    fun discoverFarmAnimal(id: String): Boolean {
        val ok = preferences.editFarmJournal { it.copy(discovered = it.discovered + id) }
        if (ok) refresh()
        return ok
    }

    fun markFarmGuideSeen(guideId: String): Boolean {
        val ok = preferences.editFarmJournal { it.copy(seenGuides = it.seenGuides + guideId) }
        if (ok) refresh()
        return ok
    }

    fun selectPearlFriend(friend: PearlFriend) {
        if (preferences.editPearlCompanion { it.copy(friend = friend) }) refresh()
    }

    fun upgradePearlLevel(): Boolean {
        val ok = preferences.editPearlCompanion { it.upgradeLevel(preferences.totalStars) }
        if (ok) refresh()
        return ok
    }

    fun buyPearlItem(itemId: String): Boolean {
        val ok = preferences.editPearlCompanion { it.buyItem(itemId, preferences.totalStars) }
        if (ok) refresh()
        return ok
    }

    fun equipPearlItem(itemId: String): Boolean {
        val ok = preferences.editPearlCompanion { it.equipItem(itemId) }
        if (ok) refresh()
        return ok
    }

    fun resetProgress() {
        preferences.consecutiveDays = 0
        preferences.totalStars = 0
        preferences.lastStudyDate = 0L
        preferences.clearStudyHistory()
        refresh()
    }

    private fun readSnapshot(): ChildProfile {
        return ChildProfile(
            babyNickname = preferences.babyNickname,
            babyAgeMonths = preferences.babyAgeMonths,
            activeSubjectId = preferences.activeSubjectId,
            hasCompletedOnboarding = preferences.hasCompletedOnboarding,
            isKidLockEnabled = preferences.isKidLockEnabled,
            isEyeProtectionMode = preferences.isEyeProtectionMode,
            fontSizeScale = preferences.fontSizeScale,
            soundEffectsEnabled = preferences.soundEffectsEnabled,
            animationsEnabled = preferences.animationsEnabled,
            dailyGoalMinutes = preferences.dailyGoalMinutes,
            weeklyGoalDays = preferences.weeklyGoalDays,
            totalVocabularyGoal = preferences.totalVocabularyGoal,
            consecutiveDays = preferences.consecutiveDays,
            totalStars = preferences.totalStars,
            completedDatesIso = preferences.completedStudyDatesIso,
            unlockedStickers = preferences.unlockedStickers,
            farmJournal = preferences.farmJournal,
            pearlCompanion = preferences.pearlCompanion
        )
    }

    companion object {
        fun todayIso(now: Date = Date()): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
        }
    }
}
