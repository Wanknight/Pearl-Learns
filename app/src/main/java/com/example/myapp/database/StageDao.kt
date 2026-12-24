package com.example.myapp.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(stage: StageEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(stages: List<StageEntity>)
    
    @Query("SELECT * FROM stages WHERE stageId = :stageId")
    suspend fun getById(stageId: String): StageEntity?
    
    @Query("SELECT * FROM stages ORDER BY `order` ASC")
    fun getAll(): Flow<List<StageEntity>>
    
    @Query("SELECT * FROM stages ORDER BY `order` ASC")
    suspend fun getAllSync(): List<StageEntity>

    @Query("SELECT * FROM stages WHERE subjectId = :subjectId ORDER BY `order` ASC")
    suspend fun getBySubjectSync(subjectId: String): List<StageEntity>
    
    @Update
    suspend fun update(stage: StageEntity)
    
    @Query("DELETE FROM stages WHERE stageId = :stageId")
    suspend fun deleteById(stageId: String)
    
    @Query("DELETE FROM stages")
    suspend fun deleteAll()
}
