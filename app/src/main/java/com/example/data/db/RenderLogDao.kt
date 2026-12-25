package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RenderLogDao {
    @Query("SELECT * FROM render_logs ORDER BY timestampMs DESC")
    fun getAllLogs(): Flow<List<RenderLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: RenderLogEntity): Long

    @Query("DELETE FROM render_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM render_logs")
    suspend fun clearAll()
}
