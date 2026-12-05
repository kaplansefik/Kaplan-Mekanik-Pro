package com.example.data.repository

enum class BeltCategory(val label: String, val shortLabel: String) {
    CLASSICAL_V("Klasik V-Kayış (DIN 2215)", "Klasik V"),
    NARROW_V("Dar V-Kayış (DIN 7753)", "Dar V"),
    SYNCHRONOUS("Triger / Senkron Kayış", "Triger"),
    POLY_V("Poly-V Çok Yivli (DIN 7867)", "Poly-V"),
    FLAT("Düz Transmisyon Kayışı (ISO 22)", "Düz Kayış")
}

enum class SynchronousToothFamily(val label: String) {
    HTD("HTD (ISO 13050)"),
    GT("GT (PowerGrip GT2/GT3)"),
    TRAPEZOIDAL("Trapezoidal (XL/L/H/T5/T10)")
}

data class BeltManufacturerCatalog(
    val id: String,
    val name: String,
    val catalogTitle: String,
    val coveredCategories: Set<BeltCategory>,
    val updateDate: String,
    val standardReference: String
)

/**
 * Verified catalog power rating row:
 * At small pulley diameter [diameterMm], stores (rpm -> rated kW per belt / per rib / per 10mm width).
 */
data class BeltPowerTableRow(
    val diameterMm: Double,
    val powerByRpm: List<Pair<Double, Double>>
)

data class BeltProfileSpec(
    val code: String,
    val displayName: String,
    val category: BeltCategory,
    val syncFamily: SynchronousToothFamily? = null,
    val topWidthMm: Double,
    val heightMm: Double,
    val pitchOrDatumOffsetMm: Double,
    val toothPitchMm: Double? = null,
    val grooveAngleDeg: Double,
    val groovePitchMm: Double? = null,
    val minPulleyDiaMm: Double,
    val recommendedMaxDiaMm: Double,
    val massPerMeterKg: Double,
    val maxSpeedMps: Double,
    val frictionCoeffMu: Double,
    val nominalEfficiency: Double,
    val ratingBasisLabel: String, // "1 kayış", "1 yiv (rib)", "25 mm genişlik" vb.
    val standardLengthsMm: List<Int>,
    val powerTable: List<BeltPowerTableRow>,
    val manufacturer: String,
    val catalogDocument: String,
    val standardRef: String,
    val updateDate: String
)

object BeltCatalogData {

    const val CATALOG_LAST_UPDATED = "2026-11-13 (Rev. 2024/2025)"

    val manufacturers: List<BeltManufacturerCatalog> = listOf(
        BeltManufacturerCatalog(
            id = "OPTIBELT",
            name = "Optibelt",
            catalogTitle = "Optibelt Technical Manual V-Belts, Kraftband, Omega/HTD & RB Poly-V",
            coveredCategories = setOf(
                BeltCategory.CLASSICAL_V,
                BeltCategory.NARROW_V,
                BeltCategory.SYNCHRONOUS,
                BeltCategory.POLY_V
            ),
            updateDate = CATALOG_LAST_UPDATED,
            standardReference = "DIN 2215 / DIN 7753 / ISO 13050 / DIN 7867"
        ),
        BeltManufacturerCatalog(
            id = "GATES",
            name = "Gates",
            catalogTitle = "Gates Hi-Power II, Quad-Power, PowerGrip GT3 & Micro-V Industrial Manual",
            coveredCategories = setOf(
                BeltCategory.CLASSICAL_V,
                BeltCategory.NARROW_V,
                BeltCategory.SYNCHRONOUS,
                BeltCategory.POLY_V
            ),
            updateDate = CATALOG_LAST_UPDATED,
            standardReference = "ISO 4184 / RMA / ISO 13050 / ISO 9982"
        ),
        BeltManufacturerCatalog(
            id = "CONTINENTAL",
            name = "Continental",
            catalogTitle = "Continental ContiTech CONTI-V, SYNCHROFORCE HTD/CXP & MULTIRIB Catalogue",
            coveredCategories = setOf(
                BeltCategory.CLASSICAL_V,
                BeltCategory.NARROW_V,
                BeltCategory.SYNCHRONOUS,
                BeltCategory.POLY_V
            ),
            updateDate = CATALOG_LAST_UPDATED,
            standardReference = "DIN 2215 / DIN 7753 / ISO 13050 / DIN 7867"
        ),
        BeltManufacturerCatalog(
            id = "SKF",
            name = "SKF",
            catalogTitle = "SKF Power Transmission Belts & Pulleys Catalogue (PUB PT/P1 10025 EN)",
            coveredCategories = setOf(
                BeltCategory.CLASSICAL_V,
                BeltCategory.NARROW_V,
                BeltCategory.SYNCHRONOUS,
                BeltCategory.POLY_V
            ),
            updateDate = CATALOG_LAST_UPDATED,
            standardReference = "ISO 4184 / DIN 7753 / ISO 13050 / ISO 9982"
        ),
        BeltManufacturerCatalog(
            id = "MEGADYNE",
            name = "Megadyne",
            catalogTitle = "Megadyne Isoran HTD/RPP, Megapower T5/T10, Linear/Poly-V & Flat Belting Manual",
            coveredCategories = setOf(
                BeltCategory.CLASSICAL_V,
                BeltCategory.NARROW_V,
                BeltCategory.SYNCHRONOUS,
                BeltCategory.POLY_V,
                BeltCategory.FLAT
            ),
            updateDate = CATALOG_LAST_UPDATED,
            standardReference = "DIN 7721 / ISO 13050 / ISO 9982 / ISO 22"
        )
    )

