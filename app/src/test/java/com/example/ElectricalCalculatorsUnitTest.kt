package com.example

import com.example.data.membership.FreeAccessRegistry
import com.example.data.repository.FavoriteKeyBuilder
import com.example.domain.electrical.CableInstallationMethod
import com.example.domain.electrical.ConductorMaterial
import com.example.domain.electrical.ElectricalCalculatorsCore
import com.example.domain.electrical.ElectricalCalculatorsPowerProtection
import com.example.domain.electrical.ElectricalPhaseSystem
import com.example.domain.electrical.FundamentalsSolveMode
import com.example.domain.electrical.Iec60364ReferenceTables
import com.example.domain.electrical.InsulationType
import com.example.domain.electrical.ProtectionDeviceType
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringUnitSystem
import com.example.domain.platform.ModuleAvailabilityStatus
import com.example.domain.platform.PlatformModuleRegistry
import com.example.domain.platform.PlatformPhase
import com.example.ui.screens.electrical.ElectricalToolRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

/**
 * Saf JVM birim testleri: P2 Elektrik ve Elektronik Mühendisliği altındaki tüm 10 hesaplama aracını
 * normal değerler, sınır değerleri, geçersiz/eksik girdiler ve birim dönüşümleriyle doğrular.
 */
class ElectricalCalculatorsUnitTest {

    // 1. Elektriksel Temel Hesaplamalar (Ohm Kanunu, V, I, R, P, E)
    @Test
    fun fundamentals_normalBoundaryAndInvalidInputs() {
        val vr = ElectricalCalculatorsCore.calculateFundamentals(
            mode = FundamentalsSolveMode.GIVEN_V_AND_R,
            voltageVolts = 230.0,
            resistanceOhms = 23.0,
            durationHours = 4.0,
            powerFactorCosPhi = 1.0
        )
        assertTrue(vr.isValid)
        assertEquals(10.0, vr.results.first { it.key == "I" }.numericValue!!, 1e-4)
        assertEquals(2300.0, vr.results.first { it.key == "P_w" }.numericValue!!, 1e-4)
        assertEquals(9.2, vr.results.first { it.key == "E_kwh" }.numericValue!!, 1e-4)
        assertEquals(33.12, vr.results.first { it.key == "E_mj" }.numericValue!!, 1e-3)

        // Sınır: durationHours = 0
        val pvZero = ElectricalCalculatorsCore.calculateFundamentals(
            mode = FundamentalsSolveMode.GIVEN_P_AND_V,
            powerWatts = 1150.0,
            voltageVolts = 230.0,
            durationHours = 0.0,
            powerFactorCosPhi = 1.0
        )
        assertTrue(pvZero.isValid)
        assertEquals(5.0, pvZero.results.first { it.key == "I" }.numericValue!!, 1e-4)
        assertEquals(46.0, pvZero.results.first { it.key == "R" }.numericValue!!, 1e-4)
        assertEquals(0.0, pvZero.results.first { it.key == "E_kwh" }.numericValue!!, 1e-6)

        // Geçersiz girdiler
        val invalid = ElectricalCalculatorsCore.calculateFundamentals(
            mode = FundamentalsSolveMode.GIVEN_I_AND_R,
            currentAmps = -5.0,
            resistanceOhms = 0.0,
            powerFactorCosPhi = 1.5
        )
        assertFalse(invalid.isValid)
        assertTrue(invalid.validationErrors.size >= 3)
    }

