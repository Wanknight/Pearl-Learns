package com.example.myapp.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 周计划实体类
 * 存储每周的学习计划信息，支持按学科与能力阶段隔离
 */
@Entity(
    tableName = "week_plans",
    indices = [
        Index(value = ["subjectId", "stageId", "weekNumber"], unique = true)
    ]
)
data class WeekPlan(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val subjectId: String = "english_tpr",
    val stageId: String = "S1",
    val weekNumber: Int, // 周数
    val title: String = "第${weekNumber}周", // 周标题
    val coreGoal: String, // 本周核心目标
    val coreVocabulary: String, // 核心词汇
    val coreSong: String, // 核心歌曲
    val isLocked: Boolean = true, // 是否锁定，完成前一周自动解锁
    val maxExtensions: Int = 2, // 最多可顺延次数
    val usedExtensions: Int = 0 // 已使用的顺延次数
)
