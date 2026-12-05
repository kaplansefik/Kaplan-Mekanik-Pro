package com.example

import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AiConversationEntity
import com.example.data.db.AiMessageEntity
import com.example.data.db.AppDatabase
import com.example.data.db.CalculationEntity
import com.example.data.db.FavoriteEntity
import com.example.data.db.MaintenanceEquipmentEntity
import com.example.data.db.MaintenancePlanEntity
import com.example.data.db.NoteEntity
import com.example.data.db.SealCatalogEntity
import com.example.data.db.SealDatabase
import com.example.data.membership.AdminAccessConfig
import com.example.data.membership.AdminRepository
import com.example.data.membership.FreeAccessRegistry
import com.example.data.membership.MembershipRepository
import com.example.data.repository.AiConversationRepository
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.MaintenanceRepository
import com.example.data.repository.MaterialRepository
import com.example.data.repository.NoteRepository
import com.example.data.repository.SealCatalogRepository
import com.example.domain.automation.AnalogDirection
import com.example.domain.automation.AutomationCalculatorsCore
import com.example.domain.automation.AutomationCalculatorsMotionComm
import com.example.domain.automation.ContactorUtilizationCategory
import com.example.domain.automation.IndustrialProtocolType
import com.example.domain.automation.ModbusFunctionOption
import com.example.domain.automation.PlcAdcResolution
import com.example.domain.automation.SensorSignalKind
import com.example.domain.automation.VfdLoadProfile
import com.example.domain.calculations.FlowRegime
import com.example.domain.calculations.HeatCalculator
import com.example.domain.calculations.HydraulicCalculator
import com.example.domain.calculations.PipeFlowCalculator
import com.example.domain.calculations.UnitConverterEngine
import com.example.domain.civil.CivilBeamSupportType
import com.example.domain.civil.CivilBoltDiameter
import com.example.domain.civil.CivilBoltGrade
import com.example.domain.civil.CivilConcreteCalculator
import com.example.domain.civil.CivilConcreteClass
import com.example.domain.civil.CivilFoundationSoilCalculator
import com.example.domain.civil.CivilFoundationType
import com.example.domain.civil.CivilLoadType
import com.example.domain.civil.CivilMaterialsQuantityCalculator
import com.example.domain.civil.CivilRebarGrade
import com.example.domain.civil.CivilSectionShape
import com.example.domain.civil.CivilSlabContinuity
import com.example.domain.civil.CivilStaticsCalculator
import com.example.domain.civil.CivilSteelCalculator
import com.example.domain.civil.CivilSteelGrade
import com.example.domain.civil.CivilSteelSectionsCatalog
import com.example.domain.electrical.CableInstallationMethod
import com.example.domain.electrical.ConductorMaterial
import com.example.domain.electrical.ElectricalCalculatorsCore
import com.example.domain.electrical.ElectricalCalculatorsPowerProtection
import com.example.domain.electrical.ElectricalPhaseSystem
import com.example.domain.electrical.FundamentalsSolveMode
import com.example.domain.electrical.InsulationType
import com.example.domain.electrical.ProtectionDeviceType
import com.example.domain.maintenance.ContaminationCondition
import com.example.domain.maintenance.IsoMachineGroup
import com.example.domain.maintenance.LubricationBearingType
import com.example.domain.maintenance.LubricationEquipmentCalculator
import com.example.domain.maintenance.MachineSupportType
import com.example.domain.maintenance.PredictiveMaintenanceCalculator
import com.example.domain.maintenance.ReliabilityWeibullOeeCalculator
import com.example.domain.manufacturing.BendingMode
import com.example.domain.manufacturing.CncMachiningCalculator
import com.example.domain.manufacturing.CuttingToolCalculator
import com.example.domain.manufacturing.MachiningOperationMode
import com.example.domain.manufacturing.MachiningSolveTarget
import com.example.domain.manufacturing.MachiningUnitSystem
import com.example.domain.manufacturing.ProductionCostCalculator
import com.example.domain.manufacturing.SheetMetalBendingCalculator
import com.example.domain.manufacturing.SheetMetalMaterialPreset
import com.example.domain.manufacturing.WeldJointType
import com.example.domain.manufacturing.WeldSteelPreset
import com.example.domain.manufacturing.WeldingEngineeringCalculator
import com.example.domain.manufacturing.WeldingProcessType
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.ModuleAvailabilityStatus
import com.example.domain.platform.PlatformModuleRegistry
import com.example.domain.recognition.AiChatTurn
import com.example.domain.recognition.MechanicalVisionGateway
import com.example.domain.recognition.NetworkConnectivityChecker
import com.example.domain.recognition.PartDimensionsInput
import com.example.domain.recognition.PartVisionException
import com.example.domain.recognition.PartVisualAnalysisResult
import com.example.domain.shared.CommonCalcOutcome
import com.example.domain.shared.CommonEngineeringCalculators
import com.example.domain.shared.Geometric2DShape
import com.example.domain.shared.Geometric3DShape
import com.example.domain.shared.WeightedValueEntry
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AdminViewModel
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.PartRecognitionViewModel
import com.example.ui.screens.automation.AutomationToolScreen
import com.example.ui.screens.civil.CivilToolScreen
import com.example.ui.screens.electrical.ElectricalToolScreen
import com.example.ui.screens.maintenance.MaintenanceToolScreen
import com.example.ui.screens.manufacturing.ManufacturingToolScreen
import com.example.ui.screens.shared.SharedCalcTab
import com.example.ui.screens.shared.SharedTechnicalCalcsScreen
import com.example.ui.theme.KaplanMekanikTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h1280dp-xxhdpi")
class P10SystemAuditTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var calcRepo: CalculationRepository
    private lateinit var noteRepo: NoteRepository
    private lateinit var maintRepo: MaintenanceRepository
    private lateinit var aiRepo: AiConversationRepository
    private lateinit var favRepo: FavoriteRepository
    private lateinit var bearingRepo: BearingCatalogRepository
    private lateinit var sealRepo: SealCatalogRepository
    private val tempDbFiles = mutableListOf<File>()

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setProjectId("demo-no-project")
                    .setApplicationId("1:1234567890:android:p10audit")
                    .setApiKey("AIzaSyDemoP10AuditKeyForLocalTestsOnly")
                    .build()
            )
        }
        appDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        sealDb = Room.inMemoryDatabaseBuilder(context, SealDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        calcRepo = CalculationRepository(appDb.calculationDao())
        noteRepo = NoteRepository(appDb.noteDao())
        maintRepo = MaintenanceRepository(appDb.maintenanceDao())
        aiRepo = AiConversationRepository(appDb.aiChatDao())
        favRepo = FavoriteRepository(
            favoriteDao = appDb.favoriteDao(),
            calculationDao = appDb.calculationDao(),
            sealCatalogDao = sealDb.sealCatalogDao(),
            autoSync = false
        )
        bearingRepo = BearingCatalogRepository(appDb.bearingCatalogDao(), autoSync = false)
        sealRepo = SealCatalogRepository(sealDb.sealCatalogDao(), autoSync = false)
    }

    @After
    fun teardown() {
        appDb.close()
        sealDb.close()
        tempDbFiles.forEach { file ->
            file.delete()
            File("${file.path}-wal").delete()
            File("${file.path}-shm").delete()
            File("${file.path}-journal").delete()
        }
        tempDbFiles.clear()
    }

    // -------------------------------------------------------------------------
    // TEST 1: Tüm Disiplinler, 62 Modül Kaydı, Ücretsiz Erişim ve Rota Bütünlüğü
    // -------------------------------------------------------------------------
    @Test
    fun `01 all 9 engineering disciplines 62 active modules 0 planned modules and zero paywall verified`() {
        assertEquals(9, EngineeringDiscipline.entries.size)
        val allModules = PlatformModuleRegistry.modules
        assertEquals(62, allModules.size)

        val activeModules = allModules.filter { it.status == ModuleAvailabilityStatus.ACTIVE_READY }
        val plannedModules = allModules.filter { it.status == ModuleAvailabilityStatus.PLANNED_PHASE }

        assertEquals(62, activeModules.size)
        assertEquals(0, plannedModules.size)
        val valveModule = activeModules.first { it.moduleKey == "hyd_valve_orifice_sizing" }
        assertEquals("hyd_valve_orifice_sizing", valveModule.route)
        assertTrue(valveModule.isNavigableRoute)

        // Ensure every active module has a unique non-blank route and is unlocked free
        val activeRoutes = activeModules.mapNotNull { it.route }
        assertEquals(62, activeRoutes.size)
        assertEquals(62, activeRoutes.distinct().size)
        assertTrue(activeModules.all { it.isFreeUnlocked && it.isNavigableRoute })
        assertFalse(FreeAccessRegistry.isAnyFeaturePaywalled())
        assertTrue(FreeAccessRegistry.allModules.all { it.isFreeUnlocked })

        // Verify all 9 categories have at least 1 active module
        EngineeringDiscipline.entries.forEach { discipline ->
            val mods = PlatformModuleRegistry.modulesForDiscipline(discipline)
            assertTrue("Disiplin boş olmamalı: ${discipline.titleTr}", mods.isNotEmpty())
            assertTrue(
                "Aktif modül bulunmalı: ${discipline.titleTr}",
                mods.any { it.status == ModuleAvailabilityStatus.ACTIVE_READY }
            )
        }
    }

    // -------------------------------------------------------------------------
    // TEST 2: Elektrik ve Elektronik Mühendisliği (10 Araç + Dürüstlük + Sınır Değer)
    // -------------------------------------------------------------------------
    @Test
    fun `02 electrical calculators match independent formulas and reject boundary errors`() {
        // 1. Ohm & Power: 230V / 10A -> R = 23 Ω, P = 2300 W
        val ohm = ElectricalCalculatorsCore.calculateFundamentals(
            mode = FundamentalsSolveMode.GIVEN_V_AND_I,
            voltageVolts = 230.0,
            currentAmps = 10.0,
            durationHours = 2.0,
            powerFactorCosPhi = 1.0
        )
        assertTrue(ohm.isValid)
        assertEquals(23.0, ohm.results.first { it.key == "R" }.numericValue!!, 1e-4)
        assertEquals(2300.0, ohm.results.first { it.key == "P_w" }.numericValue!!, 1e-4)

        // Zero/Negative guard
        val invalidOhm = ElectricalCalculatorsCore.calculateFundamentals(
            mode = FundamentalsSolveMode.GIVEN_V_AND_R,
            voltageVolts = -50.0,
            resistanceOhms = 0.0
        )
        assertFalse(invalidOhm.isValid)
        assertTrue(invalidOhm.validationErrors.size >= 2)

        // 2. Cable sizing + 3. Voltage drop + 4. Motor + 5. Three-phase
        val cable = ElectricalCalculatorsCore.calculateCableSizing(
            material = ConductorMaterial.COPPER,
            phaseSystem = ElectricalPhaseSystem.THREE_PHASE,
            insulation = InsulationType.PVC_70,
            installationMethod = CableInstallationMethod.C,
            powerKw = 15.0,
            voltageVolts = 400.0,
            cosPhi = 0.85,
            lengthMeters = 50.0
        )
        assertTrue(cable.isValid)
        assertTrue((cable.inputs.first { it.key == "ib" }.numericValue ?: 0.0) > 20.0)
        assertTrue((cable.results.first { it.key == "sel_s" }.numericValue ?: 0.0) >= 2.5)

        val vDrop = ElectricalCalculatorsCore.calculateVoltageDrop(
            material = ConductorMaterial.COPPER,
            phaseSystem = ElectricalPhaseSystem.THREE_PHASE,
            crossSectionMm2 = 6.0,
            lengthMeters = 60.0,
            currentAmps = 25.0,
            voltageVolts = 400.0,
            cosPhi = 0.85
        )
        assertTrue(vDrop.isValid)

        val motor = ElectricalCalculatorsCore.calculateElectricalMotor(
            mechanicalPowerKw = 11.0,
            voltageVolts = 400.0,
            phaseSystem = ElectricalPhaseSystem.THREE_PHASE,
            cosPhi = 0.86,
            efficiencyPercent = 91.0,
            ratedRpm = 1460.0,
            poleCount = 4,
            frequencyHz = 50.0
        )
        assertTrue(motor.isValid)
        assertEquals(1500.0, motor.results.first { it.key == "ns" }.numericValue!!, 1e-4)

        val threePhase = ElectricalCalculatorsCore.calculateThreePhaseSystem(
            lineVoltageVolts = 400.0,
            lineCurrentAmps = 40.0,
            cosPhi = 0.85
        )
        assertTrue(threePhase.isValid)
        val expectedS = kotlin.math.sqrt(3.0) * 400.0 * 40.0 / 1000.0
        assertEquals(expectedS, threePhase.results.first { it.key == "s" }.numericValue!!, 0.05)

        // 6. Transformer without uk% -> must NOT fabricate Ik
        val trafoNoUk = ElectricalCalculatorsPowerProtection.calculateTransformer(
            primaryVoltageVolts = 34500.0,
            secondaryVoltageVolts = 400.0,
            ratedPowerKva = 630.0,
            impedanceUkPercent = null
        )
        assertTrue(trafoNoUk.isValid)
        assertTrue(trafoNoUk.results.any { it.key == "ik_sec" && it.displayValue.contains("eksik", ignoreCase = true) })

        // 7. Breaker selection without cableampacity/Icu -> must disclose verification incomplete
        val breakerIncomplete = ElectricalCalculatorsPowerProtection.calculateBreakerSelection(
            loadCurrentIbAmps = 28.0,
            deviceType = ProtectionDeviceType.MCB_C,
            cableAmpacityIzAmps = null,
            prospectiveShortCircuitKa = null,
            breakerBreakingCapacityIcuKa = null
        )
        assertTrue(breakerIncomplete.isValid)
        assertTrue(breakerIncomplete.assumptionsAndWarnings.any { it.contains("Iz", ignoreCase = true) || it.contains("eksik", ignoreCase = true) })

        // 8-10. Compensation, Power/Energy, Resistance
        val pfc = ElectricalCalculatorsPowerProtection.calculatePowerFactorCompensation(
            activePowerKw = 100.0,
            currentCosPhi = 0.72,
            targetCosPhi = 0.96
        )
        assertTrue(pfc.isValid)
        assertTrue((pfc.results.first { it.key == "qc" }.numericValue ?: 0.0) > 60.0)

        val pwr = ElectricalCalculatorsPowerProtection.calculatePowerAndEnergy(
            voltageVolts = 400.0,
            currentAmps = 18.0,
            mode = "3_PHASE",
            cosPhi = 0.88,
            hoursPerDay = 8.0,
            daysCount = 25.0,
            tariffPerKwh = 4.5
        )
        assertTrue(pwr.isValid)

        val res = ElectricalCalculatorsPowerProtection.calculateCircuitResistance(
            resistorValuesOhm = listOf(10.0, 10.0, 20.0),
            supplyVoltageVolts = 24.0
        )
        assertTrue(res.isValid)
        assertEquals(40.0, res.results.first { it.key == "r_ser" }.numericValue!!, 1e-4)
        // 1/Req = 1/10 + 1/10 + 1/20 = 0.25 -> Req = 4.0
        assertEquals(4.0, res.results.first { it.key == "r_par" }.numericValue!!, 1e-4)
    }

    // -------------------------------------------------------------------------
    // TEST 3: Hidrolik, Akışkan ve Boru Kayıp Hesaplamaları
    // -------------------------------------------------------------------------
    @Test
    fun `03 hydraulic and pipe flow formulas verify cylinder pump accumulator and laminar Re`() {
        val cyl = HydraulicCalculator.calculateCylinder(
            pistonDiameterMm = 100.0,
            rodDiameterMm = 50.0,
            strokeMm = 400.0,
            pressureBar = 160.0,
            isDoubleActing = true,
            strokeTimeSec = 4.0
        )
        // Area = pi * 100^2 / 4 = 7853.98 mm2 = 78.5398 cm2; Force = 160 * 10 * 78.5398 / 1000 = 125.66 kN
        assertEquals(125.6637, cyl.pushForceKn, 0.05)

        val pump = HydraulicCalculator.calculatePump(
            flowM3PerHour = 36.0, // 0.01 m3/s
            headMeters = 50.0,
            densityKgM3 = 1000.0,
            pumpEfficiencyPercent = 75.0,
            motorEfficiencyPercent = 90.0,
            pipeDiameterMm = 80.0
        )
        // P_hyd = 1000 * 9.80665 * 0.01 * 50 / 1000 = 4.9033 kW
        assertEquals(4.9033, pump.hydraulicPowerKw, 0.02)

        val acc = HydraulicCalculator.calculateAccumulator(
            prechargeP0Bar = 90.0,
            minP1Bar = 110.0,
            maxP2Bar = 200.0,
            deltaVLiters = 4.0,
            isAdiabatic = false
        )
        assertTrue(acc.nominalGasVolumeV0Liters > 4.0)

        // Laminar flow check: small flow + higher viscosity -> Re < 2300, f = 64/Re
        val laminar = PipeFlowCalculator.calculatePipeLoss(
            innerDiameterMm = 20.0,
            lengthMeters = 10.0,
            flowRateM3PerHour = 0.25,
            kinematicViscosityCSt = 46.0
        )
        assertEquals(FlowRegime.LAMINAR, laminar.flowRegime)
        assertEquals(64.0 / laminar.reynoldsNumber, laminar.frictionFactor, 1e-4)

        // Turbulent water pipe
        val turbulent = PipeFlowCalculator.calculatePipeLoss(
            innerDiameterMm = 100.0,
            lengthMeters = 100.0,
            flowRateM3PerHour = 45.0,
            kinematicViscosityCSt = 1.0,
            elbow90Count = 2
        )
        assertEquals(FlowRegime.TURBULENT, turbulent.flowRegime)
        assertTrue(turbulent.totalLossBar > 0.0)
    }

    // -------------------------------------------------------------------------
    // TEST 4: Otomasyon ve Kontrol Mühendisliği (10 Araç + NAMUR NE43 + CRC16)
    // -------------------------------------------------------------------------
    @Test
    fun `04 automation engines cover 4_20mA NAMUR boundary PID encoder VFD and Modbus CRC`() {
        val zeroIo = AutomationCalculatorsCore.calculatePlcIo(0, 0, 0, 0)
        assertFalse(zeroIo.isValid)

        // 12 mA midpoint of 4-20 mA on 0-100 bar -> exactly 50 bar
        val maMid = AutomationCalculatorsCore.calculate4To20Ma(
            direction = AnalogDirection.SIGNAL_TO_PHYSICAL,
            inputSignalOrValue = 12.0,
            rangeMin = 0.0,
            rangeMax = 100.0,
            engineeringUnit = "bar",
            loopResistanceOhms = 250.0
        )
        assertTrue(maMid.isValid)
        assertEquals(50.0, maMid.results.first { it.key == "phys" }.numericValue!!, 1e-4)
        assertEquals(13824.0, maMid.results.first { it.key == "adc_siemens" }.numericValue!!, 1.0)

        // NAMUR NE43 fault (< 3.6 mA) and overrange (> 24 mA) error
        val maNamurFault = AutomationCalculatorsCore.calculate4To20Ma(
            direction = AnalogDirection.SIGNAL_TO_PHYSICAL,
            inputSignalOrValue = 3.2,
            rangeMin = 0.0,
            rangeMax = 100.0
        )
        assertTrue(maNamurFault.isValid)
        assertTrue(maNamurFault.assumptionsAndWarnings.any { it.contains("NAMUR", ignoreCase = true) || it.contains("kopuk", ignoreCase = true) })

        val maOverLimit = AutomationCalculatorsCore.calculate4To20Ma(
            direction = AnalogDirection.SIGNAL_TO_PHYSICAL,
            inputSignalOrValue = 26.0,
            rangeMin = 0.0,
            rangeMax = 100.0
        )
        assertFalse(maOverLimit.isValid)

        val v010 = AutomationCalculatorsCore.calculate0To10V(
            direction = AnalogDirection.SIGNAL_TO_PHYSICAL,
            inputVoltageOrValue = 5.0,
            rangeMin = 0.0,
            rangeMax = 200.0,
            engineeringUnit = "°C"
        )
        assertTrue(v010.isValid)
        assertEquals(100.0, v010.results.first { it.key == "phys" }.numericValue!!, 1e-4)

        val pid = AutomationCalculatorsCore.calculatePidControl(
            setpoint = 100.0,
            measuredValue = 40.0,
            kp = 1.5,
            ki = 0.2,
            kd = 0.5,
            timeStepSec = 0.5
        )
        assertTrue(pid.isValid)

        val sensor = AutomationCalculatorsCore.calculateSensorScaling(
            signalKind = SensorSignalKind.ANALOG_4_20_MA,
            adcResolution = PlcAdcResolution.SIEMENS_27648,
            rawOrSwitchInput = 20736.0,
            physicalMin = 0.0,
            physicalMax = 400.0
        )
        assertTrue(sensor.isValid)

        val vfd = AutomationCalculatorsMotionComm.calculateMotorDrive(
            motorPowerKw = 7.5,
            motorVoltageVolts = 400.0,
            motorCurrentAmps = 15.2,
            targetFreqHz = 60.0,
            loadProfile = VfdLoadProfile.CONSTANT_TORQUE
        )
        assertTrue(vfd.isValid)
        assertTrue(vfd.assumptionsAndWarnings.any { it.contains("ALAN ZAYIFLAMA", ignoreCase = true) })

        val enc = AutomationCalculatorsMotionComm.calculateEncoderRpm(
            ppr = 1024,
            rpmOrFrequencyInput = 10240.0,
            isInputFrequencyHz = true,
            quadratureMultiplier = 4
        )
        assertTrue(enc.isValid)
        // 10240 Hz single-channel / 1024 PPR * 60 = 10 * 60 = 600 rpm
        assertEquals(600.0, enc.results.first { it.key == "rpm" }.numericValue!!, 1e-4)

        val relay = AutomationCalculatorsMotionComm.calculateRelayContactor(
            loadCurrentAmps = 16.0,
            loadVoltageVolts = 400.0,
            category = ContactorUtilizationCategory.AC3
        )
        assertTrue(relay.isValid)

        val comm = AutomationCalculatorsMotionComm.calculateIndustrialComm(
            protocol = IndustrialProtocolType.MODBUS_RTU,
            slaveOrUnitId = 1,
            modbusFunction = ModbusFunctionOption.READ_HOLDING,
            zeroBasedAddress = 0,
            quantityOrValue = 2,
            baudRateBps = 9600
        )
        assertTrue(comm.isValid)
        assertTrue(comm.assumptionsAndWarnings.any { it.contains("çevrimdışı", ignoreCase = true) || it.contains("donanım", ignoreCase = true) })

        val timing = AutomationCalculatorsMotionComm.calculateAutomationTiming(
            plcScanTimeMs = 5.0,
            conveyorSpeedMPerMin = 18.0,
            partLengthMm = 150.0,
            partPitchMm = 300.0
        )
        assertTrue(timing.isValid)
        // 18 m/min = 0.3 mm/ms, pitch 300 mm -> 1000 ms -> 60 parts/min
        assertEquals(60.0, timing.results.first { it.key == "takt" }.numericValue!!, 0.1)
    }

    // -------------------------------------------------------------------------
    // TEST 5: İmalat ve Üretim Mühendisliği (CNC, Takım, Büküm, Kaynak, Maliyet)
    // -------------------------------------------------------------------------
    @Test
    fun `05 manufacturing engines verify CNC metric imperial ISO1832 bending welding gate and cost`() {
        val cncInvalid = CncMachiningCalculator.calculate(
            CncMachiningCalculator.MachiningRequest(diameterInput = 0.0)
        )
        assertFalse(cncInvalid.isValid)

        val cncMetric = CncMachiningCalculator.calculate(
            CncMachiningCalculator.MachiningRequest(
                operationMode = MachiningOperationMode.MILLING,
                solveTarget = MachiningSolveTarget.SOLVE_RPM_AND_FEED_FROM_VC,
                unitSystem = MachiningUnitSystem.METRIC,
                diameterInput = 20.0,
                cuttingSpeedInput = 125.6637,
                fluteCount = 4,
                feedPerToothOrRevInput = 0.1
            )
        )
        assertTrue(cncMetric.isValid)
        // n = 1000 * 125.6637 / (pi * 20) = 2000 rpm; Vf = 2000 * 4 * 0.1 = 800 mm/min
        assertEquals(2000.0, cncMetric.results.first { it.key == "rpm" }.numericValue!!, 1.0)
        assertEquals(800.0, cncMetric.results.first { it.key == "vf" }.numericValue!!, 1.0)

        val iso = CuttingToolCalculator.decodeIso1832("CNMG120408")
        assertTrue(iso.isRecognizedCode)
        assertEquals(0.8, iso.noseRadiusMm!!, 1e-4)

        val toolRes = CuttingToolCalculator.calculateDrillAndMill(CuttingToolCalculator.DrillAndMillRequest())
        assertTrue(toolRes.isValid)
        assertTrue("MFG_TOOL_CATALOG_GAP" in toolRes.standardReferences)

        val bend = SheetMetalBendingCalculator.calculate(
            SheetMetalBendingCalculator.BendingRequest(
                materialPreset = SheetMetalMaterialPreset.S235_LOW_CARBON,
                bendingMode = BendingMode.AIR_BENDING,
                thicknessMm = 3.0,
                bendAngleDeg = 90.0,
                insideRadiusMm = 3.0
            )
        )
        assertTrue(bend.isValid)

        // Structural weld check WITHOUT designForceKn / steel grade must NOT approve structural safety
        val weldBlocked = WeldingEngineeringCalculator.calculate(
            WeldingEngineeringCalculator.WeldingRequest(
                process = WeldingProcessType.GMAW_MIG_MAG,
                jointType = WeldJointType.FILLET,
                includeStructuralCheck = true,
                steelPreset = WeldSteelPreset.NONE_OMITTED,
                designForceKn = null
            )
        )
        assertTrue(weldBlocked.isValid)
        assertNotNull(weldBlocked.safetyGateBlockedNoticeTr)
        assertTrue(weldBlocked.results.none { it.key == "struct_check" })

        val cost = ProductionCostCalculator.calculate(ProductionCostCalculator.ProductionCostRequest())
        assertTrue(cost.isValid)
    }

    // -------------------------------------------------------------------------
    // TEST 6: Bakım ve Güvenilirlik Mühendisliği (Weibull, OEE, FFT, Yağlama)
    // -------------------------------------------------------------------------
    @Test
    fun `06 maintenance engines verify Weibull OEE ISO10816 BPFO DFT FFT and sensor honesty`() {
        val zeroFailure = ReliabilityWeibullOeeCalculator.calculateReliabilityAndWeibull(
            ReliabilityWeibullOeeCalculator.ReliabilityRequest(failureCount = 0)
        )
        assertFalse(zeroFailure.isValid)

        val rel = ReliabilityWeibullOeeCalculator.calculateReliabilityAndWeibull(
            ReliabilityWeibullOeeCalculator.ReliabilityRequest(
                operatingHours = 2000.0,
                failureCount = 4,
                totalRepairHours = 10.0,
                plannedProductionHours = 2050.0,
                missionTimeHours = 500.0,
                weibullBeta = 1.5,
                weibullEtaHours = 1000.0
            )
        )
        assertTrue(rel.isValid)
        // MTBF = 500, MTTR = 2.5 -> A_i = 500 / 502.5 = 99.5025%
        assertEquals(500.0, rel.results.first { it.key == "mtbf" }.numericValue!!, 1e-4)
        assertEquals(2.5, rel.results.first { it.key == "mttr" }.numericValue!!, 1e-4)

        val oee = ReliabilityWeibullOeeCalculator.calculateOee(
            ReliabilityWeibullOeeCalculator.OeeRequest(
                plannedProductionMinutes = 480.0,
                scheduledPlannedDowntimeMinutes = 30.0,
                unplannedDowntimeMinutes = 48.0, // A = 432/480 = 0.90
                idealCycleTimeSecPerUnit = 24.0,
                totalProducedUnits = 972,          // P = (24*972/60)/432 = 388.8/432 = 0.90
                defectiveUnits = 48                // Q = 924/972
            )
        )
        assertTrue(oee.isValid)
        assertEquals(90.0, oee.results.first { it.key == "avail" }.numericValue!!, 0.1)
        assertEquals(90.0, oee.results.first { it.key == "perf" }.numericValue!!, 0.1)

        val vib = PredictiveMaintenanceCalculator.evaluateVibrationSeverity(
            PredictiveMaintenanceCalculator.VibrationSeverityRequest(
                machineGroup = IsoMachineGroup.GROUP_2_MEDIUM_15_300KW,
                supportType = MachineSupportType.RIGID,
                rmsVelocityMmS = 3.2,
                peakValue = 9.6,
                speedRpm = 1480.0
            )
        )
        assertTrue(vib.isValid)
        assertTrue(vib.assumptionsAndWarnings.contains(PredictiveMaintenanceCalculator.SENSOR_HONESTY_DISCLOSURE))

        val bearingFault = PredictiveMaintenanceCalculator.calculateBearingFaultFrequencies(
            PredictiveMaintenanceCalculator.BearingFaultFrequencyRequest(
                shaftRpm = 1500.0, // fs = 25 Hz
                rollingElementCountNb = 8,
                ballDiameterBdMm = 8.0,
                pitchDiameterPdMm = 40.0,
                contactAngleDeg = 0.0
            )
        )
        assertTrue(bearingFault.isValid)
        // FTF = 0.5 * 25 * (1 - 8/40) = 12.5 * 0.8 = 10.0 Hz
        // BPFO = 8 * 10 = 80.0 Hz; BPFI = 0.5 * 8 * 25 * (1 + 0.2) = 120.0 Hz
        assertEquals(10.0, bearingFault.results.first { it.key == "ftf" }.numericValue!!, 0.01)
        assertEquals(80.0, bearingFault.results.first { it.key == "bpfo" }.numericValue!!, 0.01)
        assertEquals(120.0, bearingFault.results.first { it.key == "bpfi" }.numericValue!!, 0.01)

        // Generate synthetic deterministic 50 Hz sine wave sampled at 400 Hz -> N=64 -> peak bin k=8 -> 50 Hz
        val sampleRate = 400.0
        val samplesCsv = (0 until 64).joinToString(",") { n ->
            kotlin.math.sin(2.0 * PI * 50.0 * n / sampleRate).toString()
        }
        val fft = PredictiveMaintenanceCalculator.evaluateFftSamples(
            PredictiveMaintenanceCalculator.FftAnalysisRequest(
                samplingRateHz = sampleRate,
                rawSamplesCsv = samplesCsv,
                shaftRpm = 1500.0
            )
        )
        assertTrue(fft.calculationResult.isValid)
        assertEquals(50.0, fft.topPeaks.first().frequencyHz, 1.0)

        val lub = LubricationEquipmentCalculator.calculateLubrication(
            LubricationEquipmentCalculator.LubricationRequest(
                boreDiameterDMm = 50.0,
                outerDiameterDMm = 90.0,
                widthBMm = 20.0
            )
        )
        assertTrue(lub.isValid)
        // G = 0.005 * 90 * 20 = 9.0 g
        assertEquals(9.0, lub.results.first { it.key == "grease_g" }.numericValue!!, 0.01)
        assertTrue(lub.assumptionsAndWarnings.contains(LubricationEquipmentCalculator.MANUFACTURER_LUBRICANT_NOTICE))
    }

    // -------------------------------------------------------------------------
    // TEST 7: İnşaat ve Yapı Mühendisliği (Statik, Betonarme, Çelik EN, Zemin Dürüstlük, Metraj)
    // -------------------------------------------------------------------------
    @Test
    fun `07 civil calculators verify beam statics EN steel catalog soil honesty and quantity limits`() {
        // Basit mesnetli kiriş: q = 12 kN/m, L = 6 m -> R = qL/2 = 36 kN, M_max = qL^2/8 = 54 kN·m
        val statics = CivilStaticsCalculator.calculateBeamAndStrength(
            supportType = CivilBeamSupportType.SIMPLY_SUPPORTED,
            loadType = CivilLoadType.UNIFORM_UDL,
            spanMeters = 6.0,
            udlKnPerM = 12.0,
            pointLoadKn = 0.0,
            pointLoadDistanceMeters = 3.0,
            axialForceKn = 0.0,
            sectionShape = CivilSectionShape.RECTANGULAR,
            dim1Mm = 300.0,
            dim2Mm = 500.0
        )
        assertTrue(statics.isValid)
        assertEquals(36.0, statics.results.first { it.key == "ra" }.numericValue!!, 0.01)
        assertEquals(54.0, statics.results.first { it.key == "mmax" }.numericValue!!, 0.01)

        val rcBeam = CivilConcreteCalculator.calculateBeamSizingAndRebar(
            spanMeters = 5.0,
            designMomentKnM = 120.0,
            beamWidthMm = 300.0,
            beamHeightMm = 500.0,
            concreteClass = CivilConcreteClass.C30,
            rebarGrade = CivilRebarGrade.B420C
        )
        assertTrue(rcBeam.isValid)

        val rcCol = CivilConcreteCalculator.calculateColumnSection(
            axialLoadNdKn = 1400.0,
            columnWidthMm = 400.0,
            columnDepthMm = 400.0,
            columnHeightMeters = 3.2
        )
        assertTrue(rcCol.isValid)

        val rcSlab = CivilConcreteCalculator.calculateSlabThicknessAndRebar(
            shortSpanMeters = 4.2,
            longSpanMeters = 5.4,
            continuity = CivilSlabContinuity.BOTH_ENDS_CONTINUOUS,
            momentPerMeterKnM = 12.5
        )
        assertTrue(rcSlab.isValid)

        // EN 10365 Steel catalog check & unknown profile rejection
        val ipe300 = CivilSteelSectionsCatalog.findByDesignation("IPE 300")
        assertNotNull(ipe300)
        assertEquals(8356.0, ipe300!!.iyCm4, 0.1)

        val steelValid = CivilSteelCalculator.calculateProfileStrengthAndBuckling(
            designation = "IPE 300",
            steelGrade = CivilSteelGrade.S275,
            axialForceKn = 120.0,
            isCompression = true,
            bendingMomentYKnM = 60.0,
            bucklingLengthMeters = 4.0,
            elementLengthMeters = 4.0
        )
        assertTrue(steelValid.isValid)

        val steelUnknown = CivilSteelCalculator.calculateProfileStrengthAndBuckling(
            designation = "CUSTOM-UNKNOWN-999",
            steelGrade = CivilSteelGrade.S235,
            axialForceKn = 100.0,
            isCompression = false,
            bendingMomentYKnM = 20.0,
            bucklingLengthMeters = 3.0,
            elementLengthMeters = 3.0
        )
        assertFalse(steelUnknown.isValid)

        val boltConn = CivilSteelCalculator.calculateSimpleBoltAndWeldConnection(
            shearForceVEdKn = 140.0,
            boltDiameter = CivilBoltDiameter.M20,
            boltGrade = CivilBoltGrade.B8_8,
            boltCount = 4,
            shearPlanes = 1,
            plateThicknessMm = 12.0,
            plateSteelGrade = CivilSteelGrade.S275,
            weldThroatAMm = 5.0,
            weldTotalLengthMm = 280.0
        )
        assertTrue(boltConn.isValid)

        // CRITICAL HONESTY GUARD: missing allowableBearingKpa MUST refuse safety calculation
        val soilMissing = CivilFoundationSoilCalculator.calculateFoundationAndExcavation(
            foundationType = CivilFoundationType.ISOLATED_PAD,
            axialLoadNKn = 900.0,
            momentMKnm = 40.0,
            soilReportVerified = false,
            allowableBearingKpa = null,
            footingLengthLM = null,
            footingWidthBM = null,
            footingHeightHM = 0.6,
            excavationDepthMeters = 1.6
        )
        assertFalse(soilMissing.isValid)
        assertTrue("CIVIL_GEOTECH_DATA_GAP" in soilMissing.standardReferences)

        val soilVerified = CivilFoundationSoilCalculator.calculateFoundationAndExcavation(
            foundationType = CivilFoundationType.ISOLATED_PAD,
            axialLoadNKn = 900.0,
            momentMKnm = 40.0,
            soilReportVerified = true,
            allowableBearingKpa = 220.0,
            footingLengthLM = 2.4,
            footingWidthBM = 2.4,
            footingHeightHM = 0.6,
            excavationDepthMeters = 1.6
        )
        assertTrue(soilVerified.isValid)

        // Quantities: openings > gross wall must fail validation
        val invalidQty = CivilMaterialsQuantityCalculator.calculateProjectQuantityAndCost(
            concreteNetM3 = 50.0,
            formworkNetM2 = 120.0,
            rebarNetKg = 4500.0,
            wallGrossM2 = 80.0,
            openingsM2 = 95.0,
            plasterCoatsAreaM2 = 100.0,
            paintAreaM2 = 100.0,
            screedFloorAreaM2 = 60.0,
            screedThicknessCm = 5.0,
            wastePercent = 5.0,
            concreteUnitPrice = 3000.0,
            formworkUnitPrice = 400.0,
            rebarUnitPricePerKg = 25.0,
            wallUnitPricePerM2 = 350.0,
            plasterPaintUnitPricePerM2 = 180.0,
            screedUnitPricePerM3 = 2200.0
        )
        assertFalse(invalidQty.isValid)
    }

    // -------------------------------------------------------------------------
    // TEST 8: Ortak Mühendislik Araçları (Birim Dönüşümü, Isı, Geometri, Malzeme)
    // -------------------------------------------------------------------------
    @Test
    fun `08 shared tools verify offset temperature conversion geometry FOS and material catalog`() {
        val tempCat = UnitConverterEngine.categories.first { it.id == "temperature" }
        val degC = tempCat.units.first { it.symbol == "°C" }
        val degF = tempCat.units.first { it.symbol == "°F" }
        val kelvin = tempCat.units.first { it.symbol == "K" }

        assertEquals(-40.0, UnitConverterEngine.convert(-40.0, degC, degF), 1e-6)
        assertEquals(212.0, UnitConverterEngine.convert(100.0, degC, degF), 1e-6)
        assertEquals(373.15, UnitConverterEngine.convert(100.0, degC, kelvin), 1e-6)

        val pressCat = UnitConverterEngine.categories.first { it.id == "pressure" }
        val bar = pressCat.units.first { it.symbol == "bar" }
        val kpa = pressCat.units.first { it.symbol == "kPa" }
        assertEquals(100.0, UnitConverterEngine.convert(1.0, bar, kpa), 1e-4)

        val heat = HeatCalculator.calculateHeatEnergy(massKg = 10.0, specificHeatJPerKgK = 4186.0, deltaTCelsius = 50.0, durationSeconds = 1000.0)
        assertEquals(2093.0, heat.heatEnergyKiloJoules, 0.1)

        val interp = CommonEngineeringCalculators.calculateLinearInterpolation(10.0, 20.0, 50.0, 100.0, 30.0)
        assertTrue(interp is CommonCalcOutcome.Success)
        assertEquals(60.0, (interp as CommonCalcOutcome.Success).data.yResult, 1e-6)

        val zeroSlope = CommonEngineeringCalculators.calculateLinearInterpolation(10.0, 20.0, 10.0, 50.0, 15.0)
        assertTrue(zeroSlope is CommonCalcOutcome.ValidationError)

        val geom2d = CommonEngineeringCalculators.calculateGeometric2D(Geometric2DShape.RECTANGLE, 100.0, 200.0)
        assertTrue(geom2d is CommonCalcOutcome.Success)
        assertEquals(20000.0, (geom2d as CommonCalcOutcome.Success).data.areaMm2, 1e-4)

        val geom3d = CommonEngineeringCalculators.calculateGeometric3D(Geometric3DShape.CYLINDER, 100.0, 200.0, densityKgPerM3 = 7850.0)
        assertTrue(geom3d is CommonCalcOutcome.Success)

        val means = CommonEngineeringCalculators.calculateMeans(
            listOf(WeightedValueEntry(10.0, 1.0), WeightedValueEntry(20.0, 3.0))
        )
        assertTrue(means is CommonCalcOutcome.Success)
        assertEquals(17.5, (means as CommonCalcOutcome.Success).data.weightedMean, 1e-6)

        val sf = CommonEngineeringCalculators.calculateSafetyFactor(limitValue = 235.0, workingValue = 117.5)
        assertTrue(sf is CommonCalcOutcome.Success)
        assertEquals(2.0, (sf as CommonCalcOutcome.Success).data.safetyFactor, 1e-6)

        // Material library check: every entry must have non-blank name & standardSource
        assertTrue(MaterialRepository.materials.size >= 70)
        assertTrue(MaterialRepository.materials.all { it.name.isNotBlank() && it.standardSource.isNotBlank() && it.density > 0.0 })
    }

    // -------------------------------------------------------------------------
    // TEST 9: Disk Üzerinde Room Veritabanı Sürekliliği (Yeniden Başlatma) & Kullanıcı İzolasyonu
    // -------------------------------------------------------------------------
    @Test
    fun `09 disk backed Room DB persists all records across close reopen and isolates user data`() = runBlocking {
        val dbFile = File(context.cacheDir, "p10_persist_${UUID.randomUUID()}.db").also { tempDbFiles.add(it) }
        val sealFile = File(context.cacheDir, "p10_seal_${UUID.randomUUID()}.db").also { tempDbFiles.add(it) }

        fun openAppDb(): AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, dbFile.path)
            .allowMainThreadQueries()
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7
            )
            .build()

        fun openSealDb(): SealDatabase = Room.databaseBuilder(context, SealDatabase::class.java, sealFile.path)
            .allowMainThreadQueries()
            .build()

        val db1 = openAppDb()
        val seal1 = openSealDb()
        try {
            val calcId = db1.calculationDao().insertCalculation(
                CalculationEntity(
                    title = "P10 Dişli Testi",
                    category = "Dişli",
                    inputSummary = "m=3, z1=20, z2=40",
                    resultSummary = "a=90.0 mm"
                )
            )
            db1.favoriteDao().insertIgnore(
                FavoriteEntity(
                    uniqueKey = "CALC|gear|p10",
                    itemType = "CALC",
                    moduleKey = "gear",
                    title = "P10 Favori Dişli",
                    subtitle = "m=3",
                    sourceCalculationId = calcId
                )
            )
            db1.noteDao().insert(
                NoteEntity(
                    noteUuid = "note-p10-1",
                    title = "P10 Teknik Not",
                    content = "ISO 286 H7/g6 mil toleransı doğrulandı.",
                    tagsCsv = "p10,rulman",
                    isPinned = true
                )
            )
            db1.maintenanceDao().insertEquipment(
                MaintenanceEquipmentEntity(
                    ownerUid = "user-a",
                    assetCode = "EQ-A-01",
                    name = "A Kullanıcısı Pompası",
                    location = "Hat-1",
                    modelSerial = "SN-A1"
                )
            )
            db1.maintenanceDao().insertEquipment(
                MaintenanceEquipmentEntity(
                    ownerUid = "user-b",
                    assetCode = "EQ-B-01",
                    name = "B Kullanıcısı Fanı",
                    location = "Hat-2",
                    modelSerial = "SN-B1"
                )
            )
            db1.maintenanceDao().insertPlan(
                MaintenancePlanEntity(
                    ownerUid = "",
                    equipmentName = "Misafir Kompresör",
                    title = "Günlük Filtre Kontrolü",
                    periodType = "DAILY",
                    intervalDays = 1,
                    nextDueTimestamp = System.currentTimeMillis() + 86_400_000L
                )
            )
            db1.aiChatDao().upsertConversation(
                AiConversationEntity(
                    conversationUuid = "conv-a",
                    ownerUid = "user-a",
                    title = "User A AI Konuşması"
                )
            )
            db1.aiChatDao().insertMessage(
                AiMessageEntity(
                    messageUuid = "msg-a-1",
                    conversationUuid = "conv-a",
                    ownerUid = "user-a",
                    isUser = true,
                    text = "IPE 300 eğilme kontrolü"
                )
            )
            db1.aiChatDao().upsertConversation(
                AiConversationEntity(
                    conversationUuid = "conv-b",
                    ownerUid = "user-b",
                    title = "User B AI Konuşması"
                )
            )
            seal1.sealCatalogDao().insertAll(
                listOf(
                    SealCatalogEntity(
                        manufacturer = "SKF",
                        code = "CR 25x47x7 HMSA10 RG",
                        series = "HMSA10",
                        innerDiameterMm = 25.0,
                        outerDiameterMm = 47.0,
                        widthMm = 7.0,
                        sealType = "Çift dudaklı radyal mil keçesi",
                        lipType = "Yaylı ana dudak + toz dudağı",
                        hasDustLip = true,
                        housingType = "Kauçuk kaplı dış gövde",
                        material = "NBR",
                        materialCompoundCode = "RG (72 NBR)",
                        standards = "DIN 3760 / ISO 6194-1",
                        standardComplianceScope = "SKF HMS5/HMSA10 kataloğu",
                        minTempC = -40.0,
                        maxTempC = 100.0,
                        maxPressureBar = 0.5,
                        maxSpeedMps = 14.0,
                        fluidCompatibilitySummary = "Mineral yağ ve greslerle uyumlu",
                        shaftSurfaceRequirement = "Ra 0.2-0.8 µm, >= 45 HRC",
                        operatingNotes = "P10 DB süreklilik testi",
                        technicalDocumentName = "SKF Industrial Shaft Seals",
                        catalogSource = "SKF Seals",
                        catalogUpdateDate = "2024"
                    )
                )
            )
        } finally {
            db1.close()
            seal1.close()
        }

        // Reopen DB from disk and verify survival + strict per-owner isolation
        val db2 = openAppDb()
        val seal2 = openSealDb()
        try {
            assertEquals(1, db2.calculationDao().getAllCalculations().first().size)
            assertEquals(1, db2.favoriteDao().getAllFavorites().first().size)
            assertEquals("P10 Teknik Not", db2.noteDao().getNoteByUuid("note-p10-1")?.title)

            val userAEq = db2.maintenanceDao().observeEquipment("user-a").first()
            val userBEq = db2.maintenanceDao().observeEquipment("user-b").first()
            val guestPlans = db2.maintenanceDao().getPlansSnapshot("")
            assertEquals(1, userAEq.size)
            assertEquals("EQ-A-01", userAEq.single().assetCode)
            assertEquals(1, userBEq.size)
            assertEquals("EQ-B-01", userBEq.single().assetCode)
            assertEquals(1, guestPlans.size)

            val userAConvs = db2.aiChatDao().getConversationsSnapshot("user-a")
            val userBConvs = db2.aiChatDao().getConversationsSnapshot("user-b")
            assertEquals(listOf("conv-a"), userAConvs.map { it.conversationUuid })
            assertEquals(listOf("conv-b"), userBConvs.map { it.conversationUuid })
            assertTrue(db2.aiChatDao().observeMessages("conv-a", "user-b").first().isEmpty())
            assertEquals(1, db2.aiChatDao().observeMessages("conv-a", "user-a").first().size)

            assertEquals(1, seal2.sealCatalogDao().getCount())
        } finally {
            db2.close()
            seal2.close()
        }
    }

    // -------------------------------------------------------------------------
    // TEST 10: Güvenlik, Admin Erişim Kısıtlaması ve Google Play Politikası Uyumu
    // -------------------------------------------------------------------------
    @Test
    fun `10 security admin authorization blocks non-admins and manifest complies with Play policy`() {
        // Admin bootstrap gate strictly requires verified admin email
        assertFalse(AdminAccessConfig.isBootstrapAdmin(null, true))
        assertFalse(AdminAccessConfig.isBootstrapAdmin("", true))
        assertFalse(AdminAccessConfig.isBootstrapAdmin(AdminAccessConfig.BOOTSTRAP_ADMIN_EMAIL, isEmailVerified = false))
        assertFalse(AdminAccessConfig.isBootstrapAdmin("user@example.com", isEmailVerified = true))
        assertTrue(AdminAccessConfig.isBootstrapAdmin("KaplanSefik468@gmail.com", isEmailVerified = true))

        // Unauthorized AdminViewModel must never remain loading or expose admin data
        val unauthorizedVm = AdminViewModel(
            adminRepository = AdminRepository(context),
            membershipRepository = MembershipRepository(context),
            isAuthorizedAdmin = false
        )
        assertFalse(unauthorizedVm.uiState.value.isLoading)
        assertNotNull(unauthorizedVm.uiState.value.errorMessage)
        assertTrue(unauthorizedVm.uiState.value.users.isEmpty())

        // AdminPanelScreen UI blocks unauthorized and blank-UID access
        composeRule.setContent {
            KaplanMekanikTheme {
                Box(modifier = Modifier.size(412.dp, 800.dp)) {
                    ProvideKaplanLayoutInfo {
                        AdminPanelScreen(
                            isAuthorizedAdmin = false,
                            currentUid = "regular-user-123",
                            onNavigateBack = {}
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithTag("admin_unauthorized_card").assertIsDisplayed()

        // Manifest & Play Store metadata compliance checks
        val appTitle = context.getString(R.string.app_name)
        assertTrue(appTitle.length in 3..30)
        assertFalse(appTitle.contains("FREE", ignoreCase = true))
        assertFalse(appTitle.contains("BEST", ignoreCase = true))

        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val permissions = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertFalse(permissions.contains("android.permission.READ_EXTERNAL_STORAGE"))
        assertFalse(permissions.contains("android.permission.WRITE_EXTERNAL_STORAGE"))
        assertFalse(permissions.contains("android.permission.READ_MEDIA_IMAGES"))
        assertFalse(permissions.contains("android.permission.READ_MEDIA_VIDEO"))
    }

    // -------------------------------------------------------------------------
    // TEST 11: Uçtan Uca Compose Arayüz, IME Klavye Görünümü & Responsive Matrix
    // -------------------------------------------------------------------------
    @Test
    fun `11 interactive screens across disciplines render cleanly in compact IME landscape and tablet viewports`() {
        val offlineGateway = object : MechanicalVisionGateway {
            override suspend fun analyzePartImages(
                images: List<android.graphics.Bitmap>,
                userNotes: String,
                dimensionHint: PartDimensionsInput?
            ): Result<PartVisualAnalysisResult> = Result.failure(PartVisionException("Offline test stub"))

            override suspend fun askFollowUpQuestion(
                question: String,
                activeAnalysis: PartVisualAnalysisResult?,
                catalogSummary: String?,
                chatHistory: List<AiChatTurn>
            ): Result<String> = Result.failure(PartVisionException("Offline test stub"))
        }
        val offlineVm = PartRecognitionViewModel(
            gateway = offlineGateway,
            connectivityChecker = object : NetworkConnectivityChecker {
                override fun isConnected(): Boolean = false
            },
            bearingRepository = bearingRepo,
            sealRepository = sealRepo,
            aiConversationRepository = aiRepo,
            noteRepository = noteRepo,
            calculationRepository = calcRepo,
            favoriteRepository = favRepo
        )

        var step by mutableIntStateOf(0)
        val specs: List<Triple<Dp, Dp, Float>> = listOf(
            Triple(320.dp, 420.dp, 1.15f), // 0: Automation compact IME
            Triple(360.dp, 640.dp, 1.0f),  // 1: Manufacturing compact phone
            Triple(360.dp, 640.dp, 1.0f),  // 2: Electrical compact phone
            Triple(800.dp, 360.dp, 1.0f),  // 3: Maintenance landscape phone
            Triple(840.dp, 1100.dp, 1.30f),// 4: Civil tablet + huge fontScale
            Triple(393.dp, 760.dp, 1.0f),  // 5: Shared technical calcs
            Triple(412.dp, 760.dp, 1.0f),  // 6: Notes screen
            Triple(412.dp, 800.dp, 1.0f)   // 7: Assistant offline screen
        )

        composeRule.setContent {
            val (width, height, fontScale) = specs[step]
            KaplanMekanikTheme {
                CompositionLocalProvider(LocalDensity provides Density(density = 2.0f, fontScale = fontScale)) {
                    key(step) {
                        Box(modifier = Modifier.size(width, height)) {
                            ProvideKaplanLayoutInfo {
                                when (step) {
                                    0 -> AutomationToolScreen(
                                        initialToolKey = "auto_4_20_ma",
                                        repository = calcRepo,
                                        onNavigateBack = {}
                                    )
                                    1 -> ManufacturingToolScreen(
                                        initialToolKey = "mfg_machining_cutting",
                                        repository = calcRepo,
                                        onNavigateBack = {}
                                    )
                                    2 -> ElectricalToolScreen(
                                        initialToolKey = "elec_cable_sizing",
                                        repository = calcRepo,
                                        onNavigateBack = {}
                                    )
                                    3 -> MaintenanceToolScreen(
                                        initialToolKey = "maint_oee_mtbf",
                                        repository = calcRepo,
                                        maintenanceRepository = maintRepo,
                                        ownerUid = "",
                                        noteRepository = noteRepo,
                                        onNavigateBack = {}
                                    )
                                    4 -> CivilToolScreen(
                                        initialToolKey = "civil_beam_column_statics",
                                        repository = calcRepo,
                                        noteRepository = noteRepo,
                                        onNavigateBack = {}
                                    )
                                    5 -> SharedTechnicalCalcsScreen(
                                        repository = calcRepo,
                                        noteRepository = noteRepo,
                                        onNavigateBack = {},
                                        initialTab = SharedCalcTab.INTERPOLATION
                                    )
                                    6 -> NotesScreen(
                                        noteRepository = noteRepo,
                                        onNavigateBack = {}
                                    )
                                    else -> AssistantScreen(
                                        onNavigateBack = {},
                                        bearingCatalogRepository = bearingRepo,
                                        sealCatalogRepository = sealRepo,
                                        partViewModel = offlineVm,
                                        aiConversationRepository = aiRepo,
                                        noteRepository = noteRepo,
                                        calculationRepository = calcRepo,
                                        favoriteRepository = favRepo,
                                        currentOwnerUid = ""
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val checks = listOf(
            Pair("automation_tool_host_screen", "btn_auto_calculate"),
            Pair("manufacturing_tool_host_screen", "btn_mfg_calculate"),
            Pair("electrical_tool_host_screen", null),
            Pair("maintenance_tool_host_screen", "btn_maint_calculate"),
            Pair("civil_tool_host_screen", "btn_civil_calculate"),
            Pair("shared_technical_calcs_screen", null),
            Pair("btn_create_note", null),
            Pair("p4_mode_tab_chat", null)
        )

        checks.forEachIndexed { idx, (rootOrVisibleTag, clickTag) ->
            step = idx
            composeRule.waitForIdle()
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val (width, height, _) = specs[idx]
            val node = composeRule.onNodeWithTag(rootOrVisibleTag)
            node.assertIsDisplayed()
            val bounds = node.getBoundsInRoot()
            assertTrue("Taşma tespit edildi ($rootOrVisibleTag @ $width): right=${bounds.right}", bounds.right <= width + 1.dp)
            assertTrue("Taşma tespit edildi ($rootOrVisibleTag @ $height): bottom=${bounds.bottom}", bounds.bottom <= height + 1.dp)
            if (clickTag != null) {
                val scrollers = composeRule.onAllNodes(hasScrollToNodeAction())
                val scrollerCount = scrollers.fetchSemanticsNodes().size
                for (sIdx in 0 until scrollerCount) {
                    runCatching { scrollers[sIdx].performScrollToNode(hasTestTag(clickTag)) }
                }
                composeRule.waitForIdle()
                composeRule.onNodeWithTag(clickTag).performScrollTo().performClick()
                composeRule.waitForIdle()
            }
        }
    }
}