    // 2. Kablo Kesiti Hesaplama (IEC 60364-5-52)
    @Test
    fun cableSizing_cuAl_1p3p_deratingAndBoundaries() {
        val normal3p = ElectricalCalculatorsCore.calculateCableSizing(
            material = ConductorMaterial.COPPER,
            phaseSystem = ElectricalPhaseSystem.THREE_PHASE,
            insulation = InsulationType.PVC_70,
            installationMethod = CableInstallationMethod.C,
            loadCurrentAmps = 45.0,
            voltageVolts = 400.0,
            cosPhi = 0.85,
            lengthMeters = 50.0,
            maxVoltageDropPercent = 3.0,
            ambientTempC = 30.0,
            groupedCircuitCount = 1
        )
        assertTrue(normal3p.isValid)
        assertEquals(10.0, normal3p.results.first { it.key == "sel_s" }.numericValue!!, 1e-6)
        assertEquals(57.0, normal3p.results.first { it.key == "iz_eff" }.numericValue!!, 1e-3)

        // Ağır sıcaklık (50 °C) ve gruplama (4 devre) düşümü
        val derated = ElectricalCalculatorsCore.calculateCableSizing(
            material = ConductorMaterial.COPPER,
            phaseSystem = ElectricalPhaseSystem.THREE_PHASE,
            insulation = InsulationType.PVC_70,
            installationMethod = CableInstallationMethod.C,
            loadCurrentAmps = 45.0,
            voltageVolts = 400.0,
            cosPhi = 0.85,
            lengthMeters = 20.0,
            maxVoltageDropPercent = 3.0,
            ambientTempC = 50.0,
            groupedCircuitCount = 4
        )
        assertTrue(derated.isValid)
        assertEquals(35.0, derated.results.first { it.key == "sel_s" }.numericValue!!, 1e-6)

        // Uzun tek faz alüminyum hat + sınır gruplama (9+ -> 0.50)
        val al1p = ElectricalCalculatorsCore.calculateCableSizing(
            material = ConductorMaterial.ALUMINUM,
            phaseSystem = ElectricalPhaseSystem.SINGLE_PHASE,
            insulation = InsulationType.XLPE_90,
            installationMethod = CableInstallationMethod.E,
            loadCurrentAmps = 20.0,
            voltageVolts = 230.0,
            cosPhi = 0.90,
            lengthMeters = 120.0,
            maxVoltageDropPercent = 3.0,
            ambientTempC = 30.0,
            groupedCircuitCount = 9
        )
        assertTrue(al1p.isValid)
        assertEquals(0.50, al1p.results.first { it.key == "kg" }.numericValue!!, 1e-6)
        assertTrue(al1p.results.first { it.key == "sel_s" }.numericValue!! >= 25.0)

        // Tablo üst sınırı > 240 mm² uydurma değer yerine dürüst hata dönmeli
        val tooHuge = ElectricalCalculatorsCore.calculateCableSizing(
            material = ConductorMaterial.COPPER,
            phaseSystem = ElectricalPhaseSystem.THREE_PHASE,
            insulation = InsulationType.PVC_70,
            installationMethod = CableInstallationMethod.A1,
            loadCurrentAmps = 450.0,
            lengthMeters = 100.0
        )
        assertFalse(tooHuge.isValid)
        assertTrue(tooHuge.validationErrors.first().contains("240"))

        // PVC yalıtım sınırı dışı ortam sıcaklığı
        assertFalse(
            ElectricalCalculatorsCore.calculateCableSizing(
                material = ConductorMaterial.COPPER,
                phaseSystem = ElectricalPhaseSystem.THREE_PHASE,
                insulation = InsulationType.PVC_70,
                installationMethod = CableInstallationMethod.C,
                loadCurrentAmps = 20.0,
                lengthMeters = 10.0,
                ambientTempC = 65.0
            ).isValid
        )
        assertTrue(Iec60364ReferenceTables.standardSectionsMm2.contains(240.0))
    }

    // 3. Gerilim Düşümü Hesaplama
    @Test
    fun voltageDrop_1pAnd3p_referenceFormulaAndInvalid() {
        val singlePhase = ElectricalCalculatorsCore.calculateVoltageDrop(
            material = ConductorMaterial.COPPER,
            phaseSystem = ElectricalPhaseSystem.SINGLE_PHASE,
            crossSectionMm2 = 2.5,
            lengthMeters = 40.0,
            currentAmps = 16.0,
            voltageVolts = 230.0,
            cosPhi = 1.0,
            reactanceOhmPerKm = 0.0,
            conductorTempC = 20.0
        )
        assertTrue(singlePhase.isValid)
        assertEquals(9.144, singlePhase.results.first { it.key == "du_v" }.numericValue!!, 0.02)
        assertEquals(3.976, singlePhase.results.first { it.key == "du_pct" }.numericValue!!, 0.05)

        val overLimit = ElectricalCalculatorsCore.calculateVoltageDrop(
            material = ConductorMaterial.ALUMINUM,
            phaseSystem = ElectricalPhaseSystem.THREE_PHASE,
            crossSectionMm2 = 16.0,
            lengthMeters = 250.0,
            currentAmps = 80.0,
            voltageVolts = 400.0,
            cosPhi = 0.85,
            conductorTempC = 70.0
        )
        assertTrue(overLimit.isValid)
        assertTrue(overLimit.results.first { it.key == "du_pct" }.numericValue!! > 5.0)
        assertTrue(overLimit.assumptionsAndWarnings.any { it.contains("%5") })

        assertFalse(
            ElectricalCalculatorsCore.calculateVoltageDrop(
                material = ConductorMaterial.COPPER,
                phaseSystem = ElectricalPhaseSystem.THREE_PHASE,
                crossSectionMm2 = 0.0,
                lengthMeters = -10.0,
                currentAmps = 10.0
            ).isValid
        )
    }

