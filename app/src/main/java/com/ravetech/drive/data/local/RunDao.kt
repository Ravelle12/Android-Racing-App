package com.ravetech.drive.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RunDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRun(entity: RunEntity)

    @Query("SELECT * FROM runs ORDER BY timestampMs DESC")
    fun getAll(): Flow<List<RunEntity>>

    @Query("SELECT * FROM runs ORDER BY et ASC LIMIT 1")
    fun getPersonalBest(): Flow<RunEntity?>

    @Query("DELETE FROM runs WHERE id = :id")
    suspend fun deleteById(id: String)
}
