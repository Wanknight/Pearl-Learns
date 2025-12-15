package com.example.myapp.database

import android.content.Context
import android.content.res.Resources
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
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
                    title = "011.Open Shut Them",
                    type = "audio",
                    path = "bud_011_open_shut_them.mp3",
                    duration = 120,
                    source = "Super Simple Songs",
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "013.Head Shoulders Knees & Toes (Learn It)",
                    type = "audio",
                    path = "bud_013_head_shoulders_knees_toes_learn_it.mp3",
                    duration = 150,
                    source = "Super Simple Songs",
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = true
                ),
                MediaResource(
                    title = "014.Head Shoulders Knees & Toes (Sing It)",
                    type = "audio",
                    path = "bud_014_head_shoulders_knees_toes_sing_it.mp3",
                    duration = 120,
                    source = "Super Simple Songs",
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "023.One Little Finger",
                    type = "audio",
                    path = "bud_023_one_little_finger.mp3",
                    duration = 180,
                    source = "Super Simple Songs",
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "040.Put On Your Shoes",
                    type = "audio",
                    path = "bud_040_put_on_your_shoes.mp3",
                    duration = 160,
                    source = "Super Simple Songs",
                    theme = "日常活动",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "061.Head Shoulders Knees & Toes (Speeding Up)",
                    type = "audio",
                    path = "bud_061_head_shoulders_knees_toes_speeding_up.mp3",
                    duration = 180,
                    source = "Super Simple Songs",
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "063.The Bath Song",
                    type = "audio",
                    path = "bud_063_the_bath_song.mp3",
                    duration = 150,
                    source = "Super Simple Songs",
                    theme = "日常活动",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "065.Hello Hello! Can You Clap Your Hands",
                    type = "audio",
                    path = "bud_065_hello_hello_can_you_clap_your_hands.mp3",
                    duration = 140,
                    source = "Super Simple Songs",
                    theme = "问候和动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "091.Walking Walking",
                    type = "audio",
                    path = "bud_091_walking_walking.mp3",
                    duration = 130,
                    source = "Super Simple Songs",
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "165.Open Shut Them #2",
                    type = "audio",
                    path = "bud_165_open_shut_them_2.mp3",
                    duration = 120,
                    source = "Super Simple Songs",
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "189.Open Shut Them",
                    type = "audio",
                    path = "bud_189_open_shut_them.mp3",
                    duration = 125,
                    source = "Super Simple Songs",
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "204.Open Shut Them #3",
                    type = "audio",
                    path = "bud_204_open_shut_them_3.mp3",
                    duration = 130,
                    source = "Super Simple Songs",
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "209.Open Shut Them #4",
                    type = "audio",
                    path = "bud_209_open_shut_them_4.mp3",
                    duration = 120,
                    source = "Super Simple Songs",
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "213.Hello Hello!",
                    type = "audio",
                    path = "bud_213_hello_hello.mp3",
                    duration = 115,
                    source = "Super Simple Songs",
                    theme = "问候",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                
                // 联动期 - 音频
                MediaResource(
                    title = "154.Follow Me",
                    type = "audio",
                    path = "link_154_follow_me.mp3",
                    duration = 180,
                    source = "Super Simple Songs",
                    theme = "动作",
                    stage = "联动期",
                    isFavorite = false
                ),
                
                // 爆发期 - 音频
                MediaResource(
                    title = "001.Five Little Monkeys",
                    type = "audio",
                    path = "burst_001_five_little_monkeys.mp3",
                    duration = 200,
                    source = "Super Simple Songs",
                    theme = "数字和动物",
                    stage = "爆发期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "016.Old MacDonald Had A Farm",
                    type = "audio",
                    path = "burst_016_old_macdonald_had_a_farm.mp3",
                    duration = 220,
                    source = "Super Simple Songs",
                    theme = "动物和农场",
                    stage = "爆发期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "162.Old MacDonald Had A Farm (2018)",
                    type = "audio",
                    path = "burst_162_old_macdonald_had_a_farm_2018.mp3",
                    duration = 230,
                    source = "Super Simple Songs",
                    theme = "动物和农场",
                    stage = "爆发期",
                    isFavorite = false
                ),
                
                // 表达期 - 音频
                MediaResource(
                    title = "047.Skidamarink (Animated Version)",
                    type = "audio",
                    path = "express_047_skidamarink_animated_version.mp3",
                    duration = 190,
                    source = "Super Simple Songs",
                    theme = "情感和友谊",
                    stage = "表达期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "069.Make A Circle",
                    type = "audio",
                    path = "express_069_make_a_circle.mp3",
                    duration = 170,
                    source = "Super Simple Songs",
                    theme = "动作和形状",
                    stage = "表达期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "192.Skidamarink",
                    type = "audio",
                    path = "express_192_skidamarink.mp3",
                    duration = 185,
                    source = "Super Simple Songs",
                    theme = "情感和友谊",
                    stage = "表达期",
                    isFavorite = false
                ),
                
                // 萌芽期 - 视频
                MediaResource(
                    title = "011.Open Shut Them",
                    type = "video",
                    path = "bud_011_open_shut_them.mp4",
                    duration = 150,
                    source = "Super Simple Songs",
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "013.Head Shoulders Knees & Toes (Learn It)",
                    type = "video",
                    path = "bud_013_head_shoulders_knees_toes_learn_it.mp4",
                    duration = 180,
                    source = "Super Simple Songs",
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = true
                ),
                MediaResource(
                    title = "014.Head Shoulders Knees & Toes (Sing It)",
                    type = "video",
                    path = "bud_014_head_shoulders_knees_toes_sing_it.mp4",
                    duration = 150,
                    source = "Super Simple Songs",
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "023.One Little Finger",
                    type = "video",
                    path = "bud_023_one_little_finger.mp4",
                    duration = 210,
                    source = "Super Simple Songs",
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "040.Put On Your Shoes",
                    type = "video",
                    path = "bud_040_put_on_your_shoes.mp4",
                    duration = 190,
                    source = "Super Simple Songs",
                    theme = "日常活动",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "061.Head Shoulders Knees & Toes (Speeding Up)",
                    type = "video",
                    path = "bud_061_head_shoulders_knees_toes_speeding_up.mp4",
                    duration = 200,
                    source = "Super Simple Songs",
                    theme = "身体部位",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "063.The Bath Song",
                    type = "video",
                    path = "bud_063_the_bath_song.mp4",
                    duration = 180,
                    source = "Super Simple Songs",
                    theme = "日常活动",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "065.Hello Hello! Can You Clap Your Hands",
                    type = "video",
                    path = "bud_065_hello_hello_can_you_clap_your_hands.mp4",
                    duration = 170,
                    source = "Super Simple Songs",
                    theme = "问候和动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "091.Walking Walking",
                    type = "video",
                    path = "bud_091_walking_walking.mp4",
                    duration = 160,
                    source = "Super Simple Songs",
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "165.Open Shut Them #2",
                    type = "video",
                    path = "bud_165_open_shut_them_2.mp4",
                    duration = 150,
                    source = "Super Simple Songs",
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "189.Open Shut Them",
                    type = "video",
                    path = "bud_189_open_shut_them.mp4",
                    duration = 155,
                    source = "Super Simple Songs",
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "204.Open Shut Them #3",
                    type = "video",
                    path = "bud_204_open_shut_them_3.mp4",
                    duration = 160,
                    source = "Super Simple Songs",
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "209.Open Shut Them #4",
                    type = "video",
                    path = "bud_209_open_shut_them_4.mp4",
                    duration = 150,
                    source = "Super Simple Songs",
                    theme = "动作",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "213.Hello Hello!",
                    type = "video",
                    path = "bud_213_hello_hello.mp4",
                    duration = 145,
                    source = "Super Simple Songs",
                    theme = "问候",
                    stage = "萌芽期",
                    isFavorite = false
                ),
                
                // 联动期 - 视频
                MediaResource(
                    title = "154.Follow Me",
                    type = "video",
                    path = "link_154_follow_me.mp4",
                    duration = 210,
                    source = "Super Simple Songs",
                    theme = "动作",
                    stage = "联动期",
                    isFavorite = false
                ),
                
                // 爆发期 - 视频
                MediaResource(
                    title = "001.Five Little Monkeys",
                    type = "video",
                    path = "burst_001_five_little_monkeys.mp4",
                    duration = 230,
                    source = "Super Simple Songs",
                    theme = "数字和动物",
                    stage = "爆发期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "016.Old MacDonald Had A Farm",
                    type = "video",
                    path = "burst_016_old_macdonald_had_a_farm.mp4",
                    duration = 250,
                    source = "Super Simple Songs",
                    theme = "动物和农场",
                    stage = "爆发期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "162.Old MacDonald Had A Farm (2018)",
                    type = "video",
                    path = "burst_162_old_macdonald_had_a_farm_2018.mp4",
                    duration = 260,
                    source = "Super Simple Songs",
                    theme = "动物和农场",
                    stage = "爆发期",
                    isFavorite = false
                ),
                
                // 表达期 - 视频
                MediaResource(
                    title = "047.Skidamarink (Animated Version)",
                    type = "video",
                    path = "express_047_skidamarink_animated_version.mp4",
                    duration = 220,
                    source = "Super Simple Songs",
                    theme = "情感和友谊",
                    stage = "表达期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "069.Make A Circle",
                    type = "video",
                    path = "express_069_make_a_circle.mp4",
                    duration = 200,
                    source = "Super Simple Songs",
                    theme = "动作和形状",
                    stage = "表达期",
                    isFavorite = false
                ),
                MediaResource(
                    title = "192.Skidamarink",
                    type = "video",
                    path = "express_192_skidamarink.mp4",
                    duration = 215,
                    source = "Super Simple Songs",
                    theme = "情感和友谊",
                    stage = "表达期",
                    isFavorite = false
                )
            )
            
            // 插入所有资源到数据库
            database.mediaResourceDao().insertAll(mediaResources)
            Log.d(TAG, "已添加 ${mediaResources.size} 个媒体资源到数据库")
        }
    }
}