package com.example

import com.example.data.membership.FreeAccessRegistry
import com.example.data.repository.FavoriteKeyBuilder
import com.example.domain.automation.AnalogDirection
import com.example.domain.automation.AutomationCalculatorsCore
import com.example.domain.automation.AutomationCalculatorsMotionComm
import com.example.domain.automation.AutomationReferenceTables
import com.example.domain.automation.ContactorUtilizationCategory
import com.example.domain.automation.IndustrialProtocolType
import com.example.domain.automation.ModbusFunctionOption
import com.example.domain.automation.PlcAdcResolution
import com.example.domain.automation.SensorSignalKind
import com.example.domain.automation.VfdLoadProfile
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.ModuleAvailabilityStatus
import com.example.domain.platform.PlatformModuleRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationCalculatorsUnitTest {

    @Test
    fun plcIoSizing_computesModulesSpareAndVendorNotice() {
        // 24 DI * 1.2 = 28.8 -> 29 DI / 16 = 2 mod (32 ch)
        // 16 DO * 1.2 = 19.2 -> 20 DO / 16 = 2 mod (32 ch)
        // 6 AI * 1.2 = 7.2 -> 8 AI / 8 = 1 mod (8 ch)
        // 2 AO * 1.2 = 2.4 -> 3 AO / 4 = 1 mod (4 ch) -> Total 6 mod, 76 ch
        val res = AutomationCalculatorsCore.calculatePlcIo(
            diCount = 24,
            doCount = 16,
            aiCount = 6,
            aoCount = 2,
            spareRatioPercent = 20.0
        )
        assertTrue(res.isValid)
        assertEquals("6 Modül (76 Kanal)", res.primaryValue)
        assertTrue(res.assumptionsAndWarnings.any { it.contains("Siemens") && it.contains("Schneider") && it.contains("Omron") })

        val bad = AutomationCalculatorsCore.calculatePlcIo(0, 0, 0, 0)
        assertFalse(bad.isValid)
    }

    @Test
    fun fourToTwentyMa_bidirectionalAndNamurDiagnosticsWork() {
        val mid = AutomationCalculatorsCore.calculate4To20Ma(
            direction = AnalogDirection.SIGNAL_TO_PHYSICAL,
            inputSignalOrValue = 12.0,
            rangeMin = 0.0,
            rangeMax = 10.0,
            engineeringUnit = "bar",
            loopResistanceOhms = 250.0
        )
        assertTrue(mid.isValid)
        assertEquals(5.0, mid.results.first { it.key == "phys" }.numericValue!!, 1e-6)
        assertEquals(50.0, mid.results.first { it.key == "pct" }.numericValue!!, 1e-6)
        assertEquals(13824.0, mid.results.first { it.key == "adc_siemens" }.numericValue!!, 1e-6)
        assertEquals(5.0, mid.results.first { it.key == "v_drop" }.numericValue!!, 1e-6)

        val wireBreak = AutomationCalculatorsCore.calculate4To20Ma(
            direction = AnalogDirection.SIGNAL_TO_PHYSICAL,
            inputSignalOrValue = 2.5,
            rangeMin = 0.0,
            rangeMax = 100.0
        )
        assertTrue(wireBreak.isValid)
        assertTrue(wireBreak.results.first { it.key == "diag" }.displayValue.contains("NAMUR NE 43"))

        val reverse = AutomationCalculatorsCore.calculate4To20Ma(
            direction = AnalogDirection.PHYSICAL_TO_SIGNAL,
            inputSignalOrValue = 75.0,
            rangeMin = 0.0,
            rangeMax = 100.0
        )
        assertTrue(reverse.isValid)
        assertEquals(16.0, reverse.results.first { it.key == "cur_ma" }.numericValue!!, 1e-6)
    }

    @Test
    fun zeroToTenV_bidirectionalAndBoundaryChecks() {
        val res = AutomationCalculatorsCore.calculate0To10V(
            direction = AnalogDirection.SIGNAL_TO_PHYSICAL,
            inputVoltageOrValue = 5.0,
            rangeMin = 0.0,
            rangeMax = 1500.0,
            engineeringUnit = "rpm"
        )
        assertTrue(res.isValid)
        assertEquals(750.0, res.results.first { it.key == "phys" }.numericValue!!, 1e-6)
        assertEquals(50.0, res.results.first { it.key == "pct" }.numericValue!!, 1e-6)

        val rev = AutomationCalculatorsCore.calculate0To10V(
            direction = AnalogDirection.PHYSICAL_TO_SIGNAL,
            inputVoltageOrValue = 300.0,
            rangeMin = 0.0,
            rangeMax = 1500.0
        )
        assertEquals(2.0, rev.results.first { it.key == "v_sig" }.numericValue!!, 1e-6)

        val bad = AutomationCalculatorsCore.calculate0To10V(AnalogDirection.SIGNAL_TO_PHYSICAL, -1.0, 0.0, 100.0)
        assertFalse(bad.isValid)
    }

    @Test
    fun pidControl_computesDiscreteTermsClampingAndNonRealtimeDisclaimer() {
        // e = 100 - 80 = 20
        // P = 2 * 20 = 40
        // integral = 10 + 20 * 0.1 = 12 -> I = 0.5 * 12 = 6
        // D = 0.1 * ((20 - 22) / 0.1) = -2.0
        // raw = 44.0
        val res = AutomationCalculatorsCore.calculatePidControl(
            setpoint = 100.0,
            measuredValue = 80.0,
            kp = 2.0,
            ki = 0.5,
            kd = 0.1,
            timeStepSec = 0.1,
            previousError = 22.0,
            accumulatedIntegral = 10.0
        )
        assertTrue(res.isValid)
        assertEquals(20.0, res.results.first { it.key == "err" }.numericValue!!, 1e-6)
        assertEquals(40.0, res.results.first { it.key == "p_term" }.numericValue!!, 1e-6)
        assertEquals(6.0, res.results.first { it.key == "i_term" }.numericValue!!, 1e-6)
        assertEquals(-2.0, res.results.first { it.key == "d_term" }.numericValue!!, 1e-6)
        assertEquals(44.0, res.results.first { it.key == "u_out" }.numericValue!!, 1e-6)
        assertTrue(res.assumptionsAndWarnings.any { it.contains("gerçek zamanlı bir PLC/PID kontrol cihazı DEĞİLDİR") })

        val saturated = AutomationCalculatorsCore.calculatePidControl(100.0, 0.0, 5.0, 0.0, 0.0, 0.1)
        assertEquals(100.0, saturated.results.first { it.key == "u_out" }.numericValue!!, 1e-6)
        assertTrue(saturated.assumptionsAndWarnings.any { it.contains("doyuma") })
    }

    @Test
    fun sensorScaling_supportsAnalogAdcAndDigitalPnpNpnNyquist() {
        val analog = AutomationCalculatorsCore.calculateSensorScaling(
            signalKind = SensorSignalKind.ANALOG_4_20_MA,
            adcResolution = PlcAdcResolution.SIEMENS_27648,
            rawOrSwitchInput = 13824.0,
            physicalMin = 0.0,
            physicalMax = 500.0,
            physicalUnit = "mm"
        )
        assertTrue(analog.isValid)
        assertEquals(250.0, analog.results.first { it.key == "val" }.numericValue!!, 1e-6)

        val pnpFast = AutomationCalculatorsCore.calculateSensorScaling(
            signalKind = SensorSignalKind.DIGITAL_PNP,
            adcResolution = PlcAdcResolution.SIEMENS_27648,
            rawOrSwitchInput = 0.0,
            physicalMin = 0.0,
            physicalMax = 10.0,
            switchingFreqHz = 500.0, // T = 2ms, max scan = 1ms
            plcScanTimeMs = 5.0
        )
        assertTrue(pnpFast.isValid)
        assertTrue(pnpFast.primaryValue.contains("YETERSİZ"))
        assertTrue(pnpFast.results.first { it.key == "wiring" }.displayValue.contains("PNP"))
    }

    @Test
    fun motorDriveAndEncoderAndContactor_workAndCiteCatalogAndStandards() {
        val vfd = AutomationCalculatorsMotionComm.calculateMotorDrive(
            motorPowerKw = 7.5,
            motorVoltageVolts = 400.0,
            motorCurrentAmps = 15.2,
            ratedFreqHz = 50.0,
            targetFreqHz = 75.0,
            poleCount = 4,
            loadProfile = VfdLoadProfile.HEAVY_DUTY,
            ambientTempC = 50.0, // -15% -> 0.85
            altitudeMeters = 2000.0 // -10% -> 0.90 -> total 0.765
        )
        assertTrue(vfd.isValid)
        val expectedCurrent = (15.2 * 1.35) / (0.85 * 0.90)
        assertEquals(expectedCurrent, vfd.results.first { it.key == "i_vfd" }.numericValue!!, 1e-3)
        assertEquals(2250.0, vfd.results.first { it.key == "rpm_t" }.numericValue!!, 1e-6)
        assertTrue(vfd.assumptionsAndWarnings.any { it.contains("ALAN ZAYIFLAMA") })
        assertTrue(vfd.assumptionsAndWarnings.any { it.contains("katalogları") })

        val enc = AutomationCalculatorsMotionComm.calculateEncoderRpm(
            ppr = 1024,
            rpmOrFrequencyInput = 1500.0,
            isInputFrequencyHz = false,
            quadratureMultiplier = 4,
            wheelDiameterOrLeadMm = 10.0,
            isLeadScrewNotWheel = true
        )
        assertTrue(enc.isValid)
        assertEquals(25600.0, enc.results.first { it.key == "f_ch" }.numericValue!!, 1e-6)
        assertEquals(102400.0, enc.results.first { it.key == "f_eff" }.numericValue!!, 1e-6)
        assertEquals(250.0, enc.results.first { it.key == "v_lin_ms" }.numericValue!!, 1e-6)

        val contactor = AutomationCalculatorsMotionComm.calculateRelayContactor(
            category = ContactorUtilizationCategory.AC3,
            loadCurrentAmps = 22.0,
            loadVoltageVolts = 400.0
        )
        assertTrue(contactor.isValid)
        // 22 * 1.25 = 27.5 A -> next standard frame = 32 A
        assertEquals(32.0, contactor.results.first { it.key == "frame" }.numericValue!!, 1e-6)
    }

    @Test
    fun industrialComm_computesRealModbusCrc16AndMarksOfflineOnly() {
        // Known Modbus RTU frame: Slave 01, FC 03, Addr 00 00, Qty 00 02 -> CRC = C4 0B
        val knownCrc = AutomationReferenceTables.modbusCrc16(byteArrayOf(0x01, 0x03, 0x00, 0x00, 0x00, 0x02))
        assertEquals(0x0BC4, knownCrc)

        val rtu = AutomationCalculatorsMotionComm.calculateIndustrialComm(
            protocol = IndustrialProtocolType.MODBUS_RTU,
            slaveOrUnitId = 1,
            modbusFunction = ModbusFunctionOption.READ_HOLDING,
            zeroBasedAddress = 0,
            quantityOrValue = 2,
            baudRateBps = 9600
        )
        assertTrue(rtu.isValid)
        assertEquals("01 03 00 00 00 02 C4 0B", rtu.primaryValue)
        assertTrue(rtu.assumptionsAndWarnings.any { it.contains("iletişim KURULMAMIŞTIR") })

        val profinet = AutomationCalculatorsMotionComm.calculateIndustrialComm(
            protocol = IndustrialProtocolType.PROFINET,
            updateCycleMs = 4.0,
            watchdogMultiplier = 3
        )
        assertEquals(12.0, profinet.results.first { it.key == "wd" }.numericValue!!, 1e-6)
    }

    @Test
    fun automationTiming_andRegistrySync_areConsistent() {
        val unsafeTiming = AutomationCalculatorsMotionComm.calculateAutomationTiming(
            plcScanTimeMs = 20.0,
            inputFilterMs = 5.0,
            outputSwitchMs = 5.0, // worst case = 5 + 40 + 5 = 50 ms
            conveyorSpeedMPerMin = 60.0, // 1 mm/ms
            partLengthMm = 30.0, // pulse = 30 ms < 50 ms!
            partPitchMm = 200.0
        )
        assertTrue(unsafeTiming.isValid)
        assertEquals(50.0, unsafeTiming.results.first { it.key == "t_worst" }.numericValue!!, 1e-6)
        assertTrue(unsafeTiming.assumptionsAndWarnings.any { it.contains("KAÇIRMA RİSKİ") })

        val autoModules = PlatformModuleRegistry.modulesForDiscipline(EngineeringDiscipline.AUTOMATION_CONTROL)
        assertEquals(10, autoModules.size)
        autoModules.forEach { mod ->
            assertEquals(ModuleAvailabilityStatus.ACTIVE_READY, mod.status)
            assertEquals(mod.moduleKey, mod.route)
            assertTrue("${mod.moduleKey} missing in FreeAccessRegistry", FreeAccessRegistry.findByKey(mod.moduleKey) != null)
            assertTrue(FavoriteKeyBuilder.itemTypeForModuleKey(mod.moduleKey).isNotBlank())
        }
    }
}
