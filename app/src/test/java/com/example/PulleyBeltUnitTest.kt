package com.example

import com.example.data.repository.BeltCatalogData
import com.example.data.repository.BeltCategory
import com.example.data.repository.DailyDutyHours
import com.example.data.repository.LoadShockLevel
import com.example.data.repository.SynchronousToothFamily
import com.example.domain.calculations.BeltDriveLayout
import com.example.domain.calculations.PulleyBeltCalculator
import com.example.domain.calculations.PulleyBeltUnitConverter
import com.example.domain.drawing.PulleyBeltDrawingGenerator
import com.example.domain.drawing.PulleyBeltDrawingParams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sqrt

class PulleyBeltUnitTest {

    // 1. Devir oranı testleri
    @Test
    fun testSpeedRatio_IdealAndWithBeltSlip_AndSynchronousNoSlip() {
        val ideal = PulleyBeltCalculator.calculateSpeedAndDiameter(
            driverDiameterMm = 140.0,
            drivenDiameterMm = 280.0,
            inputRpm = 1450.0,
            slipPercent = 0.0,
            isSynchronousBelt = false
        )
        assertTrue(ideal.isValid)
        assertEquals(2.0, ideal.transmissionRatio, 1e-4)
        assertEquals(725.0, ideal.idealOutputRpm, 1e-4)
        assertEquals(725.0, ideal.actualOutputRpm, 1e-4)
        assertEquals((PI * 140.0 * 1450.0) / 60_000.0, ideal.driverSpeedMps, 1e-4)

        val withSlip = PulleyBeltCalculator.calculateSpeedAndDiameter(
            driverDiameterMm = 140.0,
            drivenDiameterMm = 280.0,
            inputRpm = 1450.0,
            slipPercent = 2.0,
            isSynchronousBelt = false
        )
        assertTrue(withSlip.isValid)
        assertEquals(725.0, withSlip.idealOutputRpm, 1e-4)
        assertEquals(710.5, withSlip.actualOutputRpm, 1e-4)
        assertEquals(14.5, withSlip.slipRpmDifference, 1e-4)

        // Synchronous belts ignore slip physically
        val syncBelt = PulleyBeltCalculator.calculateSpeedAndDiameter(
            driverDiameterMm = 100.0,
            drivenDiameterMm = 250.0,
            inputRpm = 1500.0,
            slipPercent = 3.0,
            isSynchronousBelt = true
        )
        assertEquals(0.0, syncBelt.slipPercent, 1e-4)
        assertEquals(600.0, syncBelt.actualOutputRpm, 1e-4)
        assertTrue(syncBelt.warnings.isNotEmpty())
    }

    // 2. Kasnak çapı testleri
    @Test
    fun testPulleyDiameterSolver_AndInvalidDiameterValidation() {
        val d2 = PulleyBeltCalculator.solveDrivenDiameterMm(
            driverDiameterMm = 125.0,
            inputRpm = 1450.0,
            targetOutputRpm = 725.0,
            slipPercent = 0.0
        )
        assertNotNull(d2)
        assertEquals(250.0, d2!!, 1e-4)

        // With 2% slip, driven pulley must be 2% smaller to maintain target output speed
        val d2WithSlip = PulleyBeltCalculator.solveDrivenDiameterMm(
            driverDiameterMm = 125.0,
            inputRpm = 1450.0,
            targetOutputRpm = 725.0,
            slipPercent = 2.0
        )
        assertEquals(245.0, d2WithSlip!!, 1e-4)

        val invalidZero = PulleyBeltCalculator.calculateSpeedAndDiameter(
            driverDiameterMm = 0.0,
            drivenDiameterMm = 200.0,
            inputRpm = 1450.0
        )
        assertFalse(invalidZero.isValid)
        assertNotNull(invalidZero.errorMessage)
    }

