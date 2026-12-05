package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.CalculationEntity
import com.example.data.db.SealDatabase
import com.example.data.membership.FreeAccessRegistry
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteKeyBuilder
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.NoteRepository
import com.example.domain.manufacturing.BendingMode
import com.example.domain.manufacturing.CncMachiningCalculator
import com.example.domain.manufacturing.CuttingToolCalculator
import com.example.domain.manufacturing.CuttingToolMaterialType
import com.example.domain.manufacturing.IsoWorkpieceGroup
import com.example.domain.manufacturing.MachiningOperationMode
import com.example.domain.manufacturing.MachiningSolveTarget
import com.example.domain.manufacturing.MachiningUnitSystem
import com.example.domain.manufacturing.ProductionCostCalculator
import com.example.domain.manufacturing.SheetMetalBendingCalculator
import com.example.domain.manufacturing.SheetMetalMaterialPreset
import com.example.domain.manufacturing.TaylorSolveMode
import com.example.domain.manufacturing.ToolCoatingType
import com.example.domain.manufacturing.WeldJointType
import com.example.domain.manufacturing.WeldMaterialPreset
import com.example.domain.manufacturing.WeldSteelPreset
import com.example.domain.manufacturing.WeldingEngineeringCalculator
import com.example.domain.manufacturing.WeldingProcessType
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringResultOrigin
import com.example.domain.platform.EngineeringUnitSystem
import com.example.domain.platform.ModuleAvailabilityStatus
import com.example.domain.platform.PlatformModuleRegistry
import com.example.domain.platform.StandardVerificationStatus
import com.example.domain.platform.TechnicalStandardsRegistry
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.manufacturing.ManufacturingToolRoute
import com.example.ui.screens.manufacturing.ManufacturingToolScreen
import com.example.ui.theme.KaplanMekanikTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
import kotlin.math.PI
import kotlin.math.tan

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1000dp-h1300dp-xxhdpi")
class ManufacturingP5Test {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var calcRepo: CalculationRepository
    private lateinit var noteRepo: NoteRepository
    private lateinit var favoriteRepo: FavoriteRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        appDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sealDb = Room.inMemoryDatabaseBuilder(context, SealDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        calcRepo = CalculationRepository(appDb.calculationDao())
        noteRepo = NoteRepository(appDb.noteDao())
        favoriteRepo = FavoriteRepository(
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

    @Test
    fun `01 cnc milling and turning calculations and reverse round-trip match textbook formulas`() {
        val millRes = CncMachiningCalculator.calculate(
            CncMachiningCalculator.MachiningRequest(
                operationMode = MachiningOperationMode.MILLING,
                solveTarget = MachiningSolveTarget.SOLVE_RPM_AND_FEED_FROM_VC,
                unitSystem = MachiningUnitSystem.METRIC,
                diameterInput = 50.0,
                cuttingSpeedInput = 180.0,
                fluteCount = 4,
                feedPerToothOrRevInput = 0.08,
                depthOfCutApInput = 2.0,
                widthOfCutAeInput = 20.0,
                cutLengthInput = 150.0,
                approachLengthInput = 5.0,
                overrunLengthInput = 5.0,
                numberOfPasses = 2,
                specificCuttingForceKcMpa = 2100.0,
                spindleEfficiencyEta = 0.85
            )
        )
        assertTrue(millRes.isValid)
        val expectedRpm = (1000.0 * 180.0) / (PI * 50.0)
        val expectedVf = expectedRpm * 4.0 * 0.08
        val expectedMrr = (2.0 * 20.0 * expectedVf) / 1000.0
        val rpmVal = millRes.results.first { it.key == "rpm" }.numericValue!!
        val vfVal = millRes.results.first { it.key == "vf" }.numericValue!!
        val mrrVal = millRes.results.first { it.key == "mrr" }.numericValue!!
        val timeMin = millRes.results.first { it.key == "time_min" }.numericValue!!
        assertEquals(1145.9156, rpmVal, 0.05)
        assertEquals(366.693, vfVal, 0.05)
        assertEquals(14.668, mrrVal, 0.02)
        assertEquals(320.0 / expectedVf, timeMin, 0.01)

        // Reverse solve: RPM & Vf -> Vc & fz
        val reverseRes = CncMachiningCalculator.calculate(
            CncMachiningCalculator.MachiningRequest(
                operationMode = MachiningOperationMode.MILLING,
                solveTarget = MachiningSolveTarget.SOLVE_VC_AND_FZ_FROM_RPM,
                diameterInput = 50.0,
                rpmInput = expectedRpm,
                fluteCount = 4,
                tableFeedRateInput = expectedVf,
                depthOfCutApInput = 2.0,
                widthOfCutAeInput = 20.0,
                cutLengthInput = 150.0,
                approachLengthInput = 5.0,
                overrunLengthInput = 5.0,
                numberOfPasses = 2
            )
        )
        assertTrue(reverseRes.isValid)
        assertEquals(180.0, reverseRes.results.first { it.key == "vc" }.numericValue!!, 0.05)
        assertEquals(0.08, reverseRes.results.first { it.key == "fz" }.numericValue!!, 0.0005)

        // Turning: D=80 mm, Vc=200 m/min, fn=0.25 mm/rev, ap=2 mm -> Q = 200*0.25*2 = 100 cm³/min
        val turnRes = CncMachiningCalculator.calculate(
            CncMachiningCalculator.MachiningRequest(
                operationMode = MachiningOperationMode.TURNING,
                solveTarget = MachiningSolveTarget.SOLVE_RPM_AND_FEED_FROM_VC,
                diameterInput = 80.0,
                cuttingSpeedInput = 200.0,
                feedPerToothOrRevInput = 0.25,
                depthOfCutApInput = 2.0,
                cutLengthInput = 100.0,
                approachLengthInput = 2.0,
                overrunLengthInput = 2.0,
                numberOfPasses = 1
            )
        )
        assertTrue(turnRes.isValid)
        assertEquals(100.0, turnRes.results.first { it.key == "mrr" }.numericValue!!, 0.01)

        // Imperial equivalence check (1.9685 in ≈ 50 mm, 590.551 SFM ≈ 180 m/min)
        val imperialRes = CncMachiningCalculator.calculate(
            CncMachiningCalculator.MachiningRequest(
                operationMode = MachiningOperationMode.MILLING,
                solveTarget = MachiningSolveTarget.SOLVE_RPM_AND_FEED_FROM_VC,
                unitSystem = MachiningUnitSystem.IMPERIAL,
                diameterInput = 50.0 / 25.4,
                cuttingSpeedInput = 180.0 / 0.3048,
                fluteCount = 4,
                feedPerToothOrRevInput = 0.08 / 25.4,
                depthOfCutApInput = 2.0 / 25.4,
                widthOfCutAeInput = 20.0 / 25.4,
                cutLengthInput = 150.0 / 25.4,
                approachLengthInput = 5.0 / 25.4,
                overrunLengthInput = 5.0 / 25.4,
                numberOfPasses = 2
            )
        )
        assertTrue(imperialRes.isValid)
        assertEquals(rpmVal, imperialRes.results.first { it.key == "rpm" }.numericValue!!, 0.1)
        assertEquals(mrrVal, imperialRes.results.first { it.key == "mrr" }.numericValue!!, 0.05)

        // Invalid boundary input
        val invalid = CncMachiningCalculator.calculate(
            CncMachiningCalculator.MachiningRequest(diameterInput = 0.0, cuttingSpeedInput = -10.0)
        )
        assertFalse(invalid.isValid)
        assertTrue(invalid.validationErrors.size >= 2)
    }

    @Test
    fun `02 cutting tools drill tip iso1832 catalog honesty and taylor life verify accurately`() {
        // 1. Drill tip cone allowance: D=12, kappa=118° -> lc = 6 / tan(59°) ≈ 3.605 mm
        val drillRes = CuttingToolCalculator.calculateDrillAndMill(
            CuttingToolCalculator.DrillAndMillRequest(
                drillDiameterMm = 12.0,
                drillPointAngleDeg = 118.0,
                drillCuttingSpeedMMin = 70.0,
                drillFeedPerRevMm = 0.18,
                holeDepthMm = 36.0,
                holeCount = 10
            )
        )
        assertTrue(drillRes.isValid)
        assertTrue(drillRes.hasCatalogDataGapNotice)
        val expectedTip = 12.0 / (2.0 * tan(Math.toRadians(59.0)))
        assertEquals(expectedTip, drillRes.results.first { it.key == "drill_tip" }.numericValue!!, 0.01)

        // 2. ISO 1832 Insert Decode + Ra / Rmax
        val insertRes = CuttingToolCalculator.calculateInsertGeometry(
            CuttingToolCalculator.InsertGeometryRequest(
                isoCode = "CNMG120408",
                feedPerRevMm = 0.25
            )
        )
        assertTrue(insertRes.isValid)
        val rMax = insertRes.results.first { it.key == "rmax" }.numericValue!!
        val ra = insertRes.results.first { it.key == "ra" }.numericValue!!
        // Rmax = (0.25^2 / (8 * 0.8)) * 1000 = 9.765625 µm; Ra ≈ 2.4414 µm
        assertEquals(9.7656, rMax, 0.02)
        assertEquals(2.4414, ra, 0.01)

        // 3. Tool Material & Coating Honesty + PCD on steel warning
        val pcdSteelRes = CuttingToolCalculator.calculateMaterialAndCoatingGuide(
            CuttingToolCalculator.ToolRecommendationRequest(
                workpieceGroup = IsoWorkpieceGroup.ISO_P,
                toolMaterial = CuttingToolMaterialType.PCD,
                coating = ToolCoatingType.UNCOATED,
                toolDiameterMm = 20.0
            )
        )
        assertTrue(pcdSteelRes.isValid)
        assertTrue(pcdSteelRes.hasCatalogDataGapNotice)
        assertTrue(pcdSteelRes.assumptionsAndWarnings.any { it.contains("PCD (Elmas)", ignoreCase = true) })
        assertTrue(pcdSteelRes.standardReferences.contains("MFG_TOOL_CATALOG_GAP"))

        // 4. Taylor Life: Vc=180, C=320, n=0.25 -> T = (320/180)^4 = 9.9806 min
        val taylorRes = CuttingToolCalculator.calculateTaylorToolLife(
            CuttingToolCalculator.TaylorLifeRequest(
                cuttingSpeedMMin = 180.0,
                taylorConstantC = 320.0,
                taylorExponentN = 0.25,
                compareNewCuttingSpeedMMin = 210.0
            )
        )
        assertTrue(taylorRes.isValid)
        assertEquals(9.98, taylorRes.results.first { it.key == "t1_min" }.numericValue!!, 0.03)

        // Invalid Taylor exponent n=0 or n=1
        assertFalse(
            CuttingToolCalculator.calculateTaylorToolLife(
                CuttingToolCalculator.TaylorLifeRequest(taylorExponentN = 1.0)
            ).isValid
        )
        assertFalse(
            CuttingToolCalculator.calculateTaylorToolLife(
                CuttingToolCalculator.TaylorLifeRequest(taylorExponentN = 0.0)
            ).isValid
        )
    }

    @Test
    fun `03 sheet metal DIN 6935 BA OSSB BD flat length and air bending force match reference`() {
        val bendRes = SheetMetalBendingCalculator.calculate(
            SheetMetalBendingCalculator.BendingRequest(
                materialPreset = SheetMetalMaterialPreset.S235_LOW_CARBON, // defaultTensileMpa = 380.0
                bendingMode = BendingMode.AIR_BENDING,
                thicknessMm = 2.0,
                bendAngleDeg = 90.0,
                insideRadiusMm = 2.0,
                useAutoKFactor = false,
                manualKFactor = 0.40,
                flange1ExternalMm = 50.0,
                flange2ExternalMm = 80.0,
                extraFlangesTotalMm = 0.0,
                bendCount = 1,
                bendLineLengthMm = 1000.0,
                useAutoVDie = false,
                manualVDieMm = 16.0
            )
        )
        assertTrue(bendRes.isValid)
        val ba = bendRes.results.first { it.key == "ba" }.numericValue!!
        val ossb = bendRes.results.first { it.key == "ossb" }.numericValue!!
        val bd = bendRes.results.first { it.key == "bd" }.numericValue!!
        val flat = bendRes.results.first { it.key == "flat_len" }.numericValue!!
        val forceKn = bendRes.results.first { it.key == "force_kn" }.numericValue!!

        assertEquals(4.3982, ba, 0.01)
        assertEquals(4.000, ossb, 0.01)
        assertEquals(3.6018, bd, 0.01)
        assertEquals(126.398, flat, 0.02)
        // F_air = (1.42 * 380 * 1000 * 4) / (1000 * 16) = 134.9 kN
        assertEquals(134.90, forceKn, 0.1)

        // Invalid bend angles 0° and 180° rejected
        assertFalse(
            SheetMetalBendingCalculator.calculate(
                SheetMetalBendingCalculator.BendingRequest(bendAngleDeg = 0.0)
            ).isValid
        )
        assertFalse(
            SheetMetalBendingCalculator.calculate(
                SheetMetalBendingCalculator.BendingRequest(bendAngleDeg = 180.0)
            ).isValid
        )
    }

    @Test
    fun `04 welding consumption and strict EN 1993-1-8 structural safety gate work cleanly`() {
        // 1. Default metering without structural check -> Safety Gate Notice explains metering-only
        val meteringOnly = WeldingEngineeringCalculator.calculate(
            WeldingEngineeringCalculator.WeldingRequest(
                process = WeldingProcessType.GMAW_MIG_MAG,
                jointType = WeldJointType.FILLET,
                continuousLengthMm = 1000.0,
                filletSideCount = 1,
                filletInputIsThroatA = false,
                filletSizeMm = 5.0,
                includeStructuralCheck = false
            )
        )
        assertTrue(meteringOnly.isValid)
        assertEquals(5.0 / kotlin.math.sqrt(2.0), meteringOnly.results.first { it.key == "throat_a" }.numericValue!!, 0.01)
        assertNotNull(meteringOnly.safetyGateBlockedNoticeTr)

        // 2. Structural check enabled, but steel grade omitted -> BLOCKS definitive structural pass
        val missingGrade = WeldingEngineeringCalculator.calculate(
            WeldingEngineeringCalculator.WeldingRequest(
                includeStructuralCheck = true,
                steelPreset = WeldSteelPreset.NONE_OMITTED,
                designForceKn = 100.0,
                gammaM2 = 1.25
            )
        )
        assertTrue(missingGrade.isValid)
        assertNotNull(missingGrade.safetyGateBlockedNoticeTr)
        assertTrue(missingGrade.results.none { it.key == "struct_check" })

        // 3. Structural check enabled, load missing -> BLOCKS
        val missingLoad = WeldingEngineeringCalculator.calculate(
            WeldingEngineeringCalculator.WeldingRequest(
                includeStructuralCheck = true,
                steelPreset = WeldSteelPreset.S235,
                designForceKn = null,
                gammaM2 = 1.25
            )
        )
        assertNotNull(missingLoad.safetyGateBlockedNoticeTr)
        assertTrue(missingLoad.results.none { it.key == "struct_check" })

        // 4. Butt weld structural check -> BLOCKS automated pass (requires full-pen WPS/NDT)
        val buttGate = WeldingEngineeringCalculator.calculate(
            WeldingEngineeringCalculator.WeldingRequest(
                jointType = WeldJointType.BUTT_SINGLE_V,
                includeStructuralCheck = true,
                steelPreset = WeldSteelPreset.S235,
                designForceKn = 100.0,
                gammaM2 = 1.25
            )
        )
        assertNotNull(buttGate.safetyGateBlockedNoticeTr)

        // 5. Complete fillet weld inputs (S235, z=5mm -> a=3.5355mm, Lw=1000mm, F_Ed=100kN, gammaM2=1.25)
        // fvw,d = (360/sqrt(3)) / (0.80 * 1.25) = 207.846 MPa
        // Fw,Rd = 207.846 * 3.53553 * 1000 / 1000 = 734.847 kN -> utilization = 100 / 734.847 = 13.61%
        val validCheck = WeldingEngineeringCalculator.calculate(
            WeldingEngineeringCalculator.WeldingRequest(
                jointType = WeldJointType.FILLET,
                continuousLengthMm = 1000.0,
                filletSizeMm = 5.0,
                includeStructuralCheck = true,
                steelPreset = WeldSteelPreset.S235,
                designForceKn = 100.0,
                gammaM2 = 1.25
            )
        )
        assertTrue(validCheck.isValid)
        val util = validCheck.results.first { it.key == "struct_check" }.numericValue!!
        assertEquals(13.608, util, 0.1)

        // Overload F_Ed = 900 kN -> > 100% triggers safety warning notice
        val overloadCheck = WeldingEngineeringCalculator.calculate(
            WeldingEngineeringCalculator.WeldingRequest(
                jointType = WeldJointType.FILLET,
                continuousLengthMm = 1000.0,
                filletSizeMm = 5.0,
                includeStructuralCheck = true,
                steelPreset = WeldSteelPreset.S235,
                designForceKn = 900.0,
                gammaM2 = 1.25
            )
        )
        assertTrue(overloadCheck.results.first { it.key == "struct_check" }.numericValue!! > 100.0)
        assertNotNull(overloadCheck.safetyGateBlockedNoticeTr)
    }

    @Test
    fun `05 production cost lot scrap gross runtime unit cost and capacity verify accurately`() {
        val res = ProductionCostCalculator.calculate(
            ProductionCostCalculator.ProductionCostRequest(
                lotGoodQuantity = 500,
                setupTimeMin = 45.0,
                cycleTimeSec = 72.0,
                loadUnloadTimeSec = 18.0,
                scrapRatePercent = 3.0,
                materialCostPerGrossPart = 85.0,
                scrapRecoveryPerPart = 8.0,
                machineHourlyRate = 950.0,
                laborHourlyRate = 450.0,
                operatorMachinesCount = 1,
                shiftHours = 8.0,
                shiftsPerDay = 2,
                workingDaysPerMonth = 22,
                availabilityEfficiencyRatio = 0.85
            )
        )
        assertTrue(res.isValid)
        // ceil(500 / 0.97) = ceil(515.4639) = 516
        assertEquals(516.0, res.results.first { it.key == "gross_qty" }.numericValue!!, 0.01)
        // totalRuntimeHours = (45 + 516 * (90 / 60)) / 60 = (45 + 774) / 60 = 13.65 hours
        assertEquals(13.65, res.results.first { it.key == "runtime_h" }.numericValue!!, 0.01)
        // Machine cost = 13.65 * 950 = 12967.50, Labor = 13.65 * 450 = 6142.50
        // Material = 516 * 85 - 16 * 8 = 43860 - 128 = 43732.00
        // Batch = 62842.00 -> Unit = 125.684 ₺
        assertEquals(62842.0, res.results.first { it.key == "batch_cost" }.numericValue!!, 0.5)
        assertEquals(125.684, res.results.first { it.key == "unit_cost" }.numericValue!!, 0.05)

        // Invalid scrap >= 99% and cycle <= 0 rejected
        assertFalse(
            ProductionCostCalculator.calculate(
                ProductionCostCalculator.ProductionCostRequest(scrapRatePercent = 99.5, cycleTimeSec = 0.0)
            ).isValid
        )
    }

    @Test
    fun `06 platform registries unit conversions free access favorites and note persistence work`() {
        // 1. Unit conversions added in P5
        val sfmConv = EngineeringUnitSystem.convert(180.0, "m/min", "SFM") as EngineeringUnitSystem.ConversionResult.Success
        assertEquals(180.0 / 0.3048, sfmConv.value, 0.05)

        val mrrConv = EngineeringUnitSystem.convert(16.387064, "cm3/min", "in3/min") as EngineeringUnitSystem.ConversionResult.Success
        assertEquals(1.0, mrrConv.value, 0.001)

        val forceConv = EngineeringUnitSystem.convert(9.80665, "kN", "tonf") as EngineeringUnitSystem.ConversionResult.Success
        assertEquals(1.0, forceConv.value, 0.001)

        val lenConv = EngineeringUnitSystem.convert(25.4, "mm", "in") as EngineeringUnitSystem.ConversionResult.Success
        assertEquals(1.0, lenConv.value, 0.0001)

        // 2. Standards & Platform registry
        val mfgModules = PlatformModuleRegistry.modules.filter {
            it.discipline == EngineeringDiscipline.MANUFACTURING_PRODUCTION
        }
        assertEquals(5, mfgModules.size)
        assertTrue(mfgModules.all { it.status == ModuleAvailabilityStatus.ACTIVE_READY })
        assertTrue(mfgModules.all { FreeAccessRegistry.isModuleFreeForMember(it.moduleKey) })

        assertEquals(
            StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE,
            TechnicalStandardsRegistry.findById("DIN_6935")?.verificationStatus
        )
        assertEquals(
            StandardVerificationStatus.COMMERCIAL_CATALOG_UNAVAILABLE,
            TechnicalStandardsRegistry.findById("MFG_TOOL_CATALOG_GAP")?.verificationStatus
        )

        // 3. Favorite key & Unified Report & Room Note/History integration
        val bendRes = SheetMetalBendingCalculator.calculate(SheetMetalBendingCalculator.BendingRequest())
        val report = bendRes.toUnifiedReport("Atölye test")
        assertEquals(EngineeringResultOrigin.ENGINE_VERIFIED, report.origin)
        assertEquals("mfg_sheet_bending", FavoriteKeyBuilder.inferModuleKey(bendRes.titleTr, bendRes.calculationCategoryTr))

        runBlocking {
            calcRepo.save(
                CalculationEntity(
                    title = bendRes.titleTr,
                    category = bendRes.calculationCategoryTr,
                    inputSummary = "t=3mm",
                    resultSummary = "${bendRes.primaryValue} ${bendRes.primaryUnit}",
                    formulaUsed = "DIN 6935",
                    calculationSteps = "Step 1"
                )
            )
            assertEquals(1, calcRepo.allCalculations.first().size)

            noteRepo.saveOrUpdateNote(
                id = null,
                noteUuid = "p5-test-note",
                title = bendRes.toNoteTitle(),
                content = bendRes.toNoteBody(),
                category = "Ölçüler ve Teknik Bilgiler",
                tagsCsv = "imalat,mfg_sheet_bending",
                isPinned = false,
                createdAt = 1000L,
                nowMillis = 1000L
            )
            val savedNotes = noteRepo.allNotes.first()
            assertEquals(1, savedNotes.size)
            assertTrue(savedNotes.first().content.contains("DIN 6935"))
        }
    }

    private fun scrollToTag(tag: String) {
        composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag(tag))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(tag).performScrollTo()
        composeRule.waitForIdle()
    }

    @Test
    fun `07 manufacturing host ui switches all 5 tabs and integrates notes ai and converter on phone`() {
        var askedAiPrompt = ""
        var converterOpened = false

        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    Box(modifier = Modifier.size(width = 360.dp, height = 800.dp)) {
                        ProvideKaplanLayoutInfo {
                            ManufacturingToolScreen(
                                initialToolKey = ManufacturingToolRoute.CNC_MACHINING.key,
                                repository = calcRepo,
                                noteRepository = noteRepo,
                                onOpenUnitConverter = { converterOpened = true },
                                onAskKaplanAi = { prompt -> askedAiPrompt = prompt },
                                onNavigateBack = {}
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manufacturing_tool_host_screen").assertIsDisplayed()
        scrollToTag("btn_mfg_calculate")
        composeRule.onNodeWithTag("btn_mfg_calculate").performClick()
        composeRule.waitForIdle()

        // Verify Note save button writes into Room NoteRepository
        scrollToTag("btn_mfg_save_note")
        composeRule.onNodeWithTag("btn_mfg_save_note").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { noteRepo.allNotes.first().isNotEmpty() }
        }

        // Verify KAPLAN AI handoff and Unit Converter triggers
        scrollToTag("btn_mfg_ask_ai")
        composeRule.onNodeWithTag("btn_mfg_ask_ai").performClick()
        assertTrue(askedAiPrompt.contains("KAPLAN MEKANİK PRO"))
        scrollToTag("btn_mfg_unit_converter")
        composeRule.onNodeWithTag("btn_mfg_unit_converter").performClick()
        assertTrue(converterOpened)

        // Switch across remaining 4 tabs
        ManufacturingToolRoute.entries.drop(1).forEach { route ->
            composeRule.onNodeWithTag("mfg_tab_${route.key}").performScrollTo().performClick()
            composeRule.waitForIdle()
            scrollToTag("btn_mfg_calculate")
            composeRule.onNodeWithTag("btn_mfg_calculate").assertIsDisplayed()
        }
    }

    @Test
    fun `08 manufacturing host ui displays sheet bending and welding safely on tablet 840x1200`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    Box(modifier = Modifier.size(width = 840.dp, height = 1200.dp)) {
                        ProvideKaplanLayoutInfo {
                            ManufacturingToolScreen(
                                initialToolKey = ManufacturingToolRoute.SHEET_BENDING.key,
                                repository = calcRepo,
                                noteRepository = noteRepo,
                                onOpenUnitConverter = {},
                                onAskKaplanAi = {},
                                onNavigateBack = {}
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manufacturing_tool_host_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_mfg_calculate").assertIsDisplayed()

        composeRule.onNodeWithTag("mfg_tab_${ManufacturingToolRoute.WELDING_ENGINEERING.key}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mfg_safety_gate_banner").assertIsDisplayed()
    }

    @Test
    fun `09 p5 completed features chip volume taylor calibration iso13399 sheet weight weld unit weight and oee verify`() {
        // 1. CNC total removed chip volume: ap=2, ae=20, L=150, passes=2 -> V = 2 * 20 * 300 / 1000 = 12.0 cm³
        val cncRes = CncMachiningCalculator.calculate(
            CncMachiningCalculator.MachiningRequest(
                operationMode = MachiningOperationMode.MILLING,
                diameterInput = 50.0,
                cuttingSpeedInput = 180.0,
                fluteCount = 4,
                feedPerToothOrRevInput = 0.08,
                depthOfCutApInput = 2.0,
                widthOfCutAeInput = 20.0,
                cutLengthInput = 150.0,
                approachLengthInput = 5.0,
                overrunLengthInput = 5.0,
                numberOfPasses = 2
            )
        )
        assertTrue(cncRes.isValid)
        assertEquals(12.0, cncRes.results.first { it.key == "mrr_vol" }.numericValue!!, 0.01)

        // 2. ISO 13399 verified scope (tool dictionary, NOT commercial cutting speed catalog)
        val iso13399 = TechnicalStandardsRegistry.findById("ISO_13399")
        assertNotNull(iso13399)
        assertEquals(StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE, iso13399?.verificationStatus)
        assertTrue(iso13399!!.scopeTr.contains("sözlüğü", ignoreCase = true))

        // 3. Taylor target life -> Vc & Two-point calibration
        val targetVcRes = CuttingToolCalculator.calculateTaylorToolLife(
            CuttingToolCalculator.TaylorLifeRequest(
                solveMode = TaylorSolveMode.VC_FOR_TARGET_LIFE,
                targetToolLifeMin = 16.0,
                taylorConstantC = 320.0,
                taylorExponentN = 0.25
            )
        )
        assertTrue(targetVcRes.isValid)
        // Vc = 320 / 16^0.25 = 320 / 2 = 160.0 m/min
        assertEquals(160.0, targetVcRes.results.first { it.key == "vc_target" }.numericValue!!, 0.01)

        val calRes = CuttingToolCalculator.calculateTaylorToolLife(
            CuttingToolCalculator.TaylorLifeRequest(
                solveMode = TaylorSolveMode.CALIBRATE_FROM_TWO_TESTS,
                expVc1MMin = 160.0,
                expLife1Min = 16.0,
                expVc2MMin = 320.0,
                expLife2Min = 1.0
            )
        )
        assertTrue(calRes.isValid)
        assertEquals(0.25, calRes.results.first { it.key == "cal_n" }.numericValue!!, 0.001)
        assertEquals(320.0, calRes.results.first { it.key == "cal_c" }.numericValue!!, 0.05)

        // Invalid non-physical calibration rejected (Vc2 > Vc1 but T2 >= T1)
        assertFalse(
            CuttingToolCalculator.calculateTaylorToolLife(
                CuttingToolCalculator.TaylorLifeRequest(
                    solveMode = TaylorSolveMode.CALIBRATE_FROM_TWO_TESTS,
                    expVc1MMin = 150.0,
                    expLife1Min = 20.0,
                    expVc2MMin = 220.0,
                    expLife2Min = 25.0
                )
            ).isValid
        )

        // 4. Sheet metal cut / blank weight (S235, rho=7.85, t=2mm, L_flat=126.398mm, W=500mm, qty=10, scrap=10%)
        val sheetWeightRes = SheetMetalBendingCalculator.calculate(
            SheetMetalBendingCalculator.BendingRequest(
                materialPreset = SheetMetalMaterialPreset.S235_LOW_CARBON,
                thicknessMm = 2.0,
                bendAngleDeg = 90.0,
                insideRadiusMm = 2.0,
                useAutoKFactor = false,
                manualKFactor = 0.40,
                flange1ExternalMm = 50.0,
                flange2ExternalMm = 80.0,
                bendLineLengthMm = 500.0,
                blankWidthMm = 500.0,
                blankQuantity = 10,
                nestingScrapPercent = 10.0,
                useAutoVDie = false,
                manualVDieMm = 16.0
            )
        )
        assertTrue(sheetWeightRes.isValid)
        assertEquals(15.70, sheetWeightRes.results.first { it.key == "unit_area_kg_m2" }.numericValue!!, 0.01)
        // Single blank kg = 126.3982 * 500 * 2 * 7.85 / 1e6 = 0.992226 kg
        val expectedSingleKg = 126.3982 * 500.0 * 2.0 * 7.85 / 1_000_000.0
        assertEquals(expectedSingleKg, sheetWeightRes.results.first { it.key == "single_blank_kg" }.numericValue!!, 0.002)
        assertEquals(expectedSingleKg * 10.0 * 1.10, sheetWeightRes.results.first { it.key == "batch_blank_kg" }.numericValue!!, 0.02)

        // 5. Welding material & linear unit weight (SS 308L rho=7.93, fillet z=5mm -> Aw=13.75 mm², SMAW η=0.62)
        val weldUnitRes = WeldingEngineeringCalculator.calculate(
            WeldingEngineeringCalculator.WeldingRequest(
                process = WeldingProcessType.SMAW,
                jointType = WeldJointType.FILLET,
                filletSizeMm = 5.0,
                continuousLengthMm = 2000.0,
                plateThicknessMm = 10.0,
                basePlateWidthMm = 200.0,
                materialPreset = WeldMaterialPreset.STAINLESS_308_316
            )
        )
        assertTrue(weldUnitRes.isValid)
        val expectedAw = 0.5 * 5.0 * 5.0 * 1.10 // 13.75 mm²
        val expectedWeldUnitKgM = (expectedAw * 7.93) / 1000.0 // 0.1090375 kg/m
        assertEquals(expectedWeldUnitKgM, weldUnitRes.results.first { it.key == "weld_unit_kg_m" }.numericValue!!, 0.001)
        assertEquals(expectedWeldUnitKgM / 0.62, weldUnitRes.results.first { it.key == "cons_unit_kg_m" }.numericValue!!, 0.002)
        // Plate unit weight: 10 mm * 7.93 = 79.3 kg/m²; linear = 10*200*7.93/1000 = 15.86 kg/m
        assertEquals(79.3, weldUnitRes.results.first { it.key == "plate_unit_kg_m2" }.numericValue!!, 0.05)
        assertEquals(15.86, weldUnitRes.results.first { it.key == "plate_linear_kg_m" }.numericValue!!, 0.02)

        // 6. Production planning OEE efficiency & per-part production time
        // Cycle=72 + Load=18 = 90s; targetCycle=81s -> P = 0.90; A = 0.85; Q = 0.97 -> OEE = 0.85*0.90*0.97 = 74.205%
        val prodRes = ProductionCostCalculator.calculate(
            ProductionCostCalculator.ProductionCostRequest(
                lotGoodQuantity = 500,
                setupTimeMin = 45.0,
                cycleTimeSec = 72.0,
                loadUnloadTimeSec = 18.0,
                targetCycleTimeSec = 81.0,
                scrapRatePercent = 3.0,
                availabilityEfficiencyRatio = 0.85
            )
        )
        assertTrue(prodRes.isValid)
        assertEquals(74.205, prodRes.results.first { it.key == "oee_efficiency" }.numericValue!!, 0.05)
        // totalRuntimeGrossMin = 45 + 516*(90/60) = 819 min -> 1.638 min/part
        assertEquals(1.638, prodRes.results.first { it.key == "unit_time_min" }.numericValue!!, 0.005)

        // Boundary validation for negative targetCycle or nesting scrap >= 80%
        assertFalse(
            ProductionCostCalculator.calculate(
                ProductionCostCalculator.ProductionCostRequest(targetCycleTimeSec = 0.0)
            ).isValid
        )
        assertFalse(
            SheetMetalBendingCalculator.calculate(
                SheetMetalBendingCalculator.BendingRequest(nestingScrapPercent = 85.0)
            ).isValid
        )
    }

    @Test
    fun `10 manufacturing ui exposes new p5 controls for taylor modes sheet weight weld material and target cycle`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                KaplanMekanikTheme {
                    Box(modifier = Modifier.size(width = 840.dp, height = 1200.dp)) {
                        ProvideKaplanLayoutInfo {
                            ManufacturingToolScreen(
                                initialToolKey = ManufacturingToolRoute.CUTTING_TOOLS.key,
                                repository = calcRepo,
                                noteRepository = noteRepo,
                                onOpenUnitConverter = {},
                                onAskKaplanAi = {},
                                onNavigateBack = {}
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Cutting Tools -> Taylor tab -> two-point calibration mode renders safely
        composeRule.onNodeWithTag("mfg_tool_sub_TAYLOR_TOOL_LIFE").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mfg_taylor_mode_CALIBRATE_FROM_TWO_TESTS").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_mfg_taylor_exp_vc1").assertIsDisplayed()

        // Sheet Bending -> blank width & quantity inputs displayed
        composeRule.onNodeWithTag("mfg_tab_${ManufacturingToolRoute.SHEET_BENDING.key}").performClick()
        composeRule.waitForIdle()
        scrollToTag("input_mfg_sheet_w")
        composeRule.onNodeWithTag("input_mfg_sheet_w").assertIsDisplayed()
        composeRule.onNodeWithTag("input_mfg_sheet_qty").assertIsDisplayed()

        // Welding -> material preset & plate width inputs displayed
        composeRule.onNodeWithTag("mfg_tab_${ManufacturingToolRoute.WELDING_ENGINEERING.key}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mfg_weld_mat_STAINLESS_308_316").performScrollTo().performClick()
        composeRule.waitForIdle()
        scrollToTag("input_mfg_weld_w")
        composeRule.onNodeWithTag("input_mfg_weld_w").assertIsDisplayed()

        // Production Cost -> target cycle (OEE) input displayed
        composeRule.onNodeWithTag("mfg_tab_${ManufacturingToolRoute.PRODUCTION_COST.key}").performClick()
        composeRule.waitForIdle()
        scrollToTag("input_mfg_cost_target_cycle")
        composeRule.onNodeWithTag("input_mfg_cost_target_cycle").assertIsDisplayed()
    }
}
