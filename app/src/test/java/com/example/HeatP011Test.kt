package com.example

import com.example.domain.calculations.ConvectionRegime
import com.example.domain.calculations.HeatCalculator
import com.example.domain.calculations.HeatEnergyUnit
import com.example.domain.calculations.HeatPhaseChangeType
import com.example.domain.calculations.HeatPowerUnit
import com.example.domain.calculations.ParallelPathInput
import com.example.domain.calculations.TemperatureUnit
import com.example.domain.calculations.WallLayerInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.pow

class HeatP011Test {

    private val sigmaRef = 5.670374419e-8

    @Test
    fun `01 sensible heat and thermal power match independent reference`() {
        val m = 250.0
        val c = 4186.0
        val dt = 65.0
        val t = 1800.0
        val lossPct = 10.0

        val res = HeatCalculator.calculateHeatEnergy(
            massKg = m,
            specificHeatJPerKgK = c,
            deltaTCelsius = dt,
            durationSeconds = t,
            ambientLossPercent = lossPct
        )
        assertTrue(res.isValid)
        val expectedJ = m * c * dt // 68,022,500 J
        val expectedKj = expectedJ / 1000.0
        val expectedKcal = expectedJ / 4186.8
        val expectedKwh = expectedJ / 3_600_000.0
        val expectedPowerKw = (expectedJ / t) / 1000.0
        val expectedReqKw = expectedPowerKw / 0.90

        assertEquals(expectedJ, res.heatEnergyJoules, 1e-3)
        assertEquals(expectedKj, res.heatEnergyKiloJoules, 1e-6)
        assertEquals(expectedKcal, res.heatEnergyKcal, 1e-4)
        assertEquals(expectedKwh, res.heatEnergyKwh, 1e-6)
        assertEquals(expectedPowerKw, res.heatingPowerKw, 1e-6)
        assertEquals(expectedReqKw, res.requiredPowerWithLossKw, 1e-6)
    }

    @Test
    fun `02 latent heat melting and vaporization combine accurately with sensible heat`() {
        // 5 kg buz 0 C -> erime (333.5 kJ/kg) + 100 C isitma (4186 J/kgK * 100)
        val melt = HeatCalculator.calculateHeatEnergy(
            massKg = 5.0,
            specificHeatJPerKgK = 4186.0,
            deltaTCelsius = 100.0,
            durationSeconds = 3600.0,
            latentHeatKjPerKg = 333.5,
            phaseChangeType = HeatPhaseChangeType.MELTING,
            phaseChangeFraction = 1.0
        )
        assertTrue(melt.isValid)
        val expectedSensibleJ = 5.0 * 4186.0 * 100.0
        val expectedLatentJ = 5.0 * 333.5 * 1000.0
        assertEquals(expectedSensibleJ, melt.sensibleHeatJoules, 1e-3)
        assertEquals(expectedLatentJ, melt.latentHeatJoules, 1e-3)
        assertEquals(expectedSensibleJ + expectedLatentJ, melt.heatEnergyJoules, 1e-3)
        assertEquals((expectedSensibleJ + expectedLatentJ) / 3_600_000.0, melt.heatEnergyKwh, 1e-6)

        // Kismi buharlasma (%50) + sogutma/yogusma isareti
        val vap = HeatCalculator.calculateHeatEnergy(
            massKg = 2.0,
            specificHeatJPerKgK = 4186.0,
            deltaTCelsius = 0.0,
            durationSeconds = 1000.0,
            latentHeatKjPerKg = 2257.0,
            phaseChangeType = HeatPhaseChangeType.VAPORIZATION,
            phaseChangeFraction = 0.5
        )
        assertTrue(vap.isValid)
        assertEquals(2257.0 * 1000.0, vap.heatEnergyJoules, 1e-3)
        assertEquals(2.257, vap.heatingPowerKw, 1e-6)

        val cond = HeatCalculator.calculateHeatEnergy(
            massKg = 2.0,
            specificHeatJPerKgK = 4186.0,
            deltaTCelsius = 0.0,
            durationSeconds = 1000.0,
            latentHeatKjPerKg = 2257.0,
            phaseChangeType = HeatPhaseChangeType.CONDENSATION,
            phaseChangeFraction = 1.0
        )
        assertTrue(cond.isCooling)
        assertEquals(-2.0 * 2257.0 * 1000.0, cond.heatEnergyJoules, 1e-3)
    }

