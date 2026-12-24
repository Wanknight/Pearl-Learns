package com.example.myapp.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CommandDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(command: CommandEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(commands: List<CommandEntity>)
    
    @Query("SELECT * FROM commands WHERE commandId = :commandId")
    suspend fun getById(commandId: String): CommandEntity?
    
    @Query("SELECT * FROM commands WHERE stageId = :stageId ORDER BY difficulty ASC")
    fun getByStageId(stageId: String): Flow<List<CommandEntity>>
    
    @Query("SELECT * FROM commands WHERE stageId = :stageId ORDER BY difficulty ASC")
    suspend fun getByStageIdSync(stageId: String): List<CommandEntity>
    
    @Query("SELECT * FROM commands WHERE category = :category ORDER BY difficulty ASC")
    fun getByCategory(category: String): Flow<List<CommandEntity>>
    
    @Query("SELECT * FROM commands WHERE stageId = :stageId AND category = :category")
    suspend fun getByStageAndCategory(stageId: String, category: String): List<CommandEntity>
    
    @Query("SELECT * FROM commands ORDER BY createdAt ASC")
    fun getAll(): Flow<List<CommandEntity>>
    
    @Update
    suspend fun update(command: CommandEntity)
    
    @Query("DELETE FROM commands WHERE commandId = :commandId")
    suspend fun deleteById(commandId: String)
    
    @Query("DELETE FROM commands WHERE stageId = :stageId")
    suspend fun deleteByStageId(stageId: String)
    
    @Query("DELETE FROM commands")
    suspend fun deleteAll()
}
