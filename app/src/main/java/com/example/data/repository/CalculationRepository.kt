package com.example.data.repository

import com.example.data.db.CalculationDao
import com.example.data.db.CalculationEntity
import com.example.domain.history.HistoryPrefillBus
import kotlinx.coroutines.flow.Flow

class CalculationRepository(private val dao: CalculationDao) {
    var onCalculationSavedListener: (() -> Unit)? = null

    val allCalculations: Flow<List<CalculationEntity>> = dao.getAllCalculations()
    val favoriteCalculations: Flow<List<CalculationEntity>> = dao.getFavoriteCalculations()

    fun search(query: String): Flow<List<CalculationEntity>> = dao.searchCalculations(query)
    fun getByCategory(category: String): Flow<List<CalculationEntity>> = dao.getCalculationsByCategory(category)

    suspend fun getSnapshot(): List<CalculationEntity> = dao.getAllCalculationsSnapshot()

    suspend fun save(calculation: CalculationEntity, createNewEntry: Boolean = false): Long {
        val shouldInsertNew = createNewEntry || HistoryPrefillBus.consumeSaveAsNew()
        val savedId = if (shouldInsertNew) {
            dao.insertCalculation(calculation.copy(id = 0))
        } else {
            val existing = dao.findExistingCalculation(
                title = calculation.title,
                category = calculation.category,
                inputSummary = calculation.inputSummary
            )
            if (existing != null) {
                val updated = calculation.copy(
                    id = existing.id,
                    isFavorite = calculation.isFavorite || existing.isFavorite,
                    timestamp = System.currentTimeMillis()
                )
                dao.updateCalculation(updated)
                existing.id
            } else {
                dao.insertCalculation(calculation)
            }
        }
        runCatching { onCalculationSavedListener?.invoke() }
        return savedId
    }

    suspend fun setFavorite(id: Long, isFavorite: Boolean) = dao.updateFavorite(id, isFavorite)
    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun deleteByIds(ids: Collection<Long>): Int {
        val distinctIds = ids.distinct()
        if (distinctIds.isEmpty()) return 0
        distinctIds.chunked(500).forEach { chunk ->
            dao.deleteByIds(chunk)
        }
        return distinctIds.size
    }

    suspend fun restoreBackupRecords(records: List<CalculationEntity>): BackupRestoreSummary {
        val summary = dao.restoreBackupBatch(records)
        if (summary.insertedCount > 0) {
            runCatching { onCalculationSavedListener?.invoke() }
        }
        return summary
    }

    suspend fun clearAll() = dao.clearAll()
}

data class BackupRestoreSummary(
    val totalRecordsInBackup: Int,
    val insertedCount: Int,
    val skippedDuplicatesCount: Int,
    val updatedFavoritesCount: Int = 0
)
