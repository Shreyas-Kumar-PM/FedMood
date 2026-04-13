// Biomarker.kt
package com.example.fedmood.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "biomarker_table")
data class Biomarker(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val moodScore: Int,
    val sleepHours: Float,
    val stepCount: Int,
    val screenTimeMin: Int,
    val fatigueLevel: Float // Kept as placeholder
)