    @Test
    fun `03 fourier conduction single layer matches independent reference`() {
        val k = 50.0
        val a = 2.5
        val l = 0.025
        val dt = 120.0
        val res = HeatCalculator.calculateConduction(k, a, l, dt)
        assertTrue(res.isValid)

        val rRef = l / (k * a) // 0.0002 K/W
        val qRef = (k * a * dt) / l // 600,000 W = 600 kW
        assertEquals(rRef, res.thermalResistanceKPerW, 1e-9)
        assertEquals(l / k, res.unitThermalResistanceM2KPerW, 1e-9)
        assertEquals(k / l, res.overallUValueWPerM2K, 1e-6)
        assertEquals(qRef, res.heatRateWatts, 1e-3)
        assertEquals(qRef / 1000.0, res.heatRateKiloWatts, 1e-6)
        assertEquals(qRef / a, res.heatFluxWPerM2, 1e-3)
    }

    @Test
    fun `04 multi layer series wall and parallel thermal resistance match reference`() {
        val layers = listOf(
            WallLayerInput("Tugla", thermalConductivityWPerMK = 0.72, thicknessMeters = 0.20),
            WallLayerInput("Tas Yunu", thermalConductivityWPerMK = 0.04, thicknessMeters = 0.08)
        )
        val area = 10.0
        val tIn = 22.0
        val tOut = -8.0
        val hIn = 8.0
        val hOut = 23.0

        val ml = HeatCalculator.calculateMultiLayerWall(layers, area, tIn, tOut, hIn, hOut)
        assertTrue(ml.isValid)
        val rInRef = 1.0 / (hIn * area)
        val r1Ref = 0.20 / (0.72 * area)
        val r2Ref = 0.08 / (0.04 * area)
        val rOutRef = 1.0 / (hOut * area)
        val rTotalRef = rInRef + r1Ref + r2Ref + rOutRef
        val qRef = (tIn - tOut) / rTotalRef

        assertEquals(r1Ref + r2Ref, ml.totalConductionResistanceKPerW, 1e-9)
        assertEquals(rTotalRef, ml.totalThermalResistanceKPerW, 1e-9)
        assertEquals(1.0 / (rTotalRef * area), ml.overallUValueWPerM2K, 1e-6)
        assertEquals(qRef, ml.heatRateWatts, 1e-4)
        // Interface temperature drop check
        assertEquals(tIn - qRef * rInRef, ml.layerBreakdowns[0].hotSideTempCelsius, 1e-4)
        assertEquals(tOut + qRef * rOutRef, ml.layerBreakdowns[1].coldSideTempCelsius, 1e-4)

        // Parallel resistance test: 9 m2 insulation (L=0.1, k=0.04) + 1 m2 steel stud (L=0.1, k=50)
        val par = HeatCalculator.calculateParallelThermalResistance(
            paths = listOf(
                ParallelPathInput("Yalitim", 0.04, 0.10, 9.0),
                ParallelPathInput("Karkas", 50.0, 0.10, 1.0)
            ),
            deltaTCelsius = 30.0
        )
        assertTrue(par.isValid)
        val c1 = 0.04 * 9.0 / 0.10 // 3.6 W/K
        val c2 = 50.0 * 1.0 / 0.10 // 500.0 W/K
        val rEqRef = 1.0 / (c1 + c2)
        assertEquals(rEqRef, par.equivalentResistanceKPerW, 1e-9)
        assertEquals(30.0 / rEqRef, par.totalHeatRateWatts, 1e-4)
    }

    @Test
    fun `05 newton convection and regime warnings match reference`() {
        val nat = HeatCalculator.calculateConvection(12.0, 3.0, 45.0, ConvectionRegime.NATURAL)
        assertTrue(nat.isValid)
        assertEquals(12.0 * 3.0 * 45.0, nat.heatRateWatts, 1e-6)
        assertEquals(1.0 / (12.0 * 3.0), nat.thermalResistanceKPerW, 1e-9)

        // Forced regime with tiny h triggers engineering warning
        val lowForced = HeatCalculator.calculateConvection(4.0, 2.0, 20.0, ConvectionRegime.FORCED)
        assertTrue(lowForced.isValid)
        assertTrue(lowForced.warnings.any { it.contains("Zorlanmış taşınım") })
    }

