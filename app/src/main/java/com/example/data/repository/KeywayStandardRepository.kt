package com.example.data.repository

import com.example.data.db.KeywayStandardDao
import com.example.data.db.KeywayStandardEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlin.math.abs

class KeywayStandardRepository(
    private val dao: KeywayStandardDao,
    autoSync: Boolean = true
) {

    init {
        if (autoSync) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { syncVerifiedStandards() }
            }
        }
    }

    val allStandards: Flow<List<KeywayStandardEntity>> = dao.getAllStandards()

    suspend fun syncVerifiedStandards() {
        val count = dao.getCount()
        if (count == 0) {
            dao.insertAll(din6885Table)
        } else {
            val existing = dao.getAllStandardsSync()
            if (existing.size != din6885Table.size ||
                existing.any { it.widthToleranceB == "b: h9 | Mil: N9 | Göbek: JS9" }
            ) {
                dao.insertAll(din6885Table)
            }
        }
    }

    suspend fun findForDiameter(diameterMm: Double): KeywayStandardEntity? {
        if (dao.getCount() == 0) {
            dao.insertAll(din6885Table)
        }
        return dao.findForDiameter(diameterMm) ?: findInMemory(diameterMm)
    }

    companion object {
        const val STANDARD_REFERENCE = "DIN 6885-1 / ISO 773 (Paralel Kamalar Form A/B)"

        /**
         * DIN 6885-1 / ISO 773 Paralel Kama (Form A/B) Doğrulanmış Standart Ölçü ve Tolerans Tablosu
         * Mil çapı aralıkları (d_min < d <= d_max; ilk aralık 6 <= d <= 8)
         */
        val din6885Table: List<KeywayStandardEntity> = listOf(
            KeywayStandardEntity(1, 6.0, 8.0, 2.0, 2.0, 1.2, 1.0, 0.08, 0.16, "b: h9 (0/-0.025) | Mil: N9 | Göbek: JS9", "h9 (0 / -0.025)", "+0.1 / 0", "+0.1 / 0"),
            KeywayStandardEntity(2, 8.0, 10.0, 3.0, 3.0, 1.8, 1.4, 0.08, 0.16, "b: h9 (0/-0.025) | Mil: N9 | Göbek: JS9", "h9 (0 / -0.025)", "+0.1 / 0", "+0.1 / 0"),
            KeywayStandardEntity(3, 10.0, 12.0, 4.0, 4.0, 2.5, 1.8, 0.08, 0.16, "b: h9 (0/-0.030) | Mil: N9 | Göbek: JS9", "h9 (0 / -0.030)", "+0.1 / 0", "+0.1 / 0"),
            KeywayStandardEntity(4, 12.0, 17.0, 5.0, 5.0, 3.0, 2.3, 0.16, 0.25, "b: h9 (0/-0.030) | Mil: N9 | Göbek: JS9", "h9 (0 / -0.030)", "+0.1 / 0", "+0.1 / 0"),
            KeywayStandardEntity(5, 17.0, 22.0, 6.0, 6.0, 3.5, 2.8, 0.16, 0.25, "b: h9 (0/-0.030) | Mil: N9 | Göbek: JS9", "h9 (0 / -0.030)", "+0.1 / 0", "+0.1 / 0"),
            KeywayStandardEntity(6, 22.0, 30.0, 8.0, 7.0, 4.0, 3.3, 0.16, 0.25, "b: h9 (0/-0.036) | Mil: N9 | Göbek: JS9", "h11 (0 / -0.090)", "+0.2 / 0", "+0.2 / 0"),
            KeywayStandardEntity(7, 30.0, 38.0, 10.0, 8.0, 5.0, 3.3, 0.25, 0.40, "b: h9 (0/-0.036) | Mil: N9 | Göbek: JS9", "h11 (0 / -0.090)", "+0.2 / 0", "+0.2 / 0"),
            KeywayStandardEntity(8, 38.0, 44.0, 12.0, 8.0, 5.0, 3.3, 0.25, 0.40, "b: h9 (0/-0.043) | Mil: N9 | Göbek: JS9", "h11 (0 / -0.090)", "+0.2 / 0", "+0.2 / 0"),
            KeywayStandardEntity(9, 44.0, 50.0, 14.0, 9.0, 5.5, 3.8, 0.25, 0.40, "b: h9 (0/-0.043) | Mil: N9 | Göbek: JS9", "h11 (0 / -0.090)", "+0.2 / 0", "+0.2 / 0"),
            KeywayStandardEntity(10, 50.0, 58.0, 16.0, 10.0, 6.0, 4.3, 0.25, 0.40, "b: h9 (0/-0.043) | Mil: N9 | Göbek: JS9", "h11 (0 / -0.090)", "+0.2 / 0", "+0.2 / 0"),
            KeywayStandardEntity(11, 58.0, 65.0, 18.0, 11.0, 7.0, 4.4, 0.25, 0.40, "b: h9 (0/-0.043) | Mil: N9 | Göbek: JS9", "h11 (0 / -0.110)", "+0.2 / 0", "+0.2 / 0"),
            KeywayStandardEntity(12, 65.0, 75.0, 20.0, 12.0, 7.5, 4.9, 0.40, 0.60, "b: h9 (0/-0.052) | Mil: N9 | Göbek: JS9", "h11 (0 / -0.110)", "+0.2 / 0", "+0.2 / 0"),
            KeywayStandardEntity(13, 75.0, 85.0, 22.0, 14.0, 9.0, 5.4, 0.40, 0.60, "b: h9 (0/-0.052) | Mil: N9 | Göbek: JS9", "h11 (0 / -0.110)", "+0.2 / 0", "+0.2 / 0"),
            KeywayStandardEntity(14, 85.0, 95.0, 25.0, 14.0, 9.0, 5.4, 0.40, 0.60, "b: h9 (0/-0.052) | Mil: N9 | Göbek: JS9", "h11 (0 / -0.110)", "+0.2 / 0", "+0.2 / 0"),
            KeywayStandardEntity(15, 95.0, 110.0, 28.0, 16.0, 10.0, 6.4, 0.40, 0.60, "b: h9 (0/-0.052) | Mil: N9 | Göbek: JS9", "h11 (0 / -0.110)", "+0.2 / 0", "+0.2 / 0"),
            KeywayStandardEntity(16, 110.0, 130.0, 32.0, 18.0, 11.0, 7.4, 0.40, 0.60, "b: h9 (0/-0.062) | Mil: N9 | Göbek: JS9", "h11 (0 / -0.110)", "+0.3 / 0", "+0.3 / 0"),
            KeywayStandardEntity(17, 130.0, 150.0, 36.0, 20.0, 12.0, 8.4, 0.70, 1.00, "b: h9 (0/-0.062) | Mil: N9 | Göbek: JS9", "h11 (0 / -0.130)", "+0.3 / 0", "+0.3 / 0"),
            KeywayStandardEntity(18, 150.0, 170.0, 40.0, 22.0, 13.0, 9.4, 0.70, 1.00, "b: h9 (0/-0.062) | Mil: N9 | Göbek: JS9", "h11 (0 / -0.130)", "+0.3 / 0", "+0.3 / 0"),
            KeywayStandardEntity(19, 170.0, 200.0, 45.0, 25.0, 15.0, 10.4, 0.70, 1.00, "b: h9 (0/-0.062) | Mil: N9 | Göbek: JS9", "h11 (0 / -0.130)", "+0.3 / 0", "+0.3 / 0")
        )

        /**
         * DIN 6885-1 Tercih Edilen Standart Kama Boyları (mm)
         */
        val standardKeyLengthsMm: List<Double> = listOf(
            6.0, 8.0, 10.0, 12.0, 14.0, 16.0, 18.0, 20.0, 22.0, 25.0, 28.0, 32.0,
            36.0, 40.0, 45.0, 50.0, 56.0, 63.0, 70.0, 80.0, 90.0, 100.0, 110.0,
            125.0, 140.0, 160.0, 180.0, 200.0, 220.0, 250.0, 280.0, 320.0, 360.0, 400.0
        )

        /**
         * DIN 6885-1 kesit başına ticari standart boy aralığı (b x h -> min..max mm)
         */
        private val preferredLengthRangesBySection: Map<Pair<Int, Int>, ClosedFloatingPointRange<Double>> = mapOf(
            (2 to 2) to 6.0..20.0,
            (3 to 3) to 6.0..36.0,
            (4 to 4) to 8.0..45.0,
            (5 to 5) to 10.0..56.0,
            (6 to 6) to 14.0..70.0,
            (8 to 7) to 18.0..90.0,
            (10 to 8) to 22.0..110.0,
            (12 to 8) to 28.0..140.0,
            (14 to 9) to 36.0..160.0,
            (16 to 10) to 45.0..180.0,
            (18 to 11) to 50.0..200.0,
            (20 to 12) to 56.0..220.0,
            (22 to 14) to 63.0..250.0,
            (25 to 14) to 70.0..280.0,
            (28 to 16) to 80.0..320.0,
            (32 to 18) to 90.0..360.0,
            (36 to 20) to 100.0..400.0,
            (40 to 22) to 110.0..400.0,
            (45 to 25) to 125.0..400.0
        )

        fun preferredLengthRangeFor(bMm: Double, hMm: Double): ClosedFloatingPointRange<Double>? {
            return preferredLengthRangesBySection[bMm.toInt() to hMm.toInt()]
        }

        fun isStandardLength(lengthMm: Double): Boolean {
            return standardKeyLengthsMm.any { abs(it - lengthMm) < 0.001 }
        }

        fun findInMemory(diameterMm: Double): KeywayStandardEntity? {
            return din6885Table.firstOrNull { entry ->
                if (entry.minDiameterMm <= 6.0) {
                    diameterMm >= entry.minDiameterMm && diameterMm <= entry.maxDiameterMm
                } else {
                    diameterMm > entry.minDiameterMm && diameterMm <= entry.maxDiameterMm
                }
            }
        }
    }
}
