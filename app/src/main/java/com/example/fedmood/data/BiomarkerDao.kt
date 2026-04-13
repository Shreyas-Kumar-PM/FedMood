package com.example.fedmood.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BiomarkerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(biomarker: Biomarker)

    @Query("SELECT * FROM biomarker_table WHERE userId = :uId ORDER BY id DESC LIMIT 1")
    suspend fun getLatestBiomarker(uId: Int): Biomarker?

    @Query("SELECT * FROM biomarker_table WHERE userId = :uId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentLogs(uId: Int, limit: Int): List<Biomarker>

    @Query("SELECT * FROM biomarker_table WHERE userId = :uId ORDER BY timestamp DESC")
    fun getAllBiomarkers(uId: Int): Flow<List<Biomarker>>

    @Query("DELETE FROM biomarker_table WHERE userId = :uId")
    suspend fun deleteAllBiomarkers(uId: Int)
}