    // 4. Elektrik Motoru Hesaplama
    @Test
    fun electricalMotor_3phaseAnd1phase_torqueCurrentAndSlip() {
        val m3 = ElectricalCalculatorsCore.calculateElectricalMotor(
            mechanicalPowerKw = 7.5,
            voltageVolts = 400.0,
            phaseSystem = ElectricalPhaseSystem.THREE_PHASE,
            cosPhi = 0.86,
            efficiencyPercent = 90.1,
            ratedRpm = 1450.0,
            poleCount = 4
        )
        assertTrue(m3.isValid)
        assertEquals(13.97, m3.results.first { it.key == "in" }.numericValue!!, 0.05)
        assertEquals(49.39, m3.results.first { it.key == "t_nm" }.numericValue!!, 0.05)
        assertEquals(1500.0, m3.results.first { it.key == "ns" }.numericValue!!, 1e-4)
        assertEquals(3.333, m3.results.first { it.key == "slip" }.numericValue!!, 0.02)

        assertEquals(10.057, EngineeringUnitSystem.convertOrNull(7.5, "kW", "HP")!!, 0.02)

        val badMotor = ElectricalCalculatorsCore.calculateElectricalMotor(
            mechanicalPowerKw = 5.5,
            voltageVolts = 230.0,
            phaseSystem = ElectricalPhaseSystem.SINGLE_PHASE,
            cosPhi = 0.9,
            efficiencyPercent = 105.0,
            ratedRpm = 1400.0,
            poleCount = 3
        )
        assertFalse(badMotor.isValid)
        assertEquals(2, badMotor.validationErrors.size)
    }

    // 5. Üç Fazlı Sistem Hesaplama
    @Test
    fun threePhaseSystem_starVsDelta_andUnityPowerFactor() {
        val star = ElectricalCalculatorsCore.calculateThreePhaseSystem(
            lineVoltageVolts = 400.0,
            lineCurrentAmps = 25.0,
            cosPhi = 0.80,
            isDeltaConnection = false
        )
        assertTrue(star.isValid)
        assertEquals(230.94, star.results.first { it.key == "u_ph" }.numericValue!!, 0.05)
        assertEquals(25.0, star.results.first { it.key == "i_ph" }.numericValue!!, 1e-4)
        assertEquals(13.856, star.results.first { it.key == "p" }.numericValue!!, 0.02)
        assertEquals(10.392, star.results.first { it.key == "q" }.numericValue!!, 0.02)

        val delta = ElectricalCalculatorsCore.calculateThreePhaseSystem(
            lineVoltageVolts = 400.0,
            lineCurrentAmps = 25.0,
            cosPhi = 1.0,
            isDeltaConnection = true
        )
        assertTrue(delta.isValid)
        assertEquals(400.0, delta.results.first { it.key == "u_ph" }.numericValue!!, 1e-4)
        assertEquals(25.0 / sqrt(3.0), delta.results.first { it.key == "i_ph" }.numericValue!!, 0.02)
        assertEquals(0.0, delta.results.first { it.key == "q" }.numericValue!!, 1e-6)

        assertFalse(ElectricalCalculatorsCore.calculateThreePhaseSystem(0.0, 10.0, 0.85).isValid)
    }

