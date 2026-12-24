package com.example.myapp.tpr.repository

import androidx.room.withTransaction
import com.example.myapp.database.AppDatabase
import com.example.myapp.database.DailyPlan
import com.example.myapp.database.DailyPlanMedia
import com.example.myapp.database.LearningProgress
import com.example.myapp.database.MediaSegment
import com.example.myapp.database.MediaResourceEntity
import com.example.myapp.database.WeekPlan
import com.example.myapp.tpr.mapping.TprClipMediaSeed

/**
 * TPR模块仓库类
 * 处理与数据库的交互，管理周计划、每日计划和学习进度的数据访问
 */
class TprRepository(private val database: AppDatabase) {
    // 周计划相关操作
    suspend fun insertWeekPlan(weekPlan: WeekPlan): Long {
        return database.weekPlanDao().insert(weekPlan)
    }
    
    suspend fun getAllWeekPlans(): List<WeekPlan> {
        return database.weekPlanDao().getAll()
    }

    suspend fun getWeekPlanById(id: Long): WeekPlan? {
        return database.weekPlanDao().getById(id)
    }
    
    suspend fun getWeekPlanByWeekNumber(weekNumber: Int): WeekPlan? {
        return database.weekPlanDao().getByWeekNumber(weekNumber)
    }

    suspend fun getWeekPlanByStageAndWeekNumber(subjectId: String, stageId: String, weekNumber: Int): WeekPlan? {
        return database.weekPlanDao().getBySubjectStageAndWeekNumber(subjectId, stageId, weekNumber)
    }
    
    suspend fun updateWeekPlan(weekPlan: WeekPlan) {
        database.weekPlanDao().update(weekPlan)
    }
    
    suspend fun updateWeekPlanLockStatus(id: Long, isLocked: Boolean) {
        database.weekPlanDao().updateLockStatus(id, isLocked)
    }

    // 每日计划相关操作
    suspend fun insertDailyPlan(dailyPlan: DailyPlan): Long {
        return database.dailyPlanDao().insert(dailyPlan)
    }
    
    suspend fun getDailyPlansByWeekPlanId(weekPlanId: Long): List<DailyPlan> {
        return database.dailyPlanDao().getByWeekPlanId(weekPlanId)
    }

    suspend fun getDailyPlanById(id: Long): DailyPlan? {
        return database.dailyPlanDao().getById(id)
    }
    
    suspend fun getDailyPlanByWeekPlanIdAndDayNumber(weekPlanId: Long, dayNumber: Int): DailyPlan? {
        return database.dailyPlanDao().getByWeekPlanIdAndDayNumber(weekPlanId, dayNumber)
    }
    
    // 每日计划媒体关联相关操作
    suspend fun getMediaSegmentsByDailyPlanId(dailyPlanId: Long): List<MediaSegment> {
        return database.dailyPlanMediaDao().getMediaSegmentsByDailyPlanId(dailyPlanId)
    }
    
    suspend fun getMediaSegmentIdsByDailyPlanId(dailyPlanId: Long): List<Long> {
        return database.dailyPlanMediaDao().getMediaSegmentIdsByDailyPlanId(dailyPlanId)
    }

    suspend fun getMediaSegmentCountByDailyPlanId(dailyPlanId: Long): Int {
        return database.dailyPlanMediaDao().getMediaSegmentCountByDailyPlanId(dailyPlanId)
    }

    suspend fun getMediaResourceEntityById(id: Long): MediaResourceEntity? {
        return database.mediaResourceDao().getById(id)
    }

    suspend fun ensureDailyPlanMediaFromSeeds(dailyPlanId: Long, seeds: List<TprClipMediaSeed>): List<MediaSegment> {
        return database.withTransaction {
            val dailyPlanMediaDao = database.dailyPlanMediaDao()
            val mediaResourceDao = database.mediaResourceDao()
            val mediaSegmentDao = database.mediaSegmentDao()

            dailyPlanMediaDao.deleteByDailyPlanId(dailyPlanId)

            for (seed in seeds.sortedBy { it.order }) {
                val mediaResourceId = ensureMediaResourceId(mediaResourceDao, seed)
                val startTime = seed.startMs.coerceAtLeast(0L)
                val endTime = if (seed.endMs > startTime && seed.endMs != Long.MAX_VALUE) {
                    seed.endMs
                } else if (seed.durationMs > 0 && seed.durationMs != Long.MAX_VALUE) {
                    startTime + seed.durationMs
                } else {
                    Long.MAX_VALUE
                }
                val existingSegment = mediaSegmentDao.getByResourceAndTimes(mediaResourceId, startTime, endTime)
                val mediaSegmentId = existingSegment?.id ?: mediaSegmentDao.insert(
                    MediaSegment(
                        mediaResourceId = mediaResourceId,
                        startTime = startTime,
                        endTime = endTime,
                        title = seed.title,
                        description = seed.description,
                        orderIndex = seed.order
                    )
                )
                dailyPlanMediaDao.insert(
                    DailyPlanMedia(
                        dailyPlanId = dailyPlanId,
                        mediaSegmentId = mediaSegmentId,
                        playOrder = seed.order,
                        commandKey = seed.commandKey,
                        stepType = "TEACHING",
                        modality = if (seed.type.equals("video", ignoreCase = true)) "VIDEO_CLIP" else "AUDIO_CLIP",
                        repetitionCount = 1,
                        pauseDuration = 0,
                        isRequired = true
                    )
                )
            }

            dailyPlanMediaDao.getMediaSegmentsByDailyPlanId(dailyPlanId)
        }
    }
    
