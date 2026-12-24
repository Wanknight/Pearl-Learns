package com.example.myapp.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "commands",
    foreignKeys = [
        ForeignKey(
            entity = StageEntity::class,
            parentColumns = ["stageId"],
            childColumns = ["stageId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["stageId"])]
)
data class CommandEntity(
    @PrimaryKey
    val commandId: String,
    val textEn: String,
    val textZhHint: String?,
    val gestureHint: String?,
    val stageId: String,
    val category: String?,
    val difficulty: Int?,
    val audioClipPath: String?,
    val videoClipPath: String?,
    val createdAt: Long = System.currentTimeMillis()
)
