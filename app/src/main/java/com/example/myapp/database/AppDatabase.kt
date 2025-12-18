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
        WeekPlan::class,
        DailyPlan::class,
        LearningProgress::class,
        MediaResourceEntity::class,
        MediaSegment::class,
        DailyPlanMedia::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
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
    
    companion object {
        // 单例实例
        @Volatile
        private var INSTANCE: AppDatabase? = null
        
        // 数据库迁移版本
        const val DATABASE_VERSION = 1
        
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
                // 添加数据库迁移策略
                .fallbackToDestructiveMigration() // 开发阶段使用，生产环境应移除
                .build()
        }
        
        /**
         * 迁移配置示例
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 在此添加版本2的数据库迁移代码
                // 例如：创建新表、添加列、修改约束等
            }
        }
    }
}