    // 6. Transformatör Hesaplama
    @Test
    fun transformer_ratioEfficiencyAndMissingShortCircuitHonesty() {
        val full = ElectricalCalculatorsPowerProtection.calculateTransformer(
            primaryVoltageVolts = 10000.0,
            secondaryVoltageVolts = 400.0,
            ratedPowerKva = 400.0,
            phaseSystem = ElectricalPhaseSystem.THREE_PHASE,
            loadFactorBeta = 1.0,
            cosPhi = 0.85,
            noLoadLossP0Watts = 650.0,
            loadLossPcuWatts = 4200.0,
            impedanceUkPercent = 4.0
        )
        assertTrue(full.isValid)
        assertEquals(25.0, full.results.first { it.key == "ratio" }.numericValue!!, 1e-4)
        assertEquals(577.35, full.results.first { it.key == "i2_n" }.numericValue!!, 0.1)
        assertEquals(14.434, full.results.first { it.key == "ik_sec" }.numericValue!!, 0.05)

        val noUk = ElectricalCalculatorsPowerProtection.calculateTransformer(
            primaryVoltageVolts = 10000.0,
            secondaryVoltageVolts = 400.0,
            ratedPowerKva = 400.0,
            impedanceUkPercent = null
        )
        assertTrue(noUk.isValid)
        val ikEntry = noUk.results.first { it.key == "ik_sec" }
        assertNull(ikEntry.numericValue)
        assertTrue(ikEntry.displayValue.contains("Veri eksik"))
    }

    // 7. Sigorta ve Şalter Seçimi – Teknik Dürüstlük Testi
    @Test
    fun breakerSelection_neverFinalizesSolelyOnNominalCurrent() {
        val nominalOnly = ElectricalCalculatorsPowerProtection.calculateBreakerSelection(
            loadCurrentIbAmps = 36.0,
            deviceType = ProtectionDeviceType.MCB_C
        )
        assertTrue(nominalOnly.isValid)
        assertEquals(40.0, nominalOnly.results.first { it.key == "in_sel" }.numericValue!!, 1e-6)
        assertTrue(nominalOnly.results.first { it.key == "coord_cable" }.displayValue.contains("VERİ EKSİK"))
        assertTrue(nominalOnly.results.first { it.key == "coord_sc" }.displayValue.contains("VERİ EKSİK"))
        assertTrue(nominalOnly.results.first { it.key == "overall" }.displayValue.contains("KESİNLEŞMEDİ"))

        val cableOverloaded = ElectricalCalculatorsPowerProtection.calculateBreakerSelection(
            loadCurrentIbAmps = 36.0,
            deviceType = ProtectionDeviceType.MCB_C,
            cableAmpacityIzAmps = 32.0,
            prospectiveShortCircuitKa = 6.0,
            breakerBreakingCapacityIcuKa = 10.0
        )
        assertTrue(cableOverloaded.isValid)
        assertTrue(cableOverloaded.results.first { it.key == "coord_cable" }.displayValue.contains("BAŞARISIZ"))
        assertTrue(cableOverloaded.results.first { it.key == "overall" }.displayValue.contains("UYGUN DEĞİL"))

        val scFail = ElectricalCalculatorsPowerProtection.calculateBreakerSelection(
            loadCurrentIbAmps = 36.0,
            deviceType = ProtectionDeviceType.MCCB,
            cableAmpacityIzAmps = 57.0,
            prospectiveShortCircuitKa = 15.0,
            breakerBreakingCapacityIcuKa = 6.0
        )
        assertTrue(scFail.isValid)
        assertTrue(scFail.results.first { it.key == "coord_sc" }.displayValue.contains("YETERSİZ"))
        assertTrue(scFail.results.first { it.key == "overall" }.displayValue.contains("UYGUN DEĞİL"))

        val ok = ElectricalCalculatorsPowerProtection.calculateBreakerSelection(
            loadCurrentIbAmps = 36.0,
            deviceType = ProtectionDeviceType.MCCB,
            cableAmpacityIzAmps = 57.0,
            prospectiveShortCircuitKa = 15.0,
            breakerBreakingCapacityIcuKa = 25.0
        )
        assertTrue(ok.isValid)
        assertTrue(ok.results.first { it.key == "coord_cable" }.displayValue.contains("DOĞRULANDI"))
        assertTrue(ok.results.first { it.key == "coord_sc" }.displayValue.contains("DOĞRULANDI"))
        assertTrue(ok.assumptionsAndWarnings.any { it.contains("mühendis") })
    }

