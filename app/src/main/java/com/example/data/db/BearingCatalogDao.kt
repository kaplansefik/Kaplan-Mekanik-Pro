package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BearingCatalogDao {

    @Query("SELECT * FROM bearing_catalog ORDER BY innerDiameterMm ASC, outerDiameterMm ASC, widthMm ASC, code ASC")
    fun getAllBearings(): Flow<List<BearingCatalogEntity>>

    @Query("SELECT * FROM bearing_catalog ORDER BY innerDiameterMm ASC, outerDiameterMm ASC, widthMm ASC, code ASC")
    suspend fun getAllBearingsSnapshot(): List<BearingCatalogEntity>

    @Query("""
        SELECT * FROM bearing_catalog 
        WHERE (:manufacturer IS NULL OR manufacturer = :manufacturer OR (:manufacturer = 'KOYO' AND manufacturer LIKE 'KOYO%'))
        AND (:category IS NULL OR category LIKE '%' || :category || '%' OR (:category = 'Sabit' AND category LIKE '%Bilyalı%'))
        AND (:minD IS NULL OR innerDiameterMm >= :minD)
        AND (:maxD IS NULL OR innerDiameterMm <= :maxD)
        AND (:minOuterD IS NULL OR outerDiameterMm >= :minOuterD)
        AND (:maxOuterD IS NULL OR outerDiameterMm <= :maxOuterD)
        AND (:minB IS NULL OR widthMm >= :minB)
        AND (:maxB IS NULL OR widthMm <= :maxB)
        AND (:query IS NULL OR 
             code LIKE '%' || :query || '%' OR 
             series LIKE '%' || :query || '%' OR 
             manufacturer LIKE '%' || :query || '%' OR 
             (manufacturer || ' ' || code) LIKE '%' || :query || '%')
        ORDER BY innerDiameterMm ASC, outerDiameterMm ASC, widthMm ASC, code ASC
    """)
    fun filterBearings(
        manufacturer: String? = null,
        category: String? = null,
        minD: Double? = null,
        maxD: Double? = null,
        minOuterD: Double? = null,
        maxOuterD: Double? = null,
        minB: Double? = null,
        maxB: Double? = null,
        query: String? = null
    ): Flow<List<BearingCatalogEntity>>

    @Query("""
        SELECT * FROM bearing_catalog
        WHERE (:minD IS NULL OR innerDiameterMm >= :minD)
        AND (:maxD IS NULL OR innerDiameterMm <= :maxD)
        AND (:minOuterD IS NULL OR outerDiameterMm >= :minOuterD)
        AND (:maxOuterD IS NULL OR outerDiameterMm <= :maxOuterD)
        AND (:minB IS NULL OR widthMm >= :minB)
        AND (:maxB IS NULL OR widthMm <= :maxB)
        AND (:manufacturer IS NULL OR manufacturer = :manufacturer OR (:manufacturer = 'KOYO' AND manufacturer LIKE 'KOYO%'))
        AND (:category IS NULL OR category LIKE '%' || :category || '%' OR (:category = 'Sabit' AND category LIKE '%Bilyalı%'))
        ORDER BY innerDiameterMm ASC, outerDiameterMm ASC, widthMm ASC, dynamicRatingC_kN DESC
    """)
    suspend fun findByDimensions(
        minD: Double? = null,
        maxD: Double? = null,
        minOuterD: Double? = null,
        maxOuterD: Double? = null,
        minB: Double? = null,
        maxB: Double? = null,
        manufacturer: String? = null,
        category: String? = null
    ): List<BearingCatalogEntity>

    @Query("SELECT * FROM bearing_catalog WHERE code = :code LIMIT 1")
    suspend fun getByCode(code: String): BearingCatalogEntity?

    @Query("SELECT * FROM bearing_catalog WHERE manufacturer = :manufacturer AND code = :code LIMIT 1")
    suspend fun getByManufacturerAndCode(manufacturer: String, code: String): BearingCatalogEntity?

    @Query("SELECT * FROM bearing_catalog WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Long>): List<BearingCatalogEntity>

    @Query("SELECT COUNT(*) FROM bearing_catalog")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(bearings: List<BearingCatalogEntity>)
}
