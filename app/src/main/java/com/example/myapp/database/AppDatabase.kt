package com.example.myapp.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 应用数据库实例
 * 包含所有实体类和DAO接口，提供单例模式访问
 */
@Database(
    entities = [
        SubjectEntity::class,
        WeekPlan::class,
        DailyPlan::class,
        LearningProgress::class,
        MediaResourceEntity::class,
        MediaSegment::class,
        DailyPlanMedia::class,
        StageEntity::class,
        CommandEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao

    // 周计划DAO
    abstract fun weekPlanDao(): WeekPlanDao
    
    // 每日计划DAO
    abstract fun dailyPlanDao(): DailyPlanDao
    
    // 学习进度DAO
    abstract fun learningProgressDao(): LearningProgressDao
    
    // 媒体资源DAO
    abstract fun mediaResourceDao(): MediaResourceDao
    
    // 媒体片段DAO
    abstract fun mediaSegmentDao(): MediaSegmentDao
    
    // 每日计划媒体关联DAO
    abstract fun dailyPlanMediaDao(): DailyPlanMediaDao
    
    // 阶段DAO
    abstract fun stageDao(): StageDao
    
    // 指令DAO
    abstract fun commandDao(): CommandDao
    
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        const val DATABASE_VERSION = 4
        
        /**
         * 获取数据库实例
         */
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }
        
        /**
         * 构建数据库实例
         */
        private fun buildDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "english_learning_app.db"
            )
                .addMigrations(MIGRATION_3_4)
                .build()
        }

        /**
         * v3 -> v4 显式无损迁移：
         * 1. 新增 subjects 表并初始化默认学科 english_tpr
         * 2. 扩展 stages 表的 subjectId / strategyType
         * 3. 为 week_plans 增加 subjectId / stageId 与联合唯一索引
         * 4. 重建 daily_plan_media 为自增主键 + (dailyPlanId, playOrder) 唯一索引，消除同曲多指令覆盖
         * 5. 清洗 media_resources.path 并去重后建唯一索引
         * 6. 去重 learning_progress 并建 (weekPlanId, dailyPlanId) 唯一索引
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val now = System.currentTimeMillis()
                // 1. subjects
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `subjects` (
                        `subjectId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`subjectId`)
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT OR IGNORE INTO `subjects` (`subjectId`, `name`, `description`, `iconKey`, `isEnabled`, `sortOrder`, `createdAt`)
                    VALUES ('english_tpr', '英语启蒙 · TPR', '基于TPR全身反应法的儿童英语启蒙路线', 'english', 1, 0, $now)
                """.trimIndent())

                // 2. stages
                db.execSQL("ALTER TABLE `stages` ADD COLUMN `subjectId` TEXT NOT NULL DEFAULT 'english_tpr'")
                db.execSQL("ALTER TABLE `stages` ADD COLUMN `strategyType` TEXT NOT NULL DEFAULT 'VIDEO_ASSISTED'")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_stages_subjectId_order` ON `stages` (`subjectId`, `order`)")

                // 3. week_plans
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `week_plans_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `subjectId` TEXT NOT NULL,
                        `stageId` TEXT NOT NULL,
                        `weekNumber` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `coreGoal` TEXT NOT NULL,
                        `coreVocabulary` TEXT NOT NULL,
                        `coreSong` TEXT NOT NULL,
                        `isLocked` INTEGER NOT NULL,
                        `maxExtensions` INTEGER NOT NULL,
                        `usedExtensions` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `week_plans_new` (`id`, `subjectId`, `stageId`, `weekNumber`, `title`, `coreGoal`, `coreVocabulary`, `coreSong`, `isLocked`, `maxExtensions`, `usedExtensions`)
                    SELECT `id`, 'english_tpr', 'S1', `weekNumber`, `title`, `coreGoal`, `coreVocabulary`, `coreSong`, `isLocked`, `maxExtensions`, `usedExtensions`
                    FROM `week_plans`
                """.trimIndent())
                db.execSQL("DROP TABLE `week_plans`")
                db.execSQL("ALTER TABLE `week_plans_new` RENAME TO `week_plans`")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_week_plans_subjectId_stageId_weekNumber` ON `week_plans` (`subjectId`, `stageId`, `weekNumber`)")

                // 4. daily_plan_media
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `daily_plan_media_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dailyPlanId` INTEGER NOT NULL,
                        `mediaSegmentId` INTEGER NOT NULL,
                        `playOrder` INTEGER NOT NULL,
                        `commandKey` TEXT NOT NULL,
                        `stepType` TEXT NOT NULL,
                        `modality` TEXT NOT NULL,
                        `payloadJson` TEXT,
                        `repetitionCount` INTEGER NOT NULL,
                        `pauseDuration` INTEGER NOT NULL,
                        `isRequired` INTEGER NOT NULL,
                        FOREIGN KEY(`dailyPlanId`) REFERENCES `daily_plans`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`mediaSegmentId`) REFERENCES `media_segments`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `daily_plan_media_new` (`dailyPlanId`, `mediaSegmentId`, `playOrder`, `commandKey`, `stepType`, `modality`, `payloadJson`, `repetitionCount`, `pauseDuration`, `isRequired`)
                    SELECT `dailyPlanId`, `mediaSegmentId`, `playOrder`, '', 'TEACHING', 'AUDIO_CLIP', NULL, `repetitionCount`, `pauseDuration`, `isRequired`
                    FROM `daily_plan_media`
                """.trimIndent())
                db.execSQL("DROP TABLE `daily_plan_media`")
                db.execSQL("ALTER TABLE `daily_plan_media_new` RENAME TO `daily_plan_media`")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_plan_media_dailyPlanId_playOrder` ON `daily_plan_media` (`dailyPlanId`, `playOrder`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_plan_media_mediaSegmentId` ON `daily_plan_media` (`mediaSegmentId`)")

                // 5. media_resources 路径规范化与去重
                db.execSQL("""
                    UPDATE `media_resources`
                    SET `path` = 'asset:///' || `path`
                    WHERE `path` NOT LIKE 'asset://%' AND `path` NOT LIKE 'file://%' AND `path` NOT LIKE 'content://%' AND `path` NOT LIKE 'rawresource://%'
                """.trimIndent())
                db.execSQL("""
                    DELETE FROM `media_resources`
                    WHERE `id` NOT IN (
                        SELECT MIN(`id`) FROM `media_resources` GROUP BY `path`
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_media_resources_path` ON `media_resources` (`path`)")

                // 6. learning_progress 去重与唯一索引
                db.execSQL("""
                    DELETE FROM `learning_progress`
                    WHERE `id` NOT IN (
                        SELECT MAX(`id`) FROM `learning_progress` GROUP BY `weekPlanId`, `dailyPlanId`
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_learning_progress_weekPlanId_dailyPlanId` ON `learning_progress` (`weekPlanId`, `dailyPlanId`)")
            }
        }
    }
}