    @Test
    fun `06 stefan boltzmann radiation uses Kelvin and matches independent reference`() {
        val eps = 0.85
        val area = 2.0
        val tsC = 227.0 // 500.15 K
        val tSurrC = 27.0 // 300.15 K

        val rad = HeatCalculator.calculateRadiation(eps, area, tsC, tSurrC, TemperatureUnit.CELSIUS)
        assertTrue(rad.isValid)
        val tsK = tsC + 273.15
        val tSurrK = tSurrC + 273.15
        val qRef = eps * sigmaRef * area * (tsK.pow(4) - tSurrK.pow(4))
        val hRadRef = eps * sigmaRef * (tsK + tSurrK) * (tsK * tsK + tSurrK * tSurrK)

        assertEquals(tsK, rad.surfaceTempKelvin, 1e-6)
        assertEquals(tSurrK, rad.surroundingsTempKelvin, 1e-6)
        assertEquals(qRef, rad.heatRateWatts, 1e-4)
        assertEquals(hRadRef, rad.linearizedCoeffWPerM2K, 1e-6)
        assertNotNull(rad.radiationResistanceKPerW)
        assertEquals(1.0 / (hRadRef * area), rad.radiationResistanceKPerW!!, 1e-8)

        // Same physics using Fahrenheit input
        val radF = HeatCalculator.calculateRadiation(
            eps, area,
            tsC * 9.0 / 5.0 + 32.0,
            tSurrC * 9.0 / 5.0 + 32.0,
            TemperatureUnit.FAHRENHEIT
        )
        assertTrue(radF.isValid)
        assertEquals(qRef, radF.heatRateWatts, 1e-3)
    }

    @Test
    fun `07 combined heat loss thermal resistance and insulation thickness solver are self-consistent`() {
        val targetW = 400.0
        val res = HeatCalculator.calculateTotalHeatLossAndInsulation(
            innerTempValue = 200.0,
            outerAmbientTempValue = 20.0,
            tempUnit = TemperatureUnit.CELSIUS,
            areaM2 = 4.0,
            wallLayers = listOf(WallLayerInput("Celik", 50.0, 0.008)),
            innerConvectionH = 20.0,
            outerConvectionH = 15.0,
            includeRadiation = true,
            outerEmissivity = 0.85,
            insulationConductivityWPerMK = 0.040,
            targetMaxHeatLossWatts = targetW,
            systemEfficiencyPercent = 90.0
        )
        assertTrue(res.isValid)
        assertTrue(res.totalHeatLossWatts > targetW)
        assertNotNull(res.requiredInsulationThicknessMeters)
        assertTrue((res.requiredInsulationThicknessMm ?: 0.0) > 10.0)
        // Verify heat balance with outer surface temperature: qTotal == qOuterConv + qOuterRad
        assertEquals(res.totalHeatLossWatts, res.outerConvectionHeatRateWatts + res.outerRadiationHeatRateWatts, 1e-3)
        // Verify solved insulation achieves target heat loss
        assertEquals(targetW, res.heatLossWithRequiredInsulationWatts!!, 0.5)
        assertEquals(res.totalHeatLossKiloWatts / 0.90, res.requiredHeatingOrCoolingPowerKw, 1e-5)

        // Verify insulation comparisons strictly reduce heat loss as thickness grows (25 < 50 < 100 mm)
        assertEquals(3, res.insulationComparisons.size)
        assertTrue(res.insulationComparisons[0].heatLossWatts > res.insulationComparisons[1].heatLossWatts)
        assertTrue(res.insulationComparisons[1].heatLossWatts > res.insulationComparisons[2].heatLossWatts)

        // Without radiation linear closed-form exact verification
        val linear = HeatCalculator.calculateTotalHeatLossAndInsulation(
            innerTempValue = 120.0,
            outerAmbientTempValue = 20.0,
            tempUnit = TemperatureUnit.CELSIUS,
            areaM2 = 2.0,
            wallLayers = listOf(WallLayerInput("Duvar", 1.0, 0.10)),
            innerConvectionH = 10.0,
            outerConvectionH = 20.0,
            includeRadiation = false,
            insulationConductivityWPerMK = 0.04,
            targetMaxHeatLossWatts = 200.0
        )
        assertTrue(linear.isValid)
        val rBase = 1.0 / (10.0 * 2.0) + 0.10 / (1.0 * 2.0) + 1.0 / (20.0 * 2.0) // 0.05 + 0.05 + 0.025 = 0.125 K/W
        val qBaseRef = 100.0 / rBase // 800 W
        val rReq = 100.0 / 200.0 // 0.50 K/W
        val insThickRef = 0.04 * 2.0 * (rReq - rBase) // 0.08 * 0.375 = 0.03 m = 30 mm
        assertEquals(rBase, linear.totalThermalResistanceKPerW, 1e-8)
        assertEquals(qBaseRef, linear.totalHeatLossWatts, 1e-4)
        assertEquals(insThickRef, linear.requiredInsulationThicknessMeters!!, 1e-6)
        assertEquals(30.0, linear.requiredInsulationThicknessMm!!, 1e-4)
    }

