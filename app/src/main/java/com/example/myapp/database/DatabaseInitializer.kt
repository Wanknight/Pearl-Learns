package com.example.myapp.database

import android.content.Context
import android.content.res.Resources
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.myapp.model.MediaResource
import com.example.myapp.tpr.config.Stage1WeekSeeds
import com.example.myapp.tpr.mapping.TprClipMapping
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * 数据库初始化类
 * 负责在应用启动时初始化数据库，添加默认数据
 */
class DatabaseInitializer {
    companion object {
        private const val TAG = "DatabaseInitializer"
        private const val CURRICULUM_SEED_VERSION = 3
        private val mutex = Mutex()
        private val callbackLock = Any()
        @Volatile
        private var isInitialized = false
        @Volatile
        private var isInitializing = false
        private val initializationCallbacks = mutableListOf<() -> Unit>()
        
        /**
         * 初始化数据库，添加默认数据
         */
        fun initializeDatabase(context: Context) {
            // 检查是否正在初始化或已经初始化
            if (isInitializing || isInitialized) {
                Log.d(TAG, "Database initialization already in progress or completed")
                return
            }
            
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    mutex.withLock {
                        isInitializing = true
                        Log.d(TAG, "Starting database initialization")
                        
                        val database = AppDatabase.getInstance(context)

                        // 0. 幂等初始化默认学科与阶段（支持多学科路线扩展）
                        ensureDefaultSubjectsAndStages(database)
                        
                        // 1. 初始化/校准周计划数据（支持多阶段标准单元与增量校准）
                        Log.d(TAG, "Checking week plans...")
                        syncCalibratedCurriculum(database, context)

                        // 2. 初始化与补齐媒体资源数据
                        Log.d(TAG, "Checking media resources...")
                        ensureDefaultMediaResources(database)
                        
                        isInitialized = true
                        isInitializing = false
                        Log.d(TAG, "Database initialized successfully")
                    }
                    // 在释放 mutex 后于主线程派发回调，避免与注册线程竞争锁
                    val callbacksToRun = synchronized(callbackLock) {
                        val copy = initializationCallbacks.toList()
                        initializationCallbacks.clear()
                        copy
                    }
                    withContext(Dispatchers.Main) {
                        Log.d(TAG, "Notifying ${callbacksToRun.size} initialization callbacks")
                        callbacksToRun.forEach { it() }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to initialize database: ${e.message}", e)
                    isInitializing = false
                    val callbacksToRun = synchronized(callbackLock) {
                        val copy = initializationCallbacks.toList()
                        initializationCallbacks.clear()
                        copy
                    }
                    withContext(Dispatchers.Main) {
                        Log.d(TAG, "Notifying ${callbacksToRun.size} initialization callbacks about failure")
                        callbacksToRun.forEach { it() }
                    }
                }
            }
        }
        
        /**
         * 检查数据库是否已初始化
         */
        fun isDatabaseInitialized(): Boolean = isInitialized
        
        /**
         * 注册初始化完成回调
         */
        fun registerInitializationCallback(callback: () -> Unit) {
            val shouldRunImmediately = synchronized(callbackLock) {
                if (isInitialized) {
                    true
                } else {
                    initializationCallbacks.add(callback)
                    false
                }
            }
            if (shouldRunImmediately) {
                CoroutineScope(Dispatchers.Main).launch {
                    callback()
                }
            }
        }
        