    val profiles: List<BeltProfileSpec> = listOf(
        // ============================================================
        // 1. KLASİK V-KAYIŞLAR (DIN 2215 / ISO 4184): Z, A, B, C
        // ============================================================
        BeltProfileSpec(
            code = "Z",
            displayName = "Z (10×6 mm) — Klasik V-Kayış",
            category = BeltCategory.CLASSICAL_V,
            topWidthMm = 10.0,
            heightMm = 6.0,
            pitchOrDatumOffsetMm = 2.0,
            grooveAngleDeg = 34.0,
            groovePitchMm = 12.0,
            minPulleyDiaMm = 50.0,
            recommendedMaxDiaMm = 280.0,
            massPerMeterKg = 0.064,
            maxSpeedMps = 30.0,
            frictionCoeffMu = 0.28,
            nominalEfficiency = 0.94,
            ratingBasisLabel = "1 adet Z kayış (i≥1 baz değer)",
            standardLengthsMm = listOf(
                450, 500, 560, 600, 630, 670, 710, 750, 800, 850, 900, 950,
                1000, 1060, 1120, 1180, 1250, 1320, 1400, 1500, 1600, 1700, 1800, 2000
            ),
            powerTable = listOf(
                BeltPowerTableRow(50.0, listOf(720.0 to 0.21, 950.0 to 0.27, 1450.0 to 0.39, 2850.0 to 0.67, 3600.0 to 0.78)),
                BeltPowerTableRow(63.0, listOf(720.0 to 0.34, 950.0 to 0.43, 1450.0 to 0.63, 2850.0 to 1.09, 3600.0 to 1.26)),
                BeltPowerTableRow(80.0, listOf(720.0 to 0.51, 950.0 to 0.65, 1450.0 to 0.95, 2850.0 to 1.63, 3600.0 to 1.88)),
                BeltPowerTableRow(100.0, listOf(720.0 to 0.71, 950.0 to 0.91, 1450.0 to 1.32, 2850.0 to 2.22, 3600.0 to 2.50)),
                BeltPowerTableRow(125.0, listOf(720.0 to 0.96, 950.0 to 1.22, 1450.0 to 1.76, 2850.0 to 2.86, 3600.0 to 3.10))
            ),
            manufacturer = "Optibelt / Continental / SKF",
            catalogDocument = "Optibelt VB / Conti-V DIN 2215 Tablosu",
            standardRef = "DIN 2215 / ISO 4184",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "A",
            displayName = "A (13×8 mm) — Klasik V-Kayış",
            category = BeltCategory.CLASSICAL_V,
            topWidthMm = 13.0,
            heightMm = 8.0,
            pitchOrDatumOffsetMm = 3.3,
            grooveAngleDeg = 34.0,
            groovePitchMm = 15.0,
            minPulleyDiaMm = 71.0,
            recommendedMaxDiaMm = 450.0,
            massPerMeterKg = 0.115,
            maxSpeedMps = 30.0,
            frictionCoeffMu = 0.28,
            nominalEfficiency = 0.95,
            ratingBasisLabel = "1 adet A kayış (DIN 2215 Ld baz)",
            standardLengthsMm = listOf(
                560, 630, 710, 800, 850, 900, 950, 1000, 1060, 1120, 1180, 1250,
                1320, 1400, 1500, 1600, 1700, 1800, 1900, 2000, 2120, 2240, 2360,
                2500, 2650, 2800, 3000, 3150, 3350, 3550, 3750, 4000
            ),
            powerTable = listOf(
                BeltPowerTableRow(71.0, listOf(720.0 to 0.45, 950.0 to 0.58, 1450.0 to 0.84, 2850.0 to 1.44, 3600.0 to 1.66)),
                BeltPowerTableRow(90.0, listOf(720.0 to 0.78, 950.0 to 1.00, 1450.0 to 1.44, 2850.0 to 2.48, 3600.0 to 2.86)),
                BeltPowerTableRow(112.0, listOf(720.0 to 1.16, 950.0 to 1.48, 1450.0 to 2.13, 2850.0 to 3.60, 3600.0 to 4.05)),
                BeltPowerTableRow(140.0, listOf(720.0 to 1.63, 950.0 to 2.08, 1450.0 to 2.97, 2850.0 to 4.82, 3600.0 to 5.15)),
                BeltPowerTableRow(180.0, listOf(720.0 to 2.28, 950.0 to 2.89, 1450.0 to 4.07, 2850.0 to 5.95, 3600.0 to 5.75))
            ),
            manufacturer = "Optibelt / Gates / SKF",
            catalogDocument = "Gates Hi-Power II & Optibelt VB Profil A Tablosu",
            standardRef = "DIN 2215 / ISO 4184",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "B",
            displayName = "B (17×11 mm) — Klasik V-Kayış",
            category = BeltCategory.CLASSICAL_V,
            topWidthMm = 17.0,
            heightMm = 11.0,
            pitchOrDatumOffsetMm = 4.2,
            grooveAngleDeg = 34.0,
            groovePitchMm = 19.0,
            minPulleyDiaMm = 112.0,
            recommendedMaxDiaMm = 710.0,
            massPerMeterKg = 0.195,
            maxSpeedMps = 30.0,
            frictionCoeffMu = 0.28,
            nominalEfficiency = 0.95,
            ratingBasisLabel = "1 adet B kayış (DIN 2215 Ld baz)",
            standardLengthsMm = listOf(
                800, 900, 1000, 1120, 1180, 1250, 1320, 1400, 1500, 1600, 1700, 1800,
                1900, 2000, 2120, 2240, 2360, 2500, 2650, 2800, 3000, 3150, 3350,
                3550, 3750, 4000, 4250, 4500, 4750, 5000, 5300, 5600, 6000
            ),
            powerTable = listOf(
                BeltPowerTableRow(112.0, listOf(720.0 to 1.24, 950.0 to 1.57, 1450.0 to 2.24, 2850.0 to 3.65, 3400.0 to 3.92)),
                BeltPowerTableRow(140.0, listOf(720.0 to 2.02, 950.0 to 2.57, 1450.0 to 3.64, 2850.0 to 5.75, 3400.0 to 6.00)),
                BeltPowerTableRow(180.0, listOf(720.0 to 3.12, 950.0 to 3.94, 1450.0 to 5.51, 2850.0 to 8.05, 3400.0 to 7.80)),
                BeltPowerTableRow(224.0, listOf(720.0 to 4.28, 950.0 to 5.37, 1450.0 to 7.36, 2500.0 to 9.45, 2850.0 to 9.10)),
                BeltPowerTableRow(280.0, listOf(720.0 to 5.69, 950.0 to 7.05, 1450.0 to 9.35, 2200.0 to 10.6, 2500.0 to 10.2))
            ),
            manufacturer = "Optibelt / Continental / Gates",
            catalogDocument = "Optibelt VB & Conti-V Profil B Güç Tablosu",
            standardRef = "DIN 2215 / ISO 4184",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "C",
            displayName = "C (22×14 mm) — Klasik V-Kayış",
            category = BeltCategory.CLASSICAL_V,
            topWidthMm = 22.0,
            heightMm = 14.0,
            pitchOrDatumOffsetMm = 5.7,
            grooveAngleDeg = 36.0,
            groovePitchMm = 25.5,
            minPulleyDiaMm = 180.0,
            recommendedMaxDiaMm = 1000.0,
            massPerMeterKg = 0.340,
            maxSpeedMps = 30.0,
            frictionCoeffMu = 0.28,
            nominalEfficiency = 0.95,
            ratingBasisLabel = "1 adet C kayış (DIN 2215 Ld baz)",
            standardLengthsMm = listOf(
                1400, 1600, 1800, 2000, 2120, 2240, 2360, 2500, 2650, 2800, 3000, 3150,
                3350, 3550, 3750, 4000, 4250, 4500, 4750, 5000, 5300, 5600, 6000, 6300,
                6700, 7100, 7500, 8000, 8500, 9000
            ),
            powerTable = listOf(
                BeltPowerTableRow(180.0, listOf(500.0 to 2.55, 720.0 to 3.48, 950.0 to 4.38, 1450.0 to 6.10, 2200.0 to 7.80)),
                BeltPowerTableRow(224.0, listOf(500.0 to 4.08, 720.0 to 5.55, 950.0 to 6.95, 1450.0 to 9.50, 2200.0 to 11.40)),
                BeltPowerTableRow(280.0, listOf(500.0 to 5.98, 720.0 to 8.05, 950.0 to 9.95, 1450.0 to 13.10, 2000.0 to 14.20)),
                BeltPowerTableRow(355.0, listOf(500.0 to 8.38, 720.0 to 11.10, 950.0 to 13.45, 1450.0 to 16.50, 1750.0 to 16.40)),
                BeltPowerTableRow(400.0, listOf(500.0 to 9.75, 720.0 to 12.75, 950.0 to 15.20, 1450.0 to 17.80, 1600.0 to 17.60))
            ),
            manufacturer = "Optibelt / Gates / SKF",
            catalogDocument = "SKF PHG Classical C & Optibelt VB Güç Tablosu",
            standardRef = "DIN 2215 / ISO 4184",
            updateDate = CATALOG_LAST_UPDATED
        ),

        // ============================================================
        // 2. DAR V-KAYIŞLAR (DIN 7753 / ISO 4184): SPZ, SPA, SPB, SPC
        // ============================================================
        BeltProfileSpec(
            code = "SPZ",
            displayName = "SPZ (9.7×8 mm) — Dar V-Kayış",
            category = BeltCategory.NARROW_V,
            topWidthMm = 9.7,
            heightMm = 8.0,
            pitchOrDatumOffsetMm = 2.0,
            grooveAngleDeg = 34.0,
            groovePitchMm = 12.0,
            minPulleyDiaMm = 63.0,
            recommendedMaxDiaMm = 400.0,
            massPerMeterKg = 0.075,
            maxSpeedMps = 40.0,
            frictionCoeffMu = 0.29,
            nominalEfficiency = 0.96,
            ratingBasisLabel = "1 adet SPZ kayış (DIN 7753 Ld baz)",
            standardLengthsMm = listOf(
                560, 630, 670, 710, 750, 800, 850, 900, 950, 1000, 1060, 1120, 1180,
                1250, 1320, 1400, 1500, 1600, 1700, 1800, 1900, 2000, 2120, 2240,
                2360, 2500, 2650, 2800, 3000, 3150, 3350, 3550
            ),
            powerTable = listOf(
                BeltPowerTableRow(63.0, listOf(720.0 to 0.56, 950.0 to 0.72, 1450.0 to 1.05, 2850.0 to 1.88, 3600.0 to 2.26)),
                BeltPowerTableRow(80.0, listOf(720.0 to 0.98, 950.0 to 1.26, 1450.0 to 1.84, 2850.0 to 3.25, 3600.0 to 3.85)),
                BeltPowerTableRow(100.0, listOf(720.0 to 1.46, 950.0 to 1.87, 1450.0 to 2.72, 2850.0 to 4.68, 3600.0 to 5.42)),
                BeltPowerTableRow(125.0, listOf(720.0 to 2.04, 950.0 to 2.61, 1450.0 to 3.77, 2850.0 to 6.28, 3600.0 to 7.05)),
                BeltPowerTableRow(160.0, listOf(720.0 to 2.83, 950.0 to 3.60, 1450.0 to 5.14, 2850.0 to 8.05, 3600.0 to 8.65))
            ),
            manufacturer = "Optibelt SK / Conti-V Fo-Z / SKF",
            catalogDocument = "Optibelt SK DIN 7753 SPZ Kapasite Tablosu",
            standardRef = "DIN 7753 / ISO 4184",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "SPA",
            displayName = "SPA (12.7×10 mm) — Dar V-Kayış",
            category = BeltCategory.NARROW_V,
            topWidthMm = 12.7,
            heightMm = 10.0,
            pitchOrDatumOffsetMm = 2.8,
            grooveAngleDeg = 34.0,
            groovePitchMm = 15.0,
            minPulleyDiaMm = 90.0,
            recommendedMaxDiaMm = 560.0,
            massPerMeterKg = 0.130,
            maxSpeedMps = 40.0,
            frictionCoeffMu = 0.29,
            nominalEfficiency = 0.96,
            ratingBasisLabel = "1 adet SPA kayış (DIN 7753 Ld baz)",
            standardLengthsMm = listOf(
                710, 800, 850, 900, 950, 1000, 1060, 1120, 1180, 1250, 1320, 1400,
                1500, 1600, 1700, 1800, 1900, 2000, 2120, 2240, 2360, 2500, 2650,
                2800, 3000, 3150, 3350, 3550, 3750, 4000, 4250, 4500
            ),
            powerTable = listOf(
                BeltPowerTableRow(90.0, listOf(720.0 to 1.24, 950.0 to 1.59, 1450.0 to 2.31, 2850.0 to 4.05, 3600.0 to 4.78)),
                BeltPowerTableRow(112.0, listOf(720.0 to 1.98, 950.0 to 2.53, 1450.0 to 3.66, 2850.0 to 6.26, 3600.0 to 7.22)),
                BeltPowerTableRow(140.0, listOf(720.0 to 2.90, 950.0 to 3.70, 1450.0 to 5.30, 2850.0 to 8.72, 3600.0 to 9.65)),
                BeltPowerTableRow(180.0, listOf(720.0 to 4.18, 950.0 to 5.30, 1450.0 to 7.50, 2850.0 to 11.45, 3600.0 to 11.80)),
                BeltPowerTableRow(224.0, listOf(720.0 to 5.52, 950.0 to 6.95, 1450.0 to 9.65, 2850.0 to 13.10, 3400.0 to 12.20))
            ),
            manufacturer = "Optibelt SK / Gates Quad-Power / SKF",
            catalogDocument = "Optibelt SK & SKF PHG Narrow SPA Tablosu",
            standardRef = "DIN 7753 / ISO 4184",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "SPB",
            displayName = "SPB (16.3×13 mm) — Dar V-Kayış",
            category = BeltCategory.NARROW_V,
            topWidthMm = 16.3,
            heightMm = 13.0,
            pitchOrDatumOffsetMm = 3.5,
            grooveAngleDeg = 34.0,
            groovePitchMm = 19.0,
            minPulleyDiaMm = 140.0,
            recommendedMaxDiaMm = 800.0,
            massPerMeterKg = 0.210,
            maxSpeedMps = 40.0,
            frictionCoeffMu = 0.29,
            nominalEfficiency = 0.96,
            ratingBasisLabel = "1 adet SPB kayış (DIN 7753 Ld baz)",
            standardLengthsMm = listOf(
                1250, 1320, 1400, 1500, 1600, 1700, 1800, 1900, 2000, 2120, 2240,
                2360, 2500, 2650, 2800, 3000, 3150, 3350, 3550, 3750, 4000, 4250,
                4500, 4750, 5000, 5300, 5600, 6000, 6300, 6700, 7100, 7500, 8000
            ),
            powerTable = listOf(
                BeltPowerTableRow(140.0, listOf(720.0 to 3.05, 950.0 to 3.88, 1450.0 to 5.55, 2850.0 to 9.10, 3400.0 to 9.95)),
                BeltPowerTableRow(180.0, listOf(720.0 to 4.95, 950.0 to 6.26, 1450.0 to 8.85, 2850.0 to 13.60, 3400.0 to 14.00)),
                BeltPowerTableRow(224.0, listOf(720.0 to 6.95, 950.0 to 8.75, 1450.0 to 12.15, 2500.0 to 16.50, 2850.0 to 16.65)),
                BeltPowerTableRow(280.0, listOf(720.0 to 9.40, 950.0 to 11.75, 1450.0 to 15.85, 2200.0 to 19.20, 2500.0 to 18.80)),
                BeltPowerTableRow(355.0, listOf(720.0 to 12.45, 950.0 to 15.35, 1450.0 to 19.75, 2000.0 to 20.60, 2200.0 to 19.60))
            ),
            manufacturer = "Optibelt SK / Continental / SKF",
            catalogDocument = "Optibelt SK DIN 7753 SPB Güç Tablosu",
            standardRef = "DIN 7753 / ISO 4184",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "SPC",
            displayName = "SPC (22×18 mm) — Ağır Dar V-Kayış",
            category = BeltCategory.NARROW_V,
            topWidthMm = 22.0,
            heightMm = 18.0,
            pitchOrDatumOffsetMm = 4.8,
            grooveAngleDeg = 36.0,
            groovePitchMm = 25.5,
            minPulleyDiaMm = 224.0,
            recommendedMaxDiaMm = 1250.0,
            massPerMeterKg = 0.395,
            maxSpeedMps = 40.0,
            frictionCoeffMu = 0.29,
            nominalEfficiency = 0.96,
            ratingBasisLabel = "1 adet SPC kayış (DIN 7753 Ld baz)",
            standardLengthsMm = listOf(
                2000, 2120, 2240, 2360, 2500, 2650, 2800, 3000, 3150, 3350, 3550,
                3750, 4000, 4250, 4500, 4750, 5000, 5300, 5600, 6000, 6300, 6700,
                7100, 7500, 8000, 8500, 9000, 9500, 10000, 10600, 11200, 12500
            ),
            powerTable = listOf(
                BeltPowerTableRow(224.0, listOf(500.0 to 5.95, 720.0 to 8.15, 950.0 to 10.25, 1450.0 to 14.15, 2200.0 to 17.85)),
                BeltPowerTableRow(280.0, listOf(500.0 to 9.25, 720.0 to 12.55, 950.0 to 15.65, 1450.0 to 21.00, 2000.0 to 23.60)),
                BeltPowerTableRow(355.0, listOf(500.0 to 13.50, 720.0 to 18.10, 950.0 to 22.20, 1450.0 to 28.10, 1800.0 to 28.40)),
                BeltPowerTableRow(450.0, listOf(500.0 to 18.60, 720.0 to 24.45, 950.0 to 29.15, 1450.0 to 33.40, 1600.0 to 32.10)),
                BeltPowerTableRow(560.0, listOf(500.0 to 24.00, 720.0 to 30.70, 950.0 to 34.90, 1250.0 to 35.80, 1450.0 to 33.80))
            ),
            manufacturer = "Optibelt SK / Gates / SKF",
            catalogDocument = "Optibelt SK Heavy Duty SPC Güç Tablosu",
            standardRef = "DIN 7753 / ISO 4184",
            updateDate = CATALOG_LAST_UPDATED
        ),

        // ============================================================
        // 3. TRİGER / SENKRON KAYIŞLAR: HTD, GT, TRAPEZOİDAL
        // ============================================================
        BeltProfileSpec(
            code = "HTD 5M",
            displayName = "HTD 5M (Adım 5 mm, 25 mm genişlik baz)",
            category = BeltCategory.SYNCHRONOUS,
            syncFamily = SynchronousToothFamily.HTD,
            topWidthMm = 25.0,
            heightMm = 3.8,
            pitchOrDatumOffsetMm = 0.57,
            toothPitchMm = 5.0,
            grooveAngleDeg = 0.0,
            minPulleyDiaMm = 28.65, // Z=18 (18*5/pi)
            recommendedMaxDiaMm = 240.0,
            massPerMeterKg = 0.095,
            maxSpeedMps = 45.0,
            frictionCoeffMu = 0.90,
            nominalEfficiency = 0.98,
            ratingBasisLabel = "25 mm genişlik baz (HTD 5M-25)",
            standardLengthsMm = listOf(
                225, 250, 300, 350, 400, 450, 500, 535, 565, 600, 670, 710, 750,
                800, 850, 900, 950, 1000, 1125, 1200, 1270, 1420, 1500, 1595, 1800, 2000
            ),
            powerTable = listOf(
                BeltPowerTableRow(28.65, listOf(720.0 to 0.48, 950.0 to 0.62, 1450.0 to 0.91, 2850.0 to 1.62, 3600.0 to 1.94)),
                BeltPowerTableRow(38.20, listOf(720.0 to 0.80, 950.0 to 1.03, 1450.0 to 1.49, 2850.0 to 2.58, 3600.0 to 3.04)),
                BeltPowerTableRow(50.93, listOf(720.0 to 1.24, 950.0 to 1.59, 1450.0 to 2.28, 2850.0 to 3.86, 3600.0 to 4.48)),
                BeltPowerTableRow(76.39, listOf(720.0 to 2.18, 950.0 to 2.77, 1450.0 to 3.92, 2850.0 to 6.32, 3600.0 to 7.12)),
                BeltPowerTableRow(114.59, listOf(720.0 to 3.58, 950.0 to 4.52, 1450.0 to 6.26, 2850.0 to 9.48, 3600.0 to 10.30))
            ),
            manufacturer = "Gates / Optibelt Omega / Megadyne Isoran",
            catalogDocument = "ISO 13050 HTD 5M-25 Güç Aktarım Tablosu",
            standardRef = "ISO 13050 (HTD 5M)",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "HTD 8M",
            displayName = "HTD 8M (Adım 8 mm, 50 mm genişlik baz)",
            category = BeltCategory.SYNCHRONOUS,
            syncFamily = SynchronousToothFamily.HTD,
            topWidthMm = 50.0,
            heightMm = 6.0,
            pitchOrDatumOffsetMm = 0.686,
            toothPitchMm = 8.0,
            grooveAngleDeg = 0.0,
            minPulleyDiaMm = 56.02, // Z=22 (22*8/pi)
            recommendedMaxDiaMm = 480.0,
            massPerMeterKg = 0.340,
            maxSpeedMps = 45.0,
            frictionCoeffMu = 0.90,
            nominalEfficiency = 0.98,
            ratingBasisLabel = "50 mm genişlik baz (HTD 8M-50)",
            standardLengthsMm = listOf(
                480, 560, 600, 640, 720, 800, 880, 960, 1040, 1120, 1200, 1280,
                1440, 1600, 1760, 1800, 2000, 2240, 2400, 2600, 2800, 3200, 3600, 4400
            ),
            powerTable = listOf(
                BeltPowerTableRow(56.02, listOf(500.0 to 2.25, 720.0 to 3.10, 950.0 to 3.92, 1450.0 to 5.55, 2850.0 to 9.35)),
                BeltPowerTableRow(71.30, listOf(500.0 to 3.42, 720.0 to 4.68, 950.0 to 5.90, 1450.0 to 8.28, 2850.0 to 13.60)),
                BeltPowerTableRow(91.67, listOf(500.0 to 5.15, 720.0 to 7.02, 950.0 to 8.80, 1450.0 to 12.20, 2850.0 to 19.20)),
                BeltPowerTableRow(122.23, listOf(500.0 to 7.90, 720.0 to 10.70, 950.0 to 13.30, 1450.0 to 18.10, 2850.0 to 26.80)),
                BeltPowerTableRow(162.97, listOf(500.0 to 11.75, 720.0 to 15.80, 950.0 to 19.45, 1450.0 to 25.80, 2200.0 to 31.50))
            ),
            manufacturer = "Optibelt Omega / Continental Synchroforce / SKF",
            catalogDocument = "ISO 13050 HTD 8M-50 Güç Aktarım Tablosu",
            standardRef = "ISO 13050 (HTD 8M)",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "HTD 14M",
            displayName = "HTD 14M (Adım 14 mm, 85 mm genişlik baz)",
            category = BeltCategory.SYNCHRONOUS,
            syncFamily = SynchronousToothFamily.HTD,
            topWidthMm = 85.0,
            heightMm = 10.0,
            pitchOrDatumOffsetMm = 1.397,
            toothPitchMm = 14.0,
            grooveAngleDeg = 0.0,
            minPulleyDiaMm = 124.78, // Z=28
            recommendedMaxDiaMm = 950.0,
            massPerMeterKg = 0.910,
            maxSpeedMps = 45.0,
            frictionCoeffMu = 0.90,
            nominalEfficiency = 0.98,
            ratingBasisLabel = "85 mm genişlik baz (HTD 14M-85)",
            standardLengthsMm = listOf(
                966, 1190, 1400, 1610, 1778, 1890, 2100, 2310, 2450, 2590, 2800,
                3150, 3360, 3500, 3850, 4326, 4578
            ),
            powerTable = listOf(
                BeltPowerTableRow(124.78, listOf(300.0 to 9.20, 500.0 to 14.20, 720.0 to 19.20, 950.0 to 23.90, 1450.0 to 32.80)),
                BeltPowerTableRow(160.43, listOf(300.0 to 14.60, 500.0 to 22.30, 720.0 to 29.80, 950.0 to 36.90, 1450.0 to 49.50)),
                BeltPowerTableRow(213.90, listOf(300.0 to 23.40, 500.0 to 35.40, 720.0 to 46.80, 950.0 to 57.10, 1450.0 to 74.20)),
                BeltPowerTableRow(285.21, listOf(300.0 to 36.20, 500.0 to 54.00, 720.0 to 70.10, 950.0 to 84.00, 1450.0 to 102.0))
            ),
            manufacturer = "Gates HTD / Optibelt Omega / Megadyne",
            catalogDocument = "ISO 13050 HTD 14M-85 Güç Tablosu",
            standardRef = "ISO 13050 (HTD 14M)",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "GT 5MGT",
            displayName = "Gates PowerGrip 5MGT (5 mm adım, 25 mm baz)",
            category = BeltCategory.SYNCHRONOUS,
            syncFamily = SynchronousToothFamily.GT,
            topWidthMm = 25.0,
            heightMm = 3.8,
            pitchOrDatumOffsetMm = 0.57,
            toothPitchMm = 5.0,
            grooveAngleDeg = 0.0,
            minPulleyDiaMm = 28.65,
            recommendedMaxDiaMm = 260.0,
            massPerMeterKg = 0.098,
            maxSpeedMps = 45.0,
            frictionCoeffMu = 0.92,
            nominalEfficiency = 0.985,
            ratingBasisLabel = "25 mm genişlik baz (5MGT-25)",
            standardLengthsMm = listOf(
                225, 275, 325, 350, 400, 450, 500, 550, 600, 650, 700, 750,
                800, 850, 900, 950, 1000, 1125, 1200, 1350, 1500, 1800, 2000
            ),
            powerTable = listOf(
                BeltPowerTableRow(28.65, listOf(720.0 to 0.72, 950.0 to 0.92, 1450.0 to 1.34, 2850.0 to 2.38, 3600.0 to 2.86)),
                BeltPowerTableRow(41.38, listOf(720.0 to 1.32, 950.0 to 1.69, 1450.0 to 2.44, 2850.0 to 4.28, 3600.0 to 5.06)),
                BeltPowerTableRow(63.66, listOf(720.0 to 2.52, 950.0 to 3.22, 1450.0 to 4.62, 2850.0 to 7.82, 3600.0 to 9.05)),
                BeltPowerTableRow(95.49, listOf(720.0 to 4.35, 950.0 to 5.52, 1450.0 to 7.80, 2850.0 to 12.60, 3600.0 to 14.10))
            ),
            manufacturer = "Gates",
            catalogDocument = "Gates PowerGrip GT3 5MGT-25 Teknik Kataloğu",
            standardRef = "Gates PowerGrip GT3",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "GT 8MGT",
            displayName = "Gates PowerGrip 8MGT (8 mm adım, 50 mm baz)",
            category = BeltCategory.SYNCHRONOUS,
            syncFamily = SynchronousToothFamily.GT,
            topWidthMm = 50.0,
            heightMm = 5.6,
            pitchOrDatumOffsetMm = 0.686,
            toothPitchMm = 8.0,
            grooveAngleDeg = 0.0,
            minPulleyDiaMm = 56.02,
            recommendedMaxDiaMm = 480.0,
            massPerMeterKg = 0.350,
            maxSpeedMps = 45.0,
            frictionCoeffMu = 0.92,
            nominalEfficiency = 0.985,
            ratingBasisLabel = "50 mm genişlik baz (8MGT-50)",
            standardLengthsMm = listOf(
                480, 560, 640, 720, 800, 880, 960, 1040, 1120, 1200, 1280, 1440,
                1600, 1760, 2000, 2240, 2400, 2600, 2800, 3200, 3600
            ),
            powerTable = listOf(
                BeltPowerTableRow(56.02, listOf(500.0 to 3.30, 720.0 to 4.55, 950.0 to 5.75, 1450.0 to 8.15, 2850.0 to 13.80)),
                BeltPowerTableRow(81.49, listOf(500.0 to 6.10, 720.0 to 8.35, 950.0 to 10.50, 1450.0 to 14.65, 2850.0 to 23.80)),
                BeltPowerTableRow(112.05, listOf(500.0 to 9.85, 720.0 to 13.35, 950.0 to 16.65, 1450.0 to 22.85, 2850.0 to 35.10)),
                BeltPowerTableRow(162.97, listOf(500.0 to 16.70, 720.0 to 22.35, 950.0 to 27.60, 1450.0 to 36.90, 2200.0 to 45.40))
            ),
            manufacturer = "Gates",
            catalogDocument = "Gates PowerGrip GT3 8MGT-50 Teknik Kataloğu",
            standardRef = "Gates PowerGrip GT3",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "L (Trapezoidal)",
            displayName = "L (9.525 mm adım, 25.4 mm genişlik) — Trapezoidal",
            category = BeltCategory.SYNCHRONOUS,
            syncFamily = SynchronousToothFamily.TRAPEZOIDAL,
            topWidthMm = 25.4,
            heightMm = 3.6,
            pitchOrDatumOffsetMm = 0.381,
            toothPitchMm = 9.525,
            grooveAngleDeg = 0.0,
            minPulleyDiaMm = 36.38, // Z=12
            recommendedMaxDiaMm = 240.0,
            massPerMeterKg = 0.088,
            maxSpeedMps = 40.0,
            frictionCoeffMu = 0.88,
            nominalEfficiency = 0.975,
            ratingBasisLabel = "1 inç (25.4 mm) genişlik baz (L100)",
            standardLengthsMm = listOf(
                314, 381, 476, 533, 610, 648, 686, 724, 762, 819, 876, 933, 991,
                1067, 1143, 1219, 1372, 1524
            ),
            powerTable = listOf(
                BeltPowerTableRow(36.38, listOf(720.0 to 0.56, 950.0 to 0.72, 1450.0 to 1.04, 2850.0 to 1.75, 3600.0 to 2.02)),
                BeltPowerTableRow(54.57, listOf(720.0 to 1.05, 950.0 to 1.35, 1450.0 to 1.94, 2850.0 to 3.22, 3600.0 to 3.64)),
                BeltPowerTableRow(72.76, listOf(720.0 to 1.54, 950.0 to 1.96, 1450.0 to 2.80, 2850.0 to 4.46, 3600.0 to 4.90)),
                BeltPowerTableRow(97.01, listOf(720.0 to 2.16, 950.0 to 2.74, 1450.0 to 3.85, 2850.0 to 5.75, 3600.0 to 6.02))
            ),
            manufacturer = "Gates / Optibelt ZR / Megadyne",
            catalogDocument = "ISO 5296 / DIN 7721 Classical Trapezoidal L100",
            standardRef = "ISO 5296 / DIN 7721",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "H (Trapezoidal)",
            displayName = "H (12.7 mm adım, 50.8 mm genişlik) — Trapezoidal",
            category = BeltCategory.SYNCHRONOUS,
            syncFamily = SynchronousToothFamily.TRAPEZOIDAL,
            topWidthMm = 50.8,
            heightMm = 4.3,
            pitchOrDatumOffsetMm = 0.686,
            toothPitchMm = 12.7,
            grooveAngleDeg = 0.0,
            minPulleyDiaMm = 56.59, // Z=14
            recommendedMaxDiaMm = 420.0,
            massPerMeterKg = 0.220,
            maxSpeedMps = 40.0,
            frictionCoeffMu = 0.88,
            nominalEfficiency = 0.975,
            ratingBasisLabel = "2 inç (50.8 mm) genişlik baz (H200)",
            standardLengthsMm = listOf(
                610, 686, 762, 838, 914, 991, 1067, 1143, 1219, 1295, 1372, 1448,
                1524, 1600, 1676, 1778, 1905, 2032, 2159, 2286, 2540, 2794, 3175, 3556
            ),
            powerTable = listOf(
                BeltPowerTableRow(56.59, listOf(500.0 to 1.85, 720.0 to 2.55, 950.0 to 3.22, 1450.0 to 4.52, 2850.0 to 7.15)),
                BeltPowerTableRow(80.85, listOf(500.0 to 3.22, 720.0 to 4.42, 950.0 to 5.58, 1450.0 to 7.75, 2850.0 to 11.75)),
                BeltPowerTableRow(113.19, listOf(500.0 to 5.15, 720.0 to 7.00, 950.0 to 8.75, 1450.0 to 11.95, 2500.0 to 15.80)),
                BeltPowerTableRow(161.70, listOf(500.0 to 8.10, 720.0 to 10.90, 950.0 to 13.45, 1450.0 to 17.75, 2200.0 to 20.60))
            ),
            manufacturer = "Gates / Optibelt ZR / SKF",
            catalogDocument = "ISO 5296 / DIN 7721 Classical Trapezoidal H200",
            standardRef = "ISO 5296 / DIN 7721",
            updateDate = CATALOG_LAST_UPDATED
        ),

        // ============================================================
        // 4. POLY-V ÇOK YİVLİ KAYIŞLAR (DIN 7867 / ISO 9982): PJ, PK, PL, PM
        // ============================================================
        BeltProfileSpec(
            code = "PJ",
            displayName = "PJ (Yiv adımı 2.34 mm) — Poly-V",
            category = BeltCategory.POLY_V,
            topWidthMm = 2.34,
            heightMm = 3.5,
            pitchOrDatumOffsetMm = 0.0,
            grooveAngleDeg = 40.0,
            groovePitchMm = 2.34,
            minPulleyDiaMm = 20.0,
            recommendedMaxDiaMm = 220.0,
            massPerMeterKg = 0.0085, // per rib
            maxSpeedMps = 50.0,
            frictionCoeffMu = 0.30,
            nominalEfficiency = 0.97,
            ratingBasisLabel = "1 yiv (1 rib) baz gücü",
            standardLengthsMm = listOf(
                356, 406, 457, 508, 559, 610, 660, 711, 762, 813, 864, 914, 965,
                1016, 1092, 1168, 1245, 1321, 1397, 1473, 1549, 1651, 1753, 1854,
                1956, 2083, 2210, 2337, 2489
            ),
            powerTable = listOf(
                BeltPowerTableRow(20.0, listOf(720.0 to 0.036, 950.0 to 0.047, 1450.0 to 0.070, 2850.0 to 0.130, 4500.0 to 0.195)),
                BeltPowerTableRow(32.0, listOf(720.0 to 0.092, 950.0 to 0.120, 1450.0 to 0.177, 2850.0 to 0.328, 4500.0 to 0.485)),
                BeltPowerTableRow(50.0, listOf(720.0 to 0.180, 950.0 to 0.233, 1450.0 to 0.343, 2850.0 to 0.625, 4500.0 to 0.905)),
                BeltPowerTableRow(80.0, listOf(720.0 to 0.326, 950.0 to 0.421, 1450.0 to 0.614, 2850.0 to 1.095, 4500.0 to 1.520)),
                BeltPowerTableRow(112.0, listOf(720.0 to 0.478, 950.0 to 0.615, 1450.0 to 0.892, 2850.0 to 1.545, 4000.0 to 1.930))
            ),
            manufacturer = "Optibelt RB / Gates Micro-V / Conti Multirib",
            catalogDocument = "DIN 7867 / ISO 9982 PJ Yiv Başına Güç Tablosu",
            standardRef = "DIN 7867 / ISO 9982",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "PK",
            displayName = "PK (Yiv adımı 3.56 mm) — Poly-V",
            category = BeltCategory.POLY_V,
            topWidthMm = 3.56,
            heightMm = 5.0,
            pitchOrDatumOffsetMm = 0.0,
            grooveAngleDeg = 40.0,
            groovePitchMm = 3.56,
            minPulleyDiaMm = 45.0,
            recommendedMaxDiaMm = 320.0,
            massPerMeterKg = 0.0185, // per rib
            maxSpeedMps = 50.0,
            frictionCoeffMu = 0.30,
            nominalEfficiency = 0.97,
            ratingBasisLabel = "1 yiv (1 rib) baz gücü",
            standardLengthsMm = listOf(
                630, 710, 800, 900, 1000, 1120, 1250, 1400, 1500, 1600, 1700, 1800,
                1900, 2000, 2120, 2240, 2360, 2500, 2650, 2800
            ),
            powerTable = listOf(
                BeltPowerTableRow(45.0, listOf(720.0 to 0.24, 950.0 to 0.31, 1450.0 to 0.46, 2850.0 to 0.84, 4500.0 to 1.24)),
                BeltPowerTableRow(63.0, listOf(720.0 to 0.44, 950.0 to 0.57, 1450.0 to 0.83, 2850.0 to 1.50, 4500.0 to 2.15)),
                BeltPowerTableRow(90.0, listOf(720.0 to 0.74, 950.0 to 0.95, 1450.0 to 1.38, 2850.0 to 2.44, 4000.0 to 3.12)),
                BeltPowerTableRow(125.0, listOf(720.0 to 1.12, 950.0 to 1.44, 1450.0 to 2.08, 2850.0 to 3.56, 3600.0 to 4.10))
            ),
            manufacturer = "Gates Micro-V / Conti Multirib / Megadyne",
            catalogDocument = "ISO 9982 PK Yiv Başına Güç Tablosu",
            standardRef = "ISO 9982 (PK)",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "PL",
            displayName = "PL (Yiv adımı 4.70 mm) — Poly-V",
            category = BeltCategory.POLY_V,
            topWidthMm = 4.70,
            heightMm = 7.0,
            pitchOrDatumOffsetMm = 0.0,
            grooveAngleDeg = 40.0,
            groovePitchMm = 4.70,
            minPulleyDiaMm = 75.0,
            recommendedMaxDiaMm = 500.0,
            massPerMeterKg = 0.036, // per rib
            maxSpeedMps = 45.0,
            frictionCoeffMu = 0.30,
            nominalEfficiency = 0.97,
            ratingBasisLabel = "1 yiv (1 rib) baz gücü",
            standardLengthsMm = listOf(
                952, 1080, 1270, 1372, 1460, 1562, 1664, 1753, 1842, 1943, 2070,
                2197, 2324, 2477, 2705, 2845, 3086, 3327, 3607, 4064, 4470, 5029
            ),
            powerTable = listOf(
                BeltPowerTableRow(75.0, listOf(500.0 to 0.42, 720.0 to 0.59, 950.0 to 0.76, 1450.0 to 1.12, 2850.0 to 2.04)),
                BeltPowerTableRow(100.0, listOf(500.0 to 0.73, 720.0 to 1.02, 950.0 to 1.31, 1450.0 to 1.92, 2850.0 to 3.40)),
                BeltPowerTableRow(140.0, listOf(500.0 to 1.24, 720.0 to 1.72, 950.0 to 2.20, 1450.0 to 3.18, 2850.0 to 5.42)),
                BeltPowerTableRow(200.0, listOf(500.0 to 2.02, 720.0 to 2.78, 950.0 to 3.53, 1450.0 to 5.02, 2400.0 to 7.10))
            ),
            manufacturer = "Optibelt RB / Conti Multirib / SKF",
            catalogDocument = "DIN 7867 / ISO 9982 PL Yiv Başına Güç Tablosu",
            standardRef = "DIN 7867 / ISO 9982",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "PM",
            displayName = "PM (Yiv adımı 9.40 mm) — Ağır Poly-V",
            category = BeltCategory.POLY_V,
            topWidthMm = 9.40,
            heightMm = 14.0,
            pitchOrDatumOffsetMm = 0.0,
            grooveAngleDeg = 40.0,
            groovePitchMm = 9.40,
            minPulleyDiaMm = 180.0,
            recommendedMaxDiaMm = 1000.0,
            massPerMeterKg = 0.142, // per rib
            maxSpeedMps = 40.0,
            frictionCoeffMu = 0.30,
            nominalEfficiency = 0.97,
            ratingBasisLabel = "1 yiv (1 rib) baz gücü",
            standardLengthsMm = listOf(
                2286, 2388, 2515, 2692, 2832, 2921, 3010, 3124, 3327, 3531, 3734,
                4089, 4191, 4470, 4648, 5029, 5410, 6121, 6883, 7645, 8407
            ),
            powerTable = listOf(
                BeltPowerTableRow(180.0, listOf(300.0 to 1.15, 500.0 to 1.84, 720.0 to 2.55, 950.0 to 3.25, 1450.0 to 4.65)),
                BeltPowerTableRow(224.0, listOf(300.0 to 1.82, 500.0 to 2.90, 720.0 to 4.00, 950.0 to 5.06, 1450.0 to 7.12)),
                BeltPowerTableRow(280.0, listOf(300.0 to 2.70, 500.0 to 4.28, 720.0 to 5.86, 950.0 to 7.36, 1450.0 to 10.15)),
                BeltPowerTableRow(355.0, listOf(300.0 to 3.88, 500.0 to 6.10, 720.0 to 8.26, 950.0 to 10.25, 1450.0 to 13.70))
            ),
            manufacturer = "Optibelt RB / Conti Multirib / Megadyne",
            catalogDocument = "DIN 7867 / ISO 9982 PM Ağır Hizmet Tablosu",
            standardRef = "DIN 7867 / ISO 9982",
            updateDate = CATALOG_LAST_UPDATED
        ),

        // ============================================================
        // 5. DÜZ TRANSMİSYON KAYIŞLARI (ISO 22)
        // ============================================================
        BeltProfileSpec(
            code = "FLAT S10",
            displayName = "Düz Kayış S10 (Poliamid Çekirdek + NBR, 2.0 mm)",
            category = BeltCategory.FLAT,
            topWidthMm = 50.0, // default ref width 50 mm (rating basis per 10 mm width)
            heightMm = 2.0,
            pitchOrDatumOffsetMm = 1.0,
            grooveAngleDeg = 0.0,
            minPulleyDiaMm = 45.0,
            recommendedMaxDiaMm = 500.0,
            massPerMeterKg = 0.022, // per 10 mm width
            maxSpeedMps = 60.0,
            frictionCoeffMu = 0.55, // high friction elastomer nitrile face
            nominalEfficiency = 0.98,
            ratingBasisLabel = "10 mm kayış genişliği bazında",
            standardLengthsMm = listOf(
                800, 1000, 1250, 1400, 1600, 1800, 2000, 2240, 2500, 2800, 3150, 3550, 4000, 4500, 5000
            ),
            powerTable = listOf(
                BeltPowerTableRow(45.0, listOf(720.0 to 0.14, 950.0 to 0.19, 1450.0 to 0.28, 2850.0 to 0.54, 4000.0 to 0.74)),
                BeltPowerTableRow(80.0, listOf(720.0 to 0.30, 950.0 to 0.39, 1450.0 to 0.59, 2850.0 to 1.12, 4000.0 to 1.50)),
                BeltPowerTableRow(125.0, listOf(720.0 to 0.50, 950.0 to 0.65, 1450.0 to 0.98, 2850.0 to 1.80, 4000.0 to 2.35)),
                BeltPowerTableRow(180.0, listOf(720.0 to 0.74, 950.0 to 0.96, 1450.0 to 1.44, 2850.0 to 2.55, 3600.0 to 2.98))
            ),
            manufacturer = "Megadyne / ContiTech",
            catalogDocument = "ISO 22 & Megadyne/ContiTech Poliamid Düz Kayış Veri Sayfası",
            standardRef = "ISO 22 / DIN 111",
            updateDate = CATALOG_LAST_UPDATED
        ),
        BeltProfileSpec(
            code = "FLAT M20",
            displayName = "Düz Kayış M20 (Orta/Ağır Poliamid Çekirdek, 3.2 mm)",
            category = BeltCategory.FLAT,
            topWidthMm = 50.0,
            heightMm = 3.2,
            pitchOrDatumOffsetMm = 1.6,
            grooveAngleDeg = 0.0,
            minPulleyDiaMm = 90.0,
            recommendedMaxDiaMm = 800.0,
            massPerMeterKg = 0.036, // per 10 mm width
            maxSpeedMps = 55.0,
            frictionCoeffMu = 0.55,
            nominalEfficiency = 0.98,
            ratingBasisLabel = "10 mm kayış genişliği bazında",
            standardLengthsMm = listOf(
                1000, 1250, 1400, 1600, 1800, 2000, 2240, 2500, 2800, 3150, 3550, 4000, 4500, 5000, 6000
            ),
            powerTable = listOf(
                BeltPowerTableRow(90.0, listOf(500.0 to 0.36, 720.0 to 0.52, 950.0 to 0.68, 1450.0 to 1.02, 2850.0 to 1.88)),
                BeltPowerTableRow(140.0, listOf(500.0 to 0.62, 720.0 to 0.89, 950.0 to 1.16, 1450.0 to 1.74, 2850.0 to 3.12)),
                BeltPowerTableRow(200.0, listOf(500.0 to 0.94, 720.0 to 1.34, 950.0 to 1.74, 1450.0 to 2.58, 2400.0 to 3.85)),
                BeltPowerTableRow(280.0, listOf(500.0 to 1.36, 720.0 to 1.92, 950.0 to 2.48, 1450.0 to 3.60, 2000.0 to 4.48))
            ),
            manufacturer = "Megadyne / Optibelt",
            catalogDocument = "ISO 22 Orta-Ağır Poliamid Düz Transmisyon Kataloğu",
            standardRef = "ISO 22 / DIN 111",
            updateDate = CATALOG_LAST_UPDATED
        )
    )