    @Test
    fun `08 temperature and energy power unit conversions are accurate`() {
        val cZero = HeatCalculator.convertTemperature(0.0, TemperatureUnit.CELSIUS)
        assertTrue(cZero.isValid)
        assertEquals(273.15, cZero.kelvin, 1e-6)
        assertEquals(32.0, cZero.fahrenheit, 1e-6)

        val fBoil = HeatCalculator.convertTemperature(212.0, TemperatureUnit.FAHRENHEIT)
        assertTrue(fBoil.isValid)
        assertEquals(100.0, fBoil.celsius, 1e-6)
        assertEquals(373.15, fBoil.kelvin, 1e-6)

        val fEqC = HeatCalculator.convertTemperature(-40.0, TemperatureUnit.FAHRENHEIT)
        assertTrue(fEqC.isValid)
        assertEquals(-40.0, fEqC.celsius, 1e-6)

        val absZeroF = HeatCalculator.convertTemperature(-459.67, TemperatureUnit.FAHRENHEIT)
        assertTrue(absZeroF.isValid)
        assertEquals(0.0, absZeroF.kelvin, 1e-6)

        // J -> kJ -> kWh -> kcal
        val jToKwh = HeatCalculator.convertEnergy(3_600_000.0, HeatEnergyUnit.J, HeatEnergyUnit.KWH)
        assertTrue(jToKwh.isValid)
        assertEquals(1.0, jToKwh.outputValue, 1e-9)

        val kwhToKj = HeatCalculator.convertEnergy(2.5, HeatEnergyUnit.KWH, HeatEnergyUnit.KJ)
        assertEquals(9000.0, kwhToKj.outputValue, 1e-6)

        val kcalToJ = HeatCalculator.convertEnergy(1.0, HeatEnergyUnit.KCAL, HeatEnergyUnit.J)
        assertEquals(4186.8, kcalToJ.outputValue, 1e-6)

        val kwToKcalH = HeatCalculator.convertPower(1.0, HeatPowerUnit.KW, HeatPowerUnit.KCAL_PER_H)
        assertTrue(kwToKcalH.isValid)
        assertEquals(1000.0 * 3600.0 / 4186.8, kwToKcalH.outputValue, 1e-4)
    }

    @Test
    fun `09 thermal equilibrium and thermal expansion match reference`() {
        val eq = HeatCalculator.calculateThermalEquilibrium(
            mass1Kg = 10.0,
            specificHeat1JPerKgK = 4186.0,
            temp1Celsius = 90.0,
            mass2Kg = 20.0,
            specificHeat2JPerKgK = 4186.0,
            temp2Celsius = 30.0
        )
        assertTrue(eq.isValid)
        assertEquals(50.0, eq.equilibriumTempCelsius, 1e-6)
        assertEquals(323.15, eq.equilibriumTempKelvin, 1e-6)

        val exp = HeatCalculator.calculateThermalExpansion(10.0, 12.0, 50.0)
        assertTrue(exp.isValid)
        assertEquals(6.0, exp.deltaLengthMm, 1e-6) // 12e-6 * 10 * 50 * 1000 = 6.0 mm
        assertEquals(10.006, exp.finalLengthMeters, 1e-7)
    }

