package com.example.domain.calculations

enum class BearingCategory(val label: String, val isRoller: Boolean) {
    DEEP_GROOVE_BALL("Sabit Bilyalı Rulman (6000..6400)", false),
    ANGULAR_CONTACT_BALL("Eğik Bilyalı Rulman (7200..7300)", false),
    CYLINDRICAL_ROLLER("Silindirik Makaralı Rulman (NU/NJ)", true),
    SPHERICAL_ROLLER("Oynak Makaralı Rulman (22200..22300)", true),
    TAPERED_ROLLER("Konik Makaralı Rulman (30200..32200)", true),
    THRUST_BALL("Eksenel Bilyalı Rulman (51100..51200)", false)
}

data class BearingModel(
    val code: String,
    val series: String,
    val category: BearingCategory,
    val innerDiameterMm: Double,
    val outerDiameterMm: Double,
    val widthMm: Double,
    val dynamicRatingC_kN: Double,
    val staticRatingC0_kN: Double,
    val speedLimitRpm: Double,
    val defaultX: Double = 1.0,
    val defaultY: Double = 0.0,
    val eFactor: Double = 0.25
)

object BearingDatabase {

    val catalog: List<BearingModel> = listOf(
        // === 6000 Serisi (Hafif Sabit Bilyalı) ===
        BearingModel("6000", "6000", BearingCategory.DEEP_GROOVE_BALL, 10.0, 26.0, 8.0, 4.75, 1.96, 36000.0, 1.0, 0.0, 0.22),
        BearingModel("6001", "6000", BearingCategory.DEEP_GROOVE_BALL, 12.0, 28.0, 8.0, 5.4, 2.36, 32000.0, 1.0, 0.0, 0.22),
        BearingModel("6002", "6000", BearingCategory.DEEP_GROOVE_BALL, 15.0, 32.0, 9.0, 5.85, 2.85, 28000.0, 1.0, 0.0, 0.22),
        BearingModel("6003", "6000", BearingCategory.DEEP_GROOVE_BALL, 17.0, 35.0, 10.0, 6.37, 3.25, 24000.0, 1.0, 0.0, 0.22),
        BearingModel("6004", "6000", BearingCategory.DEEP_GROOVE_BALL, 20.0, 42.0, 12.0, 9.95, 5.0, 20000.0, 1.0, 0.0, 0.22),
        BearingModel("6005", "6000", BearingCategory.DEEP_GROOVE_BALL, 25.0, 47.0, 12.0, 11.9, 6.55, 18000.0, 1.0, 0.0, 0.22),
        BearingModel("6006", "6000", BearingCategory.DEEP_GROOVE_BALL, 30.0, 55.0, 13.0, 13.8, 8.3, 15000.0, 1.0, 0.0, 0.22),
        BearingModel("6007", "6000", BearingCategory.DEEP_GROOVE_BALL, 35.0, 62.0, 14.0, 16.8, 10.2, 13000.0, 1.0, 0.0, 0.22),
        BearingModel("6008", "6000", BearingCategory.DEEP_GROOVE_BALL, 40.0, 68.0, 15.0, 17.8, 11.6, 12000.0, 1.0, 0.0, 0.22),
        BearingModel("6010", "6000", BearingCategory.DEEP_GROOVE_BALL, 50.0, 80.0, 16.0, 22.9, 16.6, 9500.0, 1.0, 0.0, 0.22),
        BearingModel("6012", "6000", BearingCategory.DEEP_GROOVE_BALL, 60.0, 95.0, 18.0, 30.7, 23.2, 8000.0, 1.0, 0.0, 0.22),

        // === 6200 Serisi (Orta Sabit Bilyalı) ===
        BearingModel("6200", "6200", BearingCategory.DEEP_GROOVE_BALL, 10.0, 30.0, 9.0, 5.4, 2.36, 30000.0, 1.0, 0.0, 0.22),
        BearingModel("6201", "6200", BearingCategory.DEEP_GROOVE_BALL, 12.0, 32.0, 10.0, 7.28, 3.1, 28000.0, 1.0, 0.0, 0.22),
        BearingModel("6202", "6200", BearingCategory.DEEP_GROOVE_BALL, 15.0, 35.0, 11.0, 8.06, 3.75, 24000.0, 1.0, 0.0, 0.22),
        BearingModel("6203", "6200", BearingCategory.DEEP_GROOVE_BALL, 17.0, 40.0, 12.0, 9.95, 4.75, 20000.0, 1.0, 0.0, 0.22),
        BearingModel("6204", "6200", BearingCategory.DEEP_GROOVE_BALL, 20.0, 47.0, 14.0, 13.5, 6.55, 18000.0, 1.0, 0.0, 0.22),
        BearingModel("6205", "6200", BearingCategory.DEEP_GROOVE_BALL, 25.0, 52.0, 15.0, 14.8, 7.8, 15000.0, 1.0, 0.0, 0.22),
        BearingModel("6206", "6200", BearingCategory.DEEP_GROOVE_BALL, 30.0, 62.0, 16.0, 20.3, 11.2, 13000.0, 1.0, 0.0, 0.22),
        BearingModel("6207", "6200", BearingCategory.DEEP_GROOVE_BALL, 35.0, 72.0, 17.0, 27.0, 15.3, 11000.0, 1.0, 0.0, 0.22),
        BearingModel("6208", "6200", BearingCategory.DEEP_GROOVE_BALL, 40.0, 80.0, 18.0, 32.5, 19.8, 9500.0, 1.0, 0.0, 0.22),
        BearingModel("6209", "6200", BearingCategory.DEEP_GROOVE_BALL, 45.0, 85.0, 19.0, 35.1, 21.6, 9000.0, 1.0, 0.0, 0.22),
        BearingModel("6210", "6200", BearingCategory.DEEP_GROOVE_BALL, 50.0, 90.0, 20.0, 37.1, 23.2, 8500.0, 1.0, 0.0, 0.22),
        BearingModel("6212", "6200", BearingCategory.DEEP_GROOVE_BALL, 60.0, 110.0, 22.0, 55.3, 36.0, 7000.0, 1.0, 0.0, 0.22),
        BearingModel("6215", "6200", BearingCategory.DEEP_GROOVE_BALL, 75.0, 130.0, 25.0, 68.9, 49.0, 5600.0, 1.0, 0.0, 0.22),

        // === 6300 Serisi (Ağır Sabit Bilyalı) ===
        BearingModel("6300", "6300", BearingCategory.DEEP_GROOVE_BALL, 10.0, 35.0, 11.0, 8.52, 3.4, 26000.0, 1.0, 0.0, 0.22),
        BearingModel("6301", "6300", BearingCategory.DEEP_GROOVE_BALL, 12.0, 37.0, 12.0, 10.1, 4.15, 24000.0, 1.0, 0.0, 0.22),
        BearingModel("6302", "6300", BearingCategory.DEEP_GROOVE_BALL, 15.0, 42.0, 13.0, 11.9, 5.4, 20000.0, 1.0, 0.0, 0.22),
        BearingModel("6303", "6300", BearingCategory.DEEP_GROOVE_BALL, 17.0, 47.0, 14.0, 14.3, 6.55, 18000.0, 1.0, 0.0, 0.22),
        BearingModel("6304", "6300", BearingCategory.DEEP_GROOVE_BALL, 20.0, 52.0, 15.0, 16.8, 7.8, 16000.0, 1.0, 0.0, 0.22),
        BearingModel("6305", "6300", BearingCategory.DEEP_GROOVE_BALL, 25.0, 62.0, 17.0, 23.4, 11.6, 13000.0, 1.0, 0.0, 0.22),
        BearingModel("6306", "6300", BearingCategory.DEEP_GROOVE_BALL, 30.0, 72.0, 19.0, 29.6, 16.0, 11000.0, 1.0, 0.0, 0.22),
        BearingModel("6307", "6300", BearingCategory.DEEP_GROOVE_BALL, 35.0, 80.0, 21.0, 35.8, 19.0, 10000.0, 1.0, 0.0, 0.22),
        BearingModel("6308", "6300", BearingCategory.DEEP_GROOVE_BALL, 40.0, 90.0, 23.0, 42.3, 24.0, 9000.0, 1.0, 0.0, 0.22),
        BearingModel("6309", "6300", BearingCategory.DEEP_GROOVE_BALL, 45.0, 100.0, 25.0, 55.3, 31.5, 8000.0, 1.0, 0.0, 0.22),
        BearingModel("6310", "6300", BearingCategory.DEEP_GROOVE_BALL, 50.0, 110.0, 27.0, 65.0, 38.0, 7500.0, 1.0, 0.0, 0.22),
        BearingModel("6312", "6300", BearingCategory.DEEP_GROOVE_BALL, 60.0, 130.0, 31.0, 85.2, 52.0, 6300.0, 1.0, 0.0, 0.22),
        BearingModel("6315", "6300", BearingCategory.DEEP_GROOVE_BALL, 75.0, 160.0, 37.0, 119.0, 76.5, 5000.0, 1.0, 0.0, 0.22),

        // === 6400 Serisi ===
        BearingModel("6403", "6400", BearingCategory.DEEP_GROOVE_BALL, 17.0, 62.0, 17.0, 22.9, 10.8, 14000.0, 1.0, 0.0, 0.22),
        BearingModel("6404", "6400", BearingCategory.DEEP_GROOVE_BALL, 20.0, 72.0, 19.0, 30.7, 15.0, 12000.0, 1.0, 0.0, 0.22),
        BearingModel("6405", "6400", BearingCategory.DEEP_GROOVE_BALL, 25.0, 80.0, 21.0, 35.8, 19.3, 10000.0, 1.0, 0.0, 0.22),
        BearingModel("6406", "6400", BearingCategory.DEEP_GROOVE_BALL, 30.0, 90.0, 23.0, 43.6, 23.6, 9000.0, 1.0, 0.0, 0.22),
        BearingModel("6408", "6400", BearingCategory.DEEP_GROOVE_BALL, 40.0, 110.0, 27.0, 63.7, 36.5, 7500.0, 1.0, 0.0, 0.22),
        BearingModel("6410", "6400", BearingCategory.DEEP_GROOVE_BALL, 50.0, 130.0, 31.0, 87.1, 52.0, 6000.0, 1.0, 0.0, 0.22),

        // === 7200 / 7300 Serisi (Eğik Bilyalı) ===
        BearingModel("7204-B", "7200", BearingCategory.ANGULAR_CONTACT_BALL, 20.0, 47.0, 14.0, 14.6, 8.15, 17000.0, 0.35, 0.57, 1.14),
        BearingModel("7205-B", "7200", BearingCategory.ANGULAR_CONTACT_BALL, 25.0, 52.0, 15.0, 16.3, 9.8, 15000.0, 0.35, 0.57, 1.14),
        BearingModel("7206-B", "7200", BearingCategory.ANGULAR_CONTACT_BALL, 30.0, 62.0, 16.0, 22.5, 14.3, 12000.0, 0.35, 0.57, 1.14),
        BearingModel("7208-B", "7200", BearingCategory.ANGULAR_CONTACT_BALL, 40.0, 80.0, 18.0, 36.5, 26.0, 9500.0, 0.35, 0.57, 1.14),
        BearingModel("7210-B", "7200", BearingCategory.ANGULAR_CONTACT_BALL, 50.0, 90.0, 20.0, 41.6, 32.5, 8000.0, 0.35, 0.57, 1.14),
        BearingModel("7305-B", "7300", BearingCategory.ANGULAR_CONTACT_BALL, 25.0, 62.0, 17.0, 26.5, 16.0, 13000.0, 0.35, 0.57, 1.14),
        BearingModel("7308-B", "7300", BearingCategory.ANGULAR_CONTACT_BALL, 40.0, 90.0, 23.0, 49.0, 33.5, 8500.0, 0.35, 0.57, 1.14),
        BearingModel("7310-B", "7300", BearingCategory.ANGULAR_CONTACT_BALL, 50.0, 110.0, 27.0, 75.0, 53.0, 7000.0, 0.35, 0.57, 1.14),

        // === NU Serisi (Silindirik Makaralı - Radyal) ===
        BearingModel("NU 204", "NU", BearingCategory.CYLINDRICAL_ROLLER, 20.0, 47.0, 14.0, 25.1, 19.6, 17000.0, 1.0, 0.0, 0.2),
        BearingModel("NU 205", "NU", BearingCategory.CYLINDRICAL_ROLLER, 25.0, 52.0, 15.0, 28.6, 24.0, 15000.0, 1.0, 0.0, 0.2),
        BearingModel("NU 206", "NU", BearingCategory.CYLINDRICAL_ROLLER, 30.0, 62.0, 16.0, 41.8, 36.5, 12000.0, 1.0, 0.0, 0.2),
        BearingModel("NU 208", "NU", BearingCategory.CYLINDRICAL_ROLLER, 40.0, 80.0, 18.0, 56.1, 51.0, 9500.0, 1.0, 0.0, 0.2),
        BearingModel("NU 210", "NU", BearingCategory.CYLINDRICAL_ROLLER, 50.0, 90.0, 20.0, 69.3, 68.0, 8000.0, 1.0, 0.0, 0.2),
        BearingModel("NU 212", "NU", BearingCategory.CYLINDRICAL_ROLLER, 60.0, 110.0, 22.0, 99.0, 102.0, 6700.0, 1.0, 0.0, 0.2),
        BearingModel("NU 308", "NU", BearingCategory.CYLINDRICAL_ROLLER, 40.0, 90.0, 23.0, 82.5, 76.5, 8500.0, 1.0, 0.0, 0.2),
        BearingModel("NU 310", "NU", BearingCategory.CYLINDRICAL_ROLLER, 50.0, 110.0, 27.0, 114.0, 112.0, 7000.0, 1.0, 0.0, 0.2),

        // === NJ Serisi (Tek Taraflı Eksenel Yük Taşıyabilen Silindirik) ===
        BearingModel("NJ 205", "NJ", BearingCategory.CYLINDRICAL_ROLLER, 25.0, 52.0, 15.0, 28.6, 24.0, 15000.0, 1.0, 0.0, 0.2),
        BearingModel("NJ 208", "NJ", BearingCategory.CYLINDRICAL_ROLLER, 40.0, 80.0, 18.0, 56.1, 51.0, 9500.0, 1.0, 0.0, 0.2),
        BearingModel("NJ 210", "NJ", BearingCategory.CYLINDRICAL_ROLLER, 50.0, 90.0, 20.0, 69.3, 68.0, 8000.0, 1.0, 0.0, 0.2),
        BearingModel("NJ 308", "NJ", BearingCategory.CYLINDRICAL_ROLLER, 40.0, 90.0, 23.0, 82.5, 76.5, 8500.0, 1.0, 0.0, 0.2),

        // === 22200 / 22300 Serisi (Oynak Makaralı) ===
        BearingModel("22205-E", "22200", BearingCategory.SPHERICAL_ROLLER, 25.0, 52.0, 18.0, 49.0, 44.0, 13000.0, 1.0, 2.9, 0.35),
        BearingModel("22208-E", "22200", BearingCategory.SPHERICAL_ROLLER, 40.0, 80.0, 23.0, 96.5, 90.0, 8500.0, 1.0, 2.9, 0.35),
        BearingModel("22210-E", "22200", BearingCategory.SPHERICAL_ROLLER, 50.0, 90.0, 23.0, 104.0, 108.0, 7500.0, 1.0, 2.8, 0.24),
        BearingModel("22212-E", "22200", BearingCategory.SPHERICAL_ROLLER, 60.0, 110.0, 28.0, 156.0, 166.0, 6000.0, 1.0, 2.8, 0.24),
        BearingModel("22216-E", "22200", BearingCategory.SPHERICAL_ROLLER, 80.0, 140.0, 33.0, 236.0, 270.0, 4800.0, 1.0, 2.8, 0.24),
        BearingModel("22308-E", "22300", BearingCategory.SPHERICAL_ROLLER, 40.0, 90.0, 33.0, 146.0, 146.0, 7000.0, 1.0, 1.9, 0.35),
        BearingModel("22310-E", "22300", BearingCategory.SPHERICAL_ROLLER, 50.0, 110.0, 40.0, 212.0, 216.0, 5600.0, 1.0, 1.9, 0.35),
        BearingModel("22312-E", "22300", BearingCategory.SPHERICAL_ROLLER, 60.0, 130.0, 46.0, 285.0, 305.0, 4800.0, 1.0, 1.9, 0.35)
    )

    fun findByCode(code: String): BearingModel? {
        return catalog.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
    }

    fun filter(query: String, category: BearingCategory? = null): List<BearingModel> {
        return catalog.filter { item ->
            val matchCat = category == null || item.category == category
            val matchQuery = query.isBlank() ||
                    item.code.contains(query, ignoreCase = true) ||
                    item.series.contains(query, ignoreCase = true) ||
                    item.innerDiameterMm.toString().contains(query)
            matchCat && matchQuery
        }
    }
}
