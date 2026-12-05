package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.SealDatabase
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.NoteRepository
import com.example.domain.ai.KaplanAiCalculationBridge
import com.example.domain.ai.KaplanAiDisciplineDetector
import com.example.domain.fluid.FluidFlowUnit
import com.example.domain.fluid.FluidPressureUnit
import com.example.domain.fluid.FluidTemperatureUnit
import com.example.domain.fluid.GasFlowRegime
import com.example.domain.fluid.PneumaticCylinderSpec
import com.example.domain.fluid.ProportionalValveInput
import com.example.domain.fluid.ValveAndPneumaticAirCalculator
import com.example.domain.fluid.ValveCoefficientUnit
import com.example.domain.fluid.ValveServiceType
import com.example.domain.fluid.ValveSolveMode
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.PlatformModuleRegistry
import com.example.domain.platform.TechnicalStandardsRegistry
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.fluid.ValveAndPneumaticAirScreen
import com.example.ui.theme.KaplanMekanikTheme
import androidx.compose.runtime.CompositionLocalProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ValveAndPneumaticP4Test {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var calcRepo: CalculationRepository
    private lateinit var noteRepo: NoteRepository
    private lateinit var favRepo: FavoriteRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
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
        favRepo = FavoriteRepository(
            favoriteDao = appDb.favoriteDao(),
            calculationDao = appDb.calculationDao(),
            sealCatalogDao = sealDb.sealCatalogDao(),
            autoSync = false
        )
    }

    @After
    fun teardown() {
        appDb.close()
        sealDb.close()
    }

    // -------------------------------------------------------------------------
    // 1. ORANSAL VALF: SIVI AKIŞI, Kv <-> Cv VE BİRİM DÖNÜŞÜM DOĞRULAMASI
    // -------------------------------------------------------------------------
    @Test
    fun `proportional valve liquid sizing matches independent textbook reference`() {
        // Independent check: Water rho=1000 kg/m3 (Gf=1.0), Q=10 m3/h, P1=4 bar(g), P2=0 bar(g) => dP=4 bar
        // Kv = 10 * sqrt(1 / 4) = 5.0 m3/h; Cv = 5.0 / 0.865 = 5.780347 US gpm
        val res = ValveAndPneumaticAirCalculator.calculateProportionalValve(
            ProportionalValveInput(
                serviceType = ValveServiceType.LIQUID,
                solveMode = ValveSolveMode.SOLVE_KV_CV,
                presetId = "custom_liquid",
                flowValue = 10.0,
                flowUnit = FluidFlowUnit.M3_H,
                inletPressure = 4.0,
                outletPressure = 0.0,
                pressureUnit = FluidPressureUnit.BAR_G,
                temperature = 20.0,
                temperatureUnit = FluidTemperatureUnit.CELSIUS,
                densityKgM3 = 1000.0
            )
        )
        assertTrue(res.isValid)
        assertEquals(5.0, res.kv!!, 1e-6)
        assertEquals(5.0 / 0.865, res.cv!!, 1e-5)
        assertEquals(4.0, res.deltaPBar!!, 1e-6)

        // Reverse check: Hydraulic oil rho=870 kg/m3, Q=100 L/min (6.0 m3/h), dP=5 bar
        // Expected Kv = 6.0 * sqrt(0.87 / 5.0) = 2.502798 m3/h
        val oilRes = ValveAndPneumaticAirCalculator.calculateProportionalValve(
            ProportionalValveInput(
                serviceType = ValveServiceType.LIQUID,
                solveMode = ValveSolveMode.SOLVE_KV_CV,
                presetId = "hyd_oil_vg46",
                flowValue = 100.0,
                flowUnit = FluidFlowUnit.L_MIN,
                inletPressure = 500.0,
                outletPressure = 0.0,
                pressureUnit = FluidPressureUnit.KPA_G,
                temperature = 104.0,
                temperatureUnit = FluidTemperatureUnit.FAHRENHEIT, // 40 C
                densityKgM3 = 870.0
            )
        )
        assertTrue(oilRes.isValid)
        val expectedOilKv = 6.0 * sqrt(0.87 / 5.0)
        assertEquals(expectedOilKv, oilRes.kv!!, 1e-5)
        assertEquals(313.15, oilRes.temperatureKelvin!!, 1e-3)

        // Solve Flow using computed Kv -> should return 100 L/min (6.0 m3/h)
        val flowSolve = ValveAndPneumaticAirCalculator.calculateProportionalValve(
            ProportionalValveInput(
                serviceType = ValveServiceType.LIQUID,
                solveMode = ValveSolveMode.SOLVE_FLOW,
                presetId = "hyd_oil_vg46",
                valveCoefficientValue = expectedOilKv,
                valveCoefficientUnit = ValveCoefficientUnit.KV,
                inletPressure = 5.0,
                outletPressure = 0.0,
                pressureUnit = FluidPressureUnit.BAR_G,
                densityKgM3 = 870.0
            )
        )
        assertTrue(flowSolve.isValid)
        assertEquals(6.0, flowSolve.volumetricOrNormalFlowBase!!, 1e-4)
        assertEquals(100.0, flowSolve.flowAlt1!!, 1e-2)

        // Solve DeltaP using Kv=5.0, Q=10 m3/h water => dP = 4 bar
        val dpSolve = ValveAndPneumaticAirCalculator.calculateProportionalValve(
            ProportionalValveInput(
                serviceType = ValveServiceType.LIQUID,
                solveMode = ValveSolveMode.SOLVE_DELTA_P,
                presetId = "custom_liquid",
                flowValue = 10.0,
                flowUnit = FluidFlowUnit.M3_H,
                valveCoefficientValue = 5.0,
                valveCoefficientUnit = ValveCoefficientUnit.KV,
                inletPressure = 10.0,
                pressureUnit = FluidPressureUnit.BAR_G,
                densityKgM3 = 1000.0
            )
        )
        assertTrue(dpSolve.isValid)
        assertEquals(4.0, dpSolve.deltaPBar!!, 1e-4)

        // Direct Kv <-> Cv conversion
        val kvToCv = ValveAndPneumaticAirCalculator.calculateProportionalValve(
            ProportionalValveInput(
                serviceType = ValveServiceType.LIQUID,
                solveMode = ValveSolveMode.CONVERT_KV_CV,
                presetId = "water",
                valveCoefficientValue = 10.0,
                valveCoefficientUnit = ValveCoefficientUnit.CV
            )
        )
        assertTrue(kvToCv.isValid)
        assertEquals(8.65, kvToCv.kv!!, 1e-6)
        assertEquals(10.0, kvToCv.cv!!, 1e-6)
    }

    // -------------------------------------------------------------------------
    // 2. ORANSAL VALF: SIKIŞTIRILABİLİR GAZ AKIŞI & BOĞULMUŞ (CHOKED) AKIŞ
    // -------------------------------------------------------------------------
    @Test
    fun `proportional valve compressible gas sizing verifies subcritical choked and IEC xT physics`() {
        // Subcritical Air (20 C = 293.15 K, rho_n = 1.293 kg/Nm3)
        // P1 = 6 bar(g) = 7.01325 bar(a), P2 = 5 bar(g) = 6.01325 bar(a), dP = 1.0 bar (> 0.5*P1 => subcritical)
        // VDI 2173: Qn = 514 * Kv * sqrt((dP * P2abs)/(rho_n * T1))
        val p1Abs = 7.01325
        val p2Abs = 6.01325
        val tK = 293.15
        val rhoN = 1.293
        val qn = 500.0
        val expectedSubKv = qn / (514.0 * sqrt((1.0 * p2Abs) / (rhoN * tK)))

        val subRes = ValveAndPneumaticAirCalculator.calculateProportionalValve(
            ProportionalValveInput(
                serviceType = ValveServiceType.GAS,
                solveMode = ValveSolveMode.SOLVE_KV_CV,
                presetId = "air",
                flowValue = qn,
                flowUnit = FluidFlowUnit.NM3_H,
                inletPressure = 6.0,
                outletPressure = 5.0,
                pressureUnit = FluidPressureUnit.BAR_G,
                temperature = 20.0,
                temperatureUnit = FluidTemperatureUnit.CELSIUS,
                densityKgM3 = rhoN
            )
        )
        assertTrue(subRes.isValid)
        assertEquals(GasFlowRegime.SUBCRITICAL, subRes.gasRegime)
        assertEquals(expectedSubKv, subRes.kv!!, 1e-5)
        assertTrue(
            "Without manufacturer xT, must clearly present preliminary sizing honesty notice",
            subRes.honestyNoticeTr.contains("ön boyutlandırma", ignoreCase = true)
        )

        // Choked flow saturation: with fixed Kv=2.0 and P1=6 bar(g), lowering P2 from 0 bar(g) to -0.5 bar(g) must NOT increase Qn
        val chokedAt0BarG = ValveAndPneumaticAirCalculator.calculateProportionalValve(
            ProportionalValveInput(
                serviceType = ValveServiceType.GAS,
                solveMode = ValveSolveMode.SOLVE_FLOW,
                presetId = "air",
                valveCoefficientValue = 2.0,
                valveCoefficientUnit = ValveCoefficientUnit.KV,
                inletPressure = 6.0,
                outletPressure = 0.0,
                pressureUnit = FluidPressureUnit.BAR_G,
                temperature = 20.0,
                densityKgM3 = rhoN
            )
        )
        val chokedAtVacuum = ValveAndPneumaticAirCalculator.calculateProportionalValve(
            ProportionalValveInput(
                serviceType = ValveServiceType.GAS,
                solveMode = ValveSolveMode.SOLVE_FLOW,
                presetId = "air",
                valveCoefficientValue = 2.0,
                valveCoefficientUnit = ValveCoefficientUnit.KV,
                inletPressure = 6.0,
                outletPressure = -0.5,
                pressureUnit = FluidPressureUnit.BAR_G,
                temperature = 20.0,
                densityKgM3 = rhoN
            )
        )
        assertTrue(chokedAt0BarG.isValid && chokedAtVacuum.isValid)
        assertEquals(GasFlowRegime.CHOKED_CRITICAL, chokedAt0BarG.gasRegime)
        assertEquals(GasFlowRegime.CHOKED_CRITICAL, chokedAtVacuum.gasRegime)
        val expectedChokedQn = 257.0 * 2.0 * p1Abs / sqrt(rhoN * tK)
        assertEquals(expectedChokedQn, chokedAt0BarG.volumetricOrNormalFlowBase!!, 1e-4)
        assertEquals(
            "Choked mass/normal flow cannot grow below critical pressure ratio",
            chokedAt0BarG.volumetricOrNormalFlowBase!!,
            chokedAtVacuum.volumetricOrNormalFlowBase!!,
            1e-6
        )

        // Optional manufacturer xT path (IEC 60534-2-1 Y expansion factor)
        val xtRes = ValveAndPneumaticAirCalculator.calculateProportionalValve(
            ProportionalValveInput(
                serviceType = ValveServiceType.GAS,
                solveMode = ValveSolveMode.SOLVE_KV_CV,
                presetId = "air",
                flowValue = 500.0,
                flowUnit = FluidFlowUnit.NM3_H,
                inletPressure = 6.0,
                outletPressure = 5.0,
                pressureUnit = FluidPressureUnit.BAR_G,
                temperature = 20.0,
                densityKgM3 = rhoN,
                gammaRatio = 1.40,
                manufacturerXt = 0.72
            )
        )
        assertTrue(xtRes.isValid)
        assertNotNull(xtRes.expansionFactorY)
        val expectedX = 1.0 / p1Abs
        val expectedY = 1.0 - expectedX / (3.0 * 1.0 * 0.72)
        assertEquals(expectedY, xtRes.expansionFactorY!!, 1e-5)
    }

    // -------------------------------------------------------------------------
    // 3. PNÖMATİK SİLİNDİR HAVA TÜKETİMİ & ÇOKLU SİLİNDİR / KOMPRESÖR HESABI
    // -------------------------------------------------------------------------
    @Test
    fun `pneumatic single double acting multi cylinder and compressor sizing matches reference`() {
        // Double acting cylinder D=63 mm, d=20 mm, stroke=200 mm, P=6 bar(g), n=15 cycles/min
        val kp6 = (6.0 + 1.01325) / 1.01325
        val geoDoubleL = ((PI / 4.0) * (63.0.pow(2) + (63.0.pow(2) - 20.0.pow(2))) * 200.0) / 1_000_000.0
        val expectedDoubleNlMin = geoDoubleL * kp6 * 15.0

        val doubleOnly = ValveAndPneumaticAirCalculator.calculatePneumaticAirSystem(
            cylinders = listOf(
                PneumaticCylinderSpec(
                    id = "c1",
                    label = "Ana Baskı Silindiri",
                    isDoubleActing = true,
                    pistonDiameterMm = 63.0,
                    rodDiameterMm = 20.0,
                    strokeMm = 200.0,
                    cyclesPerMinute = 15.0,
                    workingPressure = 6.0,
                    pressureUnit = FluidPressureUnit.BAR_G,
                    quantity = 1
                )
            ),
            simultaneityFactor = 1.0,
            leakageAllowancePct = 0.0,
            safetyMarginPct = 0.0
        )
        assertTrue(doubleOnly.isValid)
        assertEquals(geoDoubleL, doubleOnly.breakdowns.single().geometricVolumePerCycleLiters, 1e-6)
        assertEquals(expectedDoubleNlMin, doubleOnly.totalNetNlPerMin, 1e-4)
        assertEquals(expectedDoubleNlMin * 0.06, doubleOnly.totalNetNm3PerHour, 1e-5)
        assertEquals(expectedDoubleNlMin * 60.0, doubleOnly.totalNetNlPerHour, 1e-2)

        // Single acting cylinder D=50 mm, stroke=100 mm, P=5 bar(g), n=20 cycles/min
        val kp5 = (5.0 + 1.01325) / 1.01325
        val geoSingleL = ((PI / 4.0) * 50.0.pow(2) * 100.0) / 1_000_000.0
        val expectedSingleNlMin = geoSingleL * kp5 * 20.0

        val combined = ValveAndPneumaticAirCalculator.calculatePneumaticAirSystem(
            cylinders = listOf(
                PneumaticCylinderSpec("c1", "Çift Etkili (2x)", true, 63.0, 20.0, 200.0, 15.0, 6.0, FluidPressureUnit.BAR_G, quantity = 2),
                PneumaticCylinderSpec("c2", "Tek Etkili (3x)", false, 50.0, 0.0, 100.0, 20.0, 5.0, FluidPressureUnit.BAR_G, quantity = 3)
            ),
            simultaneityFactor = 0.85,
            leakageAllowancePct = 15.0,
            safetyMarginPct = 20.0
        )
        assertTrue(combined.isValid)
        val expectedCombinedNet = expectedDoubleNlMin * 2.0 + expectedSingleNlMin * 3.0
        val expectedComp = expectedCombinedNet * 0.85 * 1.15 * 1.20
        assertEquals(expectedCombinedNet, combined.totalNetNlPerMin, 1e-3)
        assertEquals(expectedComp, combined.compressorRequiredNlPerMin, 1e-3)
        assertTrue(combined.estimatedPowerHighKw > combined.estimatedPowerLowKw)
        assertTrue(combined.assumptionsAndWarnings.any { it.contains("ÖN TAHMİN", ignoreCase = true) })
    }

    // -------------------------------------------------------------------------
    // 4. SINIR, BOŞ, SIFIR VE NEGATİF GİRDİ DOĞRULAMALARI
    // -------------------------------------------------------------------------
    @Test
    fun `invalid zero negative reversed pressure and rod errors are cleanly rejected`() {
        val zeroFlow = ValveAndPneumaticAirCalculator.calculateProportionalValve(
            ProportionalValveInput(
                serviceType = ValveServiceType.LIQUID,
                solveMode = ValveSolveMode.SOLVE_KV_CV,
                presetId = "water",
                flowValue = 0.0,
                inletPressure = 5.0,
                outletPressure = 2.0,
                densityKgM3 = 1000.0
            )
        )
        assertFalse(zeroFlow.isValid)
        assertTrue(zeroFlow.validationErrors.isNotEmpty())

        val reversedPressure = ValveAndPneumaticAirCalculator.calculateProportionalValve(
            ProportionalValveInput(
                serviceType = ValveServiceType.GAS,
                solveMode = ValveSolveMode.SOLVE_KV_CV,
                presetId = "air",
                flowValue = 100.0,
                flowUnit = FluidFlowUnit.NM3_H,
                inletPressure = 3.0,
                outletPressure = 4.0,
                densityKgM3 = 1.293
            )
        )
        assertFalse(reversedPressure.isValid)
        assertTrue(reversedPressure.validationErrors.any { it.contains("P₁") && it.contains("P₂") })

        val impossibleTemp = ValveAndPneumaticAirCalculator.calculateProportionalValve(
            ProportionalValveInput(
                serviceType = ValveServiceType.GAS,
                solveMode = ValveSolveMode.SOLVE_KV_CV,
                presetId = "air",
                flowValue = 100.0,
                flowUnit = FluidFlowUnit.NM3_H,
                inletPressure = 5.0,
                outletPressure = 2.0,
                temperature = -300.0,
                densityKgM3 = 1.293
            )
        )
        assertFalse(impossibleTemp.isValid)

        val impossibleChokedDeltaP = ValveAndPneumaticAirCalculator.calculateProportionalValve(
            ProportionalValveInput(
                serviceType = ValveServiceType.GAS,
                solveMode = ValveSolveMode.SOLVE_DELTA_P,
                presetId = "air",
                flowValue = 50000.0,
                flowUnit = FluidFlowUnit.NM3_H,
                valveCoefficientValue = 1.0,
                valveCoefficientUnit = ValveCoefficientUnit.KV,
                inletPressure = 5.0,
                densityKgM3 = 1.293
            )
        )
        assertFalse(impossibleChokedDeltaP.isValid)

        val badCylinder = ValveAndPneumaticAirCalculator.calculatePneumaticAirSystem(
            cylinders = listOf(
                PneumaticCylinderSpec(
                    id = "bad",
                    label = "Hatalı Silindir",
                    isDoubleActing = true,
                    pistonDiameterMm = 40.0,
                    rodDiameterMm = 45.0,
                    strokeMm = 0.0,
                    cyclesPerMinute = -5.0,
                    workingPressure = -1.5,
                    quantity = 0
                )
            )
        )
        assertFalse(badCylinder.isValid)
        assertTrue(badCylinder.validationErrors.size >= 4)
    }

    // -------------------------------------------------------------------------
    // 5. PDF DIŞA AKTARMA, REGISTRY & KAPLAN AI ENTEGRASYON DOĞRULAMASI
    // -------------------------------------------------------------------------
    @Test
    fun `pdf export standards registry and KAPLAN AI bridge work cleanly for P4`() {
        val mod = PlatformModuleRegistry.modules.firstOrNull { it.moduleKey == "hyd_valve_orifice_sizing" }
        assertNotNull(mod)
        assertEquals("hyd_valve_orifice_sizing", mod!!.route)
        assertEquals(EngineeringDiscipline.HYDRAULIC_PNEUMATIC, mod.discipline)
        assertNotNull(TechnicalStandardsRegistry.findById("IEC_60534"))
        assertNotNull(TechnicalStandardsRegistry.findById("ISO_8778"))

        val pneuRes = ValveAndPneumaticAirCalculator.calculatePneumaticAirSystem(
            cylinders = listOf(
                PneumaticCylinderSpec("c1", "Test", true, 63.0, 20.0, 200.0, 15.0, 6.0)
            )
        )
        val pdfFile = pneuRes.toUnifiedReport().exportPdf(context, share = false)
        assertNotNull("PDF report must be generated", pdfFile)
        assertTrue(pdfFile!!.exists() && pdfFile.length() > 500L)
        val header = File(pdfFile.absolutePath).readBytes().take(4).toByteArray().decodeToString()
        assertEquals("%PDF", header)
        pdfFile.delete()

        val detectedValve = KaplanAiDisciplineDetector.detect("10 m3/h su 4 bar P1=6 P2=2 oransal valf Kv hesapla")
        assertEquals(EngineeringDiscipline.HYDRAULIC_PNEUMATIC, detectedValve.discipline)
        val aiValveBundle = KaplanAiCalculationBridge.tryEvaluate("10 m3/h su P1=4 bar P2=0 bar oransal valf Kv hesapla", EngineeringDiscipline.HYDRAULIC_PNEUMATIC)
        assertNotNull(aiValveBundle)
        assertEquals("hyd_valve_orifice_sizing", aiValveBundle!!.moduleKey)

        val detectedAir = KaplanAiDisciplineDetector.detect("63 mm silindir 200 mm strok 6 bar 15 çevrim hava tüketimi")
        assertEquals(EngineeringDiscipline.HYDRAULIC_PNEUMATIC, detectedAir.discipline)
        val aiAirBundle = KaplanAiCalculationBridge.tryEvaluate("63 mm silindir 200 mm strok 6 bar 15 çevrim hava tüketimi", EngineeringDiscipline.HYDRAULIC_PNEUMATIC)
        assertNotNull(aiAirBundle)
        assertEquals("hyd_valve_orifice_sizing", aiAirBundle!!.moduleKey)
    }

    // -------------------------------------------------------------------------
    // 6. RESPONSIVE COMPOSE UI TESTİ (320dp DAR TELEFON & 412dp STANDART TELEFON)
    // -------------------------------------------------------------------------
    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h720dp-mdpi")
    fun `valve and pneumatic screen renders separate inputs results formulas and multi cylinder on 320dp without overflow`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favRepo) {
                KaplanMekanikTheme {
                    ProvideKaplanLayoutInfo {
                        Box(modifier = Modifier.fillMaxSize()) {
                            ValveAndPneumaticAirScreen(
                                repository = calcRepo,
                                noteRepository = noteRepo,
                                onNavigateBack = {}
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        fun scrollToTag(tag: String) {
            if (composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()) {
                composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag(tag))
            }
            composeRule.onNodeWithTag(tag).performScrollTo()
            composeRule.waitForIdle()
        }

        // Tab 0: Oransal Valf (Kv/Cv) separate cards
        val tab0Bounds = composeRule.onNodeWithTag("tab_valve_sizing").assertIsDisplayed().getBoundsInRoot()
        assertTrue("320dp overflow check on valve tab", tab0Bounds.right.value <= 320f + 1f)

        scrollToTag("btn_valve_calculate")
        val calcBtnBounds = composeRule.onNodeWithTag("btn_valve_calculate").assertIsDisplayed().getBoundsInRoot()
        assertTrue("320dp overflow check on calc button", calcBtnBounds.right.value <= 320f + 1f)
        composeRule.onNodeWithTag("btn_valve_calculate").performClick()
        composeRule.waitForIdle()

        scrollToTag("fluid_inputs_summary_card")
        composeRule.onNodeWithTag("fluid_inputs_summary_card").assertIsDisplayed()
        scrollToTag("fluid_formulas_card")
        composeRule.onNodeWithTag("fluid_formulas_card").assertIsDisplayed()
        scrollToTag("fluid_honesty_banner")
        composeRule.onNodeWithTag("fluid_honesty_banner").assertIsDisplayed()

        // Switch to Tab 1: Pnömatik Hava Tüketimi
        composeRule.onNodeWithTag("tab_pneumatic_air").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Add a second cylinder row and calculate multi-cylinder air consumption
        scrollToTag("btn_pneu_add_cylinder")
        composeRule.onNodeWithTag("btn_pneu_add_cylinder").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        scrollToTag("extra_cylinders_card")
        composeRule.onNodeWithTag("extra_cylinders_card").assertIsDisplayed()

        scrollToTag("btn_pneu_calculate")
        composeRule.onNodeWithTag("btn_pneu_calculate").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        scrollToTag("pneumatic_breakdown_card")
        composeRule.onNodeWithTag("pneumatic_breakdown_card").assertIsDisplayed()

        // Verify invalid input shows validation error card cleanly
        scrollToTag("input_pneu_piston_d")
        composeRule.onNodeWithTag("input_pneu_piston_d").performTextReplacement("0")
        scrollToTag("btn_pneu_calculate")
        composeRule.onNodeWithTag("btn_pneu_calculate").performClick()
        composeRule.waitForIdle()
        scrollToTag("fluid_validation_error_card")
        composeRule.onNodeWithTag("fluid_validation_error_card").assertIsDisplayed()
    }
}