    // 3. Açık kayış uzunluğu testleri
    @Test
    fun testOpenBeltLength_FormulaStandardSelectionAndCenterAdjustment() {
        val dBig = 280.0
        val dSmall = 140.0
        val cMm = 500.0
        val spa = BeltCatalogData.getProfileByCode("SPA")!!

        val res = PulleyBeltCalculator.calculateBeltLength(
            largeDiameterMm = dBig,
            smallDiameterMm = dSmall,
            centerDistanceMm = cMm,
            layout = BeltDriveLayout.OPEN,
            profile = spa
        )
        assertTrue(res.isValid)

        val expectedApprox = 2.0 * cMm + (PI * (dBig + dSmall)) / 2.0 + ((dBig - dSmall) * (dBig - dSmall)) / (4.0 * cMm)
        assertEquals(expectedApprox, res.approxLengthMm, 1e-4)
        assertNotNull(res.standardCommercialLengthMm)
        assertNotNull(res.adjustedCenterDistanceMm)
        assertTrue(spa.standardLengthsMm.contains(res.standardCommercialLengthMm))

        // Verify adjusted center distance reproduces the chosen standard commercial belt length!
        val checkStd = PulleyBeltCalculator.calculateBeltLength(
            largeDiameterMm = dBig,
            smallDiameterMm = dSmall,
            centerDistanceMm = res.adjustedCenterDistanceMm,
            layout = BeltDriveLayout.OPEN,
            profile = spa
        )
        assertEquals(res.standardCommercialLengthMm!!.toDouble(), checkStd.exactGeometricLengthMm, 0.05)
    }

    // 4. Çapraz kayış uzunluğu testleri
    @Test
    fun testCrossedBeltLength_ExactGeometryAndCollisionGuard() {
        val dBig = 300.0
        val dSmall = 150.0
        val cMm = 700.0
        val flat = BeltCatalogData.getProfileByCode("FLAT M20")!!

        val res = PulleyBeltCalculator.calculateBeltLength(
            largeDiameterMm = dBig,
            smallDiameterMm = dSmall,
            centerDistanceMm = cMm,
            layout = BeltDriveLayout.CROSSED,
            profile = flat
        )
        assertTrue(res.isValid)

        val alpha = asin((dBig + dSmall) / (2.0 * cMm))
        val expectedExact = 2.0 * cMm * cos(alpha) + ((dBig + dSmall) * (PI + 2.0 * alpha)) / 2.0
        assertEquals(expectedExact, res.exactGeometricLengthMm, 1e-4)
        assertTrue(res.smallPulleyWrapAngleDeg > 180.0)
        assertEquals(res.smallPulleyWrapAngleDeg, res.largePulleyWrapAngleDeg, 1e-4)

        // Collision when C <= (D+d)/2
        val collision = PulleyBeltCalculator.calculateBeltLength(
            largeDiameterMm = 300.0,
            smallDiameterMm = 200.0,
            centerDistanceMm = 240.0,
            layout = BeltDriveLayout.CROSSED
        )
        assertFalse(collision.isValid)
        assertNotNull(collision.errorMessage)
    }