    @Test
    fun `10 zero negative below-absolute-zero NaN and Infinity inputs are strictly rejected`() {
        // Zero and negative physical dimensions/properties
        assertFalse(HeatCalculator.calculateHeatEnergy(0.0, 4186.0, 10.0).isValid)
        assertFalse(HeatCalculator.calculateHeatEnergy(-5.0, 4186.0, 10.0).isValid)
        assertFalse(HeatCalculator.calculateHeatEnergy(5.0, 0.0, 10.0).isValid)
        assertFalse(HeatCalculator.calculateHeatEnergy(5.0, 4186.0, 10.0, durationSeconds = 0.0).isValid)

        assertFalse(HeatCalculator.calculateConduction(0.0, 1.0, 0.1, 10.0).isValid)
        assertFalse(HeatCalculator.calculateConduction(50.0, -1.0, 0.1, 10.0).isValid)
        assertFalse(HeatCalculator.calculateConduction(50.0, 1.0, 0.0, 10.0).isValid)

        assertFalse(HeatCalculator.calculateConvection(0.0, 1.0, 10.0).isValid)
        assertFalse(HeatCalculator.calculateConvection(10.0, 0.0, 10.0).isValid)

        assertFalse(HeatCalculator.calculateThermalExpansion(0.0, 12.0, 50.0).isValid)
        assertFalse(HeatCalculator.calculateThermalExpansion(1.0, -12.0, 50.0).isValid)

        assertFalse(HeatCalculator.calculateRadiation(0.0, 1.0, 100.0, 20.0).isValid)
        assertFalse(HeatCalculator.calculateRadiation(1.05, 1.0, 100.0, 20.0).isValid)

        // Absolute zero checks
        assertFalse(HeatCalculator.convertTemperature(-273.16, TemperatureUnit.CELSIUS).isValid)
        assertFalse(HeatCalculator.convertTemperature(-0.01, TemperatureUnit.KELVIN).isValid)
        assertFalse(HeatCalculator.convertTemperature(-459.68, TemperatureUnit.FAHRENHEIT).isValid)
        assertFalse(HeatCalculator.calculateRadiation(0.8, 1.0, -280.0, 20.0, TemperatureUnit.CELSIUS).isValid)
        assertFalse(
            HeatCalculator.calculateTotalHeatLossAndInsulation(
                innerTempValue = -1.0,
                outerAmbientTempValue = 300.0,
                tempUnit = TemperatureUnit.KELVIN,
                areaM2 = 1.0,
                wallLayers = listOf(WallLayerInput("Duvar", 1.0, 0.1))
            ).isValid
        )

        // NaN & Infinity checks across all engines
        assertFalse(HeatCalculator.calculateHeatEnergy(Double.NaN, 4186.0, 20.0).isValid)
        assertFalse(HeatCalculator.calculateHeatEnergy(10.0, Double.POSITIVE_INFINITY, 20.0).isValid)
        assertFalse(HeatCalculator.calculateConduction(Double.NaN, 1.0, 0.1, 10.0).isValid)
        assertFalse(HeatCalculator.calculateConduction(50.0, 1.0, 0.1, Double.NEGATIVE_INFINITY).isValid)
        assertFalse(HeatCalculator.calculateConvection(Double.POSITIVE_INFINITY, 1.0, 10.0).isValid)
        assertFalse(HeatCalculator.calculateRadiation(0.8, 1.0, Double.NaN, 300.0, TemperatureUnit.KELVIN).isValid)
        assertFalse(HeatCalculator.calculateThermalExpansion(1.0, 12.0, Double.POSITIVE_INFINITY).isValid)
        assertFalse(HeatCalculator.convertTemperature(Double.NaN, TemperatureUnit.CELSIUS).isValid)
        assertFalse(HeatCalculator.convertEnergy(Double.POSITIVE_INFINITY, HeatEnergyUnit.J, HeatEnergyUnit.KJ).isValid)
    }

    @Test
    fun `11 extreme high temperature and energy values remain finite accurate and issue warnings`() {
        val radExtreme = HeatCalculator.calculateRadiation(
            emissivity = 0.9,
            areaM2 = 5.0,
            surfaceTempValue = 2000.0,
            surroundingsTempValue = 300.0,
            tempUnit = TemperatureUnit.KELVIN
        )
        assertTrue(radExtreme.isValid)
        assertTrue(radExtreme.heatRateWatts.isFinite())
        val expectedExtremeW = 0.9 * sigmaRef * 5.0 * (2000.0.pow(4) - 300.0.pow(4))
        assertTrue(abs(radExtreme.heatRateWatts - expectedExtremeW) / expectedExtremeW < 1e-9)
        assertTrue(radExtreme.warnings.any { it.contains("1500 K") })

        val highEnergy = HeatCalculator.calculateHeatEnergy(
            massKg = 100_000.0,
            specificHeatJPerKgK = 4186.0,
            deltaTCelsius = 800.0,
            durationSeconds = 3600.0
        )
        assertTrue(highEnergy.isValid)
        assertTrue(highEnergy.heatEnergyJoules.isFinite())
        assertEquals(100_000.0 * 4186.0 * 800.0, highEnergy.heatEnergyJoules, 1.0)
        assertTrue(highEnergy.warnings.any { it.contains("500 K") })
    }
}
