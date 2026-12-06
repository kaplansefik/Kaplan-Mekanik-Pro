package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.KeywayStandardRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.domain.calculations.MechanicsCalculator
import com.example.domain.calculations.MechanicsCalculator.BendingDesignInput
import com.example.domain.calculations.MechanicsCalculator.BendingElasticUnit
import com.example.domain.calculations.MechanicsCalculator.BendingForceUnit
import com.example.domain.calculations.MechanicsCalculator.BendingLengthUnit
import com.example.domain.calculations.MechanicsCalculator.BendingLoadType
import com.example.domain.calculations.MechanicsCalculator.BendingShaftSection
import com.example.domain.calculations.MechanicsCalculator.BendingSupportType
import com.example.domain.history.HistoryParameterExtractor
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.MechanicsScreen
import com.example.ui.theme.KaplanMekanikTheme
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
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
import org.robolectric.annotation.Config
import kotlin.math.PI
import kotlin.math.cbrt
import kotlin.math.pow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class BendingModuleP48Test {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var calcRepo: CalculationRepository
    private lateinit var keywayRepo: KeywayStandardRepository
    private lateinit var favoriteRepo: FavoriteRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("kaplan_p48_bending", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        appDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        calcRepo = CalculationRepository(appDb.calculationDao())
        keywayRepo = KeywayStandardRepository(appDb.keywayStandardDao())
        runBlocking {
            kotlinx.coroutines.delay(50)
            keywayRepo.syncVerifiedStandards()
        }
        favoriteRepo = FavoriteRepository(
            favoriteDao = appDb.favoriteDao(),
            calculationDao = appDb.calculationDao(),
            sealCatalogDao = null,
            autoSync = false
        )
    }

    @After
    fun teardown() {
        appDb.close()
    }

    @Test
    fun domain_1_simplySupportedMidspanPointLoad_matchesExactEulerBernoulli() {
        val d = 50.0
        val l = 1000.0
        val f = 5000.0
        val eGpa = 210.0
        val eMpa = eGpa * 1000.0
        val re = 370.0
        val sTarget = 2.0

        val input = BendingDesignInput(
            materialId = "c45",
            isStepped = false,
            uniformDiameterMm = d,
            uniformLengthMm = l,
            supportType = BendingSupportType.SIMPLY_SUPPORTED,
            bearingAPosMm = 0.0,
            bearingBPosMm = l,
            loadType = BendingLoadType.POINT,
            forceN = f,
            loadPositionMm = l * 0.5,
            targetSafetyFactor = sTarget
        )

        val r = MechanicsCalculator.calculateBendingDesign(
            input = input,
            materialName = "C45 İmalat & Islah Çeliği",
            materialNorm = "DIN EN 10083-2",
            materialElasticModulusGpa = eGpa,
            materialYieldStrengthMpa = re
        )!!

        val expectedI = PI * d.pow(4) / 64.0
        val expectedW = PI * d.pow(3) / 32.0
        val expectedMMax = f * l / 4.0
        val expectedSigma = expectedMMax / expectedW
        val expectedDelta = (f * l.pow(3)) / (48.0 * eMpa * expectedI)
        val expectedSlopeRad = (f * l.pow(2)) / (16.0 * eMpa * expectedI)
        val expectedAllow = re / sTarget
        val expectedDMin = cbrt((32.0 * expectedMMax) / (PI * expectedAllow))

        assertTrue(r.isMidspanSimplySupportedPointCase)
        assertEquals(expectedI, r.momentOfInertiaMm4, 1e-4)
        assertEquals(expectedW, r.sectionModulusMm3, 1e-4)
        assertEquals(expectedMMax, r.maxMomentNmm, 1e-3)
        assertEquals(expectedMMax / 1000.0, r.maxMomentNm, 1e-6)
        assertEquals(expectedSigma, r.maxBendingStressMpa, 1e-4)
        assertEquals(expectedDelta, r.maxDeflectionMm, 1e-5)
        assertEquals(expectedSlopeRad, r.maxSlopeRad, 1e-7)
        assertEquals(Math.toDegrees(expectedSlopeRad), r.maxSlopeDeg, 1e-5)
        assertEquals(expectedDMin, r.requiredMinDiameterMm, 1e-4)
        assertEquals(f * 0.5, r.reactionAN, 1e-4)
        assertEquals(f * 0.5, r.reactionBN, 1e-4)
        assertTrue(r.isSuitable)
        assertEquals("UYGUN", r.suitabilityText)
    }

    @Test
    fun domain_2_uniformDistributedLoad_matchesExactBeamFormulas() {
        val d = 50.0
        val l = 1000.0
        val fTotal = 5000.0
        val q = fTotal / l
        val eGpa = 210.0
        val eMpa = eGpa * 1000.0
        val re = 370.0

        val input = BendingDesignInput(
            uniformDiameterMm = d,
            uniformLengthMm = l,
            supportType = BendingSupportType.SIMPLY_SUPPORTED,
            bearingAPosMm = 0.0,
            bearingBPosMm = l,
            loadType = BendingLoadType.UNIFORM,
            forceN = fTotal,
            targetSafetyFactor = 2.0
        )

        val r = MechanicsCalculator.calculateBendingDesign(
            input = input,
            materialName = "C45",
            materialNorm = "DIN",
            materialElasticModulusGpa = eGpa,
            materialYieldStrengthMpa = re
        )!!

        val expectedI = PI * d.pow(4) / 64.0
        val expectedMMax = q * l * l / 8.0
        val expectedDelta = (5.0 * q * l.pow(4)) / (384.0 * eMpa * expectedI)
        val expectedSlopeRad = (q * l.pow(3)) / (24.0 * eMpa * expectedI)

        assertEquals(q, r.loadIntensityNPerMm, 1e-6)
        assertEquals(expectedMMax, r.maxMomentNmm, 1e-3)
        assertEquals(expectedDelta, r.maxDeflectionMm, 1e-5)
        assertEquals(expectedSlopeRad, r.maxSlopeRad, 1e-7)
        assertTrue(r.maxMomentNmm < (fTotal * l / 4.0))
    }

    @Test
    fun domain_3_supportTypesComparison_cantileverVsSimplyVsFixedFixed() {
        val base = BendingDesignInput(
            uniformDiameterMm = 60.0,
            uniformLengthMm = 1000.0,
            bearingAPosMm = 0.0,
            bearingBPosMm = 1000.0,
            loadType = BendingLoadType.POINT,
            forceN = 6000.0,
            loadPositionMm = 500.0,
            targetSafetyFactor = 1.8
        )

        val simply = MechanicsCalculator.calculateBendingDesign(base, "C45", "DIN", 210.0, 370.0)!!
        val fixed = MechanicsCalculator.calculateBendingDesign(
            base.copy(supportType = BendingSupportType.FIXED_FIXED),
            "C45", "DIN", 210.0, 370.0
        )!!
        val cantilever = MechanicsCalculator.calculateBendingDesign(
            base.copy(supportType = BendingSupportType.CANTILEVER, loadPositionMm = 1000.0),
            "C45", "DIN", 210.0, 370.0
        )!!

        // Fixed-Fixed midspan: Mmax = FL/8, delta = FL^3/(192EI)
        assertEquals(simply.maxMomentNmm * 0.5, fixed.maxMomentNmm, 1e-2)
        assertEquals(simply.maxDeflectionMm * 0.25, fixed.maxDeflectionMm, 1e-4)

        // Cantilever tip load: Mmax = FL = 4 * simply_midspan, delta = FL^3/(3EI) = 16 * simply_midspan
        assertEquals(6000.0 * 1000.0, cantilever.maxMomentNmm, 1e-2)
        assertEquals(simply.maxDeflectionMm * 16.0, cantilever.maxDeflectionMm, 1e-3)
        assertTrue(fixed.maxMomentNmm < simply.maxMomentNmm && simply.maxMomentNmm < cantilever.maxMomentNmm)
    }

    @Test
    fun domain_4_eccentricLoadPosition_changesMomentAndReactionsAccurately() {
        val l = 1000.0
        val a = 250.0
        val b = 750.0
        val f = 8000.0

        val eccentric = MechanicsCalculator.calculateBendingDesign(
            input = BendingDesignInput(
                uniformDiameterMm = 50.0,
                uniformLengthMm = l,
                supportType = BendingSupportType.SIMPLY_SUPPORTED,
                bearingAPosMm = 0.0,
                bearingBPosMm = l,
                loadType = BendingLoadType.POINT,
                forceN = f,
                loadPositionMm = a
            ),
            materialName = "C45",
            materialNorm = "DIN",
            materialElasticModulusGpa = 210.0,
            materialYieldStrengthMpa = 370.0
        )!!

        val expectedMMax = f * a * b / l
        assertFalse(eccentric.isMidspanSimplySupportedPointCase)
        assertEquals(expectedMMax, eccentric.maxMomentNmm, 1e-2)
        assertEquals(f * b / l, eccentric.reactionAN, 1e-3)
        assertEquals(f * a / l, eccentric.reactionBN, 1e-3)
    }

    @Test
    fun domain_5_and_6_stressDeflectionSlopeAndFailureFlags_markYetersizCorrectly() {
        // High force + thin shaft -> exceeds both allowable stress and L/500 deflection limit
        val failing = MechanicsCalculator.calculateBendingDesign(
            input = BendingDesignInput(
                uniformDiameterMm = 22.0,
                uniformLengthMm = 1200.0,
                bearingAPosMm = 0.0,
                bearingBPosMm = 1200.0,
                loadType = BendingLoadType.POINT,
                forceN = 6000.0,
                loadPositionMm = 600.0,
                targetSafetyFactor = 2.0
            ),
            materialName = "C45",
            materialNorm = "DIN",
            materialElasticModulusGpa = 210.0,
            materialYieldStrengthMpa = 370.0
        )!!

        assertFalse(failing.isStressSafe)
        assertFalse(failing.isDeflectionSafe)
        assertFalse(failing.isDiameterSafe)
        assertFalse(failing.isSafetyFactorSafe)
        assertFalse(failing.isSuitable)
        assertEquals("YETERSİZ", failing.suitabilityText)
        assertTrue(failing.maxDeflectionMm > failing.allowableDeflectionMm)
        assertTrue(failing.maxSlopeDeg > 0.0 && failing.maxSlopeRad > 0.0)
        assertEquals(Math.toDegrees(failing.maxSlopeRad), failing.maxSlopeDeg, 1e-6)
    }

    @Test
    fun domain_7_steppedShaftEvaluation_detectsWeakSectionAndUpdatesDeflection() {
        val sections = listOf(
            BendingShaftSection("s1", diameterMm = 28.0, lengthMm = 300.0, description = "Sol yatak"),
            BendingShaftSection("s2", diameterMm = 60.0, lengthMm = 400.0, description = "Orta gövde"),
            BendingShaftSection("s3", diameterMm = 24.0, lengthMm = 300.0, description = "Zayıf sağ kademe")
        )
        val stepped = MechanicsCalculator.calculateBendingDesign(
            input = BendingDesignInput(
                isStepped = true,
                sections = sections,
                supportType = BendingSupportType.SIMPLY_SUPPORTED,
                bearingAPosMm = 0.0,
                bearingBPosMm = 1000.0,
                loadType = BendingLoadType.POINT,
                forceN = 9000.0,
                loadPositionMm = 500.0,
                targetSafetyFactor = 2.0
            ),
            materialName = "C45",
            materialNorm = "DIN",
            materialElasticModulusGpa = 210.0,
            materialYieldStrengthMpa = 370.0
        )!!

        assertEquals(1000.0, stepped.totalLengthMm, 1e-6)
        assertEquals(3, stepped.steppedChecks.size)
        // Right step Ø24 has M_max(300mm from B) = 4500 * 300 = 1,350,000 Nmm -> W = pi*24^3/32 = 1357.17 -> sigma = 994.7 MPa >> 185 MPa
        val weakCheck = stepped.steppedChecks[2]
        assertFalse(weakCheck.isSafe)
        assertFalse(stepped.isSuitable)
        assertEquals("YETERSİZ", stepped.suitabilityText)
        assertTrue(stepped.curveSamples.size >= 40)
    }

    @Test
    fun domain_8_unitConversions_preserveIdenticalEngineeringOutput() {
        val forceN = MechanicsCalculator.convertForceToNewton(7.5, BendingForceUnit.KILONEWTON)
        val lenMm = MechanicsCalculator.convertLengthToMm(1.2, BendingLengthUnit.METER)
        val eGpa = MechanicsCalculator.convertElasticToGpa(210000.0, BendingElasticUnit.MPA)

        assertEquals(7500.0, forceN, 1e-9)
        assertEquals(1200.0, lenMm, 1e-9)
        assertEquals(210.0, eGpa, 1e-9)
        assertEquals(7.5, MechanicsCalculator.convertNewtonToForceUnit(forceN, BendingForceUnit.KILONEWTON), 1e-9)
        assertEquals(1.2, MechanicsCalculator.convertMmToLengthUnit(lenMm, BendingLengthUnit.METER), 1e-9)
        assertEquals(210000.0, MechanicsCalculator.convertGpaToElasticUnit(eGpa, BendingElasticUnit.MPA), 1e-6)

        val direct = MechanicsCalculator.calculateBendingDesign(
            BendingDesignInput(
                uniformDiameterMm = 65.0,
                uniformLengthMm = 1200.0,
                bearingAPosMm = 0.0,
                bearingBPosMm = 1200.0,
                forceN = 7500.0,
                loadPositionMm = 600.0
            ),
            "C45", "DIN", 210.0, 370.0
        )!!
        val converted = MechanicsCalculator.calculateBendingDesign(
            BendingDesignInput(
                uniformDiameterMm = 65.0,
                uniformLengthMm = lenMm,
                bearingAPosMm = 0.0,
                bearingBPosMm = lenMm,
                forceN = forceN,
                loadPositionMm = lenMm * 0.5,
                useCustomElasticModulus = true,
                customElasticModulusGpa = eGpa
            ),
            "C45", "DIN", 210.0, 370.0
        )!!

        assertEquals(direct.maxMomentNmm, converted.maxMomentNmm, 1e-6)
        assertEquals(direct.maxBendingStressMpa, converted.maxBendingStressMpa, 1e-6)
        assertEquals(direct.maxDeflectionMm, converted.maxDeflectionMm, 1e-6)
        assertEquals(direct.maxSlopeDeg, converted.maxSlopeDeg, 1e-6)
    }

    @Test
    fun domain_8b_invalidAndMissingInputs_neverComputeResult() {
        val valid = BendingDesignInput(
            uniformDiameterMm = 50.0,
            uniformLengthMm = 1000.0,
            bearingAPosMm = 0.0,
            bearingBPosMm = 1000.0,
            forceN = 5000.0,
            loadPositionMm = 500.0
        )

        val zeroForce = valid.copy(forceN = 0.0)
        assertFalse(MechanicsCalculator.validateBendingInput(zeroForce, 210.0, 370.0).isValid)
        assertNull(MechanicsCalculator.calculateBendingDesign(zeroForce, "C45", "DIN", 210.0, 370.0))

        val zeroDia = valid.copy(uniformDiameterMm = 0.0)
        assertFalse(MechanicsCalculator.validateBendingInput(zeroDia, 210.0, 370.0).isValid)
        assertNull(MechanicsCalculator.calculateBendingDesign(zeroDia, "C45", "DIN", 210.0, 370.0))

        val spanExceedsLen = valid.copy(bearingBPosMm = 1200.0)
        assertFalse(MechanicsCalculator.validateBendingInput(spanExceedsLen, 210.0, 370.0).isValid)
        assertNull(MechanicsCalculator.calculateBendingDesign(spanExceedsLen, "C45", "DIN", 210.0, 370.0))

        assertFalse(MechanicsCalculator.validateBendingInput(valid, null, 370.0).isValid)
        assertNull(MechanicsCalculator.calculateBendingDesign(valid, "C45", "DIN", null, 370.0))

        assertFalse(MechanicsCalculator.validateBendingInput(valid, 210.0, null).isValid)
        assertNull(MechanicsCalculator.calculateBendingDesign(valid, "C45", "DIN", 210.0, null))
    }

    @Test
    fun pdf_9_multiPageBendingEngineeringReport_containsAllSectionsAndRespondsToToggles() {
        val result = MechanicsCalculator.calculateBendingDesign(
            input = BendingDesignInput(
                isStepped = true,
                sections = MechanicsCalculator.defaultBendingSteppedSections(),
                supportType = BendingSupportType.SIMPLY_SUPPORTED,
                bearingAPosMm = 0.0,
                bearingBPosMm = 1000.0,
                loadType = BendingLoadType.POINT,
                forceN = 5000.0,
                loadPositionMm = 500.0
            ),
            materialName = "C45 İmalat & Islah Çeliği",
            materialNorm = "DIN EN 10083-2",
            materialElasticModulusGpa = 210.0,
            materialYieldStrengthMpa = 370.0
        )!!

        val config = PdfReportGenerator.BendingEngineeringPdfConfig(
            reportTitle = "P4.8 Eğilme Mühendislik Test Raporu",
            reportNumber = "KP-P4.8-20261203-048",
            preparedBy = "Şefik Kaplan",
            projectCompany = "Kaplan Mekanik A.Ş.",
            description = "Kademeli mil eğilme momenti ve sehim doğrulaması."
        )

        val generated = PdfReportGenerator.createBendingEngineeringPdf(
            context = context,
            result = result,
            config = config,
            saveToPersistentFiles = true
        )
        assertNotNull(generated)
        val pdf = generated!!
        assertTrue(pdf.file.exists() && pdf.sizeBytes > 2048L)
        assertTrue("Expected multi-page P4.8 PDF", pdf.pageCount >= 2)

        PDDocument.load(pdf.file).use { doc ->
            assertEquals(pdf.pageCount, doc.numberOfPages)
            val text = PDFTextStripper().getText(doc)
            assertTrue("Should include KP-P4.8 number", text.contains("KP-P4.8-20261203-048"))
            assertTrue("Should include M_max", text.contains("M_max"))
            assertTrue("Should include moment formula I", text.contains("I ="))
            assertTrue("Should include M(x) / sehim label", text.contains("M(x)") || text.contains("Sehim"))
            assertTrue("Should include Turkish page footer", text.contains("Sayfa 1 /"))
        }

        val compact = PdfReportGenerator.createBendingEngineeringPdf(
            context = context,
            result = result,
            config = config.copy(
                sections = PdfReportGenerator.BendingSectionSelection(
                    includeCover = true,
                    includeInputs = false,
                    includeDrawing = false,
                    includeResults = true,
                    includeFormulas = false,
                    includeVerification = false,
                    includeAssumptions = false
                )
            ),
            saveToPersistentFiles = false
        )!!
        assertEquals(1, compact.pageCount)

        assertTrue(PdfReportGenerator.sharePdfFile(context, pdf.file, "P4.8 Test", "Rapor"))
        PdfReportGenerator.printPdfFile(context, pdf.file, "P4.8 Print Test")
    }

    @Test
    fun ui_10_endToEndBendingWorkflow_tabsStaleGuardHistoryFavoriteAndPreview() {
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                        MechanicsScreen(
                            repository = calcRepo,
                            keywayRepository = keywayRepo,
                            onNavigateBack = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Navigate via Hub card menu_shaft_bending
        scrollListToTag("menu_shaft_bending")
        composeRule.onNodeWithTag("menu_shaft_bending").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hero_p48_bending").assertIsDisplayed()

        // P4.8.1 strict rule: NEVER show UYGUN or results before Hesapla is clicked
        scrollListToTag("card_p48_pending_calculation")
        composeRule.onNodeWithTag("card_p48_pending_calculation").assertIsDisplayed()
        composeRule.onNodeWithTag("card_p48_results").assertDoesNotExist()
        composeRule.onNodeWithTag("text_p48_suitability").assertDoesNotExist()
        composeRule.onNodeWithText("UYGUN").assertDoesNotExist()

        // Invalid input (span > total length) shows validation card & blocks calculation
        scrollListToTag("input_p48_bearing_span")
        composeRule.onNodeWithTag("input_p48_bearing_span").performTextReplacement("1500")
        composeRule.waitForIdle()
        scrollListToTag("card_p48_validation_errors")
        composeRule.onNodeWithTag("card_p48_validation_errors").assertIsDisplayed()
        scrollListToTag("btn_p48_calculate")
        composeRule.onNodeWithTag("btn_p48_calculate").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("card_p48_results").assertDoesNotExist()
        composeRule.onNodeWithText("UYGUN").assertDoesNotExist()

        // Restore valid span
        scrollListToTag("input_p48_bearing_span")
        composeRule.onNodeWithTag("input_p48_bearing_span").performTextReplacement("1000")
        composeRule.waitForIdle()

        // Test Load Type & Support Type dropdown menus
        scrollListToTag("dropdown_p48_load_type")
        composeRule.onNodeWithTag("dropdown_p48_load_type").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_p48_load_uniform").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dropdown_p48_load_type").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_p48_load_point").performClick()
        composeRule.waitForIdle()

        scrollListToTag("dropdown_p48_support_type")
        composeRule.onNodeWithTag("dropdown_p48_support_type").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_p48_support_fixed").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dropdown_p48_support_type").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_p48_support_simply").performClick()
        composeRule.waitForIdle()

        // Calculate explicitly -> now UYGUN result appears
        scrollListToTag("btn_p48_calculate")
        composeRule.onNodeWithTag("btn_p48_calculate").performClick()
        composeRule.waitForIdle()

        scrollListToTag("card_p48_results")
        composeRule.onNodeWithTag("text_p48_suitability").assertTextContains("UYGUN", substring = true)

        // Edit force -> old result invalidated immediately, stale warning appears
        scrollListToTag("input_p48_force")
        composeRule.onNodeWithTag("input_p48_force").performTextReplacement("12000")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("card_p48_results").assertDoesNotExist()
        scrollListToTag("card_p48_stale_warning")
        composeRule.onNodeWithTag("card_p48_stale_warning").assertIsDisplayed()

        scrollListToTag("btn_p48_calculate")
        composeRule.onNodeWithTag("btn_p48_calculate").performClick()
        composeRule.waitForIdle()

        scrollListToTag("card_p48_results")
        composeRule.onNodeWithTag("text_p48_suitability").assertTextContains("YETERSİZ", substring = true)

        // Toggle stepped shaft and add a section
        scrollListToTag("btn_p48_shaft_stepped")
        composeRule.onNodeWithTag("btn_p48_shaft_stepped").performClick()
        composeRule.waitForIdle()
        scrollListToTag("btn_p48_sec_add")
        composeRule.onNodeWithTag("btn_p48_sec_add").performClick()
        composeRule.waitForIdle()
        scrollListToTag("btn_p48_calculate")
        composeRule.onNodeWithTag("btn_p48_calculate").performClick()
        composeRule.waitForIdle()

        // Save to Room History + Favorites & check route mapping
        scrollListToTag("btn_p48_save")
        composeRule.onNodeWithTag("btn_p48_save").performClick()
        composeRule.waitForIdle()

        val savedCalc = runBlocking {
            calcRepo.allCalculations.first().firstOrNull { it.title.contains("Eğilme Hesabı") }
        }
        assertNotNull("Expected P4.8 bending record in Room history", savedCalc)
        assertEquals("bending", HistoryParameterExtractor.mapCalculationToRoute(savedCalc!!))
        val favExists = runBlocking {
            favoriteRepo.allFavorites.first().any { it.moduleKey == "bending" }
        }
        assertTrue("Expected bending moduleKey in favorites", favExists)

        // Switch to Drawing tab (1) -> canvas + verification table visible
        scrollListToTag("p48_tab_drawing")
        composeRule.onNodeWithTag("p48_tab_drawing").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("canvas_p48_full").assertIsDisplayed()
        scrollListToTag("card_p48_verification_table")
        composeRule.onNodeWithTag("card_p48_verification_table").assertIsDisplayed()

        // Switch to Formulas tab (2)
        scrollListToTag("p48_tab_formulas")
        composeRule.onNodeWithTag("p48_tab_formulas").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("card_p48_formula_section").assertIsDisplayed()
        scrollListToTag("card_p48_formula_deflection")
        composeRule.onNodeWithTag("card_p48_formula_deflection").assertIsDisplayed()

        // Switch to Report tab (3) -> Save PDF + Open Preview + Page 2
        scrollListToTag("p48_tab_report")
        composeRule.onNodeWithTag("p48_tab_report").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("card_p48_report_config").assertIsDisplayed()

        scrollListToTag("btn_p48_report_pdf")
        composeRule.onNodeWithTag("btn_p48_report_pdf").performClick()
        composeRule.waitForIdle()
        scrollListToTag("card_p48_pdf_status")
        composeRule.onNodeWithTag("text_p48_pdf_page_count").assertTextContains("Sayfa", substring = true)

        scrollListToTag("btn_p48_report_preview")
        composeRule.onNodeWithTag("btn_p48_report_preview").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dialog_p48_pdf_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_p48_preview_a4").assertExists()
        composeRule.onNodeWithTag("btn_p48_preview_page_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("text_p48_preview_footer_page").assertTextContains("Sayfa 2 /", substring = true)
        composeRule.onNodeWithTag("btn_p48_preview_close").performClick()
        composeRule.waitForIdle()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h640dp-mdpi")
    fun ui_narrowScreen320dp_rendersBendingTabsAndDrawingCleanly() {
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepo) {
                        MechanicsScreen(
                            repository = calcRepo,
                            keywayRepository = keywayRepo,
                            initialTab = 7,
                            onNavigateBack = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hero_p48_bending").assertIsDisplayed()
        scrollListToTag("btn_p48_calculate")
        composeRule.onNodeWithTag("btn_p48_calculate").performClick()
        composeRule.waitForIdle()
        scrollListToTag("p48_tab_drawing")
        composeRule.onNodeWithTag("p48_tab_drawing").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("canvas_p48_full").assertIsDisplayed()
        scrollListToTag("card_p48_verification_table")
        composeRule.onNodeWithTag("card_p48_verification_table").assertExists()
    }

    private fun scrollListToTag(tag: String) {
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasTestTag(tag))
    }
}