    // 5. Güç, tork, gerginlik ve radyal kuvvet testleri
    @Test
    fun testPowerTorque_AndTensionsRadialForceCalculations() {
        val pt = PulleyBeltCalculator.calculatePowerAndTorque(
            motorPowerKw = 11.0,
            inputRpm = 1450.0,
            outputRpm = 725.0,
            serviceFactorKa = 1.25,
            efficiency = 0.96
        )
        assertTrue(pt.isValid)
        assertEquals(9550.0 * 11.0 / 1450.0, pt.inputTorqueNm, 1e-3)
        assertEquals(11.0 * 1.25, pt.designPowerKw, 1e-4)
        assertEquals(11.0 * 0.96, pt.outputPowerKw, 1e-4)
        assertEquals(9550.0 * (11.0 * 0.96) / 725.0, pt.outputTorqueNm, 1e-3)
        assertEquals(1.25, pt.serviceFactorKa, 1e-4)
        assertEquals(0.96, pt.estimatedEfficiency, 1e-4)

        val spa = BeltCatalogData.getProfileByCode("SPA")!!
        val tension = PulleyBeltCalculator.calculateTensionsAndForces(
            transmittedPowerKw = 11.0,
            beltSpeedMps = 10.63,
            wrapAngleDeg = 165.0,
            beltCountOrRibs = 2,
            profile = spa
        )
        assertTrue(tension.isValid)
        val expectedFu = (1000.0 * 11.0) / 10.63
        assertEquals(expectedFu, tension.peripheralForceN, 1e-2)
        assertEquals(expectedFu, tension.tightSideForceF1N - tension.slackSideForceF2N, 1e-2)
        // Resultant radial force magnitude Fr = sqrt(F1^2 + F2^2 - 2*F1*F2*cos(theta))
        val expectedFr = sqrt(
            tension.tightSideForceF1N * tension.tightSideForceF1N +
                tension.slackSideForceF2N * tension.slackSideForceF2N -
                2.0 * tension.tightSideForceF1N * tension.slackSideForceF2N * cos(Math.toRadians(165.0))
        )
        assertEquals(expectedFr, tension.shaftRadialLoadFrN, 1e-2)
    }

    // 6. Birim dönüşümü testleri
    @Test
    fun testUnitConversions_PowerLengthSpeedForceTorque() {
        assertEquals(13.5962, PulleyBeltUnitConverter.kwToMetricHp(10.0), 1e-3)
        assertEquals(10.0, PulleyBeltUnitConverter.metricHpToKw(13.596216), 1e-3)
        assertEquals(13.4102, PulleyBeltUnitConverter.kwToMechanicalHp(10.0), 1e-3)
        assertEquals(10.0, PulleyBeltUnitConverter.mechanicalHpToKw(13.41022), 1e-3)

        assertEquals(254.0, PulleyBeltUnitConverter.inchToMm(10.0), 1e-4)
        assertEquals(2.0, PulleyBeltUnitConverter.mmToInch(50.8), 1e-4)

        assertEquals(1968.504, PulleyBeltUnitConverter.mpsToFpm(10.0), 1e-2)
        assertEquals(10.0, PulleyBeltUnitConverter.fpmToMps(1968.50394), 1e-3)

        assertEquals(444.822, PulleyBeltUnitConverter.lbfToNewton(100.0), 1e-2)
        assertEquals(100.0, PulleyBeltUnitConverter.newtonToLbf(444.82216), 1e-2)

        assertEquals(135.5818, PulleyBeltUnitConverter.lbFtToNm(100.0), 1e-2)
        assertEquals(100.0, PulleyBeltUnitConverter.nmToLbFt(135.58179), 1e-2)
    }

