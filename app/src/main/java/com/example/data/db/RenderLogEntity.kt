package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "render_logs")
data class RenderLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val mode: String, // VIDEO EDIT, SHORTS, MOVIE CUT
    val templateName: String,
    val status: String, // COMPLETED, FAILED, CANCELLED
    val outputName: String,
    val outputUri: String?,
    val durationLabel: String,
    val summary: String,
    val timestampMs: Long = System.currentTimeMillis()
)
