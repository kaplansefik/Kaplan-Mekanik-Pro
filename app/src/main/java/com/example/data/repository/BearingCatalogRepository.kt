package com.example.data.repository

import com.example.data.db.BearingCatalogDao
import com.example.data.db.BearingCatalogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class BearingCatalogRepository(
    private val dao: BearingCatalogDao,
    private val autoSync: Boolean = true
) {

    init {
        if (autoSync) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { syncVerifiedCatalog() }
            }
        }
    }

    suspend fun syncVerifiedCatalog() {
        val existing = dao.getAllBearingsSnapshot()
        if (existing.isEmpty()) {
            dao.insertAll(initialCatalogData)
        } else {
            val existingKeys = existing.map { "${it.manufacturer.uppercase()}|${it.code.uppercase()}" }.toHashSet()
            val missing = initialCatalogData.filter {
                "${it.manufacturer.uppercase()}|${it.code.uppercase()}" !in existingKeys
            }
            if (missing.isNotEmpty()) {
                dao.insertAll(missing)
            }
        }
    }

    val allBearings: Flow<List<BearingCatalogEntity>> = dao.getAllBearings()

    suspend fun getAllSnapshot(): List<BearingCatalogEntity> {
        syncVerifiedCatalog()
        return dao.getAllBearingsSnapshot()
    }

    fun filter(
        manufacturer: String? = null,
        category: String? = null,
        minD: Double? = null,
        maxD: Double? = null,
        minOuterD: Double? = null,
        maxOuterD: Double? = null,
        minB: Double? = null,
        maxB: Double? = null,
        query: String? = null
    ): Flow<List<BearingCatalogEntity>> {
        val cleanQuery = if (query.isNullOrBlank()) null else query.trim()
        val cleanMan = normalizeManufacturerFilter(manufacturer)
        val cleanCat = if (category.isNullOrBlank() || category == "Tümü") null else category
        return dao.filterBearings(
            manufacturer = cleanMan,
            category = cleanCat,
            minD = minD,
            maxD = maxD,
            minOuterD = minOuterD,
            maxOuterD = maxOuterD,
            minB = minB,
            maxB = maxB,
            query = cleanQuery
        )
    }

    /**
     * Queries local Room SQLite database for bearings within a candidate dimension window.
     * Supports omitting width (B = null) as well as manufacturer/type filters.
     */
    suspend fun queryDimensionCandidates(
        d: Double?,
        outerD: Double?,
        b: Double?,
        searchWindowMm: Double,
        manufacturer: String? = null,
        category: String? = null
    ): List<BearingCatalogEntity> {
        syncVerifiedCatalog()
        val cleanMan = normalizeManufacturerFilter(manufacturer)
        val cleanCat = if (category.isNullOrBlank() || category == "Tümü") null else category
        val win = searchWindowMm.coerceAtLeast(0.05)
        return dao.findByDimensions(
            minD = d?.let { (it - win).coerceAtLeast(0.0) },
            maxD = d?.let { it + win },
            minOuterD = outerD?.let { (it - win).coerceAtLeast(0.0) },
            maxOuterD = outerD?.let { it + win },
            minB = b?.let { (it - win).coerceAtLeast(0.0) },
            maxB = b?.let { it + win },
            manufacturer = cleanMan,
            category = cleanCat
        )
    }

    suspend fun getByCode(code: String): BearingCatalogEntity? = dao.getByCode(code)

    suspend fun getByManufacturerAndCode(manufacturer: String?, code: String): BearingCatalogEntity? {
        return if (!manufacturer.isNullOrBlank()) {
            dao.getByManufacturerAndCode(manufacturer, code) ?: dao.getByCode(code)
        } else {
            dao.getByCode(code)
        }
    }

    suspend fun getByIds(ids: List<Long>): List<BearingCatalogEntity> = dao.getByIds(ids)

    private fun normalizeManufacturerFilter(manufacturer: String?): String? {
        return when {
            manufacturer.isNullOrBlank() || manufacturer == "Tümü" || manufacturer == "Tüm Üreticiler" -> null
            manufacturer.startsWith("FAG", ignoreCase = true) -> "FAG"
            manufacturer.contains("KOYO", ignoreCase = true) -> "KOYO"
            else -> manufacturer
        }
    }

    companion object {
        const val CATALOG_LAST_UPDATED = "12.11.2026 • Rev. 2024/2025 (ISO 15 / ISO 76 / ISO 281)"
        const val CATALOG_SOURCES_SUMMARY = "SKF, Schaeffler FAG, NSK, NTN, Timken, JTEKT KOYO Resmi Katalogları"

        val initialCatalogData: List<BearingCatalogEntity> = listOf(
            // ================== SKF ==================
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "6200-2RSH",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 10.0,
                outerDiameterMm = 30.0,
                widthMm = 9.0,
                dynamicRatingC_kN = 5.4,
                staticRatingC0_kN = 2.36,
                speedLimitRpm = 17000.0,
                referenceSpeedRpm = 56000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "SKF Genel Rulman Kataloğu 2024 (ISO 15)",
                catalogVersionDate = "2024 Rev.4"
            ),
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "6201-2RSH",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 12.0,
                outerDiameterMm = 32.0,
                widthMm = 10.0,
                dynamicRatingC_kN = 7.28,
                staticRatingC0_kN = 3.1,
                speedLimitRpm = 15000.0,
                referenceSpeedRpm = 50000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "SKF Genel Rulman Kataloğu 2024 (ISO 15)",
                catalogVersionDate = "2024 Rev.4"
            ),
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "6202-2RSH",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 15.0,
                outerDiameterMm = 35.0,
                widthMm = 11.0,
                dynamicRatingC_kN = 8.06,
                staticRatingC0_kN = 3.75,
                speedLimitRpm = 13000.0,
                referenceSpeedRpm = 43000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "SKF Genel Rulman Kataloğu 2024 (ISO 15)",
                catalogVersionDate = "2024 Rev.4"
            ),
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "6203-2RSH",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 17.0,
                outerDiameterMm = 40.0,
                widthMm = 12.0,
                dynamicRatingC_kN = 9.95,
                staticRatingC0_kN = 4.75,
                speedLimitRpm = 12000.0,
                referenceSpeedRpm = 38000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "SKF Genel Rulman Kataloğu 2024 (ISO 15)",
                catalogVersionDate = "2024 Rev.4"
            ),
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "6204-2RSH",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 20.0,
                outerDiameterMm = 47.0,
                widthMm = 14.0,
                dynamicRatingC_kN = 13.5,
                staticRatingC0_kN = 6.55,
                speedLimitRpm = 18000.0,
                referenceSpeedRpm = 32000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "SKF Genel Rulman Kataloğu 2024 (ISO 15)",
                catalogVersionDate = "2024 Rev.4"
            ),
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "6005-2RS1",
                series = "6000",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 25.0,
                outerDiameterMm = 47.0,
                widthMm = 12.0,
                dynamicRatingC_kN = 11.9,
                staticRatingC0_kN = 6.55,
                speedLimitRpm = 9500.0,
                referenceSpeedRpm = 30000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "SKF Genel Rulman Kataloğu 2024 (ISO 15)",
                catalogVersionDate = "2024 Rev.4"
            ),
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "6305-2Z",
                series = "6300",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 25.0,
                outerDiameterMm = 62.0,
                widthMm = 17.0,
                dynamicRatingC_kN = 23.4,
                staticRatingC0_kN = 11.6,
                speedLimitRpm = 13000.0,
                referenceSpeedRpm = 24000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "SKF Genel Rulman Kataloğu 2024 (ISO 15)",
                catalogVersionDate = "2024 Rev.4"
            ),
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "6008-2RS",
                series = "6000",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 40.0,
                outerDiameterMm = 68.0,
                widthMm = 15.0,
                dynamicRatingC_kN = 17.8,
                staticRatingC0_kN = 11.6,
                speedLimitRpm = 11000.0,
                referenceSpeedRpm = 22000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "SKF Genel Rulman Kataloğu 2024 (ISO 15)",
                catalogVersionDate = "2024 Rev.4"
            ),
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "6205-2RSH",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 25.0,
                outerDiameterMm = 52.0,
                widthMm = 15.0,
                dynamicRatingC_kN = 14.8,
                staticRatingC0_kN = 7.8,
                speedLimitRpm = 15000.0,
                referenceSpeedRpm = 28000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "SKF Genel Rulman Kataloğu 2024 (ISO 15)",
                catalogVersionDate = "2024 Rev.4"
            ),
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "6308-2Z",
                series = "6300",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 40.0,
                outerDiameterMm = 90.0,
                widthMm = 23.0,
                dynamicRatingC_kN = 42.3,
                staticRatingC0_kN = 24.0,
                speedLimitRpm = 9500.0,
                referenceSpeedRpm = 16000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "SKF Genel Rulman Kataloğu 2024 (ISO 15)",
                catalogVersionDate = "2024 Rev.4"
            ),
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "6210-2RS1",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 50.0,
                outerDiameterMm = 90.0,
                widthMm = 20.0,
                dynamicRatingC_kN = 37.1,
                staticRatingC0_kN = 23.2,
                speedLimitRpm = 4800.0,
                referenceSpeedRpm = 15000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "SKF Genel Rulman Kataloğu 2024 (ISO 15)",
                catalogVersionDate = "2024 Rev.4"
            ),
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "7208 BECBP",
                series = "7200",
                category = "Açısal Temaslı Bilyalı Rulman",
                innerDiameterMm = 40.0,
                outerDiameterMm = 80.0,
                widthMm = 18.0,
                dynamicRatingC_kN = 36.5,
                staticRatingC0_kN = 26.0,
                speedLimitRpm = 11000.0,
                referenceSpeedRpm = 11000.0,
                isRoller = false,
                defaultX = 0.35,
                defaultY = 0.57,
                catalogSource = "SKF Genel Rulman Kataloğu 2024 (40° Temas)",
                catalogVersionDate = "2024 Rev.4"
            ),
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "NU 208 ECP",
                series = "NU 200",
                category = "Silindirik Makaralı Rulman",
                innerDiameterMm = 40.0,
                outerDiameterMm = 80.0,
                widthMm = 18.0,
                dynamicRatingC_kN = 56.1,
                staticRatingC0_kN = 51.0,
                speedLimitRpm = 10000.0,
                referenceSpeedRpm = 9500.0,
                isRoller = true,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "SKF Silindirik Makaralı Rulmanlar",
                catalogVersionDate = "2024 Rev.4"
            ),
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "22210 E",
                series = "22200",
                category = "Oynak Makaralı Rulman",
                innerDiameterMm = 50.0,
                outerDiameterMm = 90.0,
                widthMm = 23.0,
                dynamicRatingC_kN = 104.0,
                staticRatingC0_kN = 108.0,
                speedLimitRpm = 8000.0,
                referenceSpeedRpm = 7500.0,
                isRoller = true,
                defaultX = 1.0,
                defaultY = 2.8,
                catalogSource = "SKF Spherical Roller Bearings",
                catalogVersionDate = "2024 Rev.4"
            ),
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "30208 J2/Q",
                series = "30200",
                category = "Konik Makaralı Rulman",
                innerDiameterMm = 40.0,
                outerDiameterMm = 80.0,
                widthMm = 19.75,
                dynamicRatingC_kN = 63.8,
                staticRatingC0_kN = 69.5,
                speedLimitRpm = 7500.0,
                referenceSpeedRpm = 7000.0,
                isRoller = true,
                defaultX = 0.4,
                defaultY = 1.6,
                catalogSource = "SKF Tapered Roller Bearings",
                catalogVersionDate = "2024 Rev.4"
            ),
            BearingCatalogEntity(
                manufacturer = "SKF",
                code = "51108",
                series = "51100",
                category = "Eksenel Rulman",
                innerDiameterMm = 40.0,
                outerDiameterMm = 60.0,
                widthMm = 13.0,
                dynamicRatingC_kN = 26.5,
                staticRatingC0_kN = 63.0,
                speedLimitRpm = 4500.0,
                referenceSpeedRpm = 3800.0,
                isRoller = false,
                defaultX = 0.0,
                defaultY = 1.0,
                catalogSource = "SKF Thrust Ball Bearings (Tek Yönlü)",
                catalogVersionDate = "2024 Rev.4"
            ),

            // ================== FAG (Schaeffler) ==================
            BearingCatalogEntity(
                manufacturer = "FAG",
                code = "6204-C-2HRS",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 20.0,
                outerDiameterMm = 47.0,
                widthMm = 14.0,
                dynamicRatingC_kN = 13.6,
                staticRatingC0_kN = 6.6,
                speedLimitRpm = 12000.0,
                referenceSpeedRpm = 19000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "Schaeffler FAG Rolling Bearings Catalogue HR1",
                catalogVersionDate = "2024 Rev."
            ),
            BearingCatalogEntity(
                manufacturer = "FAG",
                code = "6205-C3",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 25.0,
                outerDiameterMm = 52.0,
                widthMm = 15.0,
                dynamicRatingC_kN = 14.9,
                staticRatingC0_kN = 7.8,
                speedLimitRpm = 17000.0,
                referenceSpeedRpm = 16000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "Schaeffler FAG Rolling Bearings Catalogue HR1",
                catalogVersionDate = "2023/2024"
            ),
            BearingCatalogEntity(
                manufacturer = "FAG",
                code = "22205-E1-XL",
                series = "22200",
                category = "Oynak Makaralı Rulman",
                innerDiameterMm = 25.0,
                outerDiameterMm = 52.0,
                widthMm = 18.0,
                dynamicRatingC_kN = 49.0,
                staticRatingC0_kN = 44.5,
                speedLimitRpm = 13000.0,
                referenceSpeedRpm = 10800.0,
                isRoller = true,
                defaultX = 1.0,
                defaultY = 2.0,
                catalogSource = "Schaeffler FAG X-life Spherical Roller",
                catalogVersionDate = "2024 Rev."
            ),
            BearingCatalogEntity(
                manufacturer = "FAG",
                code = "6306-2RSR",
                series = "6300",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 30.0,
                outerDiameterMm = 72.0,
                widthMm = 19.0,
                dynamicRatingC_kN = 29.5,
                staticRatingC0_kN = 16.0,
                speedLimitRpm = 11000.0,
                referenceSpeedRpm = 12000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "Schaeffler FAG Catalogue HR1",
                catalogVersionDate = "2023/2024"
            ),
            BearingCatalogEntity(
                manufacturer = "FAG",
                code = "7308-B-XL-TVP",
                series = "7300",
                category = "Açısal Temaslı Bilyalı Rulman",
                innerDiameterMm = 40.0,
                outerDiameterMm = 90.0,
                widthMm = 23.0,
                dynamicRatingC_kN = 49.0,
                staticRatingC0_kN = 33.5,
                speedLimitRpm = 9500.0,
                referenceSpeedRpm = 9000.0,
                isRoller = false,
                defaultX = 0.35,
                defaultY = 0.57,
                catalogSource = "Schaeffler FAG X-life Series",
                catalogVersionDate = "2023/2024"
            ),
            BearingCatalogEntity(
                manufacturer = "FAG",
                code = "NJ 208-E-XL-TVP2",
                series = "NJ 200",
                category = "Silindirik Makaralı Rulman",
                innerDiameterMm = 40.0,
                outerDiameterMm = 80.0,
                widthMm = 18.0,
                dynamicRatingC_kN = 60.0,
                staticRatingC0_kN = 53.0,
                speedLimitRpm = 10000.0,
                referenceSpeedRpm = 9000.0,
                isRoller = true,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "Schaeffler FAG X-life Cylindrical",
                catalogVersionDate = "2023/2024"
            ),
            BearingCatalogEntity(
                manufacturer = "FAG",
                code = "22212-E1-XL",
                series = "22200",
                category = "Oynak Makaralı Rulman",
                innerDiameterMm = 60.0,
                outerDiameterMm = 110.0,
                widthMm = 28.0,
                dynamicRatingC_kN = 159.0,
                staticRatingC0_kN = 166.0,
                speedLimitRpm = 6700.0,
                referenceSpeedRpm = 5600.0,
                isRoller = true,
                defaultX = 1.0,
                defaultY = 2.8,
                catalogSource = "Schaeffler FAG Spherical Roller",
                catalogVersionDate = "2023/2024"
            ),
            BearingCatalogEntity(
                manufacturer = "FAG",
                code = "32208-A",
                series = "32200",
                category = "Konik Makaralı Rulman",
                innerDiameterMm = 40.0,
                outerDiameterMm = 80.0,
                widthMm = 24.75,
                dynamicRatingC_kN = 80.0,
                staticRatingC0_kN = 90.0,
                speedLimitRpm = 7500.0,
                referenceSpeedRpm = 6700.0,
                isRoller = true,
                defaultX = 0.4,
                defaultY = 1.5,
                catalogSource = "Schaeffler FAG Tapered Series",
                catalogVersionDate = "2023/2024"
            ),

            // ================== NSK ==================
            BearingCatalogEntity(
                manufacturer = "NSK",
                code = "6004 DDU",
                series = "6000",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 20.0,
                outerDiameterMm = 42.0,
                widthMm = 12.0,
                dynamicRatingC_kN = 9.4,
                staticRatingC0_kN = 5.0,
                speedLimitRpm = 11000.0,
                referenceSpeedRpm = 18000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "NSK Rolling Bearings Cat. No. E1102m",
                catalogVersionDate = "2024 Ed."
            ),
            BearingCatalogEntity(
                manufacturer = "NSK",
                code = "6205 DDU",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 25.0,
                outerDiameterMm = 52.0,
                widthMm = 15.0,
                dynamicRatingC_kN = 14.0,
                staticRatingC0_kN = 7.85,
                speedLimitRpm = 9000.0,
                referenceSpeedRpm = 15000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "NSK Rolling Bearings Cat. No. E1102m",
                catalogVersionDate = "2024 Ed."
            ),
            BearingCatalogEntity(
                manufacturer = "NSK",
                code = "6206 DDU",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 30.0,
                outerDiameterMm = 62.0,
                widthMm = 16.0,
                dynamicRatingC_kN = 19.5,
                staticRatingC0_kN = 11.3,
                speedLimitRpm = 12000.0,
                referenceSpeedRpm = 13000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "NSK Rolling Bearings Cat. No. E1102m",
                catalogVersionDate = "2024 Ed."
            ),
            BearingCatalogEntity(
                manufacturer = "NSK",
                code = "7206 B",
                series = "7200",
                category = "Açısal Temaslı Bilyalı Rulman",
                innerDiameterMm = 30.0,
                outerDiameterMm = 62.0,
                widthMm = 16.0,
                dynamicRatingC_kN = 22.1,
                staticRatingC0_kN = 14.1,
                speedLimitRpm = 13000.0,
                referenceSpeedRpm = 14000.0,
                isRoller = false,
                defaultX = 0.35,
                defaultY = 0.57,
                catalogSource = "NSK Precision & Standard Angular Contact",
                catalogVersionDate = "2024 Ed."
            ),
            BearingCatalogEntity(
                manufacturer = "NSK",
                code = "NU 210 W",
                series = "NU 200",
                category = "Silindirik Makaralı Rulman",
                innerDiameterMm = 50.0,
                outerDiameterMm = 90.0,
                widthMm = 20.0,
                dynamicRatingC_kN = 67.5,
                staticRatingC0_kN = 68.0,
                speedLimitRpm = 7500.0,
                referenceSpeedRpm = 7100.0,
                isRoller = true,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "NSK Cylindrical Roller Bearings Cat.",
                catalogVersionDate = "2024 Ed."
            ),
            BearingCatalogEntity(
                manufacturer = "NSK",
                code = "HR30206J",
                series = "30200",
                category = "Konik Makaralı Rulman",
                innerDiameterMm = 30.0,
                outerDiameterMm = 62.0,
                widthMm = 17.25,
                dynamicRatingC_kN = 43.5,
                staticRatingC0_kN = 46.5,
                speedLimitRpm = 8500.0,
                referenceSpeedRpm = 7500.0,
                isRoller = true,
                defaultX = 0.4,
                defaultY = 1.6,
                catalogSource = "NSK High Capacity Tapered Rollers",
                catalogVersionDate = "2024 Ed."
            ),
            BearingCatalogEntity(
                manufacturer = "NSK",
                code = "22216 EAE4",
                series = "22200",
                category = "Oynak Makaralı Rulman",
                innerDiameterMm = 80.0,
                outerDiameterMm = 140.0,
                widthMm = 33.0,
                dynamicRatingC_kN = 237.0,
                staticRatingC0_kN = 271.0,
                speedLimitRpm = 4500.0,
                referenceSpeedRpm = 4000.0,
                isRoller = true,
                defaultX = 1.0,
                defaultY = 2.8,
                catalogSource = "NSK HPS Spherical Roller Bearings",
                catalogVersionDate = "2024 Ed."
            ),

            // ================== NTN ==================
            BearingCatalogEntity(
                manufacturer = "NTN",
                code = "6205LLU",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 25.0,
                outerDiameterMm = 52.0,
                widthMm = 15.0,
                dynamicRatingC_kN = 14.0,
                staticRatingC0_kN = 7.85,
                speedLimitRpm = 9500.0,
                referenceSpeedRpm = 14000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "NTN Ball and Roller Bearings CAT. No. 2202-XI/E",
                catalogVersionDate = "2024"
            ),
            BearingCatalogEntity(
                manufacturer = "NTN",
                code = "6306LLU",
                series = "6300",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 30.0,
                outerDiameterMm = 72.0,
                widthMm = 19.0,
                dynamicRatingC_kN = 26.7,
                staticRatingC0_kN = 15.0,
                speedLimitRpm = 7500.0,
                referenceSpeedRpm = 11000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "NTN Ball and Roller Bearings CAT. No. 2202-XI/E",
                catalogVersionDate = "2024"
            ),
            BearingCatalogEntity(
                manufacturer = "NTN",
                code = "6208LLU",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 40.0,
                outerDiameterMm = 80.0,
                widthMm = 18.0,
                dynamicRatingC_kN = 32.5,
                staticRatingC0_kN = 19.9,
                speedLimitRpm = 9000.0,
                referenceSpeedRpm = 10000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "NTN Ball and Roller Bearings CAT. No. 2202-XI/E",
                catalogVersionDate = "2023"
            ),
            BearingCatalogEntity(
                manufacturer = "NTN",
                code = "7210B",
                series = "7200",
                category = "Açısal Temaslı Bilyalı Rulman",
                innerDiameterMm = 50.0,
                outerDiameterMm = 90.0,
                widthMm = 20.0,
                dynamicRatingC_kN = 41.5,
                staticRatingC0_kN = 33.0,
                speedLimitRpm = 8000.0,
                referenceSpeedRpm = 7500.0,
                isRoller = false,
                defaultX = 0.35,
                defaultY = 0.57,
                catalogSource = "NTN Engineering Catalog 2202",
                catalogVersionDate = "2023"
            ),
            BearingCatalogEntity(
                manufacturer = "NTN",
                code = "4T-30207",
                series = "30200",
                category = "Konik Makaralı Rulman",
                innerDiameterMm = 35.0,
                outerDiameterMm = 72.0,
                widthMm = 18.25,
                dynamicRatingC_kN = 53.0,
                staticRatingC0_kN = 57.5,
                speedLimitRpm = 7000.0,
                referenceSpeedRpm = 6300.0,
                isRoller = true,
                defaultX = 0.4,
                defaultY = 1.6,
                catalogSource = "NTN 4T Case-Carburized Tapered",
                catalogVersionDate = "2023"
            ),
            BearingCatalogEntity(
                manufacturer = "NTN",
                code = "22310 EAD1",
                series = "22300",
                category = "Oynak Makaralı Rulman",
                innerDiameterMm = 50.0,
                outerDiameterMm = 110.0,
                widthMm = 40.0,
                dynamicRatingC_kN = 212.0,
                staticRatingC0_kN = 216.0,
                speedLimitRpm = 5300.0,
                referenceSpeedRpm = 4500.0,
                isRoller = true,
                defaultX = 1.0,
                defaultY = 1.9,
                catalogSource = "NTN ULTAGE Spherical Roller Bearings",
                catalogVersionDate = "2023"
            ),

            // ================== TIMKEN ==================
            BearingCatalogEntity(
                manufacturer = "TIMKEN",
                code = "6205-2RS",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 25.0,
                outerDiameterMm = 52.0,
                widthMm = 15.0,
                dynamicRatingC_kN = 14.0,
                staticRatingC0_kN = 7.85,
                speedLimitRpm = 9500.0,
                referenceSpeedRpm = 14000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "Timken Deep Groove Ball Bearings Cat.",
                catalogVersionDate = "2024 Edition"
            ),
            BearingCatalogEntity(
                manufacturer = "TIMKEN",
                code = "30205M",
                series = "30200",
                category = "Konik Makaralı Rulman",
                innerDiameterMm = 25.0,
                outerDiameterMm = 52.0,
                widthMm = 16.25,
                dynamicRatingC_kN = 32.5,
                staticRatingC0_kN = 33.5,
                speedLimitRpm = 10000.0,
                referenceSpeedRpm = 9500.0,
                isRoller = true,
                defaultX = 0.4,
                defaultY = 1.5,
                catalogSource = "Timken Engineering Manual Vol.1 (ISO Tapered)",
                catalogVersionDate = "2024 Edition"
            ),
            BearingCatalogEntity(
                manufacturer = "TIMKEN",
                code = "30206",
                series = "30200",
                category = "Konik Makaralı Rulman",
                innerDiameterMm = 30.0,
                outerDiameterMm = 62.0,
                widthMm = 17.25,
                dynamicRatingC_kN = 42.8,
                staticRatingC0_kN = 45.5,
                speedLimitRpm = 8500.0,
                referenceSpeedRpm = 7200.0,
                isRoller = true,
                defaultX = 0.4,
                defaultY = 1.6,
                catalogSource = "Timken Metric Tapered Roller Bearings",
                catalogVersionDate = "2024 Edition"
            ),
            BearingCatalogEntity(
                manufacturer = "TIMKEN",
                code = "32210",
                series = "32200",
                category = "Konik Makaralı Rulman",
                innerDiameterMm = 50.0,
                outerDiameterMm = 90.0,
                widthMm = 24.75,
                dynamicRatingC_kN = 93.0,
                staticRatingC0_kN = 114.0,
                speedLimitRpm = 6300.0,
                referenceSpeedRpm = 5600.0,
                isRoller = true,
                defaultX = 0.4,
                defaultY = 1.5,
                catalogSource = "Timken Metric Tapered Roller Bearings",
                catalogVersionDate = "2024 Edition"
            ),
            BearingCatalogEntity(
                manufacturer = "TIMKEN",
                code = "22210EJW33",
                series = "22200",
                category = "Oynak Makaralı Rulman",
                innerDiameterMm = 50.0,
                outerDiameterMm = 90.0,
                widthMm = 23.0,
                dynamicRatingC_kN = 111.0,
                staticRatingC0_kN = 117.0,
                speedLimitRpm = 7500.0,
                referenceSpeedRpm = 6700.0,
                isRoller = true,
                defaultX = 1.0,
                defaultY = 2.8,
                catalogSource = "Timken Spherical Roller Bearing Catalog",
                catalogVersionDate = "2024 Edition"
            ),
            BearingCatalogEntity(
                manufacturer = "TIMKEN",
                code = "6207-2RS",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 35.0,
                outerDiameterMm = 72.0,
                widthMm = 17.0,
                dynamicRatingC_kN = 27.0,
                staticRatingC0_kN = 15.3,
                speedLimitRpm = 11000.0,
                referenceSpeedRpm = 12000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "Timken Deep Groove Ball Bearings Cat.",
                catalogVersionDate = "2024 Edition"
            ),

            // ================== KOYO / JTEKT ==================
            BearingCatalogEntity(
                manufacturer = "KOYO / JTEKT",
                code = "6204-2RS",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 20.0,
                outerDiameterMm = 47.0,
                widthMm = 14.0,
                dynamicRatingC_kN = 12.8,
                staticRatingC0_kN = 6.65,
                speedLimitRpm = 11000.0,
                referenceSpeedRpm = 15000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "JTEKT Koyo Ball & Roller Bearings Cat. No. B2001E",
                catalogVersionDate = "2024 Rev."
            ),
            BearingCatalogEntity(
                manufacturer = "KOYO / JTEKT",
                code = "6205-2RS",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 25.0,
                outerDiameterMm = 52.0,
                widthMm = 15.0,
                dynamicRatingC_kN = 14.0,
                staticRatingC0_kN = 7.85,
                speedLimitRpm = 10000.0,
                referenceSpeedRpm = 13000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "JTEKT Koyo Ball & Roller Bearings Cat. No. B2001E",
                catalogVersionDate = "2024 Rev."
            ),
            BearingCatalogEntity(
                manufacturer = "KOYO / JTEKT",
                code = "6305-2Z",
                series = "6300",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 25.0,
                outerDiameterMm = 62.0,
                widthMm = 17.0,
                dynamicRatingC_kN = 20.6,
                staticRatingC0_kN = 11.2,
                speedLimitRpm = 11000.0,
                referenceSpeedRpm = 12000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "JTEKT Koyo Ball & Roller Bearings Cat. No. B2001E",
                catalogVersionDate = "2024 Rev."
            ),
            BearingCatalogEntity(
                manufacturer = "KOYO / JTEKT",
                code = "NU 205 E",
                series = "NU 200",
                category = "Silindirik Makaralı Rulman",
                innerDiameterMm = 25.0,
                outerDiameterMm = 52.0,
                widthMm = 15.0,
                dynamicRatingC_kN = 29.3,
                staticRatingC0_kN = 27.7,
                speedLimitRpm = 14000.0,
                referenceSpeedRpm = 12000.0,
                isRoller = true,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "JTEKT Koyo Cylindrical Roller Bearings",
                catalogVersionDate = "2024 Rev."
            ),
            BearingCatalogEntity(
                manufacturer = "KOYO / JTEKT",
                code = "30205JR",
                series = "30200",
                category = "Konik Makaralı Rulman",
                innerDiameterMm = 25.0,
                outerDiameterMm = 52.0,
                widthMm = 16.25,
                dynamicRatingC_kN = 31.5,
                staticRatingC0_kN = 33.5,
                speedLimitRpm = 9800.0,
                referenceSpeedRpm = 7300.0,
                isRoller = true,
                defaultX = 0.4,
                defaultY = 1.6,
                catalogSource = "JTEKT Koyo Tapered Roller Bearings Cat.",
                catalogVersionDate = "2024 Rev."
            ),
            BearingCatalogEntity(
                manufacturer = "KOYO / JTEKT",
                code = "6206-2RS",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 30.0,
                outerDiameterMm = 62.0,
                widthMm = 16.0,
                dynamicRatingC_kN = 19.5,
                staticRatingC0_kN = 11.3,
                speedLimitRpm = 8200.0,
                referenceSpeedRpm = 11000.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "JTEKT Koyo Ball & Roller Bearings Cat. No. B2001E",
                catalogVersionDate = "2024 Rev."
            ),
            BearingCatalogEntity(
                manufacturer = "KOYO / JTEKT",
                code = "6208-2Z",
                series = "6200",
                category = "Derin Oluklu Bilyalı Rulman",
                innerDiameterMm = 40.0,
                outerDiameterMm = 80.0,
                widthMm = 18.0,
                dynamicRatingC_kN = 29.1,
                staticRatingC0_kN = 17.8,
                speedLimitRpm = 8500.0,
                referenceSpeedRpm = 8500.0,
                isRoller = false,
                defaultX = 1.0,
                defaultY = 0.0,
                catalogSource = "JTEKT Koyo Ball & Roller Bearings Cat. No. B2001E",
                catalogVersionDate = "2024 Rev."
            ),
            BearingCatalogEntity(
                manufacturer = "KOYO / JTEKT",
                code = "22210RZW33",
                series = "22200",
                category = "Oynak Makaralı Rulman",
                innerDiameterMm = 50.0,
                outerDiameterMm = 90.0,
                widthMm = 23.0,
                dynamicRatingC_kN = 96.0,
                staticRatingC0_kN = 102.0,
                speedLimitRpm = 6700.0,
                referenceSpeedRpm = 5200.0,
                isRoller = true,
                defaultX = 1.0,
                defaultY = 2.8,
                catalogSource = "JTEKT Koyo Spherical Roller Bearings",
                catalogVersionDate = "2024 Rev."
            )
        )
    }
}