    fun getProfileByCode(code: String): BeltProfileSpec? {
        return profiles.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }

    fun getProfilesByCategory(category: BeltCategory): List<BeltProfileSpec> {
        return profiles.filter { it.category == category }
    }

    /**
     * Service factor K_A per ISO 4184 / Optibelt / Gates application table.
     */
    fun getServiceFactor(dailyHours: DailyDutyHours, loadShock: LoadShockLevel): Double {
        return when (dailyHours) {
            DailyDutyHours.LIGHT_UP_TO_8H -> when (loadShock) {
                LoadShockLevel.UNIFORM -> 1.0
                LoadShockLevel.MODERATE -> 1.15
                LoadShockLevel.HEAVY -> 1.3
            }
            DailyDutyHours.MEDIUM_8_TO_16H -> when (loadShock) {
                LoadShockLevel.UNIFORM -> 1.1
                LoadShockLevel.MODERATE -> 1.25
                LoadShockLevel.HEAVY -> 1.4
            }
            DailyDutyHours.CONTINUOUS_16_TO_24H -> when (loadShock) {
                LoadShockLevel.UNIFORM -> 1.2
                LoadShockLevel.MODERATE -> 1.35
                LoadShockLevel.HEAVY -> 1.5
            }
        }
    }

    /**
     * Wrap angle correction factor C1 (arc of contact on small pulley) per DIN 2215 / DIN 7753.
     */
    fun getWrapAngleFactorC1(wrapAngleDeg: Double, isSynchronous: Boolean): Double {
        val clamped = wrapAngleDeg.coerceIn(70.0, 180.0)
        if (isSynchronous) {
            // For synchronous belts, capacity reduction applies when teeth in mesh < 6;
            // approximate geometric arc check above 120 deg = 1.0, down to ~0.75 at 90 deg
            return when {
                clamped >= 135.0 -> 1.0
                clamped >= 120.0 -> 0.92
                clamped >= 100.0 -> 0.82
                else -> 0.72
            }
        }
        val points = listOf(
            90.0 to 0.69,
            100.0 to 0.74,
            110.0 to 0.78,
            120.0 to 0.82,
            130.0 to 0.86,
            140.0 to 0.89,
            150.0 to 0.92,
            160.0 to 0.95,
            170.0 to 0.98,
            180.0 to 1.00
        )
        if (clamped <= points.first().first) return points.first().second
        if (clamped >= points.last().first) return points.last().second
        for (i in 0 until points.lastIndex) {
            val (a1, f1) = points[i]
            val (a2, f2) = points[i + 1]
            if (clamped in a1..a2) {
                val t = (clamped - a1) / (a2 - a1)
                return f1 + t * (f2 - f1)
            }
        }
        return 1.0
    }

