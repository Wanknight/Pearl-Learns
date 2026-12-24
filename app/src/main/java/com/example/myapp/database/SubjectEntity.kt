package com.example.myapp.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 学科/能力维度实体类
 * 支持英语启蒙(TPR)、语文、数学、逻辑思维、专注力等多学科扩展
 */
@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey
    val subjectId: String,
    val name: String,
    val description: String = "",
    val iconKey: String = "english",
    val isEnabled: Boolean = true,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
