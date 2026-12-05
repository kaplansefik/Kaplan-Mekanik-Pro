package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KeywayStandardDao {

    @Query("SELECT * FROM keyway_standards ORDER BY minDiameterMm ASC")
    fun getAllStandards(): Flow<List<KeywayStandardEntity>>

    @Query("SELECT * FROM keyway_standards ORDER BY minDiameterMm ASC")
    suspend fun getAllStandardsSync(): List<KeywayStandardEntity>

    @Query("""
        SELECT * FROM keyway_standards
        WHERE (:diameter <= 8.0 AND :diameter >= minDiameterMm AND :diameter <= maxDiameterMm)
           OR (:diameter > 8.0 AND :diameter > minDiameterMm AND :diameter <= maxDiameterMm)
        LIMIT 1
    """)
    suspend fun findForDiameter(diameter: Double): KeywayStandardEntity?

    @Query("SELECT COUNT(*) FROM keyway_standards")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(standards: List<KeywayStandardEntity>)
}