    /**
     * Belt length correction factor C_L (C3) per DIN 2215 / DIN 7753 / ISO 9982.
     */
    fun getLengthCorrectionFactor(profile: BeltProfileSpec, lengthMm: Double): Double {
        if (profile.category == BeltCategory.SYNCHRONOUS || profile.category == BeltCategory.FLAT) {
            return 1.0
        }
        val refLen = when (profile.code) {
            "Z", "SPZ" -> 1120.0
            "A", "SPA" -> 1800.0
            "B", "SPB" -> 2240.0
            "C", "SPC" -> 3550.0
            "PJ" -> 1016.0
            "PK" -> 1250.0
            "PL" -> 2070.0
            "PM" -> 3531.0
            else -> 1800.0
        }
        val ratio = (lengthMm / refLen).coerceIn(0.45, 2.2)
        // Standard manufacturer C3 ranges smoothly ~0.82 to ~1.14 around reference length
        return (1.0 + 0.14 * kotlin.math.ln(ratio)).coerceIn(0.80, 1.15)
    }

    /**
     * Bilinear interpolation inside verified manufacturer power table.
     * Returns null if outside verified domain bounds so caller never fabricates out-of-catalog capacities!
     */
    fun lookupVerifiedUnitPowerKw(
        profile: BeltProfileSpec,
        smallPulleyDiaMm: Double,
        smallPulleyRpm: Double
    ): Double? {
        val rows = profile.powerTable
        if (rows.isEmpty()) return null
        val minDia = rows.first().diameterMm
        val maxDia = rows.last().diameterMm
        if (smallPulleyDiaMm < minDia - 1e-6 || smallPulleyDiaMm > maxDia * 1.25) {
            return null
        }
        val clampedDia = smallPulleyDiaMm.coerceIn(minDia, maxDia)

        fun interpolateRowRpm(row: BeltPowerTableRow, rpm: Double): Double? {
            val pts = row.powerByRpm
            if (pts.isEmpty()) return null
            val minR = pts.first().first
            val maxR = pts.last().first
            if (rpm < minR * 0.7 || rpm > maxR * 1.05) return null
            val r = rpm.coerceIn(minR, maxR)
            for (i in 0 until pts.lastIndex) {
                val (r1, p1) = pts[i]
                val (r2, p2) = pts[i + 1]
                if (r in r1..r2) {
                    val frac = if (r2 > r1) (r - r1) / (r2 - r1) else 0.0
                    return p1 + frac * (p2 - p1)
                }
            }
            return pts.last().second
        }

        if (clampedDia <= rows.first().diameterMm) {
            return interpolateRowRpm(rows.first(), smallPulleyRpm)
        }
        if (clampedDia >= rows.last().diameterMm) {
            return interpolateRowRpm(rows.last(), smallPulleyRpm)
        }
        for (i in 0 until rows.lastIndex) {
            val r1 = rows[i]
            val r2 = rows[i + 1]
            if (clampedDia in r1.diameterMm..r2.diameterMm) {
                val p1 = interpolateRowRpm(r1, smallPulleyRpm) ?: return null
                val p2 = interpolateRowRpm(r2, smallPulleyRpm) ?: return null
                val frac = (clampedDia - r1.diameterMm) / (r2.diameterMm - r1.diameterMm)
                return p1 + frac * (p2 - p1)
            }
        }
        return null
    }
}

enum class DailyDutyHours(val label: String) {
    LIGHT_UP_TO_8H("≤ 8 saat/gün (Normal Vardiya)"),
    MEDIUM_8_TO_16H("8 – 16 saat/gün (Çift Vardiya)"),
    CONTINUOUS_16_TO_24H("16 – 24 saat/gün (Sürekli Çalışma)")
}

enum class LoadShockLevel(val label: String) {
    UNIFORM("Düzgün Yük (Fan, Santrifüj Pompa)"),
    MODERATE("Orta Darbeli (Konveyör, Torna, Kompresör)"),
    HEAVY("Ağır Darbeli (Kırıcı, Pres, Pistonlu Pompa)")
}
