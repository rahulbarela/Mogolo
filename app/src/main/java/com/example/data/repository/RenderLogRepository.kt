package com.example.data.repository

import com.example.data.db.RenderLogDao
import com.example.data.db.RenderLogEntity
import kotlinx.coroutines.flow.Flow

class RenderLogRepository(private val dao: RenderLogDao) {
    val allLogs: Flow<List<RenderLogEntity>> = dao.getAllLogs()

    suspend fun recordLog(log: RenderLogEntity): Long = dao.insertLog(log)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun clearAll() = dao.clearAll()
}
