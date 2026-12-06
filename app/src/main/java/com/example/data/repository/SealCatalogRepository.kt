package com.example.data.repository

import com.example.data.db.SealCatalogDao
import com.example.data.db.SealCatalogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SealCatalogRepository(
    private val dao: SealCatalogDao,
    autoSync: Boolean = true
) {

    private val syncMutex = Mutex()
    private val initJob: Job? = if (autoSync) {
        CoroutineScope(Dispatchers.IO).launch {
            syncVerifiedCatalog()
        }
    } else {
        null
    }

    suspend fun awaitInitialSync() {
        initJob?.join()
    }

    /**
     * Controlled catalog synchronization:
     * - Serialized via Mutex so concurrent callers never double-seed the catalog.
     * - Validates seed records and removes any duplicate (manufacturer, code) or malformed rows
     *   in Room without deleting user favorites.
     * - Updates existing entries only when their catalogRevision is lower than seed revision,
     *   preserving the user's `isFavorite` flag.
     */
    suspend fun syncVerifiedCatalog() = syncMutex.withLock {
        val validSeeds = com.example.domain.calculations.SealSearchEngine
            .validateAndDeduplicateCatalog(SealCatalogSeedData.verifiedSeals)
            .validUniqueSeals

        val existing = dao.getAllSealsSnapshot()
        if (existing.isEmpty()) {
            if (validSeeds.isNotEmpty()) {
                dao.insertAll(validSeeds)
            }
            return@withLock
        }

        // Remove duplicate or malformed stored records while preserving any favorite flag
        val malformedIds = mutableListOf<Long>()
        val duplicateIdsToDelete = mutableListOf<Long>()
        val existingByKey = linkedMapOf<String, SealCatalogEntity>()
        val favoriteRestoreTargets = mutableListOf<SealCatalogEntity>()

        for (row in existing) {
            if (!com.example.domain.calculations.SealSearchEngine.isValidCatalogRecord(row)) {
                if (row.id != 0L) malformedIds.add(row.id)
                continue
            }
            val key = com.example.domain.calculations.SealSearchEngine.catalogKey(row)
            val kept = existingByKey[key]
            if (kept == null) {
                existingByKey[key] = row
            } else {
                // Keep the higher revision (or earlier id), preserve favorite flag
                val keepNew = row.catalogRevision > kept.catalogRevision
                val mergedFav = kept.isFavorite || row.isFavorite
                if (keepNew) {
                    if (kept.id != 0L) duplicateIdsToDelete.add(kept.id)
                    val updated = if (mergedFav && !row.isFavorite) row.copy(isFavorite = true) else row
                    existingByKey[key] = updated
                    if (mergedFav && !row.isFavorite) favoriteRestoreTargets.add(updated)
                } else {
                    if (row.id != 0L) duplicateIdsToDelete.add(row.id)
                    if (mergedFav && !kept.isFavorite) {
                        val updated = kept.copy(isFavorite = true)
                        existingByKey[key] = updated
                        favoriteRestoreTargets.add(updated)
                    }
                }
            }
        }

        val idsToDelete = (malformedIds + duplicateIdsToDelete).distinct()
        if (idsToDelete.isNotEmpty()) {
            dao.deleteByIds(idsToDelete)
        }
        if (favoriteRestoreTargets.isNotEmpty()) {
            dao.updateAll(favoriteRestoreTargets)
        }

        val toInsert = mutableListOf<SealCatalogEntity>()
        val toUpdate = mutableListOf<SealCatalogEntity>()

        for (seed in validSeeds) {
            val key = com.example.domain.calculations.SealSearchEngine.catalogKey(seed)
            val current = existingByKey[key]
            if (current == null) {
                toInsert.add(seed)
            } else if (current.catalogRevision < seed.catalogRevision) {
                toUpdate.add(seed.copy(id = current.id, isFavorite = current.isFavorite))
            }
        }

        if (toInsert.isNotEmpty()) {
            dao.insertAll(toInsert)
        }
        if (toUpdate.isNotEmpty()) {
            dao.updateAll(toUpdate)
        }
    }

    suspend fun auditCatalogIntegrity(): com.example.domain.calculations.SealCatalogIntegrityReport {
        val snapshot = dao.getAllSealsSnapshot()
        return com.example.domain.calculations.SealSearchEngine.validateAndDeduplicateCatalog(snapshot)
    }

    val allSeals: Flow<List<SealCatalogEntity>> = dao.getAllSeals()

    val favoriteSeals: Flow<List<SealCatalogEntity>> = dao.getFavoriteSeals()

    suspend fun getAllSnapshot(): List<SealCatalogEntity> {
        syncVerifiedCatalog()
        return dao.getAllSealsSnapshot()
    }

    fun filter(
        manufacturer: String? = null,
        material: String? = null,
        query: String? = null
    ): Flow<List<SealCatalogEntity>> {
        val cleanMan = normalizeManufacturer(manufacturer)
        val cleanMat = normalizeMaterial(material)
        val cleanQuery = if (query.isNullOrBlank()) null else query.trim()
        return dao.filterSeals(
            manufacturer = cleanMan,
            material = cleanMat,
            query = cleanQuery
        )
    }

    suspend fun queryDimensionCandidates(
        d: Double?,
        outerD: Double?,
        b: Double?,
        searchWindowMm: Double,
        manufacturer: String? = null,
        material: String? = null
    ): List<SealCatalogEntity> {
        syncVerifiedCatalog()
        val cleanMan = normalizeManufacturer(manufacturer)
        val cleanMat = normalizeMaterial(material)
        val win = searchWindowMm.coerceAtLeast(0.05)
        return dao.findByDimensions(
            minD = d?.let { (it - win).coerceAtLeast(0.0) },
            maxD = d?.let { it + win },
            minOuterD = outerD?.let { (it - win).coerceAtLeast(0.0) },
            maxOuterD = outerD?.let { it + win },
            minB = b?.let { (it - win).coerceAtLeast(0.0) },
            maxB = b?.let { it + win },
            manufacturer = cleanMan,
            material = cleanMat
        )
    }

    suspend fun setFavorite(sealId: Long, isFavorite: Boolean) {
        dao.setFavorite(sealId, isFavorite)
    }

    suspend fun getByCode(code: String): SealCatalogEntity? = dao.getByCode(code)

    suspend fun getByManufacturerAndCode(manufacturer: String?, code: String): SealCatalogEntity? {
        return if (!manufacturer.isNullOrBlank()) {
            dao.getByManufacturerAndCode(manufacturer, code) ?: dao.getByCode(code)
        } else {
            dao.getByCode(code)
        }
    }

    private fun normalizeManufacturer(manufacturer: String?): String? {
        return when {
            manufacturer.isNullOrBlank() ||
                manufacturer.equals("Tümü", ignoreCase = true) ||
                manufacturer.equals("Tüm Üreticiler", ignoreCase = true) -> null
            else -> manufacturer
        }
    }

    private fun normalizeMaterial(material: String?): String? {
        return when {
            material.isNullOrBlank() ||
                material.equals("Tümü", ignoreCase = true) ||
                material.equals("Tüm Malzemeler", ignoreCase = true) -> null
            else -> material
        }
    }
}