        /**
         * 幂等初始化默认学科与能力阶段
         */
        private suspend fun ensureDefaultSubjectsAndStages(database: AppDatabase) {
            val subjectDao = database.subjectDao()
            if (subjectDao.getById("english_tpr") == null) {
                subjectDao.insert(
                    SubjectEntity(
                        subjectId = "english_tpr",
                        name = "英语启蒙 · TPR",
                        description = "基于TPR全身反应法的儿童英语启蒙路线",
                        iconKey = "english",
                        isEnabled = true,
                        sortOrder = 0
                    )
                )
            }

            val stageDao = database.stageDao()
            val existingStages = stageDao.getBySubjectSync("english_tpr")
            if (existingStages.isEmpty()) {
                stageDao.insertAll(
                    listOf(
                        StageEntity("S1", "english_tpr", "萌芽期", 1, "VIDEO_ASSISTED", 12, 18, "一首一单元 · 建立英语指令与身体动作条件反射"),
                        StageEntity("S2", "english_tpr", "联动期", 2, "AUDIO_FIRST", 18, 24, "脱离视频辅助，听组合指令与反义词即反应"),
                        StageEntity("S3", "english_tpr", "爆发期", 3, "INTERACTIVE", 25, 36, "角色扮演、动物拟声与数量倒数主动开口"),
                        StageEntity("S4", "english_tpr", "表达期", 4, "INTERACTIVE", 37, 48, "多指令组合、自主跟唱与日常句型表达")
                    )
                )
            } else {
                val s3 = existingStages.firstOrNull { it.stageId == "S3" }
                val s4 = existingStages.firstOrNull { it.stageId == "S4" }
                if (s3 != null && s3.name != "爆发期") {
                    stageDao.insertAll(
                        listOfNotNull(
                            s3.copy(name = "爆发期", ageRangeMinMonths = 25, ageRangeMaxMonths = 36, entryCriteria = "角色扮演、动物拟声与数量倒数主动开口"),
                            s4?.copy(name = "表达期", ageRangeMinMonths = 37, ageRangeMaxMonths = 48, entryCriteria = "多指令组合、自主跟唱与日常句型表达")
                        )
                    )
                }
            }
        }

        private suspend fun syncCalibratedCurriculum(database: AppDatabase, context: Context) {
            val prefs = com.example.myapp.utils.UserPreferences.getInstance(context)
            val weekPlanDao = database.weekPlanDao()
            val dailyPlanDao = database.dailyPlanDao()
            val existingAll = weekPlanDao.getAll()

            if (existingAll.isEmpty()) {
                insertDefaultWeekPlans(database)
                prefs.curriculumSeedVersion = CURRICULUM_SEED_VERSION
                return
            }

            if (prefs.curriculumSeedVersion >= CURRICULUM_SEED_VERSION) {
                return
            }

            for (seed in Stage1WeekSeeds.allSeedWeeks) {
                val existing = weekPlanDao.getBySubjectStageAndWeekNumber("english_tpr", seed.stageId, seed.weekNumber)
                if (existing == null) {
                    val weekId = weekPlanDao.insert(
                        WeekPlan(
                            subjectId = "english_tpr",
                            stageId = seed.stageId,
                            weekNumber = seed.weekNumber,
                            title = seed.title,
                            coreGoal = seed.coreGoal,
                            coreVocabulary = seed.coreVocabulary.joinToString(", "),
                            coreSong = seed.coreSong,
                            isLocked = seed.isLocked
                        )
                    )
                    dailyPlanDao.insertAll(
                        seed.dailyPlans.map { day ->
                            DailyPlan(
                                weekPlanId = weekId,
                                dayNumber = day.dayNumber,
                                content = day.content,
                                isKeyDay = day.isKeyDay,
                                canSkip = day.canSkip
                            )
                        }
                    )
                } else {
                    weekPlanDao.update(
                        existing.copy(
                            title = seed.title,
                            coreGoal = seed.coreGoal,
                            coreVocabulary = seed.coreVocabulary.joinToString(", "),
                            coreSong = seed.coreSong,
                            isLocked = if (seed.weekNumber == 1 && !seed.isLocked) false else existing.isLocked
                        )
                    )
                    val progress = database.learningProgressDao().getByWeekPlanId(existing.id)
                    val existingDays = dailyPlanDao.getByWeekPlanId(existing.id)
                    if (progress.isEmpty()) {
                        for (daySeed in seed.dailyPlans) {
                            val matchDay = existingDays.firstOrNull { it.dayNumber == daySeed.dayNumber }
                            if (matchDay != null) {
                                dailyPlanDao.update(
                                    matchDay.copy(
                                        content = daySeed.content,
                                        isKeyDay = daySeed.isKeyDay,
                                        canSkip = daySeed.canSkip
                                    )
                                )
                                database.dailyPlanMediaDao().deleteByDailyPlanId(matchDay.id)
                            } else {
                                dailyPlanDao.insert(
                                    DailyPlan(
                                        weekPlanId = existing.id,
                                        dayNumber = daySeed.dayNumber,
                                        content = daySeed.content,
                                        isKeyDay = daySeed.isKeyDay,
                                        canSkip = daySeed.canSkip
                                    )
                                )
                            }
                        }
                    } else {
                        // 已有学习进度的周：保留已打卡记录，仅无损补齐缺失的天数（如 7 天升 10 天）
                        for (daySeed in seed.dailyPlans) {
                            val matchDay = existingDays.firstOrNull { it.dayNumber == daySeed.dayNumber }
                            if (matchDay == null) {
                                dailyPlanDao.insert(
                                    DailyPlan(
                                        weekPlanId = existing.id,
                                        dayNumber = daySeed.dayNumber,
                                        content = daySeed.content,
                                        isKeyDay = daySeed.isKeyDay,
                                        canSkip = daySeed.canSkip
                                    )
                                )
                            }
                        }
                    }
                }
            }

            prefs.curriculumSeedVersion = CURRICULUM_SEED_VERSION
        }

