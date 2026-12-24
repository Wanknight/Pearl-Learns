package com.example.myapp.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(subject: SubjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(subjects: List<SubjectEntity>)

    @Query("SELECT * FROM subjects ORDER BY sortOrder ASC")
    fun getAll(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE isEnabled = 1 ORDER BY sortOrder ASC")
    suspend fun getEnabledSync(): List<SubjectEntity>

    @Query("SELECT * FROM subjects WHERE subjectId = :subjectId")
    suspend fun getById(subjectId: String): SubjectEntity?
}
