package com.example.myapp.database

import android.content.Context
import android.content.res.Resources
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.myapp.model.MediaResource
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
        private val mutex = Mutex()
        private var isInitialized = false
        private var isInitializing = false
        private var initializationCallbacks = mutableListOf<() -> Unit>()
        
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
                        
                        // 1. 初始化周计划数据
                        Log.d(TAG, "Checking week plans...")
                        val weekPlans = database.weekPlanDao().getAll()
                        if (weekPlans.isEmpty()) {
                            Log.d(TAG, "No week plans found, adding default week plans")
                            insertDefaultWeekPlans(database)
                            Log.d(TAG, "Default week plans added successfully")
                        } else {
                            Log.d(TAG, "Found ${weekPlans.size} existing week plans")
                        }
                        
                        // 2. 初始化媒体资源数据
                        Log.d(TAG, "Checking media resources...")
                        val mediaResources = database.mediaResourceDao().getAll()
                        if (mediaResources.isEmpty()) {
                            Log.d(TAG, "No media resources found, adding default media resources")
                            insertDefaultMediaResources(database)
                            Log.d(TAG, "Default media resources added successfully")
                        } else {
                            Log.d(TAG, "Found ${mediaResources.size} existing media resources")
                        }
                        
                        isInitialized = true
                        isInitializing = false
                        Log.d(TAG, "Database initialized successfully")
                        
                        // 通知所有回调
                        withContext(Dispatchers.Main) {
                            Log.d(TAG, "Notifying ${initializationCallbacks.size} initialization callbacks")
                            initializationCallbacks.forEach { it() }
                            initializationCallbacks.clear()
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to initialize database: ${e.message}", e)
                    isInitializing = false
                    // 通知回调初始化失败
                    withContext(Dispatchers.Main) {
                        Log.d(TAG, "Notifying ${initializationCallbacks.size} initialization callbacks about failure")
                        initializationCallbacks.forEach { it() }
                        initializationCallbacks.clear()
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
            CoroutineScope(Dispatchers.Main).launch {
                mutex.withLock {
                    if (isInitialized) {
                        // 数据库已经初始化，立即执行回调
                        callback()
                    } else {
                        // 数据库未初始化，添加到回调列表
                        initializationCallbacks.add(callback)
                    }
                }
            }
        }
        
        /**
         * 添加默认周计划数据
         */
        private suspend fun insertDefaultWeekPlans(database: AppDatabase) {
            val weekPlans = listOf(
                WeekPlan(
                    weekNumber = 1,
                    coreGoal = "学习基础身体部位词汇和动作",
                    coreVocabulary = "head, shoulders, knees, toes, eyes, ears, mouth, nose",
                    coreSong = "Head, Shoulders, Knees and Toes",
                    isLocked = false // 第一周默认解锁
                ),
                WeekPlan(
                    weekNumber = 2,
                    coreGoal = "学习基础动作词汇",
                    coreVocabulary = "clap, wave, stomp, jump, run, walk, sit, stand",
                    coreSong = "If You're Happy and You Know It",
                    isLocked = true
                ),
                WeekPlan(
                    weekNumber = 3,
                    coreGoal = "学习日常场景词汇",
                    coreVocabulary = "eat, drink, sleep, play, read, write, draw, sing",
                    coreSong = "I Like to Move It",
                    isLocked = true
                ),
                WeekPlan(
                    weekNumber = 4,
                    coreGoal = "学习家庭和朋友词汇",
                    coreVocabulary = "mom, dad, brother, sister, friend, teacher",
                    coreSong = "The More We Get Together",
                    isLocked = true
                ),
                WeekPlan(
                    weekNumber = 5,
                    coreGoal = "学习食物和饮料词汇",
                    coreVocabulary = "apple, banana, cake, milk, juice, water",
                    coreSong = "Apples and Bananas",
                    isLocked = true
                )
            )
            
            // 插入周计划
            weekPlans.forEach { database.weekPlanDao().insert(it) }
            
            // 添加每周的每日计划
            insertDailyPlansForWeek1(database)
            insertDailyPlansForWeek2(database)
        }
        
        /**
         * 添加第一周的每日计划
         */
        private suspend fun insertDailyPlansForWeek1(database: AppDatabase) {
            val weekPlanId = database.weekPlanDao().getByWeekNumber(1)?.id ?: return
            
            val dailyPlans = listOf(
                DailyPlan(
                    weekPlanId = weekPlanId,
                    dayNumber = 1,
                    content = "学习head, shoulders, knees, toes四个身体部位词汇和相应动作",
                    isKeyDay = true,
                    canSkip = false
                ),
                DailyPlan(
                    weekPlanId = weekPlanId,
                    dayNumber = 2,
                    content = "学习eyes, ears, mouth, nose四个面部特征词汇和相应动作",
                    isKeyDay = true,
                    canSkip = false
                ),
                DailyPlan(
                    weekPlanId = weekPlanId,
                    dayNumber = 3,
                    content = "复习所有身体部位词汇，进行TPR动作练习",
                    isKeyDay = false,
                    canSkip = true
                ),
                DailyPlan(
                    weekPlanId = weekPlanId,
                    dayNumber = 4,
                    content = "通过游戏巩固身体部位词汇和动作",
                    isKeyDay = false,
                    canSkip = true
                ),
                DailyPlan(
                    weekPlanId = weekPlanId,
                    dayNumber = 5,
                    content = "综合练习身体部位词汇，进行简单的对话练习",
                    isKeyDay = true,
                    canSkip = false
                )
            )
            
            dailyPlans.forEach { database.dailyPlanDao().insert(it) }
        }
        
        /**
         * 添加第二周的每日计划
         */
        private suspend fun insertDailyPlansForWeek2(database: AppDatabase) {
            val weekPlanId = database.weekPlanDao().getByWeekNumber(2)?.id ?: return
            
            val dailyPlans = listOf(
                DailyPlan(
                    weekPlanId = weekPlanId,
                    dayNumber = 1,
                    content = "学习clap, wave, stomp, jump四个基础动作词汇",
                    isKeyDay = true,
                    canSkip = false
                ),
                DailyPlan(
                    weekPlanId = weekPlanId,
                    dayNumber = 2,
                    content = "学习run, walk, sit, stand四个基础动作词汇",
                    isKeyDay = true,
                    canSkip = false
                ),
                DailyPlan(
                    weekPlanId = weekPlanId,
                    dayNumber = 3,
                    content = "复习所有动作词汇，进行TPR动作练习",
                    isKeyDay = false,
                    canSkip = true
                ),
                DailyPlan(
                    weekPlanId = weekPlanId,
                    dayNumber = 4,
                    content = "通过游戏巩固动作词汇和动作",
                    isKeyDay = false,
                    canSkip = true
                ),
                DailyPlan(
                    weekPlanId = weekPlanId,
                    dayNumber = 5,
                    content = "综合练习动作词汇，进行简单的对话练习",
                    isKeyDay = true,
                    canSkip = false
                )
            )
            
            dailyPlans.forEach { database.dailyPlanDao().insert(it) }
        }
        
        /**
         * 添加默认媒体资源数据
         */
        private suspend fun insertDefaultMediaResources(database: AppDatabase) {
            // 定义所有音视频资源
            val mediaResources = listOf(
                // 萌芽期 - 音频
                MediaResource(
                    id = "bud_011_audio",
                    name = "011.Open Shut Them",
                    type = MediaResource.Type.AUDIO,
                    uri = "bud_011_open_shut_them.mp3",
                    duration = 120,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_013_audio",
                    name = "013.Head Shoulders Knees & Toes (Learn It)",
                    type = MediaResource.Type.AUDIO,
                    uri = "bud_013_head_shoulders_knees_toes_learn_it.mp3",
                    duration = 150,
                    source = MediaResource.Source.ASSETS,
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = true
                ),
                MediaResource(
                    id = "bud_014_audio",
                    name = "014.Head Shoulders Knees & Toes (Sing It)",
                    type = MediaResource.Type.AUDIO,
                    uri = "bud_014_head_shoulders_knees_toes_sing_it.mp3",
                    duration = 120,
                    source = MediaResource.Source.ASSETS,
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_023_audio",
                    name = "023.One Little Finger",
                    type = MediaResource.Type.AUDIO,
                    uri = "bud_023_one_little_finger.mp3",
                    duration = 180,
                    source = MediaResource.Source.ASSETS,
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_040_audio",
                    name = "040.Put On Your Shoes",
                    type = MediaResource.Type.AUDIO,
                    uri = "bud_040_put_on_your_shoes.mp3",
                    duration = 160,
                    source = MediaResource.Source.ASSETS,
                    theme = "日常活动",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_061_audio",
                    name = "061.Head Shoulders Knees & Toes (Speeding Up)",
                    type = MediaResource.Type.AUDIO,
                    uri = "bud_061_head_shoulders_knees_toes_speeding_up.mp3",
                    duration = 180,
                    source = MediaResource.Source.ASSETS,
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_063_audio",
                    name = "063.The Bath Song",
                    type = MediaResource.Type.AUDIO,
                    uri = "bud_063_the_bath_song.mp3",
                    duration = 150,
                    source = MediaResource.Source.ASSETS,
                    theme = "日常活动",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_065_audio",
                    name = "065.Hello Hello! Can You Clap Your Hands",
                    type = MediaResource.Type.AUDIO,
                    uri = "bud_065_hello_hello_can_you_clap_your_hands.mp3",
                    duration = 140,
                    source = MediaResource.Source.ASSETS,
                    theme = "问候和动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_091_audio",
                    name = "091.Walking Walking",
                    type = MediaResource.Type.AUDIO,
                    uri = "bud_091_walking_walking.mp3",
                    duration = 130,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_165_audio",
                    name = "165.Open Shut Them #2",
                    type = MediaResource.Type.AUDIO,
                    uri = "bud_165_open_shut_them_2.mp3",
                    duration = 120,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_189_audio",
                    name = "189.Open Shut Them",
                    type = MediaResource.Type.AUDIO,
                    uri = "bud_189_open_shut_them.mp3",
                    duration = 125,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_204_audio",
                    name = "204.Open Shut Them #3",
                    type = MediaResource.Type.AUDIO,
                    uri = "bud_204_open_shut_them_3.mp3",
                    duration = 130,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_209_audio",
                    name = "209.Open Shut Them #4",
                    type = MediaResource.Type.AUDIO,
                    uri = "bud_209_open_shut_them_4.mp3",
                    duration = 120,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_213_audio",
                    name = "213.Hello Hello!",
                    type = MediaResource.Type.AUDIO,
                    uri = "bud_213_hello_hello.mp3",
                    duration = 115,
                    source = MediaResource.Source.ASSETS,
                    theme = "问候",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                
                // 联动期 - 音频
                MediaResource(
                    id = "link_154_audio",
                    name = "154.Follow Me",
                    type = MediaResource.Type.AUDIO,
                    uri = "link_154_follow_me.mp3",
                    duration = 180,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "联动期",
                    isFavorite = false
                ),
                
                // 爆发期 - 音频
                MediaResource(
                    id = "burst_001_audio",
                    name = "001.Five Little Monkeys",
                    type = MediaResource.Type.AUDIO,
                    uri = "burst_001_five_little_monkeys.mp3",
                    duration = 200,
                    source = MediaResource.Source.ASSETS,
                    theme = "数字和动物",
                    stage = "爆发期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "burst_016_audio",
                    name = "016.Old MacDonald Had A Farm",
                    type = MediaResource.Type.AUDIO,
                    uri = "burst_016_old_macdonald_had_a_farm.mp3",
                    duration = 220,
                    source = MediaResource.Source.ASSETS,
                    theme = "动物和农场",
                    stage = "爆发期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "burst_162_audio",
                    name = "162.Old MacDonald Had A Farm (2018)",
                    type = MediaResource.Type.AUDIO,
                    uri = "burst_162_old_macdonald_had_a_farm_2018.mp3",
                    duration = 230,
                    source = MediaResource.Source.ASSETS,
                    theme = "动物和农场",
                    stage = "爆发期",
                    isFavorite = false
                ),
                
                // 表达期 - 音频
                MediaResource(
                    id = "express_047_audio",
                    name = "047.Skidamarink (Animated Version)",
                    type = MediaResource.Type.AUDIO,
                    uri = "express_047_skidamarink_animated_version.mp3",
                    duration = 190,
                    source = MediaResource.Source.ASSETS,
                    theme = "情感和友谊",
                    stage = "表达期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "express_069_audio",
                    name = "069.Make A Circle",
                    type = MediaResource.Type.AUDIO,
                    uri = "express_069_make_a_circle.mp3",
                    duration = 170,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作和形状",
                    stage = "表达期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "express_192_audio",
                    name = "192.Skidamarink",
                    type = MediaResource.Type.AUDIO,
                    uri = "express_192_skidamarink.mp3",
                    duration = 185,
                    source = MediaResource.Source.ASSETS,
                    theme = "情感和友谊",
                    stage = "表达期",
                    isFavorite = false
                ),
                
                // 萌芽期 - 视频
                MediaResource(
                    id = "bud_011_video",
                    name = "011.Open Shut Them",
                    type = MediaResource.Type.VIDEO,
                    uri = "bud_011_open_shut_them.mp4",
                    duration = 150,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_013_video",
                    name = "013.Head Shoulders Knees & Toes (Learn It)",
                    type = MediaResource.Type.VIDEO,
                    uri = "bud_013_head_shoulders_knees_toes_learn_it.mp4",
                    duration = 180,
                    source = MediaResource.Source.ASSETS,
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = true
                ),
                MediaResource(
                    id = "bud_014_video",
                    name = "014.Head Shoulders Knees & Toes (Sing It)",
                    type = MediaResource.Type.VIDEO,
                    uri = "bud_014_head_shoulders_knees_toes_sing_it.mp4",
                    duration = 150,
                    source = MediaResource.Source.ASSETS,
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_023_video",
                    name = "023.One Little Finger",
                    type = MediaResource.Type.VIDEO,
                    uri = "bud_023_one_little_finger.mp4",
                    duration = 210,
                    source = MediaResource.Source.ASSETS,
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_040_video",
                    name = "040.Put On Your Shoes",
                    type = MediaResource.Type.VIDEO,
                    uri = "bud_040_put_on_your_shoes.mp4",
                    duration = 190,
                    source = MediaResource.Source.ASSETS,
                    theme = "日常活动",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_061_video",
                    name = "061.Head Shoulders Knees & Toes (Speeding Up)",
                    type = MediaResource.Type.VIDEO,
                    uri = "bud_061_head_shoulders_knees_toes_speeding_up.mp4",
                    duration = 200,
                    source = MediaResource.Source.ASSETS,
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_063_video",
                    name = "063.The Bath Song",
                    type = MediaResource.Type.VIDEO,
                    uri = "bud_063_the_bath_song.mp4",
                    duration = 180,
                    source = MediaResource.Source.ASSETS,
                    theme = "日常活动",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_065_video",
                    name = "065.Hello Hello! Can You Clap Your Hands",
                    type = MediaResource.Type.VIDEO,
                    uri = "bud_065_hello_hello_can_you_clap_your_hands.mp4",
                    duration = 170,
                    source = MediaResource.Source.ASSETS,
                    theme = "问候和动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_091_video",
                    name = "091.Walking Walking",
                    type = MediaResource.Type.VIDEO,
                    uri = "bud_091_walking_walking.mp4",
                    duration = 160,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_165_video",
                    name = "165.Open Shut Them #2",
                    type = MediaResource.Type.VIDEO,
                    uri = "bud_165_open_shut_them_2.mp4",
                    duration = 150,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_189_video",
                    name = "189.Open Shut Them",
                    type = MediaResource.Type.VIDEO,
                    uri = "bud_189_open_shut_them.mp4",
                    duration = 155,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_204_video",
                    name = "204.Open Shut Them #3",
                    type = MediaResource.Type.VIDEO,
                    uri = "bud_204_open_shut_them_3.mp4",
                    duration = 160,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_209_video",
                    name = "209.Open Shut Them #4",
                    type = MediaResource.Type.VIDEO,
                    uri = "bud_209_open_shut_them_4.mp4",
                    duration = 150,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "bud_213_video",
                    name = "213.Hello Hello!",
                    type = MediaResource.Type.VIDEO,
                    uri = "bud_213_hello_hello.mp4",
                    duration = 145,
                    source = MediaResource.Source.ASSETS,
                    theme = "问候",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                
                // 联动期 - 视频
                MediaResource(
                    id = "link_154_video",
                    name = "154.Follow Me",
                    type = MediaResource.Type.VIDEO,
                    uri = "link_154_follow_me.mp4",
                    duration = 210,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作",
                    stage = "联动期",
                    isFavorite = false
                ),
                
                // 爆发期 - 视频
                MediaResource(
                    id = "burst_001_video",
                    name = "001.Five Little Monkeys",
                    type = MediaResource.Type.VIDEO,
                    uri = "burst_001_five_little_monkeys.mp4",
                    duration = 230,
                    source = MediaResource.Source.ASSETS,
                    theme = "数字和动物",
                    stage = "爆发期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "burst_016_video",
                    name = "016.Old MacDonald Had A Farm",
                    type = MediaResource.Type.VIDEO,
                    uri = "burst_016_old_macdonald_had_a_farm.mp4",
                    duration = 250,
                    source = MediaResource.Source.ASSETS,
                    theme = "动物和农场",
                    stage = "爆发期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "burst_162_video",
                    name = "162.Old MacDonald Had A Farm (2018)",
                    type = MediaResource.Type.VIDEO,
                    uri = "burst_162_old_macdonald_had_a_farm_2018.mp4",
                    duration = 260,
                    source = MediaResource.Source.ASSETS,
                    theme = "动物和农场",
                    stage = "爆发期",
                    isFavorite = false
                ),
                
                // 表达期 - 视频
                MediaResource(
                    id = "express_047_video",
                    name = "047.Skidamarink (Animated Version)",
                    type = MediaResource.Type.VIDEO,
                    uri = "express_047_skidamarink_animated_version.mp4",
                    duration = 220,
                    source = MediaResource.Source.ASSETS,
                    theme = "情感和友谊",
                    stage = "表达期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "express_069_video",
                    name = "069.Make A Circle",
                    type = MediaResource.Type.VIDEO,
                    uri = "express_069_make_a_circle.mp4",
                    duration = 200,
                    source = MediaResource.Source.ASSETS,
                    theme = "动作和形状",
                    stage = "表达期",
                    isFavorite = false
                ),
                MediaResource(
                    id = "express_192_video",
                    name = "192.Skidamarink",
                    type = MediaResource.Type.VIDEO,
                    uri = "express_192_skidamarink.mp4",
                    duration = 215,
                    source = MediaResource.Source.ASSETS,
                    theme = "情感和友谊",
                    stage = "表达期",
                    isFavorite = false
                )
            )
            
            // 插入所有资源到数据库
            val mediaResourceEntities = mediaResources.map { resource ->
                MediaResourceEntity(
                    title = resource.name,
                    type = if (resource.type == MediaResource.Type.AUDIO) "audio" else "video",
                    path = resource.uri,
                    duration = resource.duration,
                    source = if (resource.source == MediaResource.Source.ASSETS) "assets" else "raw",
                    theme = resource.theme,
                    stage = resource.stage,
                    isFavorite = resource.isFavorite,
                    subtitlePath = resource.subtitleUri
                )
            }
            database.mediaResourceDao().insertAll(mediaResourceEntities)
            Log.d(TAG, "已添加 ${mediaResources.size} 个媒体资源到数据库")
        }
    }
}