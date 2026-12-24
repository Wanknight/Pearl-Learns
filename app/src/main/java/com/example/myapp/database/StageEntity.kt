package com.example.myapp.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "stages",
    indices = [
        Index(value = ["subjectId", "order"])
    ]
)
data class StageEntity(
    @PrimaryKey
    val stageId: String,
    val subjectId: String = "english_tpr",
    val name: String,
    val order: Int,
    val strategyType: String = "VIDEO_ASSISTED",
    val ageRangeMinMonths: Int?,
    val ageRangeMaxMonths: Int?,
    val entryCriteria: String?,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
