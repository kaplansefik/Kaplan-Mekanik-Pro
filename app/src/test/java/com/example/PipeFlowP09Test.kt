package com.example

import com.example.domain.calculations.FlowRegime
import com.example.domain.calculations.PipeFlowCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

class PipeFlowP09Test {

    private fun colebrookReference(re: Double, relRoughness: Double): Double {
        // Iterative Colebrook-White solver: 1/sqrt(f) = -2*log10((eps/d)/3.7 + 2.51/(Re*sqrt(f)))
        var f = 0.02
        repeat(40) {
            val invSqrt = -2.0 * log10((relRoughness / 3.7) + (2.51 / (re * sqrt(f))))
            f = 1.0 / (invSqrt * invSqrt)
        }
        return f
    }

    @Test
    fun `laminar flow verifies area velocity reynolds 64_over_Re and losses`() {
        // d = 25 mm -> A = pi*(0.025)^2/4 = 4.9087385e-4 m2
        // Q = 0.36 m3/h = 0.0001 m3/s -> v = 0.203718 m/s
        // nu = 46 cSt = 4.6e-5 m2/s -> Re = 0.203718 * 0.025 / 4.6e-5 = 110.716
        val res = PipeFlowCalculator.calculatePipeLoss(
            innerDiameterMm = 25.0,
            lengthMeters = 40.0,
            flowRateM3PerHour = 0.36,
            fluidDensityKgM3 = 870.0,
            kinematicViscosityCSt = 46.0,
            roughnessMm = 0.045,
            pumpEfficiencyPercent = 80.0
        )

        assertTrue(res.isValid)
        assertEquals(FlowRegime.LAMINAR, res.flowRegime)

        val dM = 0.025
        val expectedArea = PI * dM * dM / 4.0
        val expectedQ = 0.36 / 3600.0
        val expectedV = expectedQ / expectedArea
        val expectedRe = expectedV * dM / (46.0 * 1e-6)
        val expectedF = 64.0 / expectedRe
        val expectedDynP = 0.5 * 870.0 * expectedV * expectedV
        val g = 9.80665
        val expectedHf = expectedF * (40.0 / dM) * (expectedV * expectedV / (2.0 * g))
        val expectedBar = 870.0 * g * expectedHf / 100_000.0
        val expectedHydKw = (expectedBar * 100_000.0 * expectedQ) / 1000.0
        val expectedPumpKw = expectedHydKw / 0.80

        assertEquals(expectedArea, res.flowAreaM2, 1e-9)
        assertEquals(expectedV, res.flowVelocityMPerSec, 1e-6)
        assertEquals(expectedRe, res.reynoldsNumber, 1e-4)
        assertEquals(expectedF, res.frictionFactor, 1e-6)
        assertEquals(expectedDynP, res.dynamicPressurePa, 1e-5)
        assertEquals(expectedHf, res.majorLossMeters, 1e-5)
        assertEquals(expectedBar, res.totalLossBar, 1e-7)
        assertEquals(expectedHydKw, res.requiredHydraulicPowerKw, 1e-7)
        assertEquals(expectedPumpKw, res.requiredPumpPowerKw, 1e-7)
    }

    @Test
    fun `transition zone 2300 to 4000 returns TRANSITION with warning and bounded friction factor`() {
        // Choose d = 20 mm, nu = 1.0 cSt, target Re ~ 3000 -> v = 3000 * 1e-6 / 0.02 = 0.15 m/s
        // A = pi * 0.02^2 / 4 = 3.14159e-4 -> Q = 0.15 * 3.14159e-4 * 3600 = 0.169646 m3/h
        val res = PipeFlowCalculator.calculatePipeLoss(
            innerDiameterMm = 20.0,
            lengthMeters = 15.0,
            flowRateM3PerHour = 0.169646,
            kinematicViscosityCSt = 1.0,
            roughnessMm = 0.045
        )

        assertTrue(res.isValid)
        assertTrue(res.reynoldsNumber in 2300.0..4000.0)
        assertEquals(FlowRegime.TRANSITION, res.flowRegime)
        assertTrue("Transition warning must be attached", res.warnings.any { it.contains("geçiş", ignoreCase = true) })

        val fLamBoundary = 64.0 / 2300.0
        val term4000 = (0.045 / (3.7 * 20.0)).pow(1.11) + (6.9 / 4000.0)
        val fTurbBoundary = (1.0 / (-1.8 * log10(term4000))).pow(2)
        val low = minOf(fLamBoundary, fTurbBoundary)
        val high = maxOf(fLamBoundary, fTurbBoundary)
        assertTrue("Transition f must lie between laminar and turbulent bounds", res.frictionFactor in low..high)
    }

