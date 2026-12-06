package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SealCatalogDao {

    @Query("SELECT * FROM seal_catalog ORDER BY innerDiameterMm ASC, outerDiameterMm ASC, widthMm ASC, manufacturer ASC, code ASC")
    fun getAllSeals(): Flow<List<SealCatalogEntity>>

    @Query("SELECT * FROM seal_catalog ORDER BY innerDiameterMm ASC, outerDiameterMm ASC, widthMm ASC, manufacturer ASC, code ASC")
    suspend fun getAllSealsSnapshot(): List<SealCatalogEntity>

    @Query("SELECT * FROM seal_catalog WHERE isFavorite = 1 ORDER BY innerDiameterMm ASC, outerDiameterMm ASC, code ASC")
    fun getFavoriteSeals(): Flow<List<SealCatalogEntity>>

    @Query("SELECT * FROM seal_catalog WHERE isFavorite = 1 ORDER BY innerDiameterMm ASC, outerDiameterMm ASC, code ASC")
    suspend fun getFavoriteSealsSnapshot(): List<SealCatalogEntity>

    @Query("""
        SELECT * FROM seal_catalog
        WHERE (:manufacturer IS NULL OR manufacturer = :manufacturer)
        AND (:material IS NULL OR material = :material)
        AND (:query IS NULL OR
             code LIKE '%' || :query || '%' OR
             series LIKE '%' || :query || '%' OR
             manufacturer LIKE '%' || :query || '%' OR
             standards LIKE '%' || :query || '%' OR
             material LIKE '%' || :query || '%' OR
             sealType LIKE '%' || :query || '%' OR
             (manufacturer || ' ' || code) LIKE '%' || :query || '%')
        ORDER BY innerDiameterMm ASC, outerDiameterMm ASC, widthMm ASC, manufacturer ASC, code ASC
    """)
    fun filterSeals(
        manufacturer: String? = null,
        material: String? = null,
        query: String? = null
    ): Flow<List<SealCatalogEntity>>

    @Query("""
        SELECT * FROM seal_catalog
        WHERE (:minD IS NULL OR innerDiameterMm >= :minD)
        AND (:maxD IS NULL OR innerDiameterMm <= :maxD)
        AND (:minOuterD IS NULL OR outerDiameterMm >= :minOuterD)
        AND (:maxOuterD IS NULL OR outerDiameterMm <= :maxOuterD)
        AND (:minB IS NULL OR widthMm >= :minB)
        AND (:maxB IS NULL OR widthMm <= :maxB)
        AND (:manufacturer IS NULL OR manufacturer = :manufacturer)
        AND (:material IS NULL OR material = :material)
        ORDER BY innerDiameterMm ASC, outerDiameterMm ASC, widthMm ASC, manufacturer ASC, code ASC
    """)
    suspend fun findByDimensions(
        minD: Double? = null,
        maxD: Double? = null,
        minOuterD: Double? = null,
        maxOuterD: Double? = null,
        minB: Double? = null,
        maxB: Double? = null,
        manufacturer: String? = null,
        material: String? = null
    ): List<SealCatalogEntity>

    @Query("UPDATE seal_catalog SET isFavorite = :isFavorite WHERE id = :sealId")
    suspend fun setFavorite(sealId: Long, isFavorite: Boolean)

    @Query("SELECT * FROM seal_catalog WHERE code = :code LIMIT 1")
    suspend fun getByCode(code: String): SealCatalogEntity?

    @Query("SELECT * FROM seal_catalog WHERE manufacturer = :manufacturer AND code = :code LIMIT 1")
    suspend fun getByManufacturerAndCode(manufacturer: String, code: String): SealCatalogEntity?

    @Query("SELECT COUNT(*) FROM seal_catalog")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(seals: List<SealCatalogEntity>)

    @Update
    suspend fun updateAll(seals: List<SealCatalogEntity>)

    @Query("DELETE FROM seal_catalog WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)
}
