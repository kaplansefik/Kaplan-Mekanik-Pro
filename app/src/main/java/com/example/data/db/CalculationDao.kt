package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.repository.BackupRestoreSummary
import kotlinx.coroutines.flow.Flow

@Dao
interface CalculationDao {
    @Query("SELECT * FROM calculations ORDER BY timestamp DESC")
    fun getAllCalculations(): Flow<List<CalculationEntity>>

    @Query("SELECT * FROM calculations WHERE isFavorite = 1 ORDER BY timestamp DESC")
    fun getFavoriteCalculations(): Flow<List<CalculationEntity>>

    @Query("SELECT * FROM calculations WHERE isFavorite = 1 ORDER BY timestamp DESC")
    suspend fun getFavoriteCalculationsSnapshot(): List<CalculationEntity>

    @Query("SELECT * FROM calculations WHERE title = :title AND category = :category AND inputSummary = :inputSummary ORDER BY timestamp DESC LIMIT 1")
    suspend fun findExistingCalculation(title: String, category: String, inputSummary: String): CalculationEntity?

    @Query("SELECT * FROM calculations WHERE category = :category ORDER BY timestamp DESC")
    fun getCalculationsByCategory(category: String): Flow<List<CalculationEntity>>

    @Query("SELECT * FROM calculations WHERE title LIKE '%' || :query || '%' OR inputSummary LIKE '%' || :query || '%' OR resultSummary LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchCalculations(query: String): Flow<List<CalculationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalculation(calculation: CalculationEntity): Long

    @Update
    suspend fun updateCalculation(calculation: CalculationEntity)

    @Query("SELECT * FROM calculations ORDER BY timestamp DESC")
    suspend fun getAllCalculationsSnapshot(): List<CalculationEntity>

    @Query("SELECT * FROM calculations WHERE title = :title AND category = :category AND inputSummary = :inputSummary AND timestamp = :timestamp LIMIT 1")
    suspend fun findExactCalculation(
        title: String,
        category: String,
        inputSummary: String,
        timestamp: Long
    ): CalculationEntity?

    @Query("UPDATE calculations SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: Long, isFavorite: Boolean)

    @Transaction
    suspend fun restoreBackupBatch(records: List<CalculationEntity>): BackupRestoreSummary {
        var inserted = 0
        var skippedDuplicates = 0
        var updatedFavorites = 0
        records.forEach { rec ->
            val exact = findExactCalculation(
                title = rec.title,
                category = rec.category,
                inputSummary = rec.inputSummary,
                timestamp = rec.timestamp
            )
            if (exact != null) {
                if (rec.isFavorite && !exact.isFavorite) {
                    updateFavorite(exact.id, true)
                    updatedFavorites++
                }
                skippedDuplicates++
            } else {
                insertCalculation(rec.copy(id = 0))
                inserted++
            }
        }
        return BackupRestoreSummary(
            totalRecordsInBackup = records.size,
            insertedCount = inserted,
            skippedDuplicatesCount = skippedDuplicates,
            updatedFavoritesCount = updatedFavorites
        )
    }

    @Query("DELETE FROM calculations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM calculations WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM calculations")
    suspend fun clearAll()
}
