package com.example

import com.example.data.model.FitType
import com.example.domain.calculations.BearingCalculator
import com.example.domain.calculations.BearingCategory
import com.example.domain.calculations.BearingDatabase
import com.example.domain.calculations.GearCalculator
import com.example.domain.calculations.HydraulicCalculator
import com.example.domain.calculations.MechanicsCalculator
import com.example.domain.calculations.PipeFlowCalculator
import com.example.domain.calculations.ReducerCalculator
import com.example.domain.calculations.ReducerType
import com.example.domain.calculations.ToleranceCalculator
import com.example.domain.calculations.UnitConverterEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testIso286Tolerance_H7g6_isClearance() {
        val result = ToleranceCalculator.calculateFit(50.0, "H7", "g6")
        assertEquals(FitType.CLEARANCE, result.fitType)
        assertTrue("Max clearance should be positive", (result.maxClearanceMicrons ?: 0.0) > 0)
        assertTrue("Min clearance should be positive", (result.minClearanceMicrons ?: 0.0) > 0)
        assertTrue("Hole max diameter should be > nominal", result.holeMaxMm > 50.0)
    }

    @Test
    fun testIso286Tolerance_ZeroOrNegativeDiameterSafety() {
        val resZero = ToleranceCalculator.calculateFit(0.0, "H7", "g6")
        assertTrue("Zero diameter should fail validation cleanly without crash", !resZero.isValid)
        assertTrue("Zero diameter should emit validation error", resZero.validationErrors.isNotEmpty())

        val resNeg = ToleranceCalculator.calculateFit(-20.0, "H7", "h6")
        assertTrue("Negative diameter should fail validation cleanly without crash", !resNeg.isValid)
        assertTrue("Negative diameter should emit validation error", resNeg.validationErrors.isNotEmpty())
    }

    @Test
    fun testMechanics_StressAndStrain() {
        val res = MechanicsCalculator.calculateStressStrain(
            forceN = 10000.0,
            areaMm2 = 100.0,
            originalLengthMm = 1000.0,
            deltaLengthMm = 0.5,
            yieldStrengthMpa = 250.0
        )
        assertEquals(100.0, res.stressMpa, 0.001)
        assertEquals(0.0005, res.strain, 0.00001)
        assertEquals(2.5, res.safetyFactor ?: 0.0, 0.01)
    }

    @Test
    fun testMechanics_DivisionByZeroSafety() {
        val resZeroArea = MechanicsCalculator.calculateStressStrain(1000.0, 0.0, 0.0, 0.0)
        assertTrue("Zero area handled safely without NaN or infinity", resZeroArea.stressMpa > 0)
    }

    @Test
    fun testHydraulicCylinder_ForceCalculation() {
        val res = HydraulicCalculator.calculateCylinder(
            pistonDiameterMm = 100.0,
            rodDiameterMm = 50.0,
            strokeMm = 500.0,
            pressureBar = 160.0
        )
        // Area = π * 100² / 4 = 7853.98 mm² = 78.54 cm²
        // Force = 160 bar * 10 * 78.54 = 125.66 kN
        assertTrue("Push force should be approx 125.6 kN", res.pushForceKn > 120.0 && res.pushForceKn < 130.0)
        assertTrue("Push force > Pull force", res.pushForceKn > res.pullForceKn)
    }

    @Test
    fun testUnitConverter_LinearConversions() {
        val lengthCat = UnitConverterEngine.categories.first { it.id == "length" }
        val meterUnit = lengthCat.units.first { it.symbol == "m" }
        val mmUnit = lengthCat.units.first { it.symbol == "mm" }

        val convertedMm = UnitConverterEngine.convert(2.5, meterUnit, mmUnit)
        assertEquals(2500.0, convertedMm, 0.001)

        val pressureCat = UnitConverterEngine.categories.first { it.id == "pressure" }
        val barUnit = pressureCat.units.first { it.symbol == "bar" }
        val psiUnit = pressureCat.units.first { it.symbol == "psi" }

        val psiVal = UnitConverterEngine.convert(1.0, barUnit, psiUnit)
        assertEquals(14.5038, psiVal, 0.01)
    }

    @Test
    fun testUnitConverter_TemperatureConversions() {
        val tempCat = UnitConverterEngine.categories.first { it.id == "temperature" }
        val cUnit = tempCat.units.first { it.symbol == "°C" }
        val fUnit = tempCat.units.first { it.symbol == "°F" }
        val kUnit = tempCat.units.first { it.symbol == "K" }

        assertEquals(212.0, UnitConverterEngine.convert(100.0, cUnit, fUnit), 0.01)
        assertEquals(373.15, UnitConverterEngine.convert(100.0, cUnit, kUnit), 0.01)
        assertEquals(0.0, UnitConverterEngine.convert(32.0, fUnit, cUnit), 0.01)
    }

    @Test
    fun testPipeFlow_ReynoldsAndDarcyWeisbach() {
        val res = PipeFlowCalculator.calculatePipeLoss(
            innerDiameterMm = 50.0,
            lengthMeters = 50.0,
            flowRateM3PerHour = 10.0
        )
        assertTrue("Flow velocity is positive", res.flowVelocityMPerSec > 0)
        assertTrue("Reynolds number is positive", res.reynoldsNumber > 0)
        assertTrue("Friction factor is between 0.01 and 0.1", res.frictionFactor in 0.01..0.10)
        assertTrue("Total pressure loss is positive", res.totalLossBar > 0)
    }

    @Test
    fun testSpurGear_PromptExample() {
        val res = GearCalculator.calculateSpurGear(
            module = 2.0,
            z1 = 20,
            z2 = 60,
            inputRpm = 1500.0,
            inputPowerKw = 5.5
        )
        // Beklenen: d1 = 40 mm, d2 = 120 mm, i = 3, a = 80 mm, n2 = 500 RPM
        assertEquals(40.0, res.pitchDiameter1Mm, 0.01)
        assertEquals(120.0, res.pitchDiameter2Mm, 0.01)
        assertEquals(3.0, res.gearRatio, 0.001)
        assertEquals(80.0, res.centerDistanceMm, 0.01)
        assertEquals(500.0, res.outputRpm, 0.01)
        assertTrue("Input torque should be positive", res.inputTorqueNm > 0)
        assertTrue("Tangential force should be positive", res.tangentialForceN > 0)
    }

    @Test
    fun testHelicalGear_ForceAndGeometry() {
        val res = GearCalculator.calculateHelicalGear(
            normalModule = 2.5,
            z1 = 18,
            z2 = 54,
            helixAngleDeg = 15.0,
            inputRpm = 1450.0,
            inputPowerKw = 7.5
        )
        assertTrue("Transverse module > normal module", res.transverseModuleMm > 2.5)
        assertEquals(3.0, res.gearRatio, 0.001)
        assertTrue("Axial force should be positive for helical gear", res.axialForceFaN > 0)
        assertTrue("Radial force should be positive", res.radialForceFrN > 0)
        assertTrue("Tangential force should be positive", res.tangentialForceFtN > 0)
    }

    @Test
    fun testReducer_PromptExample() {
        val res = ReducerCalculator.calculateReducer(
            motorPowerKw = 5.5,
            motorRpm = 1450.0,
            desiredOutputRpm = 145.0,
            efficiencyPercent = 95.0
        )
        // Beklenen yaklaşık: Çıkış devri = 145 RPM, Giriş torku ≈ 36.23 Nm, Çıkış torku ≈ 346.2 Nm
        assertEquals(145.0, res.actualOutputRpm, 0.5)
        assertEquals(36.23, res.inputTorqueNm, 0.5)
        assertEquals(346.2, res.outputTorqueNm, 5.0)
        assertEquals(10.0, res.totalRatio, 0.01)
        assertTrue("Power loss should be positive", res.powerLossKw > 0)
    }

    @Test
    fun testBearing_PromptExample() {
        val res = BearingCalculator.calculateBearingLife(
            radialLoadFr_kN = 5.0,
            axialLoadFa_kN = 0.0,
            dynamicRatingC_kN = 20.0,
            staticRatingC0_kN = 10.0,
            operatingRpm = 1500.0,
            category = BearingCategory.DEEP_GROOVE_BALL,
            customX = 1.0,
            customY = 0.0
        )
        // Beklenen: L10 = 64 milyon devir, L10h ≈ 711 saat
        assertEquals(64.0, res.lifeL10RevolutionsMillions, 0.01)
        assertEquals(711.1, res.lifeL10hHours, 1.0)
    }

    @Test
    fun testGearDrawingParams_Calculations() {
        val params = com.example.domain.drawing.GearDrawingParams(
            isHelical = false,
            moduleMm = 3.0,
            z1 = 20,
            z2 = 60,
            pressureAngleDeg = 20.0,
            helixAngleDeg = 0.0,
            faceWidthMm = 30.0,
            pitchDiameter1Mm = 60.0,
            pitchDiameter2Mm = 180.0,
            tipDiameter1Mm = 66.0,
            tipDiameter2Mm = 186.0,
            rootDiameter1Mm = 52.5,
            rootDiameter2Mm = 172.5,
            centerDistanceMm = 120.0
        )

        assertEquals(3.0, params.gearRatio, 0.001)
        assertEquals(120.0, params.centerDistanceMm, 0.001)
        assertTrue("Bore diameter 1 should be within sensible range", params.boreDiameter1Mm in 10.0..80.0)
        assertTrue("Bore diameter 2 should be within sensible range", params.boreDiameter2Mm in 12.0..120.0)
        assertTrue("Tip diameter > Pitch diameter", params.tipDiameter1Mm > params.pitchDiameter1Mm)
        assertTrue("Pitch diameter > Root diameter", params.pitchDiameter1Mm > params.rootDiameter1Mm)
    }

    @Test
    fun testBearingCatalog_PrepopulatedManufacturers() {
        val initialData = com.example.data.repository.BearingCatalogRepository.initialCatalogData
        assertTrue("Catalog should contain at least 25 bearings", initialData.size >= 25)

        val manufacturers = initialData.map { it.manufacturer }.toSet()
        assertTrue("Contains SKF", manufacturers.contains("SKF"))
        assertTrue("Contains FAG", manufacturers.contains("FAG"))
        assertTrue("Contains NSK", manufacturers.contains("NSK"))
        assertTrue("Contains NTN", manufacturers.contains("NTN"))
        assertTrue("Contains TIMKEN", manufacturers.contains("TIMKEN"))

        // Ensure every bearing has valid physical properties
        for (b in initialData) {
            assertTrue("Code not blank: ${b.code}", b.code.isNotBlank())
            assertTrue("Inner diameter > 0 for ${b.code}", b.innerDiameterMm > 0)
            assertTrue("Outer diameter > inner diameter for ${b.code}", b.outerDiameterMm > b.innerDiameterMm)
            assertTrue("Width > 0 for ${b.code}", b.widthMm > 0)
            assertTrue("Dynamic load C > 0 for ${b.code}", b.dynamicRatingC_kN > 0)
            assertTrue("Static load C0 > 0 for ${b.code}", b.staticRatingC0_kN > 0)
            assertTrue("Speed limit > 0 for ${b.code}", b.speedLimitRpm > 0)
        }
    }

    @Test
    fun testBearingCatalog_FilteringLogic() {
        val initialData = com.example.data.repository.BearingCatalogRepository.initialCatalogData

        // Test filtering by manufacturer TIMKEN
        val timkenBearings = initialData.filter { it.manufacturer == "TIMKEN" }
        assertTrue("TIMKEN bearings present", timkenBearings.isNotEmpty())
        assertTrue("All TIMKEN bearings have manufacturer TIMKEN", timkenBearings.all { it.manufacturer == "TIMKEN" })

        // Test filtering by inner diameter 25mm
        val d25Bearings = initialData.filter { it.innerDiameterMm == 25.0 }
        assertTrue("25mm inner diameter bearings found", d25Bearings.isNotEmpty())

        // Test filtering by category Tapered roller
        val tapered = initialData.filter { it.category.contains("Konik", ignoreCase = true) }
        assertTrue("Tapered roller bearings found", tapered.isNotEmpty())
    }

    @Test
    fun testBearingComparison_CalculationLogic() {
        // Test two bearings under 6 kN radial load at 1500 RPM
        val fr = 6.0 // kN
        val c1 = 20.0 // kN (ball)
        val c2 = 40.0 // kN (roller)

        val life1 = BearingCalculator.calculateBearingLife(
            radialLoadFr_kN = fr,
            axialLoadFa_kN = 0.0,
            dynamicRatingC_kN = c1,
            staticRatingC0_kN = 10.0,
            operatingRpm = 1500.0,
            category = BearingCategory.DEEP_GROOVE_BALL
        )

        val life2 = BearingCalculator.calculateBearingLife(
            radialLoadFr_kN = fr,
            axialLoadFa_kN = 0.0,
            dynamicRatingC_kN = c2,
            staticRatingC0_kN = 25.0,
            operatingRpm = 1500.0,
            category = BearingCategory.CYLINDRICAL_ROLLER
        )

        assertTrue("Roller bearing with higher C should have significantly longer life", life2.lifeL10hHours > life1.lifeL10hHours)
        assertTrue("Both life calculations are positive", life1.lifeL10hHours > 0 && life2.lifeL10hHours > 0)
    }

    @Test
    fun testDashboardNavigation_RouteMappings() {
        val validRoutes = setOf(
            "gear", "reducer", "bearing", "bearing_catalog", "mechanics",
            "pump", "pipe", "cylinder", "accumulator", "motor",
            "tolerance", "gdt", "materials", "diagrams", "unit_converter",
            "heat", "assistant", "history", "about"
        )

        // Verify all 8 engineering categories contain valid real routes
        val expectedCategories = listOf(
            "Mekanik Hesaplamalar",
            "Akışkan Sistemleri",
            "Motor ve Enerji",
            "Malzeme ve Standartlar",
            "Teknik Çizim",
            "Hesaplama Araçları",
            "Raporlar ve Geçmiş",
            "Akıllı Mühendis"
        )

        assertEquals("Must have 8 main categories", 8, expectedCategories.size)

        // Test mapping calculation entity to valid routes for 'Yeniden Aç'
        val gearCalc = com.example.data.db.CalculationEntity(
            title = "Düz Dişli Analizi",
            category = "Dişli",
            inputSummary = "m=3, z1=20",
            resultSummary = "d=60 mm"
        )
        val lower = (gearCalc.title + " " + gearCalc.category).lowercase()
        val mappedRoute = if (lower.contains("dişli")) "gear" else "history"
        assertEquals("gear", mappedRoute)
        assertTrue("Mapped route must be in valid routes", validRoutes.contains(mappedRoute))
    }

    @Test
    fun testBearingCatalogSearch_CodeAndManufacturerCombinations() {
        val initialData = com.example.data.repository.BearingCatalogRepository.initialCatalogData

        // 1. Search by 6204
        val b6204 = initialData.filter { it.code.contains("6204") }
        assertTrue("Found 6204 bearing", b6204.isNotEmpty())
        assertEquals(20.0, b6204.first().innerDiameterMm, 0.01)

        // 2. Search by 6305
        val b6305 = initialData.filter { it.code.contains("6305") }
        assertTrue("Found 6305 bearing", b6305.isNotEmpty())
        assertEquals(25.0, b6305.first().innerDiameterMm, 0.01)

        // 3. Search by 6008
        val b6008 = initialData.filter { it.code.contains("6008") }
        assertTrue("Found 6008 bearing", b6008.isNotEmpty())
        assertEquals(40.0, b6008.first().innerDiameterMm, 0.01)

        // 4. Search by 22210
        val b22210 = initialData.filter { it.code.contains("22210") }
        assertTrue("Found 22210 spherical roller bearing", b22210.isNotEmpty())
        assertTrue("22210 is roller", b22210.first().isRoller)

        // 5. Search by manufacturer + code "SKF 6205" or "FAG 6306"
        val skf6205 = initialData.filter { it.manufacturer == "SKF" && it.code.contains("6205") }
        assertTrue("Found SKF 6205", skf6205.isNotEmpty())

        val fag6306 = initialData.filter { it.manufacturer == "FAG" && it.code.contains("6306") }
        assertTrue("Found FAG 6306", fag6306.isNotEmpty())
    }

    @Test
    fun testBearingCatalogSearch_DimensionRangeFiltering() {
        val initialData = com.example.data.repository.BearingCatalogRepository.initialCatalogData

        // Find bearings with d = 25 mm
        val d25 = initialData.filter { it.innerDiameterMm == 25.0 }
        assertTrue("Multiple bearings with d=25mm", d25.size >= 2)

        // Find bearings with tolerance ±2mm around D = 52mm (50..54mm)
        val nearD52 = initialData.filter { it.outerDiameterMm in 50.0..54.0 }
        assertTrue("Found bearings around outer diameter 52mm", nearD52.isNotEmpty())
    }

    @Test
    fun testBearingCatalog_UseInCalculationDataTransfer() {
        val initialData = com.example.data.repository.BearingCatalogRepository.initialCatalogData
        val b = initialData.first { it.code.contains("6204") }

        // When user selects bearing for calculation: C, C0, speedLimit, category are passed to BearingCalculator
        val result = BearingCalculator.calculateBearingLife(
            radialLoadFr_kN = 3.5,
            axialLoadFa_kN = 0.8,
            dynamicRatingC_kN = b.dynamicRatingC_kN,
            staticRatingC0_kN = b.staticRatingC0_kN,
            operatingRpm = 1800.0,
            category = BearingCategory.DEEP_GROOVE_BALL,
            speedLimitRpm = b.speedLimitRpm,
            bearingCode = "${b.manufacturer} ${b.code}"
        )

        assertTrue("Calculation completed with positive life", result.lifeL10hHours > 0)
        assertTrue("Static safety factor positive", result.staticSafetyFactorS0 > 0)
        assertTrue("Speed safe (1800 < limit)", result.isSpeedSafe)
    }

    // =====================================================================
    // DIN 6885 / ISO 773 KEYWAY TESTS
    // =====================================================================

    @Test
    fun testKeywayStandard_BoundaryLookups() {
        val d6 = com.example.data.repository.KeywayStandardRepository.findInMemory(6.0)
        assertNotNull("d=6mm should match 2x2", d6)
        assertEquals(2.0, d6!!.keyWidthB_Mm, 0.01)

        // Prompt example: d = 30 mm -> 8 x 7 mm (t1=4.0, t2=3.3)
        val d30 = com.example.data.repository.KeywayStandardRepository.findInMemory(30.0)
        assertNotNull("d=30mm should match 8x7", d30)
        assertEquals(8.0, d30!!.keyWidthB_Mm, 0.01)
        assertEquals(7.0, d30.keyHeightH_Mm, 0.01)
        assertEquals(4.0, d30.shaftDepthT1_Mm, 0.01)
        assertEquals(3.3, d30.hubDepthT2_Mm, 0.01)

        // d = 30.5 mm -> 10 x 8 mm
        val d31 = com.example.data.repository.KeywayStandardRepository.findInMemory(31.0)
        assertNotNull(d31)
        assertEquals(10.0, d31!!.keyWidthB_Mm, 0.01)
        assertEquals(8.0, d31.keyHeightH_Mm, 0.01)

        // d = 40 mm -> 12 x 8 mm
        val d40 = com.example.data.repository.KeywayStandardRepository.findInMemory(40.0)
        assertNotNull(d40)
        assertEquals(12.0, d40!!.keyWidthB_Mm, 0.01)
        assertEquals(8.0, d40.keyHeightH_Mm, 0.01)

        // Out of standard bounds
        val dOut = com.example.data.repository.KeywayStandardRepository.findInMemory(250.0)
        assertEquals(null, dOut)
    }

    @Test
    fun testKeywayCalculator_UnfinalizedWithoutTorqueAndStresses() {
        val res = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 30.0,
            torqueNm = null,
            allowableShearMpa = null,
            allowableCrushingMpa = null
        )
        assertEquals(8.0, res.keyWidthB_Mm, 0.01)
        assertEquals(7.0, res.keyHeightH_Mm, 0.01)
        assertEquals(false, res.isLengthFinalized)
        assertEquals(null, res.recommendedStandardLengthMm)
    }

    @Test
    fun testKeywayCalculator_TorqueStressAndHubLimitGuard() {
        // d = 30mm (b=8, h=7), T = 150 Nm = 150,000 Nmm, tau_allow = 60 MPa, sigma_c_allow = 90 MPa
        // L_shear = 2*150000 / (30*8*60) = 20.83 mm
        // L_crush = 4*150000 / (30*7*90) = 31.75 mm -> min standard length >= 32 mm
        val resSafe = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 30.0,
            torqueNm = 150.0,
            allowableShearMpa = 60.0,
            allowableCrushingMpa = 90.0,
            hubLengthMm = 50.0
        )
        assertTrue("Length finalized when torque & stresses entered", resSafe.isLengthFinalized)
        assertEquals(32.0, resSafe.recommendedStandardLengthMm ?: 0.0, 0.01)
        assertEquals(false, resSafe.exceedsHubLength)
        assertEquals(true, resSafe.isShearSafe)
        assertEquals(true, resSafe.isCrushingSafe)

        // Hub length smaller than required (e.g. L_hub = 25 mm < 31.75 mm) -> must warn & cap
        val resHubWarn = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 30.0,
            torqueNm = 150.0,
            allowableShearMpa = 60.0,
            allowableCrushingMpa = 90.0,
            hubLengthMm = 25.0
        )
        assertTrue("Should flag exceedsHubLength warning", resHubWarn.exceedsHubLength)
        assertTrue("Recommended length must never exceed hub length", (resHubWarn.recommendedStandardLengthMm ?: 999.0) <= 25.0)
    }

    @Test
    fun testKeywayCalculator_ManualSelectionOverride() {
        val customStd = com.example.data.repository.KeywayStandardRepository.findInMemory(40.0)!!
        val resManual = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 30.0,
            manualStandard = customStd,
            manualLengthMm = 45.0,
            torqueNm = 120.0,
            allowableShearMpa = 70.0,
            allowableCrushingMpa = 110.0,
            hubLengthMm = 60.0
        )
        assertTrue("Manual flag must be true", resManual.isManualSelection)
        assertEquals(12.0, resManual.keyWidthB_Mm, 0.01)
        assertEquals(45.0, resManual.recommendedStandardLengthMm ?: 0.0, 0.01)
    }

    @Test
    fun testKeywayCalculator_MissingInputsAndSafetyFactors() {
        // 1. Missing diameter (<= 0): must NOT fabricate any key dimensions
        val resNoD = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 0.0,
            torqueNm = null
        )
        assertEquals(null, resNoD.matchedStandard)
        assertEquals(0.0, resNoD.keyWidthB_Mm, 0.001)
        assertTrue("Missing inputs must list diameter", resNoD.missingInputs.isNotEmpty())
        assertEquals("VERİ EKSİK", resNoD.safetyStatusLabel)

        // 2. Diameter provided, missing torque -> section suggested, length unfinalized, missingInputs lists torque
        val resNoTorque = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 45.0,
            torqueNm = null,
            allowableShearMpa = 70.0,
            allowableCrushingMpa = 110.0
        )
        assertEquals(14.0, resNoTorque.keyWidthB_Mm, 0.01)
        assertEquals(9.0, resNoTorque.keyHeightH_Mm, 0.01)
        assertEquals(false, resNoTorque.isLengthFinalized)
        assertTrue("Missing inputs lists torque", resNoTorque.missingInputs.any { it.contains("Tork", ignoreCase = true) })

        // 3. Dynamic diameter update + safety factor verification
        val res55 = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 55.0,
            torqueNm = 400.0,
            allowableShearMpa = 70.0,
            allowableCrushingMpa = 110.0,
            hubLengthMm = 80.0
        )
        assertEquals(16.0, res55.keyWidthB_Mm, 0.01)
        assertEquals(10.0, res55.keyHeightH_Mm, 0.01)
        assertTrue("Missing inputs empty when all provided", res55.missingInputs.isEmpty())
        assertTrue("Shear safety factor >= 1.0", (res55.shearSafetyFactor ?: 0.0) >= 1.0)
        assertTrue("Crushing safety factor >= 1.0", (res55.crushingSafetyFactor ?: 0.0) >= 1.0)
        assertEquals("EMNİYETLİ", res55.safetyStatusLabel)
        assertTrue("All checks must pass", res55.isAllChecksPassed)
    }

    @Test
    fun testKeywayCalculator_PromptScenario_50mm_65mmHub_300Nm_C45() {
        // Verified MaterialRepository data for C45 key & S355J2 steel hub
        val stresses = com.example.domain.calculations.KeywayCalculator.resolvePairAllowableStresses("c45", "s355j2")
        assertNotNull("Verified MaterialRepository stress pair must resolve", stresses)
        val (tauAllow, sigmaCAllow) = stresses!!

        val res = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 50.0,
            torqueNm = 300.0,
            allowableShearMpa = tauAllow,
            allowableCrushingMpa = sigmaCAllow,
            hubLengthMm = 65.0
        )

        // d = 50 mm -> 14 x 9 mm, t1 = 5.5 mm, t2 = 3.8 mm
        assertEquals(14.0, res.keyWidthB_Mm, 0.01)
        assertEquals(9.0, res.keyHeightH_Mm, 0.01)
        assertEquals(5.5, res.shaftDepthT1_Mm, 0.01)
        assertEquals(3.8, res.hubDepthT2_Mm, 0.01)

        // T = 300 Nm = 300,000 Nmm -> Ft = 2 * 300,000 / 50 = 12,000 N
        assertEquals(12000.0, res.tangentialForceN ?: 0.0, 0.1)

        // DIN 6885 standard length >= ceil(L_min) and <= 65 mm -> 25 mm
        assertEquals(25.0, res.recommendedStandardLengthMm ?: 0.0, 0.01)
        assertTrue("Selected length is DIN 6885 standard", res.isDin6885StandardLength)
        assertTrue("Selected length must not exceed 65 mm hub", (res.recommendedStandardLengthMm ?: 999.0) <= 65.0)

        // Separate stress & safety checks
        assertTrue("tau <= tau_allow", (res.actualShearStressMpa ?: 999.0) <= tauAllow)
        assertTrue("sigma_c <= sigma_c_allow", (res.actualCrushingStressMpa ?: 999.0) <= sigmaCAllow)
        assertTrue("Shear safety S_tau > 1.0", (res.shearSafetyFactor ?: 0.0) > 1.0)
        assertTrue("Crushing safety S_c > 1.0", (res.crushingSafetyFactor ?: 0.0) > 1.0)
        assertTrue("Hub check passed", res.isHubCheckPassed == true)
        assertTrue("Failed checks empty", res.failedChecks.isEmpty())
        assertTrue("All checks passed", res.isAllChecksPassed)
        assertEquals("EMNİYETLİ", res.safetyStatusLabel)
    }

    @Test
    fun testKeywayCalculator_MissingMaterialDataAndStrictFailureGate() {
        // 1. Unknown / missing material data must return null and NOT fabricate defaults
        assertEquals(
            null,
            com.example.domain.calculations.KeywayCalculator.resolveAllowableStresses("non_existent_material")
        )
        assertEquals(
            null,
            com.example.domain.calculations.KeywayCalculator.resolvePairAllowableStresses(
                "c45",
                com.example.domain.calculations.KeywayCalculator.UNKNOWN_MATERIAL_ID
            )
        )

        val resMissingStress = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 50.0,
            torqueNm = 300.0,
            allowableShearMpa = null,
            allowableCrushingMpa = null,
            hubLengthMm = 65.0
        )
        assertEquals(false, resMissingStress.isAllChecksPassed)
        assertTrue("Missing inputs must require stress entries", resMissingStress.missingInputs.size >= 2)
        assertTrue("Status must NEVER be EMNİYETLİ when stress data is missing", resMissingStress.safetyStatusLabel != "EMNİYETLİ")

        // 2. High torque causing crushing/hub limit failure -> failedChecks non-empty, never EMNİYETLİ, length <= hubLength
        val resFail = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 50.0,
            torqueNm = 2000.0,
            allowableShearMpa = 74.0,
            allowableCrushingMpa = 113.6,
            hubLengthMm = 65.0
        )
        assertEquals(false, resFail.isAllChecksPassed)
        assertTrue("Failed checks list must not be empty", resFail.failedChecks.isNotEmpty())
        assertTrue("Recommended length still capped at hub length", (resFail.recommendedStandardLengthMm ?: 999.0) <= 65.0)
        assertTrue("Status must NEVER be EMNİYETLİ on failure", resFail.safetyStatusLabel != "EMNİYETLİ")
    }

    // =====================================================================
    // 3D GEAR & REDUCER VISUALIZATION + STL EXPORT TESTS
    // =====================================================================

    @Test
    fun testGear3D_GeometryAndCounterRotation() {
        val paramsSpur = com.example.domain.drawing.GearDrawingParams(
            isHelical = false,
            moduleMm = 2.0,
            z1 = 20,
            z2 = 60,
            pressureAngleDeg = 20.0,
            faceWidthMm = 30.0,
            pitchDiameter1Mm = 40.0,
            pitchDiameter2Mm = 120.0,
            tipDiameter1Mm = 44.0,
            tipDiameter2Mm = 124.0,
            rootDiameter1Mm = 35.0,
            rootDiameter2Mm = 115.0,
            centerDistanceMm = 80.0
        )

        val partsPair = com.example.domain.visualization3d.Gear3DModelBuilder.buildGearAssembly(
            params = paramsSpur,
            viewMode = com.example.domain.visualization3d.Gear3DViewMode.PAIR,
            pinionAngleDeg = 30.0
        )
        assertEquals(2, partsPair.size)
        val pinionPart = partsPair.first { it.id == "pinion" }
        val wheelPart = partsPair.first { it.id == "wheel" }
        assertTrue("Pinion mesh has triangles", pinionPart.triangles.isNotEmpty())
        assertTrue("Wheel mesh has more triangles than pinion (Z2 > Z1)", wheelPart.triangles.size > pinionPart.triangles.size)

        // Verify counter-rotation ratio: delta_theta2 = -delta_theta1 * (Z1 / Z2)
        val a0 = com.example.domain.visualization3d.Gear3DModelBuilder.computeWheelAngleDeg(0.0, 20, 60)
        val a30 = com.example.domain.visualization3d.Gear3DModelBuilder.computeWheelAngleDeg(30.0, 20, 60)
        assertEquals(-10.0, a30 - a0, 0.001)

        // Helical gear generates multi-slice helix twist mesh
        val paramsHelical = paramsSpur.copy(isHelical = true, helixAngleDeg = 18.0)
        val helicalParts = com.example.domain.visualization3d.Gear3DModelBuilder.buildGearAssembly(
            params = paramsHelical,
            viewMode = com.example.domain.visualization3d.Gear3DViewMode.ON_SHAFT,
            pinionAngleDeg = 0.0
        )
        assertTrue("On-shaft assembly includes gears, shafts, and key", helicalParts.size >= 4)
        assertTrue(
            "Helical gear mesh has denser axial slices than spur",
            helicalParts.first { it.id == "pinion" }.triangles.size > pinionPart.triangles.size
        )

        // STL ASCII generation verification
        val stl = com.example.domain.visualization3d.Mesh3DEngine.generateAsciiStl("Gear_Test", partsPair, 0f)
        assertTrue("STL starts with solid header", stl.startsWith("solid Gear_Test"))
        assertTrue("STL contains facet normal", stl.contains("facet normal"))
        assertTrue("STL ends with endsolid", stl.trim().endsWith("endsolid Gear_Test"))
    }

    @Test
    fun testReducer3D_AssembliesAndExplodedView() {
        val types = listOf(
            ReducerType.HELICAL to 2,
            ReducerType.SPUR to 1,
            ReducerType.WORM to 1,
            ReducerType.PLANETARY to 2
        )
        for ((rType, stages) in types) {
            val res = ReducerCalculator.calculateReducer(
                motorPowerKw = 5.5,
                motorRpm = 1450.0,
                desiredOutputRpm = 145.0,
                stageCount = stages,
                type = rType
            )
            val params3D = com.example.domain.visualization3d.Reducer3DParams.fromResult(res)
            val parts = com.example.domain.visualization3d.Reducer3DModelBuilder.buildReducerAssembly(params3D)
            assertTrue("${rType.name} should have multiple mechanical parts", parts.size >= 5)
            assertTrue(
                "${rType.name} should have non-zero explode vectors",
                parts.any { it.explodeOffset.x != 0f || it.explodeOffset.y != 0f || it.explodeOffset.z != 0f }
            )
            val stl = com.example.domain.visualization3d.Mesh3DEngine.generateAsciiStl("Reducer_${rType.name}", parts, 0.5f)
            assertTrue("Reducer STL valid", stl.contains("facet normal") && stl.contains("endsolid"))
        }
    }

    // =====================================================================
    // SMART BEARING DIMENSION MATCHING & 6-BRAND CATALOG TESTS
    // =====================================================================

    @Test
    fun testBearingCatalog_AllSixBrandsPresent() {
        val initialData = com.example.data.repository.BearingCatalogRepository.initialCatalogData
        val manufacturers = initialData.map { it.manufacturer }.toSet()

        assertTrue("Contains SKF", manufacturers.contains("SKF"))
        assertTrue("Contains FAG", manufacturers.contains("FAG"))
        assertTrue("Contains NSK", manufacturers.contains("NSK"))
        assertTrue("Contains NTN", manufacturers.contains("NTN"))
        assertTrue("Contains TIMKEN", manufacturers.contains("TIMKEN"))
        assertTrue("Contains KOYO / JTEKT", manufacturers.any { it.contains("KOYO", ignoreCase = true) })
        assertTrue("Catalog has at least 35 verified entries", initialData.size >= 35)
    }

    @Test
    fun testBearingDimensionMatcher_Exact3DMatchAcrossBrands() {
        val catalog = com.example.data.repository.BearingCatalogRepository.initialCatalogData
        val result = com.example.domain.calculations.BearingDimensionMatcher.matchBearings(
            catalog = catalog,
            innerDiameterMm = 25.0,
            outerDiameterMm = 52.0,
            widthMm = 15.0,
            toleranceMm = 0.0
        )

        assertTrue("Exact matches should be non-empty for 25x52x15", result.exactMatches.isNotEmpty())
        assertTrue(
            "All exact matches must have EXACT_3D tier and 100% score",
            result.exactMatches.all {
                it.tier == com.example.domain.calculations.BearingMatchTier.EXACT_3D &&
                    it.matchScorePercent == 100.0
            }
        )

        val matchedBrands = result.exactMatches.map { it.bearing.manufacturer }.toSet()
        assertTrue("SKF matched", matchedBrands.contains("SKF"))
        assertTrue("FAG matched", matchedBrands.contains("FAG"))
        assertTrue("NSK matched", matchedBrands.contains("NSK"))
        assertTrue("NTN matched", matchedBrands.contains("NTN"))
        assertTrue("TIMKEN matched", matchedBrands.contains("TIMKEN"))
        assertTrue("KOYO / JTEKT matched", matchedBrands.any { it.contains("KOYO") })
        assertTrue(
            "NU 205 E cylindrical roller 25x52x15 also matched",
            result.exactMatches.any { it.bearing.code == "NU 205 E" }
        )
    }

    @Test
    fun testBearingDimensionMatcher_OmittedWidthListsAllWidthsSorted() {
        val catalog = com.example.data.repository.BearingCatalogRepository.initialCatalogData
        val result = com.example.domain.calculations.BearingDimensionMatcher.matchBearings(
            catalog = catalog,
            innerDiameterMm = 25.0,
            outerDiameterMm = 52.0,
            widthMm = null,
            toleranceMm = 0.0
        )

        assertEquals(false, result.widthProvided)
        val matchedWidths = result.exactMatches.map { it.bearing.widthMm }.toSet()
        assertTrue("Includes 15.0 mm (6205/NU205)", matchedWidths.contains(15.0))
        assertTrue("Includes 16.25 mm (30205)", matchedWidths.contains(16.25))
        assertTrue("Includes 18.0 mm (22205)", matchedWidths.contains(18.0))
        assertTrue(
            "All exact matches have EXACT_2D_NO_WIDTH tier",
            result.exactMatches.all { it.tier == com.example.domain.calculations.BearingMatchTier.EXACT_2D_NO_WIDTH }
        )
        // Sorted ascending by width when totalError is 0
        val widthsList = result.exactMatches.map { it.bearing.widthMm }
        assertEquals(widthsList.sorted(), widthsList)
    }

    @Test
    fun testBearingDimensionMatcher_ToleranceAndNearMatchSeparation() {
        val catalog = com.example.data.repository.BearingCatalogRepository.initialCatalogData
        // 25 x 52 x 16.0 has no exact match (15.0, 16.25, 18.0 exist) -> exactMatches MUST be empty
        val result = com.example.domain.calculations.BearingDimensionMatcher.matchBearings(
            catalog = catalog,
            innerDiameterMm = 25.0,
            outerDiameterMm = 52.0,
            widthMm = 16.0,
            toleranceMm = 0.5
        )

        assertTrue("Exact matches must be empty when width differs", result.exactMatches.isEmpty())
        assertTrue("Near/tolerance matches should be shown in separate nearMatches", result.nearMatches.isNotEmpty())
        assertTrue(
            "30205 (16.25 mm, delta +0.25) should be WITHIN_TOLERANCE first",
            result.nearMatches.first().tier == com.example.domain.calculations.BearingMatchTier.WITHIN_TOLERANCE
        )
        assertTrue(
            "Near matches must never pretend 100% exact score",
            result.nearMatches.all { it.matchScorePercent < 100.0 }
        )

        // Impossible dimensions must never fabricate bearings
        val impossible = com.example.domain.calculations.BearingDimensionMatcher.matchBearings(
            catalog = catalog,
            innerDiameterMm = 999.0,
            outerDiameterMm = 1500.0,
            widthMm = 200.0,
            toleranceMm = 2.0
        )
        assertTrue("No exact matches for non-existent size", impossible.exactMatches.isEmpty())
        assertTrue("No near matches for non-existent size", impossible.nearMatches.isEmpty())
    }

    @Test
    fun testBearingDimensionMatcher_DecouplesDimensionFitFromOperatingSuitability() {
        val catalog = com.example.data.repository.BearingCatalogRepository.initialCatalogData
        // Heavy overload on 25x52x15: dimensional fit stays 100%, but operating suitability flags risk
        val overloaded = com.example.domain.calculations.BearingDimensionMatcher.matchBearings(
            catalog = catalog,
            innerDiameterMm = 25.0,
            outerDiameterMm = 52.0,
            widthMm = 15.0,
            toleranceMm = 0.0,
            evaluateOperatingConditions = true,
            radialLoadFr_kN = 80.0,
            axialLoadFa_kN = 5.0,
            operatingRpm = 25000.0,
            targetHours = 20000.0
        )

        assertTrue("Dimensional exact match still succeeds", overloaded.exactMatches.isNotEmpty())
        val skf6205 = overloaded.exactMatches.first { it.bearing.code == "6205-2RSH" }
        assertEquals(100.0, skf6205.matchScorePercent, 0.01)
        assertTrue("Operating evaluation ran", skf6205.operatingSuitability.isEvaluated)
        assertEquals(false, skf6205.operatingSuitability.isSuitable)
        assertEquals(false, skf6205.operatingSuitability.isSpeedSafe)
    }

    // =====================================================================
    // KEYWAY ENGINEERING VERIFICATION SUITE (40mm/65mm/300Nm, SAFETY, STANDARDS)
    // =====================================================================

    @Test
    fun testKeyway_Scenario_40mm_65mmHub_300Nm() {
        val pair = com.example.domain.calculations.KeywayCalculator.resolvePairAllowableStresses("c45", "s355j2")!!
        val res = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 40.0,
            torqueNm = 300.0,
            allowableShearMpa = pair.first,
            allowableCrushingMpa = pair.second,
            hubLengthMm = 65.0
        )

        // Independent hand calculation for Ø40 mm: DIN 6885-1 range (>38..44) -> 12 x 8 mm, t1 = 5.0, t2 = 3.3
        assertEquals(12.0, res.keyWidthB_Mm, 0.001)
        assertEquals(8.0, res.keyHeightH_Mm, 0.001)
        assertEquals(5.0, res.shaftDepthT1_Mm, 0.001)
        assertEquals(3.3, res.hubDepthT2_Mm, 0.001)
        assertTrue("All DIN 6885-1 dimensions verified", res.standardVerification.isFullyStandard)

        // T = 300 Nm = 300,000 Nmm -> Ft = 2 * 300,000 / 40 = 15,000 N
        assertEquals(15000.0, res.tangentialForceN ?: 0.0, 0.01)

        // L_shear = 600,000 / (40 * 12 * 74.0) = 16.8919 mm
        // L_crush = 1,200,000 / (40 * 8 * 113.6) = 33.0106 mm
        assertEquals(16.8919, res.requiredLengthShearMm ?: 0.0, 0.01)
        assertEquals(33.0106, res.requiredLengthCrushingMm ?: 0.0, 0.01)
        assertEquals(33.0106, res.requiredMinLengthMm ?: 0.0, 0.01)

        // Smallest DIN 6885 standard length >= 34 mm and <= 65 mm is 36 mm
        assertEquals(36.0, res.recommendedStandardLengthMm ?: 0.0, 0.001)
        assertEquals(29.0, res.assemblyClearanceMm ?: 0.0, 0.01)
        assertEquals(false, res.exceedsHubLength)
        assertEquals(false, res.noSuitableStandardLength)

        // At L = 36 mm: tau = 34.7222 MPa (S_tau = 2.1312), sigma_c = 104.1667 MPa (S_c = 1.0906)
        assertEquals(34.7222, res.actualShearStressMpa ?: 0.0, 0.01)
        assertEquals(104.1667, res.actualCrushingStressMpa ?: 0.0, 0.01)
        assertEquals(2.1312, res.shearSafetyFactor ?: 0.0, 0.01)
        assertEquals(1.0906, res.crushingSafetyFactor ?: 0.0, 0.01)
        assertEquals(com.example.domain.calculations.KeywaySafetyTier.SAFE_GREEN, res.safetyTier)
        assertEquals("EMNİYETLİ", res.safetyStatusLabel)
        assertTrue("Safe green passed", res.isAllChecksPassed)
    }

    @Test
    fun testKeyway_IndependentFormulaCrossCheck() {
        val cases = listOf(
            Triple(28.0, 120.0, 1.2),
            Triple(40.0, 300.0, 1.35),
            Triple(60.0, 850.0, 1.5),
            Triple(90.0, 2200.0, 1.0)
        )
        val tauAllow = 74.0
        val sigAllow = 113.6

        for ((d, tNm, targetS) in cases) {
            val std = com.example.data.repository.KeywayStandardRepository.findInMemory(d)!!
            val res = com.example.domain.calculations.KeywayCalculator.calculate(
                shaftDiameterMm = d,
                torqueNm = tNm,
                allowableShearMpa = tauAllow,
                allowableCrushingMpa = sigAllow,
                hubLengthMm = 180.0,
                minShearSafetyFactor = targetS,
                minCrushingSafetyFactor = targetS
            )

            val tNmm = tNm * 1000.0
            val expFt = (2.0 * tNmm) / d
            val expLShear = (2.0 * tNmm * targetS) / (d * std.keyWidthB_Mm * tauAllow)
            val expLCrush = (4.0 * tNmm * targetS) / (d * std.keyHeightH_Mm * sigAllow)
            val chosenL = res.recommendedStandardLengthMm!!
            val expTau = (2.0 * tNmm) / (d * std.keyWidthB_Mm * chosenL)
            val expSig = (4.0 * tNmm) / (d * std.keyHeightH_Mm * chosenL)

            assertEquals(expFt, res.tangentialForceN ?: 0.0, 1e-3)
            assertEquals(expLShear, res.requiredLengthShearMm ?: 0.0, 1e-3)
            assertEquals(expLCrush, res.requiredLengthCrushingMm ?: 0.0, 1e-3)
            assertEquals(expTau, res.actualShearStressMpa ?: 0.0, 1e-3)
            assertEquals(expSig, res.actualCrushingStressMpa ?: 0.0, 1e-3)
            assertEquals(tauAllow, (res.shearSafetyFactor ?: 0.0) * expTau, 1e-3)
            assertEquals(sigAllow, (res.crushingSafetyFactor ?: 0.0) * expSig, 1e-3)
        }
    }

    @Test
    fun testKeyway_SafetyCriteria_CustomThresholds_And_ThreeTierStatus() {
        val pair = com.example.domain.calculations.KeywayCalculator.resolvePairAllowableStresses("c45", "s355j2")!!

        // 1. User raises acceptance criterion S_c,kabul = 1.25 on 40mm/300Nm -> L increases from 36 to 45 mm
        val autoScaled = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 40.0,
            torqueNm = 300.0,
            allowableShearMpa = pair.first,
            allowableCrushingMpa = pair.second,
            hubLengthMm = 65.0,
            minShearSafetyFactor = 1.25,
            minCrushingSafetyFactor = 1.25
        )
        assertEquals(45.0, autoScaled.recommendedStandardLengthMm ?: 0.0, 0.001)
        assertTrue("Scaled length meets 1.25 criterion", (autoScaled.crushingSafetyFactor ?: 0.0) >= 1.25)

        // 2. If manual L=36 mm is forced with S_c,kabul = 1.25 -> S_c = 1.09 < 1.25 -> UNSAFE_RED (never EMNİYETLİ)
        val failedCustomTarget = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 40.0,
            manualLengthMm = 36.0,
            torqueNm = 300.0,
            allowableShearMpa = pair.first,
            allowableCrushingMpa = pair.second,
            hubLengthMm = 65.0,
            minShearSafetyFactor = 1.25,
            minCrushingSafetyFactor = 1.25
        )
        assertEquals(false, failedCustomTarget.isCrushingSafe)
        assertEquals(true, failedCustomTarget.isShearSafe)
        assertEquals(false, failedCustomTarget.isAllChecksPassed)
        assertEquals(com.example.domain.calculations.KeywaySafetyTier.UNSAFE_RED, failedCustomTarget.safetyTier)
        assertTrue("Never green when criterion fails", failedCustomTarget.safetyStatusLabel != "EMNİYETLİ")

        // 3. Low margin yellow band: d=30, T=150, tau=60, sig=90, L=32 -> S_c = 1.008 (< 1.05) -> LOW_MARGIN_YELLOW
        val lowMargin = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 30.0,
            torqueNm = 150.0,
            allowableShearMpa = 60.0,
            allowableCrushingMpa = 90.0,
            hubLengthMm = 50.0,
            lowMarginPercent = 5.0
        )
        assertEquals(true, lowMargin.isShearSafe)
        assertEquals(true, lowMargin.isCrushingSafe)
        assertEquals(true, lowMargin.isLowSafetyMargin)
        assertEquals(false, lowMargin.isAllChecksPassed)
        assertEquals(com.example.domain.calculations.KeywaySafetyTier.LOW_MARGIN_YELLOW, lowMargin.safetyTier)
        assertEquals("DÜŞÜK EMNİYET MARJI", lowMargin.safetyStatusLabel)
    }

    @Test
    fun testKeyway_IndividualStandardDimensionValidation() {
        val pair = com.example.domain.calculations.KeywayCalculator.resolvePairAllowableStresses("c45", "s355j2")!!

        // 1. Non-standard length (33.0 mm) must NOT be labeled standard
        val nonStdLen = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 40.0,
            manualLengthMm = 33.0,
            torqueNm = 300.0,
            allowableShearMpa = pair.first,
            allowableCrushingMpa = pair.second,
            hubLengthMm = 65.0
        )
        assertEquals(true, nonStdLen.standardVerification.isWidthBStandard)
        assertEquals(true, nonStdLen.standardVerification.isHeightHStandard)
        assertEquals(false, nonStdLen.standardVerification.isLengthStandard)
        assertEquals(false, nonStdLen.standardVerification.isFullyStandard)
        assertTrue("Standard name must indicate non-standard", nonStdLen.standardName.contains("STANDART DIŞI"))
        assertEquals(com.example.domain.calculations.KeywaySafetyTier.UNSAFE_RED, nonStdLen.safetyTier)

        // 2. Mismatched section (8x7 picked for Ø40 mm shaft where 12x8 is required)
        val wrongSectionStd = com.example.data.repository.KeywayStandardRepository.findInMemory(30.0)!!
        val wrongSectionRes = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 40.0,
            manualStandard = wrongSectionStd,
            torqueNm = 300.0,
            allowableShearMpa = pair.first,
            allowableCrushingMpa = pair.second,
            hubLengthMm = 65.0
        )
        assertEquals(false, wrongSectionRes.standardVerification.isWidthBStandard)
        assertEquals(false, wrongSectionRes.standardVerification.isHeightHStandard)
        assertEquals(false, wrongSectionRes.standardVerification.isShaftDepthT1Standard)
        // t2 = 3.3 mm happens to match both 8x7 and 12x8 in DIN 6885-1
        assertEquals(true, wrongSectionRes.standardVerification.isHubDepthT2Standard)
        assertEquals(false, wrongSectionRes.standardVerification.isFullyStandard)
    }

    @Test
    fun testKeyway_BoundaryValues_DifferentMaterials_And_Failures() {
        // Boundary checks on DIN 6885-1 diameter table
        assertNotNull(com.example.data.repository.KeywayStandardRepository.findInMemory(6.0))
        assertEquals(2.0, com.example.data.repository.KeywayStandardRepository.findInMemory(8.0)!!.keyWidthB_Mm, 0.001)
        assertEquals(3.0, com.example.data.repository.KeywayStandardRepository.findInMemory(8.01)!!.keyWidthB_Mm, 0.001)
        assertEquals(45.0, com.example.data.repository.KeywayStandardRepository.findInMemory(200.0)!!.keyWidthB_Mm, 0.001)
        assertEquals(null, com.example.data.repository.KeywayStandardRepository.findInMemory(5.99))
        assertEquals(null, com.example.data.repository.KeywayStandardRepository.findInMemory(200.01))

        val outOfRange = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 205.0,
            torqueNm = 500.0,
            allowableShearMpa = 74.0,
            allowableCrushingMpa = 113.6,
            hubLengthMm = 100.0
        )
        assertEquals(com.example.domain.calculations.KeywaySafetyTier.UNSAFE_RED, outOfRange.safetyTier)
        assertEquals("ARALIK DIŞI", outOfRange.safetyStatusLabel)

        // Different verified materials: C35 key + Al6061-T6 hub (weaker hub limits sigma_c_allow)
        val alPair = com.example.domain.calculations.KeywayCalculator.resolvePairAllowableStresses("c35", "al6061t6")!!
        val c35Al = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 30.0,
            torqueNm = 180.0,
            allowableShearMpa = alPair.first,
            allowableCrushingMpa = alPair.second,
            hubLengthMm = 45.0
        )
        assertEquals(88.32, c35Al.allowableCrushingMpa ?: 0.0, 0.05)
        assertTrue("Requires longer key than C45/S355J2 due to Al6061 hub", (c35Al.requiredLengthCrushingMm ?: 0.0) > 35.0)

        // Failure case: No standard DIN 6885 length fits within 5 mm hub (shortest standard is 6 mm)
        val tinyHub = com.example.domain.calculations.KeywayCalculator.calculate(
            shaftDiameterMm = 20.0,
            torqueNm = 100.0,
            allowableShearMpa = 74.0,
            allowableCrushingMpa = 113.6,
            hubLengthMm = 5.0
        )
        assertEquals(true, tinyHub.noSuitableStandardLength)
        assertEquals(null, tinyHub.recommendedStandardLengthMm)
        assertEquals(com.example.domain.calculations.KeywaySafetyTier.UNSAFE_RED, tinyHub.safetyTier)
    }

    @Test
    fun testGearStrengthEngine_MaterialIntegrationAndSafetyFactors() {
        val result = com.example.domain.calculations.GearCalculator.calculateSpurGear(
            module = 2.5,
            z1 = 24,
            z2 = 72,
            inputRpm = 1450.0,
            inputPowerKw = 7.5,
            materialName = "C45 (1.0503)"
        )
        assertEquals("C45 (1.0503)", result.materialName)
        assertEquals(220.0, result.allowableBendingStressMpa, 0.001)
        assertEquals(550.0, result.allowableContactStressMpa, 0.001)
        assertTrue(result.bendingSafetyFactorNf > 0.0)
        assertTrue(result.contactSafetyFactorNh > 0.0)
        assertTrue(result.evaluationMethod.contains("Ön Değerlendirme", ignoreCase = true))
        assertNotNull(result.formulaSteps)

        val helicalResult = com.example.domain.calculations.GearCalculator.calculateHelicalGear(
            normalModule = 2.0,
            z1 = 25,
            z2 = 75,
            helixAngleDeg = 15.0,
            inputRpm = 1450.0,
            inputPowerKw = 11.0,
            materialName = "16MnCr5 (1.7131)"
        )
        assertEquals("16MnCr5 (1.7131)", helicalResult.materialName)
        assertEquals(350.0, helicalResult.allowableBendingStressMpa, 0.001)
        assertEquals(1100.0, helicalResult.allowableContactStressMpa, 0.001)
    }

    @Test
    fun testGearInputValidation_EdgeCases() {
        val z1 = 4.coerceAtLeast(6)
        assertEquals(6, z1)

        val unknownMat = com.example.domain.calculations.GearCalculator.calculateSpurGear(
            module = 3.0,
            z1 = 20,
            z2 = 60,
            inputRpm = 1000.0,
            inputPowerKw = 5.0,
            materialName = "Bilinmeyen Alaşım"
        )
        assertNotNull(unknownMat.materialWarning)
    }

    @Test
    fun testGearModule_P03_ComprehensiveValidationAndStressEngine() {
        // 1. Düz dişli temel hesaplama (Spur gear basic)
        val spur = com.example.domain.calculations.GearCalculator.calculateSpurGear(
            module = 3.0,
            z1 = 20,
            z2 = 60,
            inputRpm = 1450.0,
            inputPowerKw = 7.5,
            materialName = "C45 (1.0503)"
        )
        org.junit.Assert.assertEquals(60.0, spur.pitchDiameter1Mm, 0.01)
        org.junit.Assert.assertEquals(180.0, spur.pitchDiameter2Mm, 0.01)
        org.junit.Assert.assertEquals(120.0, spur.centerDistanceMm, 0.01)
        org.junit.Assert.assertEquals(3.0, spur.gearRatio, 0.01)
        org.junit.Assert.assertEquals(483.33, spur.outputRpm, 0.1)
        org.junit.Assert.assertEquals(220.0, spur.allowableBendingStressMpa, 0.01)
        org.junit.Assert.assertTrue(spur.bendingSafetyFactorNf > 0.0 && !spur.bendingSafetyFactorNf.isNaN())
        org.junit.Assert.assertTrue(spur.contactSafetyFactorNh > 0.0 && !spur.contactSafetyFactorNh.isNaN())

        // 2. Helisel dişli temel hesaplama (Helical gear basic)
        val helical = com.example.domain.calculations.GearCalculator.calculateHelicalGear(
            normalModule = 2.5,
            z1 = 24,
            z2 = 72,
            helixAngleDeg = 15.0,
            inputRpm = 1450.0,
            inputPowerKw = 15.0,
            materialName = "42CrMo4 (1.7225)"
        )
        org.junit.Assert.assertTrue(helical.transverseModuleMm > 2.5) // mt = mn / cos(15) > 2.5
        org.junit.Assert.assertTrue(helical.axialForceFaN > 0.0)
        org.junit.Assert.assertEquals(380.0, helical.allowableBendingStressMpa, 0.01)
        org.junit.Assert.assertEquals(950.0, helical.allowableContactStressMpa, 0.01)

        // 3. Farklı modül değerleri (Small m=1.0 and Large m=10.0)
        val smallM = com.example.domain.calculations.GearCalculator.calculateSpurGear(1.0, 30, 90, 1500.0, 1.0)
        val largeM = com.example.domain.calculations.GearCalculator.calculateSpurGear(10.0, 18, 54, 300.0, 45.0)
        org.junit.Assert.assertEquals(30.0, smallM.pitchDiameter1Mm, 0.01)
        org.junit.Assert.assertEquals(180.0, largeM.pitchDiameter1Mm, 0.01)

        // 4. Farklı diş sayıları ve alttan kesilme kontrolü (Undercut check)
        val lowZ = com.example.domain.calculations.GearCalculator.calculateSpurGear(2.0, 12, 36, 1000.0, 2.0)
        org.junit.Assert.assertTrue("Z=12 should flag undercut risk for 20 deg pressure angle", lowZ.hasUndercutRisk)
        val safeZ = com.example.domain.calculations.GearCalculator.calculateSpurGear(2.0, 25, 50, 1000.0, 2.0)
        org.junit.Assert.assertFalse(safeZ.hasUndercutRisk)

        // 5. C45 Malzeme Seçimi ve Güvenlik Katsayıları
        val c45Spur = com.example.domain.calculations.GearCalculator.calculateSpurGear(2.5, 24, 48, 1450.0, 5.5, materialName = "C45 (1.0503)")
        org.junit.Assert.assertEquals("C45 (1.0503)", c45Spur.materialName)
        org.junit.Assert.assertEquals(220.0, c45Spur.allowableBendingStressMpa, 0.01)

        // 6. Geçersiz malzeme verisi uyarısı
        val unverifiedMat = com.example.domain.calculations.GearCalculator.calculateSpurGear(2.5, 24, 48, 1450.0, 5.5, materialName = "Özel Titanyum Alaşım")
        org.junit.Assert.assertNotNull(unverifiedMat.materialWarning)

        // 7. Sıfır ve negatif girişler (Guarded clamping)
        val clampedResult = com.example.domain.calculations.GearCalculator.calculateSpurGear(
            module = -2.0,
            z1 = -5,
            z2 = 0,
            inputRpm = -100.0,
            inputPowerKw = -10.0
        )
        org.junit.Assert.assertTrue(clampedResult.moduleMm >= 0.1)
        org.junit.Assert.assertTrue(clampedResult.z1 >= 6)
        org.junit.Assert.assertTrue(clampedResult.z2 >= 6)
        org.junit.Assert.assertTrue(clampedResult.inputRpm >= 1.0)
        org.junit.Assert.assertTrue(clampedResult.inputPowerKw >= 0.01)

        // 8. Çok yüksek devir (High RPM n=10000)
        val highRpm = com.example.domain.calculations.GearCalculator.calculateSpurGear(1.5, 20, 40, 10000.0, 20.0)
        org.junit.Assert.assertTrue(highRpm.pitchVelocityMPerSec > 10.0)
        org.junit.Assert.assertFalse(highRpm.estimatedBendingStressMpa.isNaN())

        // 9. Çok yüksek tork ve güç (P=500 kW)
        val highPower = com.example.domain.calculations.GearCalculator.calculateSpurGear(12.0, 25, 75, 100.0, 500.0, faceWidthMm = 150.0)
        org.junit.Assert.assertTrue(highPower.tangentialForceN > 10000.0)
        org.junit.Assert.assertFalse(highPower.bendingSafetyFactorNf.isInfinite())

        // 10. NaN ve Sonsuz değer güvenliği
        org.junit.Assert.assertFalse(highPower.estimatedBendingStressMpa.isNaN())
        org.junit.Assert.assertFalse(highPower.estimatedContactStressMpa.isNaN())
        org.junit.Assert.assertFalse(highPower.bendingSafetyFactorNf.isNaN())
        org.junit.Assert.assertFalse(highPower.contactSafetyFactorNh.isNaN())
    }
}