    // 学习进度相关操作
    suspend fun insertLearningProgress(progress: LearningProgress): Long {
        return database.learningProgressDao().insert(progress)
    }
    
    suspend fun updateLearningProgress(progress: LearningProgress) {
        database.learningProgressDao().update(progress)
    }

    suspend fun getLearningProgressByWeekPlanId(weekPlanId: Long): List<LearningProgress> {
        return database.learningProgressDao().getByWeekPlanId(weekPlanId)
    }
    
    suspend fun getLatestLearningProgress(): LearningProgress? {
        return database.learningProgressDao().getLatestProgress()
    }

    suspend fun upsertTodayProgress(
        weekPlanId: Long,
        dailyPlanId: Long,
        studyDate: String,
        isCompleted: Boolean,
        isSkipped: Boolean,
        studyDuration: Int = 0,
        isExtended: Boolean = false
    ): LearningProgress = database.withTransaction {
        val dao = database.learningProgressDao()
        val existing = dao.getByWeekPlanIdAndDailyPlanId(weekPlanId, dailyPlanId)
            ?: dao.getByStudyDateAndDailyPlanId(studyDate, dailyPlanId)
        val now = System.currentTimeMillis()
        if (existing == null) {
            val progress = LearningProgress(
                weekPlanId = weekPlanId,
                dailyPlanId = dailyPlanId,
                isCompleted = isCompleted,
                isSkipped = isSkipped,
                studyDate = studyDate,
                studyDuration = studyDuration,
                isExtended = isExtended,
                createdAt = now,
                updatedAt = now
            )
            val id = dao.insert(progress)
            return@withTransaction progress.copy(id = id)
        }

        val updated = existing.copy(
            studyDate = studyDate,
            isCompleted = existing.isCompleted || isCompleted,
            isSkipped = if (isCompleted) false else (existing.isSkipped || isSkipped),
            studyDuration = if (isCompleted && studyDuration > 0) {
                maxOf(existing.studyDuration, studyDuration)
            } else {
                existing.studyDuration
            },
            isExtended = existing.isExtended || isExtended,
            updatedAt = now
        )
        dao.update(updated)
        updated
    }

    private suspend fun ensureMediaResourceId(dao: com.example.myapp.database.MediaResourceDao, seed: TprClipMediaSeed): Long {
        val existing = dao.getByPath(seed.uri)
        if (existing != null) {
            if (existing.subtitlePath != seed.vttUri && seed.vttUri != null) {
                dao.update(existing.copy(subtitlePath = seed.vttUri))
            }
            return existing.id
        }

        val seconds = when {
            seed.durationMs == Long.MAX_VALUE -> 0
            seed.durationMs <= 0 -> 0
            else -> (seed.durationMs / 1000L).toInt()
        }

        return dao.insert(
            MediaResourceEntity(
                title = seed.title,
                type = seed.type,
                path = seed.uri,
                duration = seconds,
                source = "TPR",
                theme = "TPR",
                stage = seed.stage,
                isFavorite = false,
                subtitlePath = seed.vttUri
            )
        )
    }

    // LessonViewModel 需要的方法

    suspend fun getLearningProgressByWeekAndDailyPlan(weekPlanId: Long, dailyPlanId: Long): LearningProgress? {
        return database.learningProgressDao().getByWeekPlanIdAndDailyPlanId(weekPlanId, dailyPlanId)
    }

    suspend fun completeDailyLearning(weekPlanId: Long, dailyPlanId: Long, studyDuration: Int = 0): LearningProgress {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        return upsertTodayProgress(
            weekPlanId = weekPlanId,
            dailyPlanId = dailyPlanId,
            studyDate = today,
            isCompleted = true,
            isSkipped = false,
            studyDuration = studyDuration
        )
    }

    suspend fun skipDailyLearning(weekPlanId: Long, dailyPlanId: Long): LearningProgress {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        return upsertTodayProgress(
            weekPlanId = weekPlanId,
            dailyPlanId = dailyPlanId,
            studyDate = today,
            isCompleted = false,
            isSkipped = true
        )
    }

    suspend fun resetAllProgress() = database.withTransaction {
        database.learningProgressDao().deleteAll()
        val weeks = database.weekPlanDao().getAll()
        for (week in weeks) {
            val shouldBeLocked = week.weekNumber > 1
            if (week.isLocked != shouldBeLocked) {
                database.weekPlanDao().updateLockStatus(week.id, shouldBeLocked)
            }
        }
    }
}