    // 7. Kayış profili ve katalog doğrulama testleri
    @Test
    fun testBeltCatalogProfiles_Manufacturers_SelectionAndNoFabrication() {
        val codes = BeltCatalogData.profiles.map { it.code }.toSet()
        // Required V-belt profiles
        assertTrue(setOf("Z", "A", "B", "C", "SPZ", "SPA", "SPB", "SPC").all { it in codes })
        // Required Poly-V profiles
        assertTrue(setOf("PJ", "PK", "PL", "PM").all { it in codes })
        // Required Synchronous families: HTD, GT, Trapezoidal
        val syncFamilies = BeltCatalogData.profiles
            .filter { it.category == BeltCategory.SYNCHRONOUS }
            .mapNotNull { it.syncFamily }
            .toSet()
        assertEquals(
            setOf(SynchronousToothFamily.HTD, SynchronousToothFamily.GT, SynchronousToothFamily.TRAPEZOIDAL),
            syncFamilies
        )
        // Required Flat belt category
        assertTrue(BeltCatalogData.profiles.any { it.category == BeltCategory.FLAT })

        // All 5 required manufacturers present with update dates
        val manufacturerNames = BeltCatalogData.manufacturers.map { it.name }.toSet()
        assertEquals(setOf("Optibelt", "Gates", "Continental", "SKF", "Megadyne"), manufacturerNames)
        assertTrue(BeltCatalogData.manufacturers.all { it.catalogTitle.isNotBlank() && it.updateDate.isNotBlank() })
        assertTrue(BeltCatalogData.profiles.all { it.catalogDocument.isNotBlank() && it.updateDate.isNotBlank() })

        // Valid verified belt selection for 11 kW, 1450 -> 725 RPM, d1=140 mm, C=500 mm (SPA)
        val selection = PulleyBeltCalculator.selectBeltAndCount(
            motorPowerKw = 11.0,
            inputRpm = 1450.0,
            outputRpm = 725.0,
            smallPulleyDiaMm = 140.0,
            centerDistanceMm = 500.0,
            dailyHours = DailyDutyHours.MEDIUM_8_TO_16H,
            loadShock = LoadShockLevel.MODERATE,
            preferredCategory = BeltCategory.NARROW_V
        )
        assertTrue(selection.isValidInput)
        assertFalse(selection.isPreliminaryOnly)
        assertNotNull(selection.bestCandidate)
        assertTrue(selection.bestCandidate!!.isCatalogVerified)
        assertTrue((selection.bestCandidate!!.numericCountOrRibs ?: 0) >= 2)

        // Missing inputs must return preliminary mode and never fabricate a belt recommendation
        val missingSelection = PulleyBeltCalculator.selectBeltAndCount(
            motorPowerKw = 11.0,
            inputRpm = null,
            outputRpm = 725.0,
            smallPulleyDiaMm = null,
            centerDistanceMm = 500.0,
            dailyHours = DailyDutyHours.LIGHT_UP_TO_8H,
            loadShock = LoadShockLevel.UNIFORM
        )
        assertFalse(missingSelection.isValidInput)
        assertTrue(missingSelection.isPreliminaryOnly)
        assertNull(missingSelection.bestCandidate)
        assertTrue(missingSelection.missingOrInvalidInputs.size >= 2)

        // Out-of-catalog tiny diameter (10 mm for Narrow-V) must NEVER fabricate valid count
        val outOfCatalog = PulleyBeltCalculator.selectBeltAndCount(
            motorPowerKw = 5.5,
            inputRpm = 1450.0,
            outputRpm = 725.0,
            smallPulleyDiaMm = 10.0,
            centerDistanceMm = 400.0,
            dailyHours = DailyDutyHours.LIGHT_UP_TO_8H,
            loadShock = LoadShockLevel.UNIFORM,
            preferredCategory = BeltCategory.NARROW_V
        )
        assertTrue(outOfCatalog.isPreliminaryOnly)
        assertNull(outOfCatalog.bestCandidate)

        // Verify 3D assembly mesh builds all 4 parts cleanly without empty triangles
        val spa = BeltCatalogData.getProfileByCode("SPA")!!
        val meshParts = PulleyBeltDrawingGenerator.buildPulleyBelt3DParts(
            PulleyBeltDrawingParams(
                driverDiameterMm = 140.0,
                drivenDiameterMm = 280.0,
                centerDistanceMm = 500.0,
                theoreticalLengthMm = 1669.0,
                standardLengthMm = 1700,
                layout = BeltDriveLayout.OPEN,
                profile = spa,
                beltCountOrRibs = 3,
                beltWidthMm = 38.1,
                inputRpm = 1450.0,
                outputRpm = 725.0,
                peripheralSpeedMps = 10.63,
                wrapAngleDeg = 164.0
            )
        )
        assertEquals(4, meshParts.size)
        assertTrue(meshParts.all { it.triangles.isNotEmpty() })
    }
}