    // 8. Güç Faktörü ve Kompanzasyon
    @Test
    fun powerFactorCompensation_kvarAndCapacitanceAndAlreadyOkBoundary() {
        val comp = ElectricalCalculatorsPowerProtection.calculatePowerFactorCompensation(
            activePowerKw = 100.0,
            currentCosPhi = 0.72,
            targetCosPhi = 0.95,
            voltageVolts = 400.0,
            frequencyHz = 50.0,
            isThreePhase = true
        )
        assertTrue(comp.isValid)
        assertEquals(63.52, comp.results.first { it.key == "qc" }.numericValue!!, 0.1)
        assertTrue(comp.results.first { it.key == "i_save" }.numericValue!! > 40.0)
        assertTrue(comp.results.first { it.key == "cap" }.numericValue!! > 0.0)

        val noNeed = ElectricalCalculatorsPowerProtection.calculatePowerFactorCompensation(
            activePowerKw = 50.0,
            currentCosPhi = 0.98,
            targetCosPhi = 0.95
        )
        assertTrue(noNeed.isValid)
        assertEquals(0.0, noNeed.results.first { it.key == "qc" }.numericValue!!, 1e-6)
    }

    // 9. Elektriksel Güç ve Enerji
    @Test
    fun powerAndEnergy_dcAnd3Phase_andOptionalTariff() {
        val ac3 = ElectricalCalculatorsPowerProtection.calculatePowerAndEnergy(
            voltageVolts = 400.0,
            currentAmps = 25.0,
            mode = "3_PHASE",
            cosPhi = 0.85,
            hoursPerDay = 8.0,
            daysCount = 30.0,
            tariffPerKwh = null
        )
        assertTrue(ac3.isValid)
        assertEquals(14.722, ac3.results.first { it.key == "p_kw" }.numericValue!!, 0.02)
        assertEquals(3533.38, ac3.results.first { it.key == "e_tot" }.numericValue!!, 1.0)
        assertNull(ac3.results.firstOrNull { it.key == "cost" })

        val dcCost = ElectricalCalculatorsPowerProtection.calculatePowerAndEnergy(
            voltageVolts = 24.0,
            currentAmps = 10.0,
            mode = "DC",
            hoursPerDay = 10.0,
            daysCount = 1.0,
            tariffPerKwh = 5.0
        )
        assertTrue(dcCost.isValid)
        assertEquals(2.4, dcCost.results.first { it.key == "e_tot" }.numericValue!!, 1e-4)
        assertEquals(12.0, dcCost.results.first { it.key == "cost" }.numericValue!!, 1e-4)

        assertFalse(
            ElectricalCalculatorsPowerProtection.calculatePowerAndEnergy(230.0, 10.0, hoursPerDay = 25.0).isValid
        )
    }

    // 10. Direnç ve Devre Hesaplama + Kayıt Senkronu
    @Test
    fun circuitResistance_andPlatformRegistrySync() {
        val circuit = ElectricalCalculatorsPowerProtection.calculateCircuitResistance(
            resistorValuesOhm = listOf(100.0, 200.0, 200.0),
            supplyVoltageVolts = 24.0,
            wireLengthMeters = 100.0,
            wireSectionMm2 = 2.5,
            wireMaterial = ConductorMaterial.COPPER,
            wireTempC = 20.0
        )
        assertTrue(circuit.isValid)
        assertEquals(500.0, circuit.results.first { it.key == "r_ser" }.numericValue!!, 1e-4)
        assertEquals(50.0, circuit.results.first { it.key == "r_par" }.numericValue!!, 1e-4)
        assertEquals(16.0, circuit.results.first { it.key == "v_div" }.numericValue!!, 1e-4)
        assertEquals(0.7144, circuit.results.first { it.key == "r_wire" }.numericValue!!, 0.005)

        assertFalse(ElectricalCalculatorsPowerProtection.calculateCircuitResistance(listOf(100.0), 12.0).isValid)

        val p2ActiveKeys = PlatformModuleRegistry.activeModulesForDiscipline(EngineeringDiscipline.ELECTRICAL_ELECTRONICS)
            .map { it.moduleKey }.toSet()
        ElectricalToolRoute.entries.forEach { tool ->
            assertTrue("${tool.key} must be active", tool.key in p2ActiveKeys)
            assertEquals(ModuleAvailabilityStatus.ACTIVE_READY, PlatformModuleRegistry.findModule(tool.key)?.status)
            assertEquals(PlatformPhase.ELECTRICAL_P2, PlatformModuleRegistry.findModule(tool.key)?.targetPhase)
            assertTrue("${tool.key} must be free-unlocked", FreeAccessRegistry.findByKey(tool.key)?.isFreeUnlocked == true)
            assertEquals(tool.key, FavoriteKeyBuilder.inferModuleKey("", tool.fullTitleTr))
        }
    }
}