    @Test
    fun `turbulent flow Haaland matches Colebrook reference and computes minor and filter losses`() {
        val res = PipeFlowCalculator.calculatePipeLoss(
            innerDiameterMm = 80.0,
            lengthMeters = 120.0,
            flowRateM3PerHour = 36.0, // 0.01 m3/s
            fluidDensityKgM3 = 1000.0,
            kinematicViscosityCSt = 1.0,
            roughnessMm = 0.045,
            elbow90Count = 4, // 3.00
            elbow45Count = 2, // 0.80
            ballValveCount = 1, // 0.10
            gateValveCount = 2, // 0.40
            checkValveCount = 1, // 2.00
            filterLossBar = 0.25,
            pumpEfficiencyPercent = 75.0,
            staticHeadMeters = 10.0
        )

        assertTrue(res.isValid)
        assertEquals(FlowRegime.TURBULENT, res.flowRegime)

        val colebrookF = colebrookReference(res.reynoldsNumber, res.relativeRoughness)
        val relError = abs(res.frictionFactor - colebrookF) / colebrookF
        assertTrue("Haaland should agree with Colebrook within 2%", relError < 0.02)

        assertEquals(6.30, res.totalLocalLossCoeffK, 1e-6)
        val g = 9.80665
        val expectedFilterM = 0.25 * 100_000.0 / (1000.0 * g)
        assertEquals(expectedFilterM, res.filterLossMeters, 1e-4)
        assertEquals(res.majorLossMeters + res.minorLossMeters + res.filterLossMeters, res.totalLossMeters, 1e-6)
        assertEquals(res.totalLossMeters + 10.0, res.requiredPumpHeadMeters, 1e-6)
        assertEquals(res.totalLossBar * 100.0, res.totalLossKpa, 1e-6)
        assertEquals(res.requiredHydraulicPowerKw / 0.75, res.requiredPumpPowerKw, 1e-6)
    }

    @Test
    fun `invalid inputs zero negative NaN and Infinity are strictly rejected without fallback values`() {
        val cases = listOf(
            PipeFlowCalculator.calculatePipeLoss(0.0, 50.0, 10.0),
            PipeFlowCalculator.calculatePipeLoss(-25.0, 50.0, 10.0),
            PipeFlowCalculator.calculatePipeLoss(50.0, -5.0, 10.0),
            PipeFlowCalculator.calculatePipeLoss(50.0, 50.0, 0.0),
            PipeFlowCalculator.calculatePipeLoss(50.0, 50.0, -10.0),
            PipeFlowCalculator.calculatePipeLoss(50.0, 50.0, 10.0, fluidDensityKgM3 = 0.0),
            PipeFlowCalculator.calculatePipeLoss(50.0, 50.0, 10.0, fluidDensityKgM3 = -1000.0),
            PipeFlowCalculator.calculatePipeLoss(50.0, 50.0, 10.0, kinematicViscosityCSt = 0.0),
            PipeFlowCalculator.calculatePipeLoss(50.0, 50.0, 10.0, kinematicViscosityCSt = -1.0),
            PipeFlowCalculator.calculatePipeLoss(50.0, 50.0, 10.0, roughnessMm = -0.01),
            PipeFlowCalculator.calculatePipeLoss(50.0, 50.0, 10.0, elbow90Count = -1),
            PipeFlowCalculator.calculatePipeLoss(50.0, 50.0, 10.0, filterLossBar = -0.5),
            PipeFlowCalculator.calculatePipeLoss(50.0, 50.0, 10.0, pumpEfficiencyPercent = 0.0),
            PipeFlowCalculator.calculatePipeLoss(50.0, 50.0, 10.0, pumpEfficiencyPercent = 105.0),
            PipeFlowCalculator.calculatePipeLoss(Double.NaN, 50.0, 10.0),
            PipeFlowCalculator.calculatePipeLoss(50.0, 50.0, Double.POSITIVE_INFINITY)
        )

        cases.forEachIndexed { idx, result ->
            assertFalse("Case #$idx must be invalid", result.isValid)
            assertTrue("Case #$idx must provide validationErrors", result.validationErrors.isNotEmpty())
            assertEquals("Case #$idx must zero totalLossBar", 0.0, result.totalLossBar, 0.0)
            assertEquals("Case #$idx must zero flowVelocityMPerSec", 0.0, result.flowVelocityMPerSec, 0.0)
        }
    }
}