        /**
         * 添加默认周计划数据
         */
        private suspend fun insertDefaultWeekPlans(database: AppDatabase) {
            val weekPlanIds = Stage1WeekSeeds.allSeedWeeks.map { seed ->
                database.weekPlanDao().insert(
                    WeekPlan(
                        subjectId = "english_tpr",
                        stageId = seed.stageId,
                        weekNumber = seed.weekNumber,
                        title = seed.title,
                        coreGoal = seed.coreGoal,
                        coreVocabulary = seed.coreVocabulary.joinToString(", "),
                        coreSong = seed.coreSong,
                        isLocked = seed.isLocked
                    )
                )
            }

            Stage1WeekSeeds.allSeedWeeks.zip(weekPlanIds).forEach { (weekSeed, weekPlanId) ->
                database.dailyPlanDao().insertAll(
                    weekSeed.dailyPlans.map { day ->
                        DailyPlan(
                            weekPlanId = weekPlanId,
                            dayNumber = day.dayNumber,
                            content = day.content,
                            isKeyDay = day.isKeyDay,
                            canSkip = day.canSkip
                        )
                    }
                )
            }
        }
        
        /**
         * 添加默认媒体资源数据
         */
        private suspend fun ensureDefaultMediaResources(database: AppDatabase) {
            val mediaResources = listOf(
                MediaResource(
                    id = "bud_013_audio",
                    name = "013.Head Shoulders Knees & Toes (Learn It)",
                    type = MediaResource.Type.AUDIO,
                    uri = "audio/萌芽期/013.Head Shoulders Knees & Toes (Learn It).mp3",
                    duration = 71,
                    source = MediaResource.Source.ASSETS,
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = true,
                    lyricUri = "audio/萌芽期/013.Head Shoulders Knees & Toes (Learn It).vtt"
                ),
                MediaResource(
                    id = "bud_189_audio",
                    name = "189.Open Shut Them",
                    type = MediaResource.Type.AUDIO,
                    uri = "audio/萌芽期/189.Open Shut Them.mp3",
                    duration = 151,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false,
                    lyricUri = "audio/萌芽期/189.Open Shut Them.vtt"
                ),
                MediaResource(
                    id = "bud_023_audio",
                    name = "023.One Little Finger",
                    type = MediaResource.Type.AUDIO,
                    uri = "audio/萌芽期/023.One Little Finger.mp3",
                    duration = 180,
                    source = MediaResource.Source.ASSETS,
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = false,
                    lyricUri = "audio/萌芽期/023.One Little Finger.vtt"
                ),
                MediaResource(
                    id = "bud_040_audio",
                    name = "040.Put On Your Shoes",
                    type = MediaResource.Type.AUDIO,
                    uri = "audio/萌芽期/040.Put On Your Shoes.mp3",
                    duration = 160,
                    source = MediaResource.Source.ASSETS,
                    theme = "日常活动",
                    stage = "萌芽期",
                    isFavorite = false,
                    lyricUri = "audio/萌芽期/040.Put On Your Shoes.vtt"
                ),
                MediaResource(
                    id = "bud_061_audio",
                    name = "061.Head Shoulders Knees & Toes (Speeding Up)",
                    type = MediaResource.Type.AUDIO,
                    uri = "audio/萌芽期/061.Head Shoulders Knees & Toes (Speeding Up).mp3",
                    duration = 180,
                    source = MediaResource.Source.ASSETS,
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = true,
                    lyricUri = "audio/萌芽期/061.Head Shoulders Knees & Toes (Speeding Up).vtt"
                ),
                MediaResource(
                    id = "bud_063_audio",
                    name = "063.The Bath Song",
                    type = MediaResource.Type.AUDIO,
                    uri = "audio/萌芽期/063.The Bath Song.mp3",
                    duration = 150,
                    source = MediaResource.Source.ASSETS,
                    theme = "日常活动",
                    stage = "萌芽期",
                    isFavorite = false,
                    lyricUri = "audio/萌芽期/063.The Bath Song.vtt"
                ),
                MediaResource(
                    id = "bud_091_audio",
                    name = "091.Walking Walking",
                    type = MediaResource.Type.AUDIO,
                    uri = "audio/萌芽期/091.Walking Walking.mp3",
                    duration = 130,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false,
                    lyricUri = "audio/萌芽期/091.Walking Walking.vtt"
                ),
                MediaResource(
                    id = "bud_209_audio",
                    name = "209.Open Shut Them #4",
                    type = MediaResource.Type.AUDIO,
                    uri = "audio/联动期/209.Open Shut Them #4.mp3",
                    duration = 136,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "联动期",
                    isFavorite = false,
                    lyricUri = "audio/联动期/209.Open Shut Them #4.vtt"
                ),
                MediaResource(
                    id = "bud_213_audio",
                    name = "213.Hello Hello!",
                    type = MediaResource.Type.AUDIO,
                    uri = "audio/萌芽期/213.Hello Hello!.mp3",
                    duration = 115,
                    source = MediaResource.Source.ASSETS,
                    theme = "问候",
                    stage = "萌芽期",
                    isFavorite = false,
                    lyricUri = "audio/萌芽期/213.Hello Hello!.vtt"
                ),
                MediaResource(
                    id = "bud_023_video",
                    name = "023.One Little Finger",
                    type = MediaResource.Type.VIDEO,
                    uri = "video/萌芽期/023.One Little Finger.mp4",
                    duration = 210,
                    source = MediaResource.Source.ASSETS,
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = false,
                    subtitleUri = "video/萌芽期/023.One Little Finger.vtt"
                ),
                MediaResource(
                    id = "bud_040_video",
                    name = "040.Put On Your Shoes",
                    type = MediaResource.Type.VIDEO,
                    uri = "video/萌芽期/040.Put On Your Shoes.mp4",
                    duration = 190,
                    source = MediaResource.Source.ASSETS,
                    theme = "日常活动",
                    stage = "萌芽期",
                    isFavorite = false,
                    subtitleUri = "video/萌芽期/040.Put On Your Shoes.vtt"
                ),
                MediaResource(
                    id = "bud_061_video",
                    name = "061.Head Shoulders Knees & Toes (Speeding Up)",
                    type = MediaResource.Type.VIDEO,
                    uri = "video/萌芽期/061.Head Shoulders Knees & Toes (Speeding Up).mp4",
                    duration = 200,
                    source = MediaResource.Source.ASSETS,
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = true,
                    subtitleUri = "video/萌芽期/061.Head Shoulders Knees & Toes (Speeding Up).vtt"
                ),
                MediaResource(
                    id = "bud_063_video",
                    name = "063.The Bath Song",
                    type = MediaResource.Type.VIDEO,
                    uri = "video/萌芽期/063.The Bath Song.mp4",
                    duration = 180,
                    source = MediaResource.Source.ASSETS,
                    theme = "日常活动",
                    stage = "萌芽期",
                    isFavorite = false,
                    subtitleUri = "video/萌芽期/063.The Bath Song.vtt"
                ),
                MediaResource(
                    id = "bud_091_video",
                    name = "091.Walking Walking",
                    type = MediaResource.Type.VIDEO,
                    uri = "video/萌芽期/091.Walking Walking.mp4",
                    duration = 160,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false,
                    subtitleUri = "video/萌芽期/091.Walking Walking.vtt"
                ),
                MediaResource(
                    id = "bud_013_video",
                    name = "013.Head Shoulders Knees & Toes (Learn It)",
                    type = MediaResource.Type.VIDEO,
                    uri = "video/萌芽期/013.Head Shoulders Knees & Toes (Learn It).mp4",
                    duration = 71,
                    source = MediaResource.Source.ASSETS,
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = true,
                    subtitleUri = "video/萌芽期/013.Head Shoulders Knees & Toes (Learn It).vtt"
                ),
                MediaResource(
                    id = "bud_189_video",
                    name = "189.Open Shut Them",
                    type = MediaResource.Type.VIDEO,
                    uri = "video/萌芽期/189.Open Shut Them.mp4",
                    duration = 151,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false,
                    subtitleUri = "video/萌芽期/189.Open Shut Them.vtt"
                ),
                MediaResource(
                    id = "bud_209_video",
                    name = "209.Open Shut Them #4",
                    type = MediaResource.Type.VIDEO,
                    uri = "video/联动期/209.Open Shut Them #4.mp4",
                    duration = 136,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "联动期",
                    isFavorite = false,
                    subtitleUri = "video/联动期/209.Open Shut Them #4.vtt"
                ),
                MediaResource(
                    id = "bud_213_video",
                    name = "213.Hello Hello!",
                    type = MediaResource.Type.VIDEO,
                    uri = "video/萌芽期/213.Hello Hello!.mp4",
                    duration = 145,
                    source = MediaResource.Source.ASSETS,
                    theme = "问候",
                    stage = "萌芽期",
                    isFavorite = false,
                    subtitleUri = "video/萌芽期/213.Hello Hello!.vtt"
                )
            )
            
            // 幂等插入/迁移资源到数据库（统一使用 asset:/// URI）
            val dao = database.mediaResourceDao()
            val existingByPath = dao.getAll().associateBy { it.path }
            val toInsert = mutableListOf<MediaResourceEntity>()
            for (resource in mediaResources) {
                val rawSidecar = resource.subtitleUri ?: resource.lyricUri
                val normalizedPath = TprClipMapping.normalizeToAssetUri(resource.uri)
                if (existingByPath.containsKey(normalizedPath)) continue
                toInsert += MediaResourceEntity(
                    title = resource.name,
                    type = if (resource.type == MediaResource.Type.AUDIO) "audio" else "video",
                    path = normalizedPath,
                    duration = resource.duration,
                    source = if (resource.source == MediaResource.Source.ASSETS) "assets" else "raw",
                    theme = resource.theme,
                    stage = resource.stage,
                    isFavorite = resource.isFavorite,
                    subtitlePath = rawSidecar?.let { TprClipMapping.normalizeToAssetUri(it) }
                )
            }
            if (toInsert.isNotEmpty()) {
                dao.insertAll(toInsert)
                Log.d(TAG, "已补充 ${toInsert.size} 个媒体资源到数据库")
            }
        }
    }
}
